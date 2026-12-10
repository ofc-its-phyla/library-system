# API endpoints

Base path `/api`. JSON only, camelCase. Roles: A = ADMIN, L = LIBRARIAN, P = public, D = device (X-Device-Key).
Keep this file in sync with the controllers. Status column: planned / done.

| Method | Path | Role | Status |
|---|---|---|---|
| POST | /auth/login, /auth/refresh, /auth/logout | P | planned |
| GET | /auth/me | A L | planned |
| GET | /public/books, /public/books/{id}, /public/occupancy, /public/categories | P | planned |
| GET POST | /books · PUT /books/{id} | A L | planned |
| DELETE | /books/{id} | A | planned |
| POST | /books/import | A L | planned |
| POST | /books/{id}/copies · PUT /copies/{id} · PATCH /copies/{id}/status | A L | planned |
| GET POST PUT | /members, /members/{id} · GET /members/{id}/loans, /members/{id}/card | A L | planned |
| POST | /loans/issue, /loans/return, /loans/{id}/renew, /loans/{id}/lost | A L | planned |
| GET | /loans?status=&memberId= | A L | planned |
| GET | /fines · POST /fines/{id}/pay | A L | planned |
| POST | /fines/{id}/waive | A | planned |
| GET | /reports/summary, /reports/today | A L | planned |
| GET | /reports/occupancy, /reports/books, /reports/loans, /reports/{type}/export | A | planned |
| GET POST PUT | /users · POST /users/{id}/reset-password | A | planned |
| GET PUT | /settings | A | planned |
| GET POST PUT | /zones, /devices · POST /devices/{id}/rotate-key | A | planned |
| POST | /occupancy/reset | A | planned |
| GET | /audit-logs | A | planned |
| POST | /occupancy/door-events, /occupancy/zone-snapshots | D | planned |
| WS | /ws → /topic/occupancy | P | planned |
