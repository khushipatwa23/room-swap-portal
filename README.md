# Student Room Swapping Application Portal

Academic ERP (ESD project), use case **7.2**:

> Allow a student to login then request for a room exchange from another student. The other
> student on login must receive this request along with an option of accept or reject the
> request. If the request is accepted swap the room details and cascade accordingly.

## Stack

- **Backend:** Spring Boot 3 (Java 17+), Spring Data JPA, MySQL
- **Frontend:** React 18 (Vite), React Router, Axios

See [docs/DESIGN.md](docs/DESIGN.md) for the ER diagram, request lifecycle and how the swap cascade works.

## Data model

| Table | Purpose |
|---|---|
| `rooms` | Hostel rooms (block, room number, floor) |
| `students` | Students; `room_id` is the student's current room (unique, one student per room) |
| `wardens` | Hostel warden accounts (separate login, role `WARDEN`) |
| `swap_requests` | Requester, recipient, both rooms at request time, status (`PENDING` / `ACCEPTED` / `REJECTED` / `CANCELLED`), timestamps |

On **accept**, the two students' `room_id` values are exchanged in one transaction, and any other
pending requests involving either student are cancelled, since their rooms have changed.

## Demo walkthrough

These screenshots are from the real app, running locally with the seeded accounts.

**1. Log in.** Students and the warden use the same login page.

![Login page](docs/screenshots/01-login.png)

**2. Khushi's dashboard.** Khushi (Block A, Room 101) has a pending request from Suchi, with
Accept and Reject buttons. In "Request a room swap" she has filtered to Block A and picked Nitya
Shree, and the blue box shows where each of them would end up before she sends anything. Under
"Past requests" she can see she rejected Priti's request earlier.

![Student dashboard](docs/screenshots/02-student-dashboard.png)

**3. Accepting a swap.** Khushi accepts Suchi's request. Her room changes to Block B, Room 201
straight away, and the request moves to "Past requests" as ACCEPTED.

![After accepting](docs/screenshots/03-after-accept.png)

**4. Warden view.** The warden logs in with `warden@iiitb.ac.in` / `warden123` and sees every
room and its occupant, which already shows the swap (Suchi is now in A-101, Khushi in B-201),
plus every swap request in the hostel. Rooms can be filtered by block, floor and occupied or
vacant. A student who tries to open this page, or call `/api/warden/**` directly, is refused.

![Warden view](docs/screenshots/04-warden-view.png)

### Try it yourself

1. Start the backend and frontend (see "Running locally" below).
2. Log in as `khushi@iiitb.ac.in` / `password`, pick Priti, and send a request.
3. Log out, log in as `priti@iiitb.ac.in` / `password`, and accept it. Both rooms swap.
4. Log out, log in as `warden@iiitb.ac.in` / `warden123`, and check the rooms table.

## Running locally

You need Java 17+, Maven, Node 18+ and a running MySQL server.

**1. Backend** (terminal 1), runs on http://localhost:8080
```bash
cd backend
DB_USERNAME=root DB_PASSWORD=yourpassword mvn spring-boot:run
```
The database `esd_room_swap` and its tables are created automatically, and 4 demo students are seeded.

**2. Frontend** (terminal 2), runs on http://localhost:5173
```bash
cd frontend
npm install
npm run dev
```

Open http://localhost:5173, log in as `khushi@iiitb.ac.in` / `password`, send a request to Priti,
then log out and log in as `priti@iiitb.ac.in` / `password` to accept or reject it.

## Roadmap

- [x] Project skeleton, entities, repositories
- [x] Student login (JWT, BCrypt) + demo seed data
- [x] Create / list / withdraw swap requests
- [x] Accept / reject with room swap + cascade
- [x] React frontend (login, dashboard, incoming/outgoing requests)
- [x] Seed data and tests
- [x] Design docs (ER diagram, lifecycle, sequence diagram)
- [x] Past requests history
- [x] Filter by block / search, with a swap preview
- [x] Warden login and warden-only view
- [x] Screenshots and demo walkthrough

## Demo accounts

Password is `password` for all.

| Name | Roll number | Login email | Room |
|---|---|---|---|
| Khushi | MT2026043 | `khushi@iiitb.ac.in` | Block A, 101 |
| Priti | MT2026075 | `priti@iiitb.ac.in` | Block A, 102 |
| Suchi | MT2026110 | `suchi@iiitb.ac.in` | Block B, 201 |
| Nitya Shree | MT2026120 | `nityashree@iiitb.ac.in` | Block B, 202 |

**Warden:** `warden@iiitb.ac.in` / `warden123`. The warden sees every room and who's in it,
plus every swap request. Only the warden token can open `/api/warden/**`, and students get a 403.

They're added on every startup if missing, and the old placeholder students from the first
version are removed automatically, so you shouldn't need to reset the database.

## API so far

| Method | Path | Auth | Description |
|---|---|---|---|
| POST | `/api/auth/login` | – | `{email, password}` → `{token, role, student or warden}` |
| GET | `/api/auth/me` | Bearer | Logged-in student with current room |
| GET | `/api/students` | Bearer | Other students with a room (who you can ask to swap with) |
| POST | `/api/swaps` | Bearer | `{recipientId, message?}` → create a PENDING request |
| GET | `/api/swaps/incoming?pendingOnly=true` | Bearer | Requests sent to me (shown on login) |
| GET | `/api/swaps/outgoing` | Bearer | Requests I sent |
| GET | `/api/swaps/history` | Bearer | My accepted / rejected / cancelled requests, newest first |
| POST | `/api/swaps/{id}/accept` | Bearer | Recipient accepts: rooms are swapped, other pending requests of both students are cancelled |
| POST | `/api/swaps/{id}/reject` | Bearer | Recipient rejects: nothing changes |
| POST | `/api/swaps/{id}/cancel` | Bearer | Requester withdraws a pending request |
| GET | `/api/warden/me` | Warden | Logged-in warden |
| GET | `/api/warden/rooms` | Warden | Every room with its occupant (or empty) |
| GET | `/api/warden/swaps` | Warden | Every swap request in the hostel, newest first |

"Bearer" means a student token. Student endpoints reject a warden token, and warden endpoints
reject a student token (HTTP 403).
