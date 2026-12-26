# Load test

Measured once on 26 December 2026, with [scripts/load-test.mjs](../scripts/load-test.mjs).

| Request | Requests | Per second | Median ms | 95% ms | 99% ms | Errors |
|---|---|---|---|---|---|---|
| Read capital calls | 5386 | 358 | 50 | 99 | 133 | 0 |
| Record payments to one fund | 1085 | 71 | 269 | 383 | 472 | 0 |

After the test the ledger was checked: 1085 payments of 1.00 were recorded, cash was 1085.00 and the books balanced.

## How it was measured

- 20 users at the same time for 15 seconds per row. Each user sends the next request as soon as the last one is answered.
- Everything ran on one laptop: the test script, nginx, Spring Boot and PostgreSQL.
- AMD Ryzen 5 5500U, 8 GB memory, Windows 11, Docker Desktop with 12 CPU threads and 3.7 GB memory.

## What it means

- Payments are slower on purpose. All of them went to **one** fund, and money events for one fund wait for each
  other so that the totals are always right.
- Different funds do not share that lock. This test did not measure several funds at once.
- One short run on a busy laptop is a rough picture, not a promise about a real server.

## Repeat it

Start the app, then run this from the project folder. It leaves a "Load test" fund in the database.

```powershell
node scripts/load-test.mjs
```

If you changed the password in `.env`, run `$env:DEMO_PASSWORD="your password"` first. `USERS` and `SECONDS` can be changed the same way.
