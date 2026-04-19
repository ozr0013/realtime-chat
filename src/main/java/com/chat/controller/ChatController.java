package com.chat.controller;

import com.chat.dto.MessageDto;
import com.chat.dto.SendMessageRequest;
import com.chat.entity.MessageType;
import com.chat.service.ChatService;
import com.chat.service.RoomService;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessageSendingOperations;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/messages")
public class ChatController {

    private final ChatService chatService;
    private final RoomService roomService;
    private final SimpMessageSendingOperations messagingTemplate;

    public ChatController(ChatService chatService,
                          RoomService roomService,
                          SimpMessageSendingOperations messagingTemplate) {
        this.chatService = chatService;
        this.roomService = roomService;
        this.messagingTemplate = messagingTemplate;
    }

    // ── WebSocket endpoints ──────────────────────────────────────────────────

    @MessageMapping("/chat.send")
    public void sendMessage(@Payload SendMessageRequest request, Principal principal) {
        MessageDto dto = chatService.saveAndBuildDto(request, principal.getName());
        messagingTemplate.convertAndSend("/topic/room/" + request.getRoomId(), dto);
    }

    @MessageMapping("/chat.join")
    public void joinRoom(@Payload Map<String, Long> payload, Principal principal) {
        Long roomId = payload.get("roomId");
        roomService.joinRoom(roomId, principal.getName());

        MessageDto notice = chatService.buildSystemMessage(
                roomId, principal.getName() + " joined the room", MessageType.JOIN);
        messagingTemplate.convertAndSend("/topic/room/" + roomId, notice);
    }

    @MessageMapping("/chat.leave")
    public void leaveRoomNotice(@Payload Map<String, Long> payload, Principal principal) {
        Long roomId = payload.get("roomId");
        MessageDto notice = chatService.buildSystemMessage(
                roomId, principal.getName() + " left the room", MessageType.LEAVE);
        messagingTemplate.convertAndSend("/topic/room/" + roomId, notice);
    }

    // ── REST endpoint ────────────────────────────────────────────────────────

    @GetMapping("/{roomId}")
    public ResponseEntity<List<MessageDto>> getHistory(@PathVariable Long roomId, Principal principal) {
        return ResponseEntity.ok(chatService.getRoomHistory(roomId, principal.getName()));
    }

    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class})
    public ResponseEntity<Map<String, String>> handleError(RuntimeException ex) {
        return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
    }
}
