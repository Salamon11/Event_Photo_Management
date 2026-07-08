package com.eventphoto.service;

import com.eventphoto.dto.PageResponse;
import com.eventphoto.dto.PhotoGuestTagRequestDTO;
import com.eventphoto.dto.PhotoResponseDTO;
import com.eventphoto.dto.PhotoUpdateRequestDTO;
import com.eventphoto.entity.Event;
import com.eventphoto.entity.Photo;
import com.eventphoto.entity.PhotoGuestMapping;
import com.eventphoto.entity.User;
import com.eventphoto.exception.AccessDeniedException;
import com.eventphoto.exception.ResourceNotFoundException;
import com.eventphoto.mapper.PhotoMapper;
import com.eventphoto.repository.EventRepository;
import com.eventphoto.repository.PhotoGuestMappingRepository;
import com.eventphoto.repository.PhotoRepository;
import com.eventphoto.repository.UserRepository;
import com.eventphoto.security.UserPrincipal;
import com.eventphoto.storage.FileStorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Base64;

@Service
public class PhotoService {

    private static final Logger log = LoggerFactory.getLogger(PhotoService.class);

    private final PhotoRepository photoRepository;
    private final PhotoGuestMappingRepository photoGuestMappingRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final GuestRegistrationService guestRegistrationService;
    private final FileStorageService fileStorageService;
    private final PhotoMapper photoMapper;
    private final FaceRecognitionClient faceRecognitionClient;

    public PhotoService(PhotoRepository photoRepository,
                        PhotoGuestMappingRepository photoGuestMappingRepository,
                        EventRepository eventRepository,
                        UserRepository userRepository,
                        GuestRegistrationService guestRegistrationService,
                        FileStorageService fileStorageService,
                        PhotoMapper photoMapper,
                        FaceRecognitionClient faceRecognitionClient) {
        this.photoRepository = photoRepository;
        this.photoGuestMappingRepository = photoGuestMappingRepository;
        this.eventRepository = eventRepository;
        this.userRepository = userRepository;
        this.guestRegistrationService = guestRegistrationService;
        this.fileStorageService = fileStorageService;
        this.photoMapper = photoMapper;
        this.faceRecognitionClient = faceRecognitionClient;
    }

