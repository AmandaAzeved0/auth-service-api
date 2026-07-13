package com.amanda.authservice.domain.service;

import com.amanda.authservice.domain.exception.InvalidPasswordException;
import com.amanda.authservice.domain.exception.TokenExpiredException;
import com.amanda.authservice.domain.exception.UserNotFoundException;
import com.amanda.authservice.domain.model.PasswordResetToken;
import com.amanda.authservice.domain.model.User;
import com.amanda.authservice.domain.port.in.ChangePasswordUseCase;
import com.amanda.authservice.domain.port.in.ForgotPasswordUseCase;
import com.amanda.authservice.domain.port.in.ResetPasswordUseCase;
import com.amanda.authservice.domain.port.out.EmailSenderPort;
import com.amanda.authservice.domain.port.out.PasswordEncoderPort;
import com.amanda.authservice.domain.port.out.PasswordResetTokenRepositoryPort;
import com.amanda.authservice.domain.port.out.RefreshTokenRepositoryPort;
import com.amanda.authservice.domain.port.out.TokenProviderPort;
import com.amanda.authservice.domain.port.out.UserRepositoryPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
public class PasswordService implements ChangePasswordUseCase, ForgotPasswordUseCase, ResetPasswordUseCase {

    private static final Logger log = LoggerFactory.getLogger(PasswordService.class);
    private static final long RESET_TOKEN_EXPIRATION_MINUTES = 30;

    private final UserRepositoryPort userRepository;
    private final PasswordEncoderPort passwordEncoder;
    private final TokenProviderPort tokenProvider;
    private final RefreshTokenRepositoryPort refreshTokenRepository;
    private final PasswordResetTokenRepositoryPort resetTokenRepository;
    private final EmailSenderPort emailSender;

    public PasswordService(UserRepositoryPort userRepository,
                           PasswordEncoderPort passwordEncoder,
                           TokenProviderPort tokenProvider,
                           RefreshTokenRepositoryPort refreshTokenRepository,
                           PasswordResetTokenRepositoryPort resetTokenRepository,
                           EmailSenderPort emailSender) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenProvider = tokenProvider;
        this.refreshTokenRepository = refreshTokenRepository;
        this.resetTokenRepository = resetTokenRepository;
        this.emailSender = emailSender;
    }

    @Override
    public void changePassword(UUID userId, String currentPassword, String newPassword) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));

        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new InvalidPasswordException("Current password is incorrect");
        }

        if (passwordEncoder.matches(newPassword, user.getPasswordHash())) {
            throw new InvalidPasswordException("New password must be different from current password");
        }

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setUpdatedAt(Instant.now());
        userRepository.save(user);

        refreshTokenRepository.revokeAllByUserId(userId);
    }

    @Override
    public void forgotPassword(String email) {
        userRepository.findByEmail(email.toLowerCase().trim()).ifPresent(user -> {
            resetTokenRepository.revokeAllByUserId(user.getId());

            String rawToken = UUID.randomUUID().toString();

            PasswordResetToken resetToken = new PasswordResetToken();
            resetToken.setUserId(user.getId());
            resetToken.setTokenHash(tokenProvider.hashToken(rawToken));
            resetToken.setExpiresAt(Instant.now().plusSeconds(RESET_TOKEN_EXPIRATION_MINUTES * 60));
            resetToken.setUsed(false);
            resetToken.setCreatedAt(Instant.now());
            resetTokenRepository.save(resetToken);

            emailSender.sendPasswordResetEmail(user.getEmail(), rawToken);
        });
    }

    @Override
    public void resetPassword(String rawToken, String newPassword) {
        String tokenHash = tokenProvider.hashToken(rawToken);

        PasswordResetToken resetToken = resetTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new TokenExpiredException("Token is invalid or expired"));

        if (!resetToken.isValid()) {
            throw new TokenExpiredException("Token is invalid or expired");
        }

        User user = userRepository.findById(resetToken.getUserId())
                .orElseThrow(() -> new UserNotFoundException(resetToken.getUserId()));

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setUpdatedAt(Instant.now());
        userRepository.save(user);

        resetToken.setUsed(true);
        resetTokenRepository.save(resetToken);

        refreshTokenRepository.revokeAllByUserId(user.getId());
    }
}
