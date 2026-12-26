# Sample data

All names and amounts are made up.

`bank-statement.csv` shows all five reconciliation results. It expects fund 1 with investors 1, 2 and 3
committing 5,000,000, 3,000,000 and 2,000,000, and capital call 1 for 1,000,000. They then owe 500,000,
300,000 and 200,000.

| Row | Bank transaction | Result | Why |
|---|---|---|---|
| 1 | TXN-1001 | MATCHED | Paid exactly 500,000 |
| 2 | TXN-1002 | SHORT | Paid 100,000 of 300,000 |
| 3 | TXN-1003 | EXCESS | Paid 250,000 but owes 200,000 |
| 4 | TXN-1004 | UNKNOWN | The reference belongs to no capital call |
| 5 | TXN-1001 | DUPLICATE | Same bank transaction as row 1 |
