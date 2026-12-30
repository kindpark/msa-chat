package com.msa.chat.global.common;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

/**
 * API 에러의 단일 목록. 응답은 항상 { "code", "message", "status" } 형식으로 나간다.
 * code 는 프론트엔드가 분기할 때 쓰는 값이라 enum 이름과 같게 맞춘다.
 */
@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // 400 BAD REQUEST
    VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "입력값이 올바르지 않습니다."),
    INVALID_CURRENT_PASSWORD(HttpStatus.BAD_REQUEST, "INVALID_CURRENT_PASSWORD", "현재 비밀번호가 일치하지 않습니다."),
    SELF_FOLLOW(HttpStatus.BAD_REQUEST, "SELF_FOLLOW", "자기 자신을 팔로우할 수 없습니다."),
    TOO_MANY_IDS(HttpStatus.BAD_REQUEST, "TOO_MANY_IDS", "한 번에 최대 100명까지 조회할 수 있습니다."),
    SELF_CHAT(HttpStatus.BAD_REQUEST, "SELF_CHAT", "자기 자신과는 대화할 수 없습니다."),

    // 401 UNAUTHORIZED
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "이메일 또는 비밀번호가 일치하지 않습니다."),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "로그인이 필요하거나 인증 자격 증명이 유효하지 않습니다."),

    // 403 FORBIDDEN: 로그인은 했지만 이 자원에 대한 권한이 없음 (예: 남의 게시글 수정·삭제)
    FORBIDDEN(HttpStatus.FORBIDDEN, "FORBIDDEN", "이 작업을 수행할 권한이 없습니다."),
    CHAT_NOT_ALLOWED(HttpStatus.FORBIDDEN, "CHAT_NOT_ALLOWED", "상대가 회원님을 팔로우해야 메시지를 보낼 수 있습니다."),

    // 404 NOT FOUND
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "존재하지 않는 회원입니다."),
    POST_NOT_FOUND(HttpStatus.NOT_FOUND, "POST_NOT_FOUND", "존재하지 않는 게시글입니다."),
    NOT_FOUND(HttpStatus.NOT_FOUND, "NOT_FOUND", "요청한 경로를 찾을 수 없습니다."),
    MESSAGE_NOT_FOUND(HttpStatus.NOT_FOUND, "MESSAGE_NOT_FOUND", "메시지를 찾을 수 없습니다."),
    // 남의 방도 "없음" 으로 답한다. 방이 있다는 사실까지 숨긴다
    ROOM_NOT_FOUND(HttpStatus.NOT_FOUND, "ROOM_NOT_FOUND", "대화방이 없습니다."),

    // 405 METHOD NOT ALLOWED
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "METHOD_NOT_ALLOWED", "지원하지 않는 HTTP 메서드입니다."),
    // 415 UNSUPPORTED MEDIA TYPE
    UNSUPPORTED_MEDIA_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "UNSUPPORTED_MEDIA_TYPE", "지원하지 않는 요청 형식입니다."),

    // 409 CONFLICT
    DUPLICATE_EMAIL(HttpStatus.CONFLICT, "DUPLICATE_EMAIL", "이미 가입된 이메일입니다."),
    DUPLICATE_RESOURCE(HttpStatus.CONFLICT, "DUPLICATE_RESOURCE", "이미 존재하는 데이터입니다."),
    DUPLICATE_HANDLE(HttpStatus.CONFLICT, "DUPLICATE_HANDLE", "이미 존재하는 핸들입니다."),
    // 429 TOO MANY REQUEST
    TOO_MANY_CHAT(HttpStatus.TOO_MANY_REQUESTS, "TOO_MANY_CHAT", "전송 요청이 너무 많습니다."),
    // 500 INTERNAL SERVER ERROR
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "서버 오류가 발생했습니다. 잠시 후 다시 시도해 주세요."),

    // 503: user-service 에 팔로우 여부를 물어보지 못함. 모르면 보내지 않는다 (fail-closed)
    SERVICE_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "SERVICE_UNAVAILABLE", "잠시 후 다시 시도해 주세요.");

    private final HttpStatus httpStatus;
    private final String code;
    private final String message;
}
