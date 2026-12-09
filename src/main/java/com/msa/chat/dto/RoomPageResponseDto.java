package com.msa.chat.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class RoomPageResponseDto {
    private List<RoomResponseDto> rooms;
    private Long nextCursor;
}
