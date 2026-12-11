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
    private Long lastMessageId;   // 방 열기 응답에서는 null
    private Long unreadCount;     // 방 열기 응답에서는 null

    /** 방 열기 응답용 */
    public static RoomResponseDto from(Room room) {
        return from(room, null, null);
    }

    /** 방 목록 응답용 */
    public static RoomResponseDto from(Room room, Long lastMessageId, Long unreadCount) {
        return RoomResponseDto.builder()
                .id(room.getId())
                .userLowId(room.getUserLowId())
                .userHighId(room.getUserHighId())
                .createdAt(room.getCreatedAt())
                .lastMessageId(lastMessageId)
                .unreadCount(unreadCount)
                .build();
    }
}
