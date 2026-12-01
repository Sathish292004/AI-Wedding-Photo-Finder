
package com.weddingphotofinder.user.controller;

import com.weddingphotofinder.user.dto.request.UpdateUserProfileRequest;
import com.weddingphotofinder.user.dto.response.UserProfileResponse;
import com.weddingphotofinder.user.security.UserPrincipal;
import com.weddingphotofinder.user.service.UserProfileService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/users")
public class UserProfileController {

    private final UserProfileService userProfileService;

    public UserProfileController(
            UserProfileService userProfileService
    ) {
        this.userProfileService = userProfileService;
    }

    @GetMapping("/me")
    public ResponseEntity<UserProfileResponse> getMyProfile(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(
                userProfileService.getMyProfile(principal.userId())
        );
    }

    @PutMapping("/me")
    public ResponseEntity<UserProfileResponse> updateMyProfile(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody UpdateUserProfileRequest request
    ) {
        return ResponseEntity.ok(
                userProfileService.updateMyProfile(
                        principal.userId(),
                        request
                )
        );
    }
}
