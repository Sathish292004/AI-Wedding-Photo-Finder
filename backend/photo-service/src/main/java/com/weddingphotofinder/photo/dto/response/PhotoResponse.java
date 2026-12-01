package com.weddingphotofinder.photo.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

public record PhotoResponse(
        UUID photoId,
        UUID eventId,
        String fileName,
        String contentType,
        Long fileSize,
        LocalDateTime uploadedAt
) {
}