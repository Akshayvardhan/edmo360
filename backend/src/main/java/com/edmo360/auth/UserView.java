package com.edmo360.auth;

import java.util.UUID;

public record UserView(UUID id, String name, String email, RoleName role) {

    public static UserView of(User user) {
        return new UserView(user.getId(), user.getFullName(), user.getEmail(), user.getRole());
    }
}
