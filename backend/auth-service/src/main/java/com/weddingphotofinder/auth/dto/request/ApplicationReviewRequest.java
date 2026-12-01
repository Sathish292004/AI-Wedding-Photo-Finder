package com.weddingphotofinder.auth.dto.request;

import jakarta.validation.constraints.Size;

public record ApplicationReviewRequest(

        @Size(max = 500, message = "Review message cannot exceed 500 characters")
        String reviewMessage

) {
}