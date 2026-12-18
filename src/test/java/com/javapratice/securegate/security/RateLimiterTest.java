package com.javapratice.securegate.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import java.time.Duration;

import com.javapratice.securegate.security.RateLimiter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

class RateLimiterTest {

    private StringRedisTemplate redis;
    private ValueOperations<String, String> ops;
    private RateLimiter limiter;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        redis = mock(StringRedisTemplate.class);
        ops = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(ops);
        limiter = new RateLimiter(redis, 60);
    }

    @Test
    void firstCallOfTheMinuteIsAllowedAndStartsTheCleanupClock() {
        when(ops.increment(anyString())).thenReturn(1L);
        assertFalse(limiter.tooManyRequests("service"));
        verify(redis).expire(anyString(), eq(Duration.ofMinutes(2)));
    }

    @Test
    void sixtiethCallIsStillAllowed() {
        when(ops.increment(anyString())).thenReturn(60L);
        assertFalse(limiter.tooManyRequests("service"));
    }

    @Test
    void sixtyFirstCallIsRefused() {
        when(ops.increment(anyString())).thenReturn(61L);
        assertTrue(limiter.tooManyRequests("service"));
    }

    @Test
    void redisBeingDownLetsCallsThrough() {
        when(ops.increment(anyString())).thenThrow(new RuntimeException("Redis is down"));
        assertFalse(limiter.tooManyRequests("service"));
    }
}