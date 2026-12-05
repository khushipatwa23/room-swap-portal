# Design: Student Room Swapping Application Portal (7.2)

## Entity-relationship diagram

```mermaid
erDiagram
    ROOMS ||--o| STUDENTS : "allotted to"
    STUDENTS ||--o{ SWAP_REQUESTS : "sends (requester)"
    STUDENTS ||--o{ SWAP_REQUESTS : "receives (recipient)"
    ROOMS ||--o{ SWAP_REQUESTS : "requester_room / recipient_room"

    ROOMS {
        bigint id PK
        varchar hostel_block
        varchar room_number
        int floor
    }
    STUDENTS {
        bigint id PK
        varchar roll_number UK
        varchar first_name
        varchar last_name
        varchar email UK
        varchar password "BCrypt hash"
        bigint room_id FK "unique, nullable"
    }
    WARDENS {
        bigint id PK
        varchar name
        varchar email UK
        varchar password "BCrypt hash"
    }
    SWAP_REQUESTS {
        bigint id PK
        bigint requester_id FK
        bigint recipient_id FK
        bigint requester_room_id FK "room at request time"
        bigint recipient_room_id FK "room at request time"
        enum status "PENDING | ACCEPTED | REJECTED | CANCELLED"
        varchar message
        datetime created_at
        datetime responded_at
    }
```

`students.room_id` is unique, so a room can belong to only one student at a time.

## Request lifecycle

```mermaid
stateDiagram-v2
    [*] --> PENDING: requester sends request
    PENDING --> ACCEPTED: recipient accepts (rooms swapped)
    PENDING --> REJECTED: recipient rejects
    PENDING --> CANCELLED: requester withdraws
    PENDING --> CANCELLED: another swap involving either student was accepted
    PENDING --> CANCELLED: either room changed since the request was made
    ACCEPTED --> [*]
    REJECTED --> [*]
    CANCELLED --> [*]
```

## What happens on Accept (the "cascade")

All of this runs in a single database transaction (`SwapService.accept`), so either everything
happens or nothing does:

1. Check the logged-in student is the recipient and the request is still `PENDING`.
2. Check both students still hold the rooms recorded on the request. If not, the request is
   marked `CANCELLED` and the swap is refused.
3. Exchange the two students' `room_id` values. Because `room_id` is unique, the requester's room
   is cleared first, then the recipient gets room A, then the requester gets room B.
4. Mark the request `ACCEPTED` with `responded_at`.
5. Cascade: every other `PENDING` request that involves either student (as requester or
   recipient) is marked `CANCELLED`, because it was made for a room that student no longer has.

```mermaid
sequenceDiagram
    actor A as Student A (requester)
    actor B as Student B (recipient)
    participant UI as React app
    participant API as Spring Boot API
    participant DB as MySQL

    A->>UI: Log in, choose B, Send request
    UI->>API: POST /api/swaps {recipientId}
    API->>DB: insert swap_requests (PENDING)
    B->>UI: Log in
    UI->>API: GET /api/swaps/incoming
    API-->>UI: pending request from A
    B->>UI: Accept
    UI->>API: POST /api/swaps/{id}/accept
    API->>DB: swap room_id of A and B
    API->>DB: status = ACCEPTED
    API->>DB: cancel other PENDING requests of A and B
    API-->>UI: updated request
    UI-->>B: "Your room has been updated"
```

## Authentication

- `POST /api/auth/login` checks the BCrypt password hash and returns a JWT (valid 2 hours).
- The React app stores the token in `localStorage` and sends it as `Authorization: Bearer <token>`.
- `AuthInterceptor` rejects any other `/api/**` call without a valid token (HTTP 401), and passes
  the caller's id to controllers, so a student can only act as themselves.
- The token also carries a signed `role` claim (`STUDENT` or `WARDEN`). `/api/warden/**` needs
  `WARDEN` and everything else needs `STUDENT`, otherwise HTTP 403. This is enforced on the server;
  the React route guard only stops people landing on a page that would fail anyway.

## Project structure

```
room-swap-portal/
├── backend/                         Spring Boot 3 REST API
│   └── src/main/java/com/esd/roomswap/
│       ├── entity/                  Room, Student, Warden, SwapRequest, SwapStatus, Role
│       ├── repository/              Spring Data JPA repositories
│       ├── service/                 AuthService, SwapService (swap + cascade logic), WardenService
│       ├── controller/              AuthController, SwapController, WardenController
│       ├── dto/                     Request/response records
│       ├── security/                JwtUtil, AuthInterceptor, WebConfig (CORS, BCrypt)
│       ├── exception/               ApiException, GlobalExceptionHandler
│       └── DataSeeder.java          Demo rooms and students
├── frontend/                        React 18 + Vite
│   └── src/
│       ├── pages/                   Login, Dashboard (student), WardenDashboard
│       ├── components/              Logo, Footer, RoomLabel, StatusBadge
│       └── api.js                   Axios client with JWT header
└── docs/DESIGN.md                   This file
```

## Tests

`mvn test` in `backend/` runs 15 tests against an in-memory H2 database, including:
- login success, wrong password, and missing token
- accept swaps both rooms and cancels the other pending requests of both students, while an
  unrelated request stays pending
- reject leaves rooms unchanged
- only the recipient can respond, no duplicate pending requests, no swapping with yourself
- the full flow over HTTP (login, request, incoming list, accept, rooms flipped), and no sending a
  request back to someone who already asked you
- past requests history shows decided requests from both sides
- old demo students get replaced by the team on startup
- warden can see all rooms; students get 403 on warden endpoints and the warden gets 403 on
  student endpoints
