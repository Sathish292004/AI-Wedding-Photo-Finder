package com.weddingphotofinder.user.service;

import com.weddingphotofinder.user.dto.request.UpdateUserProfileRequest;
import com.weddingphotofinder.user.dto.response.UserProfileResponse;

import java.util.UUID;

public interface UserProfileService {

    UserProfileResponse getMyProfile(UUID authUserId);

    UserProfileResponse updateMyProfile(
            UUID authUserId,
            UpdateUserProfileRequest request
    );
}