package com.javapratice.securegate.alerts;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;

import com.javapratice.securegate.events.DecisionEvent;

class AlertServiceTest {

    private final JdbcClient jdbc = mock(JdbcClient.class, RETURNS_DEEP_STUBS);
    private final AlertService service = new AlertService(jdbc);

    private DecisionEvent eventWith(String decision) {
        return new DecisionEvent("acc-1", new BigDecimal("5000"), decision, decision,
                "APPROVE", "service", "2026-12-18T12:00:00Z");
    }

    @Test
    void approvedPaymentsAreNotAlerts() {
        service.recordIfRisky(eventWith("APPROVE"));
        verifyNoInteractions(jdbc);
    }

    @Test
    void reviewAndBlockAreSaved() {
        service.recordIfRisky(eventWith("REVIEW"));
        service.recordIfRisky(eventWith("BLOCK"));
        verify(jdbc, times(2)).sql(anyString());
    }
}