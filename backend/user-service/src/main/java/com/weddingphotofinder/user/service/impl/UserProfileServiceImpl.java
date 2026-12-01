
package com.weddingphotofinder.user.service.impl;

import com.weddingphotofinder.user.dto.request.UpdateUserProfileRequest;
import com.weddingphotofinder.user.dto.response.UserProfileResponse;
import com.weddingphotofinder.user.entity.UserProfile;
import com.weddingphotofinder.user.exception.ResourceNotFoundException;
import com.weddingphotofinder.user.repository.UserProfileRepository;
import com.weddingphotofinder.user.service.UserProfileService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Transactional
public class UserProfileServiceImpl implements UserProfileService {

    private final UserProfileRepository userProfileRepository;

    public UserProfileServiceImpl(
            UserProfileRepository userProfileRepository) {
        this.userProfileRepository = userProfileRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserProfileResponse getMyProfile(UUID authUserId) {

        UserProfile profile = userProfileRepository
                .findByAuthUserId(authUserId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User profile not found for authenticated user"
                        ));

        return toResponse(profile);
    }

    @Override
    public UserProfileResponse updateMyProfile(
            UUID authUserId,
            UpdateUserProfileRequest request) {

        UserProfile profile = userProfileRepository
                .findByAuthUserId(authUserId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User profile not found for authenticated user"
                        ));

        profile.setFullName(request.fullName().trim());
        profile.setPhone(request.phone());
        profile.setProfileImageUrl(request.profileImageUrl());

        UserProfile updatedProfile =
                userProfileRepository.save(profile);

        return toResponse(updatedProfile);
    }

    private UserProfileResponse toResponse(UserProfile profile) {

        return new UserProfileResponse(
                profile.getId(),
                profile.getAuthUserId(),
                profile.getFullName(),
                profile.getEmail(),
                profile.getPhone(),
                profile.getProfileImageUrl(),
                profile.getCreatedAt(),
                profile.getUpdatedAt()
        );
    }
}
