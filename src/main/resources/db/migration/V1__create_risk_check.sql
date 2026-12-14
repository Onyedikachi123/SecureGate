create table risk_check (
    id            bigint generated always as identity primary key,
    amount        numeric(19,2) not null,
    new_device    boolean       not null,
    new_recipient boolean       not null,
    hour_of_day   int           not null,
    decision      varchar(10)   not null,
    rule_decision varchar(10)   not null,
    ai_decision   varchar(10),
    created_at    timestamptz   not null default now()
);