// A small load test. It needs only Node.js and a running FundFlow:
//   node scripts/load-test.mjs
// It creates its own fund, so other funds are not changed, but the test fund stays in the database.

const URL_BASE = process.env.BASE_URL ?? 'http://localhost:3000';
const USERNAME = process.env.DEMO_USERNAME ?? 'demo';
const PASSWORD = process.env.DEMO_PASSWORD ?? 'fundflow-demo';
const USERS = Number(process.env.USERS ?? 20);
const SECONDS = Number(process.env.SECONDS ?? 15);

const cookies = new Map();

async function call(method, path, body, type = 'application/json') {
  const response = await fetch(URL_BASE + path, {
    method,
    body,
    headers: {
      Cookie: [...cookies].map(([name, value]) => `${name}=${value}`).join('; '),
      'X-XSRF-TOKEN': cookies.get('XSRF-TOKEN') ?? '',
      ...(body ? { 'Content-Type': type } : {}),
    },
  });
  for (const cookie of response.headers.getSetCookie()) {
    const [name, value] = cookie.split(';')[0].split('=');
    if (value) cookies.set(name, value);
    else cookies.delete(name);
  }
  return { status: response.status, data: await response.json().catch(() => null) };
}

async function post(path, data) {
  const { status, data: result } = await call('POST', path, JSON.stringify(data));
  if (status >= 300) throw new Error(`POST ${path} returned ${status}: ${JSON.stringify(result)}`);
  return result;
}

/** Runs USERS loops at the same time. Each loop sends its next request as soon as the last one is answered. */
async function measure(name, request) {
  const times = [];
  let errors = 0;
  const start = performance.now();
  const end = start + SECONDS * 1000;
  await Promise.all(Array.from({ length: USERS }, async () => {
    while (performance.now() < end) {
      const sent = performance.now();
      const { status } = await request().catch(() => ({ status: 0 }));
      times.push(performance.now() - sent);
      if (status < 200 || status >= 300) errors++;
    }
  }));
  const seconds = (performance.now() - start) / 1000;
  times.sort((a, b) => a - b);
  const percentile = (p) => times[Math.ceil(times.length * p) - 1].toFixed(0);
  console.log(`| ${name} | ${times.length} | ${(times.length / seconds).toFixed(0)} | ${percentile(0.5)} | ${percentile(0.95)} | ${percentile(0.99)} | ${errors} |`);
  return times.length - errors;
}

await call('GET', '/api/me');
const login = await call('POST', '/api/login', new URLSearchParams({ username: USERNAME, password: PASSWORD }).toString(), 'application/x-www-form-urlencoded');
if (login.status !== 204) throw new Error(`Login failed with status ${login.status}`);
await call('GET', '/api/me');

const run = Date.now();
const fund = await post('/api/funds', { name: `Load test ${run}`, vintageYear: 2025 });
for (let i = 1; i <= 10; i++) {
  const investor = await post('/api/investors', { name: `Load test investor ${i}`, email: `load-${run}-${i}@fund.example` });
  await post(`/api/funds/${fund.id}/commitments`, { investorId: investor.id, amount: 10_000_000 });
}
const capitalCall = await post(`/api/funds/${fund.id}/capital-calls`, {
  idempotencyKey: crypto.randomUUID(), callDate: '2025-01-01', dueDate: '2025-01-15', amount: 50_000_000,
});

console.log(`${USERS} users at the same time, ${SECONDS} seconds per row, ${URL_BASE}\n`);
console.log('| Request | Requests | Per second | Median ms | 95% ms | 99% ms | Errors |');
console.log('|---|---|---|---|---|---|---|');
await measure('Read capital calls', () => call('GET', `/api/funds/${fund.id}/capital-calls`));
let next = 0;
const paid = await measure('Record payments to one fund', () => {
  const item = capitalCall.items[next++ % capitalCall.items.length];
  return call('POST', `/api/capital-call-items/${item.id}/payments`, JSON.stringify({
    idempotencyKey: crypto.randomUUID(), paymentDate: '2025-01-10', amount: 1,
  }));
});

// The numbers only count if the books are still right
const balances = (await call('GET', `/api/funds/${fund.id}/trial-balance`)).data;
const total = (field) => balances.reduce((sum, row) => sum + row[field], 0);
const cash = balances.find((row) => row.account === 'CASH')?.balance ?? 0;
const correct = total('totalDebit') === total('totalCredit') && cash === paid;
console.log(`\nLedger check: ${paid} payments of 1.00 recorded, cash is ${cash.toFixed(2)}, ${correct ? 'books balance' : 'BOOKS DO NOT BALANCE'}`);
process.exitCode = correct ? 0 : 1;
