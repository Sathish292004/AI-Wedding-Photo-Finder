package com.weddingphotofinder.auth.service;

import com.weddingphotofinder.auth.dto.request.PhotographerApplicationRequest;
import com.weddingphotofinder.auth.dto.response.PhotographerApplicationResponse;

import java.util.List;
import java.util.UUID;

public interface PhotographerApplicationService {

    PhotographerApplicationResponse submitApplication(
            PhotographerApplicationRequest request
    );

    List<PhotographerApplicationResponse> getPendingApplications();

    void approveApplication(
            UUID applicationId,
            String adminEmail,
            String reviewMessage
    );

    void rejectApplication(
            UUID applicationId,
            String adminEmail,
            String reviewMessage
    );
}