alter table alerts
    add column closed_by varchar(100),
    add column closed_at timestamptz;