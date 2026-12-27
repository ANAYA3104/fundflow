import { useEffect, useState } from 'react';
import { Link, Navigate, NavLink, Route, Routes } from 'react-router';
import { api } from './api.js';
import { FundFlow } from './flow.jsx';
import { Icon } from './icons.jsx';
import CapitalCallsPage from './pages/CapitalCallsPage.jsx';
import CommitmentsPage from './pages/CommitmentsPage.jsx';
import FundLayout from './pages/FundLayout.jsx';
import FundsPage from './pages/FundsPage.jsx';
import InvestorsPage from './pages/InvestorsPage.jsx';
import LedgerPage from './pages/LedgerPage.jsx';
import LoginPage from './pages/LoginPage.jsx';
import OverviewPage from './pages/OverviewPage.jsx';
import ReconciliationPage from './pages/ReconciliationPage.jsx';
import WaterfallPage from './pages/WaterfallPage.jsx';

export default function App() {
  const [user, setUser] = useState(undefined); // undefined: still checking, null: not logged in

  useEffect(() => {
    const showLogin = () => setUser(null);
    window.addEventListener('logged-out', showLogin);
    api.get('/api/me').then(setUser, showLogin);
    return () => window.removeEventListener('logged-out', showLogin);
  }, []);

  if (user === undefined) return null;
  if (user === null) return <LoginPage onLogin={setUser} />;

  async function logout() {
    await api.logout().catch(() => {});
    setUser(null);
  }

  return (
    <>
      <FundFlow />
      <header className="topbar">
        <Link to="/funds" className="brand"><img src="/favicon.svg" alt="" />FundFlow</Link>
        <nav className="tabs" aria-label="Main">
          <NavLink to="/funds"><Icon name="funds" />Funds</NavLink>
          <NavLink to="/investors"><Icon name="investors" />Investors</NavLink>
        </nav>
        <span className="demo-note">Demo with made-up data, in Indian rupees</span>
        <span className="user">{user.username}</span>
        <button className="ghost" onClick={logout}>Log out</button>
      </header>
      <main>
        <Routes>
          <Route path="/funds" element={<FundsPage />} />
          <Route path="/investors" element={<InvestorsPage />} />
          <Route path="/funds/:fundId" element={<FundLayout />}>
            <Route index element={<Navigate to="overview" replace />} />
            <Route path="overview" element={<OverviewPage />} />
            <Route path="commitments" element={<CommitmentsPage />} />
            <Route path="capital-calls" element={<CapitalCallsPage />} />
            <Route path="reconciliation" element={<ReconciliationPage />} />
            <Route path="waterfall" element={<WaterfallPage />} />
            <Route path="ledger" element={<LedgerPage />} />
          </Route>
          <Route path="*" element={<Navigate to="/funds" replace />} />
        </Routes>
      </main>
    </>
  );
}
