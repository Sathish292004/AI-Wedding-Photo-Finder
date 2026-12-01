
package com.weddingphotofinder.photo.controller;

import com.weddingphotofinder.photo.dto.response.PhotoResponse;
import com.weddingphotofinder.photo.dto.response.PhotoUploadResponse;
import com.weddingphotofinder.photo.entity.Photo;
import com.weddingphotofinder.photo.service.PhotoService;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/photos")
public class PhotoController {

    private final PhotoService photoService;

    public PhotoController(PhotoService photoService) {
        this.photoService = photoService;
    }

    @PostMapping(
            value = "/events/{eventId}",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<PhotoUploadResponse> uploadPhoto(
            @PathVariable UUID eventId,
            @RequestParam("file") MultipartFile file,
            HttpServletRequest request
    ) throws IOException {

        UUID photographerId = getPhotographerId(request);

        String token = getToken(request);

        PhotoUploadResponse response = photoService.uploadPhoto(
                eventId,
                photographerId,
                token,
                file
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/events/{eventId}")
    public ResponseEntity<List<PhotoResponse>> getEventPhotos(
            @PathVariable UUID eventId,
            HttpServletRequest request
    ) {

        UUID photographerId = getPhotographerId(request);
        String token = getToken(request);

        List<PhotoResponse> photos = photoService.getEventPhotos(
                eventId,
                photographerId,
                token
        );

        return ResponseEntity.ok(photos);
    }

    @GetMapping("/{photoId}/image")
    public ResponseEntity<byte[]> getOriginalImage(
            @PathVariable UUID photoId,
            HttpServletRequest request
    ) {

        UUID photographerId = getPhotographerId(request);

        Photo photo = photoService.getPhoto(photoId, photographerId);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(photo.getContentType()))
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"" + photo.getFileName() + "\""
                )
                .body(photo.getImageData());
    }

    @GetMapping("/{photoId}/thumbnail")
    public ResponseEntity<byte[]> getThumbnail(
            @PathVariable UUID photoId,
            HttpServletRequest request
    ) {

        UUID photographerId = getPhotographerId(request);

        Photo photo = photoService.getPhoto(photoId, photographerId);

        if (photo.getThumbnailData() == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .body(photo.getThumbnailData());
    }

    @DeleteMapping("/{photoId}")
    public ResponseEntity<Void> deletePhoto(
            @PathVariable UUID photoId,
            HttpServletRequest request
    ) {

        UUID photographerId = getPhotographerId(request);

        photoService.deletePhoto(photoId, photographerId);

        return ResponseEntity.noContent().build();
    }

    private UUID getPhotographerId(HttpServletRequest request) {

        UUID userId = (UUID) request.getAttribute("userId");

        if (userId == null) {
            throw new IllegalStateException(
                    "Authenticated user ID is missing"
            );
        }

        return userId;
    }

    private String getToken(HttpServletRequest request) {

        String authorization =
                request.getHeader(HttpHeaders.AUTHORIZATION);

        if (authorization == null ||
                !authorization.startsWith("Bearer ")) {

            throw new IllegalStateException(
                    "Bearer token is missing"
            );
        }

        return authorization.substring(7).trim();
    }
}
