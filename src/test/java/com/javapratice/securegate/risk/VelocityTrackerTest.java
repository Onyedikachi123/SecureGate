package com.javapratice.securegate.risk;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import java.time.Duration;

import com.javapratice.securegate.risk.VelocityTracker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

class VelocityTrackerTest {

    private StringRedisTemplate redis;
    private ValueOperations<String, String> ops;
    private VelocityTracker tracker;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        redis = mock(StringRedisTemplate.class);
        ops = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(ops);
        tracker = new VelocityTracker(redis, Duration.ofMinutes(10), 5);
    }

    @Test
    void firstCheckStartsTheTenMinuteClock() {
        when(ops.increment("velocity:acc-1")).thenReturn(1L);
        assertFalse(tracker.tooFast("acc-1"));
        verify(redis).expire("velocity:acc-1", Duration.ofMinutes(10));
    }

    @Test
    void fifthCheckIsStillFine() {
        when(ops.increment("velocity:acc-1")).thenReturn(5L);
        assertFalse(tracker.tooFast("acc-1"));
    }

    @Test
    void sixthCheckIsTooFast() {
        when(ops.increment("velocity:acc-1")).thenReturn(6L);
        assertTrue(tracker.tooFast("acc-1"));
        verify(redis, never()).expire(anyString(), any(Duration.class));
    }

    @Test
    void redisBeingDownDoesNotBreakTheCheck() {
        when(ops.increment(anyString())).thenThrow(new RuntimeException("Redis is down"));
        assertFalse(tracker.tooFast("acc-1"));
    }
}