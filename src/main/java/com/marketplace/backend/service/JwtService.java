package com.marketplace.backend.service;

import com.marketplace.backend.model.User;
import com.marketplace.backend.security.AuthenticatedUser;

public interface JwtService {

    String generateAccessToken(User user);

    AuthenticatedUser parseAccessToken(String token);
}
