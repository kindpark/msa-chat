package com.msa.chat.service;

import com.msa.chat.client.FollowChecker;
import com.msa.chat.common.BusinessException;
import com.msa.chat.common.ErrorCode;
import com.msa.chat.dto.*;
import com.msa.chat.entity.Message;
import com.msa.chat.entity.Room;
import com.msa.chat.repository.MessageRepository;
import com.msa.chat.repository.RoomRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ChatService {
    private final MessageRepository messageRepository;
    private final RoomRepository roomRepository;
    private final FollowChecker followChecker;

    // 내가 참여자인 방만 돌려준다. 없거나 남의 방이면 같은 404
    private Room requireMember(Long roomId, Long me) {
        return roomRepository.findById(roomId)
                .filter(room -> room.hasMember(me))
                .orElseThrow(() -> new BusinessException(ErrorCode.ROOM_NOT_FOUND));
    }

    // 나(me)와 상대(targetUserId)의 방. 있으면 그 방, 없으면 만든다.
    // 트랜잭션을 걸지 않는다: 둘이 동시에 처음 열면 한쪽 INSERT 가 유니크(uk_chat_room_pair)에 막히는데,
    // 같은 트랜잭션 안이면 그 예외로 트랜잭션이 롤백 전용이 돼 다시 조회해도 커밋할 수 없다.
    // 조회·저장이 각자 repository 트랜잭션으로 돌게 두고, 막히면 이긴 쪽이 만든 방을 다시 읽는다.

    public OpenedRoom openRoom(Long me, Long targetUserId) {
        if (me.equals(targetUserId)) {
            throw new BusinessException(ErrorCode.SELF_CHAT);
        }
        Long low = Math.min(me, targetUserId);
        Long high = Math.max(me, targetUserId);

        Optional<Room> existing = roomRepository.findByUserLowIdAndUserHighId(low, high);
        if (existing.isPresent()) {
            return new OpenedRoom(RoomResponseDto.from(existing.get()), false);
        }
        try {
            Room saved = roomRepository.saveAndFlush(Room.between(me, targetUserId, Instant.now()));
            return new OpenedRoom(RoomResponseDto.from(saved), true);
        } catch (DataIntegrityViolationException e) {
            // 동시에 만든 상대 요청이 이겼다. 그 방을 돌려준다
            Room winner = roomRepository.findByUserLowIdAndUserHighId(low, high)
                    .orElseThrow(() -> e);
            return new OpenedRoom(RoomResponseDto.from(winner), false);
        }
    }

    @Transactional(readOnly = true)
    public List<MessageResponseDto> getRoomChats(Long roomId, Long userId, Long cursor, int size) {

        //List<Message> messageList = messageRepository.findByRoomId(roomId);
        Room room = requireMember(roomId, userId);



    }

    @Transactional(readOnly = true)
    public List<RoomResponseDto> getMyRoom(Long userId, Long cursor, int size) {
        List<Room> myRoomList = roomRepository.findMyRooms(userId);

        return myRoomList.stream()
                .map(RoomResponseDto::from)
                .toList();
    }

    @Transactional
    public MessageResponseDto sendMessages(MessageRequestDto dto, Long userId, Long roomId) {
        // 1) 내가 이 방 참여자인가 (보낸 사람 = 토큰의 나, 방 = 경로의 roomId. 바디 값은 믿지 않는다)
        Room room = requireMember(roomId, userId);
        // 2) 받는 사람이 나를 팔로우하고 있나. user-service 가 응답 못 하면 SERVICE_UNAVAILABLE
        Long receiverId = room.otherOf(userId);
        if (!followChecker.follows(receiverId, userId)) {
            throw new BusinessException(ErrorCode.CHAT_NOT_ALLOWED);
        }
        Message message = Message.builder()
                .roomId(room.getId())
                .senderId(userId)
                .content(dto.getContent())
                .build();

        Message saved = messageRepository.save(message);
        return MessageResponseDto.from(saved);
    }

    @Transactional
    public Long getUnreadCount(Long userId) {
        return messageRepository.countTotalUnread(userId);
    }

    @Transactional(readOnly = true)
    public List<MessageResponseDto> readMessages(Long userId, Long roomId) {

    }
    @Transactional
    public void deleteMessages(Long roomId, Long messageId, Long userId) {
        // 내 방인지 먼저 검증 (없거나 남의 방이면 ROOM_NOT_FOUND 404)
        Room room = requireMember(roomId, userId);

        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new BusinessException(ErrorCode.INTERNAL_ERROR));

        // 나와 작성자가 같은가?
        if(!message.getSenderId().equals(userId)){
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        // 4. 이미 지워졌으면 아무것도 안 하고 끝 (멱등성 -> 204 반환)
        if (message.isDeleted()) {
            return;
        }
        // 검증을 통과하면 메시지를 삭제
        message.delete();

        //일단은 여기까지.
    }

    @Transactional
    public MessageResponseDto updateMessage(
            Long userId,
            Long messageId,
            MessageRequestDto dto) {

        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new BusinessException(ErrorCode.INTERNAL_ERROR));

        message.update(message.getRoomId(), userId, dto.getContent());
        return MessageResponseDto.from(message);
    }
}
