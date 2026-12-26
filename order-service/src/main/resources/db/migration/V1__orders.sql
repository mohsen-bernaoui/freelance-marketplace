create table orders (
    id             bigint        not null auto_increment primary key,
    listing_id     bigint        not null,
    listing_title  varchar(100)  not null,
    seller_id      varchar(64)   not null,
    seller_name    varchar(100)  not null,
    buyer_id       varchar(64)   not null,
    buyer_name     varchar(100)  not null,
    price_cents    int           not null,
    delivery_days  int           not null,
    brief          varchar(2000) not null,
    status         varchar(20)   not null,
    payment_id     varchar(64),
    refund_pending boolean       not null,
    created_at     datetime(6)   not null,
    due_at         datetime(6),
    version        bigint        not null,
    index orders_buyer (buyer_id, created_at),
    index orders_seller (seller_id, created_at),
    index orders_refund (refund_pending)
);

create table order_event (
    order_id  bigint        not null,
    status    varchar(20)   not null,
    actor     varchar(100)  not null,
    note      varchar(2000),
    happened  datetime(6)   not null,
    constraint order_event_order foreign key (order_id) references orders (id)
);