    @Transactional
    public List<PhotoResponseDTO> uploadPhotos(UUID eventId, List<MultipartFile> files, String uploadedBy) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + eventId));

        List<PhotoResponseDTO> uploaded = new ArrayList<>();
        for (MultipartFile file : files) {
            uploaded.add(savePhoto(event, file, uploadedBy));
        }
        log.info("Uploaded {} photos for event {}", uploaded.size(), eventId);
        return uploaded;
    }

    @Transactional(readOnly = true)
    public PageResponse<PhotoResponseDTO> getEventPhotos(UUID eventId, String search, int page, int size, UserPrincipal principal) {
        validateEventAccess(eventId, principal);

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Photo> photoPage = photoRepository.findByEventIdWithSearch(eventId, search, pageable);

        List<PhotoResponseDTO> content = photoPage.getContent().stream()
                .map(photo -> toResponseWithMappings(photo, principal))
                .toList();

        return PageResponse.<PhotoResponseDTO>builder()
                .content(content)
                .page(photoPage.getNumber())
                .size(photoPage.getSize())
                .totalElements(photoPage.getTotalElements())
                .totalPages(photoPage.getTotalPages())
                .first(photoPage.isFirst())
                .last(photoPage.isLast())
                .build();
    }

    @Transactional(readOnly = true)
    public PhotoResponseDTO getPhotoById(UUID photoId, UserPrincipal principal) {
        Photo photo = findPhotoOrThrow(photoId);
        validateEventAccess(photo.getEvent().getEventId(), principal);
        return toResponseWithMappings(photo, principal);
    }

    @Transactional
    public PhotoResponseDTO updatePhoto(UUID photoId, PhotoUpdateRequestDTO request) {
        Photo photo = findPhotoOrThrow(photoId);
        photo.setCaption(request.getCaption());
        Photo saved = photoRepository.save(photo);
        return toResponseWithMappings(saved, null);
    }

    @Transactional
    public void deletePhoto(UUID photoId) {
        Photo photo = findPhotoOrThrow(photoId);
        fileStorageService.delete(photo.getStoragePath());
        fileStorageService.delete(photo.getThumbnailPath());
        photoRepository.delete(photo);
        log.info("Deleted photo {}", photoId);
    }

    @Transactional
    public PhotoResponseDTO tagGuests(UUID photoId, PhotoGuestTagRequestDTO request, String taggedBy) {
        Photo photo = findPhotoOrThrow(photoId);

        for (UUID userId : request.getUserIds()) {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

            if (!guestRegistrationService.isRegisteredForEvent(photo.getEvent().getEventId(), userId)) {
                throw new IllegalArgumentException("User " + user.getEmail() + " is not registered for this event");
            }

            if (!photoGuestMappingRepository.existsByPhoto_PhotoIdAndUser_UserId(photoId, userId)) {
                PhotoGuestMapping mapping = PhotoGuestMapping.builder()
                        .photo(photo)
                        .user(user)
                        .taggedBy(taggedBy)
                        .build();
                photoGuestMappingRepository.save(mapping);
            }
        }

        return toResponseWithMappings(photo, null);
    }

    @Transactional
    public PhotoResponseDTO untagGuest(UUID photoId, UUID userId) {
        Photo photo = findPhotoOrThrow(photoId);
        photoGuestMappingRepository.deleteByPhoto_PhotoIdAndUser_UserId(photoId, userId);
        return toResponseWithMappings(photo, null);
    }

    @Transactional(readOnly = true)
    public PageResponse<PhotoResponseDTO> getTaggedPhotosForUser(UUID userId, String search, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Photo> photoPage = photoRepository.findTaggedPhotosByUserIdWithSearch(userId, search, pageable);

        List<PhotoResponseDTO> content = photoPage.getContent().stream()
                .map(photo -> toResponseWithMappings(photo, new UserPrincipal(userId, null, "GUEST")))
                .toList();

        return PageResponse.<PhotoResponseDTO>builder()
                .content(content)
                .page(photoPage.getNumber())
                .size(photoPage.getSize())
                .totalElements(photoPage.getTotalElements())
                .totalPages(photoPage.getTotalPages())
                .first(photoPage.isFirst())
                .last(photoPage.isLast())
                .build();
    }

    @Transactional(readOnly = true)
    public Resource loadPhotoFile(UUID photoId, boolean thumbnail, UserPrincipal principal) {
        Photo photo = findPhotoOrThrow(photoId);
        validatePhotoFileAccess(photo, principal);

        String path = thumbnail && photo.getThumbnailPath() != null
                ? photo.getThumbnailPath()
                : photo.getStoragePath();

        try {
            Path filePath = fileStorageService.resolvePath(path);
            Resource resource = new UrlResource(filePath.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new ResourceNotFoundException("Photo file not found");
            }
            return resource;
        } catch (MalformedURLException ex) {
            throw new ResourceNotFoundException("Photo file not found");
        }
    }

    @Transactional(readOnly = true)
    public String resolveContentType(UUID photoId, boolean thumbnail) {
        Photo photo = findPhotoOrThrow(photoId);
        if (thumbnail && photo.getThumbnailPath() != null) {
            return "image/jpeg";
        }
        return photo.getMimeType();
    }

    @Transactional(readOnly = true)
    public String resolveDownloadFileName(UUID photoId) {
        return findPhotoOrThrow(photoId).getOriginalFileName();
    }

    @Transactional(readOnly = true)
    public PageResponse<PhotoResponseDTO> getAllPhotosForAdmin(String search, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Photo> photoPage = photoRepository.findAllWithSearch(search, pageable);

        List<PhotoResponseDTO> content = photoPage.getContent().stream()
                .map(photo -> toResponseWithMappings(photo, null))
                .toList();

        return PageResponse.<PhotoResponseDTO>builder()
                .content(content)
                .page(photoPage.getNumber())
                .size(photoPage.getSize())
                .totalElements(photoPage.getTotalElements())
                .totalPages(photoPage.getTotalPages())
                .first(photoPage.isFirst())
                .last(photoPage.isLast())
                .build();
    }

    @Transactional
    public List<PhotoResponseDTO> uploadPhotosWithFaceRecognition(UUID eventId, List<MultipartFile> files, String uploadedBy) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + eventId));

        try {
            // First save all photos normally
            List<PhotoResponseDTO> uploaded = new ArrayList<>();
            List<Photo> savedPhotos = new ArrayList<>();

            for (MultipartFile file : files) {
                PhotoResponseDTO photoResponse = savePhoto(event, file, uploadedBy);
                uploaded.add(photoResponse);
                savedPhotos.add(findPhotoOrThrow(photoResponse.getPhotoId()));
            }

            // Prepare data for batch face recognition
            List<byte[]> imageDataList = new ArrayList<>();
            for (Photo photo : savedPhotos) {
                Path filePath = fileStorageService.resolvePath(photo.getStoragePath());
                byte[] imageData = java.nio.file.Files.readAllBytes(filePath);
                imageDataList.add(imageData);
            }

            // Get event-specific users with embeddings
            List<User> eventUsers = userRepository.findByEventId(eventId);
            Map<String, List<Double>> knownEmbeddings = new HashMap<>();

            for (User user : eventUsers) {
                if (user.getFaceEmbedding() != null && user.isFaceRecognitionConsent()) {
                    // Convert byte array to list of doubles
                    byte[] embeddingBytes = user.getFaceEmbedding();
                    List<Double> embeddingList = new ArrayList<>();
                    for (byte b : embeddingBytes) {
                        embeddingList.add((double) b);
                    }
                    knownEmbeddings.put(user.getUserId().toString(), embeddingList);
                }
            }

            if (!knownEmbeddings.isEmpty()) {
                // Use batch processing for face recognition
                List<Map<String, Object>> recognitionResults = faceRecognitionClient.batchProcessFaces(imageDataList, knownEmbeddings);

                // Process recognition results and tag users
                for (int i = 0; i < recognitionResults.size(); i++) {
                    Map<String, Object> result = recognitionResults.get(i);
                    if (result.get("success") != null && (Boolean) result.get("success")) {
                        processRecognitionResult(savedPhotos.get(i), result);
                    }
                }
            }

            log.info("Uploaded {} photos with face recognition for event {}", uploaded.size(), eventId);
            return uploaded;

        } catch (Exception e) {
            log.error("Error processing batch face recognition: {}", e.getMessage());
            // Return the saved photos even if face recognition failed
            return uploadPhotos(eventId, files, uploadedBy);
        }
    }

    private void processRecognitionResult(Photo photo, Map<String, Object> recognitionResult) {
        try {
            Object recognizedFacesObj = recognitionResult.get("recognized_faces");
            if (recognizedFacesObj instanceof List) {
                List<?> recognizedFacesList = (List<?>) recognizedFacesObj;
                for (Object faceObj : recognizedFacesList) {
                    if (faceObj instanceof Map) {
                        Map<?, ?> faceMap = (Map<?, ?>) faceObj;
                        String userIdStr = (String) faceMap.get("name");
                        if (userIdStr != null && !"Unknown".equals(userIdStr)) {
                            try {
                                UUID userId = UUID.fromString(userIdStr);
                                if (!photoGuestMappingRepository.existsByPhoto_PhotoIdAndUser_UserId(photo.getPhotoId(), userId)) {
                                    User user = userRepository.findById(userId)
                                            .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

                                    PhotoGuestMapping mapping = PhotoGuestMapping.builder()
                                            .photo(photo)
                                            .user(user)
                                            .taggedBy("face-recognition-system")
                                            .build();
                                    photoGuestMappingRepository.save(mapping);
                                    log.info("Auto-tagged user {} in photo {}", userId, photo.getPhotoId());
                                }
                            } catch (Exception e) {
                                log.warn("Failed to tag user {} in photo {}: {}", userIdStr, photo.getPhotoId(), e.getMessage());
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.error("Error processing recognition result for photo {}: {}", photo.getPhotoId(), e.getMessage());
        }
    }

    @Transactional
    public PhotoResponseDTO processPhotoFaceRecognition(UUID photoId) throws Exception {
        Photo photo = findPhotoOrThrow(photoId);

        // Load the photo file
        Path filePath = fileStorageService.resolvePath(photo.getStoragePath());
        byte[] imageData = java.nio.file.Files.readAllBytes(filePath);

        // Detect faces in the photo
        Map<String, Object> detectionRequest = new HashMap<>();
        detectionRequest.put("image_data", Base64.getEncoder().encodeToString(imageData));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(detectionRequest, headers);
        String detectionUrl = "http://localhost:5000/api/v1/detect-faces";

        try {
            ResponseEntity<Map> detectionResponse = new RestTemplate().exchange(
                detectionUrl,
                HttpMethod.POST,
                requestEntity,
                Map.class
            );

            if (detectionResponse.getBody() == null || !Boolean.TRUE.equals(detectionResponse.getBody().get("success"))) {
                throw new Exception("Face detection failed: " + (detectionResponse.getBody() != null ? detectionResponse.getBody().get("message") : "Unknown error"));
            }

            int facesDetected = (Integer) detectionResponse.getBody().get("faces_detected");
            if (facesDetected == 0) {
                return toResponseWithMappings(photo, null);
            }

            // Get all registered users for this event
            List<User> eventUsers = userRepository.findByEventId(eventId);

            // Build known embeddings map
            Map<String, List<Double>> knownEmbeddings = new HashMap<>();
            for (User user : eventUsers) {
                if (user.getFaceEmbedding() != null) {
                    // Convert byte array to list of doubles
                    byte[] embeddingBytes = user.getFaceEmbedding();
                    List<Double> embeddingList = new ArrayList<>();
                    for (byte b : embeddingBytes) {
                        embeddingList.add((double) b);
                    }
                    knownEmbeddings.put(user.getUserId().toString(), embeddingList);
                }
            }

            if (knownEmbeddings.isEmpty()) {
                return toResponseWithMappings(photo, null);
            }

            // Recognize faces
            Map<String, Object> recognitionRequest = new HashMap<>();
            recognitionRequest.put("image_data", Base64.getEncoder().encodeToString(imageData));
            recognitionRequest.put("known_embeddings", knownEmbeddings);

            HttpEntity<Map<String, Object>> recognitionRequestEntity = new HttpEntity<>(recognitionRequest, headers);
            String recognitionUrl = "http://localhost:5000/api/v1/recognize-faces";

            ResponseEntity<Map> recognitionResponse = new RestTemplate().exchange(
                recognitionUrl,
                HttpMethod.POST,
                recognitionRequestEntity,
                Map.class
            );

            if (recognitionResponse.getBody() == null || !Boolean.TRUE.equals(recognitionResponse.getBody().get("success"))) {
                throw new Exception("Face recognition failed: " + (recognitionResponse.getBody() != null ? recognitionResponse.getBody().get("message") : "Unknown error"));
            }

            // Process recognized faces and tag users
            Object recognizedFacesObj = recognitionResponse.getBody().get("recognized_faces");
            if (recognizedFacesObj instanceof List) {
                List<?> recognizedFacesList = (List<?>) recognizedFacesObj;
                for (Object faceObj : recognizedFacesList) {
                    if (faceObj instanceof Map) {
                        Map<?, ?> faceMap = (Map<?, ?>) faceObj;
                        String userIdStr = (String) faceMap.get("name");
                        if (userIdStr != null && !"Unknown".equals(userIdStr)) {
                            try {
                                UUID userId = UUID.fromString(userIdStr);
                                if (!photoGuestMappingRepository.existsByPhoto_PhotoIdAndUser_UserId(photoId, userId)) {
                                    User user = userRepository.findById(userId)
                                            .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

                                    PhotoGuestMapping mapping = PhotoGuestMapping.builder()
                                            .photo(photo)
                                            .user(user)
                                            .taggedBy("face-recognition-system")
                                            .build();
                                    photoGuestMappingRepository.save(mapping);
                                    log.info("Auto-tagged user {} in photo {}", userId, photoId);
                                }
                            } catch (Exception e) {
                                log.warn("Failed to tag user {} in photo {}: {}", userIdStr, photoId, e.getMessage());
                            }
                        }
                    }
                }
            }

            return toResponseWithMappings(photo, null);

        } catch (Exception e) {
            log.error("Error processing face recognition for photo {}: {}", photoId, e.getMessage());
            throw new Exception("Face recognition processing failed: " + e.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public List<PhotoResponseDTO> searchPhotosByFace(UUID userId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Photo> photoPage = photoRepository.findTaggedPhotosByUserIdWithSearch(userId, "", pageable);

        return photoPage.getContent().stream()
                .map(photo -> toResponseWithMappings(photo, new UserPrincipal(userId, null, "GUEST")))
                .toList();
    }

    private PhotoResponseDTO savePhotoWithFaceRecognition(Event event, MultipartFile file, String uploadedBy) {
        try {
            // First save the photo normally
            PhotoResponseDTO photoResponse = savePhoto(event, file, uploadedBy);
            Photo photo = findPhotoOrThrow(photoResponse.getPhotoId());

            // Now process face recognition
            return processPhotoFaceRecognition(photo.getPhotoId());
        } catch (Exception e) {
            log.error("Error saving photo with face recognition: {}", e.getMessage());
            // If face recognition fails, still return the saved photo
            return savePhoto(event, file, uploadedBy);
        }
    }

    private PhotoResponseDTO savePhoto(Event event, MultipartFile file, String uploadedBy) {
        UUID photoId = UUID.randomUUID();
        String relativeDirectory = event.getEventId() + "/" + photoId;

        FileStorageService.StoredFile storedFile = fileStorageService.store(file, relativeDirectory);

        String thumbnailPath = null;
        try (InputStream inputStream = file.getInputStream()) {
            FileStorageService.StoredFile thumbnail = fileStorageService.storeThumbnail(
                    inputStream, relativeDirectory, storedFile.fileName());
            thumbnailPath = thumbnail.storagePath();
        } catch (IOException ex) {
            log.warn("Thumbnail generation failed for {}: {}", file.getOriginalFilename(), ex.getMessage());
        }

        Photo photo = Photo.builder()
                .photoId(photoId)
                .event(event)
                .fileName(storedFile.fileName())
                .originalFileName(file.getOriginalFilename() != null ? file.getOriginalFilename() : storedFile.fileName())
                .mimeType(file.getContentType() != null ? file.getContentType() : "image/jpeg")
                .fileSize(storedFile.fileSize())
                .storagePath(storedFile.storagePath())
                .thumbnailPath(thumbnailPath)
                .uploadedBy(uploadedBy)
                .build();

        Photo saved = photoRepository.save(photo);
        return toResponseWithMappings(saved, null);
    }

    private Photo findPhotoOrThrow(UUID photoId) {
        return photoRepository.findById(photoId)
                .orElseThrow(() -> new ResourceNotFoundException("Photo not found with id: " + photoId));
    }

    private PhotoResponseDTO toResponseWithMappings(Photo photo, UserPrincipal principal) {
        List<PhotoGuestMapping> mappings = photoGuestMappingRepository.findByPhotoIdWithUser(photo.getPhotoId());
        UUID currentUserId = principal != null ? principal.getUserId() : null;
        return photoMapper.toResponse(photo, mappings, currentUserId);
    }

    private void validateEventAccess(UUID eventId, UserPrincipal principal) {
        if (principal == null) {
            throw new AccessDeniedException("Authentication required");
        }
        if ("ADMIN".equals(principal.getRole())) {
            return;
        }
        if (!guestRegistrationService.isRegisteredForEvent(eventId, principal.getUserId())) {
            throw new AccessDeniedException("You are not registered for this event");
        }
    }

    private void validatePhotoFileAccess(Photo photo, UserPrincipal principal) {
        if (principal == null) {
            throw new AccessDeniedException("Authentication required");
        }
        if ("ADMIN".equals(principal.getRole())) {
            return;
        }
        UUID eventId = photo.getEvent().getEventId();
        if (guestRegistrationService.isRegisteredForEvent(eventId, principal.getUserId())) {
            return;
        }
        if (photoGuestMappingRepository.existsByPhoto_PhotoIdAndUser_UserId(photo.getPhotoId(), principal.getUserId())) {
            return;
        }
        throw new AccessDeniedException("You do not have access to this photo");
    }

}
