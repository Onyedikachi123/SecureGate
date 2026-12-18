create table alerts (
    id   bigserial primary key,
    account_id    varchar(64)   not null,
    amount        numeric(19,4) not null,
    decision      varchar(10)   not null,
    rule_decision varchar(10)   not null,
    ai_decision   varchar(10),
    checked_by    varchar(100)  not null,
    status        varchar(10)   not null default 'OPEN',
    occurred_at   timestamptz   not null,
    created_at    timestamptz   not null default now(),
    unique (account_id, occurred_at)
);

create index idx_alerts_status on alerts (status, id desc);