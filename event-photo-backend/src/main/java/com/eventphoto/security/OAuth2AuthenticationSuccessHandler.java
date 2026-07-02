package com.eventphoto.security;

import com.eventphoto.entity.Event;
import com.eventphoto.entity.EventUser;
import com.eventphoto.entity.QrToken;
import com.eventphoto.entity.User;
import com.eventphoto.repository.EventUserRepository;
import com.eventphoto.repository.QrTokenRepository;
import com.eventphoto.repository.UserRepository;
import com.eventphoto.service.GuestRegistrationService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Invoked after a user successfully authenticates with Google.
 * Persists/updates the local user record, links them to the event
 * they scanned (if a QR token was present), issues a JWT, and redirects
 * back to the Angular frontend with the token.
 */
@Component
public class OAuth2AuthenticationSuccessHandler implements AuthenticationSuccessHandler {

    private final UserRepository userRepository;
    private final QrTokenRepository qrTokenRepository;
    private final EventUserRepository eventUserRepository;
    private final GuestRegistrationService guestRegistrationService;
    private final JwtService jwtService;
    private final String frontendBaseUrl;
    private final String oauthRedirectPath;

    public OAuth2AuthenticationSuccessHandler(UserRepository userRepository,
                                               QrTokenRepository qrTokenRepository,
                                               EventUserRepository eventUserRepository,
                                               GuestRegistrationService guestRegistrationService,
                                               JwtService jwtService,
                                               @Value("${app.frontend.base-url}") String frontendBaseUrl,
                                               @Value("${app.frontend.oauth-redirect-path}") String oauthRedirectPath) {
        this.userRepository = userRepository;
        this.qrTokenRepository = qrTokenRepository;
        this.eventUserRepository = eventUserRepository;
        this.guestRegistrationService = guestRegistrationService;
        this.jwtService = jwtService;
        this.frontendBaseUrl = frontendBaseUrl;
        this.oauthRedirectPath = oauthRedirectPath;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                         Authentication authentication) throws IOException, ServletException {

        OAuth2User oAuth2User = (OAuth2User) authentication.getPrincipal();

        String email = oAuth2User.getAttribute("email");
        String name = oAuth2User.getAttribute("name");
        String picture = oAuth2User.getAttribute("picture");
        String googleId = oAuth2User.getAttribute("sub");

        // Check if user is an admin trying to use OAuth - this should be blocked
        User existingUser = userRepository.findByEmail(email).orElse(null);
        if (existingUser != null && existingUser.getRole() == User.Role.ADMIN) {
            // Admin users cannot use OAuth - redirect to error page
            String errorUrl = frontendBaseUrl + "/login?error=admin_oauth_not_allowed";
            response.sendRedirect(errorUrl);
            return;
        }

        User user = existingUser != null ? existingUser : new User();
        user.setEmail(email);
        user.setName(name);
        user.setProfilePicture(picture);
        user.setGoogleId(googleId);
        if (user.getRole() == null) {
            user.setRole(User.Role.GUEST);
        }
        user.setLastLoginAt(LocalDateTime.now());
        user = userRepository.save(user);

        // If the login was initiated from a QR scan, the token was stashed in the session/state.
        String qrToken = extractQrTokenFromRequest(request);
        String eventId = null;

        if (qrToken != null) {
            Optional<QrToken> qrTokenEntity = qrTokenRepository.findByToken(qrToken);
            if (qrTokenEntity.isPresent() && qrTokenEntity.get().isActive()) {
                Event event = qrTokenEntity.get().getEvent();
                eventId = event.getEventId().toString();

                boolean alreadyLinked = eventUserRepository.existsByEvent_EventIdAndUser_UserId(event.getEventId(), user.getUserId());
                if (!alreadyLinked) {
                    EventUser eventUser = EventUser.builder().event(event).user(user).build();
                    eventUserRepository.save(eventUser);
                }
                guestRegistrationService.registerGuest(event, user);
            }
        }

        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", user.getUserId().toString());
        claims.put("role", user.getRole().name());
        claims.put("name", user.getName());
        String jwt = jwtService.generateToken(user.getEmail(), claims);

        UriComponentsBuilder redirectBuilder = UriComponentsBuilder
                .fromUriString(frontendBaseUrl + oauthRedirectPath)
                .queryParam("token", jwt);

        if (eventId != null) {
            redirectBuilder.queryParam("eventId", eventId);
        }

        new HttpSessionRequestCache().removeRequest(request, response);
        response.sendRedirect(redirectBuilder.build().toUriString());
    }

    /**
     * The QR token is passed through the OAuth "state" flow via a cookie set
     * by the /api/auth/qr-login-init endpoint prior to redirecting to Google.
     */
    private String extractQrTokenFromRequest(HttpServletRequest request) {
        if (request.getCookies() == null) {
            return null;
        }
        for (var cookie : request.getCookies()) {
            if ("qr_token".equals(cookie.getName())) {
                return URLDecoder.decode(cookie.getValue(), StandardCharsets.UTF_8);
            }
        }
        return null;
    }
}
