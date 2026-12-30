package com.msa.chat.service;

import com.msa.chat.client.FollowChecker;
import com.msa.chat.client.UsersChecker;
import com.msa.chat.dto.*;
import com.msa.chat.entity.Message;
import com.msa.chat.entity.Room;
import com.msa.chat.global.common.BusinessException;
import com.msa.chat.global.common.ErrorCode;
import com.msa.chat.global.event.EventMessage;
import com.msa.chat.repository.MessageRepository;
import com.msa.chat.repository.RoomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ChatService {
    private final MessageRepository messageRepository;
    private final RoomRepository roomRepository;
    private final SpamLimitService spamLimitService;
    private final UsersChecker usersChecker;
    private final FollowChecker followChecker;
    private final ApplicationEventPublisher applicationEventPublisher;
    private final TransactionTemplate transactionTemplate;
    // 내가 참여자인 방만 돌려준다. 없거나 남의 방이면 같은 404
    private Room requireMember(Long roomId, Long me) {
        return roomRepository.findById(roomId)
                .filter(room -> room.hasMember(me))
                .orElseThrow(() -> new BusinessException(ErrorCode.ROOM_NOT_FOUND));
    }
    /**
     * 나(me)와 상대(targetUserId)의 방. 있으면 그 방, 없으면 만든다.
     * 트랜잭션을 걸지 않는다: 둘이 동시에 처음 열면 한쪽 INSERT 가 유니크(uk_chat_room_pair)에 막히는데,
     * 같은 트랜잭션 안이면 그 예외로 트랜잭션이 롤백 전용이 돼 다시 조회해도 커밋할 수 없다.
     * 조회·저장이 각자 repository 트랜잭션으로 돌게 두고, 막히면 이긴 쪽이 만든 방을 다시 읽는다.
     */
    public OpenedRoom openRoom(Long me, Long targetUserId) {
        if (me.equals(targetUserId)) {
            throw new BusinessException(ErrorCode.SELF_CHAT);
        }
        Long low = Math.min(me, targetUserId);
        Long high = Math.max(me, targetUserId);

        Optional<Room> existing = roomRepository.findByUserLowIdAndUserHighId(low, high);
        if (existing.isPresent()) {
            return new OpenedRoom(RoomResponseDto.from(existing.get(), me), false);
        }
        if(!usersChecker.hasUsers(targetUserId)){
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }
        try {
            Room saved = roomRepository.saveAndFlush(Room.between(me, targetUserId, Instant.now()));
            return new OpenedRoom(RoomResponseDto.from(saved, me), true);
        } catch (DataIntegrityViolationException e) {
            // 동시에 만든 상대 요청이 이겼다. 그 방을 돌려준다
            Room winner = roomRepository.findByUserLowIdAndUserHighId(low, high)
                    .orElseThrow(() -> e);
            return new OpenedRoom(RoomResponseDto.from(winner, me), false);
        }
    }

    @Transactional(readOnly = true)
    public MessagePageResponseDto getRoomChats(Long roomId, Long userId, Long cursor, int size) {
        int pageSize = Math.min(Math.max(size, 1), 50);
        requireMember(roomId, userId);

        List<Message> messages = messageRepository.findByRoomChats(roomId, cursor, Limit.of(pageSize+1));
        // 자르는 기준점
        boolean hasNext = messages.size() > pageSize;
        // 기준점 까지만 들고온다.
        List<Message> targetEntries = hasNext ? messages.subList(0, pageSize) : messages;

        List<MessageResponseDto> items = new ArrayList<>();
        for(Message data : targetEntries){
            items.add(MessageResponseDto.from(data));
        }
        Long nextCursor = hasNext ? targetEntries.getLast().getId() : null;
        return new MessagePageResponseDto(items, nextCursor);
    }

    @Transactional(readOnly = true)
    public RoomPageResponseDto getMyRoom(Long userId, Long cursor, int size) {
        int pageSize = Math.min(Math.max(size, 1), 50);

        // 정렬은 서버(쿼리)가 한다. 프론트는 실시간으로 바뀌는 순서만 갱신
        List<RoomWithLastMessage> rows = roomRepository.findMyRooms(userId, cursor, Limit.of(pageSize + 1));
        boolean hasNext = rows.size() > pageSize;
        List<RoomWithLastMessage> page = hasNext ? rows.subList(0, pageSize) : rows;

        // 방별 안 읽은 수: 한 번에 조회 (N+1 방지). 0 인 방은 결과에 없음
        List<Long> roomIds = page.stream().map(row -> row.room().getId()).toList();
        Map<Long, Long> unreadByRoom = roomIds.isEmpty() ? Map.of()
                : messageRepository.countRoomOnMe(userId, roomIds).stream()
                    .collect(Collectors.toMap(r -> (Long) r[0], r -> (Long) r[1]));
        Map<Long, Message> lastMessage = roomIds.isEmpty() ? Map.of()
                : messageRepository.findLastMessagesByRoomIds(roomIds).stream()
                .collect(Collectors.toMap(
                        Message::getRoomId,
                        Function.identity()
                ));
        List<RoomResponseDto> items = page.stream()
                .map(row -> RoomResponseDto.from(
                        row.room(),
                        lastMessage.get(row.room().getId()),
                        userId,
                        unreadByRoom.getOrDefault(row.room().getId(), 0L)))
                .toList();
        // 커서는 방 id 가 아니라 정렬 기준인 lastMessageId
        Long nextCursor = hasNext ? page.getLast().lastMessageId() : null;
        return new RoomPageResponseDto(items, nextCursor);
    }

    // 메서드 전체에 트랜잭션을 걸지 않는다: 팔로우 확인이 user-service HTTP 호출(최대 8초)이라,
    // 그동안 DB 커넥션을 쥐고 있으면 user-service 가 느려질 때 커넥션 풀까지 바닥난다.
    public MessageResponseDto sendMessages(MessageRequestDto dto, Long userId, Long roomId) {
        // 1) 내가 이 방 참여자인가 (보낸 사람 = 토큰의 나, 방 = 경로의 roomId. 바디 값은 믿지 않는다)
        Room room = requireMember(roomId, userId);

        // 2) 받는 사람이 나를 팔로우하고 있나? user-service 가 응답 못 하면 SERVICE_UNAVAILABLE
        Long receiverId = room.otherOf(userId);

        // 도배 확인
        spamLimitService.checkAttempts(userId);

        if (!followChecker.hasFollow(receiverId, userId)) {
            throw new BusinessException(ErrorCode.CHAT_NOT_ALLOWED);
        }
        Message message = Message.builder()
                .roomId(room.getId())
                .senderId(userId)
                .content(dto.content())
                .build();
        // 3) 메시지와 outbox 는 같이 저장되거나 같이 취소돼야 하므로 여기만 한 트랜잭션
        return transactionTemplate.execute(status -> {
            roomRepository.findByIdForUpdate(roomId);
            Message saved = messageRepository.save(message);
            roomRepository.updateMyRooms(message.getId(), roomId);
            applicationEventPublisher.publishEvent(EventMessage.ofChat(userId, receiverId, roomId, saved.getContent()));
            return MessageResponseDto.from(saved);
        });
    }

    @Transactional(readOnly = true)
    public Long getUnreadCount(Long userId) {
        return messageRepository.countTotalUnread(userId);
    }

    @Transactional
    public void readMessages(Long userId, Long roomId) {
        requireMember(roomId, userId);
        messageRepository.bulkMarkAsRead(roomId, userId);
    }
    @Transactional
    public void deleteMessages(Long messageId, Long userId) {
        // 내 방인지 먼저 검증
        Message message = messageRepository.findInMyRoom(messageId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MESSAGE_NOT_FOUND));
        // 나와 작성자가 같은가?
        if(!message.getSenderId().equals(userId)){
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        // 검증을 통과하면 메시지를 삭제
        message.delete();
    }

    @Transactional
    public MessageResponseDto updateMessage(
            Long userId,
            Long messageId,
            MessageRequestDto dto) {

        Message message = messageRepository.findInMyRoom(messageId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MESSAGE_NOT_FOUND));

        if(message.isDeleted()){
            throw new BusinessException(ErrorCode.MESSAGE_NOT_FOUND);
        }
        if(!message.getSenderId().equals(userId)){
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        message.update(userId, dto.content());
        return MessageResponseDto.from(message);
    }
}
