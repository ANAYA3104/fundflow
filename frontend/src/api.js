// The only file that talks to the backend.

/** An error the user can read. The backend sends { detail, errors }. */
export class ApiError extends Error {
  constructor(status, problem) {
    super(problem?.detail ?? `Something went wrong (${status})`);
    this.status = status;
    this.fields = problem?.errors ?? {};
  }
}

function csrfToken() {
  const cookie = document.cookie.split('; ').find((c) => c.startsWith('XSRF-TOKEN='));
  return cookie && decodeURIComponent(cookie.slice('XSRF-TOKEN='.length));
}

async function request(method, url, body, headers = {}) {
  if (method !== 'GET') {
    if (!csrfToken()) await fetch('/api/me'); // any response sets the token cookie
    headers['X-XSRF-TOKEN'] = csrfToken() ?? '';
  }

  let response;
  try {
    response = await fetch(url, { method, body, headers });
  } catch {
    throw new ApiError(0, { detail: 'The server cannot be reached. Is the backend running?' });
  }

  if (response.ok) return response.status === 204 ? null : response.json();
  if (response.status === 401 && url !== '/api/login') {
    window.dispatchEvent(new Event('logged-out')); // App.jsx shows the login page
  }
  throw new ApiError(response.status, await response.json().catch(() => null));
}

export const api = {
  get: (url) => request('GET', url),
  post: (url, data) => request('POST', url, JSON.stringify(data), { 'Content-Type': 'application/json' }),
  delete: (url) => request('DELETE', url),
  upload: (url, file) => {
    const form = new FormData();
    form.append('file', file);
    return request('POST', url, form);
  },
  login: (username, password) => request('POST', '/api/login', new URLSearchParams({ username, password })),
  logout: () => request('POST', '/api/logout'),
};
