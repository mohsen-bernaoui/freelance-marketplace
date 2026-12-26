create table complaint (
    id          bigint        not null auto_increment primary key,
    order_id    bigint        not null,
    author_id   varchar(64)   not null,
    author_name varchar(100)  not null,
    subject     varchar(100)  not null,
    description varchar(2000) not null,
    status      varchar(20)   not null,
    response    varchar(2000),
    created_at  datetime(6)   not null,
    updated_at  datetime(6)   not null,
    version     bigint        not null,
    index complaint_author (author_id, created_at),
    index complaint_order (order_id, author_id)
);
