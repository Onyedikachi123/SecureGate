alter table risk_check
    add column account_id varchar(64),
    add column checked_by varchar(100) not null default 'unknown';

create index idx_risk_check_account on risk_check (account_id, id desc);