import { Fragment, useState } from 'react';
import { useOutletContext } from 'react-router';
import { api } from '../api.js';
import { Meter, Ring } from '../charts.jsx';
import { Badge, Card, DialogButton, Empty, Field, Form, KeyFigure, Loaded, MoneyCell, MoneyField, Table } from '../components.jsx';
import { formatDate, formatMoney, sum } from '../format.js';
import { useData, useIdempotencyKey } from '../hooks.js';
import { useToast } from '../toast.jsx';

export default function CapitalCallsPage() {
  const { fund, reloadFund } = useOutletContext();
  const url = `/api/funds/${fund.id}/capital-calls`;
  const calls = useData(url);
  const commitments = useData(`/api/funds/${fund.id}/commitments`);
  const key = useIdempotencyKey();
  const toast = useToast();
  const committed = sum(commitments.data ?? [], 'amount');
  const called = sum(calls.data ?? [], 'totalAmount');
  const unfunded = committed - called;
  const loaded = calls.data && commitments.data;

  async function issueCall(values) {
    await api.post(url, { ...values, idempotencyKey: key.value });
    key.renew();
    calls.reload();
    reloadFund(); // the first call closes the fund to new commitments
    toast('Capital call issued');
  }

  return (
    <>
      <KeyFigure band label={fund.endedOn ? 'Never called' : 'Can still be called'} value={unfunded}>
        <Ring value={called} max={committed} label="Called" />
        <p>of the promises called. {loaded && callStatus(fund, committed, unfunded)}</p>
        {loaded && unfunded > 0 && !fund.endedOn && (
          <DialogButton label="Issue a call" title="Issue a capital call" className="bright">
            {(close) => (
              <Form submitLabel="Issue call" onSubmit={(values) => issueCall(values).then(close)}>
                <Field label="Call date" name="callDate" type="date" />
                <Field label="Due date" name="dueDate" type="date" />
                <MoneyField label={`Total amount (up to ${formatMoney(unfunded)})`} name="amount" />
              </Form>
            )}
          </DialogButton>
        )}
      </KeyFigure>

      <Loaded request={calls}>
        {(list) => list.length === 0
          ? <Card><Empty>No capital calls yet.</Empty></Card>
          : list.toReversed().map((call) => <CapitalCall key={call.id} call={call} readOnly={Boolean(fund.endedOn)} onChange={calls.reload} />)}
      </Loaded>
    </>
  );
}

function callStatus(fund, committed, unfunded) {
  if (fund.endedOn) return 'This fund is closed, so no more calls can be issued.';
  if (committed === 0) return 'Add commitments before issuing a call.';
  if (unfunded <= 0) return 'This fund is fully called, so no more calls can be issued.';
  return 'Each call is split between investors by their commitments.';
}

function CapitalCall({ call, readOnly, onChange }) {
  const [openItem, setOpenItem] = useState(null);

  return (
    <Card title={`Capital call ${call.id}`} action={<Badge code={call.status} />}>
      <p className="summary">
        <span>{formatMoney(call.paidAmount)} of {formatMoney(call.totalAmount)} paid</span>
        <span className="muted">Called {formatDate(call.callDate)}, due {formatDate(call.dueDate)}</span>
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
              <tr className="details"><td colSpan={6}><Payments item={item} readOnly={readOnly} onChange={onChange} /></td></tr>
            )}
          </Fragment>
        ))}
      </Table>
    </Card>
  );
}

function Payments({ item, readOnly, onChange }) {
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
                  <td>{formatDate(payment.paymentDate)}</td>
                  <MoneyCell amount={payment.amount} />
                  <td>
                    {payment.reversedOn && `Reversed on ${formatDate(payment.reversedOn)}`}
                    {!payment.reversedOn && !readOnly && (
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
          {item.status !== 'PAID' && !readOnly && (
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
