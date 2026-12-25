package com.msa.chat.dto;

import java.util.List;

public record RoomPageResponseDto(
        List<RoomResponseDto> rooms,
        Long nextCursor
) {
}
