# FundFlow in 3 minutes

**Before you start:** run `docker compose up --build`, open http://localhost:3000 and log in with `demo` /
`fundflow-demo`. Have `sample-data/bank-statement.csv` ready. If you ran the demo before, start fresh with
`docker compose down -v` and then `docker compose up`. This deletes all data in the app.

## 1. The story (20 seconds)

*Show the Funds page.*

> "Private equity investors do not hand over all their money on day one. They promise an amount, and the
> fund calls it when it needs it. FundFlow follows that money from the promise to the final payout."

## 2. A capital call (30 seconds)

*Open **Alpha Fund I**, then **Capital calls**.*

> "The fund called 1 million. It is split by commitment: 500, 300 and 200 thousand. Each investor gets a
> unique payment reference. Nothing is paid yet."

## 3. Bank reconciliation (60 seconds)

*Open **Reconciliation** and drop in `bank-statement.csv`.*

> "Five bank rows, five different results. The exact payment and the short payment were recorded
> automatically. The duplicate was ignored. Two are unclear, so the app does not guess. It asks me."

*Click **Apply to an investor** on the 250,000 row, then **Record payment**.*

> "Cedar sent 250 thousand but owed only 200. I record 200, and the app reminds me to return 50."

*Click **Dismiss** on the other row, enter a reason and confirm. Then upload the same file again.*

> "The same file again: all five rows are duplicates, and nobody pays twice."

## 4. The waterfall (50 seconds)

*Go to **All funds**, open **Harbour Growth Fund**, then **Waterfall**. Set the date to 31 December 2026.
Type 20000000, then 60000000, then 90000000. You can also drag the slider.*

> "Now the fund sells a company. With 20 million, investors only get their own money back. With 60, they also get
> part of their 8% yearly return. With 90, the fund manager finally earns a share: 9.6 million."

*Open **Maple Pension: step by step**.*

> "Every number is explained, which matters when an investor asks why they got this amount."

*Click **Save this distribution** and confirm.*

## 5. The ledger (20 seconds)

*Open **Ledger**.*

> "Everything we did created balanced accounting entries. Debits equal credits, and the database itself
> refuses to change old entries. Mistakes are fixed with a reversal, as in real accounting."

## If something goes wrong

| Problem | Fix |
|---|---|
| The sample funds are missing | The database already had data. Run `docker compose down -v` to delete it, then start again. |
| Login fails | A `.env` file may contain a different password. Use the one in that file. |
| Port 3000 is in use | Run `$env:WEB_PORT=3100`, start again and open port 3100. |
