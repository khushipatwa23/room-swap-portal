# Design: Student Room Swapping Application Portal (7.2)

## Class diagram (the part of the Academic-ERP diagram this project uses)

```mermaid
classDiagram
    class Departments {
        department_id : bigint PK
        name : varchar UK
        capacity : int
    }
    class Employees {
        employee_id : bigint PK
        first_name : varchar
        last_name : varchar
        email : varchar UK
        title : varchar
        photograph_path : varchar
        department : bigint FK
    }
    class Students {
        student_id : bigint PK
        roll_number : varchar UK
        first_name : varchar
        last_name : varchar
        email : varchar UK
        photograph_path : varchar
        cgpa : decimal(4,2)
        total_credits : int
        graduation_year : int
        domain : bigint
        specialisation : bigint
        placement_id : bigint
    }
    class Hostel {
        id : bigint PK
        name : varchar
        floor : int
        room_number : varchar
        student_id : bigint FK UK
    }
    class Swap_Application {
        id : bigint PK
        applicant : bigint FK
        recipient : bigint FK
        applicant_message : varchar(500)
        status : varchar
        recipient_message : varchar(500)
        applicant_hostel_id : bigint FK
        recipient_hostel_id : bigint FK
        created_at : datetime
        responded_at : datetime
    }
    Departments "1" -- "0..*" Employees : department
    Students "0..1" -- "0..1" Hostel : student_id
    Students "1" -- "0..*" Swap_Application : applicant
    Students "1" -- "0..*" Swap_Application : recipient
    Hostel "1" -- "0..*" Swap_Application : rooms at request time
```

### Choices we made against the course diagram

- **Admin has no table of its own.** The hostel warden is an `Employees` row whose `department`
  is **Estate** (use case 7.1 calls them "employee of estate"). That's what makes someone Admin.
- **domain / specialisation / placement_id** on `Students` are foreign keys to Domains,
  Specialisation and Placement in the full ERP. Those modules aren't part of this project, so we
  keep the columns but as plain nullable ids, with no foreign key.
- **Four extra columns on `swap_application`**: `applicant_hostel_id`, `recipient_hostel_id`,
  `created_at`, `responded_at`. The rooms are recorded so history still reads correctly after the
  rooms have changed hands, and so a request is refused if someone's room changed in between.

## OR mapping (JPA entity → table)

| Entity | Table | Mapping notes |
|---|---|---|
| `Department` | `departments` | `@Id department_id`, `name` unique |
| `Employee` | `employees` | `@ManyToOne Department` on column `department`; `isEstateStaff()` decides Admin |
| `Student` | `students` | `@OneToOne(mappedBy = "student") Hostel room`: the inverse side, read only. domain etc. are `Long` fields |
| `Hostel` | `hostel` | `@OneToOne @JoinColumn(name = "student_id", unique = true) Student student`: the owning side |
| `SwapApplication` | `swap_application` | `@ManyToOne` to `Student` (applicant, recipient) and `Hostel` (both rooms); `status` is `@Enumerated(STRING)` |

Enums: `SwapStatus` (PENDING, ACCEPTED, REJECTED, CANCELLED) stored as text with a CHECK
constraint, and `Role` (ADMIN, USER) which lives only in the JWT, not in the database.

## SQL scripts (`db/`)

| Script | What it does |
|---|---|
| `create_tables.sql` | Creates the database and the 5 tables with primary keys and NOT NULLs |
| `alter_tables.sql` | Unique keys, foreign keys, CHECKs (status, no self-swap, cgpa range, floor) and indexes |
| `insert_data.sql` | Estate department, warden, 4 students, 4 hostel rooms (with Gmail placeholders) |
| `drop_tables.sql` | Drops everything, children first |

Foreign key actions: `hostel.student_id` is `ON DELETE SET NULL` (a deleted student leaves the
room vacant). `swap_application`'s keys are `RESTRICT`, so history can't be orphaned.

## Request lifecycle

```mermaid
stateDiagram-v2
    [*] --> PENDING: applicant sends application
    PENDING --> ACCEPTED: recipient accepts (rooms swapped)
    PENDING --> REJECTED: recipient rejects
    PENDING --> CANCELLED: applicant withdraws
    PENDING --> CANCELLED: another swap involving either student was accepted
    PENDING --> CANCELLED: either room changed since the application was made
    ACCEPTED --> [*]
    REJECTED --> [*]
    CANCELLED --> [*]
```

## What happens on Accept (the "cascade")

All of this is one transaction (`SwapService.accept`), so either all of it happens or none of it:

1. Check the logged-in student is the recipient and the application is still `PENDING`.
2. Check both students still hold the rooms recorded on the application. If not, it's marked
   `CANCELLED` and the swap is refused (409).
3. Exchange the two `hostel` rows' `student_id`. Because `student_id` is unique, room A is
   emptied first, then the applicant goes into room B, then the recipient into room A.
4. Mark the application `ACCEPTED`, save the optional `recipient_message` and `responded_at`.
5. Cascade: every other `PENDING` application involving either student is marked `CANCELLED`,
   since it was made for a room that student no longer has.

