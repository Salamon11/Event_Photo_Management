package com.eventphoto.controller;

import com.eventphoto.dto.PageResponse;
import com.eventphoto.dto.PhotoGuestTagRequestDTO;
import com.eventphoto.dto.PhotoResponseDTO;
import com.eventphoto.dto.PhotoUpdateRequestDTO;
import com.eventphoto.security.UserPrincipal;
import com.eventphoto.service.PhotoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/photos")
@Tag(name = "Photos", description = "Photo upload, gallery, and management APIs")
public class PhotoController {

    private final PhotoService photoService;

    public PhotoController(PhotoService photoService) {
        this.photoService = photoService;
    }

    @PostMapping(value = "/events/{eventId}/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload one or more photos for an event (Admin only)")
    public ResponseEntity<List<PhotoResponseDTO>> uploadPhotos(@PathVariable UUID eventId,
                                                             @RequestParam("files") List<MultipartFile> files,
                                                             @AuthenticationPrincipal UserPrincipal principal) {
        List<PhotoResponseDTO> uploaded = photoService.uploadPhotos(eventId, files, principal.getEmail());
        return ResponseEntity.status(HttpStatus.CREATED).body(uploaded);
    }

    @PostMapping(value = "/events/{eventId}/upload-with-recognition", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload one or more photos with automatic face recognition (Admin only)")
    public ResponseEntity<List<PhotoResponseDTO>> uploadPhotosWithFaceRecognition(@PathVariable UUID eventId,
                                                                                 @RequestParam("files") List<MultipartFile> files,
                                                                                 @AuthenticationPrincipal UserPrincipal principal) {
        List<PhotoResponseDTO> uploaded = photoService.uploadPhotosWithFaceRecognition(eventId, files, principal.getEmail());
        return ResponseEntity.status(HttpStatus.CREATED).body(uploaded);
    }

    @PostMapping("/{photoId}/process-faces")
    @Operation(summary = "Process face recognition on an existing photo (Admin only)")
    public ResponseEntity<PhotoResponseDTO> processPhotoFaceRecognition(@PathVariable UUID photoId) throws Exception {
        PhotoResponseDTO result = photoService.processPhotoFaceRecognition(photoId);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/users/{userId}/face-search")
    @Operation(summary = "Search photos where a specific user is recognized")
    public ResponseEntity<List<PhotoResponseDTO>> searchPhotosByFace(@PathVariable UUID userId,
                                                                   @RequestParam(defaultValue = "0") int page,
                                                                   @RequestParam(defaultValue = "20") int size) {
        List<PhotoResponseDTO> results = photoService.searchPhotosByFace(userId, page, size);
        return ResponseEntity.ok(results);
    }

    @GetMapping("/events/{eventId}")
    @Operation(summary = "Get paginated photos for an event gallery")
    public ResponseEntity<PageResponse<PhotoResponseDTO>> getEventPhotos(@PathVariable UUID eventId,
                                                                         @RequestParam(required = false) String search,
                                                                         @RequestParam(defaultValue = "0") int page,
                                                                         @RequestParam(defaultValue = "20") int size,
                                                                         @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(photoService.getEventPhotos(eventId, search, page, size, principal));
    }

    @GetMapping("/admin/all")
    @Operation(summary = "Get all photos across events (Admin only)")
    public ResponseEntity<PageResponse<PhotoResponseDTO>> getAllPhotos(@RequestParam(required = false) String search,
                                                                       @RequestParam(defaultValue = "0") int page,
                                                                       @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(photoService.getAllPhotosForAdmin(search, page, size));
    }

    @GetMapping("/{photoId}")
    @Operation(summary = "Get photo metadata by ID")
    public ResponseEntity<PhotoResponseDTO> getPhotoById(@PathVariable UUID photoId,
                                                         @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(photoService.getPhotoById(photoId, principal));
    }

    @PutMapping("/{photoId}")
    @Operation(summary = "Update photo metadata (Admin only)")
    public ResponseEntity<PhotoResponseDTO> updatePhoto(@PathVariable UUID photoId,
                                                        @Valid @RequestBody PhotoUpdateRequestDTO request) {
        return ResponseEntity.ok(photoService.updatePhoto(photoId, request));
    }

    @DeleteMapping("/{photoId}")
    @Operation(summary = "Delete a photo (Admin only)")
    public ResponseEntity<Void> deletePhoto(@PathVariable UUID photoId) {
        photoService.deletePhoto(photoId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{photoId}/tag")
    @Operation(summary = "Tag guests on a photo (Admin only)")
    public ResponseEntity<PhotoResponseDTO> tagGuests(@PathVariable UUID photoId,
                                                      @Valid @RequestBody PhotoGuestTagRequestDTO request,
                                                      @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(photoService.tagGuests(photoId, request, principal.getEmail()));
    }

    @DeleteMapping("/{photoId}/tag/{userId}")
    @Operation(summary = "Remove a guest tag from a photo (Admin only)")
    public ResponseEntity<PhotoResponseDTO> untagGuest(@PathVariable UUID photoId,
                                                       @PathVariable UUID userId) {
        return ResponseEntity.ok(photoService.untagGuest(photoId, userId));
    }

    @GetMapping("/{photoId}/download")
    @Operation(summary = "Download the full-resolution photo")
    public ResponseEntity<Resource> downloadPhoto(@PathVariable UUID photoId,
                                                  @AuthenticationPrincipal UserPrincipal principal) {
        Resource resource = photoService.loadPhotoFile(photoId, false, principal);
        String fileName = photoService.resolveDownloadFileName(photoId);
        String contentType = photoService.resolveContentType(photoId, false);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                .body(resource);
    }

    @GetMapping("/{photoId}/thumbnail")
    @Operation(summary = "Get photo thumbnail")
    public ResponseEntity<Resource> getThumbnail(@PathVariable UUID photoId,
                                                 @AuthenticationPrincipal UserPrincipal principal) {
        Resource resource = photoService.loadPhotoFile(photoId, true, principal);
        String contentType = photoService.resolveContentType(photoId, true);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .body(resource);
    }

    @GetMapping("/{photoId}/view")
    @Operation(summary = "View full-resolution photo inline")
    public ResponseEntity<Resource> viewPhoto(@PathVariable UUID photoId,
                                            @AuthenticationPrincipal UserPrincipal principal) {
        Resource resource = photoService.loadPhotoFile(photoId, false, principal);
        String contentType = photoService.resolveContentType(photoId, false);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline")
                .body(resource);
    }
}
