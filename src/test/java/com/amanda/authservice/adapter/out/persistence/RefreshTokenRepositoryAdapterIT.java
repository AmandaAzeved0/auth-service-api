package com.amanda.authservice.adapter.out.persistence;

import com.amanda.authservice.adapter.out.persistence.adapter.RefreshTokenRepositoryAdapter;
import com.amanda.authservice.adapter.out.persistence.adapter.UserRepositoryAdapter;
import com.amanda.authservice.adapter.out.persistence.mapper.PersistenceMapper;
import com.amanda.authservice.domain.model.RefreshToken;
import com.amanda.authservice.domain.model.Role;
import com.amanda.authservice.domain.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({UserRepositoryAdapter.class, RefreshTokenRepositoryAdapter.class, PersistenceMapper.class})
class RefreshTokenRepositoryAdapterIT {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("authservice")
            .withUsername("authservice")
            .withPassword("authservice-dev");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.flyway.enabled", () -> "true");
    }

    @Autowired private UserRepositoryAdapter userRepository;
    @Autowired private RefreshTokenRepositoryAdapter refreshTokenRepository;

    private User savedUser() {
        User user = new User();
        user.setEmail("john@example.com");
        user.setName("John");
        user.setPasswordHash("hashed");
        user.setRole(Role.USER);
        user.setEmailVerified(false);
        user.setCreatedAt(Instant.now());
        user.setUpdatedAt(Instant.now());
        return userRepository.save(user);
    }

    @Test
    void save_andFindByTokenHash() {
        User user = savedUser();

        RefreshToken token = new RefreshToken();
        token.setUserId(user.getId());
        token.setTokenHash("myhash123");
        token.setExpiresAt(Instant.now().plusSeconds(3600));
        token.setRevoked(false);
        token.setCreatedAt(Instant.now());

        refreshTokenRepository.save(token);

        Optional<RefreshToken> found = refreshTokenRepository.findByTokenHash("myhash123");
        assertThat(found).isPresent();
        assertThat(found.get().isRevoked()).isFalse();
        assertThat(found.get().getUserId()).isEqualTo(user.getId());
    }

    @Test
    void revokeAllByUserId_revokesActiveTokens() {
        User user = savedUser();

        for (int i = 0; i < 3; i++) {
            RefreshToken token = new RefreshToken();
            token.setUserId(user.getId());
            token.setTokenHash("hash" + i);
            token.setExpiresAt(Instant.now().plusSeconds(3600));
            token.setRevoked(false);
            token.setCreatedAt(Instant.now());
            refreshTokenRepository.save(token);
        }

        refreshTokenRepository.revokeAllByUserId(user.getId());

        for (int i = 0; i < 3; i++) {
            Optional<RefreshToken> found = refreshTokenRepository.findByTokenHash("hash" + i);
            assertThat(found).isPresent();
            assertThat(found.get().isRevoked()).isTrue();
        }
    }
}
