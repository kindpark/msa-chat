package com.msa.chat.dto;

import com.msa.chat.entity.Message;
import lombok.Builder;

import java.time.Instant;

@Builder
public record MessageResponseDto(
        Long id,
        Long roomId,
        Long senderId,
        String content,
        Instant createdAt,
        Boolean read,
        Boolean deleted
) {
    public static MessageResponseDto from(Message message) {
        return MessageResponseDto.builder()
                .id(message.getId())
                .roomId(message.getRoomId())
                .senderId(message.getSenderId())
                .content((!message.isDeleted()) ? message.getContent() : null)
                .createdAt(message.getCreatedAt())
                .deleted(message.isDeleted())
                .read(message.isRead())
                .build();
    }
}
