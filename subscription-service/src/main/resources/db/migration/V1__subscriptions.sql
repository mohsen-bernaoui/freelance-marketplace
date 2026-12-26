create table subscription (
    user_id    varchar(64) not null primary key,
    plan       varchar(20) not null,
    expires_at datetime(6) not null,
    version    bigint      not null
);

-- One row per payment that has been turned into time, so a repeated call adds nothing.
create table activation (
    payment_id varchar(64) not null primary key,
    user_id    varchar(64) not null,
    plan       varchar(20) not null,
    happened   datetime(6) not null
);
