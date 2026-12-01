
package com.weddingphotofinder.auth.service.impl;

import com.weddingphotofinder.auth.entity.PhotographerActivationToken;
import com.weddingphotofinder.auth.entity.PhotographerRequest;
import com.weddingphotofinder.auth.entity.User;
import com.weddingphotofinder.auth.enums.AccountStatus;
import com.weddingphotofinder.auth.event.PhotographerEventPublisher;
import com.weddingphotofinder.auth.repository.PhotographerActivationTokenRepository;
import com.weddingphotofinder.auth.repository.PhotographerRequestRepository;
import com.weddingphotofinder.auth.repository.UserRepository;
import com.weddingphotofinder.auth.service.PhotographerActivationService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class PhotographerActivationServiceImpl
        implements PhotographerActivationService {

    private static final Logger log =
            LoggerFactory.getLogger(PhotographerActivationServiceImpl.class);

    private final PhotographerActivationTokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final PhotographerRequestRepository photographerRequestRepository;
    private final PhotographerEventPublisher eventPublisher;
    private final PasswordEncoder passwordEncoder;
    private final JavaMailSender mailSender;
    private final String activationUrl;

    private final SecureRandom secureRandom = new SecureRandom();

    public PhotographerActivationServiceImpl(
            PhotographerActivationTokenRepository tokenRepository,
            UserRepository userRepository,
            PhotographerRequestRepository photographerRequestRepository,
            PhotographerEventPublisher eventPublisher,
            PasswordEncoder passwordEncoder,
            JavaMailSender mailSender,
            @Value("${app.activation.url}") String activationUrl
    ) {
        this.tokenRepository = tokenRepository;
        this.userRepository = userRepository;
        this.photographerRequestRepository = photographerRequestRepository;
        this.eventPublisher = eventPublisher;
        this.passwordEncoder = passwordEncoder;
        this.mailSender = mailSender;
        this.activationUrl = activationUrl;
    }

    @Override
    @Transactional
    public void createActivationToken(UUID userId, String email) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        if (user.getStatus() != AccountStatus.INACTIVE) {
            throw new IllegalStateException(
                    "Only inactive accounts can be activated");
        }

        tokenRepository.deleteByUserId(userId);

        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);

        String rawToken = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);

        String tokenHash = hashToken(rawToken);

        PhotographerActivationToken activationToken =
                new PhotographerActivationToken();

        activationToken.setUserId(userId);
        activationToken.setTokenHash(tokenHash);
        activationToken.setExpiresAt(
                Instant.now().plus(24, ChronoUnit.HOURS));

        tokenRepository.save(activationToken);

        sendActivationEmail(email, rawToken);
    }

    @Override
    @Transactional
    public void activateAccount(String token, String newPassword) {

        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("Invalid activation token");
        }

        if (newPassword == null || newPassword.length() < 12) {
            throw new IllegalArgumentException(
                    "Password must contain at least 12 characters");
        }

        String tokenHash = hashToken(token);

        PhotographerActivationToken activationToken =
                tokenRepository.findByTokenHash(tokenHash)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Invalid activation token"));

        if (activationToken.isUsed()) {
            throw new IllegalArgumentException(
                    "Activation token has already been used");
        }

        if (activationToken.isExpired()) {
            throw new IllegalArgumentException(
                    "Activation token has expired");
        }

        User user = userRepository.findById(
                activationToken.getUserId()
        ).orElseThrow(() ->
                new IllegalArgumentException("User not found"));

        if (user.getStatus() != AccountStatus.INACTIVE) {
            throw new IllegalStateException(
                    "Account is not eligible for activation");
        }

        // Retrieve the original photographer application.
        PhotographerRequest application =
                photographerRequestRepository.findByEmail(user.getEmail())
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "Photographer application not found"));

        // Activate the photographer account.
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setStatus(AccountStatus.ACTIVE);
        user.setEmailVerified(true);

        activationToken.setUsedAt(Instant.now());

        userRepository.save(user);
        tokenRepository.save(activationToken);

        UUID userId = user.getId();
        String fullName = user.getFullName();
        String email = user.getEmail();
        String phone = application.getPhone();

        // Publish only after the database transaction commits.
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {

                    @Override
                    public void afterCommit() {

                        try {
                            eventPublisher.publishPhotographerActivated(
                                    userId,
                                    fullName,
                                    email,
                                    phone
                            );

                            log.info(
                                    "Photographer activation event published for {}",
                                    email
                            );

                        } catch (Exception ex) {
                            log.error(
                                    "Failed to publish photographer activation event for {}",
                                    email,
                                    ex
                            );
                        }
                    }
                }
        );
    }

    private void sendActivationEmail(String email, String token) {

        String link = activationUrl + "?token=" + token;

        SimpleMailMessage message = new SimpleMailMessage();

        message.setTo(email);
        message.setSubject(
                "Activate Your Wedding Photo Finder Account");

        message.setText(
                "Hello,\n\n" +
                        "Your photographer application has been approved.\n\n" +
                        "Please activate your account and set your password using " +
                        "the link below:\n\n" +
                        link + "\n\n" +
                        "This link expires in 24 hours and can only be used once.\n\n" +
                        "If you did not expect this email, please contact our support team."
        );

        mailSender.send(message);
    }

    private String hashToken(String token) {

        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    token.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(hash);

        } catch (Exception ex) {
            throw new IllegalStateException(
                    "Unable to hash activation token", ex);
        }
    }
}
