# Nexus Chat

A full-stack real-time chat platform built with Spring Boot, WebSockets, and JWT authentication.

## Features

- **Real-time messaging** via STOMP over WebSockets (SockJS fallback)
- **JWT authentication** — stateless, token-based auth for REST and WebSocket
- **Chat rooms** — create public channels, browse and join existing ones
- **Presence tracking** — live online/offline status for all users
- **Persistent history** — message history loaded on room join
- **Dark-themed UI** — single-page frontend served by Spring Boot

## Tech Stack

| Layer       | Technology                         |
|-------------|------------------------------------|
| Backend     | Spring Boot 3.2, Spring Security 6 |
| Real-time   | Spring WebSocket + STOMP           |
| Auth        | JWT (jjwt 0.11)                    |
| Persistence | Spring Data JPA + H2               |
| Frontend    | Vanilla JS, SockJS, StompJS v6     |

## Data Model

```
User           — id, username, email, password, displayName, avatarColor, online, lastSeen
ChatRoom       — id, name, description, type (PUBLIC/PRIVATE), createdBy
Message        — id, content, sender, chatRoom, type (TEXT/JOIN/LEAVE/SYSTEM), sentAt
ChatRoomMember — id, user, chatRoom, role (OWNER/ADMIN/MEMBER), joinedAt
```

## API Reference

### Auth
| Method | Path                 | Auth | Description       |
|--------|----------------------|------|-------------------|
| POST   | `/api/auth/register` | —    | Register new user |
| POST   | `/api/auth/login`    | —    | Login, get JWT    |

### Rooms
| Method | Path                      | Auth | Description           |
|--------|---------------------------|------|-----------------------|
| GET    | `/api/rooms`              | JWT  | List public rooms     |
| GET    | `/api/rooms/mine`         | JWT  | List joined rooms     |
| POST   | `/api/rooms`              | JWT  | Create room           |
| POST   | `/api/rooms/{id}/join`    | JWT  | Join a room           |
| GET    | `/api/rooms/{id}/members` | JWT  | Room member list      |

### Messages
| Method | Path                 | Auth | Description          |
|--------|----------------------|------|----------------------|
| GET    | `/api/messages/{id}` | JWT  | Room message history |

### WebSocket (STOMP)

Connect to `/ws` with `Authorization: Bearer <token>` in STOMP CONNECT headers.

| Destination             | Direction | Description               |
|-------------------------|-----------|---------------------------|
| `/app/chat.send`        | client→   | Send a message to a room  |
| `/app/chat.join`        | client→   | Emit a join notice        |
| `/app/chat.leave`       | client→   | Emit a leave notice       |
| `/topic/room/{roomId}`  | →client   | Receive room messages     |
| `/topic/presence`       | →client   | Receive presence updates  |

## Running Locally

**Prerequisites:** Java 17+, Maven 3.9+

```bash
cd realtime-chat
mvn spring-boot:run
```

Open `http://localhost:8080` — register an account and start chatting.

The H2 database console is at `http://localhost:8080/h2-console`  
(JDBC URL: `jdbc:h2:mem:chatdb`, user: `sa`, password: empty).

## Running with Docker

```bash
docker compose up --build
```

## Running Tests

```bash
mvn test
```

Tests cover:
- `AuthServiceTest` — register, login, duplicate detection
- `RoomServiceTest` — create, join, idempotent join, member count
- `AuthControllerTest` — REST endpoints via MockMvc
