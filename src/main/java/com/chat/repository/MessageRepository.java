package com.chat.repository;

import com.chat.entity.Message;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MessageRepository extends JpaRepository<Message, Long> {

    @Query("SELECT m FROM Message m JOIN FETCH m.sender WHERE m.chatRoom.id = :roomId ORDER BY m.sentAt ASC")
    List<Message> findByRoomIdOrderBySentAtAsc(@Param("roomId") Long roomId);

    @Query("SELECT m FROM Message m JOIN FETCH m.sender WHERE m.chatRoom.id = :roomId ORDER BY m.sentAt DESC")
    Page<Message> findByRoomIdOrderBySentAtDesc(@Param("roomId") Long roomId, Pageable pageable);
}
