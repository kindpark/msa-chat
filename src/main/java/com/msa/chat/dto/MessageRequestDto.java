package com.msa.chat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MessageRequestDto(
        @NotBlank
        @Size(max = 2000,message = "입력 가능한 최대 글자수를 초과하였습니다.")
        String content
) {
}
