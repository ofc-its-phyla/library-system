CLAUDE.md — TVTI Library Management System

This file tells Claude Code (and any new teammate) everything needed to work on this project: what we're building, how the code is organized, the rules we follow, and how to run, test and ship it. Read it fully before making changes. The full design is in docs/TVTI Library Management System - Full Design.pdf.

1. Project overview

A web-based library management system for the Federal TVTI library (Addis Ababa) with three parts:

Library operations: catalog (books + physical copies), members, circulation (issue / return / renew / overdue), optional fines.
Live occupancy: anonymous counting of people inside, with free seats per area (zone) shown on an entrance TV and on phones.
Analytics: busiest hours, zone usage, popular books, overdue rate, PDF/CSV exports.

The system runs on one local server at TVTI on the school network. Camera video never leaves the building.

Problems we solve
Paper or spreadsheet book records mean nobody knows what exists or is available.
Borrowing is written in a notebook, so due dates are missed and books are lost.
Nobody knows how full the library is or which area has free seats.
There's no usage data for planning hours, seats or purchases.
Success criteria
Anyone sees which area has free seats in under 3 seconds.
A librarian issues or returns a book in under 30 seconds.
Every copy has a known status at all times.
Counting is fully anonymous: no image, face or video is ever stored.
2. Roles (version 1)
Role	Login	Who	Can do
ADMIN	Yes	Library head / IT	Everything: users, settings, zones, devices, full analytics, audit log, delete books, waive fines
LIBRARIAN	Yes	Library staff	Catalog, copies, members, issue/return/renew, fines (not waive), basic reports
Guest (public)	No	Anyone	Search catalog, see availability, see live occupancy
Trainees, trainers and staff are members (records), not users. They don't log in in v1.
Devices (camera service, ESP32) authenticate with an API key, not a user account (DEVICE authority).
Never rely on the UI to hide features. Every protected endpoint must check the role on the server.
Permission matrix (source of truth)
Action	ADMIN	LIBRARIAN	PUBLIC
Search catalog / availability	✓	✓	✓
View live occupancy	✓	✓	✓
Create / edit books and copies	✓	✓	
Mark copy LOST / DAMAGED	✓	✓	
Permanently delete book	✓		
Issue / return / renew	✓	✓	
Record fine payment	✓	✓	
Waive fine	✓		
Create / edit members	✓	✓	
Basic reports (today / this week)	✓	✓	
Full analytics + exports	✓		
Manage users	✓		
Settings, zones, devices, reset count	✓		
Audit log	✓		

If a change affects permissions, update this table and the @PreAuthorize annotations and the frontend route guards in the same PR.

3. Tech stack
Layer	Tech	Version
Frontend	React + Vite + TypeScript + Tailwind CSS	React 18, Vite 5, TypeScript 5, Tailwind 3 (tailwind.config.ts)
Routing / data	React Router, TanStack Query, Axios	React Router 7 (package "react-router"), TanStack Query 5, Axios 1
Forms	React Hook Form + Zod (+ @hookform/resolvers to connect them)	React Hook Form 7, Zod 4
Charts	Recharts	
Live updates (client)	@stomp/stompjs + sockjs-client	
Backend	Java + Spring Boot (webmvc starter, Jackson 3)	Spring Boot 4.1.x; compiled with release 21 (runs on Java 21+, developed on JDK 26)
Security	Spring Security + JWT (jjwt) + BCrypt	
Live updates (server)	Spring WebSocket (STOMP)	
Jobs	Spring @Scheduled	
Database	PostgreSQL + Spring Data JPA + Flyway (spring-boot-starter-flyway)	PostgreSQL 16 in prod; embedded PostgreSQL (io.zonky.test:embedded-postgres) in dev and tests
Mapping / boilerplate	MapStruct, Lombok	
API docs	springdoc-openapi (Swagger UI at /swagger-ui.html)	
PDF export	OpenPDF	
Counting service	Python + OpenCV + Ultralytics YOLOv8n + Shapely + requests	Python 3.11
Door sensor	ESP32 + IR beam pair, Arduino C++ (PlatformIO)	
Deployment	Docker Compose on a local Ubuntu server	
Tests	JUnit 5, Mockito, embedded PostgreSQL (zonky), Vitest, React Testing Library, pytest	

