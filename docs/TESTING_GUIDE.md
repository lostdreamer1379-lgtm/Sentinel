# Testing Guide

## Frontend

From `sentinel-frontend`:

```powershell
npm test -- --run
npm run lint
npm run build
```

`npm run build` includes the TypeScript project build before Vite bundles the application.

## Backend

Use JDK 21, which matches the Maven release target and avoids Byte Buddy's experimental compatibility mode. In the available Java 25 environment, the complete suite passed with:

```powershell
mvn -pl sentinel-backend -am -Dnet.bytebuddy.experimental=true test
```

The backend integration and migration paths require PostgreSQL. Docker Compose can provide it with `docker compose up -d postgres`. Do not treat compilation or mock-based tests as proof that migration SQL or analytics queries execute correctly against PostgreSQL.

## Current environment evidence

The available environment used Java 25; the complete Maven test run passed 121 core and 19 backend tests with Byte Buddy experimental compatibility enabled. Frontend tests/build/lint passed. Flyway V1–V5 and Hibernate schema validation passed against local PostgreSQL, but authenticated analytics and full browser/API integration checks were not run.
