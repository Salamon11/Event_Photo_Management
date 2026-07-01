package com.eventphoto.service;

import com.eventphoto.dto.DashboardStatsDTO;
import com.eventphoto.dto.GuestDashboardDTO;
import com.eventphoto.dto.PageResponse;
import com.eventphoto.dto.PhotoResponseDTO;
import com.eventphoto.dto.UserDTO;
import com.eventphoto.repository.EventRepository;
import com.eventphoto.repository.GuestRegistrationRepository;
import com.eventphoto.repository.PhotoGuestMappingRepository;
import com.eventphoto.repository.PhotoRepository;
import com.eventphoto.security.UserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class DashboardService {

    private final EventRepository eventRepository;
    private final GuestRegistrationRepository guestRegistrationRepository;
    private final PhotoRepository photoRepository;
    private final PhotoGuestMappingRepository photoGuestMappingRepository;
    private final GuestRegistrationService guestRegistrationService;
    private final PhotoService photoService;
    private final UserService userService;

    public DashboardService(EventRepository eventRepository,
                            GuestRegistrationRepository guestRegistrationRepository,
                            PhotoRepository photoRepository,
                            PhotoGuestMappingRepository photoGuestMappingRepository,
                            GuestRegistrationService guestRegistrationService,
                            PhotoService photoService,
                            UserService userService) {
        this.eventRepository = eventRepository;
        this.guestRegistrationRepository = guestRegistrationRepository;
        this.photoRepository = photoRepository;
        this.photoGuestMappingRepository = photoGuestMappingRepository;
        this.guestRegistrationService = guestRegistrationService;
        this.photoService = photoService;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public DashboardStatsDTO getAdminStats() {
        return DashboardStatsDTO.builder()
                .totalEvents(eventRepository.count())
                .totalGuests(guestRegistrationRepository.count())
                .totalPhotos(photoRepository.count())
                .taggedPhotos(photoGuestMappingRepository.countDistinctTaggedPhotos())
                .build();
    }

    @Transactional(readOnly = true)
    public GuestDashboardDTO getGuestDashboard(UserPrincipal principal, String search, int page, int size) {
        UserDTO profile = userService.getCurrentUserProfile(principal.getEmail());
        PageResponse<PhotoResponseDTO> taggedPhotos = photoService.getTaggedPhotosForUser(
                principal.getUserId(), search, page, size);

        return GuestDashboardDTO.builder()
                .profile(profile)
                .registeredEvents(guestRegistrationService.getRegistrationsForUser(principal.getUserId()))
                .taggedPhotos(taggedPhotos.getContent())
                .totalTaggedPhotos(taggedPhotos.getTotalElements())
                .build();
    }
}
