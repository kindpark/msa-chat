package com.msa.chat.repository;

import com.msa.chat.entity.Message;
import com.msa.chat.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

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
}
