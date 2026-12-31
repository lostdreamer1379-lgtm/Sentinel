# Local Setup Guide

## Requirements

- JDK 21 and Maven.
- Node.js 22.12+ and npm (required by the current Vitest release).
- PostgreSQL 16, either locally or through Docker Compose.

## Start PostgreSQL

From the repository root, copy `.env.example` to `.env`, review its local-only values, then:

```powershell
docker compose up -d postgres
docker compose ps
```

Compose reads `.env`; a Java process does not automatically load it. Set backend variables in the current PowerShell session before running Java:

```powershell
$env:SENTINEL_DB_URL = "jdbc:postgresql://localhost:5432/sentinel"
$env:SENTINEL_DB_USERNAME = "sentinel"
$env:SENTINEL_DB_PASSWORD = "sentinel"
$env:SENTINEL_JWT_SECRET = "replace-with-a-random-secret-of-at-least-32-bytes"
$env:SENTINEL_CORS_ORIGINS = "http://localhost:5173"
```

Use a unique, securely generated secret outside local development; never commit it. The backend refuses to start with a JWT secret shorter than 32 UTF-8 bytes. Flyway applies the migrations at startup.

## Start backend and frontend

```powershell
mvn -pl sentinel-backend -am -DskipTests package
java -jar .\sentinel-backend\target\sentinel-backend.jar
```

In another terminal:

```powershell
Set-Location sentinel-frontend
npm install
npm run dev
```

Visit `http://localhost:5173/bootstrap-admin` to create the first administrator, then sign in. The frontend defaults to `http://localhost:8080`; set `VITE_API_BASE_URL` in `sentinel-frontend/.env.local` to override it.

## Shutdown

Stop the backend with Ctrl+C. Stop PostgreSQL with `docker compose down`; add `-v` only when intentionally deleting the local database volume.
