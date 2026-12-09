package com.msa.chat.dto;

import com.msa.chat.entity.Message;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@AllArgsConstructor
@Builder
public class MessageResponseDto {
    private Long id;
    private Long roomId;
    private Long senderId;
    private Instant createdAt;

    public static MessageResponseDto from(Message message){
        return MessageResponseDto.builder()
                .id(message.getId())
                .roomId(message.getRoomId())
                .senderId(message.getSenderId())
                .createdAt(message.getCreatedAt())
                .build();
    }
}
