package com.amanda.authservice.domain.service;

import com.amanda.authservice.domain.exception.UserNotFoundException;
import com.amanda.authservice.domain.model.User;
import com.amanda.authservice.domain.port.in.GetUserProfileUseCase;
import com.amanda.authservice.domain.port.in.UpdateUserProfileUseCase;
import com.amanda.authservice.domain.port.out.UserRepositoryPort;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
public class UserProfileService implements GetUserProfileUseCase, UpdateUserProfileUseCase {

    private final UserRepositoryPort userRepository;

    public UserProfileService(UserRepositoryPort userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public User getProfile(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
    }

    @Override
    public User updateProfile(UUID userId, String name, String avatarUrl) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));

        if (name != null) {
            user.setName(name);
        }
        if (avatarUrl != null) {
            user.setAvatarUrl(avatarUrl);
        }
        user.setUpdatedAt(Instant.now());

        return userRepository.save(user);
    }
}
