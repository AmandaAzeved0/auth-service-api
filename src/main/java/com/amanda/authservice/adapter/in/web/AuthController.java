package com.amanda.authservice.adapter.in.web;

import com.amanda.authservice.application.dto.request.LoginRequest;
import com.amanda.authservice.application.dto.request.RefreshTokenRequest;
import com.amanda.authservice.application.dto.request.RegisterRequest;
import com.amanda.authservice.application.dto.response.AuthResponse;
import com.amanda.authservice.application.dto.response.UserProfileResponse;
import com.amanda.authservice.application.mapper.UserMapper;
import com.amanda.authservice.domain.exception.RateLimitExceededException;
import com.amanda.authservice.domain.port.in.AuthenticateUserUseCase;
import com.amanda.authservice.domain.port.in.LogoutUseCase;
import com.amanda.authservice.domain.port.in.RefreshTokenUseCase;
import com.amanda.authservice.domain.port.in.RegisterUserUseCase;
import com.amanda.authservice.domain.port.out.CachePort;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

@RestController
@RequestMapping("/auth")
@Tag(name = "Authentication", description = "Registration, login, token refresh and logout")
public class AuthController {

    private final RegisterUserUseCase registerUser;
    private final AuthenticateUserUseCase authenticateUser;
    private final RefreshTokenUseCase refreshToken;
    private final LogoutUseCase logout;
    private final CachePort cache;
    private final UserMapper mapper;

    @Value("${auth.rate-limit.login.max-attempts}")
    private int loginMaxAttempts;

    @Value("${auth.rate-limit.login.window-seconds}")
    private int loginWindowSeconds;

    @Value("${auth.rate-limit.account-lockout.max-failures}")
    private int accountLockoutMaxFailures;

    @Value("${auth.rate-limit.account-lockout.lockout-minutes}")
    private int accountLockoutMinutes;

    public AuthController(RegisterUserUseCase registerUser,
                          AuthenticateUserUseCase authenticateUser,
                          RefreshTokenUseCase refreshToken,
                          LogoutUseCase logout,
                          CachePort cache,
                          UserMapper mapper) {
        this.registerUser = registerUser;
        this.authenticateUser = authenticateUser;
        this.refreshToken = refreshToken;
        this.logout = logout;
        this.cache = cache;
        this.mapper = mapper;
    }

    @PostMapping("/register")
    @Operation(summary = "Register a new user")
    public ResponseEntity<UserProfileResponse> register(@Valid @RequestBody RegisterRequest request) {
        var user = registerUser.register(request.name(), request.email(), request.password());
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toProfileResponse(user));
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate with email and password")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request,
                                              HttpServletRequest httpRequest) {
        String clientIp = httpRequest.getRemoteAddr();
        String rateLimitKey = "login:ip:" + clientIp;

        if (cache.isRateLimited(rateLimitKey, loginMaxAttempts, Duration.ofSeconds(loginWindowSeconds))) {
            throw new RateLimitExceededException("Too many login attempts. Try again later.", loginWindowSeconds);
        }

        String accountKey = "login:account:" + request.email().toLowerCase().trim();
        int failures = cache.getFailureCount(accountKey);
        if (failures >= accountLockoutMaxFailures) {
            throw new RateLimitExceededException(
                    "Account temporarily locked due to too many failed attempts.",
                    (long) accountLockoutMinutes * 60
            );
        }

        try {
            var result = authenticateUser.authenticate(request.email(), request.password());
            cache.resetCounter(accountKey);
            return ResponseEntity.ok(new AuthResponse(
                    result.accessToken(), result.refreshToken(), result.expiresIn()
            ));
        } catch (Exception e) {
            cache.incrementCounter(rateLimitKey, Duration.ofSeconds(loginWindowSeconds));
            cache.incrementCounter(accountKey, Duration.ofMinutes(accountLockoutMinutes));
            throw e;
        }
    }

    @PostMapping("/refresh")
    @Operation(summary = "Refresh access token")
    public ResponseEntity<AuthResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        var result = refreshToken.refresh(request.refreshToken());
        return ResponseEntity.ok(new AuthResponse(
                result.accessToken(), result.refreshToken(), result.expiresIn()
        ));
    }

    @PostMapping("/logout")
    @Operation(summary = "Logout and revoke refresh token")
    public ResponseEntity<Void> logout(@Valid @RequestBody RefreshTokenRequest request,
                                       @AuthenticationPrincipal Jwt jwt) {
        String accessToken = jwt != null ? jwt.getId() : null;
        logout.logout(request.refreshToken(), accessToken);
        return ResponseEntity.noContent().build();
    }
}
