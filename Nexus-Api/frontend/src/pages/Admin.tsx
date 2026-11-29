import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { Activity, Building2, Check, ScrollText, ShieldCheck, X } from 'lucide-react';
import { api } from '../api/client';
import type { AuditLog, Organization, PlatformSummary, Route, Subscription } from '../api/types';
import { EmptyState, ErrorBanner, Loading, Panel, StatCard, StatusBadge } from '../components/Layout';
import { formatDate, formatPercent } from '../utils/format';

type Tab = 'overview' | 'organizations' | 'approvals' | 'audit' | 'governance';

export function Admin() {
  const [tab, setTab] = useState<Tab>('overview');
  const [summary, setSummary] = useState<PlatformSummary | null>(null);
  const [organizations, setOrganizations] = useState<Organization[]>([]);
  const [subscriptions, setSubscriptions] = useState<Subscription[]>([]);
  const [auditLogs, setAuditLogs] = useState<AuditLog[]>([]);
  const [routes, setRoutes] = useState<Route[]>([]);
  const [orgForm, setOrgForm] = useState({ name: '', domain: '', plan: 'ENTERPRISE' });
  const [versionId, setVersionId] = useState('');
  const [governanceAction, setGovernanceAction] = useState('publish');
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    const [summaryData, orgData, subscriptionData, auditData] = await Promise.all([
      api<PlatformSummary>('/api/v1/admin/summary'),
      api<Organization[]>('/api/v1/admin/organizations'),
      api<Subscription[]>('/api/v1/admin/subscriptions'),
      api<AuditLog[]>('/api/v1/admin/audit-logs?page=0&size=100'),
    ]);
    setSummary(summaryData);
    setOrganizations(orgData);
    setSubscriptions(subscriptionData);
    setAuditLogs(auditData);
  }, []);

  useEffect(() => {
    let active = true;
    load().catch(err => { if (active) setError(err instanceof Error ? err.message : 'Unable to load administration data'); }).finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [load]);

  useEffect(() => {
    if (!versionId.trim()) { setRoutes([]); return; }
    let active = true;
    api<Route[]>(`/api/v1/admin/apis/${versionId}/routes`).then(data => { if (active) setRoutes(data); }).catch(() => { if (active) setRoutes([]); });
    return () => { active = false; };
  }, [versionId]);

  async function createOrganization(event: FormEvent) {
    event.preventDefault();
    try {
      await api('/api/v1/admin/organizations', { method: 'POST', body: JSON.stringify(orgForm) });
      setOrgForm({ name: '', domain: '', plan: 'ENTERPRISE' });
      setSuccess('Organization created.');
      await load();
    } catch (err) { setError(err instanceof Error ? err.message : 'Unable to create organization'); }
  }

  async function updateStatus(id: string, status: string) {
    try {
      await api(`/api/v1/admin/organizations/${id}/status`, { method: 'PATCH', body: JSON.stringify({ status }) });
      setSuccess(`Organization ${status.toLowerCase()}.`);
      await load();
    } catch (err) { setError(err instanceof Error ? err.message : 'Unable to update organization'); }
  }

  async function decide(id: string, approved: boolean) {
    try {
      await api(`/api/v1/subscriptions/${id}/decision`, { method: 'POST', body: JSON.stringify({ approved, reason: approved ? 'Approved by admin' : 'Rejected by admin' }) });
      setSuccess(approved ? 'Subscription approved.' : 'Subscription rejected.');
      await load();
    } catch (err) { setError(err instanceof Error ? err.message : 'Decision failed'); }
  }

  async function govern(event: FormEvent) {
    event.preventDefault();
    if (!versionId.trim()) return;
    try {
      await api(`/api/v1/admin/apis/${versionId}/governance?action=${governanceAction}`, { method: 'POST' });
      setSuccess(`Version ${governanceAction} action applied.`);
    } catch (err) { setError(err instanceof Error ? err.message : 'Governance action failed'); }
  }

  if (loading) return <Loading />;

  return (
    <div className="page-stack">
      <div className="page-heading"><div><div className="eyebrow">PLATFORM CONTROL</div><h2>Administration</h2><p className="muted">Platform-wide governance, approvals and audit trail.</p></div><div className="heading-glyph"><ShieldCheck size={28} /></div></div>
      {error && <ErrorBanner message={error} />}
      {success && <div className="success-banner">{success}</div>}
      <div className="tabs">{([
        ['overview', 'Overview'], ['organizations', 'Organizations'], ['approvals', 'Approvals'], ['audit', 'Audit log'], ['governance', 'Governance'],
      ] as [Tab, string][]).map(([value, label]) => <button key={value} className={`tab${tab === value ? ' active' : ''}`} onClick={() => setTab(value)}>{label}</button>)}</div>

      {tab === 'overview' && <>
        <div className="stat-grid">
          <StatCard label="Organizations" value={summary?.organizations ?? 0} icon={<Building2 size={20} />} />
          <StatCard label="Published APIs" value={`${summary?.publishedApis ?? 0}/${summary?.apis ?? 0}`} icon={<Activity size={20} />} />
          <StatCard label="Pending approvals" value={summary?.pendingSubscriptions ?? 0} icon={<ShieldCheck size={20} />} />
          <StatCard label="24h error rate" value={formatPercent(summary?.errorRateLast24Hours ?? 0)} icon={<ScrollText size={20} />} />
        </div>
        <Panel title="Platform snapshot" subtitle={`Generated ${formatDate(summary?.generatedAt)}`}>
          <div className="kv-list wide"><div><span>Users</span><strong>{summary?.users ?? 0}</strong></div><div><span>Subscriptions</span><strong>{summary?.subscriptions ?? 0}</strong></div><div><span>API keys</span><strong>{summary?.apiKeys ?? 0}</strong></div><div><span>Requests last 24h</span><strong>{summary?.requestsLast24Hours ?? 0}</strong></div></div>
        </Panel>
      </>}

      {tab === 'organizations' && <div className="two-column">
        <Panel title="Create organization" subtitle="Onboard a new tenant"><form className="form-stack" onSubmit={createOrganization}><label>Name<input value={orgForm.name} onChange={e => setOrgForm({ ...orgForm, name: e.target.value })} required /></label><label>Domain<input value={orgForm.domain} onChange={e => setOrgForm({ ...orgForm, domain: e.target.value })} /></label><label>Plan<input value={orgForm.plan} onChange={e => setOrgForm({ ...orgForm, plan: e.target.value })} /></label><button className="primary-button" type="submit"><Building2 size={16} /> Create organization</button></form></Panel>
        <Panel title="Organizations" subtitle={`${organizations.length} tenants`}>{organizations.length === 0 ? <EmptyState title="No organizations" message="Create the first tenant." /> : <div className="table-scroll"><table><thead><tr><th>Name</th><th>Status</th><th>Plan</th><th>Actions</th></tr></thead><tbody>{organizations.map(org => <tr key={org.id}><td><strong>{org.name}</strong><span className="table-sub">{org.slug}</span></td><td><StatusBadge status={org.status} /></td><td>{org.plan ?? '—'}</td><td><div className="row-gap"><button className="link-button" onClick={() => updateStatus(org.id, 'SUSPENDED')}>Suspend</button><button className="link-button" onClick={() => updateStatus(org.id, 'ACTIVE')}>Activate</button></div></td></tr>)}</tbody></table></div>}</Panel>
      </div>}

      {tab === 'approvals' && <Panel title="All subscriptions" subtitle={`${subscriptions.length} requests`}>{subscriptions.length === 0 ? <EmptyState title="No subscriptions" message="Access requests will appear here." /> : <div className="table-scroll"><table><thead><tr><th>API</th><th>Plan</th><th>Status</th><th>Requested</th><th>Actions</th></tr></thead><tbody>{subscriptions.map(item => <tr key={item.id}><td><strong>{item.apiName}</strong><span className="table-sub">v{item.version}</span></td><td>{item.planName}</td><td><StatusBadge status={item.status} /></td><td>{formatDate(item.requestedAt)}</td><td><div className="row-gap">{item.status === 'PENDING' && <><button className="icon-button good" title="Approve" onClick={() => decide(item.id, true)}><Check size={16} /></button><button className="icon-button danger" title="Reject" onClick={() => decide(item.id, false)}><X size={16} /></button></>}</div></td></tr>)}</tbody></table></div>}</Panel>}

      {tab === 'audit' && <Panel title="Audit trail" subtitle="Administrative and provider actions">{auditLogs.length === 0 ? <EmptyState title="No audit events" message="Actions will be recorded here." /> : <div className="table-scroll"><table><thead><tr><th>Time</th><th>Actor</th><th>Action</th><th>Resource</th><th>Details</th></tr></thead><tbody>{auditLogs.map(log => <tr key={log.id}><td>{formatDate(log.timestamp)}</td><td>{log.actorEmail ?? 'system'}</td><td><span className="method-chip">{log.action}</span></td><td>{log.resourceType} <span className="muted small">{log.resourceId ?? ''}</span></td><td>{log.details ?? '—'}</td></tr>)}</tbody></table></div>}</Panel>}

      {tab === 'governance' && <div className="two-column">
        <Panel title="Version governance" subtitle="Publish or deprecate any API version"><form className="form-stack" onSubmit={govern}><label>Version ID<input value={versionId} onChange={e => setVersionId(e.target.value)} placeholder="UUID" required /></label><label>Action<select value={governanceAction} onChange={e => setGovernanceAction(e.target.value)}><option value="publish">Publish</option><option value="deprecate">Deprecate</option></select></label><button className="primary-button" type="submit"><ShieldCheck size={16} /> Apply action</button></form></Panel>
        <Panel title="Version routes" subtitle={versionId ? `Routes for ${versionId}` : 'Enter a version ID first'}>{routes.length === 0 ? <EmptyState title="No routes" message="No active routes were found for this version." /> : <div className="kv-list">{routes.map(route => <div key={route.id}><span className="mono">{route.path}</span><strong className="small">{route.methods}</strong></div>)}</div>}</Panel>
      </div>}
    </div>
  );
}
