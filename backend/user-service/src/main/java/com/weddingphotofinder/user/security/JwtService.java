
package com.weddingphotofinder.user.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.UUID;

@Service
public class JwtService {

    private final SecretKey signingKey;

    public JwtService(
            @Value("${app.jwt.secret}") String secret) {

        byte[] keyBytes = Decoders.BASE64.decode(secret);

        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
    }

    // Extract and verify all JWT claims
    private Claims extractAllClaims(String token) {

        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    // Extract user ID
    public UUID extractUserId(String token) {

        String userId = extractAllClaims(token)
                .get("userId", String.class);

        if (userId == null || userId.isBlank()) {
            throw new IllegalArgumentException(
                    "JWT userId claim is missing"
            );
        }

        return UUID.fromString(userId);
    }

    // Extract role
    public String extractRole(String token) {

        String role = extractAllClaims(token)
                .get("role", String.class);

        if (role == null || role.isBlank()) {
            throw new IllegalArgumentException(
                    "JWT role claim is missing"
            );
        }

        return role;
    }

    // Extract email from subject
    public String extractEmail(String token) {

        String email = extractAllClaims(token).getSubject();

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException(
                    "JWT subject is missing"
            );
        }

        return email;
    }

    // Validate JWT signature and expiration
    public boolean isTokenValid(String token) {

        try {

            Claims claims = extractAllClaims(token);

            return claims.getExpiration() != null
                    && claims.getExpiration().toInstant()
                    .isAfter(java.time.Instant.now())
                    && claims.getSubject() != null
                    && !claims.getSubject().isBlank();

        } catch (Exception exception) {

            return false;
        }
    }
}
