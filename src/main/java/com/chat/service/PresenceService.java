package com.chat.service;

import com.chat.dto.UserDto;
import com.chat.entity.User;
import com.chat.repository.UserRepository;
import org.springframework.messaging.simp.SimpMessageSendingOperations;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class PresenceService {

    // Maps STOMP sessionId -> username
    private final Map<String, String> sessionUserMap = new ConcurrentHashMap<>();

    private final UserRepository userRepository;
    private final SimpMessageSendingOperations messagingTemplate;

    public PresenceService(UserRepository userRepository,
                           SimpMessageSendingOperations messagingTemplate) {
        this.userRepository = userRepository;
        this.messagingTemplate = messagingTemplate;
    }

    @Transactional
    public void userConnected(String sessionId, String username) {
        sessionUserMap.put(sessionId, username);

        userRepository.findByUsername(username).ifPresent(user -> {
            user.setOnline(true);
            userRepository.save(user);
            broadcastPresence(user, true);
        });
    }

    @Transactional
    public void userDisconnected(String sessionId) {
        String username = sessionUserMap.remove(sessionId);
        if (username == null) return;

        // Only mark offline if no other sessions active for this user
        boolean hasOtherSessions = sessionUserMap.containsValue(username);
        if (!hasOtherSessions) {
            userRepository.findByUsername(username).ifPresent(user -> {
                user.setOnline(false);
                user.setLastSeen(LocalDateTime.now());
                userRepository.save(user);
                broadcastPresence(user, false);
            });
        }
    }

    private void broadcastPresence(User user, boolean online) {
        UserDto dto = new UserDto(
                user.getId(),
                user.getUsername(),
                user.getDisplayName(),
                user.getAvatarColor(),
                online,
                user.getLastSeen() != null ? user.getLastSeen().toString() : null
        );
        messagingTemplate.convertAndSend("/topic/presence", dto);
    }
}
