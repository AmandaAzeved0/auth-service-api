package com.amanda.authservice.domain.service;

import com.amanda.authservice.domain.exception.TokenExpiredException;
import com.amanda.authservice.domain.exception.UserNotFoundException;
import com.amanda.authservice.domain.model.RefreshToken;
import com.amanda.authservice.domain.model.User;
import com.amanda.authservice.domain.port.in.LogoutUseCase;
import com.amanda.authservice.domain.port.in.RefreshTokenUseCase;
import com.amanda.authservice.domain.port.out.CachePort;
import com.amanda.authservice.domain.port.out.RefreshTokenRepositoryPort;
import com.amanda.authservice.domain.port.out.TokenProviderPort;
import com.amanda.authservice.domain.port.out.UserRepositoryPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
public class TokenService implements RefreshTokenUseCase, LogoutUseCase {

    private static final Logger log = LoggerFactory.getLogger(TokenService.class);

    private final RefreshTokenRepositoryPort refreshTokenRepository;
    private final UserRepositoryPort userRepository;
    private final TokenProviderPort tokenProvider;
    private final CachePort cache;

    @Value("${auth.jwt.refresh-token-expiration}")
    private long refreshTokenExpirationSeconds;

    @Value("${auth.jwt.access-token-expiration}")
    private long accessTokenExpirationSeconds;

    public TokenService(RefreshTokenRepositoryPort refreshTokenRepository,
                        UserRepositoryPort userRepository,
                        TokenProviderPort tokenProvider,
                        CachePort cache) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.userRepository = userRepository;
        this.tokenProvider = tokenProvider;
        this.cache = cache;
    }

    @Override
    public RefreshResult refresh(String rawRefreshToken) {
        String tokenHash = tokenProvider.hashToken(rawRefreshToken);

        RefreshToken storedToken = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new TokenExpiredException("Refresh token is invalid or expired"));

        if (storedToken.isRevoked()) {
            log.warn("Reuse of revoked refresh token detected for user {}", storedToken.getUserId());
            refreshTokenRepository.revokeAllByUserId(storedToken.getUserId());
            throw new TokenExpiredException("Refresh token is invalid or expired");
        }

        if (storedToken.isExpired()) {
            throw new TokenExpiredException("Refresh token is invalid or expired");
        }

        storedToken.setRevoked(true);
        refreshTokenRepository.save(storedToken);

        User user = userRepository.findById(storedToken.getUserId())
                .orElseThrow(() -> new UserNotFoundException(storedToken.getUserId()));

        String newAccessToken = tokenProvider.generateAccessToken(user);
        String newRawRefreshToken = UUID.randomUUID().toString();

        RefreshToken newRefreshToken = new RefreshToken();
        newRefreshToken.setUserId(user.getId());
        newRefreshToken.setTokenHash(tokenProvider.hashToken(newRawRefreshToken));
        newRefreshToken.setExpiresAt(Instant.now().plusSeconds(refreshTokenExpirationSeconds));
        newRefreshToken.setRevoked(false);
        newRefreshToken.setCreatedAt(Instant.now());
        refreshTokenRepository.save(newRefreshToken);

        return new RefreshResult(
                newAccessToken,
                newRawRefreshToken,
                tokenProvider.getAccessTokenExpirationSeconds()
        );
    }

    @Override
    public void logout(String rawRefreshToken, String accessToken) {
        String tokenHash = tokenProvider.hashToken(rawRefreshToken);
        refreshTokenRepository.findByTokenHash(tokenHash).ifPresent(token -> {
            token.setRevoked(true);
            refreshTokenRepository.save(token);
        });

        if (accessToken != null) {
            cache.blacklistToken(accessToken, Duration.ofSeconds(accessTokenExpirationSeconds));
        }
    }
}
