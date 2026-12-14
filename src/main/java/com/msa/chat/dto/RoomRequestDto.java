package com.msa.chat.dto;

import jakarta.validation.constraints.NotNull;

/** 방 열기 요청. 클라이언트는 상대 ID 만 보낸다. "나" 는 토큰에서, 정렬은 서버가 한다 */
public record RoomRequestDto(@NotNull Long targetUserId) {
}
