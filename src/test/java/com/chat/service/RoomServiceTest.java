package com.chat.service;

import com.chat.dto.ChatRoomDto;
import com.chat.dto.CreateRoomRequest;
import com.chat.dto.RegisterRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class RoomServiceTest {

    @Autowired
    RoomService roomService;

    @Autowired
    AuthService authService;

    private final String OWNER = "roomowner";

    @BeforeEach
    void setUp() {
        RegisterRequest req = new RegisterRequest();
        req.setUsername(OWNER);
        req.setEmail(OWNER + "@test.com");
        req.setPassword("secret123");
        authService.register(req);
    }

    private CreateRoomRequest roomRequest(String name) {
        CreateRoomRequest req = new CreateRoomRequest();
        req.setName(name);
        req.setDescription("Test room");
        req.setType("PUBLIC");
        return req;
    }

    @Test
    void createRoom_succeeds() {
        ChatRoomDto dto = roomService.createRoom(roomRequest("tech"), OWNER);

        assertThat(dto.getName()).isEqualTo("tech");
        assertThat(dto.getMemberCount()).isEqualTo(1);
        assertThat(dto.isMember()).isTrue();
    }

    @Test
    void createRoom_duplicateName_throws() {
        roomService.createRoom(roomRequest("duplicate"), OWNER);

        assertThatThrownBy(() -> roomService.createRoom(roomRequest("duplicate"), OWNER))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Room name already taken");
    }

    @Test
    void joinRoom_increaseMemberCount() {
        ChatRoomDto created = roomService.createRoom(roomRequest("jointest"), OWNER);

        // Register a second user
        RegisterRequest req2 = new RegisterRequest();
        req2.setUsername("joiner");
        req2.setEmail("joiner@test.com");
        req2.setPassword("secret123");
        authService.register(req2);

        roomService.joinRoom(created.getId(), "joiner");

        List<com.chat.dto.UserDto> members = roomService.getRoomMembers(created.getId());
        assertThat(members).hasSize(2);
    }

    @Test
    void joinRoom_twice_doesNotDuplicate() {
        ChatRoomDto created = roomService.createRoom(roomRequest("nodup"), OWNER);

        // Join twice — should be idempotent
        roomService.joinRoom(created.getId(), OWNER);
        roomService.joinRoom(created.getId(), OWNER);

        List<com.chat.dto.UserDto> members = roomService.getRoomMembers(created.getId());
        assertThat(members).hasSize(1);
    }

    @Test
    void getPublicRooms_includesCreatedRoom() {
        roomService.createRoom(roomRequest("visible"), OWNER);

        List<ChatRoomDto> rooms = roomService.getPublicRooms(OWNER);
        assertThat(rooms).anyMatch(r -> r.getName().equals("visible"));
    }
}