Don't add a new major dependency without a note in the PR explaining why.

4. Repository structure
library-system/
├── CLAUDE.md                  ← this file
├── README.md                  ← quick start for humans
├── docker-compose.yml         ← postgres + backend + frontend + counting
├── .env.example               ← copy to .env; never commit .env
├── docs/
│   ├── TVTI Library Management System - Full Design.pdf
│   ├── api.md                 ← endpoint list (keep in sync with controllers)
│   └── decisions/             ← short ADRs: 0001-use-postgres.md, ...
├── frontend/
│   ├── src/
│   │   ├── api/               ← axios client + one file per resource (books.ts, loans.ts...)
│   │   ├── components/        ← shared UI (Button, Card, Table, Modal, StatusBadge...)
│   │   ├── features/          ← one folder per module
│   │   │   ├── auth/
│   │   │   ├── catalog/
│   │   │   ├── members/
│   │   │   ├── circulation/
│   │   │   ├── occupancy/
│   │   │   ├── reports/
│   │   │   └── admin/         ← users, settings, zones, devices, audit
│   │   ├── pages/public/      ← Kiosk, PublicHome, BookSearch, BookDetails
│   │   ├── hooks/             ← useAuth, useOccupancySocket, ...
│   │   ├── lib/               ← formatters, constants, role helpers
│   │   ├── routes.tsx         ← all routes + role guards
│   │   └── main.tsx
│   └── tests/
├── backend/
│   └── src/main/java/et/tvti/library/
│       ├── LibraryApplication.java
│       ├── config/            ← SecurityConfig, WebSocketConfig, OpenApiConfig, CorsConfig
│       ├── security/          ← JwtService, JwtFilter, DeviceApiKeyFilter, CurrentUser
│       ├── common/            ← BaseEntity, ApiError, GlobalExceptionHandler, PageResponse
│       ├── user/              ← User entity, repo, service, controller, DTOs
│       ├── member/
│       ├── catalog/           ← Book, BookCopy, Author, Category
│       ├── circulation/       ← Loan, Fine, LoanService (issue/return/renew)
│       ├── occupancy/         ← Zone, Device, DoorEvent, ZoneSnapshot, OccupancyService, broadcaster
│       ├── report/            ← queries + export
│       ├── settings/          ← Setting entity + SettingsService (typed getters)
│       ├── audit/             ← AuditLog + AuditService
│       └── jobs/              ← OverdueJob, NightlyResetJob, HourlySummaryJob, DeviceHealthJob, CleanupJob
│   └── src/main/resources/
│       ├── application.yml
│       └── db/migration/      ← Flyway: V1__init.sql, V2__seed_settings.sql, ...
├── counting/
│   ├── main.py                ← loop: read frame → detect → count per zone → POST
│   ├── zones.py               ← loads zone polygons from the API
│   ├── detector.py            ← YOLO wrapper
│   ├── client.py              ← API client with device key + retry
│   ├── config.py              ← reads env vars
│   ├── requirements.txt
│   └── tests/
└── firmware/
    └── door-sensor/           ← PlatformIO project for ESP32
        ├── src/main.cpp
        └── include/secrets.h.example

Backend is organized by feature, not by layer. Each feature folder holds its Entity, Repository, Service, Controller, dto/ and mapper.

5. Running the project
Requirements

Development (Windows): JDK 21 or newer (we develop on JDK 26; code compiles with maven.compiler.release=21 so it runs on a Java 21 server), Node 20+, Python 3.11, PlatformIO (firmware only).
No Maven, Docker or PostgreSQL install is needed locally: the Maven wrapper (mvnw / mvnw.cmd) downloads Maven, and the dev profile starts embedded PostgreSQL (io.zonky.test:embedded-postgres) with data in backend/.pgdata (git-ignored).
Production server: Docker + Docker Compose, PostgreSQL 16 (prod profile, configured with DB_URL, DB_USER, DB_PASSWORD; no embedded database).

