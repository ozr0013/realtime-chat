package com.chat.service;

import com.chat.dto.MessageDto;
import com.chat.dto.SendMessageRequest;
import com.chat.entity.*;
import com.chat.repository.ChatRoomMemberRepository;
import com.chat.repository.ChatRoomRepository;
import com.chat.repository.MessageRepository;
import com.chat.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ChatService {

    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final ChatRoomRepository roomRepository;
    private final ChatRoomMemberRepository memberRepository;

    public ChatService(MessageRepository messageRepository,
                       UserRepository userRepository,
                       ChatRoomRepository roomRepository,
                       ChatRoomMemberRepository memberRepository) {
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.roomRepository = roomRepository;
        this.memberRepository = memberRepository;
    }

    @Transactional
    public MessageDto saveAndBuildDto(SendMessageRequest request, String senderUsername) {
        User sender = userRepository.findByUsername(senderUsername)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        ChatRoom room = roomRepository.findById(request.getRoomId())
                .orElseThrow(() -> new IllegalArgumentException("Room not found"));

        if (!memberRepository.existsByUserIdAndChatRoomId(sender.getId(), room.getId())) {
            throw new IllegalStateException("Not a member of this room");
        }

        Message message = new Message();
        message.setContent(request.getContent().trim());
        message.setSender(sender);
        message.setChatRoom(room);
        message.setType(MessageType.TEXT);
        message = messageRepository.save(message);

        return toDto(message);
    }

    @Transactional
    public MessageDto buildSystemMessage(Long roomId, String content, MessageType type) {
        ChatRoom room = roomRepository.findById(roomId)
                .orElseThrow(() -> new IllegalArgumentException("Room not found"));

        Message message = new Message();
        message.setContent(content);
        message.setChatRoom(room);
        message.setType(type);
        message = messageRepository.save(message);

        return toDto(message);
    }

    @Transactional(readOnly = true)
    public List<MessageDto> getRoomHistory(Long roomId, String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        if (!memberRepository.existsByUserIdAndChatRoomId(user.getId(), roomId)) {
            throw new IllegalStateException("Not a member of this room");
        }

        return messageRepository.findByRoomIdOrderBySentAtAsc(roomId).stream()
                .map(this::toDto)
                .toList();
    }

    private MessageDto toDto(Message message) {
        String username = message.getSender() != null ? message.getSender().getUsername() : null;
        String displayName = message.getSender() != null ? message.getSender().getDisplayName() : "System";
        String color = message.getSender() != null ? message.getSender().getAvatarColor() : "#6366f1";
        Long senderId = message.getSender() != null ? message.getSender().getId() : null;

        return new MessageDto(
                message.getId(),
                message.getContent(),
                senderId,
                username,
                displayName,
                color,
                message.getChatRoom().getId(),
                message.getType().name(),
                message.getSentAt().toString()
        );
    }
}
