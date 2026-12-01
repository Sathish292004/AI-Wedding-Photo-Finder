package com.weddingphotofinder.auth.controller;

import com.weddingphotofinder.auth.dto.request.PhotographerActivationRequest;
import com.weddingphotofinder.auth.service.PhotographerActivationService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class PhotographerActivationController {

    private final PhotographerActivationService activationService;

    public PhotographerActivationController(
            PhotographerActivationService activationService) {
        this.activationService = activationService;
    }

    @PostMapping("/activate-account")
    public ResponseEntity<Map<String, String>> activateAccount(
            @Valid @RequestBody PhotographerActivationRequest request) {

        activationService.activateAccount(
                request.token(),
                request.newPassword()
        );

        return ResponseEntity.ok(Map.of(
                "message", "Photographer account activated successfully."
        ));
    }
}