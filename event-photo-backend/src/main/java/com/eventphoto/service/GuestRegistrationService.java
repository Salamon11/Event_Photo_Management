package com.eventphoto.service;

import com.eventphoto.dto.GuestRegistrationResponseDTO;
import com.eventphoto.dto.PageResponse;
import com.eventphoto.entity.Event;
import com.eventphoto.entity.GuestRegistration;
import com.eventphoto.entity.User;
import com.eventphoto.exception.ResourceNotFoundException;
import com.eventphoto.mapper.PhotoMapper;
import com.eventphoto.repository.EventRepository;
import com.eventphoto.repository.GuestRegistrationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class GuestRegistrationService {

    private static final Logger log = LoggerFactory.getLogger(GuestRegistrationService.class);

    private final GuestRegistrationRepository guestRegistrationRepository;
    private final EventRepository eventRepository;
    private final PhotoMapper photoMapper;

    public GuestRegistrationService(GuestRegistrationRepository guestRegistrationRepository,
                                    EventRepository eventRepository,
                                    PhotoMapper photoMapper) {
        this.guestRegistrationRepository = guestRegistrationRepository;
        this.eventRepository = eventRepository;
        this.photoMapper = photoMapper;
    }

    @Transactional
    public GuestRegistration registerGuest(Event event, User user) {
        if (guestRegistrationRepository.existsByEvent_EventIdAndUser_UserId(event.getEventId(), user.getUserId())) {
            return guestRegistrationRepository.findByEvent_EventIdAndUser_UserId(event.getEventId(), user.getUserId())
                    .orElseThrow(() -> new ResourceNotFoundException("Guest registration not found"));
        }

        GuestRegistration registration = GuestRegistration.builder()
                .event(event)
                .user(user)
                .guestName(user.getName())
                .email(user.getEmail())
                .profilePicture(user.getProfilePicture())
                .build();

        GuestRegistration saved = guestRegistrationRepository.save(registration);
        log.info("Guest {} registered for event {}", user.getEmail(), event.getEventId());
        return saved;
    }

    @Transactional(readOnly = true)
    public List<GuestRegistrationResponseDTO> getRegistrationsForUser(UUID userId) {
        return guestRegistrationRepository.findByUserIdWithEvent(userId).stream()
                .map(photoMapper::toRegistrationResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<GuestRegistrationResponseDTO> getRegistrationsByEvent(UUID eventId, String search, int page, int size) {
        eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + eventId));

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "registeredAt"));
        Page<GuestRegistration> result = guestRegistrationRepository.findByEventIdWithSearch(eventId, search, pageable);
        return toPageResponse(result);
    }

    @Transactional(readOnly = true)
    public PageResponse<GuestRegistrationResponseDTO> getAllRegistrations(String search, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "registeredAt"));
        Page<GuestRegistration> result = guestRegistrationRepository.findAllWithSearch(search, pageable);
        return toPageResponse(result);
    }

    @Transactional(readOnly = true)
    public boolean isRegisteredForEvent(UUID eventId, UUID userId) {
        return guestRegistrationRepository.existsByEvent_EventIdAndUser_UserId(eventId, userId);
    }

    private PageResponse<GuestRegistrationResponseDTO> toPageResponse(Page<GuestRegistration> page) {
        return PageResponse.<GuestRegistrationResponseDTO>builder()
                .content(page.getContent().stream().map(photoMapper::toRegistrationResponse).toList())
                .page(page.getNumber())
                .size(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .first(page.isFirst())
                .last(page.isLast())
                .build();
    }
}
