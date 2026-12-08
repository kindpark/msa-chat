-- chat 스키마 V1. 이미 적용된 DB 가 생긴 뒤에는 이 파일을 고치지 말고 V2 를 추가한다 (체크섬이 바뀌면 서버가 안 뜬다)

-- 1:1 대화방. 두 사람 사이에 하나뿐
CREATE TABLE chat_rooms (
    id           BIGINT      NOT NULL AUTO_INCREMENT,
    -- 항상 작은 ID 가 low, 큰 ID 가 high (Room.between). A-B 와 B-A 를 같은 행으로 만든다
    user_low_id  BIGINT      NOT NULL,
    user_high_id BIGINT      NOT NULL,
    created_at   DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    -- 같은 두 사람의 방이 두 개 생기지 않게. 동시에 만들어도 한쪽은 여기서 막힌다
    CONSTRAINT uk_chat_room_pair UNIQUE (user_low_id, user_high_id),
    -- 정렬 규칙이 코드에서 깨져도 DB 가 막는다 (자기 자신과의 방도 같이 막힘)
    CONSTRAINT ck_chat_room_order CHECK (user_low_id < user_high_id),
    -- 내 방 목록: low = 나 OR high = 나. low 는 위 유니크 인덱스가, high 는 이 인덱스가 받는다
    INDEX idx_chat_room_high (user_high_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 방 안의 메시지
CREATE TABLE chat_messages (
    id         BIGINT        NOT NULL AUTO_INCREMENT,
    room_id    BIGINT        NOT NULL,
    sender_id  BIGINT        NOT NULL,
    content    VARCHAR(2000) NOT NULL,
    -- 받는 사람이 읽었나. READ 는 MySQL 예약어라 is_read
    is_read    BIT(1)        NOT NULL,
    created_at DATETIME(6)   NOT NULL,
    -- null = 살아 있음. 지우면 시각만 채운다
    deleted_at DATETIME(6)   NULL,
    PRIMARY KEY (id),
    -- 방의 메시지 최신순 커서 조회 (WHERE room_id = ? AND id < ? ORDER BY id DESC)
    INDEX idx_chat_message_room (room_id, id DESC),
    CONSTRAINT fk_chat_message_room FOREIGN KEY (room_id) REFERENCES chat_rooms (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
