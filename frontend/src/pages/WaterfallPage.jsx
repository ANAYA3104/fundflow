import { useState } from 'react';
import { useOutletContext } from 'react-router';
import { api } from '../api.js';
import { Card, Field, Form, Loaded, MoneyCell, MoneyField, Table } from '../components.jsx';
import { formatMoney } from '../format.js';
import { useData, useIdempotencyKey } from '../hooks.js';

export default function WaterfallPage() {
  const { fund } = useOutletContext();
  const url = `/api/funds/${fund.id}/distributions`;
  const distributions = useData(url);
  const key = useIdempotencyKey();
  const [preview, setPreview] = useState(null); // { request, result }

  async function calculate(values) {
    setPreview(null);
    setPreview({ request: values, result: await api.post(`${url}/preview`, values) });
  }

  async function save() {
    await api.post(url, { ...preview.request, idempotencyKey: key.value });
    key.renew();
    setPreview(null);
    distributions.reload();
  }

  return (
    <>
      <Card title="Distribute proceeds">
        <p className="muted">Calculate first. Nothing is saved until you confirm, and a saved distribution cannot be undone.</p>
        <Form submitLabel="Calculate" onSubmit={calculate} keepValues>
          <Field label="Distribution date" name="distributionDate" type="date" />
          <MoneyField label="Amount" name="amount" />
        </Form>
      </Card>

      {preview && (
        <Card title={`Preview: ${formatMoney(preview.result.totalAmount)} on ${preview.result.distributionDate}`}>
          <Distribution distribution={preview.result} />
          <Form submitLabel="Save this distribution" onSubmit={save} />
        </Card>
      )}

      <Loaded request={distributions}>
        {(list) => list.length === 0
          ? <p className="muted">No distributions yet.</p>
          : list.toReversed().map((distribution) => (
            <Card key={distribution.id}
              title={`Distribution ${distribution.id}: ${formatMoney(distribution.totalAmount)} on ${distribution.distributionDate}`}>
              <Distribution distribution={distribution} />
            </Card>
          ))}
      </Loaded>
    </>
  );
}

export function Distribution({ distribution }) {
  const { totals } = distribution;
  const tiers = [
    ['1. Return of capital', totals.returnOfCapital, 0],
    ['2. Preferred return (8%)', totals.preferredReturn, 0],
    ['3. GP catch-up', 0, totals.catchUp],
    ['4. 80/20 split', totals.investorSplit, totals.gpSplit],
  ];

  return (
    <>
      <Table columns={['Tier', '#Investors', '#GP']}>
        {tiers.map(([name, investors, gp]) => (
          <tr key={name}>
            <td>{name}</td>
            <MoneyCell amount={investors} />
            <MoneyCell amount={gp} />
          </tr>
        ))}
        <tr className="total">
          <td>Total</td>
          <MoneyCell amount={totals.investorTotal} />
          <MoneyCell amount={totals.gpTotal} />
        </tr>
      </Table>

      {distribution.investors.map((investor) => (
        <details key={investor.investorId}>
          <summary>
            {investor.investorName}: step by step for {formatMoney(investor.allocated)}
          </summary>
          <Table columns={['Step', '#Available', '#To investor', '#To GP', '#Left over']}>
            {investor.steps.map((step) => (
              <tr key={step.step}>
                <td>{step.step}. {step.name}<br /><small>{step.explanation}</small></td>
                <MoneyCell amount={step.available} />
                <MoneyCell amount={step.toInvestor} />
                <MoneyCell amount={step.toGp} />
                <MoneyCell amount={step.remaining} />
              </tr>
            ))}
          </Table>
        </details>
      ))}
    </>
  );
}
