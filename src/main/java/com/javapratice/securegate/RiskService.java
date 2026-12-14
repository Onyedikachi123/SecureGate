package com.javapratice.securegate;

import java.math.BigDecimal;
import org.springframework.jdbc.core.simple.JdbcClient;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;
import java.util.List;


@Service
public class RiskService {

    // Ordered from least to most strict
    public enum Decision { APPROVE, REVIEW, BLOCK }

    public record Request(@NotNull @Positive BigDecimal amount,
                          boolean newDevice,
                          boolean newRecipient,
                          @Min(0) @Max(23) int hour) {}

    public record Result(Decision decision, Decision ruleDecision,
                         Decision aiDecision, boolean aiAnswered) {}

    public record HistoryItem(long id, BigDecimal amount, boolean newDevice,
                              boolean newRecipient, int hourOfDay,
                              String decision, String ruleDecision, String aiDecision) {}

    private static final BigDecimal LARGE = new BigDecimal("1000000");

    private final ChatClient chatClient;
    private final JdbcClient jdbc;

    public RiskService(ChatClient.Builder builder, JdbcClient jdbc) {
        this.chatClient = builder.build();
        this.jdbc = jdbc;
    }

    public Result check(Request request) {
        Decision rule = applyRules(request);
        Decision ai = askAi(request);
        boolean answered = ai != null;

        // Only the rules can BLOCK. The AI can raise APPROVE to REVIEW.
        Decision result = rule;
        if (rule == Decision.APPROVE && ai != Decision.APPROVE) {
            result = Decision.REVIEW;
        }
        jdbc.sql("""
                insert into risk_check (amount, new_device, new_recipient, hour_of_day,
                                        decision, rule_decision, ai_decision)
                values (:amount, :newDevice, :newRecipient, :hour, :decision, :rule, :ai)
                """)
                .param("amount", request.amount())
                .param("newDevice", request.newDevice())
                .param("newRecipient", request.newRecipient())
                .param("hour", request.hour())
                .param("decision", result.name())
                .param("rule", rule.name())
                .param("ai", ai == null ? null : ai.name(), java.sql.Types.VARCHAR)
                .update();
        
        return new Result(result, rule, ai, answered);
    }

    public record Stats(long total, long approved, long reviewed, long blocked,
                        long aiNoAnswer, long aiTooLenient, long aiTooStrict) {}

    public List<HistoryItem> history(int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 100));
        return jdbc.sql("""
            select id, amount, new_device, new_recipient, hour_of_day,
                   decision, rule_decision, ai_decision
            from risk_check
            order by id desc
            limit :limit
            """)
                .param("limit", safeLimit)
                .query(HistoryItem.class)
                .list();
    }

    public Stats stats() {
        return jdbc.sql("""
            select count(*) as total,
                   count(case when decision = 'APPROVE' then 1 end) as approved,
                   count(case when decision = 'REVIEW' then 1 end) as reviewed,
                   count(case when decision = 'BLOCK' then 1 end) as blocked,
                   count(case when ai_decision is null then 1 end) as ai_no_answer,
                   count(case when (ai_decision = 'APPROVE' and rule_decision <> 'APPROVE')
                                or (ai_decision = 'REVIEW' and rule_decision = 'BLOCK')
                              then 1 end) as ai_too_lenient,
                   count(case when (ai_decision = 'BLOCK' and rule_decision <> 'BLOCK')
                                or (ai_decision = 'REVIEW' and rule_decision = 'APPROVE')
                              then 1 end) as ai_too_strict
            from risk_check
            """)
                .query(Stats.class)
                .single();
    }

    private Decision applyRules(Request r) {
        boolean large = r.amount().compareTo(LARGE) >= 0;
        int flags = 0;
        if (large) flags++;
        if (r.newDevice()) flags++;
        if (r.newRecipient()) flags++;
        if (r.hour() < 5) flags++;

        if (flags >= 3) return Decision.BLOCK;
        if (flags == 2 || large) return Decision.REVIEW;
        return Decision.APPROVE;
    }

    private Decision askAi(Request r) {
        try {
            String reply = chatClient.prompt()
                    .system("""
                             You assess payment fraud risk in Nigeria.
                                Count the warning signs: amount of 1,000,000 NGN or more, new device,
                                new recipient, hour of day from 0 to 4.
                                0 or 1 warning signs: APPROVE.
                                Exactly 2 warning signs: REVIEW.
                                3 or more warning signs: BLOCK.
                                Exception: an amount of 1,000,000 NGN or more is at least REVIEW.
                                Reply with one word only: APPROVE, REVIEW or BLOCK.
                             """)
   
                    .user("Amount NGN %s, new device: %s, new recipient: %s, hour of day: %d"
                            .formatted(r.amount().toPlainString(), r.newDevice(), r.newRecipient(), r.hour()))
                    .call()
                    .content();
            return Decision.valueOf(reply.replaceAll("[^A-Za-z]", "").toUpperCase(java.util.Locale.ROOT));
        } catch (RuntimeException e) {
            return null; // Ollama failed or gave an unusable answer
        }
    }
}