```mermaid
sequenceDiagram
    actor A as Student A (applicant)
    actor B as Student B (recipient)
    participant UI as React app
    participant API as Spring Boot API
    participant DB as MySQL

    A->>UI: Sign in with Google, choose B, Send
    UI->>API: POST /api/swaps {recipientId, applicantMessage}
    API->>DB: insert swap_application (PENDING)
    B->>UI: Sign in with Google
    UI->>API: GET /api/swaps/incoming
    API-->>UI: pending application from A
    B->>UI: Type reply, Accept
    UI->>API: POST /api/swaps/{id}/accept {recipientMessage}
    API->>DB: exchange student_id of the two hostel rows
    API->>DB: status = ACCEPTED
    API->>DB: cancel other PENDING applications of A and B
    API-->>UI: updated application
    UI-->>B: "Your room has been updated"
```

## Authentication and roles

```mermaid
sequenceDiagram
    actor U as User
    participant UI as React app
    participant G as Google
    participant API as Spring Boot API
    participant DB as MySQL

    U->>UI: Click "Sign in with Google"
    UI->>G: Google Identity Services popup
    G-->>UI: ID token (signed JWT with email)
    UI->>API: POST /api/auth/google {credential}
    API->>API: verify signature, audience = our Client ID, email verified
    API->>DB: email in employees (Estate)? else in students?
    API-->>UI: our JWT with role ADMIN or USER
    UI->>API: later calls with Authorization: Bearer <jwt>
```

- `GoogleIdTokenVerifierImpl` checks the ID token with Google's public keys. An unknown email gets
  403 "isn't registered in the hostel portal". An employee outside Estate is refused too.
- Our own JWT (2 hours) carries the user's id and a signed `role` claim.
- `AuthInterceptor` checks every `/api/**` call: no or bad token → 401; `/api/warden/**` needs
  `ADMIN`, everything else needs `USER`, otherwise 403. The React route guard only keeps people off
  pages that would fail anyway.

## Error handling

`GlobalExceptionHandler` turns every expected problem into a 4xx with `{"error": "..."}`:
bad JSON or wrong types (400), validation failures naming the field (400), missing token (401),
wrong role (403), unknown id or URL (404), wrong HTTP method (405), duplicate pending application
or already decided (409), database constraint hit (409). Anything else is logged and returns a
plain 500 without a stack trace.

## Where to change what

| If you want to change... | Look in |
|---|---|
| Who counts as Admin | `Employee.isEstateStaff()`, `Department.ESTATE`, `AuthService.googleLogin` |
| Which URLs need which role | `AuthInterceptor.preHandle` |
| The swap and cascade rules | `SwapService.accept` / `create` / `reject` / `cancel` |
| Error messages and status codes | `GlobalExceptionHandler`, `ApiException` thrown in the services |
| Table and column names | `entity/*` and `db/create_tables.sql` (keep them in step) |
| Constraints | `db/alter_tables.sql` |
| Demo data / Gmail accounts | `db/insert_data.sql` (and `TestData` for tests) |
| Google Client ID | `GOOGLE_CLIENT_ID` (backend), `VITE_GOOGLE_CLIENT_ID` in `frontend/.env` |
| Student screens | `frontend/src/pages/Dashboard.jsx` |
| Warden screens | `frontend/src/pages/WardenDashboard.jsx` |
| Login screen | `frontend/src/pages/Login.jsx` |

## Project structure

```
room-swap-portal/
├── backend/                         Spring Boot 3 REST API
│   └── src/main/java/com/esd/roomswap/
│       ├── entity/                  Student, Hostel, SwapApplication, Employee, Department, SwapStatus, Role
│       ├── repository/              Spring Data JPA repositories
│       ├── service/                 AuthService, SwapService (swap + cascade), AdminService
│       ├── controller/              AuthController, SwapController, WardenController
│       ├── dto/                     Request/response records
│       ├── security/                JwtUtil, AuthInterceptor, WebConfig, Google token verifier
│       └── exception/               ApiException, GlobalExceptionHandler
├── db/                              create / alter / insert / drop SQL scripts
├── frontend/                        React 18 + Vite
│   └── src/
│       ├── pages/                   Login, Dashboard (student), WardenDashboard
│       ├── components/              Logo, Footer, RoomLabel, StatusBadge
│       └── api.js                   Axios client with JWT header
└── docs/DESIGN.md                   This file
```

## Tests

`mvn test` in `backend/` runs 28 tests on in-memory H2 (Google's verifier is mocked):
- Google login: warden email → ADMIN, student email → USER, email match ignores case, unknown
  Google account → 403, fake token → 401, and the JWT from login works on the API
- accept swaps both rooms and cancels the other pending applications of both students, while an
  unrelated one stays pending; reject leaves rooms unchanged
- only the recipient can respond, no duplicate pending applications, no swapping with yourself
- the full flow over HTTP (send, incoming list, accept, rooms flipped)
- error handling: broken JSON, wrong types, missing fields, too-long messages, unknown ids, wrong
  HTTP method, missing or bad token, all 4xx with an `{"error": ...}` message
- warden sees all rooms; students get 403 on warden endpoints and the warden gets 403 on student ones
