
package com.weddingphotofinder.auth.service.impl;

import com.weddingphotofinder.auth.entity.User;
import com.weddingphotofinder.auth.enums.AccountStatus;
import com.weddingphotofinder.auth.enums.UserRole;
import com.weddingphotofinder.auth.repository.UserRepository;
import com.weddingphotofinder.auth.service.AdminProvisioningService;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AdminProvisioningServiceImpl
        implements AdminProvisioningService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminProvisioningServiceImpl(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void provisionAdmin(
            String fullName,
            String email,
            String rawPassword) {

        if (fullName == null || fullName.isBlank()
                || email == null || email.isBlank()
                || rawPassword == null || rawPassword.isBlank()) {
            throw new IllegalArgumentException(
                    "Admin name, email and password are required"
            );
        }

        if (rawPassword.length() < 12 || rawPassword.length() > 72) {
            throw new IllegalArgumentException(
                    "Admin password must contain 12 to 72 characters"
            );
        }

        String normalizedEmail =
                email.trim().toLowerCase(Locale.ROOT);

        User admin = userRepository.findByEmail(normalizedEmail)
                .orElseGet(User::new);

        admin.setFullName(fullName.trim());
        admin.setEmail(normalizedEmail);

        // BCrypt hashing happens automatically here.
        admin.setPasswordHash(passwordEncoder.encode(rawPassword));

        admin.setRole(UserRole.ADMIN);
        admin.setStatus(AccountStatus.ACTIVE);
        admin.setEmailVerified(true);

        userRepository.save(admin);
    }
}
