package com.amanda.authservice.domain.port.in;

import com.amanda.authservice.domain.model.User;

import java.util.UUID;

public interface GetUserProfileUseCase {
    User getProfile(UUID userId);
}
