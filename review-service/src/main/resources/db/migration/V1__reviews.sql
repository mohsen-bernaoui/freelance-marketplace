create table review (
    id          bigint        not null auto_increment primary key,
    order_id    bigint        not null unique,
    listing_id  bigint        not null,
    author_id   varchar(64)   not null,
    author_name varchar(100)  not null,
    rating      int           not null,
    comment     varchar(1000) not null,
    created_at  datetime(6)   not null,
    constraint review_rating check (rating between 1 and 5),
    index review_listing (listing_id, created_at)
);
