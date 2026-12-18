package com.javapratice.securegate.risk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.jdbc.core.simple.JdbcClient;

import com.javapratice.securegate.events.DecisionEvent;
import com.javapratice.securegate.events.DecisionPublisher;

public class RiskServiceTest {

    // A fake publisher, so no test needs Kafka
    private final DecisionPublisher publisher = mock(DecisionPublisher.class);

    // A RiskService with a fake AI and a fake database
    private RiskService serviceWhereAiSays(String reply) {
        return serviceWhereAiSays(reply, false);
    }

    private RiskService serviceWhereAiSays(String reply, boolean tooFast) {
        ChatClient chatClient = mock(ChatClient.class, RETURNS_DEEP_STUBS);
        when(chatClient.prompt().system(anyString()).user(anyString()).call().content())
                .thenReturn(reply);
        return serviceWith(chatClient, Duration.ofSeconds(5), tooFast);
    }

    // Same, but the AI call blows up, like Ollama being down
    private RiskService serviceWhereAiFails() {
        ChatClient chatClient = mock(ChatClient.class, RETURNS_DEEP_STUBS);
        when(chatClient.prompt().system(anyString()).user(anyString()).call().content())
                .thenThrow(new RuntimeException("Ollama is down"));
        return serviceWith(chatClient, Duration.ofSeconds(5), false);
    }

    // Same, but the AI takes 2 seconds while we only wait 200 milliseconds
    private RiskService serviceWhereAiIsSlow() {
        ChatClient chatClient = mock(ChatClient.class, RETURNS_DEEP_STUBS);
        when(chatClient.prompt().system(anyString()).user(anyString()).call().content())
                .thenAnswer(invocation -> {
                    Thread.sleep(2000);
                    return "APPROVE";
                });
        return serviceWith(chatClient, Duration.ofMillis(200), false);
    }

    private RiskService serviceWith(ChatClient chatClient, Duration timeout, boolean tooFast) {
        ChatClient.Builder builder = mock(ChatClient.Builder.class);
        when(builder.build()).thenReturn(chatClient);

        VelocityTracker velocity = mock(VelocityTracker.class);
        when(velocity.tooFast(anyString())).thenReturn(tooFast);

        return new RiskService(builder, mock(JdbcClient.class, RETURNS_DEEP_STUBS),
                velocity, publisher, timeout);
    }

    private RiskService.Request calmPayment() {
        return new RiskService.Request("acc-1", new BigDecimal("5000"), false, false, 14);
    }

    @Test
    void threeWarningSignsAreBlockedEvenIfAiApproves() {
        var request = new RiskService.Request("acc-1", new BigDecimal("2000000"), true, true, 14);
        var result = serviceWhereAiSays("APPROVE").check(request, "tester");
        assertEquals(RiskService.Decision.BLOCK, result.decision());
    }

    @Test
    void aiCannotBlockOnItsOwn() {
        var result = serviceWhereAiSays("BLOCK").check(calmPayment(), "tester");
        assertEquals(RiskService.Decision.REVIEW, result.decision());
    }

    @Test
    void whenAiFailsAnApprovedPaymentGoesToReview() {
        var result = serviceWhereAiFails().check(calmPayment(), "tester");
        assertEquals(RiskService.Decision.REVIEW, result.decision());
        assertFalse(result.aiAnswered());
        assertNull(result.aiDecision());
    }

    @Test
    void whenAiIsTooSlowWeStopWaitingAndPlaySafe() {
        var result = serviceWhereAiIsSlow().check(calmPayment(), "tester");
        assertEquals(RiskService.Decision.REVIEW, result.decision());
        assertFalse(result.aiAnswered());
    }

    @Test
    void tooManyRecentChecksPlusTwoOtherSignsIsBlocked() {
        // new device + new recipient = 2 signs, and going too fast makes 3
        var request = new RiskService.Request("acc-1", new BigDecimal("5000"), true, true, 14);
        var result = serviceWhereAiSays("REVIEW", true).check(request, "tester");
        assertEquals(RiskService.Decision.BLOCK, result.ruleDecision());
        assertEquals(RiskService.Decision.BLOCK, result.decision());
    }

    @Test
    void tooManyRecentChecksAloneIsOnlyOneSignAndStaysApproved() {
        var result = serviceWhereAiSays("APPROVE", true).check(calmPayment(), "tester");
        assertEquals(RiskService.Decision.APPROVE, result.ruleDecision());
        assertEquals(RiskService.Decision.APPROVE, result.decision());
    }

    @Test
    void everyCheckPublishesOneDecisionEvent() {
        serviceWhereAiSays("APPROVE").check(calmPayment(), "tester");
        verify(publisher).publish(any(DecisionEvent.class));
    }
}