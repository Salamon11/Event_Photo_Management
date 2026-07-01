package com.eventphoto.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GuestRegistrationResponseDTO {

    private UUID registrationId;
    private UUID eventId;
    private String eventName;
    private UUID userId;
    private String guestName;
    private String email;
    private String profilePicture;
    private LocalDateTime registeredAt;
}
