import { useOutletContext } from 'react-router';
import { api } from '../api.js';
import { SegmentedBar } from '../charts.jsx';
import { Card, DialogButton, Empty, Form, Loaded, MoneyCell, MoneyField, Table } from '../components.jsx';
import { formatPercent, sum } from '../format.js';
import { useData } from '../hooks.js';
import { useToast } from '../toast.jsx';

export default function CommitmentsPage() {
  const { fund } = useOutletContext();
  const url = `/api/funds/${fund.id}/commitments`;
  const commitments = useData(url);
  const investors = useData('/api/investors');
  const toast = useToast();

  const committed = new Set((commitments.data ?? []).map((commitment) => commitment.investorId));
  const available = (investors.data ?? []).filter((investor) => !committed.has(investor.id));

  async function addCommitment(values) {
    await api.post(url, values);
    commitments.reload();
    toast('Commitment added');
  }

  const addButton = !fund.closed && available.length > 0 && (
    <DialogButton label="Add commitment" title="Add a commitment">
      {(close) => (
        <Form submitLabel="Save commitment" onSubmit={(values) => addCommitment(values).then(close)}>
          <label className="field">
            <span>Investor</span>
            <select name="investorId" required>
              {available.map((investor) => <option key={investor.id} value={investor.id}>{investor.name}</option>)}
            </select>
          </label>
          <MoneyField label="Amount" name="amount" />
        </Form>
      )}
    </DialogButton>
  );

  return (
    <Card title="What each investor has promised" action={addButton}>
      {fund.closed && <p className="muted">This fund has called capital, so it is closed to new commitments.</p>}
      {!fund.closed && investors.data && available.length === 0 && (
        <p className="muted">Every investor already has a commitment. Add more investors on the All funds page.</p>
      )}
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
  );
}
