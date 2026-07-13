package com.amanda.authservice.domain.service;

import com.amanda.authservice.domain.exception.InvalidCredentialsException;
import com.amanda.authservice.domain.model.RefreshToken;
import com.amanda.authservice.domain.model.Role;
import com.amanda.authservice.domain.model.User;
import com.amanda.authservice.domain.port.in.AuthenticateUserUseCase;
import com.amanda.authservice.domain.port.out.PasswordEncoderPort;
import com.amanda.authservice.domain.port.out.RefreshTokenRepositoryPort;
import com.amanda.authservice.domain.port.out.TokenProviderPort;
import com.amanda.authservice.domain.port.out.UserRepositoryPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {

    @Mock private UserRepositoryPort userRepository;
    @Mock private PasswordEncoderPort passwordEncoder;
    @Mock private TokenProviderPort tokenProvider;
    @Mock private RefreshTokenRepositoryPort refreshTokenRepository;

    @InjectMocks
    private AuthenticationService service;

    private User buildUser() {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("john@example.com");
        user.setPasswordHash("hashed");
        user.setName("John");
        user.setRole(Role.USER);
        user.setCreatedAt(Instant.now());
        user.setUpdatedAt(Instant.now());
        return user;
    }

    @Test
    void authenticate_success() {
        ReflectionTestUtils.setField(service, "refreshTokenExpirationSeconds", 604800L);

        User user = buildUser();
        when(userRepository.findByEmail("john@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Password1!", "hashed")).thenReturn(true);
        when(tokenProvider.generateAccessToken(user)).thenReturn("access.token");
        when(tokenProvider.hashToken(any())).thenReturn("hashedRefresh");
        when(tokenProvider.getAccessTokenExpirationSeconds()).thenReturn(900L);

        RefreshToken saved = new RefreshToken();
        saved.setId(UUID.randomUUID());
        when(refreshTokenRepository.save(any())).thenReturn(saved);

        AuthenticateUserUseCase.AuthResult result = service.authenticate("john@example.com", "Password1!");

        assertThat(result.accessToken()).isEqualTo("access.token");
        assertThat(result.refreshToken()).isNotNull();
        assertThat(result.expiresIn()).isEqualTo(900L);
        verify(refreshTokenRepository).save(any());
    }

    @Test
    void authenticate_userNotFound_throws() {
        when(userRepository.findByEmail(any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.authenticate("unknown@example.com", "Password1!"))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void authenticate_wrongPassword_throws() {
        User user = buildUser();
        when(userRepository.findByEmail("john@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "hashed")).thenReturn(false);

        assertThatThrownBy(() -> service.authenticate("john@example.com", "wrong"))
                .isInstanceOf(InvalidCredentialsException.class);

        verify(tokenProvider, never()).generateAccessToken(any());
    }
}
