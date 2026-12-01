
package com.weddingphotofinder.event.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreateEventRequest(

        @NotBlank(message = "Event name is required")
        @Size(max = 150, message = "Event name cannot exceed 150 characters")
        String eventName,

        String description,

        @NotNull(message = "Event date is required")
        LocalDate eventDate,

        @NotBlank(message = "Venue is required")
        @Size(max = 255, message = "Venue cannot exceed 255 characters")
        String venue

) {
}
