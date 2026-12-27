# FundFlow

A fund administration demo for Indian private equity funds (AIFs). Investors promise money to a fund, the fund calls it in parts,
payments are matched with bank statements, and profits are paid out through a waterfall. Every money event
is recorded in a double-entry ledger.

Amounts are in rupees, shown in lakh and crore with Indian commas (₹1,50,00,000). All funds, investors and
amounts are made up.

![Fund overview](docs/images/overview.png)

## What it does

- **Capital calls:** splits each call between investors by commitment, to the paisa
- **Bank reconciliation:** reads a CSV bank statement, records the payments it is sure about and asks a person about the rest
- **Waterfall:** return of capital, 8% preferred return, GP catch-up, then an 80/20 split, with every step explained
- **Ledger:** balanced journal entries that the database refuses to change or delete
- **Long lists:** search, sorting and pages for funds and investors
- **Safe repeats:** clicking twice or uploading the same file twice never pays twice

## Run it

You need [Docker Desktop](https://www.docker.com/products/docker-desktop/) and Git.

```powershell
git clone https://github.com/ANAYA3104/fundflow.git
cd fundflow
docker compose up --build
```

The first start downloads Java, Node and PostgreSQL images, so it takes several minutes. When it is
ready, open http://localhost:3000 and log in:

| Username | Password |
|---|---|
| `demo` | `fundflow-demo` |

These are public demo values, and the app is only reachable from your own computer. To use your own, copy
`.env.example` to `.env` and change them before the first start.

- Follow [DEMO.md](DEMO.md) for a 3-minute walkthrough.
- The API documentation is at http://localhost:3000/swagger-ui/index.html. Log in to the app first, in the same browser.
- Stop with `Ctrl+C`. To delete the data and start fresh: `docker compose down -v`.
- Is port 3000 in use? Run `$env:WEB_PORT=3100` first, then open port 3100 instead.

## Screenshots

| Bank reconciliation | Waterfall |
|---|---|
| ![Reconciliation](docs/images/reconciliation.png) | ![Waterfall](docs/images/waterfall.png) |

| Ledger | Funds |
|---|---|
| ![Ledger](docs/images/ledger.png) | ![Funds](docs/images/funds.png) |

## Architecture

One React app, one Spring Boot app and one database. The backend is a single program, divided into packages.

```mermaid
flowchart LR
    browser[Browser<br/>React app] --> nginx[nginx<br/>serves the app, forwards /api]
    nginx --> security

    subgraph backend[Spring Boot]
        security[security<br/>login, CSRF]
        security --> fund[fund]
        security --> capitalcall[capitalcall]
        security --> reconciliation[reconciliation]
        security --> waterfall[waterfall]
        security --> ledger[ledger]
        reconciliation -->|records payments| capitalcall
        waterfall -->|reads payments| capitalcall
        capitalcall -->|posts entries| ledger
        waterfall -->|posts entries| ledger
    end

    backend --> db[(PostgreSQL)]
```

| Part | Technology |
|---|---|
| Backend | Java 25, Spring Boot 4, Spring Data JPA, Spring Security, Flyway, Maven |
| Frontend | React 19, Vite, plain CSS |
| Database | PostgreSQL 18 |
| Tests | JUnit, Testcontainers, Vitest |
| Delivery | Docker Compose, GitHub Actions |

## Database

```mermaid
erDiagram
    FUND ||--o{ COMMITMENT : receives
    INVESTOR ||--o{ COMMITMENT : promises
    FUND ||--o{ CAPITAL_CALL : issues
    CAPITAL_CALL ||--|{ CAPITAL_CALL_ITEM : "is split into"
    COMMITMENT ||--o{ CAPITAL_CALL_ITEM : "is called by"
    CAPITAL_CALL_ITEM ||--o{ PAYMENT : "is paid by"
    FUND ||--o{ DISTRIBUTION : pays
    DISTRIBUTION ||--|{ DISTRIBUTION_ITEM : "is split into"
    INVESTOR ||--o{ DISTRIBUTION_ITEM : receives
    FUND ||--o{ JOURNAL_ENTRY : records
    JOURNAL_ENTRY ||--|{ JOURNAL_LINE : contains
    INVESTOR |o--o{ JOURNAL_LINE : "is named on"
    JOURNAL_ENTRY |o--o| JOURNAL_ENTRY : reverses
    FUND ||--o{ BANK_STATEMENT : uploads
    BANK_STATEMENT ||--|{ BANK_TRANSACTION : contains
    BANK_TRANSACTION |o--o| PAYMENT : creates

    COMMITMENT { numeric amount }
    CAPITAL_CALL { date call_date
        date due_date
        numeric total_amount
        varchar idempotency_key UK }
    CAPITAL_CALL_ITEM { varchar reference UK
        numeric amount
        numeric paid_amount }
    PAYMENT { numeric amount
        date payment_date
        date reversed_on
        varchar idempotency_key UK }
    JOURNAL_ENTRY { date entry_date
        varchar description
        varchar idempotency_key UK }
    JOURNAL_LINE { varchar account
        numeric debit
        numeric credit }
    DISTRIBUTION_ITEM { numeric return_of_capital
        numeric preferred_return
        numeric catch_up
        numeric investor_split
        numeric gp_split }
    BANK_TRANSACTION { varchar bank_txn_id
        varchar result
        varchar status }
```

The tables are created by the SQL files in
[backend/src/main/resources/db/migration](backend/src/main/resources/db/migration).

## Develop and test

You need Java 25, Node.js 22 or newer, and Docker Desktop running.

```powershell
Copy-Item .env.example .env      # first time only
docker compose up -d db
cd backend
.\mvnw.cmd spring-boot:run
```

In a second terminal:

```powershell
cd frontend
npm install                      # first time only
npm run dev                      # http://localhost:5173
```

Run the tests:

```powershell
cd backend; .\mvnw.cmd verify    # starts its own temporary PostgreSQL
cd ..\frontend; npm test
```

Every push also runs these tests on GitHub, starts the whole app with Docker Compose and checks that login works.
Measured speed and how to repeat it: [docs/LOAD_TEST.md](docs/LOAD_TEST.md).

## Limitations

This is a learning project, not a product.

- One demo login, with no roles or approval steps
- One currency: Indian rupees
- No edit for funds, investors and commitments
- A fund can be deleted only before its first capital call, and an investor only without commitments, because the ledger must be kept. A fund that has called capital is closed instead: it becomes read-only and keeps its records
- A closed fund cannot be opened again
- The first capital call closes a fund, so later investors cannot join
- A saved distribution cannot be reversed; use the preview first
- Buying investments is not recorded, so the cash account still includes called capital
- Bank money waiting for review is not in the ledger yet
- No GP clawback (the GP paying back profit if later results are bad)

More detail on each decision: [PROGRESS.md](PROGRESS.md).
