
package com.weddingphotofinder.photo.service.impl;

import com.weddingphotofinder.photo.dto.response.PhotoResponse;
import com.weddingphotofinder.photo.dto.response.PhotoUploadResponse;
import com.weddingphotofinder.photo.entity.Photo;
import com.weddingphotofinder.photo.repository.PhotoRepository;
import com.weddingphotofinder.photo.service.EventOwnershipClient;
import com.weddingphotofinder.photo.service.PhotoMapper;
import com.weddingphotofinder.photo.service.PhotoProcessingService;
import com.weddingphotofinder.photo.service.PhotoService;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@Service
public class PhotoServiceImpl implements PhotoService {

    private final PhotoRepository photoRepository;
    private final PhotoProcessingService photoProcessingService;
    private final PhotoMapper photoMapper;
    private final EventOwnershipClient eventOwnershipClient;

    public PhotoServiceImpl(
            PhotoRepository photoRepository,
            PhotoProcessingService photoProcessingService,
            PhotoMapper photoMapper,
            EventOwnershipClient eventOwnershipClient
    ) {
        this.photoRepository = photoRepository;
        this.photoProcessingService = photoProcessingService;
        this.photoMapper = photoMapper;
        this.eventOwnershipClient = eventOwnershipClient;
    }

    @Override
    @Transactional
    public PhotoUploadResponse uploadPhoto(
            UUID eventId,
            UUID photographerId,
            String token,
            MultipartFile file
    ) throws IOException {

        eventOwnershipClient.verifyOwnership(eventId, token);

        photoProcessingService.validateImage(file);

        byte[] imageData = file.getBytes();

        String checksum =
                photoProcessingService.generateChecksum(imageData);

        if (photoRepository.existsByEventIdAndChecksum(eventId, checksum)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This image has already been uploaded to this event"
            );
        }

        byte[] thumbnailData =
                photoProcessingService.generateThumbnail(imageData);

        Photo photo = new Photo();

        photo.setEventId(eventId);
        photo.setPhotographerId(photographerId);
        photo.setFileName(sanitizeFileName(file.getOriginalFilename()));
        photo.setContentType(file.getContentType());
        photo.setFileSize(file.getSize());
        photo.setImageData(imageData);
        photo.setThumbnailData(thumbnailData);
        photo.setChecksum(checksum);

        Photo savedPhoto = photoRepository.save(photo);

        return photoMapper.toUploadResponse(savedPhoto);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PhotoResponse> getEventPhotos(
            UUID eventId,
            UUID photographerId,
            String token
    ) {

        eventOwnershipClient.verifyOwnership(eventId, token);

        return photoRepository
                .findByEventIdAndPhotographerIdOrderByCreatedAtDesc(
                        eventId,
                        photographerId
                )
                .stream()
                .map(photoMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Photo getPhoto(
            UUID photoId,
            UUID photographerId
    ) {

        return photoRepository.findByIdAndPhotographerId(
                        photoId,
                        photographerId
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Photo not found"
                ));
    }

    @Override
    @Transactional
    public void deletePhoto(
            UUID photoId,
            UUID photographerId
    ) {

        Photo photo = getPhoto(photoId, photographerId);

        photoRepository.delete(photo);
    }

    private String sanitizeFileName(String fileName) {

        if (fileName == null || fileName.isBlank()) {
            return "uploaded-image";
        }

        String sanitized = fileName.replace("\\", "/");

        sanitized = sanitized.substring(
                sanitized.lastIndexOf('/') + 1
        );

        if (sanitized.length() > 255) {
            sanitized = sanitized.substring(
                    sanitized.length() - 255
            );
        }

        return sanitized;
    }
}
