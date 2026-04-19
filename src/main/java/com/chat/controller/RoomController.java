package com.chat.controller;

import com.chat.dto.ChatRoomDto;
import com.chat.dto.CreateRoomRequest;
import com.chat.dto.UserDto;
import com.chat.service.RoomService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/rooms")
public class RoomController {

    private final RoomService roomService;

    public RoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    @GetMapping
    public ResponseEntity<List<ChatRoomDto>> getPublicRooms(Principal principal) {
        return ResponseEntity.ok(roomService.getPublicRooms(principal.getName()));
    }

    @GetMapping("/mine")
    public ResponseEntity<List<ChatRoomDto>> getMyRooms(Principal principal) {
        return ResponseEntity.ok(roomService.getUserRooms(principal.getName()));
    }

    @PostMapping
    public ResponseEntity<ChatRoomDto> createRoom(@Valid @RequestBody CreateRoomRequest request,
                                                   Principal principal) {
        return ResponseEntity.ok(roomService.createRoom(request, principal.getName()));
    }

    @PostMapping("/{roomId}/join")
    public ResponseEntity<Map<String, String>> joinRoom(@PathVariable Long roomId, Principal principal) {
        roomService.joinRoom(roomId, principal.getName());
        return ResponseEntity.ok(Map.of("status", "joined"));
    }

    @GetMapping("/{roomId}/members")
    public ResponseEntity<List<UserDto>> getMembers(@PathVariable Long roomId) {
        return ResponseEntity.ok(roomService.getRoomMembers(roomId));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleBadRequest(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
    }
}
