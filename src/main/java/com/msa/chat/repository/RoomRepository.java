package com.msa.chat.repository;

import com.msa.chat.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RoomRepository extends JpaRepository<Room, Long> {
    // uk_chat_room_pair (user_low_id, user_high_id) 인덱스를 탄다
    Optional<Room> findByUserLowIdAndUserHighId(Long userLowId, Long userHighId);

    // 비교해서 나를 찾기
    @Query("select r" +
            " from Room r" +
            " where r.userHighId =: myId" +
            " or r.userLowId =:myId")
    List<Room> findMyRooms(@Param("myId")Long myId);

}
