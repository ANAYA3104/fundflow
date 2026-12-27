import { api, ApiError } from '../api.js';
import { Field, Form } from '../components.jsx';
import { FundFlow } from '../flow.jsx';
import { Icon } from '../icons.jsx';

const STEPS = [
  ['commitments', 'Promise', 'Investors commit an amount in crores'],
  ['capital-calls', 'Call', 'The fund asks for the money in parts'],
  ['reconciliation', 'Match', 'Bank transfers are checked against each call'],
  ['waterfall', 'Share', 'Profit is paid out in the agreed order'],
];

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
      <FundFlow intro />
      <div className="login-story">
        <p className="brand"><img src="/favicon.svg" alt="" />FundFlow</p>
        <h1>Every rupee, from promise to payout.</h1>
        <p>The books of an Indian private equity fund (AIF) in one place: capital calls, bank matching, a double-entry ledger and the profit waterfall.</p>
      </div>
      <section className="card">
        <h2>Log in to FundFlow</h2>
        <p className="muted">A demo with made-up funds and investors.</p>
        <Form submitLabel="Log in" onSubmit={login} keepValues>
          <Field label="Username" name="username" autoComplete="username" autoFocus />
          <Field label="Password" name="password" type="password" autoComplete="current-password" />
        </Form>
      </section>
      <ol className="login-steps">
        {STEPS.map(([icon, name, text]) => (
          <li key={name}><Icon name={icon} /><div><strong>{name}</strong><span>{text}</span></div></li>
        ))}
      </ol>
    </main>
  );
}
