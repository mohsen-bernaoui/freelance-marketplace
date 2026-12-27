-- What the buyer and the seller say to each other about one order.
create table order_message (
    id          bigint        not null auto_increment primary key,
    order_id    bigint        not null,
    sender_id   varchar(64)   not null,
    sender_name varchar(100)  not null,
    body        varchar(1000) not null,
    sent_at     datetime(6)   not null,
    index order_message_order (order_id, id),
    constraint order_message_order_fk foreign key (order_id) references orders (id)
);
