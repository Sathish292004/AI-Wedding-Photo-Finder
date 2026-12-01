package com.weddingphotofinder.auth.repository;

import com.weddingphotofinder.auth.entity.PhotographerRequest;
import com.weddingphotofinder.auth.enums.PhotographerApplicationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PhotographerRequestRepository
        extends JpaRepository<PhotographerRequest, UUID> {

    Optional<PhotographerRequest> findByEmail(String email);

    List<PhotographerRequest> findByApplicationStatus(
            PhotographerApplicationStatus applicationStatus
    );

    boolean existsByEmailAndApplicationStatus(
            String email,
            PhotographerApplicationStatus applicationStatus
    );

    boolean existsByEmailIgnoreCaseAndApplicationStatus(
            String email,
            PhotographerApplicationStatus applicationStatus
    );
}