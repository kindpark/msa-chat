create table outbox(
    id bigint not null auto_increment,
    event_id varchar(36) not null,
    type varchar(100) not null,
    payload json not null,
    status varchar(20) not null,
    attempts int not null,
    created_at datetime(6) not null,
    sent_at datetime(6),
    primary key (id),
    constraint uk_outbox_event_id unique (event_id),
    index idx_status_id (status, id)
)ENGINE=InnoDB default charset=utf8mb4 collate=utf8mb4_0900_ai_ci;