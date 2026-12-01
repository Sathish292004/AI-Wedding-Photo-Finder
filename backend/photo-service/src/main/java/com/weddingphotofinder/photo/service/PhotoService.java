
package com.weddingphotofinder.photo.service;

import com.weddingphotofinder.photo.dto.response.PhotoResponse;
import com.weddingphotofinder.photo.dto.response.PhotoUploadResponse;
import com.weddingphotofinder.photo.entity.Photo;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

public interface PhotoService {

    PhotoUploadResponse uploadPhoto(
            UUID eventId,
            UUID photographerId,
            String token,
            MultipartFile file
    ) throws IOException;

    List<PhotoResponse> getEventPhotos(
            UUID eventId,
            UUID photographerId,
            String token
    );

    Photo getPhoto(
            UUID photoId,
            UUID photographerId
    );

    void deletePhoto(
            UUID photoId,
            UUID photographerId
    );
}
