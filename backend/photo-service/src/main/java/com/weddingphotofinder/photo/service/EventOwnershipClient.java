package com.weddingphotofinder.photo.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Component
public class EventOwnershipClient {

    private final RestClient restClient;

    public EventOwnershipClient(
            @Value("${event-service.base-url}") String eventServiceUrl) {

        this.restClient = RestClient.builder()
                .baseUrl(eventServiceUrl)
                .build();
    }

    public void verifyOwnership(UUID eventId, String token) {

        try {
            restClient.get()
                    .uri("/api/v1/events/{eventId}", eventId)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .retrieve()
                    .toBodilessEntity();

        } catch (RestClientResponseException exception) {

            if (exception.getStatusCode().value() == 404
                    || exception.getStatusCode().value() == 403) {

                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You do not own this wedding event"
                );
            }

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to verify event ownership"
            );
        }
    }
}