package com.chat.repository;

import com.chat.entity.ChatRoomMember;
import com.chat.entity.MemberRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ChatRoomMemberRepository extends JpaRepository<ChatRoomMember, Long> {

    boolean existsByUserIdAndChatRoomId(Long userId, Long roomId);

    Optional<ChatRoomMember> findByUserIdAndChatRoomId(Long userId, Long roomId);

    @Query("SELECT m FROM ChatRoomMember m JOIN FETCH m.user WHERE m.chatRoom.id = :roomId")
    List<ChatRoomMember> findMembersByRoomId(@Param("roomId") Long roomId);

    long countByChatRoomId(Long roomId);

    List<ChatRoomMember> findByUserIdAndRole(Long userId, MemberRole role);
}
