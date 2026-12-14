package com.javapratice.securegate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.jdbc.core.simple.JdbcClient;

class RiskServiceTest {

    // A RiskService with a fake AI and a fake database
    private RiskService serviceWhereAiSays(String reply) {
        ChatClient chatClient = mock(ChatClient.class, RETURNS_DEEP_STUBS);
        when(chatClient.prompt().system(anyString()).user(anyString()).call().content())
                .thenReturn(reply);

        ChatClient.Builder builder = mock(ChatClient.Builder.class);
        when(builder.build()).thenReturn(chatClient);

        return new RiskService(builder, mock(JdbcClient.class, RETURNS_DEEP_STUBS));
    }

    @Test
    void threeWarningSignsAreBlockedEvenIfAiApproves() {
        var request = new RiskService.Request(new BigDecimal("2000000"), true, true, 14);
        var result = serviceWhereAiSays("APPROVE").check(request);
        assertEquals(RiskService.Decision.BLOCK, result.decision());
    }

    @Test
    void aiCannotBlockOnItsOwn() {
        var request = new RiskService.Request(new BigDecimal("5000"), false, false, 14);
        var result = serviceWhereAiSays("BLOCK").check(request);
        assertEquals(RiskService.Decision.REVIEW, result.decision());
    }
}