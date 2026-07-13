package com.amanda.authservice.adapter.in.web;

import com.amanda.authservice.application.dto.request.ChangePasswordRequest;
import com.amanda.authservice.application.dto.request.ForgotPasswordRequest;
import com.amanda.authservice.application.dto.request.ResetPasswordRequest;
import com.amanda.authservice.application.dto.response.MessageResponse;
import com.amanda.authservice.domain.exception.RateLimitExceededException;
import com.amanda.authservice.domain.port.in.ChangePasswordUseCase;
import com.amanda.authservice.domain.port.in.ForgotPasswordUseCase;
import com.amanda.authservice.domain.port.in.ResetPasswordUseCase;
import com.amanda.authservice.domain.port.out.CachePort;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.UUID;

@RestController
@RequestMapping("/auth/password")
@Tag(name = "Password Management", description = "Change, forgot and reset password")
public class PasswordController {

    private final ChangePasswordUseCase changePassword;
    private final ForgotPasswordUseCase forgotPassword;
    private final ResetPasswordUseCase resetPassword;
    private final CachePort cache;

    @Value("${auth.rate-limit.forgot-password.max-attempts}")
    private int forgotMaxAttempts;

    @Value("${auth.rate-limit.forgot-password.window-seconds}")
    private int forgotWindowSeconds;

    public PasswordController(ChangePasswordUseCase changePassword,
                              ForgotPasswordUseCase forgotPassword,
                              ResetPasswordUseCase resetPassword,
                              CachePort cache) {
        this.changePassword = changePassword;
        this.forgotPassword = forgotPassword;
        this.resetPassword = resetPassword;
        this.cache = cache;
    }

    @PostMapping("/change")
    @Operation(summary = "Change password (requires current password)")
    public ResponseEntity<Void> change(@Valid @RequestBody ChangePasswordRequest request,
                                       @AuthenticationPrincipal Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        changePassword.changePassword(userId, request.currentPassword(), request.newPassword());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/forgot")
    @Operation(summary = "Request password reset email")
    public ResponseEntity<MessageResponse> forgot(@Valid @RequestBody ForgotPasswordRequest request) {
        String rateLimitKey = "forgot:" + request.email().toLowerCase().trim();

        if (cache.isRateLimited(rateLimitKey, forgotMaxAttempts, Duration.ofSeconds(forgotWindowSeconds))) {
            throw new RateLimitExceededException("Too many reset requests. Try again later.", forgotWindowSeconds);
        }

        cache.incrementCounter(rateLimitKey, Duration.ofSeconds(forgotWindowSeconds));
        forgotPassword.forgotPassword(request.email());

        return ResponseEntity.ok(new MessageResponse("If this email exists, a reset link has been sent"));
    }

    @PostMapping("/reset")
    @Operation(summary = "Reset password using email token")
    public ResponseEntity<Void> reset(@Valid @RequestBody ResetPasswordRequest request) {
        resetPassword.resetPassword(request.token(), request.newPassword());
        return ResponseEntity.noContent().build();
    }
}
