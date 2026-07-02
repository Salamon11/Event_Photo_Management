package com.eventphoto.security;

import com.eventphoto.entity.User;
import com.eventphoto.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.lang.NonNull;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

/**
 * Intercepts incoming requests, validates the JWT (if present) and
 * populates the SecurityContext so downstream controllers can rely on it.
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserRepository userRepository;

    public JwtAuthenticationFilter(JwtService jwtService, UserRepository userRepository) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                     @NonNull HttpServletResponse response,
                                     @NonNull FilterChain filterChain) throws ServletException, IOException {

        // Skip JWT processing for public endpoints
        if (request.getRequestURI().startsWith("/api/auth/") ||
            request.getRequestURI().startsWith("/oauth2/") ||
            request.getRequestURI().startsWith("/login/")) {
            filterChain.doFilter(request, response);
            return;
        }

        final String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        final String jwt = authHeader.substring(7);

        try {
            final String email = jwtService.extractEmail(jwt);

            if (email != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                Optional<User> userOpt = userRepository.findByEmail(email);

                if (userOpt.isPresent() && jwtService.isTokenValid(jwt, email)) {
                    User user = userOpt.get();
                    SecurityContextHolder.getContext().setAuthentication(UserPrincipal.toAuthentication(user));
                }
            }
        } catch (Exception ex) {
            // Invalid/expired token -> leave SecurityContext empty; downstream authorization will reject.
            SecurityContextHolder.clearContext();
        }

        filterChain.doFilter(request, response);
    }
}
