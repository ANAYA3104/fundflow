import { api, ApiError } from '../api.js';
import { Field, Form } from '../components.jsx';

export default function LoginPage({ onLogin }) {
  async function login({ username, password }) {
    try {
      await api.login(username, password);
    } catch (error) {
      throw error.status === 401 ? new ApiError(401, { detail: 'Wrong username or password' }) : error;
    }
    onLogin(await api.get('/api/me'));
  }

  return (
    <main className="login">
      <div>
        <h1>Follow every dollar, from promise to payout.</h1>
        <p>A private equity fund administration demo: capital calls, bank reconciliation, a double-entry ledger and a profit waterfall.</p>
        <MoneyFlow />
      </div>
      <section className="card">
        <h2>Log in to FundFlow</h2>
        <Form submitLabel="Log in" onSubmit={login} keepValues>
          <Field label="Username" name="username" autoComplete="username" autoFocus />
          <Field label="Password" name="password" type="password" autoComplete="current-password" />
        </Form>
      </section>
    </main>
  );
}

/** Decoration: money flows from investors into the fund, and out through the four tiers. */
function MoneyFlow() {
  const paths = [
    'M0 20 C110 20 110 100 210 100', 'M0 100 H210', 'M0 180 C110 180 110 100 210 100',
    'M230 100 C330 100 330 14 440 14', 'M230 100 C330 100 330 71 440 71',
    'M230 100 C330 100 330 129 440 129', 'M230 100 C330 100 330 186 440 186',
  ];
  return (
    <svg className="money-flow" viewBox="0 0 440 200" aria-hidden="true">
      {paths.map((d) => <g key={d}><path d={d} /><path d={d} className="moving" /></g>)}
      <circle cx="220" cy="100" r="22" />
    </svg>
  );
}
