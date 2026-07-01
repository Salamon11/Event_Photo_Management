package com.eventphoto.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PhotoGuestTagRequestDTO {

    @NotEmpty(message = "At least one guest must be selected for tagging")
    private List<UUID> userIds;
}