First time (PowerShell)
powershell
Copy-Item .env.example .env              # fill in values
cd backend; .\mvnw.cmd spring-boot:run   # dev profile: starts embedded PostgreSQL, runs Flyway + dev seed
cd frontend; npm install; npm run dev
cd counting; python -m venv .venv; .venv\Scripts\Activate.ps1; pip install -r requirements.txt
python main.py --fake                    # fake mode: random counts, no camera needed
URLs (dev)
Frontend: http://localhost:5173
Kiosk screen: http://localhost:5173/kiosk
API: http://localhost:8080/api
Swagger: http://localhost:8080/swagger-ui.html
WebSocket: ws://localhost:8080/ws → topic /topic/occupancy
Dev accounts (seeded in dev profile only)
admin@tvti.local / Admin123!
librarian@tvti.local / Librarian123!

These must never exist in production. The seeder only runs with spring.profiles.active=dev.

Full stack (production server only)
bash
docker compose up --build
Common commands
Task	Command
Backend run (dev)	cd backend; .\mvnw.cmd spring-boot:run
Backend tests	cd backend; .\mvnw.cmd test (embedded PostgreSQL, no Docker)
Backend format check	.\mvnw.cmd spotless:check (fix: spotless:apply)
Frontend tests	cd frontend && npm test
Frontend lint / types	npm run lint && npm run typecheck
Counting tests	cd counting && pytest
New migration	add backend/src/main/resources/db/migration/V<next>__<what>.sql
Flash ESP32	cd firmware/door-sensor && pio run -t upload

Before saying a task is done, run the tests and lint for every part you touched.

6. Environment variables (.env)
# Database
POSTGRES_DB=library
POSTGRES_USER=library
POSTGRES_PASSWORD=change-me

# Backend
SPRING_PROFILES_ACTIVE=dev
JWT_SECRET=at-least-32-random-characters
JWT_ACCESS_MINUTES=60
JWT_REFRESH_DAYS=7
CORS_ORIGINS=http://localhost:5173

# Counting service
API_BASE_URL=http://localhost:8080/api
DEVICE_API_KEY=generated-in-admin-devices-page
CAMERA_URL=rtsp://user:pass@192.168.1.50:554/stream1
SNAPSHOT_INTERVAL_SECONDS=5
DETECTION_CONFIDENCE=0.45

# Frontend (Vite)
VITE_API_URL=http://localhost:8080/api
VITE_WS_URL=http://localhost:8080/ws

Never commit .env, secrets.h, real camera URLs or real API keys. If you see one in a diff, stop and remove it.

7. Database

PostgreSQL. All schema changes go through Flyway migrations. Never edit an applied migration; add a new one. JPA ddl-auto is validate, never update or create.

