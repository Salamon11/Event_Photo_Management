package com.eventphoto.controller;

import com.eventphoto.dto.AdminLoginRequestDTO;
import com.eventphoto.dto.AdminRegistrationRequestDTO;
import com.eventphoto.dto.AuthResponseDTO;
import com.eventphoto.dto.UserDTO;
import com.eventphoto.security.UserPrincipal;
import com.eventphoto.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Auth", description = "Authentication APIs")
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    /**
     * Called by the frontend right before redirecting the browser to
     * /oauth2/authorization/google. Stashes the scanned QR token in a short-lived
     * cookie so the OAuth2AuthenticationSuccessHandler can link the user to the event.
     */
    @PostMapping("/qr-login-init")
    @Operation(summary = "Stash the scanned QR token ahead of Google OAuth redirect (public)")
    public ResponseEntity<Void> initQrLogin(@RequestParam String token, HttpServletResponse response) {
        Cookie cookie = new Cookie("qr_token", token);
        cookie.setHttpOnly(true);
        cookie.setPath("/");
        cookie.setMaxAge(300); // 5 minutes - enough time to complete the OAuth round trip
        response.addCookie(cookie);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/me")
    @Operation(summary = "Get the currently authenticated user's profile")
    public ResponseEntity<UserDTO> getCurrentUser(@AuthenticationPrincipal UserPrincipal principal) {
        UserDTO user = userService.getCurrentUserProfile(principal.getEmail());
        return ResponseEntity.ok(user);
    }

    @PostMapping("/admin/register")
    @Operation(summary = "Register a new admin user (public - for initial setup)")
    public ResponseEntity<AuthResponseDTO> registerAdmin(@RequestBody AdminRegistrationRequestDTO request) {
        AuthResponseDTO response = userService.registerAdmin(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/admin/login")
    @Operation(summary = "Admin login with email and password (public)")
    public ResponseEntity<AuthResponseDTO> loginAdmin(@RequestBody AdminLoginRequestDTO request) {
        AuthResponseDTO response = userService.loginAdmin(request);
        return ResponseEntity.ok(response);
    }
}
