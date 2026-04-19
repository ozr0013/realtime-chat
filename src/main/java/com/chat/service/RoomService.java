package com.chat.service;

import com.chat.dto.ChatRoomDto;
import com.chat.dto.CreateRoomRequest;
import com.chat.dto.UserDto;
import com.chat.entity.*;
import com.chat.repository.ChatRoomMemberRepository;
import com.chat.repository.ChatRoomRepository;
import com.chat.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RoomService {

    private final ChatRoomRepository roomRepository;
    private final ChatRoomMemberRepository memberRepository;
    private final UserRepository userRepository;

    public RoomService(ChatRoomRepository roomRepository,
                       ChatRoomMemberRepository memberRepository,
                       UserRepository userRepository) {
        this.roomRepository = roomRepository;
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ChatRoomDto createRoom(CreateRoomRequest request, String creatorUsername) {
        if (roomRepository.existsByName(request.getName())) {
            throw new IllegalArgumentException("Room name already taken");
        }

        User creator = userRepository.findByUsername(creatorUsername)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        ChatRoom room = new ChatRoom();
        room.setName(request.getName());
        room.setDescription(request.getDescription());
        room.setType(RoomType.valueOf(request.getType().toUpperCase()));
        room.setCreatedBy(creator);
        room = roomRepository.save(room);

        ChatRoomMember membership = new ChatRoomMember();
        membership.setUser(creator);
        membership.setChatRoom(room);
        membership.setRole(MemberRole.OWNER);
        memberRepository.save(membership);

        return toDto(room, true);
    }

    @Transactional
    public void joinRoom(Long roomId, String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        ChatRoom room = roomRepository.findById(roomId)
                .orElseThrow(() -> new IllegalArgumentException("Room not found"));

        if (memberRepository.existsByUserIdAndChatRoomId(user.getId(), roomId)) {
            return; // already a member
        }

        ChatRoomMember membership = new ChatRoomMember();
        membership.setUser(user);
        membership.setChatRoom(room);
        membership.setRole(MemberRole.MEMBER);
        memberRepository.save(membership);
    }

    @Transactional(readOnly = true)
    public List<ChatRoomDto> getPublicRooms(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        return roomRepository.findByType(RoomType.PUBLIC).stream()
                .map(room -> toDto(room, memberRepository.existsByUserIdAndChatRoomId(user.getId(), room.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ChatRoomDto> getUserRooms(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        return roomRepository.findRoomsByUserId(user.getId()).stream()
                .map(room -> toDto(room, true))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<UserDto> getRoomMembers(Long roomId) {
        return memberRepository.findMembersByRoomId(roomId).stream()
                .map(m -> {
                    User u = m.getUser();
                    return new UserDto(u.getId(), u.getUsername(), u.getDisplayName(),
                            u.getAvatarColor(), u.isOnline(),
                            u.getLastSeen() != null ? u.getLastSeen().toString() : null);
                })
                .toList();
    }

    private ChatRoomDto toDto(ChatRoom room, boolean isMember) {
        long count = memberRepository.countByChatRoomId(room.getId());
        return new ChatRoomDto(room.getId(), room.getName(), room.getDescription(),
                room.getType().name(), count, isMember);
    }
}
