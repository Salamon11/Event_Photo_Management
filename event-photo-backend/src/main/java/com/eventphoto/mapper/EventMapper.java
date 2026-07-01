package com.eventphoto.mapper;

import com.eventphoto.dto.EventRequestDTO;
import com.eventphoto.dto.EventResponseDTO;
import com.eventphoto.entity.Event;
import org.springframework.stereotype.Component;

@Component
public class EventMapper {

    public Event toEntity(EventRequestDTO dto) {
        return Event.builder()
                .eventName(dto.getEventName())
                .description(dto.getDescription())
                .eventDate(dto.getEventDate())
                .venue(dto.getVenue())
                .organizerName(dto.getOrganizerName())
                .build();
    }

    public void updateEntity(Event event, EventRequestDTO dto) {
        event.setEventName(dto.getEventName());
        event.setDescription(dto.getDescription());
        event.setEventDate(dto.getEventDate());
        event.setVenue(dto.getVenue());
        event.setOrganizerName(dto.getOrganizerName());
    }

    public EventResponseDTO toResponseDTO(Event event) {
        return EventResponseDTO.builder()
                .eventId(event.getEventId())
                .eventName(event.getEventName())
                .description(event.getDescription())
                .eventDate(event.getEventDate())
                .venue(event.getVenue())
                .organizerName(event.getOrganizerName())
                .createdBy(event.getCreatedBy())
                .createdAt(event.getCreatedAt())
                .updatedAt(event.getUpdatedAt())
                .build();
    }
}
