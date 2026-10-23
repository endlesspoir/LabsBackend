package com.marketplace.backend.security;

import com.marketplace.backend.model.Role;

public record AuthenticatedUser(Long id, String email, Role role) {
}
