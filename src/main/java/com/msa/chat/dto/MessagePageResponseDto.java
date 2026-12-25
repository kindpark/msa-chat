package com.msa.chat.dto;

import java.util.List;

public record MessagePageResponseDto(
        List<MessageResponseDto> messages,
        Long nextCursor
) {
}
