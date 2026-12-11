package com.msa.chat.message;

import com.msa.chat.dto.RoomResponseDto;
import com.msa.chat.entity.Room;
import com.msa.chat.repository.RoomRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;

class MessageAndRoomTest {

    RoomRepository roomRepository;


    //남의 방 메시지 조회 → 404
    //팔로우 안 된 상대한테 보내기 → 403(이건 Mock으로 한다.)
    //남의 메시지 삭제 → 403
    @Test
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

        //then

        //assertThat??
    }
}
