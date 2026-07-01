package com.eventphoto.dto;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PhotoUpdateRequestDTO {

    @Size(max = 500, message = "Caption must not exceed 500 characters")
    private String caption;
}
