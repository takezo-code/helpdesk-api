package com.portfolio.helpdesk.dto;

import com.portfolio.helpdesk.domain.Role;
import com.portfolio.helpdesk.domain.User;

/**
 * What the API shows about a user. Note: no password field, so the hash never leaves the server.
 */
public record UserResponse(Long id, String name, String email, Role role) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole());
    }
}
