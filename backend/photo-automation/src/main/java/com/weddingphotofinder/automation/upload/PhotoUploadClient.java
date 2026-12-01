
package com.weddingphotofinder.automation.upload;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.UUID;

public class PhotoUploadClient {

    private static final String GATEWAY_URL =
            "http://localhost:8080/api/v1/photos/events/";

    private final HttpClient httpClient;

    public PhotoUploadClient() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
    }

    public void uploadPhoto(
            Path photoPath,
            UUID eventId,
            String accessToken
    ) throws IOException, InterruptedException {

        String boundary = "----WeddingPhotoFinder" + UUID.randomUUID();

        String fileName = photoPath.getFileName().toString();
        String contentType = Files.probeContentType(photoPath);

        if (contentType == null) {
            contentType = "application/octet-stream";
        }

        String multipartHeader =
                "--" + boundary + "\r\n"
                        + "Content-Disposition: form-data; name=\"file\"; filename=\""
                        + fileName + "\"\r\n"
                        + "Content-Type: " + contentType + "\r\n\r\n";

        String multipartFooter = "\r\n--" + boundary + "--\r\n";

        byte[] fileBytes = Files.readAllBytes(photoPath);

        byte[] headerBytes = multipartHeader.getBytes(
                java.nio.charset.StandardCharsets.UTF_8
        );

        byte[] footerBytes = multipartFooter.getBytes(
                java.nio.charset.StandardCharsets.UTF_8
        );

        byte[] body = new byte[
                headerBytes.length + fileBytes.length + footerBytes.length
                ];

        System.arraycopy(
                headerBytes, 0, body, 0, headerBytes.length
        );

        System.arraycopy(
                fileBytes, 0, body, headerBytes.length, fileBytes.length
        );

        System.arraycopy(
                footerBytes,
                0,
                body,
                headerBytes.length + fileBytes.length,
                footerBytes.length
        );

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(GATEWAY_URL + eventId))
                .timeout(Duration.ofMinutes(2))
                .header("Authorization", "Bearer " + accessToken)
                .header(
                        "Content-Type",
                        "multipart/form-data; boundary=" + boundary
                )
                .POST(HttpRequest.BodyPublishers.ofByteArray(body))
                .build();

        HttpResponse<String> response = httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        if (response.statusCode() != 200
                && response.statusCode() != 201) {

            throw new IOException(
                    "Photo upload failed. HTTP status: "
                            + response.statusCode()
                            + ". Response: "
                            + response.body()
            );
        }

        System.out.println("Photo uploaded successfully: " + fileName);
    }
}
