package com.eventphoto.security;

import com.eventphoto.entity.User;
import lombok.Getter;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;
import java.util.UUID;

/**
 * Lightweight authenticated-principal wrapper placed in the SecurityContext
 * after successful JWT validation.
 */
@Getter
public class UserPrincipal {
    private final UUID userId;
    private final String email;
    private final String role;

    public UserPrincipal(UUID userId, String email, String role) {
        this.userId = userId;
        this.email = email;
        this.role = role;
    }

    public static UsernamePasswordAuthenticationToken toAuthentication(User user) {
        UserPrincipal principal = new UserPrincipal(user.getUserId(), user.getEmail(), user.getRole().name());
        List<GrantedAuthority> authorities = List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()));
        return new UsernamePasswordAuthenticationToken(principal, null, authorities);
    }
}
