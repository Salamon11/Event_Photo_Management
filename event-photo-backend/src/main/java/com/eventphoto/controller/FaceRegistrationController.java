package com.eventphoto.controller;

import com.eventphoto.dto.FaceRegistrationRequestDTO;
import com.eventphoto.dto.FaceRegistrationResponseDTO;
import com.eventphoto.service.FaceRegistrationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import com.eventphoto.security.UserPrincipal;

import java.util.UUID;

@RestController
@RequestMapping("/api/face-registration")
@Tag(name = "Face Registration", description = "Face recognition registration APIs")
@RequiredArgsConstructor
public class FaceRegistrationController {

    private final FaceRegistrationService faceRegistrationService;

    @PostMapping("/register")
    @Operation(summary = "Register face with reference photo")
    public ResponseEntity<FaceRegistrationResponseDTO> registerFace(
            @RequestBody FaceRegistrationRequestDTO requestDTO) {
        return ResponseEntity.ok(faceRegistrationService.registerFace(requestDTO));
    }

    @PostMapping("/update-photo/{registrationId}")
    @Operation(summary = "Update reference photo for face registration")
    public ResponseEntity<FaceRegistrationResponseDTO> updateReferencePhoto(
            @PathVariable UUID registrationId,
            @RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(faceRegistrationService.updateReferencePhoto(registrationId, file));
    }

    @PostMapping("/google-photo/{registrationId}")
    @Operation(summary = "Save Google profile photo for face registration")
    public ResponseEntity<FaceRegistrationResponseDTO> saveGoogleProfilePhoto(
            @PathVariable UUID registrationId,
            @RequestParam String photoUrl) {
        return ResponseEntity.ok(faceRegistrationService.saveGoogleProfilePhoto(registrationId, photoUrl));
    }

    @GetMapping("/status/{registrationId}")
    @Operation(summary = "Get face registration status")
    public ResponseEntity<FaceRegistrationResponseDTO> getRegistrationStatus(
            @PathVariable UUID registrationId) {
        return ResponseEntity.ok(faceRegistrationService.getRegistrationStatus(registrationId));
    }

    @GetMapping("/me/status")
    @Operation(summary = "Get current user's face registration status")
    public ResponseEntity<FaceRegistrationResponseDTO> getMyRegistrationStatus(
            @AuthenticationPrincipal UserPrincipal principal) {
        // This would need to get the current user's registration ID
        // For now, we'll return a placeholder
        return ResponseEntity.ok(FaceRegistrationResponseDTO.builder()
                .registrationStatus("NOT_REGISTERED")
                .build());
    }
}