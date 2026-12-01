
package com.weddingphotofinder.automation.event;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public record EventResponse(
        UUID id,
        UUID photographerId,
        String eventName,
        String description,
        LocalDate eventDate,
        String venue,
        String status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    @Override
    public String toString() {
        return eventName + " | " + eventDate + " | " + venue;
    }
}
