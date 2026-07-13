package com.amanda.authservice.domain.port.in;

public interface ResetPasswordUseCase {
    void resetPassword(String token, String newPassword);
}
