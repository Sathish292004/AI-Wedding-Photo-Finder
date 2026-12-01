
package com.weddingphotofinder.auth.controller;

import com.weddingphotofinder.auth.dto.request.ApplicationReviewRequest;
import com.weddingphotofinder.auth.dto.response.PhotographerApplicationResponse;
import com.weddingphotofinder.auth.service.PhotographerApplicationService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/photographer-applications")
public class AdminPhotographerApplicationController {

    private final PhotographerApplicationService applicationService;

    public AdminPhotographerApplicationController(
            PhotographerApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @GetMapping("/pending")
    public ResponseEntity<List<PhotographerApplicationResponse>>
    getPendingApplications() {

        return ResponseEntity.ok(
                applicationService.getPendingApplications()
        );
    }

    @PatchMapping("/{applicationId}/approve")
    public ResponseEntity<Map<String, String>> approveApplication(
            @PathVariable UUID applicationId,
            @Valid @RequestBody ApplicationReviewRequest request,
            Authentication authentication) {

        applicationService.approveApplication(
                applicationId,
                authentication.getName(),
                request.reviewMessage()
        );

        return ResponseEntity.ok(Map.of(
                "message", "Photographer application approved. Activation email sent.",
                "applicationStatus", "APPROVED"
        ));
    }

    @PatchMapping("/{applicationId}/reject")
    public ResponseEntity<Map<String, String>> rejectApplication(
            @PathVariable UUID applicationId,
            @Valid @RequestBody ApplicationReviewRequest request,
            Authentication authentication) {

        applicationService.rejectApplication(
                applicationId,
                authentication.getName(),
                request.reviewMessage()
        );

        return ResponseEntity.ok(Map.of(
                "message", "Photographer application rejected.",
                "applicationStatus", "REJECTED"
        ));
    }
}
