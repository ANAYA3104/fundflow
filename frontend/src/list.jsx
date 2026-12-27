import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router';

/**
 * Search, sorting and pages for a list that is already loaded. The choices are kept in the address,
 * for example ?q=map&sort=-committed&page=2, so the browser's Back button returns to the same view.
 * A minus before the column name means largest first.
 */
export function useList(rows, { searchIn, defaultSort, pageSize = 10 }) {
  const [params, setParams] = useSearchParams();
  const query = params.get('q') ?? '';
  const sort = params.get('sort') ?? defaultSort;

  const found = rows
    .filter((row) => searchIn.some((field) => String(row[field]).toLowerCase().includes(query.trim().toLowerCase())))
    .sort(compareBy(sort));
  const pageCount = Math.max(1, Math.ceil(found.length / pageSize));
  const page = Math.min(Math.max(1, Number(params.get('page')) || 1), pageCount);
  const start = (page - 1) * pageSize;

  function change(values) {
    setParams((current) => {
      const next = new URLSearchParams(current);
      for (const [name, value] of Object.entries(values)) {
        if (value) next.set(name, value);
        else next.delete(name);
      }
      return next;
    }, { replace: true });
  }

  return {
    change, query, sort, page, pageCount, start,
    total: found.length,
    visible: found.slice(start, start + pageSize),
  };
}

function compareBy(sort) {
  const descending = sort.startsWith('-');
  const field = sort.replace('-', '');
  return (a, b) => {
    const order = typeof a[field] === 'number'
      ? a[field] - b[field]
      : String(a[field]).localeCompare(String(b[field]), 'en', { numeric: true }); // "Fund 2" before "Fund 10"
    return descending ? -order : order;
  };
}

export function SearchBox({ list, label }) {
  // The text has its own state, so fast typing never waits for the address to change
  const [text, setText] = useState(list.query);
  useEffect(() => {
    if (list.query === '') setText('');
  }, [list.query]);

  return (
    <input type="search" className="search" aria-label={label} placeholder={label} value={text}
      onChange={(event) => {
        setText(event.target.value);
        list.change({ q: event.target.value, page: null });
      }} />
  );
}

/** columns: [field, label, isNumber]. Click a heading to sort, click again to turn the order around. */
export function SortableTable({ list, columns, children }) {
  return (
    <div className="table-scroll">
      <table>
        <thead>
          <tr>
            {columns.map(([field, label, isNumber]) => {
              if (!field) return <th key="actions" aria-label="Actions" />;
              const ascending = list.sort === field;
              const descending = list.sort === `-${field}`;
              const largestFirst = isNumber ? !descending : ascending;
              return (
                <th key={field} className={isNumber ? 'number' : undefined}
                  aria-sort={ascending ? 'ascending' : descending ? 'descending' : undefined}>
                  <button type="button" className="sort"
                    onClick={() => list.change({ sort: largestFirst ? `-${field}` : field, page: null })}>
                    {label}<span aria-hidden="true">{ascending ? '▲' : descending ? '▼' : '↕'}</span>
                  </button>
                </th>
              );
            })}
          </tr>
        </thead>
        <tbody>{children}</tbody>
      </table>
    </div>
  );
}

/** Shown only when there is more than one page. */
export function Pager({ list }) {
  if (list.pageCount === 1) return null;
  return (
    <nav className="pager" aria-label="Pages">
      <span aria-live="polite">{list.start + 1} to {list.start + list.visible.length} of {list.total}</span>
      <button type="button" className="secondary" disabled={list.page === 1}
        onClick={() => list.change({ page: list.page - 1 })}>Previous</button>
      <button type="button" className="secondary" disabled={list.page === list.pageCount}
        onClick={() => list.change({ page: list.page + 1 })}>Next</button>
    </nav>
  );
}
