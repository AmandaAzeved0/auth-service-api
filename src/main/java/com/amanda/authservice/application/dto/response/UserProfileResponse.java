package com.amanda.authservice.application.dto.response;

import java.time.Instant;
import java.util.UUID;

public record UserProfileResponse(
        UUID id,
        String name,
        String email,
        String role,
        boolean emailVerified,
        String avatarUrl,
        Instant createdAt,
        Instant updatedAt
) {
}
