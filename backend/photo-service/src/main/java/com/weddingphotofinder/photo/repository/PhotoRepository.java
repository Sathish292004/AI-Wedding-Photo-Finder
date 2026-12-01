
package com.weddingphotofinder.photo.repository;

import com.weddingphotofinder.photo.entity.Photo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PhotoRepository extends JpaRepository<Photo, UUID> {

    List<Photo> findByEventIdAndPhotographerIdOrderByCreatedAtDesc(
            UUID eventId,
            UUID photographerId
    );

    Optional<Photo> findByIdAndPhotographerId(
            UUID photoId,
            UUID photographerId
    );

    boolean existsByEventIdAndChecksum(
            UUID eventId,
            String checksum
    );
}
