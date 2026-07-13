package com.amanda.authservice.adapter.in.web;

import com.amanda.authservice.application.dto.request.UpdateProfileRequest;
import com.amanda.authservice.application.dto.response.UserProfileResponse;
import com.amanda.authservice.application.mapper.UserMapper;
import com.amanda.authservice.domain.port.in.GetUserProfileUseCase;
import com.amanda.authservice.domain.port.in.UpdateUserProfileUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/auth/me")
@Tag(name = "User Profile", description = "View and update user profile")
public class UserProfileController {

    private final GetUserProfileUseCase getProfile;
    private final UpdateUserProfileUseCase updateProfile;
    private final UserMapper mapper;

    public UserProfileController(GetUserProfileUseCase getProfile,
                                 UpdateUserProfileUseCase updateProfile,
                                 UserMapper mapper) {
        this.getProfile = getProfile;
        this.updateProfile = updateProfile;
        this.mapper = mapper;
    }

    @GetMapping
    @Operation(summary = "Get current user profile")
    public ResponseEntity<UserProfileResponse> getMe(@AuthenticationPrincipal Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        var user = getProfile.getProfile(userId);
        return ResponseEntity.ok(mapper.toProfileResponse(user));
    }

    @PutMapping
    @Operation(summary = "Update current user profile")
    public ResponseEntity<UserProfileResponse> updateMe(@RequestBody UpdateProfileRequest request,
                                                        @AuthenticationPrincipal Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        var user = updateProfile.updateProfile(userId, request.name(), request.avatarUrl());
        return ResponseEntity.ok(mapper.toProfileResponse(user));
    }
}
