package com.msa.chat.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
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

    private Room(Long userLowId, Long userHighId, Instant createdAt) {
        this.userLowId = userLowId;
        this.userHighId = userHighId;
        this.createdAt = createdAt;
    }

}
