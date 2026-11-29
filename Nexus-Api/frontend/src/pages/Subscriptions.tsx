import { useCallback, useEffect, useState } from 'react';
import { Check, CheckCircle2, Clock3, X } from 'lucide-react';
import { api } from '../api/client';
import type { Subscription } from '../api/types';
import { EmptyState, ErrorBanner, Loading, Panel, StatusBadge } from '../components/Layout';
import { useAuth } from '../context/AuthContext';
import { formatDate } from '../utils/format';

export function Subscriptions() {
  const { user } = useAuth();
  const [mine, setMine] = useState<Subscription[]>([]);
  const [pending, setPending] = useState<Subscription[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    const [own, approvals] = await Promise.all([
      api<Subscription[]>('/api/v1/subscriptions/mine'),
      user?.role === 'ADMIN' || user?.role === 'OWNER' ? api<Subscription[]>('/api/v1/subscriptions/pending') : Promise.resolve([] as Subscription[]),
    ]);
    setMine(own);
    setPending(approvals);
  }, [user?.role]);

  useEffect(() => {
    let active = true;
    load().catch(err => { if (active) setError(err instanceof Error ? err.message : 'Unable to load subscriptions'); }).finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [load]);

  async function decide(subscriptionId: string, approved: boolean) {
    setError(null);
    setSuccess(null);
    try {
      await api(`/api/v1/subscriptions/${subscriptionId}/decision`, { method: 'POST', body: JSON.stringify({ approved, reason: approved ? 'Approved by administrator' : 'Rejected by administrator' }) });
      setSuccess(approved ? 'Subscription approved.' : 'Subscription rejected.');
      await load();
    } catch (err) { setError(err instanceof Error ? err.message : 'Decision failed'); }
  }

  async function changeStatus(subscriptionId: string, action: 'cancel' | 'suspend') {
    setError(null);
    setSuccess(null);
    try {
      await api(`/api/v1/subscriptions/${subscriptionId}/${action}`, { method: 'POST' });
      setSuccess(`Subscription ${action === 'cancel' ? 'cancelled' : 'suspended'}.`);
      await load();
    } catch (err) { setError(err instanceof Error ? err.message : 'Operation failed'); }
  }

  if (loading) return <Loading />;

  return (
    <div className="page-stack">
      <div className="page-heading"><div><div className="eyebrow">ACCESS CONTROL</div><h2>Subscriptions</h2><p className="muted">Track, approve and manage API access.</p></div><div className="heading-glyph"><Clock3 size={28} /></div></div>
      {error && <ErrorBanner message={error} />}
      {success && <div className="success-banner"><CheckCircle2 size={16} /> {success}</div>}
      {pending.length > 0 && <Panel title="Pending approvals" subtitle={`${pending.length} request${pending.length === 1 ? '' : 's'} awaiting decision`}>
        <div className="table-scroll"><table><thead><tr><th>API</th><th>Organization</th><th>Plan</th><th>Requested</th><th>Actions</th></tr></thead><tbody>
          {pending.map(item => <tr key={item.id}><td><strong>{item.apiName}</strong><span className="table-sub">v{item.version}</span></td><td>{item.organizationId}</td><td>{item.planName}</td><td>{formatDate(item.requestedAt)}</td><td><div className="row-gap"><button className="icon-button good" title="Approve" onClick={() => decide(item.id, true)}><Check size={16} /></button><button className="icon-button danger" title="Reject" onClick={() => decide(item.id, false)}><X size={16} /></button></div></td></tr>)}
        </tbody></table></div>
      </Panel>}
      <Panel title="My subscriptions" subtitle={`${mine.length} total`}>
        {mine.length === 0 ? <EmptyState title="No subscriptions" message="Discover an API and request a plan to get started." /> : (
          <div className="table-scroll"><table><thead><tr><th>API</th><th>Plan</th><th>Status</th><th>Requested</th><th>Actions</th></tr></thead><tbody>
            {mine.map(item => <tr key={item.id}><td><strong>{item.apiName}</strong><span className="table-sub">v{item.version}</span></td><td>{item.planName}</td><td><StatusBadge status={item.status} /></td><td>{formatDate(item.requestedAt)}</td><td><div className="row-gap">{item.status === 'ACTIVE' && <button className="link-button" onClick={() => changeStatus(item.id, 'suspend')}>Suspend</button>}{!['CANCELLED', 'REJECTED'].includes(item.status) && <button className="link-button destructive" onClick={() => changeStatus(item.id, 'cancel')}>Cancel</button>}</div></td></tr>)}
          </tbody></table></div>
        )}
      </Panel>
    </div>
  );
}
