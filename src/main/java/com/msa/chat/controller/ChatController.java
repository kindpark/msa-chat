package com.msa.chat.controller;

import com.msa.chat.dto.*;
import com.msa.chat.service.ChatService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/chats")
@RequiredArgsConstructor
public class ChatController {
    private final ChatService chatService;
    // 상대와의 방 열기. 있으면 200 + 그 방, 없으면 만들고 201
    @PostMapping("/rooms")
    public ResponseEntity<RoomResponseDto> openRoom(
            @AuthenticationPrincipal Long userId,
            @RequestBody @Valid RoomRequestDto dto
            ){
        OpenedRoom opened = chatService.openRoom(userId, dto.targetUserId());
        return ResponseEntity.status(opened.created() ? HttpStatus.CREATED : HttpStatus.OK)
                .body(opened.room());
    }
    @GetMapping("/rooms")
    public ResponseEntity<RoomPageResponseDto> getMyRoom(
            @AuthenticationPrincipal Long userId,
            @RequestParam(required = false) Long cursor,
            @RequestParam(defaultValue = "10") int size
    ){
        return ResponseEntity.ok(chatService.getMyRoom(userId, cursor, size));
    }
    @GetMapping("/rooms/{roomId}/messages")
    public ResponseEntity<MessagePageResponseDto> getRoomChats(
        @PathVariable Long roomId,
        @AuthenticationPrincipal Long userId,
        @RequestParam(required = false) Long cursor,
        @RequestParam(defaultValue = "10") int size
            ){
        return ResponseEntity.ok(chatService.getRoomChats(roomId, userId, cursor, size));
    }

    @PostMapping("/rooms/{roomId}/messages")
    public ResponseEntity<MessageResponseDto> sendMessages(
        @RequestBody @Valid MessageRequestDto dto,
        @AuthenticationPrincipal Long userId,
        @PathVariable Long roomId
    ){
        return ResponseEntity.status(HttpStatus.CREATED).body(chatService.sendMessages(dto, userId, roomId));
    }

    @PostMapping("/rooms/{roomId}/read")
    public ResponseEntity<Void> readMessages(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long roomId
    ){
        chatService.readMessages(userId, roomId);
        return ResponseEntity.noContent().build();
    }
    // 내 메시지 삭제는 시간 제한이 없게
    @DeleteMapping("/messages/{messageId}")
    public ResponseEntity<Void> deleteMessages(
            @PathVariable Long messageId,
            @AuthenticationPrincipal Long userId
    ){
        chatService.deleteMessages(messageId, userId);
        return ResponseEntity.noContent().build();
    }
    // 카운트
    @GetMapping("/unread-count")
    public ResponseEntity<Map<String, Long>> countUnreadMessage(
            @AuthenticationPrincipal Long userId
            ){
        Long count = chatService.getUnreadCount(userId);
        return ResponseEntity.ok(Map.of("count", count));
    }
    @PutMapping("/messages/{messageId}")
    public ResponseEntity<MessageResponseDto> updateMessage(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long messageId,
            @RequestBody @Valid MessageRequestDto dto
    ){
        return ResponseEntity.ok(chatService.updateMessage(userId, messageId, dto));
    }
}
