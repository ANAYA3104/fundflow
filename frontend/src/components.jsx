import { useEffect, useRef, useState } from 'react';
import { Meter } from './charts.jsx';
import { formatCompact, formatInWords, formatLabel, formatMoney } from './format.js';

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

export function Card({ title, action, className = '', children }) {
  return (
    <section className={`card ${className}`}>
      {(title || action) && <div className="card-head"><h2>{title}</h2>{action}</div>}
      {children}
    </section>
  );
}

/** A dark box with the most important number of a page, or a band across the whole page. Hover shows the exact amount. */
export function KeyFigure({ label, value, note, band = false, children }) {
  return (
    <section className={`panel ${band ? 'key-band' : ''}`}>
      <div>
        <span>{label}</span>
        <strong className="key-figure" title={formatMoney(value)}>{formatCompact(value)}</strong>
        {note && <small>{note}</small>}
      </div>
      {children}
    </section>
  );
}

/** A headline number with an optional progress bar towards max. Hover shows the exact amount. */
export function Stat({ label, value, note, max }) {
  return (
    <div className="stat">
      <span>{label}</span>
      <strong title={formatMoney(value)}>{formatCompact(value)}</strong>
      {max !== undefined && <Meter value={value} max={max} label={label} />}
      <small>{note}</small>
    </div>
  );
}

export function Empty({ children }) {
  return <p className="empty-note">{children}</p>;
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
  if (request.data === null) return <div className="skeleton" aria-label="Loading" />;
  return children(request.data);
}

/** A column name starting with # is right-aligned, for amounts. */
export function Table({ columns, children }) {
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

export function Field({ label, hint, ...input }) {
  return (
    <div className="field">
      <label>
        <span>{label}</span>
        <input required {...input} />
      </label>
      {hint && <small>{hint}</small>}
    </div>
  );
}

/** Shows the typed amount in lakh or crore below the field, because zeros are easy to miscount. */
export function MoneyField({ onChange, ...props }) {
  const [typed, setTyped] = useState(props.defaultValue ?? '');
  const amount = Number(props.value ?? typed);
  return (
    <Field type="number" min="0.01" step="0.01" hint={amount > 0 ? formatInWords(amount) : 'In rupees'} {...props}
      onChange={(event) => {
        setTyped(event.target.value);
        onChange?.(event);
      }} />
  );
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

/** A button that opens a pop-up. Its content receives a function that closes the pop-up. */
export function DialogButton({ label, title, className, children }) {
  const dialog = useRef(null);
  const [open, setOpen] = useState(false);

  useEffect(() => {
    if (open && !dialog.current.open) dialog.current.showModal();
  }, [open]);

  return (
    <>
      <button type="button" className={className} onClick={() => setOpen(true)}>{label}</button>
      {open && (
        <dialog ref={dialog} aria-label={title} onClose={() => setOpen(false)}>
          <div className="card-head">
            <h2>{title}</h2>
            <button type="button" className="close" aria-label="Close" onClick={() => dialog.current.close()}>×</button>
          </div>
          {children(() => dialog.current?.close())}
        </dialog>
      )}
    </>
  );
}
