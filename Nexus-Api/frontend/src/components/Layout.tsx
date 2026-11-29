import type { ReactNode } from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import {
  Activity, BarChart3, Boxes as ApiBoxes, Boxes, ChevronRight, FlaskConical, KeyRound, LayoutDashboard,
  LogOut, Network, Receipt, RefreshCw, ShieldCheck, Users
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';

const navigation = [
  { to: '/dashboard', label: 'Overview', icon: LayoutDashboard },
  { to: '/catalog', label: 'API Discovery', icon: Network },
  { to: '/my-apis', label: 'My APIs', icon: ApiBoxes },
  { to: '/subscriptions', label: 'Subscriptions', icon: Receipt },
  { to: '/analytics', label: 'Analytics', icon: BarChart3 },
  { to: '/tester', label: 'API Tester', icon: FlaskConical },
  { to: '/keys', label: 'API Keys', icon: KeyRound },
  { to: '/teams', label: 'Teams & Projects', icon: Users },
];

export function Layout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const isAdmin = user?.role === 'ADMIN';

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="brand">
          <div className="brand-mark"><Activity size={22} /></div>
          <div><strong>NEXUSAPI</strong><span>Enterprise Platform</span></div>
        </div>
        <nav className="nav">
          {navigation.map(item => (
            <NavLink key={item.to} to={item.to} className={({ isActive }) => `nav-item${isActive ? ' active' : ''}`}>
              <item.icon size={18} />
              <span>{item.label}</span>
              <ChevronRight size={14} className="nav-chevron" />
            </NavLink>
          ))}
          {isAdmin && (
            <NavLink to="/admin" className={({ isActive }) => `nav-item${isActive ? ' active' : ''}`}>
              <ShieldCheck size={18} /><span>Administration</span><ChevronRight size={14} className="nav-chevron" />
            </NavLink>
          )}
        </nav>
        <div className="sidebar-footer">
          <div className="env-badge"><span className="pulse" /> Platform operational</div>
          <button className="ghost-button full" onClick={() => { logout(); navigate('/login'); }}>
            <LogOut size={16} /> Sign out
          </button>
        </div>
      </aside>
      <div className="main-column">
        <header className="topbar">
          <div>
            <div className="eyebrow">NEXUSAPI / CONTROL PLANE</div>
            <h1>API Ecosystem</h1>
          </div>
          <div className="topbar-actions">
            <button className="icon-button" title="Refresh data" onClick={() => window.location.reload()}><RefreshCw size={18} /></button>
            <div className="user-chip">
              <Boxes size={16} />
              <div><strong>{user?.fullName ?? 'Developer'}</strong><span>{user?.role ?? 'USER'}</span></div>
            </div>
          </div>
        </header>
        <main className="content"><Outlet /></main>
      </div>
    </div>
  );
}

export function Panel({ title, subtitle, actions, children }: { title: string; subtitle?: string; actions?: ReactNode; children: ReactNode }) {
  return (
    <section className="panel">
      <div className="panel-header">
        <div><h2>{title}</h2>{subtitle && <p>{subtitle}</p>}</div>
        {actions}
      </div>
      {children}
    </section>
  );
}

export function StatCard({ label, value, hint, tone = 'blue', icon }: {
  label: string; value: string | number; hint?: string; tone?: 'blue' | 'green' | 'silver' | 'amber'; icon: ReactNode;
}) {
  return (
    <div className={`stat-card ${tone}`}>
      <div className="stat-icon">{icon}</div>
      <div className="stat-label">{label}</div>
      <div className="stat-value">{value}</div>
      {hint && <div className="stat-hint">{hint}</div>}
    </div>
  );
}

export function StatusBadge({ status }: { status: string }) {
  const tone = statusTone(status);
  return <span className={`badge ${tone}`}>{status}</span>;
}

function statusTone(status: string) {
  const s = status.toUpperCase();
  if (['PUBLISHED', 'ACTIVE', 'PASSED', 'HEALTHY', 'SUCCESS', '2XX'].includes(s)) return 'good';
  if (['PENDING', 'DRAFT', 'SUSPENDED', 'DEPRECATED', 'FAILED'].includes(s)) return 'warn';
  if (['REJECTED', 'CANCELLED', 'ERROR', 'REVOKED', 'EXPIRED'].includes(s)) return 'bad';
  return 'neutral';
}

export function EmptyState({ title, message }: { title: string; message: string }) {
  return <div className="empty-state"><strong>{title}</strong><span>{message}</span></div>;
}

export function ErrorBanner({ message }: { message: string | null }) {
  if (!message) return null;
  return <div className="error-banner">{message}</div>;
}

export function Loading({ label = 'Loading data…' }: { label?: string }) {
  return <div className="loading"><span className="spinner" />{label}</div>;
}
