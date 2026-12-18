create table users (
    id  bigserial primary key,
    username      varchar(100) not null unique,
    password_hash varchar(200) not null,
    role          varchar(20)  not null check (role in ('SERVICE', 'ANALYST', 'ADMIN')),
    enabled       boolean      not null default true,
    created_at    timestamptz  not null default now()
);