Tables
Table	Purpose	Key columns
users	Staff who log in	email UNIQUE, password_hash, role (ADMIN/LIBRARIAN), is_active, failed_login_attempts, locked_until (login lockout), last_login_at
members	Borrowers	member_code UNIQUE, full_name, member_type (TRAINEE/TRAINER/STAFF), department, phone, status (ACTIVE/SUSPENDED), max_loans, valid_until
categories	Subjects	name UNIQUE, parent_id
authors		name
books	One title	isbn UNIQUE NULL, title, publisher, publish_year, language, category_id, shelf_location, cover_url
book_authors	Many-to-many	(book_id, author_id) PK
book_copies	Physical copy	book_id, barcode UNIQUE, status, condition, price_etb
loans	One borrowing	copy_id, member_id, issued_by, issued_at, due_at, returned_at NULL, received_by, renew_count, status
reservations	v2 only	book_id, member_id, status, expires_at
fines	Late/lost/damaged	loan_id, member_id, reason, amount_etb, status (UNPAID/PAID/WAIVED), handled_by, paid_at
zones	Library areas	name, seat_capacity, camera_id, polygon JSONB, display_order, is_active
devices	Camera / door sensor	name, type (CAMERA/DOOR_SENSOR), api_key_hash, stream_url (encrypted), last_seen_at, is_active
door_events	One person in/out	device_id, direction (IN/OUT), occurred_at
zone_snapshots	Camera count per zone	zone_id, people_count, captured_at (kept 90 days)
occupancy_hourly	Analytics summary	hour_start, zone_id NULL (= whole library), avg_count, peak_count, entries, exits
settings	Key-value config	key PK, value, updated_by
audit_logs	Action history	user_id NULL, action, entity, entity_id, details JSONB, created_at
Database rules
Every table: id BIGSERIAL PRIMARY KEY (except join/key tables), created_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_at where rows change.
Store all times as TIMESTAMPTZ in UTC. Convert to Africa/Addis_Ababa (UTC+3) only in the UI and reports.
Money is NUMERIC(10,2) in ETB. Never use float/double for money.
Enums are stored as VARCHAR with a CHECK constraint, mapped with @Enumerated(EnumType.STRING).
Add indexes for: books(title) (trigram for search), book_copies(barcode), loans(member_id, status), loans(due_at) WHERE returned_at IS NULL, door_events(occurred_at), zone_snapshots(zone_id, captured_at).
Soft delete users and members (is_active / status). Only books can be hard-deleted, only by ADMIN, and only if no loan history exists. Otherwise mark copies REMOVED.
At most one open loan per copy: enforce with a partial unique index UNIQUE (copy_id) WHERE returned_at IS NULL.
Settings keys (seeded in V2__seed_settings.sql)
Key	Default	Meaning
library_capacity	50	Total seats
open_time / close_time	08:00 / 17:30	Local time; reset job runs at close
loan_days_trainee	7	
loan_days_trainer	14	
loan_days_staff	14	
max_loans_trainee	3	
max_loans_trainer	5	
max_loans_staff	5	Added in V3__add_staff_loan_limit.sql
max_renewals	2	
fines_enabled	false	Fines module off until TVTI confirms
fine_per_day_etb	2.00	
zone_mismatch_alert_percent	20	Camera vs door difference that triggers an alert

These defaults are placeholders until the library confirms real values. Read settings through SettingsService typed getters. Never hard-code these numbers.

8. Business rules (must be enforced in the service layer)
Issue a loan (LoanService.issue)
Member exists and status = ACTIVE and valid_until >= today.
Member's open loans < their max_loans.
Member has no unpaid fines if fines_enabled (configurable block).
Copy exists and status = AVAILABLE.
Create loan: due_at = now + loan_days_<member_type>, set to the end of day local time.
Set copy status = BORROWED.
Write LOAN_ISSUED audit log. All of this happens in one transaction. If any check fails, return a clear error code (see section 10).
Return (LoanService.returnCopy)
Find the open loan by copy barcode. If there's none, error NO_OPEN_LOAN.
Set returned_at, received_by, status = RETURNED.
If late and fines are enabled, create a LATE fine = late days × fine_per_day_etb. Late days count calendar days after due_at.
Copy goes back to AVAILABLE, or DAMAGED if the librarian ticks "damaged" (with an optional DAMAGED fine).
Audit log LOAN_RETURNED.
Renew

Only when the loan is ACTIVE (not overdue), renew_count < max_renewals and the member is active. New due_at = current due_at + loan days.

Overdue (nightly job, 00:05 local)

ACTIVE loans with due_at < now become OVERDUE. The job is idempotent, so running it twice changes nothing.

Lost book

Loan status = LOST, copy status = LOST, optional LOST fine = price_etb.

Fines

LIBRARIAN can mark PAID. Only ADMIN can WAIVE, and a reason is required (stored in the audit details).

