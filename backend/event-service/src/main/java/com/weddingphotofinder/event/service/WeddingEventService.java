
package com.weddingphotofinder.event.service;

import com.weddingphotofinder.event.dto.CreateEventRequest;
import com.weddingphotofinder.event.dto.EventResponse;

import java.util.List;
import java.util.UUID;

public interface WeddingEventService {

    EventResponse createEvent(
            CreateEventRequest request,
            UUID photographerId
    );

    List<EventResponse> getPhotographerEvents(UUID photographerId);

    EventResponse getEventById(UUID eventId, UUID photographerId);
}
