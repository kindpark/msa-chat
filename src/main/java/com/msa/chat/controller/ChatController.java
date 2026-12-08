package com.msa.chat.controller;

import com.msa.chat.service.ChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/chat")
@RequiredArgsConstructor
public class ChatController {
    private final ChatService chatService;

    @PostMapping("/rooms")
    public ResponseEntity<RoomResponseDto> setRooms(
            @RequestParam RoomRequestDto dto,
            Long highId,
            Long lowId
            ){
        // 임시
        return ResponseEntity.ok().build();
    }
    @GetMapping("/rooms")
    public ResponseEntity<RoomResponseDto> getMyRoom(
            Long userId,
            Long cursor,
            int size
    ){
        return ResponseEntity.ok().build();
    }


}
