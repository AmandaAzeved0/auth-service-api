package com.amanda.authservice.domain.port.out;

import java.time.Duration;

public interface CachePort {
    boolean isRateLimited(String key, int maxAttempts, Duration window);
    void incrementCounter(String key, Duration window);
    void resetCounter(String key);
    void blacklistToken(String tokenJti, Duration ttl);
    boolean isTokenBlacklisted(String tokenJti);
    int getFailureCount(String key);
}
