
package com.weddingphotofinder.auth.config;

import com.weddingphotofinder.auth.entity.User;
import com.weddingphotofinder.auth.enums.AccountStatus;
import com.weddingphotofinder.auth.enums.UserRole;
import com.weddingphotofinder.auth.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.io.Console;
import java.util.Locale;

@Component
@Profile("admin-setup")
public class AdminProvisioningRunner implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminProvisioningRunner(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {

        Console console = System.console();

        if (console == null) {
            throw new IllegalStateException(
                    "Run admin setup from a terminal, not the IntelliJ Run console."
            );
        }

        String fullName = console.readLine("Admin name: ");
        String email = console.readLine("Admin email: ")
                .trim().toLowerCase(Locale.ROOT);

        char[] password = console.readPassword("Admin password: ");
        char[] confirmation = console.readPassword("Confirm password: ");

        try {
            if (!java.util.Arrays.equals(password, confirmation)) {
                throw new IllegalArgumentException("Passwords do not match.");
            }

            if (password.length < 12 || password.length > 72) {
                throw new IllegalArgumentException(
                        "Password must contain 12 to 72 characters."
                );
            }

            if (fullName.isBlank() || email.isBlank()) {
                throw new IllegalArgumentException(
                        "Admin name and email are required."
                );
            }

            User admin = userRepository.findByEmail(email)
                    .orElseGet(User::new);

            if (admin.getId() != null
                    && admin.getRole() != UserRole.ADMIN) {
                throw new IllegalStateException(
                        "This email belongs to a non-admin account."
                );
            }

            admin.setFullName(fullName.trim());
            admin.setEmail(email);
            admin.setPasswordHash(
                    passwordEncoder.encode(new String(password))
            );
            admin.setRole(UserRole.ADMIN);
            admin.setStatus(AccountStatus.ACTIVE);
            admin.setEmailVerified(true);

            userRepository.save(admin);

            console.printf("Admin account provisioned successfully.%n");

        } finally {
            java.util.Arrays.fill(password, '\0');
            java.util.Arrays.fill(confirmation, '\0');
        }
    }
}
