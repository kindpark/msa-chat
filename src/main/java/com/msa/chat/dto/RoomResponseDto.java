package com.msa.chat.dto;

import com.msa.chat.entity.Room;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@AllArgsConstructor
@Builder
public class RoomResponseDto {
    private Long id;
    private Long userLowId;
    private Long userHighId;
    private Instant createdAt;
    private Boolean unreadCount;
    public static RoomResponseDto from(Room savedRoom) {
        return RoomResponseDto.builder()
                .id(savedRoom.getId())
                .userLowId(savedRoom.getUserLowId())
                .userHighId(savedRoom.getUserHighId())
                .createdAt(Instant.now())
                .build();
    }
}
