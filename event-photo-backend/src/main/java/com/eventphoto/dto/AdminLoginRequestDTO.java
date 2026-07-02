package com.eventphoto.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record AdminLoginRequestDTO(
    @Schema(example = "admin@example.com")
    @NotBlank @Email
    String email,

    @Schema(example = "securePassword123!")
    @NotBlank
    String password
) { }
