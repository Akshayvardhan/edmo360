package com.edmo360.auth;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** The signed-in user behind the current request. */
@Component
public class CurrentUser {

    private final UserRepository users;

    public CurrentUser(UserRepository users) {
        this.users = users;
    }

    public User get() {
        String id = SecurityContextHolder.getContext().getAuthentication().getName();
        return users.findById(UUID.fromString(id)).orElseThrow();
    }
}
