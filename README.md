# Student Room Swapping Application Portal

Academic ERP (ESD project), use case **7.2**:

> Allow a student to login then request for a room exchange from another student. The other
> student on login must receive this request along with an option of accept or reject the
> request. If the request is accepted swap the room details and cascade accordingly.

## Stack

- **Backend:** Spring Boot 3 (Java 17+), Spring Data JPA, MySQL
- **Frontend:** React (Vite) — coming in a later commit

## Data model

| Table | Purpose |
|---|---|
| `rooms` | Hostel rooms (block, room number, floor) |
| `students` | Students; `room_id` is the student's current room (unique, one student per room) |
| `swap_requests` | Requester, recipient, both rooms at request time, status (`PENDING` / `ACCEPTED` / `REJECTED` / `CANCELLED`), timestamps |

On **accept**, the two students' `room_id` values are exchanged in one transaction, and any other
pending requests involving either student are cancelled, since their rooms have changed.

## Running the backend

```bash
# needs a local MySQL; defaults to root/root on localhost:3306
cd backend
DB_USERNAME=root DB_PASSWORD=yourpassword mvn spring-boot:run
```

## Roadmap

- [x] Project skeleton, entities, repositories
- [x] Student login (JWT, BCrypt) + demo seed data
- [ ] Create / list / withdraw swap requests
- [ ] Accept / reject with room swap + cascade
- [ ] React frontend (login, dashboard, incoming/outgoing requests)
- [ ] Seed data and tests

## Demo accounts

Seeded on an empty database (password `password` for all): `aarav@iiitb.ac.in`, `diya@iiitb.ac.in`,
`rohan@iiitb.ac.in`, `sneha@iiitb.ac.in`.

## API so far

| Method | Path | Auth | Description |
|---|---|---|---|
| POST | `/api/auth/login` | – | `{email, password}` → `{token, student}` |
| GET | `/api/auth/me` | Bearer | Logged-in student with current room |
