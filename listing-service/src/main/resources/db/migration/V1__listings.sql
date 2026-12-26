create table listing (
    id            bigint        not null auto_increment primary key,
    seller_id     varchar(64)   not null,
    seller_name   varchar(100)  not null,
    category_id   bigint        not null,
    title         varchar(100)  not null,
    description   varchar(2000) not null,
    price_cents   int           not null,
    delivery_days int           not null,
    active        boolean       not null,
    created_at    datetime(6)   not null,
    version       bigint        not null,
    index listing_browse (active, category_id, created_at),
    index listing_seller (seller_id)
);
