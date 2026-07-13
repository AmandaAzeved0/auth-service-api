package com.amanda.authservice.domain.service;

import com.amanda.authservice.domain.exception.TokenExpiredException;
import com.amanda.authservice.domain.model.RefreshToken;
import com.amanda.authservice.domain.model.Role;
import com.amanda.authservice.domain.model.User;
import com.amanda.authservice.domain.port.out.CachePort;
import com.amanda.authservice.domain.port.out.RefreshTokenRepositoryPort;
import com.amanda.authservice.domain.port.out.TokenProviderPort;
import com.amanda.authservice.domain.port.out.UserRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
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
class TokenServiceTest {

    @Mock private RefreshTokenRepositoryPort refreshTokenRepository;
    @Mock private UserRepositoryPort userRepository;
    @Mock private TokenProviderPort tokenProvider;
    @Mock private CachePort cache;

    @InjectMocks
    private TokenService service;

    @BeforeEach
    void setup() {
        ReflectionTestUtils.setField(service, "refreshTokenExpirationSeconds", 604800L);
        ReflectionTestUtils.setField(service, "accessTokenExpirationSeconds", 900L);
    }

    private User buildUser(UUID id) {
        User user = new User();
        user.setId(id);
        user.setEmail("john@example.com");
        user.setName("John");
        user.setRole(Role.USER);
        user.setCreatedAt(Instant.now());
        user.setUpdatedAt(Instant.now());
        return user;
    }

    private RefreshToken buildValidToken(UUID userId) {
        RefreshToken token = new RefreshToken();
        token.setId(UUID.randomUUID());
        token.setUserId(userId);
        token.setTokenHash("hashedToken");
        token.setExpiresAt(Instant.now().plusSeconds(3600));
        token.setRevoked(false);
        token.setCreatedAt(Instant.now());
        return token;
    }

    @Test
    void refresh_success_rotatesToken() {
        UUID userId = UUID.randomUUID();
        RefreshToken existing = buildValidToken(userId);
        User user = buildUser(userId);

        when(tokenProvider.hashToken("rawToken")).thenReturn("hashedToken");
        when(refreshTokenRepository.findByTokenHash("hashedToken")).thenReturn(Optional.of(existing));
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(tokenProvider.generateAccessToken(user)).thenReturn("newAccess");
        when(tokenProvider.hashToken(argThat(s -> !s.equals("rawToken")))).thenReturn("newHash");
        when(tokenProvider.getAccessTokenExpirationSeconds()).thenReturn(900L);

        RefreshToken newStored = buildValidToken(userId);
        when(refreshTokenRepository.save(any())).thenReturn(newStored);

        var result = service.refresh("rawToken");

        assertThat(result.accessToken()).isEqualTo("newAccess");
        assertThat(result.expiresIn()).isEqualTo(900L);
        verify(refreshTokenRepository, times(2)).save(any());
    }

    @Test
    void refresh_tokenNotFound_throws() {
        when(tokenProvider.hashToken(any())).thenReturn("hash");
        when(refreshTokenRepository.findByTokenHash("hash")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.refresh("invalid"))
                .isInstanceOf(TokenExpiredException.class);
    }

    @Test
    void refresh_revokedToken_revokesAllAndThrows() {
        UUID userId = UUID.randomUUID();
        RefreshToken revoked = buildValidToken(userId);
        revoked.setRevoked(true);

        when(tokenProvider.hashToken("rawToken")).thenReturn("hashedToken");
        when(refreshTokenRepository.findByTokenHash("hashedToken")).thenReturn(Optional.of(revoked));

        assertThatThrownBy(() -> service.refresh("rawToken"))
                .isInstanceOf(TokenExpiredException.class);

        verify(refreshTokenRepository).revokeAllByUserId(userId);
    }

    @Test
    void refresh_expiredToken_throws() {
        UUID userId = UUID.randomUUID();
        RefreshToken expired = buildValidToken(userId);
        expired.setExpiresAt(Instant.now().minusSeconds(1));

        when(tokenProvider.hashToken("rawToken")).thenReturn("hashedToken");
        when(refreshTokenRepository.findByTokenHash("hashedToken")).thenReturn(Optional.of(expired));

        assertThatThrownBy(() -> service.refresh("rawToken"))
                .isInstanceOf(TokenExpiredException.class);
    }

    @Test
    void logout_revokesToken() {
        UUID userId = UUID.randomUUID();
        RefreshToken token = buildValidToken(userId);

        when(tokenProvider.hashToken("rawToken")).thenReturn("hashedToken");
        when(refreshTokenRepository.findByTokenHash("hashedToken")).thenReturn(Optional.of(token));
        when(refreshTokenRepository.save(any())).thenReturn(token);

        service.logout("rawToken", "jtiValue");

        verify(refreshTokenRepository).save(argThat(t -> t.isRevoked()));
        verify(cache).blacklistToken(eq("jtiValue"), any());
    }
}
