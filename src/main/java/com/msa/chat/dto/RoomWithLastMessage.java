package com.msa.chat.dto;

import com.msa.chat.entity.Room;

/** 방 목록 조회 프로젝션. lastMessageId = 정렬 기준 겸 커서 (V2 에서 Room.last_message_id 로 대체 예정) */
public record RoomWithLastMessage(Room room, Long lastMessageId) {}
