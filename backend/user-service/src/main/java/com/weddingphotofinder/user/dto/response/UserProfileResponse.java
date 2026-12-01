package com.weddingphotofinder.user.dto.response;

import java.time.Instant;
import java.util.UUID;

public record UserProfileResponse(
        UUID id,
        UUID authUserId,
        String fullName,
        String email,
        String phone,
        String profileImageUrl,
        Instant createdAt,
        Instant updatedAt
) {}