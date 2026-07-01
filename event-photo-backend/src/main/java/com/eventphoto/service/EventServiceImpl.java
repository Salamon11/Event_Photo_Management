package com.eventphoto.service;

import com.eventphoto.dto.EventRequestDTO;
import com.eventphoto.dto.EventResponseDTO;
import com.eventphoto.dto.QrTokenDTO;
import com.eventphoto.entity.Event;
import com.eventphoto.exception.ResourceNotFoundException;
import com.eventphoto.mapper.EventMapper;
import com.eventphoto.repository.EventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class EventServiceImpl implements EventService {

    private final EventRepository eventRepository;
    private final EventMapper eventMapper;
    private final QrCodeService qrCodeService;

    public EventServiceImpl(EventRepository eventRepository, EventMapper eventMapper, QrCodeService qrCodeService) {
        this.eventRepository = eventRepository;
        this.eventMapper = eventMapper;
        this.qrCodeService = qrCodeService;
    }

    @Override
    @Transactional
    public EventResponseDTO createEvent(EventRequestDTO request, String createdByEmail) {
        Event event = eventMapper.toEntity(request);
        event.setCreatedBy(createdByEmail);
        Event saved = eventRepository.save(event);

        // Every event automatically receives a unique QR code upon creation.
        QrTokenDTO qr = qrCodeService.generateQrForEvent(saved);

        EventResponseDTO response = eventMapper.toResponseDTO(saved);
        response.setQrCodeUrl(qr.getQrImageBase64());
        response.setCheckInUrl(qr.getCheckInUrl());
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public EventResponseDTO getEventById(UUID eventId) {
        Event event = findEventOrThrow(eventId);
        EventResponseDTO response = eventMapper.toResponseDTO(event);
        enrichWithQr(response, eventId);
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public List<EventResponseDTO> getAllEvents() {
        return eventRepository.findAll().stream()
                .map(eventMapper::toResponseDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public EventResponseDTO updateEvent(UUID eventId, EventRequestDTO request) {
        Event event = findEventOrThrow(eventId);
        eventMapper.updateEntity(event, request);
        Event updated = eventRepository.save(event);
        EventResponseDTO response = eventMapper.toResponseDTO(updated);
        enrichWithQr(response, eventId);
        return response;
    }

    @Override
    @Transactional
    public void deleteEvent(UUID eventId) {
        Event event = findEventOrThrow(eventId);
        eventRepository.delete(event);
    }

    private Event findEventOrThrow(UUID eventId) {
        return eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + eventId));
    }

    private void enrichWithQr(EventResponseDTO response, UUID eventId) {
        try {
            QrTokenDTO qr = qrCodeService.getQrForEvent(eventId);
            response.setQrCodeUrl(qr.getQrImageBase64());
            response.setCheckInUrl(qr.getCheckInUrl());
        } catch (ResourceNotFoundException ignored) {
            // Event has no QR yet (should not normally happen).
        }
    }
}
