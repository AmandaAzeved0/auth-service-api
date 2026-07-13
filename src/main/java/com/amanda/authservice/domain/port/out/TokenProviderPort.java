package com.amanda.authservice.domain.port.out;

import com.amanda.authservice.domain.model.User;

public interface TokenProviderPort {
    String generateAccessToken(User user);
    long getAccessTokenExpirationSeconds();
    String hashToken(String rawToken);
}
