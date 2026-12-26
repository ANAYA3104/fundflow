import { afterEach, beforeEach, expect, test, vi } from 'vitest';
import { api } from './api.js';

const json = (status, body) => new Response(JSON.stringify(body), { status });

beforeEach(() => {
  document.cookie = 'XSRF-TOKEN=token-1';
});

afterEach(() => vi.unstubAllGlobals());

test('sends the CSRF token with every change', async () => {
  const fetch = vi.fn().mockResolvedValue(json(201, { id: 1 }));
  vi.stubGlobal('fetch', fetch);

  await expect(api.post('/api/funds', { name: 'Alpha' })).resolves.toEqual({ id: 1 });

  expect(fetch.mock.calls[0][1].headers['X-XSRF-TOKEN']).toBe('token-1');
});

test('turns a backend error into a readable message', async () => {
  vi.stubGlobal('fetch', vi.fn().mockResolvedValue(
    json(400, { detail: 'One or more fields are invalid', errors: { amount: 'must be greater than 0' } })));

  await expect(api.post('/api/x', {})).rejects.toMatchObject({
    status: 400, message: 'One or more fields are invalid', fields: { amount: 'must be greater than 0' },
  });
});

test('announces when the session has ended', async () => {
  vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response(null, { status: 401 })));
  const listener = vi.fn();
  window.addEventListener('logged-out', listener);

  await expect(api.get('/api/funds')).rejects.toMatchObject({ status: 401 });

  expect(listener).toHaveBeenCalledOnce();
});
