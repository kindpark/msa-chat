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
    private String content;
    private Instant createdAt;
    private Boolean read;
    private Boolean deleted;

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
