package com.javapratice.securegate.risk;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
public class VelocityTracker {

    private final StringRedisTemplate redis;
    private final Duration window;
    private final int maxChecks;

    public VelocityTracker(StringRedisTemplate redis,
                           @Value("${securegate.velocity.window:10m}") Duration window,
                           @Value("${securegate.velocity.max-checks:5}") int maxChecks) {
        this.redis = redis;
        this.window = window;
        this.maxChecks = maxChecks;
    }

    // Counts this check for the account and says whether it is going too fast.
    public boolean tooFast(String accountId) {
        try {
            String key = "velocity:" + accountId;
            Long count = redis.opsForValue().increment(key);   // adds 1, creates the key at 1
            if (count != null && count == 1L) {
                redis.expire(key, window);                     // the first check starts the clock
            }
            return count != null && count > maxChecks;
        } catch (RuntimeException e) {
            return false;   // Redis down: skip this one signal, the other rules still run
        }
    }
}