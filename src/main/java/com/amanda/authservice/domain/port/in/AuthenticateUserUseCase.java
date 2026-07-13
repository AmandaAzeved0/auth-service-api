package com.amanda.authservice.domain.port.in;

import com.amanda.authservice.domain.model.User;

public interface AuthenticateUserUseCase {

    AuthResult authenticate(String email, String password);

    record AuthResult(String accessToken, String refreshToken, long expiresIn, User user) {
    }
}
