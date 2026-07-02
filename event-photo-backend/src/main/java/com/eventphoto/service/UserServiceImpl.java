package com.eventphoto.service;

import com.eventphoto.dto.AdminLoginRequestDTO;
import com.eventphoto.dto.AdminRegistrationRequestDTO;
import com.eventphoto.dto.AuthResponseDTO;
import com.eventphoto.dto.UserDTO;
import com.eventphoto.entity.User;
import com.eventphoto.exception.AccessDeniedException;
import com.eventphoto.exception.ResourceNotFoundException;
import com.eventphoto.repository.UserRepository;
import com.eventphoto.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public UserServiceImpl(UserRepository userRepository,
                          PasswordEncoder passwordEncoder,
                          JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDTO getCurrentUserProfile(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
        return toDto(user);
    }

    @Override
    @Transactional
    public UserDTO promoteToAdmin(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
        user.setRole(User.Role.ADMIN);
        return toDto(userRepository.save(user));
    }

    private UserDTO toDto(User user) {
        return UserDTO.builder()
                .userId(user.getUserId())
                .name(user.getName())
                .email(user.getEmail())
                .profilePicture(user.getProfilePicture())
                .role(user.getRole().name())
                .build();
    }

    @Override
    @Transactional
    public AuthResponseDTO registerAdmin(AdminRegistrationRequestDTO request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new AccessDeniedException("Admin with this email already exists");
        }

        User user = User.builder()
                .name(request.name())
                .email(request.email())
                .password(passwordEncoder.encode(request.password()))
                .role(User.Role.ADMIN)
                .build();

        user = userRepository.save(user);

        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", user.getUserId().toString());
        claims.put("role", user.getRole().name());
        claims.put("name", user.getName());

        String token = jwtService.generateToken(user.getEmail(), claims);

        return new AuthResponseDTO(token, "Bearer", toDto(user), null);
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponseDTO loginAdmin(AdminLoginRequestDTO request) {
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new AccessDeniedException("Invalid credentials"));

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new AccessDeniedException("Invalid credentials");
        }

        if (user.getRole() != User.Role.ADMIN) {
            throw new AccessDeniedException("Only admin users can login with credentials");
        }

        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", user.getUserId().toString());
        claims.put("role", user.getRole().name());
        claims.put("name", user.getName());

        String token = jwtService.generateToken(user.getEmail(), claims);

        return new AuthResponseDTO(token, "Bearer", toDto(user), null);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isAdminUser(String email) {
        return userRepository.findByEmail(email)
                .map(user -> user.getRole() == User.Role.ADMIN)
                .orElse(false);
    }
}
