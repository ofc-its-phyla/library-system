# TVTI Library Management System

Library operations, live anonymous occupancy and analytics for the Federal TVTI library.
Read `CLAUDE.md` for the rules and `docs/` for the full design.

## Requirements (development, Windows)

- JDK 21 or newer (developed on JDK 26; code is compiled with `--release 21`)
- Node 20+
- Python 3.11 (counting service only)

You do **not** need Maven, Docker or PostgreSQL installed: the Maven wrapper downloads
Maven, and the backend starts an embedded PostgreSQL in the `dev` profile.

## Quick start (PowerShell)

```powershell
Copy-Item .env.example .env          # fill in values

cd backend
.\mvnw.cmd spring-boot:run           # dev profile: embedded PostgreSQL in backend\.pgdata, Flyway, dev seed

cd ..\frontend
npm install
npm run dev                          # http://localhost:5173
```

Backend tests: `cd backend; .\mvnw.cmd test` (they use embedded PostgreSQL, not H2).

## URLs (dev)

- Frontend: http://localhost:5173 · Kiosk: http://localhost:5173/kiosk
- API: http://localhost:8080/api · Swagger: http://localhost:8080/swagger-ui.html

Dev accounts (dev profile only): `admin@tvti.local` / `Admin123!`, `librarian@tvti.local` / `Librarian123!`.

## Production

On the TVTI Ubuntu server: `docker compose up -d` with `SPRING_PROFILES_ACTIVE=prod` and
`DB_URL`, `DB_USER`, `DB_PASSWORD` pointing at PostgreSQL 16. No embedded database in prod.
