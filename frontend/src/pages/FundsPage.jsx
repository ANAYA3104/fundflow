import { Link } from 'react-router';
import { api } from '../api.js';
import { Meter } from '../charts.jsx';
import { Card, DialogButton, Empty, Field, Form, Loaded, Table } from '../components.jsx';
import { formatCompact, formatPercent, sum, plural } from '../format.js';
import { useData } from '../hooks.js';
import { useToast } from '../toast.jsx';

export default function FundsPage() {
  const funds = useData('/api/funds');
  const investors = useData('/api/investors');
  const toast = useToast();

  async function create(url, values, list) {
    await api.post(url, values);
    list.reload();
    toast(`${values.name} was added`);
  }

  return (
    <>
      <div className="page-head">
        <h1>Funds</h1>
        <DialogButton label="New fund" title="Create a fund" className="bright">
          {(close) => (
            <Form submitLabel="Create fund" onSubmit={(values) => create('/api/funds', values, funds).then(close)}>
              <Field label="Fund name" name="name" maxLength={200} autoFocus />
              <Field label="Vintage year" name="vintageYear" type="number" min="1950" max="2100" />
            </Form>
          )}
        </DialogButton>
      </div>

      <Loaded request={funds}>
        {(list) => list.length === 0
          ? <Card><Empty>No funds yet. Create the first one with the New fund button.</Empty></Card>
          : <div className="fund-grid">{list.map((fund) => <FundCard key={fund.id} fund={fund} />)}</div>}
      </Loaded>

      <Card title="Investors" action={(
        <DialogButton label="New investor" title="Add an investor">
          {(close) => (
            <Form submitLabel="Add investor" onSubmit={(values) => create('/api/investors', values, investors).then(close)}>
              <Field label="Investor name" name="name" maxLength={200} autoFocus />
              <Field label="Email" name="email" type="email" maxLength={254} />
            </Form>
          )}
        </DialogButton>
      )}>
        <Loaded request={investors}>
          {(list) => list.length === 0 ? <Empty>No investors yet.</Empty> : (
            <Table columns={['Investor', 'Email']}>
              {list.map((investor) => (
                <tr key={investor.id}>
                  <td>{investor.name}</td>
                  <td>{investor.email}</td>
                </tr>
              ))}
            </Table>
          )}
        </Loaded>
      </Card>
    </>
  );
}

function FundCard({ fund }) {
  const commitments = useData(`/api/funds/${fund.id}/commitments`);
  const calls = useData(`/api/funds/${fund.id}/capital-calls`);
  const committed = sum(commitments.data ?? [], 'amount');
  const called = sum(calls.data ?? [], 'totalAmount');

  return (
    <Link to={`/funds/${fund.id}`} className="card fund-card">
      <small>Vintage {fund.vintageYear}</small>
      <h2>{fund.name}</h2>
      <p><strong>{formatCompact(committed)}</strong> committed by {plural(commitments.data?.length ?? 0, 'investor')}</p>
      <Meter value={called} max={committed} label="Called" />
      <small>{formatPercent(called, committed)} called so far</small>
    </Link>
  );
}
