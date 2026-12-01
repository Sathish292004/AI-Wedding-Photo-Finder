package com.weddingphotofinder.user.event;

import java.util.UUID;

public record PhotographerActivatedEvent(
        UUID eventId,
        UUID userId,
        String fullName,
        String email,
        String phone
) {
}