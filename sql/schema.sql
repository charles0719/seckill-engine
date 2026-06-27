create database if not exists seckill_demo character set utf8mb4 collate utf8mb4_unicode_ci;
use seckill_demo;

create table if not exists seckill_activity (
    id bigint primary key auto_increment,
    goods_id bigint not null,
    activity_name varchar(128) not null,
    status tinyint not null default 0 comment '0-未开始 1-进行中 2-已结束',
    total_stock int not null,
    available_stock int not null,
    version int not null default 0,
    start_time datetime not null,
    end_time datetime not null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    key idx_status_time (status, start_time, end_time)
) engine=innodb default charset=utf8mb4;

create table if not exists seckill_order (
    id bigint primary key auto_increment,
    request_id varchar(64) not null,
    activity_id bigint not null,
    goods_id bigint not null,
    user_id bigint not null,
    order_no varchar(64) not null,
    status tinyint not null default 1 comment '1-已创建 2-已支付 3-已取消',
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    unique key uk_request_id (request_id),
    unique key uk_activity_user (activity_id, user_id),
    unique key uk_order_no (order_no),
    key idx_activity (activity_id),
    key idx_user (user_id)
) engine=innodb default charset=utf8mb4;

create table if not exists mq_consume_log (
    id bigint primary key auto_increment,
    message_id varchar(64) not null,
    request_id varchar(64) not null,
    activity_id bigint not null,
    status tinyint not null comment '0-处理中 1-成功 2-失败',
    retry_count int not null default 0,
    last_error varchar(512) default null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    unique key uk_message_id (message_id),
    key idx_request_id (request_id)
) engine=innodb default charset=utf8mb4;

create table if not exists outbox_event (
    id bigint primary key auto_increment,
    aggregate_type varchar(64) not null,
    aggregate_id varchar(64) not null,
    event_type varchar(64) not null,
    payload json not null,
    status tinyint not null default 0 comment '0-待发送 1-已发送 2-失败',
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    key idx_status_created (status, created_at)
) engine=innodb default charset=utf8mb4;

insert into seckill_activity (
    id, goods_id, activity_name, status, total_stock, available_stock, version, start_time, end_time
) values (
    1, 10001, 'iPhone 16 秒杀活动', 1, 100, 100, 0, now(), date_add(now(), interval 1 day)
)
on duplicate key update updated_at = current_timestamp;
