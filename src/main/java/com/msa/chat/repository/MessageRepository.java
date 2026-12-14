package com.msa.chat.repository;

import com.msa.chat.entity.Message;
import com.msa.chat.entity.Room;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface MessageRepository extends JpaRepository<Message, Long> {
    // low or high가 "나" 인데, 식별한 유저를 넣는다.
    List<Message> findByRoomId(Long roomId);

    // 내 방의 카운트
    // 내 방의 id와, 갯수를 리턴한다.
    // roomid 집단의 roomid를 메시지를 받아서
    // senderid와 myid가 같지않고, 읽지 않았으며 지워지지 않은걸 roomId로 묶는다.
    @Query("select m.roomId, count(m.id)" +
            " from Message m" +
            " where m.roomId in :roomIds" +
            " and m.senderId <> :myId" +
            " and m.read = false" +
            " and m.deletedAt is null" +
            " group by m.roomId")
    List<Object[]> countRoomOnMe(@Param("myId") Long myId, @Param("roomIds") List<Long> roomIds);
    // 2. 내 모든 방의 안 읽은 메시지 합계 (/unread-count용)
    @Query("select count(m.id) " +
            "from Message m " +
            "join Room r on m.roomId = r.id " +
            "where (r.userLowId = :myId or r.userHighId = :myId) " +
            "and m.senderId <> :myId " +
            "and m.read = false " +
            "and m.deletedAt is null")
    long countTotalUnread(@Param("myId") Long myId);
    // 내가 참여한 방의 메시지 하나. 없거나 남의 방 메시지면 empty → 둘 다 404 (남의 방 메시지 존재를 숨김)
    // 작성자·삭제 여부는 거르지 않는다: 상대 메시지(403), 이미 삭제됨(204)을 서비스가 구분해야 해서
    @Query("select m " +
            "from Message m " +
            "join Room r on m.roomId = r.id " +
            "where m.id = :messageId " +
            "and (r.userLowId = :myId or r.userHighId = :myId)")
    Optional<Message> findInMyRoom(@Param("messageId") Long messageId, @Param("myId") Long myId);
    @Query("select m" +
            " from Message m" +
            " where m.roomId = :roomId" +
            " and (:cursor is null or m.id < :cursor)" +
            " order by m.id desc")
    List<Message> findByRoomChats(@Param("roomId") Long roomId, @Param("cursor") Long cursor, Limit limit);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Message m" +
            " set m.read = true" +
            " where m.roomId = :roomId" +
            " and m.senderId != :readerId" +
            " and m.read = false"
    )
    int bulkMarkAsRead(@Param("roomId") Long roomId, @Param("readerId") Long readerId);

    @Query("select m from Message m" +
            " where m.id" +
            " in (select max(m2.id)" +
            " from Message m2" +
            " where m2.roomId in :roomIds" +
            " group by m2.roomId" +
            ")")
    List<Message> findLastMessagesByRoomIds(@Param("roomIds") List<Long> roomIds);
}
