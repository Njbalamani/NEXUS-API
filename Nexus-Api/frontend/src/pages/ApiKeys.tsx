import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { CheckCircle2, Copy, KeyRound, RefreshCw, Trash2 } from 'lucide-react';
import { api } from '../api/client';
import type { ApiKeyItem, Subscription } from '../api/types';
import { EmptyState, ErrorBanner, Loading, Panel, StatusBadge } from '../components/Layout';
import { formatDate } from '../utils/format';

export function ApiKeys() {
  const [keys, setKeys] = useState<ApiKeyItem[]>([]);
  const [subscriptions, setSubscriptions] = useState<Subscription[]>([]);
  const [form, setForm] = useState({ name: '', subscriptionId: '', expiresAt: '' });
  const [revealed, setRevealed] = useState<ApiKeyItem | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    const [keyData, subscriptionData] = await Promise.all([
      api<ApiKeyItem[]>('/api/v1/api-keys'),
      api<Subscription[]>('/api/v1/subscriptions/mine'),
    ]);
    setKeys(keyData);
    setSubscriptions(subscriptionData.filter(item => item.status === 'ACTIVE'));
  }, []);

  useEffect(() => {
    let active = true;
    load().catch(err => { if (active) setError(err instanceof Error ? err.message : 'Unable to load API keys'); }).finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [load]);

  async function create(event: FormEvent) {
    event.preventDefault();
    setError(null);
    try {
      const created = await api<ApiKeyItem>('/api/v1/api-keys', {
        method: 'POST',
        body: JSON.stringify({
          name: form.name,
          subscriptionId: form.subscriptionId || null,
          expiresAt: form.expiresAt ? new Date(form.expiresAt).toISOString() : null,
        }),
      });
      setRevealed(created);
      setForm({ name: '', subscriptionId: '', expiresAt: '' });
      setSuccess('API key created. Copy the secret now — it is shown only once.');
      await load();
    } catch (err) { setError(err instanceof Error ? err.message : 'Unable to create key'); }
  }

  async function rotate(keyId: string) {
    setError(null);
    try {
      const rotated = await api<ApiKeyItem>(`/api/v1/api-keys/${keyId}/rotate`, { method: 'POST' });
      setRevealed(rotated);
      setSuccess('API key rotated. Update your clients with the new secret.');
      await load();
    } catch (err) { setError(err instanceof Error ? err.message : 'Unable to rotate key'); }
  }

  async function revoke(keyId: string) {
    setError(null);
    try {
      await api(`/api/v1/api-keys/${keyId}`, { method: 'DELETE' });
      setSuccess('API key revoked.');
      await load();
    } catch (err) { setError(err instanceof Error ? err.message : 'Unable to revoke key'); }
  }

  if (loading) return <Loading />;

  return (
    <div className="page-stack">
      <div className="page-heading"><div><div className="eyebrow">CREDENTIALS</div><h2>API Keys</h2><p className="muted">Create, rotate and revoke credentials for gateway access.</p></div><div className="heading-glyph"><KeyRound size={28} /></div></div>
      {error && <ErrorBanner message={error} />}
      {success && <div className="success-banner"><CheckCircle2 size={16} /> {success}</div>}
      {revealed && <Panel title="New credential" subtitle="Shown once — store it securely">
        <div className="secret-box"><div><span>API key</span><code>{revealed.key}</code><button className="icon-button" onClick={() => navigator.clipboard?.writeText(revealed.key ?? '')}><Copy size={15} /></button></div><div><span>Signing secret</span><code>{revealed.signingSecret}</code><button className="icon-button" onClick={() => navigator.clipboard?.writeText(revealed.signingSecret ?? '')}><Copy size={15} /></button></div><div><span>Gateway header</span><code>X-API-Key: &lt;your key&gt;</code></div></div>
      </Panel>}
      <div className="two-column">
        <Panel title="Create key" subtitle="Scoped to a subscription or your organization">
          <form className="form-stack" onSubmit={create}>
            <label>Name<input value={form.name} onChange={e => setForm({ ...form, name: e.target.value })} required placeholder="Production service" /></label>
            <label>Subscription<select value={form.subscriptionId} onChange={e => setForm({ ...form, subscriptionId: e.target.value })}><option value="">Organization default</option>{subscriptions.map(item => <option key={item.id} value={item.id}>{item.apiName} v{item.version}</option>)}</select></label>
            <label>Expires at (optional)<input type="datetime-local" value={form.expiresAt} onChange={e => setForm({ ...form, expiresAt: e.target.value })} /></label>
            <button className="primary-button" type="submit"><KeyRound size={16} /> Generate key</button>
          </form>
        </Panel>
        <Panel title="Security notes" subtitle="Best practices">
          <div className="note-list">
            <div><strong>Use HMAC</strong><span>Sign timestamp + method + path with your signing secret for high-value APIs.</span></div>
            <div><strong>Rotate regularly</strong><span>Rotation issues a new secret; revoke the old key after clients are updated.</span></div>
            <div><strong>Scope by subscription</strong><span>Keys tied to a subscription inherit its rate limits and monthly quota.</span></div>
          </div>
        </Panel>
      </div>
      <Panel title="Active credentials" subtitle={`${keys.length} keys`}>
        {keys.length === 0 ? <EmptyState title="No API keys" message="Create a key to call protected gateway routes." /> : <div className="table-scroll"><table><thead><tr><th>Name</th><th>Key</th><th>Subscription</th><th>Status</th><th>Created</th><th>Last used</th><th>Actions</th></tr></thead><tbody>
          {keys.map(key => <tr key={key.id}><td><strong>{key.name}</strong></td><td className="mono">{key.keyPrefix}••••{key.lastFour}</td><td className="mono small">{key.subscriptionId ?? '—'}</td><td><StatusBadge status={key.status} /></td><td>{formatDate(key.createdAt)}</td><td>{formatDate(key.lastUsedAt)}</td><td><div className="row-gap">{key.status !== 'REVOKED' && <><button className="icon-button" title="Rotate" onClick={() => rotate(key.id)}><RefreshCw size={15} /></button><button className="icon-button danger" title="Revoke" onClick={() => revoke(key.id)}><Trash2 size={15} /></button></>}</div></td></tr>)}
        </tbody></table></div>}
      </Panel>
    </div>
  );
}
