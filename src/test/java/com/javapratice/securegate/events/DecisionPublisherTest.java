package com.javapratice.securegate.events;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;

import tools.jackson.databind.json.JsonMapper;

class DecisionPublisherTest {

    private final DecisionEvent event = new DecisionEvent(
            "acc-1", new BigDecimal("5000"), "APPROVE", "APPROVE", "APPROVE",
            "service", "2026-12-18T12:00:00Z");

    @SuppressWarnings("unchecked")
    private final KafkaTemplate<String, String> kafka = mock(KafkaTemplate.class);

    private final DecisionPublisher publisher =
            new DecisionPublisher(kafka, JsonMapper.builder().build());

    @Test
    void sendsJsonToTheTopicKeyedByAccount() {
        when(kafka.send(anyString(), anyString(), anyString()))
                .thenReturn(CompletableFuture.completedFuture(null));

        publisher.publish(event);

        verify(kafka).send(eq("risk.decisions"), eq("acc-1"), anyString());
    }

    @Test
    void aBrokenKafkaNeverBreaksTheCheck() {
        when(kafka.send(anyString(), anyString(), anyString()))
                .thenThrow(new RuntimeException("broker down"));

        assertThatCode(() -> publisher.publish(event)).doesNotThrowAnyException();
    }

    @Test
    void aFailedSendIsOnlyLogged() {
        when(kafka.send(anyString(), anyString(), anyString()))
                .thenReturn(CompletableFuture.failedFuture(new RuntimeException("timeout")));

        assertThatCode(() -> publisher.publish(event)).doesNotThrowAnyException();
    }
}