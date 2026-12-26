# FundFlow progress

## Phase 1: Setup (done)

- Spring Boot 4.2.1 project for Java 25 in `backend/`, using the Maven wrapper
- PostgreSQL 18 through `docker-compose.yml`; settings come from `.env`, which is not committed
- One test: starts the whole app against a temporary PostgreSQL (Testcontainers) and checks its health
- GitHub Actions workflow in `.github/workflows/ci.yml` (first run passed)

### Decisions

- The app uses port 8081 because 8080 was already taken on the development PC. Change it with `SERVER_PORT`.
- Flyway owns the database tables. Hibernate only validates them.
- Spring Security and the module packages are added when a phase first needs them.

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

## Phase 2: Funds, investors, commitments (done)

- First Flyway migration: `fund`, `investor` and `commitment` tables, with rules enforced by the database too
- APIs to create, list and view funds and investors, and to add and list a fund's commitments
- Validation and one JSON error format (400 invalid, 404 not found, 409 conflict) in `common/GlobalExceptionHandler.java`
- Swagger UI at http://localhost:8081/swagger-ui.html
- 17 tests in total, including two simultaneous identical requests

### Decisions

- One commitment per investor per fund.
- Fund names and investor emails are unique, ignoring upper and lower case.
- All amounts are in a single currency, so there is no currency field.
- There are no edit or delete APIs yet; the plan does not ask for them.
- No login yet: the APIs are open. The demo login is planned with the UI in Phase 6.

## Next: Phase 3, capital calls and ledger
