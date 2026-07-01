package com.eventphoto.service;

import com.eventphoto.dto.EventRequestDTO;
import com.eventphoto.dto.EventResponseDTO;

import java.util.List;
import java.util.UUID;

public interface EventService {
    EventResponseDTO createEvent(EventRequestDTO request, String createdByEmail);
    EventResponseDTO getEventById(UUID eventId);
    List<EventResponseDTO> getAllEvents();
    EventResponseDTO updateEvent(UUID eventId, EventRequestDTO request);
    void deleteEvent(UUID eventId);
}
