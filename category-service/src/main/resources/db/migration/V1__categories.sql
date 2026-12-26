create table category (
    id          bigint       not null auto_increment primary key,
    name        varchar(60)  not null unique,
    description varchar(200) not null
);
