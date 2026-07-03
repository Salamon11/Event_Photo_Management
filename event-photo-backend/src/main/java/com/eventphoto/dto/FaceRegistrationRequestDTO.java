package com.eventphoto.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FaceRegistrationRequestDTO {

    @NotNull(message = "Registration ID cannot be null")
    private UUID registrationId;

    @NotBlank(message = "Reference photo URL cannot be blank")
    private String referencePhotoUrl;

    @NotNull(message = "Image data cannot be null")
    private byte[] imageData;
}