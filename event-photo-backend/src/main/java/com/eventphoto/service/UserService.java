package com.eventphoto.service;

import com.eventphoto.dto.UserDTO;

public interface UserService {
    UserDTO getCurrentUserProfile(String email);
    UserDTO promoteToAdmin(String email);
}
