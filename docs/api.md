# API endpoints

Base path `/api`. JSON only, camelCase. Roles: A = ADMIN, L = LIBRARIAN, P = public, D = device (X-Device-Key).
Keep this file in sync with the controllers. Status column: planned / done.

| Method | Path | Role | Status |
|---|---|---|---|
| POST | /auth/login, /auth/refresh, /auth/logout | P | done |
| GET | /auth/me | A L | done |
| GET | /public/books, /public/books/{id}, /public/categories | P | done |
| GET | /public/occupancy | P | planned |
| GET POST | /books, GET /books/{id} · PUT /books/{id} | A L | done |
| DELETE | /books/{id} | A | done |
| POST | /books/import | A L | done |
| POST | /books/{id}/copies · PUT /copies/{id} · PATCH /copies/{id}/status | A L | done |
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

## Auth details

- `POST /auth/login` body `{"email","password"}` returns `{accessToken, tokenType: "Bearer", expiresIn (seconds), user}`
  and sets the `refresh_token` cookie (httpOnly, Secure, SameSite=Strict, path `/api/auth`, 7 days).
- `POST /auth/refresh` reads the cookie and returns the same shape with a new access token and a new cookie.
- `POST /auth/logout` returns 204 and clears the cookie.
- Send the access token as `Authorization: Bearer <token>`.
- Wrong email and wrong password give the same `401 UNAUTHORIZED` message.
- After 5 failed logins the account is locked for 15 minutes: login returns `423 ACCOUNT_LOCKED`
  (even with the right password) until the lock ends.
- `/auth/refresh` returns `401 UNAUTHORIZED` for a disabled or locked user.

## Catalog details

**Search** (`GET /books` staff, `GET /public/books` guests), all optional and combined with AND:

| Param | Meaning |
|---|---|
| `q` | Part of the title, subtitle or an author name (case-insensitive), or an exact ISBN (hyphens ignored) |
| `categoryId` | Only this category |
| `available=true` | Only books with at least one AVAILABLE copy |
| `page`, `size` (max 100), `sort` | e.g. `sort=title,asc`, `sort=publishYear,desc`. Unknown sort field: 400 VALIDATION_FAILED |

Rows include `totalCopies` (all except REMOVED) and `availableCopies`. Public responses never include
barcodes, prices or copy ids. `GET /books/{id}` (staff) includes the copies.

**Book body** (`POST /books`, `PUT /books/{id}`): `title` (required), `isbn` (10 or 13 digits, hyphens
allowed, stored without them; duplicate: 409 DUPLICATE_ISBN), `subtitle`, `publisher`, `publishYear`,
`edition`, `language`, `categoryId`, `shelfLocation`, `description`, `coverUrl` (http/https only),
`authors` (list of names; unknown names are created).

**Delete** (`DELETE /books/{id}`, ADMIN): 409 BOOK_HAS_HISTORY if any copy was ever lent; mark copies
REMOVED instead. Copies are deleted with the book. Writes a BOOK_DELETED audit log.

**Copies**: `POST /books/{id}/copies` and `PUT /copies/{id}` take `{barcode, condition (NEW|GOOD|WORN),
acquiredOn, priceEtb}`; duplicate barcode: 409 DUPLICATE_BARCODE. `PATCH /copies/{id}/status` takes
`{status, reason}` with status AVAILABLE, LOST, DAMAGED or REMOVED (BORROWED/RESERVED: 400; a copy on
loan: 409 COPY_NOT_AVAILABLE). Writes a COPY_STATUS_CHANGED audit log.

**CSV import** (`POST /books/import`, multipart field `file`, UTF-8, max 5 MB). Header row required,
columns in any order: `title` (required), `subtitle`, `isbn`, `authors` (`;`-separated), `category`
(must exist), `publisher`, `publish_year`, `edition`, `language`, `shelf_location`, `barcodes`
(`;`-separated, one copy each). Good rows are saved, bad rows are skipped and reported:

```json
{ "totalRows": 3, "imported": 1, "failed": 2,
  "errors": [ { "row": 3, "message": "Unknown category \"Astrology\"." } ] }
```

Row numbers count the header as row 1, like a spreadsheet.
