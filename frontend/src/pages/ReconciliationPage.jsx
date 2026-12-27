import { useState } from 'react';
import { useOutletContext } from 'react-router';
import { api } from '../api.js';
import { Badge, Card, DialogButton, Empty, ErrorMessage, Field, Form, Loaded, MoneyCell, MoneyField, Table } from '../components.jsx';
import { formatDate, formatLabel, formatMoney } from '../format.js';
import { useData } from '../hooks.js';
import { Icon } from '../icons.jsx';
import { useToast } from '../toast.jsx';

export default function ReconciliationPage() {
  const { fund } = useOutletContext();
  const url = `/api/funds/${fund.id}/bank-statements`;
  const statements = useData(url);
  const review = useData(`/api/funds/${fund.id}/bank-transactions/needs-review`);
  const calls = useData(`/api/funds/${fund.id}/capital-calls`);
  const toast = useToast();

  function refresh(message) {
    statements.reload();
    review.reload();
    calls.reload();
    toast(message);
  }

  async function upload(file) {
    const statement = await api.upload(url, file);
    const posted = statement.transactions.filter((transaction) => transaction.status === 'POSTED').length;
    refresh(`${posted} payment(s) recorded from ${statement.fileName}`);
  }

  const waiting = review.data ?? [];

  // Everything investors still owe, as choices for applying a bank transaction
  const openItems = (calls.data ?? []).flatMap((call) => call.items).filter((item) => item.status !== 'PAID');

  return (
    <>
      <ErrorMessage error={review.error} />
      {/* The decision box appears only while a transfer is waiting. Until then the upload uses the full width. */}
      {!fund.endedOn && <div className={waiting.length > 0 ? 'pair' : 'pair single'}>
        <section className="panel">
          <div>
            <h2>Upload a bank statement</h2>
            <p>The app records what it is sure about. If a transfer is unclear, it appears here for your decision.</p>
            <p>Uploading a file twice never pays twice.</p>
          </div>
          <div className="upload"><DropZone onFile={upload} /></div>
        </section>

        {waiting.length > 0 && (
          <Card title="Needs your decision">
            {waiting.map((transaction) => (
              <ReviewItem key={transaction.id} transaction={transaction} openItems={openItems} onResolved={refresh} />
            ))}
          </Card>
        )}
      </div>}

      <Loaded request={statements}>
        {(list) => list.length === 0 && fund.endedOn ? <Card title="Bank statements"><Empty>No bank statement was uploaded before this fund was closed.</Empty></Card>
          : list.length === 0 ? <ResultGuide /> : list.toReversed().map((statement) => <Statement key={statement.id} statement={statement} />)}
      </Loaded>
    </>
  );
}

/** Shown until the first upload, so the page explains itself. */
function ResultGuide() {
  return (
    <Card title="What happens to each bank transfer">
      <Table columns={['Result', 'Meaning', 'What the app does']}>
        <tr><td><Badge code="MATCHED" /></td><td>The investor paid exactly what is owed</td><td>Records the payment</td></tr>
        <tr><td><Badge code="SHORT" /></td><td>The investor paid less</td><td>Records it and keeps the rest open</td></tr>
        <tr><td><Badge code="EXCESS" /></td><td>The investor paid more</td><td>Asks you how much to record</td></tr>
        <tr><td><Badge code="UNKNOWN" /></td><td>The reference belongs to no capital call</td><td>Asks you who it belongs to</td></tr>
        <tr><td><Badge code="DUPLICATE" /></td><td>The same bank ID came before</td><td>Ignores it</td></tr>
      </Table>
    </Card>
  );
}

