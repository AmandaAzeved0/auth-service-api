package com.amanda.authservice.domain.port.out;

import com.amanda.authservice.domain.model.PasswordResetToken;

import java.util.Optional;
import java.util.UUID;

public interface PasswordResetTokenRepositoryPort {
    PasswordResetToken save(PasswordResetToken token);
    Optional<PasswordResetToken> findByTokenHash(String tokenHash);
    void revokeAllByUserId(UUID userId);
}
