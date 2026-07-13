package com.amanda.authservice.domain.service;

import com.amanda.authservice.domain.exception.InvalidPasswordException;
import com.amanda.authservice.domain.exception.TokenExpiredException;
import com.amanda.authservice.domain.model.PasswordResetToken;
import com.amanda.authservice.domain.model.Role;
import com.amanda.authservice.domain.model.User;
import com.amanda.authservice.domain.port.out.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PasswordServiceTest {

    @Mock private UserRepositoryPort userRepository;
    @Mock private PasswordEncoderPort passwordEncoder;
    @Mock private TokenProviderPort tokenProvider;
    @Mock private RefreshTokenRepositoryPort refreshTokenRepository;
    @Mock private PasswordResetTokenRepositoryPort resetTokenRepository;
    @Mock private EmailSenderPort emailSender;

    @InjectMocks
    private PasswordService service;

    private User buildUser(UUID id) {
        User user = new User();
        user.setId(id);
        user.setEmail("john@example.com");
        user.setName("John");
        user.setPasswordHash("oldHash");
        user.setRole(Role.USER);
        user.setCreatedAt(Instant.now());
        user.setUpdatedAt(Instant.now());
        return user;
    }

    @Test
    void changePassword_success() {
        UUID userId = UUID.randomUUID();
        User user = buildUser(userId);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("OldPass1!", "oldHash")).thenReturn(true);
        when(passwordEncoder.matches("NewPass1!", "oldHash")).thenReturn(false);
        when(passwordEncoder.encode("NewPass1!")).thenReturn("newHash");
        when(userRepository.save(any())).thenReturn(user);

        service.changePassword(userId, "OldPass1!", "NewPass1!");

        verify(userRepository).save(any());
        verify(refreshTokenRepository).revokeAllByUserId(userId);
    }

    @Test
    void changePassword_wrongCurrentPassword_throws() {
        UUID userId = UUID.randomUUID();
        when(userRepository.findById(userId)).thenReturn(Optional.of(buildUser(userId)));
        when(passwordEncoder.matches("wrong", "oldHash")).thenReturn(false);

        assertThatThrownBy(() -> service.changePassword(userId, "wrong", "NewPass1!"))
                .isInstanceOf(InvalidPasswordException.class);

        verify(userRepository, never()).save(any());
    }

    @Test
    void changePassword_samePassword_throws() {
        UUID userId = UUID.randomUUID();
        when(userRepository.findById(userId)).thenReturn(Optional.of(buildUser(userId)));
        when(passwordEncoder.matches("OldPass1!", "oldHash")).thenReturn(true);
        when(passwordEncoder.matches("OldPass1!", "oldHash")).thenReturn(true);

        assertThatThrownBy(() -> service.changePassword(userId, "OldPass1!", "OldPass1!"))
                .isInstanceOf(InvalidPasswordException.class);
    }

    @Test
    void forgotPassword_emailExists_sendsEmail() {
        UUID userId = UUID.randomUUID();
        User user = buildUser(userId);

        when(userRepository.findByEmail("john@example.com")).thenReturn(Optional.of(user));
        when(tokenProvider.hashToken(any())).thenReturn("tokenHash");

        PasswordResetToken saved = new PasswordResetToken();
        saved.setId(UUID.randomUUID());
        when(resetTokenRepository.save(any())).thenReturn(saved);

        service.forgotPassword("john@example.com");

        verify(resetTokenRepository).revokeAllByUserId(userId);
        verify(resetTokenRepository).save(any());
        verify(emailSender).sendPasswordResetEmail(eq("john@example.com"), any());
    }

    @Test
    void forgotPassword_emailNotFound_doesNothing() {
        when(userRepository.findByEmail("unknown@example.com")).thenReturn(Optional.empty());

        service.forgotPassword("unknown@example.com");

        verify(emailSender, never()).sendPasswordResetEmail(any(), any());
    }

    @Test
    void resetPassword_success() {
        UUID userId = UUID.randomUUID();
        User user = buildUser(userId);

        PasswordResetToken token = new PasswordResetToken();
        token.setId(UUID.randomUUID());
        token.setUserId(userId);
        token.setTokenHash("tokenHash");
        token.setExpiresAt(Instant.now().plusSeconds(1800));
        token.setUsed(false);

        when(tokenProvider.hashToken("rawToken")).thenReturn("tokenHash");
        when(resetTokenRepository.findByTokenHash("tokenHash")).thenReturn(Optional.of(token));
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(passwordEncoder.encode("NewPass1!")).thenReturn("newHash");
        when(userRepository.save(any())).thenReturn(user);
        when(resetTokenRepository.save(any())).thenReturn(token);

        service.resetPassword("rawToken", "NewPass1!");

        verify(userRepository).save(argThat(u -> u.getPasswordHash().equals("newHash")));
        verify(resetTokenRepository).save(argThat(t -> t.isUsed()));
        verify(refreshTokenRepository).revokeAllByUserId(userId);
    }

    @Test
    void resetPassword_invalidToken_throws() {
        when(tokenProvider.hashToken(any())).thenReturn("hash");
        when(resetTokenRepository.findByTokenHash("hash")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.resetPassword("bad", "NewPass1!"))
                .isInstanceOf(TokenExpiredException.class);
    }

    @Test
    void resetPassword_usedToken_throws() {
        PasswordResetToken used = new PasswordResetToken();
        used.setId(UUID.randomUUID());
        used.setUserId(UUID.randomUUID());
        used.setTokenHash("hash");
        used.setExpiresAt(Instant.now().plusSeconds(1800));
        used.setUsed(true);

        when(tokenProvider.hashToken("rawToken")).thenReturn("hash");
        when(resetTokenRepository.findByTokenHash("hash")).thenReturn(Optional.of(used));

        assertThatThrownBy(() -> service.resetPassword("rawToken", "NewPass1!"))
                .isInstanceOf(TokenExpiredException.class);
    }
}