/** Accepts a file by dropping it or by clicking to choose one. */
function DropZone({ onFile }) {
  const [over, setOver] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);

  async function handle(file) {
    if (!file || busy) return;
    setBusy(true);
    setError(null);
    try {
      await onFile(file);
    } catch (e) {
      setError(e);
    } finally {
      setBusy(false);
    }
  }

  return (
    <>
      <label className={`dropzone ${over ? 'over' : ''}`}
        onDragOver={(event) => { event.preventDefault(); setOver(true); }}
        onDragLeave={() => setOver(false)}
        onDrop={(event) => { event.preventDefault(); setOver(false); handle(event.dataTransfer.files[0]); }}>
        <input type="file" aria-label="CSV file" accept=".csv,text/csv" disabled={busy}
          onChange={(event) => { handle(event.target.files[0]); event.target.value = ''; }} />
        <Icon name="upload" />
        <strong>{busy ? 'Matching payments…' : 'Drop a CSV file here, or click to choose one'}</strong>
        <small>Columns: bank_txn_id, date, amount, reference, payer_name</small>
      </label>
      <ErrorMessage error={error} />
    </>
  );
}

function Statement({ statement }) {
  const [filter, setFilter] = useState(null); // null shows every result
  const visible = statement.transactions.filter((transaction) => !filter || transaction.result === filter);

  return (
    <Card title={`Statement ${statement.id}: ${statement.fileName}`}>
      <div className="chips" role="group" aria-label="Filter by result">
        <button aria-pressed={filter === null} onClick={() => setFilter(null)}>
          All <strong>{statement.transactions.length}</strong>
        </button>
        {Object.entries(statement.summary).map(([result, count]) => (
          <button key={result} aria-pressed={filter === result} disabled={count === 0} onClick={() => setFilter(result)}>
            {formatLabel(result)} <strong>{count}</strong>
          </button>
        ))}
      </div>
      <Table columns={['Bank ID', 'Date', 'Payer', 'Reference', '#Amount', 'Result', 'Status', 'Note']}>
        {visible.map((transaction) => (
          <tr key={transaction.id}>
            <td className="nowrap">{transaction.bankTxnId}</td>
            <td className="nowrap">{formatDate(transaction.date)}</td>
            <td>{transaction.payerName}</td>
            <td className="nowrap">{transaction.reference}</td>
            <MoneyCell amount={transaction.amount} />
            <td><Badge code={transaction.result} /></td>
            <td>{formatLabel(transaction.status)}</td>
            <td>{transaction.note}</td>
          </tr>
        ))}
      </Table>
    </Card>
  );
}

function ReviewItem({ transaction, openItems, onResolved }) {
  const suggested = openItems.find((item) => item.reference === transaction.reference) ?? openItems[0];
  const outstanding = suggested ? suggested.amount - suggested.paidAmount : 0;

  async function resolve(action, values, message) {
    await api.post(`/api/bank-transactions/${transaction.id}/${action}`, values);
    onResolved(message);
  }

  return (
    <article className="review">
      <div>
        <h3><Badge code={transaction.result} /> {formatMoney(transaction.amount)} from {transaction.payerName}</h3>
        <p>{transaction.note}. <small>{formatDate(transaction.date)}, reference “{transaction.reference}”</small></p>
      </div>
      {openItems.length > 0 && (
        <DialogButton label="Apply to an investor" title={`Apply ${formatMoney(transaction.amount)} from ${transaction.payerName}`}>
          {(close) => (
            <Form submitLabel="Record payment"
              onSubmit={(values) => resolve('apply', values, 'Payment recorded').then(close)}>
              <label className="field wide">
                <span>Investor and capital call</span>
                <select name="itemId" defaultValue={suggested.id} required>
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
            </Form>
          )}
        </DialogButton>
      )}
      <DialogButton label="Dismiss" title="Dismiss this transfer" className="secondary">
        {(close) => (
          <Form submitLabel="Dismiss transfer"
            onSubmit={(values) => resolve('dismiss', values, 'Transfer dismissed').then(close)}>
            <Field label="Reason" name="reason" maxLength={300} placeholder="For example: money sent back" />
          </Form>
        )}
      </DialogButton>
    </article>
  );
}
