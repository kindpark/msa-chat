package com.msa.chat.repository;

import com.msa.chat.dto.RoomWithLastMessage;
import com.msa.chat.entity.Room;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RoomRepository extends JpaRepository<Room, Long> {
    // uk_chat_room_pair (user_low_id, user_high_id) 인덱스를 탄다
    Optional<Room> findByUserLowIdAndUserHighId(Long userLowId, Long userHighId);

    // 내 방 목록, 최근 메시지 순.
    // 커서 = 이전 페이지 마지막 방의 lastMessageId (메시지 id 는 전역 PK 라 방끼리 안 겹친다)
    // 삭제된 메시지도 포함
    @Query("select new com.msa.chat.dto.RoomWithLastMessage(r, r.lastMessageId)" +
            " from Room r" +
            " where (r.userHighId = :myId or r.userLowId = :myId)" +
            " and r.lastMessageId is not null" +
            " and (:cursor is null or r.lastMessageId < :cursor)" +
            " order by r.lastMessageId desc")
    List<RoomWithLastMessage> findMyRooms(@Param("myId") Long myId, @Param("cursor") Long cursor, Limit limit);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Room r
             set r.lastMessageId =:newMessageId
            where r.id =:roomId
             and (r.lastMessageId is null or r.lastMessageId < :newMessageId)
            """)
    void updateMyRooms(@Param("newMessageId") Long messageId, @Param("roomId") Long roomId);

    // 락 잡는 메서드
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r" +
            " from Room r" +
            " where r.id =:id")
    Optional<Room> findByIdForUpdate(@Param("id") Long id);
}
