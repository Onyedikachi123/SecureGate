package com.javapratice.securegate.alerts;

import java.sql.Types;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

import com.javapratice.securegate.events.DecisionEvent;

@Service
public class AlertService {

    private final JdbcClient jdbc;

    public AlertService(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    // APPROVE decisions are not alerts. A repeated event is ignored by the unique key.
    public void recordIfRisky(DecisionEvent event) {
        if ("APPROVE".equals(event.decision())) {
            return;
        }
        jdbc.sql("""
                insert into alerts (account_id, amount, decision, rule_decision,
                                    ai_decision, checked_by, occurred_at)
                values (:accountId, :amount, :decision, :rule, :ai, :checkedBy, :occurredAt)
                on conflict (account_id, occurred_at) do nothing
                """)
                .param("accountId", event.accountId())
                .param("amount", event.amount())
                .param("decision", event.decision())
                .param("rule", event.ruleDecision())
                .param("ai", event.aiDecision(), Types.VARCHAR)
                .param("checkedBy", event.checkedBy())
                .param("occurredAt", OffsetDateTime.ofInstant(
                        Instant.parse(event.occurredAt()), ZoneOffset.UTC))
                .update();
    }
}