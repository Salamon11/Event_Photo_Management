package com.eventphoto.dto;

import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FaceRegistrationResponseDTO {

    private UUID faceRegistrationId;
    private UUID registrationId;
    private String referencePhotoUrl;
    private String registrationStatus;
    private boolean isActive;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}