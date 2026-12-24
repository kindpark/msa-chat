package com.msa.chat.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Getter
@AllArgsConstructor
public class MessagePageResponseDto {
    List<MessageResponseDto> messages;
    Long nextCursor;
}
