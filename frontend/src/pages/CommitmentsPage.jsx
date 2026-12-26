import { useOutletContext } from 'react-router';
import { api } from '../api.js';
import { Card, Form, Loaded, MoneyCell, MoneyField, Table } from '../components.jsx';
import { useData } from '../hooks.js';

export default function CommitmentsPage() {
  const { fund } = useOutletContext();
  const url = `/api/funds/${fund.id}/commitments`;
  const commitments = useData(url);
  const investors = useData('/api/investors');

  async function addCommitment(values) {
    await api.post(url, values);
    commitments.reload();
  }

  return (
    <Card title="What each investor has promised">
      <Loaded request={commitments}>
        {(list) => {
          const committed = new Set(list.map((commitment) => commitment.investorId));
          const available = (investors.data ?? []).filter((investor) => !committed.has(investor.id));
          return (
            <>
              <Table columns={['Investor', '#Commitment']} empty="No commitments yet.">
                {list.map((commitment) => (
                  <tr key={commitment.id}>
                    <td>{commitment.investorName}</td>
                    <MoneyCell amount={commitment.amount} />
                  </tr>
                ))}
                {list.length > 0 ? (
                  <tr className="total">
                    <td>Total</td>
                    <MoneyCell amount={list.reduce((sum, commitment) => sum + commitment.amount, 0)} />
                  </tr>
                ) : []}
              </Table>

              {fund.closed ? (
                <p className="muted">This fund has called capital, so it is closed to new commitments.</p>
              ) : (
                <>
                  <h3>Add a commitment</h3>
                  {available.length === 0 ? (
                    <p className="muted">Every investor already has a commitment. Add investors on the All funds page.</p>
                  ) : (
                    <Form submitLabel="Add commitment" onSubmit={addCommitment}>
                      <label className="field">
                        <span>Investor</span>
                        <select name="investorId" required>
                          {available.map((investor) => (
                            <option key={investor.id} value={investor.id}>{investor.name}</option>
                          ))}
                        </select>
                      </label>
                      <MoneyField label="Amount" name="amount" />
                    </Form>
                  )}
                </>
              )}
            </>
          );
        }}
      </Loaded>
    </Card>
  );
}
