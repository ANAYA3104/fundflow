import { Link, NavLink, Outlet, useParams } from 'react-router';
import { Loaded } from '../components.jsx';
import { useData } from '../hooks.js';
import { Icon } from '../icons.jsx';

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
          <h1>{data.name}</h1>
          <p className="fund-facts">
            Vintage {data.vintageYear}. {data.closed ? 'Closed to new investors.' : 'Open for new investors.'}
          </p>
          <nav className="tabs sections" aria-label="Fund sections">
            {TABS.map(([path, label]) => <NavLink key={path} to={path}><Icon name={path} />{label}</NavLink>)}
          </nav>
          <Outlet context={{ fund: data, reloadFund: fund.reload }} />
        </>
      )}
    </Loaded>
  );
}
