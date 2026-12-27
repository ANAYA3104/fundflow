import { useState } from 'react';
import { useOutletContext } from 'react-router';
import { Card, Empty, Loaded, MoneyCell, Table } from '../components.jsx';
import { formatDate, formatLabel, formatMoney, sum } from '../format.js';
import { useData } from '../hooks.js';

/** The ledger shows zero amounts as empty cells, like a printed ledger. */
const SideCell = ({ amount }) => <td className="number">{amount ? formatMoney(amount) : ''}</td>;

export default function LedgerPage() {
  const { fund } = useOutletContext();
  const balances = useData(`/api/funds/${fund.id}/trial-balance`);
  const entries = useData(`/api/funds/${fund.id}/journal-entries`);
  const investors = useData('/api/investors');
  const [account, setAccount] = useState(null); // null shows every account
  const investorName = (id) => investors.data?.find((investor) => investor.id === id)?.name ?? '';

  return (
    <div className="columns ledger">
      <Card title="Trial balance">
        <p className="muted">Total debits always equal total credits. Click an account to see only its entries.</p>
        <Loaded request={balances}>
          {(list) => list.length === 0 ? <Empty>Nothing has been posted yet.</Empty> : (
            <Table columns={['Account', '#Debit', '#Credit', '#Balance']}>
              {list.map((row) => (
                <tr key={row.account} className={row.account === account ? 'selected' : undefined}>
                  <td>
                    <button className="link" aria-pressed={row.account === account}
                      onClick={() => setAccount(row.account === account ? null : row.account)}>
                      {formatLabel(row.account)}
                    </button>
                  </td>
                  <MoneyCell amount={row.totalDebit} />
                  <MoneyCell amount={row.totalCredit} />
                  <MoneyCell amount={row.balance} />
                </tr>
              ))}
              <tr className="total">
                <td>Total</td>
                <MoneyCell amount={sum(list, 'totalDebit')} />
                <MoneyCell amount={sum(list, 'totalCredit')} />
                <MoneyCell amount={sum(list, 'balance')} />
              </tr>
            </Table>
          )}
        </Loaded>
      </Card>

      <Card title={account ? `Journal entries for ${formatLabel(account)}` : 'Journal entries'}
        action={account && <button className="secondary" onClick={() => setAccount(null)}>Show all</button>}>
        <Loaded request={entries}>
          {(list) => {
            const visible = list.filter((entry) => !account || entry.lines.some((line) => line.account === account));
            if (visible.length === 0) return <Empty>No entries yet.</Empty>;
            return visible.toReversed().map((entry, index) => (
              <details key={entry.id} className="entry" open={index === 0}>
                <summary>
                  {entry.id}. {entry.description}
                  <small>{formatDate(entry.entryDate)}{entry.reversalOfId && `, reverses entry ${entry.reversalOfId}`}</small>
                  <span className="number">{formatMoney(sum(entry.lines, 'debit'))}</span>
                </summary>
                <Table columns={['Account', 'Investor', '#Debit', '#Credit']}>
                  {entry.lines.map((line, lineIndex) => (
                    <tr key={lineIndex} className={line.account === account ? 'selected' : undefined}>
                      <td>{formatLabel(line.account)}</td>
                      <td>{investorName(line.investorId)}</td>
                      <SideCell amount={line.debit} />
                      <SideCell amount={line.credit} />
                    </tr>
                  ))}
                </Table>
              </details>
            ));
          }}
        </Loaded>
      </Card>
    </div>
  );
}
