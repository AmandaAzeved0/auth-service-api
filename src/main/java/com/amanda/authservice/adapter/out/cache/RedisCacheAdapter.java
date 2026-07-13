package com.amanda.authservice.adapter.out.cache;

import com.amanda.authservice.domain.port.out.CachePort;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class RedisCacheAdapter implements CachePort {

    // Prefixo único para todos os contadores (rate limit por IP e falhas por conta).
    // A distinção de namespace vem da própria key do caller (ex.: "login:ip:x" vs "login:account:y").
    private static final String COUNTER_PREFIX = "counter:";
    private static final String BLACKLIST_PREFIX = "token_blacklist:";

    private final StringRedisTemplate redisTemplate;

    public RedisCacheAdapter(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public boolean isRateLimited(String key, int maxAttempts, Duration window) {
        String redisKey = COUNTER_PREFIX + key;
        String value = redisTemplate.opsForValue().get(redisKey);
        if (value == null) {
            return false;
        }
        return Integer.parseInt(value) >= maxAttempts;
    }

    @Override
    public void incrementCounter(String key, Duration window) {
        String redisKey = COUNTER_PREFIX + key;
        Long count = redisTemplate.opsForValue().increment(redisKey);
        if (count != null && count == 1) {
            redisTemplate.expire(redisKey, window);
        }
    }

    @Override
    public void resetCounter(String key) {
        redisTemplate.delete(COUNTER_PREFIX + key);
    }

    @Override
    public void blacklistToken(String tokenJti, Duration ttl) {
        redisTemplate.opsForValue().set(BLACKLIST_PREFIX + tokenJti, "1", ttl);
    }

    @Override
    public boolean isTokenBlacklisted(String tokenJti) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(BLACKLIST_PREFIX + tokenJti));
    }

    @Override
    public int getFailureCount(String key) {
        String redisKey = COUNTER_PREFIX + key;
        String value = redisTemplate.opsForValue().get(redisKey);
        return value == null ? 0 : Integer.parseInt(value);
    }
}
