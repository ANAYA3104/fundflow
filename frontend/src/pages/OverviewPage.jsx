import { Link, useOutletContext } from 'react-router';
import { Donut, Ring } from '../charts.jsx';
import { Card, Empty, KeyFigure, Loaded, Stat } from '../components.jsx';
import { formatDate, formatMoney, formatPercent, sum, plural } from '../format.js';
import { useData } from '../hooks.js';

export default function OverviewPage() {
  const { fund } = useOutletContext();
  const url = `/api/funds/${fund.id}`;
  const commitments = useData(`${url}/commitments`);
  const calls = useData(`${url}/capital-calls`);
  const distributions = useData(`${url}/distributions`);
  const review = useData(`${url}/bank-transactions/needs-review`);
  const entries = useData(`${url}/journal-entries`);

  const committed = sum(commitments.data ?? [], 'amount');
  const called = sum(calls.data ?? [], 'totalAmount');
  const paid = sum(calls.data ?? [], 'paidAmount');
  const distributed = sum(distributions.data ?? [], 'totalAmount');
  const outstanding = called - paid;

  // What the user should look at next, with a link to the right tab
  const tasks = fund.endedOn ? [] : [
    committed === 0 && ['commitments', 'Add the first commitment'],
    committed > 0 && called === 0 && ['capital-calls', 'Issue the first capital call'],
    outstanding > 0 && ['reconciliation', `Collect ${formatMoney(outstanding)} from investors. Upload a bank statement.`],
    review.data?.length > 0 && ['reconciliation', `Review ${plural(review.data.length, 'unclear bank transfer')}`],
    paid > 0 && distributed === 0 && ['waterfall', 'Try the waterfall: who gets what from a sale?'],
  ].filter(Boolean);

  return (
    <>
      <div className="stats">
        <Stat label="Committed" value={committed} note={plural(commitments.data?.length ?? 0, 'investor')} />
        <Stat label="Called" value={called} max={committed} note={`${formatPercent(called, committed)} of commitments`} />
        <Stat label="Paid in" value={paid} max={called} note={`${formatPercent(paid, called)} of calls`} />
        <Stat label="Distributed" value={distributed} note={plural(distributions.data?.length ?? 0, 'distribution')} />
      </div>

      <div className="overview">
        <Card title="Who committed what">
          <Loaded request={commitments}>
            {(list) => list.length === 0 ? <Empty>No commitments yet.</Empty>
              : <Donut title="promised in total" parts={list.map((c) => ({ name: c.investorName, value: c.amount }))} />}
          </Loaded>
        </Card>
        <div className="stack">
          <Card title="What to do next">
            {tasks.length === 0 ? <Empty>{fund.endedOn ? 'This fund is closed. Its history stays here to read.' : 'Nothing is waiting for you.'}</Empty> : (
              <ul className="tasks">
                {tasks.map(([tab, text]) => <li key={text}><Link to={`../${tab}`}>{text}</Link></li>)}
              </ul>
            )}
          </Card>
          <KeyFigure label={fund.endedOn ? 'Never called' : 'Can still be called'} value={committed - called}
            note={outstanding > 0 ? `Investors still owe ${formatMoney(outstanding)} on earlier calls` : 'No payments are outstanding'}>
            <Ring value={called} max={committed} label="Called" />
            <p className="centered">of the promises called</p>
          </KeyFigure>
        </div>
        <Card title="Latest activity">
          <Loaded request={entries}>
            {(list) => list.length === 0 ? <Empty>Nothing has happened yet.</Empty> : (
              <ol className="timeline">
                {list.slice(-7).reverse().map((entry) => (
                  <li key={entry.id}>{entry.description}<small>{formatDate(entry.entryDate)}</small></li>
                ))}
              </ol>
            )}
          </Loaded>
        </Card>
      </div>
    </>
  );
}
