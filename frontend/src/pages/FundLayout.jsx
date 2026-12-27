import { Link, NavLink, Outlet, useNavigate, useParams } from 'react-router';
import { api } from '../api.js';
import { DialogButton, Field, Form, Loaded } from '../components.jsx';
import { formatDate, formatMoney, sum } from '../format.js';
import { useData } from '../hooks.js';
import { Icon } from '../icons.jsx';
import { useToast } from '../toast.jsx';

const TABS = [
  ['overview', 'Overview'],
  ['commitments', 'Commitments'],
  ['capital-calls', 'Capital calls'],
  ['reconciliation', 'Reconciliation'],
  ['waterfall', 'Waterfall'],
  ['ledger', 'Ledger'],
];

/** The fund name and tabs. The page for the chosen tab appears at <Outlet />. */
export default function FundLayout() {
  const { fundId } = useParams();
  const fund = useData(`/api/funds/${fundId}`);

  return (
    <Loaded request={fund}>
      {(data) => (
        <>
          <p className="breadcrumb"><Link to="/funds">All funds</Link></p>
          <div className="page-head">
            <div>
              <h1>{data.name}</h1>
              <p>Vintage {data.vintageYear}. {fundState(data)}</p>
            </div>
            {!data.closed && <DeleteFund fund={data} />}
            {data.closed && !data.endedOn && <CloseFund fund={data} onClosed={fund.reload} />}
          </div>
          <nav className="tabs sections" aria-label="Fund sections">
            {TABS.map(([path, label]) => <NavLink key={path} to={path}><Icon name={path} />{label}</NavLink>)}
          </nav>
          <Outlet context={{ fund: data, reloadFund: fund.reload }} />
        </>
      )}
    </Loaded>
  );
}

function fundState(fund) {
  if (fund.endedOn) return `Closed on ${formatDate(fund.endedOn)}. You can read everything, but nothing can change.`;
  return fund.closed ? 'Active. No new investors can join.' : 'Open for new investors.';
}

/** Offered only before the first capital call. After that the fund has financial records, so it is closed instead. */
function DeleteFund({ fund }) {
  const navigate = useNavigate();
  const toast = useToast();

  async function deleteFund() {
    await api.delete(`/api/funds/${fund.id}`);
    toast(`${fund.name} was deleted`);
    navigate('/funds');
  }

  return (
    <DialogButton label="Delete fund" title={`Delete ${fund.name}?`} className="ghost">
      {() => (
        <>
          <p>This deletes the fund and the promises made to it. The investors stay. This cannot be undone.</p>
          <Form submitLabel="Yes, delete this fund" onSubmit={deleteFund} />
        </>
      )}
    </DialogButton>
  );
}

function CloseFund({ fund, onClosed }) {
  const toast = useToast();

  async function closeFund(values) {
    await api.post(`/api/funds/${fund.id}/closing`, values);
    toast(`${fund.name} was closed`);
    onClosed();
  }

  return (
    <DialogButton label="Close fund" title={`Close ${fund.name}?`} className="ghost">
      {(close) => <ClosingCheck fund={fund} close={close} onSubmit={(values) => closeFund(values).then(close)} />}
    </DialogButton>
  );
}

/** Shows what is still open. The date field appears only when the fund is ready to close. */
function ClosingCheck({ fund, close, onSubmit }) {
  const url = `/api/funds/${fund.id}`;
  const calls = useData(`${url}/capital-calls`);
  const review = useData(`${url}/bank-transactions/needs-review`);
  const distributions = useData(`${url}/distributions`);

  return (
    <Loaded request={calls}>
      {(callList) => <Loaded request={review}>
        {(waiting) => <Loaded request={distributions}>
          {(paidOut) => {
            const paidIn = sum(callList, 'paidAmount');
            const outstanding = sum(callList, 'totalAmount') - paidIn;
            const returned = sum(paidOut.map((distribution) => distribution.totals), 'investorTotal');

            if (outstanding > 0 || waiting.length > 0) {
              return (
                <>
                  <p>Finish this first:</p>
                  <ul className="tasks">
                    {outstanding > 0 && (
                      <li><Link to="capital-calls" onClick={close}>Investors still owe {formatMoney(outstanding)} on capital calls</Link></li>
                    )}
                    {waiting.length > 0 && (
                      <li><Link to="reconciliation" onClick={close}>A bank transfer is waiting for your decision</Link></li>
                    )}
                  </ul>
                </>
              );
            }
            return (
              <>
                <dl className="facts">
                  <div><dt>Investors paid in</dt><dd>{formatMoney(paidIn)}</dd></div>
                  <div><dt>Investors got back</dt><dd>{formatMoney(returned)}</dd></div>
                </dl>
                {returned < paidIn && (
                  <p><strong>Investors got back less than they paid in.</strong> Continue only if the fund has nothing left to pay out.</p>
                )}
                <p>All records stay, but no calls, payments or distributions can be added. This cannot be undone.</p>
                <Form submitLabel="Yes, close this fund" onSubmit={onSubmit}>
                  <Field label="Closing date" name="closingDate" type="date" defaultValue={new Date().toLocaleDateString('en-CA')} />
                </Form>
              </>
            );
          }}
        </Loaded>}
      </Loaded>}
    </Loaded>
  );
}
