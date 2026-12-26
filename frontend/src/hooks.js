import { useCallback, useEffect, useRef, useState } from 'react';
import { api } from './api.js';

/** Loads data when the page opens. Call reload() after a change. */
export function useData(url) {
  const [state, setState] = useState({ data: null, error: null });
  const [version, setVersion] = useState(0);

  useEffect(() => {
    let active = true; // ignore the answer if the user already left the page
    api.get(url).then(
      (data) => active && setState({ data, error: null }),
      (error) => active && setState({ data: null, error }),
    );
    return () => {
      active = false;
    };
  }, [url, version]);

  const reload = useCallback(() => setVersion((v) => v + 1), []);
  return { ...state, reload };
}

/**
 * A unique key for one money action. It stays the same when the user retries after an error,
 * so the backend can recognise a repeat. Call renew() after success.
 */
export function useIdempotencyKey() {
  const key = useRef(null);
  key.current ??= crypto.randomUUID();
  return {
    get value() {
      return key.current;
    },
    renew() {
      key.current = crypto.randomUUID();
    },
  };
}
