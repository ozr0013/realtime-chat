package com.chat.repository;

import com.chat.entity.ChatRoom;
import com.chat.entity.RoomType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChatRoomRepository extends JpaRepository<ChatRoom, Long> {

    List<ChatRoom> findByType(RoomType type);

    boolean existsByName(String name);

    @Query("SELECT r FROM ChatRoom r JOIN r.members m WHERE m.user.id = :userId")
    List<ChatRoom> findRoomsByUserId(@Param("userId") Long userId);
}
