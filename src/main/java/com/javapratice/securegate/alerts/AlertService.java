package com.javapratice.securegate.alerts;

import java.math.BigDecimal;
import java.sql.Types;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

import com.javapratice.securegate.events.DecisionEvent;

@Service
public class AlertService {

    public record AlertItem(long id, String accountId, BigDecimal amount,
                            String decision, String ruleDecision, String aiDecision,
                            String checkedBy, String status, OffsetDateTime occurredAt,
                            String closedBy, OffsetDateTime closedAt) {}

    public enum CloseResult { CLOSED, NOT_FOUND, ALREADY_CLOSED }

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

    // status is OPEN, CLOSED or ALL (the controller has already checked it)
    public List<AlertItem> list(String status, int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 100));
        return jdbc.sql("""
                select id, account_id, amount, decision, rule_decision, ai_decision,
                       checked_by, status, occurred_at, closed_by, closed_at
                from alerts
                where (:status = 'ALL' or status = :status)
                order by id desc
                limit :limit
                """)
                .param("status", status)
                .param("limit", safeLimit)
                .query(AlertItem.class)
                .list();
    }

    // Only an OPEN alert can be closed. The where clause makes this safe if two analysts click at once.
    public CloseResult close(long id, String closedBy) {
        int changed = jdbc.sql("""
                update alerts
                set status = 'CLOSED', closed_by = :by, closed_at = now()
                where id = :id and status = 'OPEN'
                """)
                .param("by", closedBy)
                .param("id", id)
                .update();
        if (changed == 1) {
            return CloseResult.CLOSED;
        }
        Long found = jdbc.sql("select count(*) from alerts where id = :id")
                .param("id", id)
                .query(Long.class)
                .single();
        return found > 0 ? CloseResult.ALREADY_CLOSED : CloseResult.NOT_FOUND;
    }
}