import { Link, useSearchParams } from 'react-router';
import { api } from '../api.js';
import { Ring } from '../charts.jsx';
import { Card, DialogButton, Empty, Field, Form, Loaded, Stat } from '../components.jsx';
import { formatCompact, formatDate, formatPercent, plural, sum } from '../format.js';
import { useData } from '../hooks.js';
import { Pager, SearchBox, SortableTable, useList } from '../list.jsx';
import { useToast } from '../toast.jsx';

const MAX_CARDS = 6; // more funds than this are easier to compare in a table

const COLUMNS = [
  ['name', 'Fund'],
  ['vintageYear', 'Vintage', true],
  ['committed', 'Committed', true],
  ['called', 'Called', true],
  ['investorCount', 'Investors', true],
];

export default function FundsPage() {
  const funds = useData('/api/funds/summaries');
  const toast = useToast();

  async function createFund(values) {
    await api.post('/api/funds', values);
    funds.reload();
    toast(`${values.name} was added`);
  }

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Funds</h1>
          <p>Every fund you administer, from the first promise to the last payout.</p>
        </div>
        <DialogButton label="New fund" title="Create a fund" className="bright">
          {(close) => (
            <Form submitLabel="Create fund" onSubmit={(values) => createFund(values).then(close)}>
              <Field label="Fund name" name="name" maxLength={200} autoFocus />
              <Field label="Vintage year" name="vintageYear" type="number" min="1950" max="2100" />
            </Form>
          )}
        </DialogButton>
      </div>
      <Loaded request={funds}>
        {(rows) => rows.length === 0
          ? <Card><Empty>No funds yet. Create the first one with the New fund button.</Empty></Card>
          : (
            <>
              <Totals rows={rows.filter((fund) => !fund.endedOn)} />
              <FundList rows={rows} />
            </>
          )}
      </Loaded>
    </>
  );
}

/** All active funds added together. */
function Totals({ rows }) {
  const committed = sum(rows, 'committed');
  const called = sum(rows, 'called');
  return (
    <div className="stats">
      <Stat label="Promised to active funds" value={committed} note={plural(rows.length, 'fund')} />
      <Stat label="Called so far" value={called} max={committed} note={`${formatPercent(called, committed)} of the promises`} />
      <Stat label="Can still be called" value={committed - called} max={committed} note="for new investments" />
    </div>
  );
}

export function FundList({ rows }) {
  const [params] = useSearchParams();
  const closed = rows.filter((fund) => fund.endedOn);
  const showClosed = params.get('status') === 'closed' && closed.length > 0;
  const shown = showClosed ? closed : rows.filter((fund) => !fund.endedOn);
  const view = params.get('view') ?? (shown.length > MAX_CARDS ? 'table' : 'cards');
  const list = useList(shown, {
    searchIn: ['name', 'vintageYear'], defaultSort: 'name',
    pageSize: view === 'cards' ? 9 : 10, // cards are shown in rows of three
  });

  return (
    <>
      <div className="toolbar">
        <SearchBox list={list} label="Search by name or year" />
        {closed.length > 0 && (
          <div className="switch" role="group" aria-label="Fund status">
            <button type="button" aria-pressed={!showClosed} onClick={() => list.change({ status: null, page: null })}>
              Active ({rows.length - closed.length})
            </button>
            <button type="button" aria-pressed={showClosed} onClick={() => list.change({ status: 'closed', page: null })}>
              Closed ({closed.length})
            </button>
          </div>
        )}
        <div className="switch" role="group" aria-label="View">
          {['cards', 'table'].map((name) => (
            <button key={name} type="button" aria-pressed={view === name} onClick={() => list.change({ view: name, page: null })}>
              {name === 'cards' ? 'Cards' : 'Table'}
            </button>
          ))}
        </div>
      </div>

      {list.total === 0 && <Card><Empty>{list.query ? `No fund matches “${list.query}”.` : 'No active funds. Closed funds are under Closed.'}</Empty></Card>}
      {list.total > 0 && view === 'cards' && (
        <>
          <div className="fund-grid">{list.visible.map((fund) => <FundCard key={fund.id} fund={fund} />)}</div>
          {list.pageCount > 1 && <Card><Pager list={list} /></Card>}
        </>
      )}
      {list.total > 0 && view === 'table' && (
        <Card>
          <SortableTable list={list} columns={COLUMNS}>
            {list.visible.map((fund) => (
              <tr key={fund.id}>
                <td><Link to={`/funds/${fund.id}`} className="row-link">{fund.name}</Link></td>
                <td className="number">{fund.vintageYear}</td>
                <td className="number">{formatCompact(fund.committed)}</td>
                <td className="number">{formatCompact(fund.called)} <small>({formatPercent(fund.called, fund.committed)})</small></td>
                <td className="number">{fund.investorCount}</td>
              </tr>
            ))}
          </SortableTable>
          <Pager list={list} />
        </Card>
      )}
    </>
  );
}

function FundCard({ fund }) {
  return (
    <Link to={`/funds/${fund.id}`} className="card fund-card">
      <div className="fund-card-top">
        <div>
          <small>Vintage {fund.vintageYear}</small>
          <h2>{fund.name}</h2>
          <strong>{formatCompact(fund.committed)}</strong>
          <small>promised by {plural(fund.investorCount, 'investor')}</small>
        </div>
        <Ring value={fund.called} max={fund.committed} label="Called" />
      </div>
      <dl>
        <div><dt>Called</dt><dd>{formatCompact(fund.called)}</dd></div>
        {fund.endedOn
          ? <div><dt>Closed on</dt><dd>{formatDate(fund.endedOn)}</dd></div>
          : <div><dt>Can still be called</dt><dd>{formatCompact(fund.committed - fund.called)}</dd></div>}
      </dl>
    </Link>
  );
}
