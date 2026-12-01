
package com.weddingphotofinder.auth.dto.response;

import java.time.Instant;
import java.util.UUID;

public record PhotographerApplicationResponse(
        UUID applicationId,
        String fullName,
        String email,
        String applicationStatus,
        Instant submittedAt
) {}
