
package com.weddingphotofinder.auth.service.impl;

import com.weddingphotofinder.auth.entity.User;
import com.weddingphotofinder.auth.enums.AccountStatus;
import com.weddingphotofinder.auth.enums.UserRole;
import com.weddingphotofinder.auth.repository.UserRepository;
import com.weddingphotofinder.auth.service.UserService;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserServiceImpl(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public User createUser(
            String fullName,
            String email,
            String rawPassword,
            UserRole role) {

        String normalizedEmail =
                email.trim().toLowerCase(Locale.ROOT);

        if (userRepository.findByEmail(normalizedEmail).isPresent()) {
            throw new IllegalArgumentException(
                    "An account with this email already exists"
            );
        }

        User user = new User();

        user.setFullName(fullName.trim());
        user.setEmail(normalizedEmail);

        // Automatically hash the password.
        user.setPasswordHash(
                passwordEncoder.encode(rawPassword)
        );

        user.setRole(role);
        user.setStatus(AccountStatus.INACTIVE);

        return userRepository.save(user);
    }
}
