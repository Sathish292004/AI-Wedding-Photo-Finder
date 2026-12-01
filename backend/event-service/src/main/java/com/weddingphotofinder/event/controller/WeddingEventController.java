
package com.weddingphotofinder.event.controller;

import com.weddingphotofinder.event.dto.CreateEventRequest;
import com.weddingphotofinder.event.dto.EventResponse;
import com.weddingphotofinder.event.service.WeddingEventService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/events")
public class WeddingEventController {

    private final WeddingEventService eventService;

    public WeddingEventController(WeddingEventService eventService) {
        this.eventService = eventService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EventResponse createEvent(
            @Valid @RequestBody CreateEventRequest request,
            Authentication authentication) {

        UUID photographerId = getUserId(authentication);

        return eventService.createEvent(request, photographerId);
    }

    @GetMapping
    public List<EventResponse> getMyEvents(Authentication authentication) {

        UUID photographerId = getUserId(authentication);

        return eventService.getPhotographerEvents(photographerId);
    }

    @GetMapping("/{eventId}")
    public EventResponse getEventById(
            @PathVariable UUID eventId,
            Authentication authentication) {

        UUID photographerId = getUserId(authentication);

        return eventService.getEventById(eventId, photographerId);
    }

    private UUID getUserId(Authentication authentication) {
        return UUID.fromString(authentication.getName());
    }
}
