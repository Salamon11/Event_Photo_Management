package com.eventphoto.mapper;

import com.eventphoto.dto.GuestRegistrationResponseDTO;
import com.eventphoto.dto.PhotoResponseDTO;
import com.eventphoto.dto.TaggedGuestDTO;
import com.eventphoto.entity.GuestRegistration;
import com.eventphoto.entity.Photo;
import com.eventphoto.entity.PhotoGuestMapping;
import com.eventphoto.entity.User;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
public class PhotoMapper {

    public PhotoResponseDTO toResponse(Photo photo, List<PhotoGuestMapping> mappings, UUID currentUserId) {
        List<TaggedGuestDTO> taggedGuests = mappings.stream()
                .map(this::toTaggedGuest)
                .toList();

        boolean isTagged = currentUserId != null && mappings.stream()
                .anyMatch(m -> m.getUser().getUserId().equals(currentUserId));

        return PhotoResponseDTO.builder()
                .photoId(photo.getPhotoId())
                .eventId(photo.getEvent().getEventId())
                .eventName(photo.getEvent().getEventName())
                .fileName(photo.getFileName())
                .originalFileName(photo.getOriginalFileName())
                .mimeType(photo.getMimeType())
                .fileSize(photo.getFileSize())
                .caption(photo.getCaption())
                .uploadedBy(photo.getUploadedBy())
                .thumbnailUrl("/api/photos/" + photo.getPhotoId() + "/thumbnail")
                .downloadUrl("/api/photos/" + photo.getPhotoId() + "/download")
                .createdAt(photo.getCreatedAt())
                .updatedAt(photo.getUpdatedAt())
                .taggedGuests(taggedGuests)
                .tagged(isTagged)
                .build();
    }

    public GuestRegistrationResponseDTO toRegistrationResponse(GuestRegistration registration) {
        return GuestRegistrationResponseDTO.builder()
                .registrationId(registration.getRegistrationId())
                .eventId(registration.getEvent().getEventId())
                .eventName(registration.getEvent().getEventName())
                .userId(registration.getUser().getUserId())
                .guestName(registration.getGuestName())
                .email(registration.getEmail())
                .profilePicture(registration.getProfilePicture())
                .registeredAt(registration.getRegisteredAt())
                .build();
    }

    public TaggedGuestDTO toTaggedGuest(PhotoGuestMapping mapping) {
        User user = mapping.getUser();
        return TaggedGuestDTO.builder()
                .userId(user.getUserId())
                .name(user.getName())
                .email(user.getEmail())
                .profilePicture(user.getProfilePicture())
                .build();
    }

    public TaggedGuestDTO toTaggedGuest(User user) {
        return TaggedGuestDTO.builder()
                .userId(user.getUserId())
                .name(user.getName())
                .email(user.getEmail())
                .profilePicture(user.getProfilePicture())
                .build();
    }
}
