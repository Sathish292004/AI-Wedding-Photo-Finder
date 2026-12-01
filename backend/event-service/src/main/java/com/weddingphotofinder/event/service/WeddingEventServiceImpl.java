
package com.weddingphotofinder.event.service;

import com.weddingphotofinder.event.dto.CreateEventRequest;
import com.weddingphotofinder.event.dto.EventResponse;
import com.weddingphotofinder.event.entity.EventStatus;
import com.weddingphotofinder.event.entity.WeddingEvent;
import com.weddingphotofinder.event.repository.WeddingEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class WeddingEventServiceImpl implements WeddingEventService {

    private final WeddingEventRepository eventRepository;

    public WeddingEventServiceImpl(WeddingEventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    @Override
    public EventResponse createEvent(
            CreateEventRequest request,
            UUID photographerId
    ) {
        WeddingEvent event = new WeddingEvent();

        event.setPhotographerId(photographerId);
        event.setEventName(request.eventName().trim());
        event.setDescription(request.description());
        event.setEventDate(request.eventDate());
        event.setVenue(request.venue().trim());
        event.setStatus(EventStatus.UPCOMING);

        WeddingEvent savedEvent = eventRepository.save(event);

        return mapToResponse(savedEvent);
    }

    @Override
    @Transactional(readOnly = true)
    public List<EventResponse> getPhotographerEvents(UUID photographerId) {
        return eventRepository.findByPhotographerId(photographerId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public EventResponse getEventById(UUID eventId, UUID photographerId) {
        WeddingEvent event = eventRepository
                .findByIdAndPhotographerId(eventId, photographerId)
                .orElseThrow(() ->
                        new RuntimeException("Event not found"));

        return mapToResponse(event);
    }

    private EventResponse mapToResponse(WeddingEvent event) {
        return new EventResponse(
                event.getId(),
                event.getPhotographerId(),
                event.getEventName(),
                event.getDescription(),
                event.getEventDate(),
                event.getVenue(),
                event.getStatus(),
                event.getCreatedAt(),
                event.getUpdatedAt()
        );
    }
}
