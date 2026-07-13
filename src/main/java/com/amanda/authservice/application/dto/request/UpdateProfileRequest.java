package com.amanda.authservice.application.dto.request;

public record UpdateProfileRequest(
        String name,
        String avatarUrl
) {
}
