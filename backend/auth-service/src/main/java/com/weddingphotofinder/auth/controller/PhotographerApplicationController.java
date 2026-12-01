package com.weddingphotofinder.auth.controller;

import com.weddingphotofinder.auth.dto.request.PhotographerApplicationRequest;
import com.weddingphotofinder.auth.dto.response.PhotographerApplicationResponse;
import com.weddingphotofinder.auth.service.PhotographerApplicationService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/photographer-applications")
public class PhotographerApplicationController {

    private final PhotographerApplicationService applicationService;

    public PhotographerApplicationController(
            PhotographerApplicationService applicationService
    ) {
        this.applicationService = applicationService;
    }

    @PostMapping
    public ResponseEntity<PhotographerApplicationResponse> submitApplication(
            @Valid @RequestBody PhotographerApplicationRequest request
    ) {
        PhotographerApplicationResponse response =
                applicationService.submitApplication(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
}