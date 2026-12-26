import { useState } from 'react';
import { useOutletContext } from 'react-router';
import { api } from '../api.js';
import { Badge, Card, Field, Form, Loaded, MoneyCell, MoneyField, Table } from '../components.jsx';
import { formatLabel, formatMoney } from '../format.js';
import { useData } from '../hooks.js';

export default function ReconciliationPage() {
  const { fund } = useOutletContext();
  const url = `/api/funds/${fund.id}/bank-statements`;
  const statements = useData(url);
  const review = useData(`/api/funds/${fund.id}/bank-transactions/needs-review`);
  const calls = useData(`/api/funds/${fund.id}/capital-calls`);

  function refresh() {
    statements.reload();
    review.reload();
    calls.reload();
  }

  async function upload({ file }) {
    await api.upload(url, file);
    refresh();
  }

  // Everything investors still owe, as choices for applying a bank transaction
  const openItems = (calls.data ?? []).flatMap((call) => call.items).filter((item) => item.status !== 'PAID');

  return (
    <>
      <Card title="Upload a bank statement">
        <p className="muted">
          CSV with the columns bank_txn_id, date, amount, reference, payer_name. Uploading a file twice never pays twice.
        </p>
        <Form submitLabel="Upload" onSubmit={upload}>
          <Field label="CSV file" name="file" type="file" accept=".csv,text/csv" />
        </Form>
      </Card>

      <Card title="Needs review">
        <Loaded request={review}>
          {(list) => list.length === 0 ? <p className="muted">Nothing is waiting for you.</p> : list.map((transaction) => (
            <ReviewItem key={transaction.id} transaction={transaction} openItems={openItems} onResolved={refresh} />
          ))}
        </Loaded>
      </Card>

      <Loaded request={statements}>
        {(list) => list.toReversed().map((statement) => (
          <Card key={statement.id} title={`Statement ${statement.id}: ${statement.fileName}`}>
            <p className="summary">
              {Object.entries(statement.summary).map(([result, count]) => (
                <span key={result}>{formatLabel(result)}: <strong>{count}</strong></span>
              ))}
            </p>
            <Table columns={['Bank ID', 'Date', 'Payer', 'Reference', '#Amount', 'Result', 'Status', 'Note']}>
              {statement.transactions.map((transaction) => (
                <tr key={transaction.id}>
                  <td>{transaction.bankTxnId}</td>
                  <td className="nowrap">{transaction.date}</td>
                  <td>{transaction.payerName}</td>
                  <td>{transaction.reference}</td>
                  <MoneyCell amount={transaction.amount} />
                  <td><Badge code={transaction.result} /></td>
                  <td>{formatLabel(transaction.status)}</td>
                  <td>{transaction.note}</td>
                </tr>
              ))}
            </Table>
          </Card>
        ))}
      </Loaded>
    </>
  );
}

function ReviewItem({ transaction, openItems, onResolved }) {
  const [action, setAction] = useState(null); // 'apply' or 'dismiss'
  const suggested = openItems.find((item) => item.reference === transaction.reference) ?? openItems[0];
  const outstanding = suggested ? suggested.amount - suggested.paidAmount : 0;

  async function resolve(values) {
    await api.post(`/api/bank-transactions/${transaction.id}/${action}`, values);
    onResolved();
  }

  return (
    <article className="entry">
      <h3>
        <Badge code={transaction.result} /> {formatMoney(transaction.amount)} from {transaction.payerName}
        <small> {transaction.date}, reference “{transaction.reference}”</small>
      </h3>
      <p>{transaction.note}</p>
      {action === null && (
        <p className="summary">
          {openItems.length > 0 && <button onClick={() => setAction('apply')}>Apply to an investor</button>}
          <button className="secondary" onClick={() => setAction('dismiss')}>Dismiss</button>
        </p>
      )}
      {action === 'apply' && (
        <Form submitLabel="Record payment" onSubmit={resolve}>
          <label className="field wide">
            <span>Investor and capital call</span>
            <select name="itemId" defaultValue={suggested?.id} required>
              {openItems.map((item) => (
                <option key={item.id} value={item.id}>
                  {item.investorName}, {item.reference}, owes {formatMoney(item.amount - item.paidAmount)}
                </option>
              ))}
            </select>
          </label>
          <MoneyField label="Amount to record" name="amount"
            defaultValue={Math.min(transaction.amount, outstanding).toFixed(2)} />
          <Field label="Payment date" name="paymentDate" type="date" defaultValue={transaction.date} />
          <button type="button" className="secondary" onClick={() => setAction(null)}>Cancel</button>
        </Form>
      )}
      {action === 'dismiss' && (
        <Form submitLabel="Dismiss transaction" onSubmit={resolve}>
          <Field label="Reason" name="reason" maxLength={300} placeholder="For example: money sent back" />
          <button type="button" className="secondary" onClick={() => setAction(null)}>Cancel</button>
        </Form>
      )}
    </article>
  );
}
