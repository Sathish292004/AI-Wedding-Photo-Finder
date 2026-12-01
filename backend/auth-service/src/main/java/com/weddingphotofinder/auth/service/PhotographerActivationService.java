package com.weddingphotofinder.auth.service;

import java.util.UUID;

public interface PhotographerActivationService {

    void createActivationToken(UUID userId, String email);

    void activateAccount(String token, String newPassword);
}