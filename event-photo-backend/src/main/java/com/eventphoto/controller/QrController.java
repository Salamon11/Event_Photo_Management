package com.eventphoto.controller;

import com.eventphoto.dto.QrTokenDTO;
import com.eventphoto.service.QrCodeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/qr")
@Tag(name = "QR Codes", description = "QR code generation and resolution APIs")
public class QrController {

    private final QrCodeService qrCodeService;

    public QrController(QrCodeService qrCodeService) {
        this.qrCodeService = qrCodeService;
    }

    @GetMapping("/event/{eventId}")
    @Operation(summary = "Get the active QR code for an event (Admin only)")
    public ResponseEntity<QrTokenDTO> getQrForEvent(@PathVariable UUID eventId) {
        return ResponseEntity.ok(qrCodeService.getQrForEvent(eventId));
    }

    @PostMapping("/event/{eventId}/regenerate")
    @Operation(summary = "Regenerate the QR code for an event, invalidating the previous one (Admin only)")
    public ResponseEntity<QrTokenDTO> regenerateQr(@PathVariable UUID eventId) {
        return ResponseEntity.ok(qrCodeService.regenerateQrForEvent(eventId));
    }

    /**
     * Public endpoint hit when a QR code is scanned. Resolves the token to an
     * event id so the frontend can display event info before/while triggering login.
     */
    @GetMapping("/scan/{token}")
    @Operation(summary = "Resolve a scanned QR token to an event ID (public)")
    public ResponseEntity<Map<String, String>> resolveScannedToken(@PathVariable String token) {
        UUID eventId = qrCodeService.validateAndResolveEventId(token);
        return ResponseEntity.ok(Map.of("eventId", eventId.toString(), "token", token));
    }
}
