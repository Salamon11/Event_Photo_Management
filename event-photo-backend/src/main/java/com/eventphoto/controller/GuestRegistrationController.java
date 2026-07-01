package com.eventphoto.controller;

import com.eventphoto.dto.GuestRegistrationResponseDTO;
import com.eventphoto.dto.PageResponse;
import com.eventphoto.service.GuestRegistrationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import com.eventphoto.security.UserPrincipal;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/guests")
@Tag(name = "Guest Registration", description = "Guest registration and listing APIs")
public class GuestRegistrationController {

    private final GuestRegistrationService guestRegistrationService;

    public GuestRegistrationController(GuestRegistrationService guestRegistrationService) {
        this.guestRegistrationService = guestRegistrationService;
    }

    @GetMapping("/me/registrations")
    @Operation(summary = "Get events the current guest is registered for")
    public ResponseEntity<List<GuestRegistrationResponseDTO>> getMyRegistrations(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(guestRegistrationService.getRegistrationsForUser(principal.getUserId()));
    }

    @GetMapping("/events/{eventId}")
    @Operation(summary = "Get registered guests for an event (Admin only)")
    public ResponseEntity<PageResponse<GuestRegistrationResponseDTO>> getEventGuests(
            @PathVariable UUID eventId,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(guestRegistrationService.getRegistrationsByEvent(eventId, search, page, size));
    }

    @GetMapping
    @Operation(summary = "Get all registered guests (Admin only)")
    public ResponseEntity<PageResponse<GuestRegistrationResponseDTO>> getAllGuests(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(guestRegistrationService.getAllRegistrations(search, page, size));
    }
}
