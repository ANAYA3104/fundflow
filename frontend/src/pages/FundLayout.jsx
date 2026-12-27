import { Link, NavLink, Outlet, useNavigate, useParams } from 'react-router';
import { api } from '../api.js';
import { DialogButton, Form, Loaded } from '../components.jsx';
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
              <p>Vintage {data.vintageYear}. {data.closed ? 'Closed to new investors.' : 'Open for new investors.'}</p>
            </div>
            <DeleteFund fund={data} />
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

/** A fund with money history cannot be deleted, so the pop-up says why instead of asking. */
function DeleteFund({ fund }) {
  const navigate = useNavigate();
  const toast = useToast();

  async function deleteFund() {
    await api.delete(`/api/funds/${fund.id}`);
    toast(`${fund.name} was deleted`);
    navigate('/funds');
  }

  return (
    <DialogButton label="Delete fund" title={fund.closed ? 'This fund cannot be deleted' : `Delete ${fund.name}?`} className="ghost">
      {() => fund.closed ? (
        <p>{fund.name} has already called capital. Its payments and ledger are financial records, so they must be kept.</p>
      ) : (
        <>
          <p>This deletes the fund and the promises made to it. The investors stay. This cannot be undone.</p>
          <Form submitLabel="Yes, delete this fund" onSubmit={deleteFund} />
        </>
      )}
    </DialogButton>
  );
}
