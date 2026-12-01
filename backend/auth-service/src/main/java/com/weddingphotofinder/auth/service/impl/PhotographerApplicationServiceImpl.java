
package com.weddingphotofinder.auth.service.impl;

import com.weddingphotofinder.auth.dto.request.PhotographerApplicationRequest;
import com.weddingphotofinder.auth.dto.response.PhotographerApplicationResponse;
import com.weddingphotofinder.auth.entity.PhotographerRequest;
import com.weddingphotofinder.auth.entity.User;
import com.weddingphotofinder.auth.enums.AccountStatus;
import com.weddingphotofinder.auth.enums.PhotographerApplicationStatus;
import com.weddingphotofinder.auth.enums.UserRole;
import com.weddingphotofinder.auth.repository.PhotographerRequestRepository;
import com.weddingphotofinder.auth.repository.UserRepository;
import com.weddingphotofinder.auth.service.PhotographerActivationService;
import com.weddingphotofinder.auth.service.PhotographerApplicationService;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class PhotographerApplicationServiceImpl
        implements PhotographerApplicationService {

    private final PhotographerRequestRepository photographerRequestRepository;
    private final UserRepository userRepository;
    private final PhotographerActivationService activationService;
    private final PasswordEncoder passwordEncoder;

    private final SecureRandom secureRandom = new SecureRandom();

    public PhotographerApplicationServiceImpl(
            PhotographerRequestRepository photographerRequestRepository,
            UserRepository userRepository,
            PhotographerActivationService activationService,
            PasswordEncoder passwordEncoder
    ) {
        this.photographerRequestRepository = photographerRequestRepository;
        this.userRepository = userRepository;
        this.activationService = activationService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public PhotographerApplicationResponse submitApplication(
            PhotographerApplicationRequest request) {

        String normalizedEmail = request.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        boolean alreadyPending =
                photographerRequestRepository
                        .existsByEmailIgnoreCaseAndApplicationStatus(
                                normalizedEmail,
                                PhotographerApplicationStatus.PENDING
                        );

        if (alreadyPending) {
            throw new IllegalArgumentException(
                    "A pending application already exists for this email"
            );
        }

        PhotographerRequest application = new PhotographerRequest();

        application.setFullName(request.fullName().trim());
        application.setEmail(normalizedEmail);
        application.setPhone(request.phone());
        application.setPortfolioUrl(request.portfolioUrl());
        application.setExperienceYears(request.experienceYears());

        PhotographerRequest savedApplication =
                photographerRequestRepository.save(application);

        return toResponse(savedApplication);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PhotographerApplicationResponse> getPendingApplications() {

        return photographerRequestRepository
                .findByApplicationStatus(
                        PhotographerApplicationStatus.PENDING
                )
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public void approveApplication(
            UUID applicationId,
            String adminEmail,
            String reviewMessage) {

        PhotographerRequest application =
                getPendingApplication(applicationId);

        User admin = getActiveAdmin(adminEmail);

        String applicantEmail = application.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmailIgnoreCase(applicantEmail)) {
            throw new IllegalStateException(
                    "A user account already exists for this email"
            );
        }

        User photographer = new User();

        photographer.setFullName(application.getFullName());
        photographer.setEmail(applicantEmail);

        // Generate a random, undisclosed initial password.
        photographer.setPasswordHash(
                passwordEncoder.encode(generateRandomPassword())
        );

        photographer.setRole(UserRole.PHOTOGRAPHER);
        photographer.setStatus(AccountStatus.INACTIVE);
        photographer.setEmailVerified(false);

        User savedPhotographer = userRepository.save(photographer);

        application.approve(admin.getId(), reviewMessage);
        photographerRequestRepository.save(application);

        // Generates a token and sends the activation email.
        activationService.createActivationToken(
                savedPhotographer.getId(),
                savedPhotographer.getEmail()
        );
    }

    @Override
    @Transactional
    public void rejectApplication(
            UUID applicationId,
            String adminEmail,
            String reviewMessage) {

        PhotographerRequest application =
                getPendingApplication(applicationId);

        User admin = getActiveAdmin(adminEmail);

        application.reject(admin.getId(), reviewMessage);

        photographerRequestRepository.save(application);
    }

    private PhotographerRequest getPendingApplication(UUID applicationId) {

        PhotographerRequest application =
                photographerRequestRepository.findById(applicationId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Photographer application not found"
                                )
                        );

        if (application.getApplicationStatus()
                != PhotographerApplicationStatus.PENDING) {

            throw new IllegalStateException(
                    "Only pending applications can be reviewed"
            );
        }

        return application;
    }

    private User getActiveAdmin(String adminEmail) {

        String normalizedEmail = adminEmail
                .trim()
                .toLowerCase(Locale.ROOT);

        User admin = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Admin account not found"
                        )
                );

        if (admin.getRole() != UserRole.ADMIN
                || admin.getStatus() != AccountStatus.ACTIVE) {

            throw new IllegalStateException(
                    "Only active administrators can review applications"
            );
        }

        return admin;
    }

    private String generateRandomPassword() {

        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);
    }

    private PhotographerApplicationResponse toResponse(
            PhotographerRequest application) {

        return new PhotographerApplicationResponse(
                application.getId(),
                application.getFullName(),
                application.getEmail(),
                application.getApplicationStatus().name(),
                application.getCreatedAt()
        );
    }
}
