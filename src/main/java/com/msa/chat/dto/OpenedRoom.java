package com.msa.chat.dto;

/** 방 열기 결과. created = 이번 요청에서 새로 만들었나 (컨트롤러가 201 / 200 을 고른다) */
public record OpenedRoom(RoomResponseDto room, boolean created) {}

