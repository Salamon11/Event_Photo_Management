package com.eventphoto.controller;

import com.eventphoto.dto.DashboardStatsDTO;
import com.eventphoto.dto.GuestDashboardDTO;
import com.eventphoto.dto.PageResponse;
import com.eventphoto.dto.PhotoResponseDTO;
import com.eventphoto.security.UserPrincipal;
import com.eventphoto.service.DashboardService;
import com.eventphoto.service.PhotoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/dashboard")
@Tag(name = "Dashboard", description = "Admin and guest dashboard APIs")
public class DashboardController {

    private final DashboardService dashboardService;
    private final PhotoService photoService;

    public DashboardController(DashboardService dashboardService, PhotoService photoService) {
        this.dashboardService = dashboardService;
        this.photoService = photoService;
    }

    @GetMapping("/admin/stats")
    @Operation(summary = "Get admin dashboard statistics")
    public ResponseEntity<DashboardStatsDTO> getAdminStats() {
        return ResponseEntity.ok(dashboardService.getAdminStats());
    }

    @GetMapping("/guest")
    @Operation(summary = "Get guest dashboard data")
    public ResponseEntity<GuestDashboardDTO> getGuestDashboard(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return ResponseEntity.ok(dashboardService.getGuestDashboard(principal, search, page, size));
    }

    @GetMapping("/guest/photos")
    @Operation(summary = "Get paginated photos tagged with the current guest")
    public ResponseEntity<PageResponse<PhotoResponseDTO>> getGuestTaggedPhotos(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return ResponseEntity.ok(photoService.getTaggedPhotosForUser(principal.getUserId(), search, page, size));
    }
}
