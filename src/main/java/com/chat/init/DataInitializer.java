package com.chat.init;

import com.chat.entity.ChatRoom;
import com.chat.entity.RoomType;
import com.chat.repository.ChatRoomRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final ChatRoomRepository roomRepository;

    public DataInitializer(ChatRoomRepository roomRepository) {
        this.roomRepository = roomRepository;
    }

    @Override
    public void run(String... args) {
        if (roomRepository.count() == 0) {
            createRoom("general", "General discussion for everyone", RoomType.PUBLIC);
            createRoom("random", "Off-topic conversation", RoomType.PUBLIC);
            createRoom("announcements", "Important updates and announcements", RoomType.PUBLIC);
            log.info("Default chat rooms created");
        }
    }

    private void createRoom(String name, String description, RoomType type) {
        ChatRoom room = new ChatRoom();
        room.setName(name);
        room.setDescription(description);
        room.setType(type);
        roomRepository.save(room);
    }
}
