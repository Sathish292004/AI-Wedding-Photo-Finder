
package com.weddingphotofinder.event.dto;

import com.weddingphotofinder.event.entity.EventStatus;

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
        EventStatus status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt

) {
}
