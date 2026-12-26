import { useOutletContext } from 'react-router';
import { Card, Loaded, MoneyCell, Table } from '../components.jsx';
import { formatLabel, formatMoney } from '../format.js';
import { useData } from '../hooks.js';

const sum = (rows, field) => rows.reduce((total, row) => total + row[field], 0);

/** The ledger shows zero amounts as empty cells, like a printed ledger. */
const SideCell = ({ amount }) => <td className="number">{amount ? formatMoney(amount) : ''}</td>;

export default function LedgerPage() {
  const { fund } = useOutletContext();
  const balances = useData(`/api/funds/${fund.id}/trial-balance`);
  const entries = useData(`/api/funds/${fund.id}/journal-entries`);
  const investors = useData('/api/investors');
  const investorName = (id) => investors.data?.find((investor) => investor.id === id)?.name ?? '';

  return (
    <>
      <Card title="Trial balance">
        <p className="muted">Total debits always equal total credits. A negative balance is a credit balance.</p>
        <Loaded request={balances}>
          {(list) => (
            <Table columns={['Account', '#Debit', '#Credit', '#Balance']} empty="Nothing has been posted yet.">
              {list.map((row) => (
                <tr key={row.account}>
                  <td>{formatLabel(row.account)}</td>
                  <MoneyCell amount={row.totalDebit} />
                  <MoneyCell amount={row.totalCredit} />
                  <MoneyCell amount={row.balance} />
                </tr>
              ))}
              {list.length > 0 ? (
                <tr className="total">
                  <td>Total</td>
                  <MoneyCell amount={sum(list, 'totalDebit')} />
                  <MoneyCell amount={sum(list, 'totalCredit')} />
                  <MoneyCell amount={sum(list, 'balance')} />
                </tr>
              ) : []}
            </Table>
          )}
        </Loaded>
      </Card>

      <Card title="Journal entries">
        <Loaded request={entries}>
          {(list) => list.length === 0 ? <p className="muted">No entries yet.</p> : list.toReversed().map((entry) => (
            <article key={entry.id} className="entry">
              <h3>
                {entry.id}. {entry.description} <small>{entry.entryDate}</small>
                {entry.reversalOfId && <small> (reverses entry {entry.reversalOfId})</small>}
              </h3>
              <Table columns={['Account', 'Investor', '#Debit', '#Credit']}>
                {entry.lines.map((line, index) => (
                  <tr key={index}>
                    <td>{formatLabel(line.account)}</td>
                    <td>{investorName(line.investorId)}</td>
                    <SideCell amount={line.debit} />
                    <SideCell amount={line.credit} />
                  </tr>
                ))}
              </Table>
            </article>
          ))}
        </Loaded>
      </Card>
    </>
  );
}
