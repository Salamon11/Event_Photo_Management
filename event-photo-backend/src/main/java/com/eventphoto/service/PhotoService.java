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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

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

    public PhotoService(PhotoRepository photoRepository,
                        PhotoGuestMappingRepository photoGuestMappingRepository,
                        EventRepository eventRepository,
                        UserRepository userRepository,
                        GuestRegistrationService guestRegistrationService,
                        FileStorageService fileStorageService,
                        PhotoMapper photoMapper) {
        this.photoRepository = photoRepository;
        this.photoGuestMappingRepository = photoGuestMappingRepository;
        this.eventRepository = eventRepository;
        this.userRepository = userRepository;
        this.guestRegistrationService = guestRegistrationService;
        this.fileStorageService = fileStorageService;
        this.photoMapper = photoMapper;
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
