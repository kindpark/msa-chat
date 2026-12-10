package com.msa.chat.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name= "chat_messages")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Message {

    public static final int MAX_CONTENT_LENGTH = 2000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long roomId;

    @Column(nullable = false)
    private Long senderId;

    @Column(nullable = false, length = MAX_CONTENT_LENGTH)
    private String content;

    // MySQL 에서 READ 는 예약어라 칼럼 이름을 is_read 로 둔다 (alarm 의 notifications.is_read 와 같음)
    @Column(name = "is_read", nullable = false)
    private boolean read;

    @Column(nullable = false)
    private Instant createdAt;

    private Instant deletedAt;

    @Builder
    private Message(Long roomId, Long senderId, String content) {
        this.roomId = roomId;
        this.senderId = senderId;
        this.content = content;
        this.read = false;
        this.createdAt = Instant.now();
    }
    public void update(Long roomId, Long senderId, String content){
        if(Objects.equals(roomId, this.roomId) && Objects.equals(senderId, this.senderId)){
            this.content = content;
        }
    }

    public boolean isDeleted() {
        return deletedAt != null;
    }

    public void delete() {
        if(isDeleted()){
            return;
        }
        this.deletedAt = Instant.now();
    }
}
