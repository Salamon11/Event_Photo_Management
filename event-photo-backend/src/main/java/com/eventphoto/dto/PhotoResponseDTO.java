package com.eventphoto.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PhotoResponseDTO {

    private UUID photoId;
    private UUID eventId;
    private String eventName;
    private String fileName;
    private String originalFileName;
    private String mimeType;
    private Long fileSize;
    private String caption;
    private String uploadedBy;
    private String thumbnailUrl;
    private String downloadUrl;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<TaggedGuestDTO> taggedGuests;
    private boolean tagged;
}
