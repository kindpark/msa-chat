package com.msa.chat.message;

import com.msa.chat.entity.Room;
import com.msa.chat.global.common.BusinessException;
import com.msa.chat.global.common.ErrorCode;
import com.msa.chat.repository.RoomRepository;
import com.msa.chat.service.ChatService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import com.msa.chat.TestcontainersConfiguration;

import java.time.Instant;

import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class MessageAndRoomTest {

    @Autowired
    RoomRepository roomRepository;
    @Autowired
    ChatService chatService;

    //남의 방 메시지 조회 → 404
    //팔로우 안 된 상대한테 보내기 → 403(이건 Mock으로 한다.)
    //남의 메시지 삭제 → 403
    @Test
    @DisplayName("참여하지 않은 방의 메시지를 조회하면 404")
    void anotherRoomEntries(){
        // give
        Room room1 = Room.builder()
                .userLowId(1L)
                .userHighId(2L)
                .createdAt(Instant.now())
                .build();
        Room room2 = Room.builder()
                .userLowId(1L)
                .userHighId(3L)
                .createdAt(Instant.now())
                .build();
        roomRepository.save(room1);
        roomRepository.save(room2);
        Long requesterId = 2L;

        //when, then
        assertThatThrownBy(() -> chatService.getRoomChats(room2.getId(), requesterId, null, 20))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.ROOM_NOT_FOUND);
    }
}
