create table branch (
    code    varchar(20) primary key,
    name    varchar(100) not null,
    zone_id varchar(60)  not null
);

create table car_type (
    code varchar(20) primary key,
    name varchar(100) not null
);

create table fleet_stream (
    fleet_id varchar(50) primary key,
    version  bigint      not null
);

create table fleet_event (
    fleet_id    varchar(50)              not null,
    version     bigint                   not null,
    event_type  varchar(60)              not null,
    payload     clob                     not null,
    occurred_at timestamp with time zone not null,
    primary key (fleet_id, version)
);

create table fleet_snapshot (
    fleet_id varchar(50) primary key,
    version  bigint      not null,
    payload  clob        not null
);

create table reservation_index (
    reservation_id uuid primary key,
    fleet_id       varchar(50) not null
);

create table reservation_view (
    reservation_id uuid primary key,
    customer_id    varchar(50)              not null,
    branch         varchar(20)              not null,
    car_type       varchar(20)              not null,
    start_at       timestamp with time zone not null,
    end_at         timestamp with time zone not null,
    hold_end       timestamp with time zone not null,
    status         varchar(20)              not null,
    at_risk        boolean                  not null,
    overdue        boolean                  not null,
    return_branch  varchar(20)              not null,
    insured        boolean                  not null,
    prepaid        boolean                  not null,
    total          decimal(12, 2)           not null,
    car_id         varchar(30)
);

create table car_view (
    car_id     varchar(30) primary key,
    branch     varchar(20)              not null,
    car_type   varchar(20)              not null,
    status     varchar(20)              not null,
    damaged    boolean                  not null,
    updated_at timestamp with time zone not null
);

create table car_history (
    fleet_id    varchar(50)              not null,
    version     bigint                   not null,
    car_id      varchar(30)              not null,
    event_type  varchar(60)              not null,
    occurred_at timestamp with time zone not null,
    details     varchar(500),
    primary key (fleet_id, version, car_id)
);
