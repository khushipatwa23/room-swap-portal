# Demo and viva guide

These are my notes for the individual demo. They follow the four points of Deliverable 3.

Before the demo:

- Load the database: `create_tables.sql`, `alter_tables.sql`, then `insert_data.sql`. Run `drop_tables.sql` first if you are reloading it.
- Start the backend with `mvn spring-boot:run` and the frontend with `npm run dev`.
- Keep three browser profiles (or one normal and two incognito windows) ready, one for each Google account.

| Account | Role | Lands on |
| --- | --- | --- |
| patwakhushi23@gmail.com | Admin (hostel warden, Estate department) | /warden |
| 4407.khushi.stkabirnav@gmail.com | Normal User (Khushi, Block A 101) | / |
| swayampatwa8@gmail.com | Normal User (Nitya Shree, Block B 202) | / |

## 1. Normal flow

1. Sign in as Khushi. The dashboard shows her room (Block A, 101).
2. Pick Nitya Shree from the list. You can filter by block or search by name or roll number. Add a message and send the request. It appears under "Requests I sent" as PENDING.
3. Sign in as Nitya Shree. The request is shown under incoming requests together with Khushi's message.
4. Type an optional reply and click Accept. Nitya Shree's room changes to Block A 101 straight away.
5. Back as Khushi, the dashboard (refreshed every 20 seconds) shows Block B 202. The request moves to the history, with both messages.
6. Sign in as the warden. The room list shows the new occupants, and the swap list shows the request as ACCEPTED.

To show the cascade, first have Khushi also send a request to Priti, before Nitya Shree accepts. After the accept, the request to Priti shows as CANCELLED in Khushi's history and in the warden's list.

## 2. Exception flow

Each of these returns a clear message with a 4xx status, never a 500.

| What to try | Result |
| --- | --- |
| Send a second request to the same student | 409 "You already have a pending request to this student" |
| Reply to someone who already sent you a request | 409, accept theirs instead |
| Accept a request that was already decided (two tabs) | 409 "Request is already ACCEPTED" |
| Accept after one of the rooms changed | 409, the request is cancelled |
| Message longer than 500 characters | 400, the field is named in the message |
| Student opens /warden or calls /api/warden/rooms | 403 "Only the warden can see this" |
| Warden calls a student endpoint | 403 "This part is for students" |
| Sign in with a Google account that is not in the database | 403 "isn't registered in the hostel portal" |
| No token or an expired token | 401, the app logs out |
| Malformed JSON, wrong type, wrong method, unknown URL | 400 / 405 / 404 |

You can also run `cd backend && mvn test`. That runs 28 tests, 11 of them for error handling.

## 3. Google OAuth with both roles

1. The login page shows Google's button. Google returns an ID token to the browser.
2. The browser posts it to `POST /api/auth/google`. `GoogleIdTokenVerifierImpl` checks the signature, the audience (our Client ID) and that the email is verified.
3. `AuthService` looks up the email. An employee in the Estate department gets ADMIN, a student gets USER, and anyone else gets 403.
4. `JwtUtil` issues our own token, valid for 2 hours, with the id and the role.
5. `AuthInterceptor` checks that token on every call. `/api/warden/**` needs ADMIN and everything else needs USER.
6. On the frontend, `RequireRole` in `App.jsx` sends each role to its own page.

Admin and Normal User use separate Gmail accounts. The role comes from the database, not from anything the browser sends.

## 4. Where to change what

| Change | Files |
| --- | --- |
| New column on a table | `db/create_tables.sql` (or a new ALTER in `alter_tables.sql`), the entity in `entity/`, the DTO in `dto/` if the client needs it, then the React page that shows it |
| New constraint or index | `db/alter_tables.sql` |
| New or changed sample data | `db/insert_data.sql` |
| New endpoint | a method in the controller (`controller/SwapController.java`, `WardenController.java` or `AuthController.java`), the logic in the matching service in `service/`, a query in `repository/` if needed, and a request or response record in `dto/` |
| New business rule for requests (e.g. a limit per student) | `service/SwapService.create` or `accept`; throw `ApiException` with the right status |
| New error type or message format | `exception/GlobalExceptionHandler.java` |
| New role or new protected area | `entity/Role.java`, `service/AuthService` (how the role is picked), `security/AuthInterceptor` (which paths need which role), `App.jsx` routes |
| Public endpoint (no login) | `security/WebConfig.java`, `excludePathPatterns` |
| Token lifetime or secret | `application.properties`: `app.jwt.expiration-minutes`, `JWT_SECRET` |
| Google Client ID | `application.properties` (`app.google.client-id`) and `frontend/.env.development` |
| Frontend API base URL, token header or 401 handling | `frontend/src/api.js` |
| Student screen | `frontend/src/pages/Dashboard.jsx` |
| Warden screen | `frontend/src/pages/WardenDashboard.jsx` |
| Login screen | `frontend/src/pages/Login.jsx` |
| Tests for the change | `backend/src/test/java/com/esd/roomswap/`, in the test class for that area |

For example, take "the warden must approve a swap before rooms move". You would:

- add an `APPROVED` status to `SwapStatus` and to `ck_swap_status` in `alter_tables.sql`;
- make `SwapService.accept` stop at a new "waiting for warden" state;
- add `POST /api/warden/swaps/{id}/approve` in `WardenController`, with the room exchange and the cascade moved into `AdminService`;
- add an Approve button on `WardenDashboard.jsx`;
- add tests in `SwapServiceTests` and `WardenAccessTests`.
