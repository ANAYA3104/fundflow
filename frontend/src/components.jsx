import { useState } from 'react';
import { formatLabel, formatMoney } from './format.js';

const BADGE_COLOURS = {
  PAID: 'good', POSTED: 'good', MATCHED: 'good',
  PARTIALLY_PAID: 'warn', SHORT: 'warn', NEEDS_REVIEW: 'warn',
  EXCESS: 'alert', UNKNOWN: 'alert',
};

export function Badge({ code }) {
  return <span className={`badge ${BADGE_COLOURS[code] ?? 'neutral'}`}>{formatLabel(code)}</span>;
}

/** A right-aligned table cell for an amount. */
export function MoneyCell({ amount }) {
  return <td className="number">{formatMoney(amount)}</td>;
}

export function Card({ title, children }) {
  return (
    <section className="card">
      {title && <h2>{title}</h2>}
      {children}
    </section>
  );
}

export function ErrorMessage({ error }) {
  if (!error) return null;
  const fields = Object.entries(error.fields ?? {});
  return (
    <div className="error" role="alert">
      {error.message}
      {fields.length > 0 && (
        <ul>
          {fields.map(([field, message]) => (
            <li key={field}>{formatLabel(field.replace(/([A-Z])/g, '_$1'))} {message}</li>
          ))}
        </ul>
      )}
    </div>
  );
}

/** Shows the loading and error states, so pages only deal with loaded data. */
export function Loaded({ request, children }) {
  if (request.error) return <ErrorMessage error={request.error} />;
  if (request.data === null) return <p className="muted">Loading…</p>;
  return children(request.data);
}

export function Table({ columns, empty, children }) {
  const rows = Array.isArray(children) ? children.flat() : [children];
  if (empty && rows.length === 0) return <p className="muted">{empty}</p>;
  return (
    <div className="table-scroll">
      <table>
        <thead>
          <tr>
            {columns.map((column) => (
              <th key={column} className={column.startsWith('#') ? 'number' : undefined}>
                {column.replace('#', '')}
              </th>
            ))}
          </tr>
        </thead>
        <tbody>{children}</tbody>
      </table>
    </div>
  );
}

export function Field({ label, ...input }) {
  return (
    <label className="field">
      <span>{label}</span>
      <input required {...input} />
    </label>
  );
}

export function MoneyField(props) {
  return <Field type="number" min="0.01" step="0.01" {...props} />;
}

/** Collects the values of its fields, blocks double clicks, and shows errors from the backend. */
export function Form({ submitLabel, onSubmit, keepValues = false, children }) {
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    const form = event.currentTarget;
    setBusy(true);
    setError(null);
    try {
      await onSubmit(Object.fromEntries(new FormData(form)));
      if (!keepValues) form.reset();
    } catch (e) {
      setError(e);
    } finally {
      setBusy(false);
    }
  }

  return (
    <form onSubmit={handleSubmit}>
      <div className="fields">
        {children}
        <button type="submit" disabled={busy}>{busy ? 'Please wait…' : submitLabel}</button>
      </div>
      <ErrorMessage error={error} />
    </form>
  );
}
