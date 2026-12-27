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

### Run it for development (PowerShell, from the project root)

To only use the app, see "Run it" in `README.md`.

```powershell
Copy-Item .env.example .env   # first time only
docker compose up -d db
cd backend
.\mvnw.cmd spring-boot:run
```

In a second terminal, from the project root:

```powershell
cd frontend
npm install                   # first time only
npm run dev
```

Then open http://localhost:5173 and log in with DEMO_USERNAME and DEMO_PASSWORD from `.env`.

### Run the tests (Docker Desktop must be running)

```powershell
cd backend
.\mvnw.cmd verify
```

```powershell
cd frontend
npm test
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
- There are no edit APIs; the plan does not ask for them.
- A fund can be deleted until its first capital call or bank statement, and an investor while they have no commitment. After that the records must be kept, because the ledger is never deleted.
- A fund that has called capital is closed instead of deleted. It can be closed when every call is paid and no bank transfer is waiting. Every change starts by locking the fund, and that is where a closed fund is refused.
- No login yet: the APIs are open. The demo login is planned with the UI in Phase 6.

## Phase 3: Capital calls and ledger (done)

- Capital calls split by commitment, with a payment reference per investor and the statuses ISSUED, PARTIALLY_PAID, PAID
- Payments, and reversals for payments recorded by mistake
- Double-entry ledger with journal entries and a trial balance per fund
- 40 tests in total, including simultaneous calls, simultaneous payments and repeated requests

### Decisions

- The split uses the running total of all calls. Splitting each call alone would let rounding push the largest investor over their commitment.
- The first capital call closes the fund to new commitments. Late investors would need equalisation rules, which are out of scope.
- Every money event locks the fund row, so events for one fund happen one at a time. (Phase 4 changed payments from an item lock to this one rule.)
- Clients send an `idempotencyKey`. Same key and same details returns the first result; same key with different details gives 409.
- Java checks that each journal entry balances. Database triggers block changing or deleting ledger rows.
- Journal entries: a call debits CAPITAL_CALLS_RECEIVABLE and credits CONTRIBUTED_CAPITAL; a payment debits CASH and credits CAPITAL_CALLS_RECEIVABLE.
- A payment above the outstanding amount is rejected.

## Phase 4: Waterfall (done)

- Distributions run through the four tiers per investor, with a step-by-step breakdown in the response
- A preview API that calculates without saving
- The required example from the plan passes, as a unit test and through the API
- 67 tests in total; expected waterfall numbers were calculated separately in Python

### Decisions

- `InvestorWaterfall` is plain Java. It replays an investor's payments and earlier distributions in date order.
- Preferred return grows by 1.08 ^ (days / 365), so part years compound too. Unpaid preferred return keeps growing.
- "Paid-in capital" for sharing a distribution is everything paid in so far, not reduced by capital already returned.
- Only the growth factor for a part year uses `double`. Money is always `BigDecimal`.
- A distribution locks earlier history: payments dated on or before it cannot be added or reversed, and later distributions cannot be dated before it.
- Each distribution posts two journal entries: proceeds received, then paid out.

### Limitations

- A distribution cannot be reversed. Use the preview first.
- Buying investments is not recorded, so the CASH account still includes the contributed capital.
- No GP clawback.

## Phase 5: Bank reconciliation (done)

- Upload a bank statement CSV per fund; every row gets MATCHED, SHORT, EXCESS, UNKNOWN or DUPLICATE
- MATCHED and SHORT record a payment and post to the ledger automatically
- EXCESS and UNKNOWN wait in a review list, where a person applies the money to an investor or dismisses it
- `sample-data/bank-statement.csv` shows all five results and is used by the tests
- 89 tests in total, including the same file uploaded three times at the same moment

### Decisions

- Each fund has its own bank account, so a statement belongs to one fund and another fund's references are UNKNOWN.
- MATCHED means exactly the outstanding amount, so a second transfer that completes a SHORT payment is MATCHED.
- One invalid row rejects the whole file, so a file is never half imported.
- A database rule allows each bank transaction id once per fund. Repeats are stored as DUPLICATE and post nothing.
- `result` (what the app found) and `status` (what was done: POSTED, NEEDS_REVIEW, DISMISSED) are separate.
- A payment dated on or before the last distribution needs review, even if the amount matches, because that history is locked.

### Limitations

- Money waiting for review is not in the ledger yet. A real system would use a suspense account.
- Only incoming transfers are supported.
- One bank transaction can be applied to one investor share, not split over several.
- If a payment that came from a statement is reversed, its bank transaction stays POSTED.

## Phase 6: UI and login (done)

- React app in `frontend/`: funds and investors, commitments, capital calls and payments, reconciliation, waterfall, ledger
- One demo login with Spring Security; every API now needs it
- 93 backend tests and 6 frontend tests; CI runs both
- The whole flow was also clicked through once in a real browser (Edge), including phone width

### Decisions

- Login uses a session cookie that JavaScript cannot read. That is simpler and safer here than storing a token in the browser.
- CSRF protection is on: the app reads a token from the XSRF-TOKEN cookie and returns it as a header.
- The demo password comes from `DEMO_PASSWORD` and has no default, so the app does not start without it.
- In development, Vite passes `/api` calls on to Spring Boot, so the browser sees one address and CORS is not needed.
- Plain JavaScript and one CSS file, with no UI library, to keep the code easy to explain.
- Each money form keeps its idempotency key until it succeeds, so retrying after a network error is safe.

### Limitations

- Swagger UI needs a login in the app first, in the same browser.
- The real CSRF cookie is not covered by the Java tests, because Spring's test helper replaces it. (Phase 7 covers it in `scripts/smoke-test.sh`.)

## Phase 7: Run and showcase (done)

- `docker compose up --build` starts the database, backend and website with sample data at http://localhost:3000
- New look: dark gradient background, an overview page per fund, a live waterfall with a slider, drag-and-drop upload, filters, dialogs and short confirmation messages
- `README.md`, `DEMO.md` and `docs/LOAD_TEST.md`
- 94 backend tests and 7 frontend tests; a new CI job starts the full app and logs in with `scripts/smoke-test.sh`
- Every step of `DEMO.md` was clicked through once in a real browser (Edge), and the pages were checked at phone width

### Decisions

- Sample data is created through the normal services, so all rules apply. It only loads into an empty database.
- Docker Compose has public demo passwords so that a fresh clone starts with one command. That is acceptable because every port is only reachable from the same computer. Real deployments must set their own.
- nginx serves the website and forwards `/api`, so the browser sees one address, as in development.
- The charts are plain HTML and CSS, with no chart library.

## Improvement: many funds and investors (done)

- Separate Funds and Investors pages, each with search, sorting and pages
- Funds are cards for up to 6 funds and a table above that; a button switches between them
- `GET /api/funds/summaries` returns all funds with totals in one query, instead of two requests per fund
- A searchable investor list when adding a commitment
- The commitment bar shows the seven largest investors and groups the rest
- 95 backend tests and 13 frontend tests; checked in a real browser with 25 funds and 25 investors

### Decisions

- Search, sorting and pages run in the browser, because hundreds of rows are small. With many thousands, the database should do this.
- The choices are kept in the page address, so the Back button returns to the same view.

## Improvement: new design for India (done)

- A drawn picture of the fund flow behind every page (investors, the fund, the four payout steps), in night blue and marigold
- Pages use the full screen width, and boxes next to each other start and end on the same line
- Amounts in rupees with Indian commas, headlines in lakh and crore, and dates like 15 Jan 2025
- Amount fields show the typed number in words, for example "₹2,50,00,000 (2.5 crore)"
- A circle chart of the commitments, totals over all funds, and an explanation of the five bank results before the first upload
- Sample investors with Indian names and amounts in crores
- 102 backend tests and 16 frontend tests; `DEMO.md`, 26 funds and phone width were checked in a real browser

### Decisions

- The picture is drawn with code in `frontend/src/flow.jsx`, so there is no photo licence to respect and it is sharp on every screen.
- Java cannot write Indian commas with its standard number format, so `Money.format` places them itself.
- The API still sends plain numbers and ISO dates. Only the screens and messages use the Indian style.

## Next: Phase 8, optional deployment
