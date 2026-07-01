package com.eventphoto.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QrTokenDTO {
    private UUID qrId;
    private UUID eventId;
    private String token;
    private String qrImageBase64;
    private String checkInUrl;
    private boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime expiresAt;
}
