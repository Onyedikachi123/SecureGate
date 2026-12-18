package com.javapratice.securegate.risk;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "risk_check")
public class RiskCheckRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String accountId;
    private BigDecimal amount;
    private boolean newDevice;
    private boolean newRecipient;
    private int hourOfDay;
    private String decision;
    private String ruleDecision;
    private String aiDecision;       // may be null
    private String checkedBy;

    @Column(insertable = false, updatable = false)   // the database fills this in
    private Instant createdAt;

    protected RiskCheckRecord() {}   // JPA needs this

    public Long getId() { return id; }
    public String getAccountId() { return accountId; }
    public BigDecimal getAmount() { return amount; }
    public boolean isNewDevice() { return newDevice; }
    public boolean isNewRecipient() { return newRecipient; }
    public int getHourOfDay() { return hourOfDay; }
    public String getDecision() { return decision; }
    public String getRuleDecision() { return ruleDecision; }
    public String getAiDecision() { return aiDecision; }
    public String getCheckedBy() { return checkedBy; }
    public Instant getCreatedAt() { return createdAt; }
}