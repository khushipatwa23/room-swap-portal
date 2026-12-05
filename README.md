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
| `swap_requests` | Requester, recipient, both rooms at request time, status (`PENDING` / `ACCEPTED` / `REJECTED` / `CANCELLED`), timestamps |

On **accept**, the two students' `room_id` values are exchanged in one transaction, and any other
pending requests involving either student are cancelled, since their rooms have changed.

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

The IIIT Bangalore logo is loaded from `frontend/public/iiitb-logo.png`. If it is missing, download it with:
```bash
curl -L -o frontend/public/iiitb-logo.png https://www.iiitb.ac.in/includefiles/settings/IIITB_logo_with_Institute_Name_png1.png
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

## Demo accounts

Seeded automatically when the database is empty. Password is `password` for all.

| Name | Roll number | Login email | Room |
|---|---|---|---|
| Khushi | MT2026043 | `khushi@iiitb.ac.in` | Block A, 101 |
| Priti | MT2026075 | `priti@iiitb.ac.in` | Block A, 102 |
| Suchi | MT2026110 | `suchi@iiitb.ac.in` | Block B, 201 |
| Nitya Shree | MT2026120 | `nityashree@iiitb.ac.in` | Block B, 202 |

If your database already has older demo data, reset it with `DROP DATABASE esd_room_swap;` in MySQL
and restart the backend; it will recreate the tables and seed these students.

## API so far

| Method | Path | Auth | Description |
|---|---|---|---|
| POST | `/api/auth/login` | – | `{email, password}` → `{token, student}` |
| GET | `/api/auth/me` | Bearer | Logged-in student with current room |
| GET | `/api/students` | Bearer | Other students with a room (who you can ask to swap with) |
| POST | `/api/swaps` | Bearer | `{recipientId, message?}` → create a PENDING request |
| GET | `/api/swaps/incoming?pendingOnly=true` | Bearer | Requests sent to me (shown on login) |
| GET | `/api/swaps/outgoing` | Bearer | Requests I sent |
| POST | `/api/swaps/{id}/accept` | Bearer | Recipient accepts: rooms are swapped, other pending requests of both students are cancelled |
| POST | `/api/swaps/{id}/reject` | Bearer | Recipient rejects: nothing changes |
| POST | `/api/swaps/{id}/cancel` | Bearer | Requester withdraws a pending request |
