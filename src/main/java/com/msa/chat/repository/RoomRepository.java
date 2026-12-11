package com.msa.chat.repository;

import com.msa.chat.dto.RoomWithLastMessage;
import com.msa.chat.entity.Room;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RoomRepository extends JpaRepository<Room, Long> {
    // uk_chat_room_pair (user_low_id, user_high_id) 인덱스를 탄다
    Optional<Room> findByUserLowIdAndUserHighId(Long userLowId, Long userHighId);

    // 내 방 목록, 최근 메시지 순. 메시지 없는 방은 inner join 으로 빠진다.
    // 커서 = 이전 페이지 마지막 방의 lastMessageId (메시지 id 는 전역 PK 라 방끼리 안 겹친다)
    // 삭제된 메시지도 max 에 포함 (삭제도 방의 마지막 활동으로 본다)
    // TODO V2: Room.last_message_id 칼럼으로 대체 (group by 전체 스캔 제거)
    @Query("select new com.msa.chat.dto.RoomWithLastMessage(r, max(m.id))" +
            " from Room r" +
            " join Message m on m.roomId = r.id" +
            " where (r.userHighId = :myId or r.userLowId = :myId)" +
            " group by r" +
            " having (:cursor is null or max(m.id) < :cursor)" +
            " order by max(m.id) desc")
    List<RoomWithLastMessage> findMyRooms(@Param("myId") Long myId, @Param("cursor") Long cursor, Limit limit);

}
