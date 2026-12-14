package com.msa.chat.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.msa.chat.entity.Message;
import com.msa.chat.entity.Room;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

// 명세 15.2.1 / 15.2.2. 방 열기 응답엔 lastMessage, unreadCount 가 없어서 null 칸은 빼고 내보낸다
@Getter
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class RoomResponseDto {
    private Long id;
    private Long otherUserId;
    private Instant createdAt;
    private MessageResponseDto lastMessage;
    private Long unreadCount;

    // 방 열기 응답용
    public static RoomResponseDto from(Room room, Long me) {
        return from(room, null, me, null);
    }

    // 방 목록 응답용. me = 요청한 사람. 상대 계산은 여기서 한 번만 한다
    public static RoomResponseDto from(Room room, Message lastMessage, Long me, Long unreadCount) {
        return RoomResponseDto.builder()
                .id(room.getId())
                .otherUserId(room.otherOf(me))
                .createdAt(room.getCreatedAt())
                .lastMessage(lastMessage == null ? null : MessageResponseDto.from(lastMessage))
                .unreadCount(unreadCount)
                .build();
    }
}
