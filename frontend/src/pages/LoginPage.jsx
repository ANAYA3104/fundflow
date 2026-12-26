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
      <h1>FundFlow</h1>
      <p className="muted">Private equity fund administration demo</p>
      <Form submitLabel="Log in" onSubmit={login} keepValues>
        <Field label="Username" name="username" autoComplete="username" autoFocus />
        <Field label="Password" name="password" type="password" autoComplete="current-password" />
      </Form>
    </main>
  );
}
