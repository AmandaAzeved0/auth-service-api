package com.amanda.authservice.domain.port.in;

public interface LogoutUseCase {
    void logout(String refreshToken, String accessToken);
}
