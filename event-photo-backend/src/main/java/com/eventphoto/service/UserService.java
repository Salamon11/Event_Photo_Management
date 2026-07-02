package com.eventphoto.service;

import com.eventphoto.dto.AdminLoginRequestDTO;
import com.eventphoto.dto.AdminRegistrationRequestDTO;
import com.eventphoto.dto.AuthResponseDTO;
import com.eventphoto.dto.UserDTO;

public interface UserService {
    UserDTO getCurrentUserProfile(String email);
    UserDTO promoteToAdmin(String email);
    AuthResponseDTO registerAdmin(AdminRegistrationRequestDTO request);
    AuthResponseDTO loginAdmin(AdminLoginRequestDTO request);
    boolean isAdminUser(String email);
}
