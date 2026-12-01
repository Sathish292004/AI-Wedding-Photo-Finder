
package com.weddingphotofinder.photo.service;

import net.coobird.thumbnailator.Thumbnails;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Iterator;
import java.util.Set;

@Service
public class PhotoProcessingService {

    private static final long MAX_FILE_SIZE = 15L * 1024 * 1024;

    private static final long MAX_PIXELS = 40_000_000L;

    private static final int MAX_DIMENSION = 10_000;

    private static final Set<String> ALLOWED_CONTENT_TYPES =
            Set.of("image/jpeg", "image/png");

    public void validateImage(MultipartFile file) throws IOException {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Image file is required");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException(
                    "Image size must not exceed 15 MB"
            );
        }

        String contentType = file.getContentType();

        if (contentType == null ||
                !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase())) {

            throw new IllegalArgumentException(
                    "Only JPEG and PNG images are allowed"
            );
        }

        byte[] imageData = file.getBytes();

        boolean isJpeg = imageData.length >= 3
                && (imageData[0] & 0xFF) == 0xFF
                && (imageData[1] & 0xFF) == 0xD8
                && (imageData[2] & 0xFF) == 0xFF;

        boolean isPng = imageData.length >= 8
                && (imageData[0] & 0xFF) == 0x89
                && imageData[1] == 0x50
                && imageData[2] == 0x4E
                && imageData[3] == 0x47
                && imageData[4] == 0x0D
                && imageData[5] == 0x0A
                && imageData[6] == 0x1A
                && imageData[7] == 0x0A;

        if ((!isJpeg && !isPng)
                || (isJpeg && !"image/jpeg".equalsIgnoreCase(contentType))
                || (isPng && !"image/png".equalsIgnoreCase(contentType))) {

            throw new IllegalArgumentException(
                    "File content does not match its image type"
            );
        }

        try (ImageInputStream input = ImageIO.createImageInputStream(
                new ByteArrayInputStream(imageData))) {

            if (input == null) {
                throw new IllegalArgumentException("Invalid image data");
            }

            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);

            if (!readers.hasNext()) {
                throw new IllegalArgumentException(
                        "Unsupported or invalid image"
                );
            }

            ImageReader reader = readers.next();

            try {
                reader.setInput(input, true, true);

                int width = reader.getWidth(0);
                int height = reader.getHeight(0);

                if (width <= 0 || height <= 0
                        || width > MAX_DIMENSION
                        || height > MAX_DIMENSION
                        || (long) width * height > MAX_PIXELS) {

                    throw new IllegalArgumentException(
                            "Image dimensions are too large"
                    );
                }

                BufferedImage image = reader.read(0);

                if (image == null) {
                    throw new IllegalArgumentException(
                            "Invalid image data"
                    );
                }

            } finally {
                reader.dispose();
            }
        }
    }

    public String generateChecksum(byte[] imageData) {

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(imageData);

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "Unable to generate image checksum",
                    exception
            );
        }
    }

    public byte[] generateThumbnail(byte[] imageData)
            throws IOException {

        BufferedImage originalImage = ImageIO.read(
                new ByteArrayInputStream(imageData)
        );

        if (originalImage == null) {
            throw new IllegalArgumentException("Invalid image data");
        }

        ByteArrayOutputStream outputStream =
                new ByteArrayOutputStream();

        Thumbnails.of(originalImage)
                .size(400, 400)
                .outputFormat("jpg")
                .toOutputStream(outputStream);

        return outputStream.toByteArray();
    }
}
