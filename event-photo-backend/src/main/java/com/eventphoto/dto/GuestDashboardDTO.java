package com.eventphoto.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GuestDashboardDTO {

    private UserDTO profile;
    private List<GuestRegistrationResponseDTO> registeredEvents;
    private List<PhotoResponseDTO> taggedPhotos;
    private long totalTaggedPhotos;
}
