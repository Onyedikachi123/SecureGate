package com.javapratice.securegate.security;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
public class RateLimiter {

    private final StringRedisTemplate redis;
    private final int perMinute;

    public RateLimiter(StringRedisTemplate redis,
                       @Value("${securegate.rate-limit.per-minute:60}") int perMinute) {
        this.redis = redis;
        this.perMinute = perMinute;
    }

    // Counts one call for this user. True means: over the limit, refuse it.
    public boolean tooManyRequests(String username) {
        try {
            long minute = System.currentTimeMillis() / 60_000;      // changes every minute
            String key = "rate:" + username + ":" + minute;
            Long count = redis.opsForValue().increment(key);
            if (count != null && count == 1L) {
                redis.expire(key, Duration.ofMinutes(2));           // old minutes clean themselves up
            }
            return count != null && count > perMinute;
        } catch (RuntimeException e) {
            return false;   // Redis down: let the call through rather than stop all payments
        }
    }
}