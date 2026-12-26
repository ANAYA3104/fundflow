import { Fragment, useState } from 'react';
import { useOutletContext } from 'react-router';
import { api } from '../api.js';
import { Badge, Card, Field, Form, Loaded, MoneyCell, MoneyField, Table } from '../components.jsx';
import { formatMoney } from '../format.js';
import { useData, useIdempotencyKey } from '../hooks.js';

export default function CapitalCallsPage() {
  const { fund, reloadFund } = useOutletContext();
  const url = `/api/funds/${fund.id}/capital-calls`;
  const calls = useData(url);
  const key = useIdempotencyKey();

  async function issueCall(values) {
    await api.post(url, { ...values, idempotencyKey: key.value });
    key.renew();
    calls.reload();
    reloadFund(); // the first call closes the fund to new commitments
  }

  return (
    <>
      <Card title="Issue a capital call">
        <p className="muted">The amount is split between investors by their commitments.</p>
        <Form submitLabel="Issue call" onSubmit={issueCall}>
          <Field label="Call date" name="callDate" type="date" />
          <Field label="Due date" name="dueDate" type="date" />
          <MoneyField label="Total amount" name="amount" />
        </Form>
      </Card>

      <Loaded request={calls}>
        {(list) => list.length === 0
          ? <p className="muted">No capital calls yet.</p>
          : list.toReversed().map((call) => <CapitalCall key={call.id} call={call} onChange={calls.reload} />)}
      </Loaded>
    </>
  );
}

function CapitalCall({ call, onChange }) {
  const [openItem, setOpenItem] = useState(null);

  return (
    <Card title={`Capital call ${call.id}`}>
      <p className="summary">
        <Badge code={call.status} />
        <span>{formatMoney(call.paidAmount)} of {formatMoney(call.totalAmount)} paid</span>
        <span>Called {call.callDate}, due {call.dueDate}</span>
      </p>
      <Table columns={['Investor', 'Reference', '#Called', '#Paid', 'Status', '']}>
        {call.items.map((item) => (
          <Fragment key={item.id}>
            <tr>
              <td>{item.investorName}</td>
              <td><code>{item.reference}</code></td>
              <MoneyCell amount={item.amount} />
              <MoneyCell amount={item.paidAmount} />
              <td><Badge code={item.status} /></td>
              <td>
                <button className="link" aria-expanded={openItem === item.id}
                  onClick={() => setOpenItem(openItem === item.id ? null : item.id)}>
                  Payments
                </button>
              </td>
            </tr>
            {openItem === item.id && (
              <tr className="details"><td colSpan={6}><Payments item={item} onChange={onChange} /></td></tr>
            )}
          </Fragment>
        ))}
      </Table>
    </Card>
  );
}

function Payments({ item, onChange }) {
  const url = `/api/capital-call-items/${item.id}/payments`;
  const payments = useData(url);
  const key = useIdempotencyKey();
  const [reversing, setReversing] = useState(null);

  function refresh() {
    payments.reload();
    onChange();
  }

  async function recordPayment(values) {
    await api.post(url, { ...values, idempotencyKey: key.value });
    key.renew();
    refresh();
  }

  async function reversePayment(values) {
    await api.post(`/api/payments/${reversing}/reversal`, values);
    setReversing(null);
    refresh();
  }

  return (
    <Loaded request={payments}>
      {(list) => (
        <>
          <Table columns={['Date', '#Amount', '']} empty="No payments yet.">
            {list.map((payment) => (
              <tr key={payment.id} className={payment.reversedOn ? 'reversed' : undefined}>
                <td>{payment.paymentDate}</td>
                <MoneyCell amount={payment.amount} />
                <td>
                  {payment.reversedOn ? `Reversed on ${payment.reversedOn}`
                    : <button className="link" onClick={() => setReversing(payment.id)}>Reverse</button>}
                </td>
              </tr>
            ))}
          </Table>
          {reversing && (
            <Form submitLabel="Confirm reversal" onSubmit={reversePayment}>
              <Field label="Reversal date" name="reversalDate" type="date" />
              <button type="button" className="secondary" onClick={() => setReversing(null)}>Cancel</button>
            </Form>
          )}
          {!reversing && item.status !== 'PAID' && (
            <Form submitLabel="Record payment" onSubmit={recordPayment}>
              <Field label="Payment date" name="paymentDate" type="date" />
              <MoneyField label={`Amount (${formatMoney(item.amount - item.paidAmount)} outstanding)`} name="amount" />
            </Form>
          )}
        </>
      )}
    </Loaded>
  );
}
