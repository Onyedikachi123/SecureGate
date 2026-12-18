package com.javapratice.securegate.events;

import java.math.BigDecimal;

// One message on the risk.decisions topic.
public record DecisionEvent(String accountId,
                            BigDecimal amount,
                            String decision,
                            String ruleDecision,
                            String aiDecision,
                            String checkedBy,
                            String occurredAt) {}