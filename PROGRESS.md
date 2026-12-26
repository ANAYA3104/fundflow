# FundFlow progress

## Phase 1: Setup (built locally, not yet pushed)

- Spring Boot 4.2.1 project for Java 25 in `backend/`, using the Maven wrapper
- PostgreSQL 18 through `docker-compose.yml`; settings come from `.env`, which is not committed
- One test: starts the whole app against a temporary PostgreSQL (Testcontainers) and checks its health
- GitHub Actions workflow in `.github/workflows/ci.yml` (has not run yet)

### Decisions

- The app uses port 8081 because 8080 was already taken on the development PC. Change it with `SERVER_PORT`.
- Flyway owns the database tables. Hibernate only validates them.
- Spring Security, Swagger UI and the module packages are added when a phase first needs them.

### Run it (PowerShell, from the project root)

```powershell
Copy-Item .env.example .env   # first time only; then edit the password
docker compose up -d
cd backend
.\mvnw.cmd spring-boot:run
```

Then open http://localhost:8081/actuator/health

### Run the tests (Docker Desktop must be running)

```powershell
cd backend
.\mvnw.cmd verify
```

## Next: Phase 2, funds, investors and commitments
