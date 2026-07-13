package com.amanda.authservice.domain.port.in;

public interface RefreshTokenUseCase {

    RefreshResult refresh(String refreshToken);

    record RefreshResult(String accessToken, String refreshToken, long expiresIn) {
    }
}
