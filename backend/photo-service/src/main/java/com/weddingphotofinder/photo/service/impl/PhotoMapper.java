package com.weddingphotofinder.photo.service;

import com.weddingphotofinder.photo.dto.response.PhotoResponse;
import com.weddingphotofinder.photo.dto.response.PhotoUploadResponse;
import com.weddingphotofinder.photo.entity.Photo;
import org.springframework.stereotype.Component;

@Component
public class PhotoMapper {

    public PhotoResponse toResponse(Photo photo) {

        return new PhotoResponse(
                photo.getId(),
                photo.getEventId(),
                photo.getFileName(),
                photo.getContentType(),
                photo.getFileSize(),
                photo.getCreatedAt()
        );
    }

    public PhotoUploadResponse toUploadResponse(Photo photo) {

        return new PhotoUploadResponse(
                photo.getId(),
                photo.getEventId(),
                photo.getFileName(),
                photo.getContentType(),
                photo.getFileSize(),
                photo.getCreatedAt()
        );
    }
}