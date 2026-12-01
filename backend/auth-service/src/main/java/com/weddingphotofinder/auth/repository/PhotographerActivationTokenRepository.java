package com.weddingphotofinder.auth.repository;

import com.weddingphotofinder.auth.entity.PhotographerActivationToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PhotographerActivationTokenRepository
        extends JpaRepository<PhotographerActivationToken, UUID> {

    Optional<PhotographerActivationToken> findByTokenHash(String tokenHash);

    Optional<PhotographerActivationToken> findByUserId(UUID userId);

    void deleteByUserId(UUID userId);
}