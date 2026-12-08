# Student Room Swapping Application Portal

Academic ERP (ESD project), use case **7.2**:

> Allow a student to login then request for a room exchange from another student. The other
> student on login must receive this request along with an option of accept or reject the
> request. If the request is accepted swap the room details and cascade accordingly.

## Stack

- **Backend:** Spring Boot 3 (Java 17+), Spring Data JPA, MySQL, JWT
- **Frontend:** React 18 (Vite), React Router, Axios
- **Login:** Sign in with Google (OAuth 2.0 / OpenID Connect ID token), with two roles

The database design report (class diagram, ER diagram, OR mapping, SQL scripts, sample data and the swap cascade) is [docs/Database-Design.pdf](docs/Database-Design.pdf).

All the diagrams (ER, class, use case, two sequence diagrams and the request state diagram) are in [docs/Diagrams.pdf](docs/Diagrams.pdf), with one PDF/PNG/SVG per diagram under [docs/diagrams/](docs/diagrams/).

See [docs/DESIGN.md](docs/DESIGN.md) for the class diagram, OR mapping, request lifecycle and
how the swap cascade works. The SQL scripts are in [db/](db).

## Roles

| Role | Who | Table | What they can do |
|---|---|---|---|
| **Admin** | Hostel warden, i.e. an employee of the **Estate** department | `employees` (+ `departments`) | See every room and who's in it, and every swap application. Can't act as a student. |
| **Normal User** | A student | `students` | Send swap applications, accept or reject ones sent to them, withdraw their own, see history. Can't open the warden pages. |

The role is decided on the server when you sign in: if your Google email belongs to an Estate
employee you're Admin, if it belongs to a student you're a Normal User, and anyone else is
refused. The role goes into a signed JWT and every API call is checked against it.

## Data model (from the course class diagram)

| Table | Purpose |
|---|---|
| `departments` | Departments; "Estate" is the one that runs the hostels |
| `employees` | Employees; `department` → `departments`. Estate employees are Admins |
| `students` | Students (Normal Users). `domain`, `specialisation`, `placement_id` are kept as plain nullable ids, since those tables belong to other ERP modules |
| `hostel` | One row per room: `name` (block), `floor`, `room_number`, `student_id` (unique, nullable = vacant) |
| `swap_application` | `applicant`, `recipient`, `applicant_message`, `status`, `recipient_message`, plus the two rooms and timestamps |

On **accept**, the two `hostel` rows exchange their `student_id` in one transaction, and any other
pending applications involving either student are cancelled, since their rooms have changed.

## Demo walkthrough

**1. Student dashboard.** Priti has a pending application from Suchi, with Suchi's message and a
box for an optional reply, plus Accept and Reject. Below that she can send her own application,
and "Past requests" shows earlier ones with both messages.

![Student dashboard](docs/screenshots/02-student-dashboard.png)

**2. Warden view (Admin).** Every room with its occupant, filterable by block, floor and occupied
or vacant, and every swap application with both messages. A student who opens this page or calls
`/api/warden/**` directly gets a 403.

![Warden view](docs/screenshots/04-warden-view.png)

## Running locally

You need Java 17+, Maven, Node 18+ and a MySQL 8 server.

### 1. Database

```bash
mysql -u root -p < db/create_tables.sql
mysql -u root -p < db/alter_tables.sql
mysql -u root -p < db/insert_data.sql
```

`db/drop_tables.sql` wipes everything if you want to start again (then run the three again).

### 2. Backend (terminal 1), http://localhost:8080

```bash
cd backend
DB_USERNAME=root DB_PASSWORD=yourpassword mvn spring-boot:run
```

The Google Client ID is already set in `application.properties` (override with `GOOGLE_CLIENT_ID`
if you make a new one). Hibernate doesn't create tables (`ddl-auto=none`); they come from the scripts.

### 3. Frontend (terminal 2), http://localhost:5173

```bash
cd frontend
npm install
npm run dev
```

`frontend/.env.development` already has the same Client ID, so there's nothing to copy.

### Google Cloud settings this relies on

In Google Cloud Console → APIs & Services → Credentials, the Web client must list
`http://localhost:5173` and `http://localhost` under *Authorized JavaScript origins*. If the
OAuth consent screen is in *Testing* mode, the three Gmail accounts below must be test users.

### Demo logins

| Role | Google account | Who they are in the app |
|---|---|---|
| Admin | `patwakhushi23@gmail.com` | Hostel Warden (Estate) |
| Normal User | `4407.khushi.stkabirnav@gmail.com` | Khushi, Block A 101 |
| Normal User | `swayampatwa8@gmail.com` | Nitya Shree, Block B 202 |

### Try it

1. Sign in as Khushi's Gmail, pick Nitya Shree, write a message, send.
2. Sign out, sign in as Nitya Shree's Gmail, type a reply, Accept. Khushi is now in B-202 and Nitya Shree in A-101.
3. Sign out, sign in with the warden Gmail and check the rooms table and the swap list.
4. Exception flows: sign in with a Gmail that isn't in the database (refused), open `/warden` as a
   student (403), accept the same request twice (409), send a request to yourself (400).

## Demo data

| Name | Roll number | Room |
|---|---|---|
| Khushi | MT2026043 | Block A, 101 |
| Priti | MT2026075 | Block A, 102 |
| Suchi | MT2026110 | Block B, 201 |
| Nitya Shree | MT2026120 | Block B, 202 |

Plus one warden, "Hostel Warden", in the Estate department.

## API

| Method | Path | Who | Description |
|---|---|---|---|
| POST | `/api/auth/google` | anyone | `{credential}` (Google ID token) → `{token, role, student or admin}` |
| GET | `/api/auth/me` | Student | Logged-in student with current room |
| GET | `/api/students` | Student | Other students with a room (who you can ask) |
| POST | `/api/swaps` | Student | `{recipientId, applicantMessage?}` → new PENDING application |
| GET | `/api/swaps/incoming?pendingOnly=true` | Student | Applications sent to me (shown on login) |
| GET | `/api/swaps/outgoing` | Student | Applications I sent |
| GET | `/api/swaps/history` | Student | My accepted / rejected / cancelled ones, newest first |
| POST | `/api/swaps/{id}/accept` | Student | `{recipientMessage?}`; recipient accepts: rooms swapped, other pending ones of both students cancelled |
| POST | `/api/swaps/{id}/reject` | Student | `{recipientMessage?}`; recipient rejects: nothing changes |
| POST | `/api/swaps/{id}/cancel` | Student | Applicant withdraws a pending application |
| GET | `/api/warden/me` | Admin | Logged-in warden |
| GET | `/api/warden/rooms` | Admin | Every room with its occupant (or empty) |
| GET | `/api/warden/swaps` | Admin | Every swap application, newest first |

Errors always come back as `{"error": "..."}` with a 4xx status (400 bad input, 401 not logged in,
403 wrong role, 404 not found, 409 conflict). A 500 only happens for a real bug.

## Tests

```bash
cd backend && mvn test
```

28 tests on an in-memory H2 database (Google's check is mocked), covering Google login for both
roles and unknown accounts, the swap and cascade, role checks and error handling.
