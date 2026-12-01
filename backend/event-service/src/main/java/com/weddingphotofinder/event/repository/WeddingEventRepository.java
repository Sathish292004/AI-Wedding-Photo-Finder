
package com.weddingphotofinder.event.repository;

import com.weddingphotofinder.event.entity.WeddingEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WeddingEventRepository extends JpaRepository<WeddingEvent, UUID> {

    List<WeddingEvent> findByPhotographerId(UUID photographerId);

    Optional<WeddingEvent> findByIdAndPhotographerId(
            UUID id,
            UUID photographerId
    );
}
