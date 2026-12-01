
package com.weddingphotofinder.auth.security;

import com.weddingphotofinder.auth.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Base64;
import java.util.Date;
import java.util.Objects;

@Service
public class JwtService {

    private final SecretKey secretKey;
    private final long expiration;

    public JwtService(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiration}") long expiration) {

        if (secret == null || secret.isBlank()) {
            throw new IllegalArgumentException(
                    "JWT secret must not be empty"
            );
        }

        if (expiration <= 0) {
            throw new IllegalArgumentException(
                    "JWT expiration must be greater than zero"
            );
        }

        try {
            byte[] keyBytes = Base64.getDecoder().decode(secret);

            this.secretKey = Keys.hmacShaKeyFor(keyBytes);

        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(
                    "Invalid JWT secret. Provide a valid Base64-encoded "
                            + "secret with sufficient key length.",
                    ex
            );
        }

        this.expiration = expiration;
    }

    public String generateToken(User user) {

        Objects.requireNonNull(user, "User must not be null");

        Date issuedAt = new Date();

        Date expiryDate = new Date(
                issuedAt.getTime() + expiration
        );

        return Jwts.builder()
                .subject(user.getEmail())
                .claim("userId", user.getId().toString())
                .claim("role", user.getRole().name())
                .issuedAt(issuedAt)
                .expiration(expiryDate)
                .signWith(secretKey)
                .compact();
    }

    public long getExpiration() {
        return expiration;
    }

    public Claims extractClaims(String token) {

        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException(
                    "JWT token must not be empty"
            );
        }

        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
