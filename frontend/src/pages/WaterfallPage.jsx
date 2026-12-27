import { useEffect, useState } from 'react';
import { useOutletContext } from 'react-router';
import { api } from '../api.js';
import { CascadeChart } from '../charts.jsx';
import { Card, DialogButton, Empty, ErrorMessage, Field, Form, Loaded, MoneyCell, MoneyField, Table } from '../components.jsx';
import { formatDate, formatMoney, plural, sum } from '../format.js';
import { useData, useIdempotencyKey } from '../hooks.js';
import { useToast } from '../toast.jsx';

const PREVIEW_DELAY = 120; // milliseconds without a change before asking the backend

export default function WaterfallPage() {
  const { fund } = useOutletContext();
  const url = `/api/funds/${fund.id}/distributions`;
  const calls = useData(`/api/funds/${fund.id}/capital-calls`);
  const distributions = useData(url);

  return (
    <>
      {!fund.endedOn && <Loaded request={calls}>
        {(list) => {
          const paidIn = sum(list, 'paidAmount');
          return paidIn > 0
            ? <Simulator url={url} paidIn={paidIn} saved={distributions.data ?? []} onSaved={distributions.reload} />
            : <Card title="Waterfall"><Empty>No capital has been paid in yet, so there is nothing to distribute.</Empty></Card>;
        }}
      </Loaded>}

      <Loaded request={distributions}>
        {(list) => fund.endedOn && list.length === 0
          ? <Card title="Waterfall"><Empty>This fund was closed without a distribution.</Empty></Card>
          : list.toReversed().map((distribution) => (
          <Card key={distribution.id}
            title={`Distribution ${distribution.id}: ${formatMoney(distribution.totalAmount)} on ${formatDate(distribution.distributionDate)}`}>
            <Distribution distribution={distribution} />
          </Card>
        ))}
      </Loaded>
    </>
  );
}

/** Drag the slider to see who gets what. The backend calculates every preview, so the rules live in one place. */
function Simulator({ url, paidIn, saved, onSaved }) {
  const [date, setDate] = useState(new Date().toLocaleDateString('en-CA')); // en-CA gives 2026-01-31
  const [amount, setAmount] = useState(String(Math.round(paidIn * 1.5)));
  const [preview, setPreview] = useState(null); // { request, result }
  const [error, setError] = useState(null);
  const [version, setVersion] = useState(0);
  const key = useIdempotencyKey();
  const toast = useToast();
  const valid = date !== '' && Number(amount) > 0;

  useEffect(() => {
    if (!valid) return undefined;
    let active = true; // ignore answers to older slider positions
    const request = { distributionDate: date, amount };
    const timer = setTimeout(() => {
      api.post(`${url}/preview`, request).then(
        (result) => {
          if (!active) return;
          setPreview({ request, result });
          setError(null);
        },
        (e) => {
          if (!active) return;
          setPreview(null);
          setError(e);
        },
      );
    }, PREVIEW_DELAY);
    return () => {
      active = false;
      clearTimeout(timer);
    };
  }, [url, date, amount, valid, version]);

  async function save(request) {
    await api.post(url, { ...request, idempotencyKey: key.value });
    key.renew();
    setVersion((v) => v + 1); // the next preview has to count this distribution
    onSaved();
    toast('Distribution saved');
  }

  const max = paidIn * 3;
  const step = 10 ** Math.max(0, Math.floor(Math.log10(max)) - 2);
  const upToDate = valid && preview?.request.amount === amount && preview.request.distributionDate === date;

  return (
    <>
      <div className="pair waterfall">
        <section className="panel">
          <h2>What if the fund sells something?</h2>
          <p>Drag the slider and watch the money fill the tiers from top to bottom. This is only a preview until you save it.</p>
          {saved.length > 0 && (
            <p>
              Already paid out: <strong>{formatMoney(sum(saved, 'totalAmount'))}</strong> in {plural(saved.length, 'distribution')},
              listed below. Saving here adds a new one.
            </p>
          )}
          <div className="simulator">
            <input type="range" aria-label="Amount to distribute" min={step} max={max} step={step}
              value={Number(amount) || step} onChange={(event) => setAmount(event.target.value)} />
            <MoneyField label="Amount to distribute" value={amount} onChange={(event) => setAmount(event.target.value)} />
            <Field label="Distribution date" type="date" value={date} onChange={(event) => setDate(event.target.value)} />
          </div>
          <ErrorMessage error={error} />

          {preview && (
            <>
              <div className="split">
                <div><span>Investors receive</span><strong>{formatMoney(preview.result.totals.investorTotal)}</strong></div>
                <div><span>GP receives</span><strong>{formatMoney(preview.result.totals.gpTotal)}</strong></div>
              </div>
              {upToDate && (
                <DialogButton label="Save as a new distribution" title="Save as a new distribution?" className="bright">
                  {(close) => (
                    <>
                      <p>
                        This pays out {formatMoney(preview.request.amount)} on {formatDate(preview.request.distributionDate)}.
                        A saved distribution cannot be undone.
                      </p>
                      <Form submitLabel="Yes, save it" onSubmit={() => save(preview.request).then(close)} />
                    </>
                  )}
                </DialogButton>
              )}
            </>
          )}
        </section>

        <Card title="How the money is shared">
          {preview
            ? <CascadeChart totals={preview.result.totals} amount={preview.result.totalAmount} />
            : valid && !error ? <div className="skeleton" aria-label="Loading" /> : <Empty>Choose an amount and a date to see the split.</Empty>}
        </Card>
      </div>
      {preview && <Card title="Step by step for each investor"><InvestorSteps investors={preview.result.investors} /></Card>}
    </>
  );
}

export function Distribution({ distribution }) {
  return (
    <>
      <CascadeChart totals={distribution.totals} amount={distribution.totalAmount} />
      <InvestorSteps investors={distribution.investors} />
    </>
  );
}

function InvestorSteps({ investors }) {
  return (
    <>
      {investors.map((investor) => (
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
            <tr className="total">
              <td>Total</td><td />
              <MoneyCell amount={investor.investorTotal} />
              <MoneyCell amount={investor.gpTotal} />
              <td />
            </tr>
          </Table>
        </details>
      ))}
    </>
  );
}
