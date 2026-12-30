package com.msa.chat.repository;

import com.msa.chat.TestcontainersConfiguration;
import com.msa.chat.dto.RoomWithLastMessage;
import com.msa.chat.entity.Message;
import com.msa.chat.entity.Room;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Limit;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(
        TestcontainersConfiguration.class
)
@Transactional
public class RoomRepositoryIntegrationTest {
    @Autowired
    private RoomRepository roomRepository;
    @Autowired
    private MessageRepository messageRepository;
    @Autowired
    private EntityManager em;
    @Test
    void findMyRooms_excludesOtherUsersRooms(){
        // given
        Room r1 = roomRepository.save(
                Room.builder().userLowId(1L).userHighId(10L).createdAt(Instant.now()).build());
        Room r2 = roomRepository.save(
                Room.builder().userLowId(2L).userHighId(12L).createdAt(Instant.now()).build());

        // when, then 실제 첫 메시지를 저장하고 방의 lastMessageId 갱신 후 조회됨
        Message firstMessage = messageRepository.save(
                Message.builder().roomId(r1.getId()).senderId(1L).content("첫 메시지").build());

        // when, then 첫 메시지로 갱신 후 조회됨
        roomRepository.updateMyRooms(firstMessage.getId(), r1.getId());
        em.flush();
        em.clear();
        // when, then 실제 첫 메시지를 저장하고 방의 lastMessageId 갱신 후 조회됨
        Message message = messageRepository.save(
                Message.builder().roomId(r2.getId()).senderId(2L).content("첫 메시지").build());

        // when, then 첫 메시지로 갱신 후 조회됨
        roomRepository.updateMyRooms(message.getId(), r2.getId());
        em.flush();
        em.clear();

        // when
        List<RoomWithLastMessage> result = roomRepository.findMyRooms(1L, null, Limit.of(10));

        //then
        assertThat(result).extracting(RoomWithLastMessage::lastMessageId)
                .containsExactly(firstMessage.getId());
    }
    @Test
    void updateLastMessageId_keepLargerMessageId(){
        // given
        Room room = roomRepository.save(Room.builder()
                        .userLowId(1L)
                        .userHighId(2L)
                        .createdAt(Instant.now())
                .build());
        // when
        roomRepository.updateMyRooms(102L, room.getId());
        roomRepository.updateMyRooms(101L, room.getId());

        // then
        Room updated = roomRepository.findById(room.getId()).orElseThrow();
        assertThat(updated.getLastMessageId()).isEqualTo(102L);
    }
    @Test
    void findByRooms_hasNotMessageDisappear(){
        //given
        Room r1 = roomRepository.save(
                Room.builder().userLowId(1L).userHighId(10L).createdAt(Instant.now()).build());

        List<RoomWithLastMessage> beforeSends = roomRepository.findMyRooms(1L, null, Limit.of(10));

        assertThat(beforeSends).isEmpty();
        // when, then 실제 첫 메시지를 저장하고 방의 lastMessageId 갱신 후 조회됨
        Message firstMessage = messageRepository.save(
                Message.builder().roomId(r1.getId()).senderId(1L).content("첫 메시지").build());

        // when, then 첫 메시지로 갱신 후 조회됨
        roomRepository.updateMyRooms(firstMessage.getId(), r1.getId());
        em.flush();
        em.clear();

        List<RoomWithLastMessage> afterSend = roomRepository.findMyRooms(1L, null, Limit.of(10));
        assertThat(afterSend).extracting(RoomWithLastMessage::lastMessageId)
                .containsExactly(firstMessage.getId());
    }
}
