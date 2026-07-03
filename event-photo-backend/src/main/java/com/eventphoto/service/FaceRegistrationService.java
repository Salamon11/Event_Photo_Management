package com.eventphoto.service;

import com.eventphoto.dto.FaceRegistrationRequestDTO;
import com.eventphoto.dto.FaceRegistrationResponseDTO;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

public interface FaceRegistrationService {

    FaceRegistrationResponseDTO registerFace(FaceRegistrationRequestDTO requestDTO);

    FaceRegistrationResponseDTO updateReferencePhoto(UUID registrationId, MultipartFile file);

    FaceRegistrationResponseDTO saveGoogleProfilePhoto(UUID registrationId, String photoUrl);

    FaceRegistrationResponseDTO getRegistrationStatus(UUID registrationId);

    byte[] generateFaceEmbedding(byte[] imageData) throws Exception;

    void validateImageRequirements(MultipartFile file) throws Exception;

    void validateImageRequirements(byte[] imageData) throws Exception;
}