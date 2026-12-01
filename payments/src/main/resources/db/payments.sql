create table payment_ledger (
    reservation_id uuid primary key,
    customer_id    varchar(50) not null
);

create table ledger_entry (
    reservation_id   uuid                     not null,
    sequence         int                      not null,
    kind             varchar(10)              not null,
    purpose          varchar(30)              not null,
    amount           decimal(12, 2)           not null,
    outcome          varchar(10)              not null,
    idempotency_key  varchar(200)             not null unique,
    source_event_key varchar(100)             not null,
    occurred_at      timestamp with time zone not null,
    primary key (reservation_id, sequence)
);

create table reservation_payment (
    reservation_id uuid primary key,
    customer_id    varchar(50)    not null,
    charged        decimal(12, 2) not null,
    refunded       decimal(12, 2) not null,
    outstanding    decimal(12, 2) not null
);
