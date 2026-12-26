import { Link } from 'react-router';
import { api } from '../api.js';
import { Card, Field, Form, Loaded, Table } from '../components.jsx';
import { useData } from '../hooks.js';

export default function FundsPage() {
  const funds = useData('/api/funds');
  const investors = useData('/api/investors');

  async function createFund(values) {
    await api.post('/api/funds', values);
    funds.reload();
  }

  async function createInvestor(values) {
    await api.post('/api/investors', values);
    investors.reload();
  }

  return (
    <>
      <h1>Funds and investors</h1>
      <div className="columns">
        <Card title="Funds">
          <Loaded request={funds}>
            {(list) => (
              <Table columns={['Fund', 'Vintage year', 'New commitments']} empty="No funds yet. Create the first one below.">
                {list.map((fund) => (
                  <tr key={fund.id}>
                    <td><Link to={`/funds/${fund.id}`}>{fund.name}</Link></td>
                    <td>{fund.vintageYear}</td>
                    <td>{fund.closed ? 'Closed' : 'Open'}</td>
                  </tr>
                ))}
              </Table>
            )}
          </Loaded>
          <h3>Create a fund</h3>
          <Form submitLabel="Create fund" onSubmit={createFund}>
            <Field label="Fund name" name="name" maxLength={200} />
            <Field label="Vintage year" name="vintageYear" type="number" min="1950" max="2100" />
          </Form>
        </Card>

        <Card title="Investors">
          <Loaded request={investors}>
            {(list) => (
              <Table columns={['Investor', 'Email']} empty="No investors yet. Add the first one below.">
                {list.map((investor) => (
                  <tr key={investor.id}>
                    <td>{investor.name}</td>
                    <td>{investor.email}</td>
                  </tr>
                ))}
              </Table>
            )}
          </Loaded>
          <h3>Add an investor</h3>
          <Form submitLabel="Add investor" onSubmit={createInvestor}>
            <Field label="Investor name" name="name" maxLength={200} />
            <Field label="Email" name="email" type="email" maxLength={254} />
          </Form>
        </Card>
      </div>
    </>
  );
}
