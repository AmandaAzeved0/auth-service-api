package com.amanda.authservice.domain.service;

import com.amanda.authservice.domain.exception.InvalidCredentialsException;
import com.amanda.authservice.domain.model.RefreshToken;
import com.amanda.authservice.domain.model.User;
import com.amanda.authservice.domain.port.in.AuthenticateUserUseCase;
import com.amanda.authservice.domain.port.out.PasswordEncoderPort;
import com.amanda.authservice.domain.port.out.RefreshTokenRepositoryPort;
import com.amanda.authservice.domain.port.out.TokenProviderPort;
import com.amanda.authservice.domain.port.out.UserRepositoryPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
public class AuthenticationService implements AuthenticateUserUseCase {

    private final UserRepositoryPort userRepository;
    private final PasswordEncoderPort passwordEncoder;
    private final TokenProviderPort tokenProvider;
    private final RefreshTokenRepositoryPort refreshTokenRepository;

    @Value("${auth.jwt.refresh-token-expiration}")
    private long refreshTokenExpirationSeconds;

    public AuthenticationService(UserRepositoryPort userRepository,
                                 PasswordEncoderPort passwordEncoder,
                                 TokenProviderPort tokenProvider,
                                 RefreshTokenRepositoryPort refreshTokenRepository) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenProvider = tokenProvider;
        this.refreshTokenRepository = refreshTokenRepository;
    }

    @Override
    public AuthResult authenticate(String email, String password) {
        User user = userRepository.findByEmail(email.toLowerCase().trim())
                .orElseThrow(InvalidCredentialsException::new);

        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }

        String accessToken = tokenProvider.generateAccessToken(user);
        String rawRefreshToken = UUID.randomUUID().toString();

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUserId(user.getId());
        refreshToken.setTokenHash(tokenProvider.hashToken(rawRefreshToken));
        refreshToken.setExpiresAt(Instant.now().plusSeconds(refreshTokenExpirationSeconds));
        refreshToken.setRevoked(false);
        refreshToken.setCreatedAt(Instant.now());
        refreshTokenRepository.save(refreshToken);

        return new AuthResult(
                accessToken,
                rawRefreshToken,
                tokenProvider.getAccessTokenExpirationSeconds(),
                user
        );
    }
}
