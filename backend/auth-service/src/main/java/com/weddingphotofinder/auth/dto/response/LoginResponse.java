
package com.weddingphotofinder.auth.dto.response;

import java.util.UUID;

public record LoginResponse(
        UUID userId,
        String fullName,
        String email,
        String role,
        String accessToken,
        String tokenType,
        long expiresIn
) {
}
