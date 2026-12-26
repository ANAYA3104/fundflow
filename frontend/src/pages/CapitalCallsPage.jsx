import { Fragment, useState } from 'react';
import { useOutletContext } from 'react-router';
import { api } from '../api.js';
import { Meter } from '../charts.jsx';
import { Badge, Card, DialogButton, Empty, Field, Form, Loaded, MoneyCell, MoneyField, Table } from '../components.jsx';
import { formatMoney, sum } from '../format.js';
import { useData, useIdempotencyKey } from '../hooks.js';
import { useToast } from '../toast.jsx';

export default function CapitalCallsPage() {
  const { fund, reloadFund } = useOutletContext();
  const url = `/api/funds/${fund.id}/capital-calls`;
  const calls = useData(url);
  const commitments = useData(`/api/funds/${fund.id}/commitments`);
  const key = useIdempotencyKey();
  const toast = useToast();
  const unfunded = sum(commitments.data ?? [], 'amount') - sum(calls.data ?? [], 'totalAmount');

  async function issueCall(values) {
    await api.post(url, { ...values, idempotencyKey: key.value });
    key.renew();
    calls.reload();
    reloadFund(); // the first call closes the fund to new commitments
    toast('Capital call issued');
  }

  return (
    <>
      <Card title={`${formatMoney(unfunded)} can still be called`} action={(
        <DialogButton label="Issue a call" title="Issue a capital call">
          {(close) => (
            <Form submitLabel="Issue call" onSubmit={(values) => issueCall(values).then(close)}>
              <Field label="Call date" name="callDate" type="date" />
              <Field label="Due date" name="dueDate" type="date" />
              <MoneyField label={`Total amount (up to ${formatMoney(unfunded)})`} name="amount" />
            </Form>
          )}
        </DialogButton>
      )}>
        <p className="muted">A call is split between investors by their commitments.</p>
      </Card>

      <Loaded request={calls}>
        {(list) => list.length === 0
          ? <Card><Empty>No capital calls yet.</Empty></Card>
          : list.toReversed().map((call) => <CapitalCall key={call.id} call={call} onChange={calls.reload} />)}
      </Loaded>
    </>
  );
}

function CapitalCall({ call, onChange }) {
  const [openItem, setOpenItem] = useState(null);

  return (
    <Card title={`Capital call ${call.id}`} action={<Badge code={call.status} />}>
      <p className="summary">
        <span>{formatMoney(call.paidAmount)} of {formatMoney(call.totalAmount)} paid</span>
        <span className="muted">Called {call.callDate}, due {call.dueDate}</span>
      </p>
      <Meter value={call.paidAmount} max={call.totalAmount} label="Paid" />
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
  const toast = useToast();

  function refresh(message) {
    payments.reload();
    onChange();
    toast(message);
  }

  async function recordPayment(values) {
    await api.post(url, { ...values, idempotencyKey: key.value });
    key.renew();
    refresh('Payment recorded');
  }

  async function reversePayment(paymentId, values) {
    await api.post(`/api/payments/${paymentId}/reversal`, values);
    refresh('Payment reversed');
  }

  return (
    <Loaded request={payments}>
      {(list) => (
        <>
          {list.length === 0 ? <Empty>No payments yet.</Empty> : (
            <Table columns={['Date', '#Amount', '']}>
              {list.map((payment) => (
                <tr key={payment.id} className={payment.reversedOn ? 'reversed' : undefined}>
                  <td>{payment.paymentDate}</td>
                  <MoneyCell amount={payment.amount} />
                  <td>
                    {payment.reversedOn ? `Reversed on ${payment.reversedOn}` : (
                      <DialogButton label="Reverse" title={`Reverse the payment of ${formatMoney(payment.amount)}`} className="link">
                        {(close) => (
                          <>
                            <p className="muted">The payment stays in the history, and the ledger gets an opposite entry.</p>
                            <Form submitLabel="Reverse payment"
                              onSubmit={(values) => reversePayment(payment.id, values).then(close)}>
                              <Field label="Reversal date" name="reversalDate" type="date" />
                            </Form>
                          </>
                        )}
                      </DialogButton>
                    )}
                  </td>
                </tr>
              ))}
            </Table>
          )}
          {item.status !== 'PAID' && (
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
