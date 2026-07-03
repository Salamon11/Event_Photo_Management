package com.eventphoto.service;

import com.eventphoto.dto.FaceRegistrationRequestDTO;
import com.eventphoto.dto.FaceRegistrationResponseDTO;
import com.eventphoto.entity.FaceRegistration;
import com.eventphoto.entity.GuestRegistration;
import com.eventphoto.exception.ResourceNotFoundException;
import com.eventphoto.repository.FaceRegistrationRepository;
import com.eventphoto.repository.GuestRegistrationRepository;
import com.eventphoto.storage.FileStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class FaceRegistrationServiceImpl implements FaceRegistrationService {

    private final FaceRegistrationRepository faceRegistrationRepository;
    private final GuestRegistrationRepository guestRegistrationRepository;
    private final FileStorageService fileStorageService;
    private final FaceRecognitionClient faceRecognitionClient;

    @Value("${app.face-registration.storage-path:./face-registration}")
    private String faceRegistrationStoragePath;

    @Override
    @Transactional
    public FaceRegistrationResponseDTO registerFace(FaceRegistrationRequestDTO requestDTO) {
        // Validate the guest registration exists
        GuestRegistration guestRegistration = guestRegistrationRepository.findById(requestDTO.getRegistrationId())
                .orElseThrow(() -> new ResourceNotFoundException("Guest registration not found"));

        // Validate image requirements
        validateImageRequirements(requestDTO.getImageData());

        // Generate face embedding
        byte[] faceEmbedding = generateFaceEmbedding(requestDTO.getImageData());

        // Save reference photo
        String photoUrl = saveReferencePhoto(requestDTO.getRegistrationId(), requestDTO.getImageData());

        // Create face registration
        FaceRegistration faceRegistration = FaceRegistration.builder()
                .guestRegistration(guestRegistration)
                .referencePhotoUrl(photoUrl)
                .faceEmbedding(faceEmbedding)
                .isActive(true)
                .registrationStatus(FaceRegistration.RegistrationStatus.COMPLETED)
                .build();

        FaceRegistration savedRegistration = faceRegistrationRepository.save(faceRegistration);

        return mapToResponseDTO(savedRegistration);
    }

    @Override
    @Transactional
    public FaceRegistrationResponseDTO updateReferencePhoto(UUID registrationId, MultipartFile file) {
        // Validate image requirements
        validateImageRequirements(file);

        // Get existing face registration
        FaceRegistration existingRegistration = faceRegistrationRepository
                .findByGuestRegistration_RegistrationIdAndIsActiveTrue(registrationId)
                .orElseThrow(() -> new ResourceNotFoundException("Face registration not found"));

        try {
            // Generate new face embedding
            byte[] imageData = file.getBytes();
            byte[] faceEmbedding = generateFaceEmbedding(imageData);

            // Save new reference photo
            String photoUrl = saveReferencePhoto(registrationId, imageData);

            // Update existing registration
            existingRegistration.setReferencePhotoUrl(photoUrl);
            existingRegistration.setFaceEmbedding(faceEmbedding);
            existingRegistration.setRegistrationStatus(FaceRegistration.RegistrationStatus.COMPLETED);

            FaceRegistration updatedRegistration = faceRegistrationRepository.save(existingRegistration);

            return mapToResponseDTO(updatedRegistration);
        } catch (IOException e) {
            throw new RuntimeException("Failed to update reference photo", e);
        }
    }

    @Override
    @Transactional
    public FaceRegistrationResponseDTO saveGoogleProfilePhoto(UUID registrationId, String photoUrl) {
        // Validate the guest registration exists
        GuestRegistration guestRegistration = guestRegistrationRepository.findById(registrationId)
                .orElseThrow(() -> new ResourceNotFoundException("Guest registration not found"));

        try {
            // Download the Google profile photo
            byte[] imageData = downloadImageFromUrl(photoUrl);

            // Validate image requirements
            validateImageRequirements(imageData);

            // Generate face embedding
            byte[] faceEmbedding = generateFaceEmbedding(imageData);

            // Save reference photo
            String savedPhotoUrl = saveReferencePhoto(registrationId, imageData);

            // Create face registration
            FaceRegistration faceRegistration = FaceRegistration.builder()
                    .guestRegistration(guestRegistration)
                    .referencePhotoUrl(savedPhotoUrl)
                    .faceEmbedding(faceEmbedding)
                    .isActive(true)
                    .registrationStatus(FaceRegistration.RegistrationStatus.COMPLETED)
                    .build();

            FaceRegistration savedRegistration = faceRegistrationRepository.save(faceRegistration);

            return mapToResponseDTO(savedRegistration);
        } catch (Exception e) {
            throw new RuntimeException("Failed to save Google profile photo", e);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public FaceRegistrationResponseDTO getRegistrationStatus(UUID registrationId) {
        return faceRegistrationRepository.findByGuestRegistration_RegistrationIdAndIsActiveTrue(registrationId)
                .map(this::mapToResponseDTO)
                .orElseGet(() -> FaceRegistrationResponseDTO.builder()
                        .registrationId(registrationId)
                        .registrationStatus("NOT_REGISTERED")
                        .build());
    }

    @Override
    public byte[] generateFaceEmbedding(byte[] imageData) throws Exception {
        try {
            return faceRecognitionClient.generateFaceEmbedding(imageData);
        } catch (Exception e) {
            log.error("Failed to generate face embedding", e);
            throw new Exception("Failed to generate face embedding: " + e.getMessage());
        }
    }

    @Override
    public void validateImageRequirements(MultipartFile file) throws Exception {
        if (file == null || file.isEmpty()) {
            throw new Exception("No image file provided");
        }

        String contentType = file.getContentType();
        if (contentType == null ||
            (!contentType.equalsIgnoreCase("image/jpeg") &&
             !contentType.equalsIgnoreCase("image/jpg") &&
             !contentType.equalsIgnoreCase("image/png"))) {
            throw new Exception("Unsupported file type. Only JPG, JPEG, and PNG are supported");
        }

        // Check file size (max 5MB)
        if (file.getSize() > 5 * 1024 * 1024) {
            throw new Exception("File size exceeds maximum limit of 5MB");
        }

        // Validate image content
        validateImageRequirements(file.getBytes());
    }

    @Override
    public void validateImageRequirements(byte[] imageData) throws Exception {
        if (imageData == null || imageData.length == 0) {
            throw new Exception("No image data provided");
        }

        try {
            // Check if it's a valid image
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(imageData));
            if (image == null) {
                throw new Exception("Invalid image format");
            }

            // Validate face detection requirements
            validateFaceDetectionRequirements(imageData);
        } catch (IOException e) {
            throw new Exception("Failed to validate image: " + e.getMessage());
        }
    }

    private void validateFaceDetectionRequirements(byte[] imageData) throws Exception {
        try {
            // Call face recognition service to validate face requirements
            faceRecognitionClient.validateFaceRequirements(imageData);
        } catch (Exception e) {
            throw new Exception("Face validation failed: " + e.getMessage());
        }
    }

    private String saveReferencePhoto(UUID registrationId, byte[] imageData) {
        String filename = "face-ref-" + registrationId + "-" + System.currentTimeMillis() + ".jpg";
        return fileStorageService.storeFile(imageData, filename, faceRegistrationStoragePath);
    }

    private byte[] downloadImageFromUrl(String photoUrl) throws IOException {
        // Implementation to download image from URL
        // This would use a HTTP client to fetch the image
        // For now, we'll return a placeholder
        return new byte[0];
    }

    private FaceRegistrationResponseDTO mapToResponseDTO(FaceRegistration faceRegistration) {
        return FaceRegistrationResponseDTO.builder()
                .faceRegistrationId(faceRegistration.getFaceRegistrationId())
                .registrationId(faceRegistration.getGuestRegistration().getRegistrationId())
                .referencePhotoUrl(faceRegistration.getReferencePhotoUrl())
                .registrationStatus(faceRegistration.getRegistrationStatus().name())
                .isActive(faceRegistration.isActive())
                .createdAt(faceRegistration.getCreatedAt())
                .updatedAt(faceRegistration.getUpdatedAt())
                .build();
    }
}