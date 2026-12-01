package com.weddingphotofinder.automation.event;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

public class EventClient {

    private static final String EVENTS_URL =
            "http://localhost:8084/api/v1/events";

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public EventClient() {

        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();

        this.objectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule());
    }

    public List<EventResponse> getPhotographerEvents(String accessToken)
            throws IOException, InterruptedException {

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(EVENTS_URL))
                .timeout(Duration.ofSeconds(20))
                .header("Authorization", "Bearer " + accessToken)
                .header("Accept", "application/json")
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        if (response.statusCode() == 401) {
            throw new IOException("Session expired or invalid JWT.");
        }

        if (response.statusCode() == 403) {
            throw new IOException("You are not authorized to access these events.");
        }

        if (response.statusCode() != 200) {
            throw new IOException(
                    "Failed to fetch events. HTTP status: "
                            + response.statusCode()
            );
        }

        return objectMapper.readValue(
                response.body(),
                new TypeReference<List<EventResponse>>() {}
        );
    }
}