9. Occupancy and zone counting
Sources
Door sensor (ESP32, two IR beams): gives the total inside. Beam A then B = IN, B then A = OUT. It sends POST /api/occupancy/door-events {"direction":"IN"} with header X-Device-Key.
Camera (Python service): gives people per zone. Every SNAPSHOT_INTERVAL_SECONDS it sends POST /api/occupancy/zone-snapshots {"counts":{"1":12,"2":4}}.
Counting rules
inside_total = today's IN − OUT since the last reset, never below 0 (clamp, and log the clamp).
free_in_zone = seat_capacity − smoothed_count, clamped at 0. When it's 0, the status is FULL.
Smooth camera counts with the average of the last 3 snapshots per zone.
Status colour per zone: under 70% full = FREE (green), 70–90% = FILLING (yellow), over 90% = FULL (red). Thresholds are constants in OccupancyService.
If the camera sum and door total differ by more than zone_mismatch_alert_percent for 10 minutes, create an admin alert.
If a device hasn't sent anything for over 2 minutes during opening hours, mark it offline. The public screen then shows "Last updated X min ago" instead of pretending the number is live.
The reset job sets the total to 0 at close_time.
Live push

After every change, OccupancyBroadcaster sends to /topic/occupancy:

json
{
  "insideTotal": 34,
  "capacity": 50,
  "freeTotal": 16,
  "updatedAt": "2026-12-10T08:15:03Z",
  "zones": [
    {"id": 1, "name": "Reading Area", "seats": 20, "people": 8, "free": 12, "status": "FREE"},
    {"id": 2, "name": "Computer Section", "seats": 10, "people": 8, "free": 2, "status": "FILLING"},
    {"id": 3, "name": "Group Study Room", "seats": 8, "people": 8, "free": 0, "status": "FULL"}
  ],
  "stale": false
}

GET /api/public/occupancy returns the same shape, so a page that just loaded can render before the socket connects. Throttle broadcasts to at most 1 per second.

Privacy rules (non-negotiable)
The counting service never writes frames to disk, never saves video, never sends images over the network, and never runs face detection or recognition.
Only YOLO class 0 (person) is used. Only the box's centre point is kept, and only in memory.
Logs must not contain images or base64 frames.
The only exception is the zone-drawing tool, which shows the Admin one live still in the browser. It is not stored on the server.
If a requested feature would break these rules, stop and flag it. Don't implement it.
Counting service structure (counting/)
python
# main.py (shape of the loop)
zones = load_zones(api)                        # polygons from GET /api/zones (device key)
model = Detector("yolov8n.pt", conf=CONF)
while True:
    frame = camera.read()                      # in memory only
    points = model.person_centres(frame)       # list[(x, y)]
    counts = count_per_zone(points, zones)     # uses shapely Polygon.contains
    api.post_snapshot(counts)                  # retries with backoff, never crashes the loop
    del frame
    refresh_zones_every(60)
    sleep(INTERVAL)
