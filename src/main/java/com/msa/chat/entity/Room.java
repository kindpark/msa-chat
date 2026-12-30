package com.msa.chat.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name= "chat_rooms")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // JPA 용. 밖에서는 between() 으로만 만든다
public class Room {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userLowId;

    @Column(nullable = false)
    private Long userHighId;

    @Column(nullable = false)
    private Instant createdAt;

    private Long lastMessageId;

    @Builder
    private Room(Long userLowId, Long userHighId, Instant createdAt) {
        this.userLowId = userLowId;
        this.userHighId = userHighId;
        this.createdAt = createdAt;
    }

    /** a 와 b 의 방. 넘기는 순서와 상관없이 작은 ID = low, 큰 ID = high 로 정렬한다 (DB CHECK 와 같은 규칙) */
    public static Room between(Long a, Long b, Instant now) {
        if (a == null || b == null || a.equals(b)) {
            throw new IllegalArgumentException("서로 다른 두 사용자가 필요합니다");
        }
        return Room.builder()
                .userLowId(Math.min(a, b))
                .userHighId(Math.max(a, b))
                .createdAt(now)
                .build();
    }

    public boolean hasMember(Long userId) {
        return userLowId.equals(userId) || userHighId.equals(userId);
    }

    /** 1:1 이라 나를 뺀 나머지 한 명이 상대 */
    public Long otherOf(Long userId) {
        return userLowId.equals(userId) ? userHighId : userLowId;
    }
}
