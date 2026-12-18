package com.javapratice.securegate.alerts;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import org.junit.jupiter.api.Test;

import com.javapratice.securegate.events.DecisionEvent;

import tools.jackson.databind.json.JsonMapper;

class AlertListenerTest {

    private final AlertService service = mock(AlertService.class);
    private final AlertListener listener =
            new AlertListener(JsonMapper.builder().build(), service);

    @Test
    void aReadableEventIsPassedOn() {
        listener.onDecision("""
                {"accountId":"acc-1","amount":5000,"decision":"BLOCK","ruleDecision":"BLOCK",
                 "aiDecision":"APPROVE","checkedBy":"service","occurredAt":"2026-12-18T12:00:00Z"}
                """);
        verify(service).recordIfRisky(any(DecisionEvent.class));
    }

    @Test
    void garbageIsSkippedWithoutFailing() {
        listener.onDecision("this is not json");
        verifyNoInteractions(service);
    }
}