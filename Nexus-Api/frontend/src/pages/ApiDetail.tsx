import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, CheckCircle2, Copy, FlaskConical, Layers, ShieldCheck } from 'lucide-react';
import { api } from '../api/client';
import type { ApiItem, ApiVersion, Endpoint, Plan, Subscription } from '../api/types';
import { EmptyState, ErrorBanner, Loading, Panel, StatusBadge } from '../components/Layout';
import { formatDate, formatNumber } from '../utils/format';

export function ApiDetail() {
  const { id } = useParams();
  const navigate = useNavigate();
  const [item, setItem] = useState<ApiItem | null>(null);
  const [versions, setVersions] = useState<ApiVersion[]>([]);
  const [selectedVersion, setSelectedVersion] = useState<ApiVersion | null>(null);
  const [endpoints, setEndpoints] = useState<Endpoint[]>([]);
  const [plans, setPlans] = useState<Plan[]>([]);
  const [spec, setSpec] = useState('');
  const [planId, setPlanId] = useState('');
  const [message, setMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (!id) return;
    let active = true;
    Promise.all([
      api<ApiItem>(`/api/v1/apis/${id}`),
      api<ApiVersion[]>(`/api/v1/apis/${id}/versions`),
    ]).then(([apiItem, apiVersions]) => {
      if (!active) return;
      setItem(apiItem);
      setVersions(apiVersions);
      setSelectedVersion(apiVersions.find(version => version.status === 'PUBLISHED') ?? apiVersions[0] ?? null);
    }).catch(err => { if (active) setError(err instanceof Error ? err.message : 'Unable to load API'); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [id]);

  useEffect(() => {
    if (!item || !selectedVersion) return;
    let active = true;
    Promise.all([
      api<Endpoint[]>(`/api/v1/apis/${item.id}/versions/${selectedVersion.id}/endpoints`),
      api<Plan[]>(`/api/v1/apis/${item.id}/versions/${selectedVersion.id}/plans`),
      api<string>(`/api/v1/apis/${item.id}/versions/${selectedVersion.id}/spec`),
    ]).then(([endpointData, planData, specData]) => {
      if (!active) return;
      setEndpoints(endpointData);
      setPlans(planData);
      setSpec(specData ?? '');
      setPlanId(planData[0]?.id ?? '');
    }).catch(err => { if (active) setError(err instanceof Error ? err.message : 'Unable to load version details'); });
    return () => { active = false; };
  }, [item, selectedVersion]);

  async function subscribe() {
    if (!selectedVersion || !planId) return;
    setError(null);
    setMessage(null);
    try {
      const subscription = await api<Subscription>('/api/v1/subscriptions', {
        method: 'POST',
        body: JSON.stringify({ apiVersionId: selectedVersion.id, planId }),
      });
      setMessage(`Subscription ${subscription.id} submitted with status ${subscription.status}.`);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Subscription failed');
    }
  }

  if (loading) return <Loading />;
  if (error && !item) return <ErrorBanner message={error} />;
  if (!item) return <EmptyState title="API not found" message="This API may have been removed." />;

  return (
    <div className="page-stack">
      <Link className="back-link" to="/catalog"><ArrowLeft size={16} /> Back to catalog</Link>
      {error && <ErrorBanner message={error} />}
      {message && <div className="success-banner"><CheckCircle2 size={16} /> {message}</div>}
      <div className="detail-hero">
        <div><div className="eyebrow">{item.category ?? 'GENERAL'} / {item.providerOrganizationName}</div><h2>{item.name}</h2><p className="muted">{item.description}</p><div className="row-gap"><StatusBadge status={item.status} /><span className="muted small">{item.slug} · Added {formatDate(item.createdAt)}</span></div></div>
        <div className="detail-actions"><button className="secondary-button" onClick={() => navigator.clipboard?.writeText(item.slug)}><Copy size={15} /> Copy slug</button>{selectedVersion && <button className="primary-button" onClick={() => navigate(`/tester?version=${selectedVersion.id}`)}><FlaskConical size={16} /> Test API</button>}</div>
      </div>

      <div className="detail-grid">
        <div className="page-stack">
          <Panel title="Versions" subtitle="Select a version to inspect its contract">
            {versions.length === 0 ? <EmptyState title="No versions" message="This API has not published a version yet." /> : (
              <div className="version-tabs">{versions.map(version => <button key={version.id} className={`version-tab${selectedVersion?.id === version.id ? ' active' : ''}`} onClick={() => setSelectedVersion(version)}>{version.version}<StatusBadge status={version.status} /></button>)}</div>
            )}
          </Panel>
          <Panel title="Endpoints" subtitle={selectedVersion ? `${selectedVersion.basePath} · ${endpoints.length} operations` : 'No version selected'}>
            {endpoints.length === 0 ? <EmptyState title="No endpoints detected" message="The OpenAPI spec contains no parseable paths." /> : (
              <div className="table-scroll"><table><thead><tr><th>Method</th><th>Path</th><th>Summary</th></tr></thead><tbody>
                {endpoints.map((endpoint, index) => <tr key={`${endpoint.method}-${endpoint.path}-${index}`}><td><span className="method-chip">{endpoint.method}</span></td><td className="mono">{endpoint.path}</td><td>{endpoint.summary ?? '—'}</td></tr>)}
              </tbody></table></div>
            )}
          </Panel>
          <Panel title="OpenAPI contract" subtitle="Source specification">
            <pre className="code-block">{spec || 'No specification available.'}</pre>
          </Panel>
        </div>
        <div className="page-stack">
          <Panel title="Subscribe" subtitle="Request access to this version">
            {plans.length === 0 ? <EmptyState title="No plans" message="The provider has not configured plans for this version." /> : (
              <div className="form-stack">
                <label>Plan<select value={planId} onChange={e => setPlanId(e.target.value)}>{plans.map(plan => <option key={plan.id} value={plan.id}>{plan.name}</option>)}</select></label>
                {plans.find(plan => plan.id === planId) && <div className="plan-summary">
                  <p>{plans.find(plan => plan.id === planId)?.description ?? 'No description'}</p>
                  <div><Layers size={15} /> {formatNumber(plans.find(plan => plan.id === planId)?.rateLimit ?? 0)} req/min</div>
                  <div><ShieldCheck size={15} /> {formatNumber(plans.find(plan => plan.id === planId)?.quotaPerMonth ?? 0)} calls/month</div>
                </div>}
                <button className="primary-button full" onClick={subscribe} disabled={!selectedVersion}>Request access</button>
                <p className="muted small">Requests are reviewed by the provider organization before keys are issued.</p>
              </div>
            )}
          </Panel>
          <Panel title="Version details" subtitle="Lifecycle metadata">
            {selectedVersion ? <div className="kv-list">
              <div><span>Version</span><strong>{selectedVersion.version}</strong></div>
              <div><span>Base path</span><strong className="mono">{selectedVersion.basePath}</strong></div>
              <div><span>Status</span><StatusBadge status={selectedVersion.status} /></div>
              <div><span>Published</span><strong>{formatDate(selectedVersion.publishedAt)}</strong></div>
              <div><span>Changelog</span><strong>{selectedVersion.changelog ?? '—'}</strong></div>
            </div> : <EmptyState title="No version" message="Select a version first." />}
          </Panel>
        </div>
      </div>
    </div>
  );
}
