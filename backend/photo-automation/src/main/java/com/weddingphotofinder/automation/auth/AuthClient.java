
package com.weddingphotofinder.automation.auth;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

public class AuthClient {

    private static final String LOGIN_URL =
            "http://localhost:8081/api/v1/auth/login";

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public AuthClient() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();

        this.objectMapper = new ObjectMapper();
    }

    public LoginResponse login(String email, String password)
            throws IOException, InterruptedException {

        String requestBody = objectMapper.writeValueAsString(
                Map.of(
                        "email", email,
                        "password", password
                )
        );

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(LOGIN_URL))
                .timeout(Duration.ofSeconds(20))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        HttpResponse<String> response = httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        if (response.statusCode() != 200) {
            throw new IOException(
                    "Login failed. HTTP status: " + response.statusCode()
            );
        }

        LoginResponse loginResponse =
                objectMapper.readValue(
                        response.body(),
                        LoginResponse.class
                );

        if (loginResponse.accessToken() == null
                || loginResponse.accessToken().isBlank()) {
            throw new IOException("Login response did not contain an access token.");
        }

        if (!"PHOTOGRAPHER".equalsIgnoreCase(loginResponse.role())) {
            throw new IOException("Only photographer accounts can use this application.");
        }

        return loginResponse;
    }
}
