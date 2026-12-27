import { useState } from 'react';
import { Link, useOutletContext } from 'react-router';
import { api } from '../api.js';
import { SegmentedBar } from '../charts.jsx';
import { Card, DialogButton, Empty, Form, KeyFigure, Loaded, MoneyCell, MoneyField, Table } from '../components.jsx';
import { formatPercent, plural, sum } from '../format.js';
import { useData } from '../hooks.js';
import { useToast } from '../toast.jsx';

export default function CommitmentsPage() {
  const { fund } = useOutletContext();
  const url = `/api/funds/${fund.id}/commitments`;
  const commitments = useData(url);
  const investors = useData('/api/investors');
  const toast = useToast();

  const committed = new Set((commitments.data ?? []).map((commitment) => commitment.investorId));
  const available = (investors.data ?? [])
    .filter((investor) => !committed.has(investor.id))
    .sort((a, b) => a.name.localeCompare(b.name));

  async function addCommitment(values) {
    await api.post(url, values);
    commitments.reload();
    toast('Commitment added');
  }

  const addButton = !fund.closed && available.length > 0 && (
    <DialogButton label="Add commitment" title="Add a commitment" className="bright">
      {(close) => (
        <Form submitLabel="Save commitment" onSubmit={(values) => addCommitment(values).then(close)}>
          <InvestorPicker investors={available} />
          <MoneyField label="Amount" name="amount" />
        </Form>
      )}
    </DialogButton>
  );

  return (
    <>
      <KeyFigure band label="Promised in total" value={sum(commitments.data ?? [], 'amount')}
        note={plural(commitments.data?.length ?? 0, 'investor')}>
        {fund.closed
          ? <p>This fund has called capital, so it is closed to new commitments.</p>
          : <p>A commitment is a promise. No money moves until the first capital call.</p>}
        {!fund.closed && investors.data && available.length === 0 && (
          <p>Every investor already has a commitment. Add more on the <Link to="/investors">Investors page</Link>.</p>
        )}
        {addButton}
      </KeyFigure>
      <Card title="What each investor has promised">
        <Loaded request={commitments}>
          {(list) => {
            if (list.length === 0) return <Empty>No commitments yet.</Empty>;
            const total = sum(list, 'amount');
            return (
              <>
                <SegmentedBar parts={list.map((c) => ({ name: c.investorName, value: c.amount }))} />
                <Table columns={['Investor', '#Share', '#Commitment']}>
                  {list.map((commitment) => (
                    <tr key={commitment.id}>
                      <td>{commitment.investorName}</td>
                      <td className="number">{formatPercent(commitment.amount, total)}</td>
                      <MoneyCell amount={commitment.amount} />
                    </tr>
                  ))}
                  <tr className="total"><td>Total</td><td /><MoneyCell amount={total} /></tr>
                </Table>
              </>
            );
          }}
        </Loaded>
      </Card>
    </>
  );
}

/** A searchable list. The chosen investor stays visible, whatever is typed. */
export function InvestorPicker({ investors }) {
  const [text, setText] = useState('');
  const [chosen, setChosen] = useState(null);
  const matches = (investor) => `${investor.name} ${investor.email}`.toLowerCase().includes(text.trim().toLowerCase());
  const visible = investors.filter((investor) => investor.id === chosen || matches(investor));

  return (
    <fieldset className="picker">
      <legend>Investor</legend>
      <input type="search" aria-label="Find an investor" placeholder="Search by name or email" autoFocus
        value={text} onChange={(event) => setText(event.target.value)}
        onKeyDown={(event) => event.key === 'Enter' && event.preventDefault()} />
      <div className="picker-list">
        {visible.map((investor) => (
          <label key={investor.id}>
            <input type="radio" name="investorId" value={investor.id} required
              checked={investor.id === chosen} onChange={() => setChosen(investor.id)} />
            <span>{investor.name}<small>{investor.email}</small></span>
          </label>
        ))}
        {!investors.some(matches) && <p>No investor matches “{text}”.</p>}
      </div>
    </fieldset>
  );
}
