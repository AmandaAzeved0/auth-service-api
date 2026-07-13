package com.amanda.authservice.adapter.out.cache;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import com.amanda.authservice.TestKeyPairHolder;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Testcontainers
class RedisCacheAdapterIT {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("authservice")
            .withUsername("authservice")
            .withPassword("authservice-dev");

    @Container
    @SuppressWarnings("resource")
    static GenericContainer<?> redis = new GenericContainer<>(DockerImageName.parse("redis:7-alpine"))
            .withExposedPorts(6379);

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", () -> redis.getMappedPort(6379));
        registry.add("spring.cloud.vault.enabled", () -> "false");
        registry.add("spring.flyway.enabled", () -> "true");
        registry.add("JWT_PRIVATE_KEY", () -> TestKeyPairHolder.PRIVATE_KEY_PEM);
        registry.add("JWT_PUBLIC_KEY", () -> TestKeyPairHolder.PUBLIC_KEY_PEM);
    }

    @Autowired
    private RedisCacheAdapter cache;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @BeforeEach
    void cleanRedis() {
        var keys = redisTemplate.keys("*");
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
        }
    }

    @Test
    void isRateLimited_belowLimit_returnsFalse() {
        cache.incrementCounter("test:key", Duration.ofSeconds(60));
        cache.incrementCounter("test:key", Duration.ofSeconds(60));

        assertThat(cache.isRateLimited("test:key", 5, Duration.ofSeconds(60))).isFalse();
    }

    @Test
    void isRateLimited_atLimit_returnsTrue() {
        for (int i = 0; i < 5; i++) {
            cache.incrementCounter("limit:key", Duration.ofSeconds(60));
        }

        assertThat(cache.isRateLimited("limit:key", 5, Duration.ofSeconds(60))).isTrue();
    }

    @Test
    void resetCounter_clearsCounter() {
        for (int i = 0; i < 5; i++) {
            cache.incrementCounter("reset:key", Duration.ofSeconds(60));
        }
        assertThat(cache.isRateLimited("reset:key", 5, Duration.ofSeconds(60))).isTrue();

        cache.resetCounter("reset:key");

        assertThat(cache.isRateLimited("reset:key", 5, Duration.ofSeconds(60))).isFalse();
    }

    @Test
    void blacklistToken_andIsBlacklisted() {
        assertThat(cache.isTokenBlacklisted("some-jti")).isFalse();

        cache.blacklistToken("some-jti", Duration.ofSeconds(900));

        assertThat(cache.isTokenBlacklisted("some-jti")).isTrue();
    }

    @Test
    void getFailureCount_returnsCount() {
        assertThat(cache.getFailureCount("failures:user")).isZero();

        cache.incrementCounter("failures:user", Duration.ofMinutes(15));
        cache.incrementCounter("failures:user", Duration.ofMinutes(15));

        assertThat(cache.getFailureCount("failures:user")).isEqualTo(2);
    }
}
