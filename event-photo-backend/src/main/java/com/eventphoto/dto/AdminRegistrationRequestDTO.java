package com.eventphoto.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AdminRegistrationRequestDTO(
    @Schema(example = "Admin User")
    @NotBlank @Size(min = 2, max = 150)
    String name,

    @Schema(example = "admin@example.com")
    @NotBlank @Email
    String email,

    @Schema(example = "securePassword123!")
    @NotBlank @Size(min = 8)
    String password
){}