--fake mode generates random but realistic counts for frontend work without a camera.
count_per_zone must be a pure function with unit tests.
On camera disconnect, retry every 10 s and keep the process alive.
Firmware (firmware/door-sensor/)
Debounce each beam (50 ms). A crossing is valid only if both beams break within 800 ms in order.
Queue events in memory if Wi-Fi is down (max 200) and send them when it comes back.
Wi-Fi credentials and device key live in include/secrets.h, which is git-ignored.
GET /health on the device returns uptime and queue size for debugging.
10. API conventions
Base path /api. JSON only. Field names in camelCase.
Public endpoints live under /api/public/** and are read-only.
Device endpoints are /api/occupancy/door-events, /api/occupancy/zone-snapshots and GET /api/zones with the device key.
Pagination: ?page=0&size=20&sort=title,asc returns { "content": [...], "page": 0, "size": 20, "totalElements": 312, "totalPages": 16 }.
Controllers take and return DTOs only, never JPA entities.
Validate input with Jakarta Validation (@Valid, @NotBlank, @Size...).
Error format (from GlobalExceptionHandler)
json
{ "status": 409, "code": "COPY_NOT_AVAILABLE", "message": "This copy is already borrowed.", "path": "/api/loans/issue", "timestamp": "..." }

Error codes (use these exact strings so the frontend can show friendly messages): VALIDATION_FAILED, NOT_FOUND, UNAUTHORIZED, FORBIDDEN, MEMBER_INACTIVE, MEMBER_EXPIRED, LOAN_LIMIT_REACHED, UNPAID_FINES, COPY_NOT_AVAILABLE, NO_OPEN_LOAN, RENEW_LIMIT_REACHED, LOAN_OVERDUE, BOOK_HAS_HISTORY, DUPLICATE_BARCODE, DUPLICATE_ISBN, DEVICE_UNKNOWN, ACCOUNT_LOCKED (HTTP 423, login after 5 failed attempts within the 15-minute lock).

Endpoints
Method	Path	Role
POST	/auth/login, /auth/refresh, /auth/logout	public / any
GET	/auth/me	ADMIN, LIBRARIAN
GET	/public/books, /public/books/{id}, /public/occupancy, /public/categories	public
GET POST	/books, GET /books/{id} · PUT /books/{id}	ADMIN, LIBRARIAN
DELETE	/books/{id}	ADMIN
POST	/books/import (CSV)	ADMIN, LIBRARIAN
POST	/books/{id}/copies · PUT /copies/{id} · PATCH /copies/{id}/status	ADMIN, LIBRARIAN
GET POST PUT	/members, /members/{id} · GET /members/{id}/loans, /members/{id}/card	ADMIN, LIBRARIAN
POST	/loans/issue, /loans/return, /loans/{id}/renew, /loans/{id}/lost	ADMIN, LIBRARIAN
GET	/loans?status=&memberId=	ADMIN, LIBRARIAN
GET	/fines · POST /fines/{id}/pay	ADMIN, LIBRARIAN
POST	/fines/{id}/waive	ADMIN
GET	/reports/summary, /reports/today	ADMIN, LIBRARIAN
GET	/reports/occupancy, /reports/books, /reports/loans, /reports/{type}/export?format=pdf|csv	ADMIN
GET POST PUT	/users · POST /users/{id}/reset-password	ADMIN
GET PUT	/settings	ADMIN
GET POST PUT	/zones, /devices · POST /devices/{id}/rotate-key	ADMIN
POST	/occupancy/reset	ADMIN
GET	/audit-logs	ADMIN
POST	/occupancy/door-events, /occupancy/zone-snapshots	DEVICE
WS	/ws → subscribe /topic/occupancy	public

When you add or change an endpoint, update docs/api.md in the same change.

11. Security rules
Passwords are hashed with BCrypt (strength 12) and never logged or returned. Minimum length 8.
Lock the account for 15 minutes after 5 failed logins.
JWT access token lasts 60 min. The refresh token (7 days) goes in an httpOnly, Secure, SameSite=Strict cookie. Store the access token in memory, not in localStorage.
TODO (v2): logout only clears the refresh cookie, so a copied refresh token stays valid until it expires. Add a refresh_tokens table (token id, user_id, expires_at, revoked_at) so logout, password reset and disabling a user revoke refresh tokens server-side.
Every non-public controller method has @PreAuthorize. Add a test that LIBRARIAN gets 403 on each ADMIN-only endpoint.
Device API keys are random 32 bytes, shown once on creation, and stored as SHA-256 hashes. Admin can rotate or revoke them.
CORS only allows CORS_ORIGINS.
Never build SQL with string concatenation. Use JPA, Specifications or named parameters.
Uploaded CSVs are limited to 5 MB. Validate every row and return a per-row error report. Never execute their content.
The audit log is insert-only: no update or delete endpoint exists.
Don't log tokens, passwords, API keys, phone numbers or full request bodies of auth endpoints.
12. Backend coding standards (Java / Spring)
Constructor injection only (@RequiredArgsConstructor), never @Autowired on fields.
Layering: Controller → Service → Repository. Controllers have no business logic. Repositories have no business logic.
Use @Transactional on service methods that write. Use @Transactional(readOnly = true) on reads.
DTOs are Java records. Map entities with MapStruct.
Throw BusinessException(ErrorCode.X), NotFoundException and similar. Never return null from a service to signal an error.
Inject a Clock instead of calling LocalDateTime.now() / Instant.now() directly, so tests can control time.
Naming: BookController, BookService, BookRepository, BookResponse, CreateBookRequest.
Log with SLF4J (@Slf4j). Use INFO for business events, WARN for recoverable problems, ERROR for failures. No System.out.
Format with Spotless (Google Java Format). Run ./mvnw spotless:apply before committing.
13. Frontend coding standards (React / TypeScript)
TypeScript strict: true. No any without a comment saying why.
Function components and hooks only. One component per file, PascalCase file names.
Server state goes through TanStack Query. Use local useState for UI state only. Don't add Redux.
All HTTP goes through src/api/client.ts, which attaches the token, handles 401 → refresh → retry, and maps error code to friendly text.
Validate forms with React Hook Form + Zod. Schemas live next to the form.
Route guards: <RequireRole roles={['ADMIN']}>. Hide menu items the user can't use, but the server is still the real check.
Every page handles loading, empty and error states.
Format dates with Intl.DateTimeFormat('en-GB', { timeZone: 'Africa/Addis_Ababa' }) and money as ETB 1,250.00.
User-facing text lives in src/lib/strings.ts, ready for an Amharic version later. Don't scatter strings in components.
Design system
Token	Value	Use
primary	#0F4C5C deep teal	Sidebar, primary buttons, headings
accent	#E09F3E amber	Active menu item, highlights
free	#2E9E5B	Zone FREE, available
filling	#E0A800	Zone FILLING, due soon
full	#C8423B	Zone FULL, overdue, errors
surface	#FFFFFF / panel #EEF4F5	Backgrounds
Font	Inter	Noto Sans Ethiopic later for Amharic
Radius	8px	Cards, buttons, inputs
Define these as Tailwind theme colours in tailwind.config.ts and use the names, not raw hex.
Colour is always paired with a word (FREE / FULL / OVERDUE) for colour-blind users. Text contrast must be at least 4.5:1.
Use flat cards with light borders and no heavy shadows or gradients.
Screens
Route	Who	Notes
/kiosk	public	Entrance TV, full screen, readable from 3–4 m: big total, one colour card per zone, last update time, QR code to /. No navigation. Auto-reconnects the socket.
/	public	Phone home: free space per zone + book search bar
/books, /books/:id	public	Search results with Available / All out badge, shelf location
/login	—	
/app	ADMIN, LIBRARIAN	Dashboard: stat cards (inside now, loans today, overdue, books out), today's occupancy chart, overdue list, quick actions
/app/circulation	ADMIN, LIBRARIAN	Issue tab (scan member → scan books → confirm) and Return tab (one scan box). Autofocus the scan input. Enter confirms.
/app/catalog	ADMIN, LIBRARIAN	Books table + filters, add/edit form, copies tab, CSV import
/app/members	ADMIN, LIBRARIAN	Table, profile with loans and fines, print QR card
/app/occupancy	ADMIN, LIBRARIAN	Live zone view, today's chart, device status
/app/reports	ADMIN (full), LIBRARIAN (basic)	
/app/admin/users, /settings, /zones, /devices, /audit	ADMIN	Zones page: draw polygons on a live camera still

Barcode scanners act like keyboards: the scan input must accept fast typing followed by Enter. Don't debounce it.

14. Python standards (counting service)
Python 3.11, type hints everywhere, formatted with ruff format, linted with ruff check.
Read config only from environment variables (config.py). No hard-coded URLs or keys.
The main loop must never crash: catch, log and retry. Use exponential backoff for API calls (max 30 s).
Keep detection, zone counting and the API client in separate modules so each can be tested alone.
Target at least 2 FPS of detection on the server CPU with yolov8n. Snapshots are sent every 5 s regardless.
15. Testing
Part	What must be tested
LoanService	Every rule in section 8: limits, inactive/expired member, unavailable copy, overdue, renew limit, fine calculation, transaction rollback
Security	Each ADMIN-only endpoint returns 403 for LIBRARIAN and 401 for anonymous users; device endpoints reject wrong keys
OccupancyService	Clamp at 0, free-seat math, status thresholds, smoothing, stale detection, reset
Jobs	Overdue job is idempotent; reset job only runs at close time (inject Clock)
Repositories	Run against real PostgreSQL with embedded PostgreSQL (io.zonky.test:embedded-postgres), not H2. No Docker needed.
Frontend	Circulation flow, kiosk renders socket payloads, role guards hide admin routes
Counting	count_per_zone with points on edges, inside and outside, and overlapping zones; client retry
Name tests after behaviour: issue_fails_when_member_has_reached_loan_limit().
A bug fix comes with a test that failed before the fix.
Don't mark work done while any test is failing.
16. Seed data (dev profile)

DevDataSeeder creates: 2 users (above), 12 categories, around 300 books and 600 copies, 200 members across departments, 3 months of loans (some overdue, some returned late), 4 zones (Reading Area 20, Computer Section 10, Group Study Room 8, Quiet Corner 6) and 4 weeks of door events and hourly summaries with realistic peaks (10:00–12:00 and 14:00–16:00). Use a fixed random seed so everyone gets the same data.

17. Git workflow
main is always deployable. Work happens on branches: feat/circulation-renew, fix/kiosk-reconnect, chore/upgrade-spring.
Commits follow Conventional Commits: feat(circulation): add renew endpoint, fix(occupancy): clamp count at zero.
PRs are small (one feature or fix). The description says what, why and how it was tested, with a screenshot for UI changes.
At least one teammate reviews before merging. CI (tests + lint for each touched part) must pass.
Never force-push to main. Never commit secrets, .env, model weights (*.pt) or node_modules.
18. Build phases
Phase	Scope	Done when
0. Setup	Repo, Docker, schema V1, API contract, Figma screens	Team agrees on schema + endpoints
1. Core	Auth + roles, catalog, members, CSV import	Admin and Librarian manage books and members
2. Circulation	Issue, return, renew, overdue job, fines (behind the setting)	Full borrow cycle with a barcode scanner
3. Occupancy	ESP32 counter, camera zone service, WebSocket, kiosk	TV shows live free seats per zone
4. Analytics	Hourly summaries, reports, exports	Weekly report exports to PDF
5. Launch	Real-library test, fixes, librarian training, backups	One full week without paper

Out of scope for v1 (don't build unless asked): member login, reservations UI, SMS/Telegram reminders, chair-level detection, internet-facing deployment, Amharic UI, mobile app, recommendations.

19. Deployment (TVTI local server)
Ubuntu server on the school LAN runs docker compose up -d with SPRING_PROFILES_ACTIVE=prod.
Nginx in front serves the React build and proxies /api and /ws over HTTPS (internal certificate).
The kiosk (Raspberry Pi or old PC) boots Chromium in kiosk mode to https://<server>/kiosk.
A nightly pg_dump goes to a second disk with 30 days kept. Test a restore once a month.
Upgrades: pull, docker compose build, docker compose up -d. Flyway migrates automatically on start.
TODO (before Phase 5 launch): exclude io.zonky.test:embedded-postgres (and its binaries) from the prod jar with a Maven profile. It is included today but only started in the dev profile and tests.
20. Instructions for Claude
Read before writing. Check the feature folder, its tests and this file before changing code.
Follow the structure above. New code goes in the matching feature folder. Don't create new top-level folders without asking.
Small, complete changes. Each change includes code, migration (if any), tests and doc updates (docs/api.md, this file if a rule changed).
Ask before: adding a major dependency, changing the database schema in a way that drops data, changing roles or permissions, or anything touching camera privacy.
Never: store or transmit camera images, weaken security checks, use ddl-auto=update, edit an applied Flyway migration, hard-code settings values, or commit secrets.
Business rules live in services, not controllers or React components.
Time always comes from an injected Clock (Java) or is passed in (Python), so tests stay deterministic.
When unsure which of two valid approaches the team wants, pick the simpler one, say which you picked in the summary, and keep it easy to change.
Finish by running the tests and linters for every part you touched, and report the results honestly, including failures.
21. Open questions (update when answered)
[ ] Team size and deadline
[ ] Where the existing camera is mounted; can it see every area?
[ ] Real zone names and seat counts
[ ] Does TVTI charge fines? (fines_enabled stays false until confirmed)
[ ] Real loan days and limits per member type
[ ] Is there an existing book list to import (Excel/CSV)?
[ ] Which machine runs the server and the counting service (CPU/GPU)?
[ ] Who approves the project at TVTI?