import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { CheckCircle2, Layers, Plus, Radio, Route as RouteIcon, Trash2 } from 'lucide-react';
import { api } from '../api/client';
import type { ApiItem, ApiVersion, Plan, Route } from '../api/types';
import { EmptyState, ErrorBanner, Loading, Panel, StatusBadge } from '../components/Layout';
import { formatDate } from '../utils/format';

const sampleSpec = `openapi: 3.0.3
info:
  title: Example API
  version: 1.0.0
paths:
  /health:
    get:
      summary: Health check
      responses:
        '200':
          description: OK
`;

export function MyApis() {
  const [apis, setApis] = useState<ApiItem[]>([]);
  const [selected, setSelected] = useState<ApiItem | null>(null);
  const [versions, setVersions] = useState<ApiVersion[]>([]);
  const [plans, setPlans] = useState<Plan[]>([]);
  const [routes, setRoutes] = useState<Route[]>([]);
  const [selectedVersion, setSelectedVersion] = useState<ApiVersion | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  const [apiForm, setApiForm] = useState({ name: '', slug: '', description: '', category: '', visibility: 'PUBLIC' });
  const [versionForm, setVersionForm] = useState({ version: '1.0.0', basePath: '/v1', openApiSpec: sampleSpec, changelog: '' });
  const [planForm, setPlanForm] = useState({ name: 'Developer', description: '', rateLimit: '60', quotaPerMonth: '10000', priceCents: '0', interval: 'MONTHLY' });
  const [routeForm, setRouteForm] = useState({ name: 'Primary', path: '/v1', methods: 'GET,POST,PUT,DELETE,PATCH', targetUrl: '', canaryUrl: '', canaryWeight: '0', authType: 'API_KEY_OR_JWT', rateLimit: '60', requiredQueryParams: '' });

  const loadApis = useCallback(async () => {
    const data = await api<ApiItem[]>('/api/v1/apis/mine');
    setApis(data);
    setSelected(current => current ? data.find(item => item.id === current.id) ?? data[0] ?? null : data[0] ?? null);
  }, []);

  const loadVersions = useCallback(async (apiId: string) => {
    const data = await api<ApiVersion[]>('/api/v1/apis/' + apiId + '/versions');
    setVersions(data);
    setSelectedVersion(current => current ? data.find(item => item.id === current.id) ?? data[0] ?? null : data[0] ?? null);
  }, []);

  const loadVersionDetails = useCallback(async (apiId: string, versionId: string) => {
    const [planData, routeData] = await Promise.all([
      api<Plan[]>(`/api/v1/apis/${apiId}/versions/${versionId}/plans`),
      api<Route[]>(`/api/v1/apis/${apiId}/versions/${versionId}/routes`),
    ]);
    setPlans(planData);
    setRoutes(routeData);
  }, []);

  useEffect(() => {
    let active = true;
    loadApis().catch(err => { if (active) setError(err instanceof Error ? err.message : 'Unable to load APIs'); }).finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [loadApis]);

  useEffect(() => {
    if (!selected) { setVersions([]); setSelectedVersion(null); return; }
    let active = true;
    loadVersions(selected.id).catch(err => { if (active) setError(err instanceof Error ? err.message : 'Unable to load versions'); });
    return () => { active = false; };
  }, [selected, loadVersions]);

  useEffect(() => {
    if (!selected || !selectedVersion) { setPlans([]); setRoutes([]); return; }
    let active = true;
    loadVersionDetails(selected.id, selectedVersion.id).catch(err => { if (active) setError(err instanceof Error ? err.message : 'Unable to load plans and routes'); });
    return () => { active = false; };
  }, [selected, selectedVersion, loadVersionDetails]);

  function notifyError(err: unknown) { setError(err instanceof Error ? err.message : 'Operation failed'); setSuccess(null); }
  function notifySuccess(message: string) { setSuccess(message); setError(null); }

  async function createApi(event: FormEvent) {
    event.preventDefault();
    try {
      await api('/api/v1/apis', { method: 'POST', body: JSON.stringify(apiForm) });
      setApiForm({ name: '', slug: '', description: '', category: '', visibility: 'PUBLIC' });
      await loadApis();
      notifySuccess('API created.');
    } catch (err) { notifyError(err); }
  }

  async function createVersion(event: FormEvent) {
    event.preventDefault();
    if (!selected) return;
    try {
      await api(`/api/v1/apis/${selected.id}/versions`, { method: 'POST', body: JSON.stringify(versionForm) });
      setVersionForm({ ...versionForm, version: '', changelog: '' });
      await loadVersions(selected.id);
      notifySuccess('Version created.');
    } catch (err) { notifyError(err); }
  }

  async function changeVersionStatus(action: 'publish' | 'deprecate') {
    if (!selected || !selectedVersion) return;
    try {
      const updated = await api<ApiVersion>(`/api/v1/apis/${selected.id}/versions/${selectedVersion.id}/${action}`, { method: 'POST' });
      setSelectedVersion(updated);
      await loadVersions(selected.id);
      notifySuccess(`Version ${updated.version} ${action === 'publish' ? 'published' : 'deprecated'}.`);
    } catch (err) { notifyError(err); }
  }

  async function createPlan(event: FormEvent) {
    event.preventDefault();
    if (!selected || !selectedVersion) return;
    try {
      await api(`/api/v1/apis/${selected.id}/versions/${selectedVersion.id}/plans`, {
        method: 'POST',
        body: JSON.stringify({ ...planForm, rateLimit: Number(planForm.rateLimit), quotaPerMonth: Number(planForm.quotaPerMonth), priceCents: Number(planForm.priceCents) }),
      });
      await loadVersionDetails(selected.id, selectedVersion.id);
      notifySuccess('Plan created.');
    } catch (err) { notifyError(err); }
  }

  async function createRoute(event: FormEvent) {
    event.preventDefault();
    if (!selected || !selectedVersion) return;
    try {
      await api(`/api/v1/apis/${selected.id}/versions/${selectedVersion.id}/routes`, {
        method: 'POST',
        body: JSON.stringify({ ...routeForm, canaryWeight: Number(routeForm.canaryWeight), rateLimit: Number(routeForm.rateLimit) }),
      });
      await loadVersionDetails(selected.id, selectedVersion.id);
      notifySuccess('Route created and published to the gateway.');
    } catch (err) { notifyError(err); }
  }

  async function deleteRoute(routeId: string) {
    if (!selected || !selectedVersion) return;
    try {
      await api(`/api/v1/apis/${selected.id}/versions/${selectedVersion.id}/routes/${routeId}`, { method: 'DELETE' });
      await loadVersionDetails(selected.id, selectedVersion.id);
      notifySuccess('Route removed.');
    } catch (err) { notifyError(err); }
  }

  if (loading) return <Loading />;

  return (
    <div className="page-stack">
      <div className="page-heading"><div><div className="eyebrow">PROVIDER WORKSPACE</div><h2>My APIs</h2><p className="muted">Publish contracts, define plans, configure gateway routes.</p></div><div className="heading-glyph"><Layers size={28} /></div></div>
      {error && <ErrorBanner message={error} />}
      {success && <div className="success-banner"><CheckCircle2 size={16} /> {success}</div>}

      <div className="two-column">
        <Panel title="Create API" subtitle="A new catalog entry in your organization">
          <form className="form-stack" onSubmit={createApi}>
            <div className="form-grid"><label>Name<input value={apiForm.name} onChange={e => setApiForm({ ...apiForm, name: e.target.value })} required /></label><label>Slug<input value={apiForm.slug} onChange={e => setApiForm({ ...apiForm, slug: e.target.value })} placeholder="payments-api" /></label></div>
            <label>Description<textarea rows={2} value={apiForm.description} onChange={e => setApiForm({ ...apiForm, description: e.target.value })} /></label>
            <div className="form-grid"><label>Category<input value={apiForm.category} onChange={e => setApiForm({ ...apiForm, category: e.target.value })} placeholder="Fintech" /></label><label>Visibility<select value={apiForm.visibility} onChange={e => setApiForm({ ...apiForm, visibility: e.target.value })}><option>PUBLIC</option><option>PRIVATE</option><option>INTERNAL</option></select></label></div>
            <button className="primary-button" type="submit"><Plus size={16} /> Create API</button>
          </form>
        </Panel>
        <Panel title="Your catalog" subtitle={`${apis.length} APIs`}>
          {apis.length === 0 ? <EmptyState title="No APIs" message="Create your first API using the form." /> : <div className="api-mini-list">{apis.map(item => <button key={item.id} className={`mini-row clickable${selected?.id === item.id ? ' selected' : ''}`} onClick={() => setSelected(item)}><div><strong>{item.name}</strong><span>{item.slug} · {item.versionCount} versions</span></div><StatusBadge status={item.status} /></button>)}</div>}
        </Panel>
      </div>

      {selected && (
        <>
          <Panel title={`${selected.name} — versions`} subtitle={`Created ${formatDate(selected.createdAt)}`}>
            <div className="two-column tight">
              <form className="form-stack" onSubmit={createVersion}>
                <h3>New version</h3>
                <div className="form-grid"><label>Version<input value={versionForm.version} onChange={e => setVersionForm({ ...versionForm, version: e.target.value })} required /></label><label>Base path<input value={versionForm.basePath} onChange={e => setVersionForm({ ...versionForm, basePath: e.target.value })} /></label></div>
                <label>OpenAPI specification<textarea rows={7} className="mono" value={versionForm.openApiSpec} onChange={e => setVersionForm({ ...versionForm, openApiSpec: e.target.value })} required /></label>
                <label>Changelog<input value={versionForm.changelog} onChange={e => setVersionForm({ ...versionForm, changelog: e.target.value })} /></label>
                <button className="primary-button" type="submit"><Plus size={16} /> Add version</button>
              </form>
              <div className="api-mini-list">{versions.length === 0 ? <EmptyState title="No versions" message="Add a version with an OpenAPI specification." /> : versions.map(version => <button key={version.id} className={`mini-row clickable${selectedVersion?.id === version.id ? ' selected' : ''}`} onClick={() => setSelectedVersion(version)}><div><strong>v{version.version}</strong><span>{version.basePath} · {version.endpointCount} endpoints</span></div><StatusBadge status={version.status} /></button>)}</div>
            </div>
          </Panel>

          {selectedVersion && (
            <>
              <div className="detail-toolbar"><div><strong>v{selectedVersion.version}</strong><span>{selectedVersion.basePath}</span></div><div className="row-gap"><button className="secondary-button" onClick={() => changeVersionStatus('publish')}><Radio size={15} /> Publish</button><button className="secondary-button" onClick={() => changeVersionStatus('deprecate')}>Deprecate</button></div></div>
              <div className="two-column">
                <Panel title="Plans" subtitle="Commercial access tiers">
                  <form className="form-stack" onSubmit={createPlan}>
                    <div className="form-grid"><label>Name<input value={planForm.name} onChange={e => setPlanForm({ ...planForm, name: e.target.value })} required /></label><label>Interval<select value={planForm.interval} onChange={e => setPlanForm({ ...planForm, interval: e.target.value })}><option>MONTHLY</option><option>YEARLY</option><option>ONE_TIME</option></select></label></div>
                    <label>Description<input value={planForm.description} onChange={e => setPlanForm({ ...planForm, description: e.target.value })} /></label>
                    <div className="form-grid"><label>Rate limit<input type="number" min="1" value={planForm.rateLimit} onChange={e => setPlanForm({ ...planForm, rateLimit: e.target.value })} /></label><label>Quota / month<input type="number" min="1" value={planForm.quotaPerMonth} onChange={e => setPlanForm({ ...planForm, quotaPerMonth: e.target.value })} /></label></div>
                    <label>Price (cents)<input type="number" min="0" value={planForm.priceCents} onChange={e => setPlanForm({ ...planForm, priceCents: e.target.value })} /></label>
                    <button className="secondary-button" type="submit"><Plus size={15} /> Add plan</button>
                  </form>
                  <div className="list-divider" />
                  {plans.length === 0 ? <EmptyState title="No plans" message="Create a plan before subscribers request access." /> : <div className="kv-list">{plans.map(plan => <div key={plan.id}><span>{plan.name}</span><strong>{plan.rateLimit}/min · {plan.quotaPerMonth}/mo</strong></div>)}</div>}
                </Panel>
                <Panel title="Gateway routes" subtitle="Live forwarding configuration">
                  <form className="form-stack" onSubmit={createRoute}>
                    <div className="form-grid"><label>Name<input value={routeForm.name} onChange={e => setRouteForm({ ...routeForm, name: e.target.value })} required /></label><label>Methods<input value={routeForm.methods} onChange={e => setRouteForm({ ...routeForm, methods: e.target.value })} /></label></div>
                    <div className="form-grid"><label>Route path<input value={routeForm.path} onChange={e => setRouteForm({ ...routeForm, path: e.target.value })} required /></label><label>Target URL<input value={routeForm.targetUrl} onChange={e => setRouteForm({ ...routeForm, targetUrl: e.target.value })} required placeholder="https://api.example.com" /></label></div>
                    <div className="form-grid"><label>Canary URL<input value={routeForm.canaryUrl} onChange={e => setRouteForm({ ...routeForm, canaryUrl: e.target.value })} /></label><label>Canary weight %<input type="number" min="0" max="100" value={routeForm.canaryWeight} onChange={e => setRouteForm({ ...routeForm, canaryWeight: e.target.value })} /></label></div>
                    <div className="form-grid"><label>Auth type<select value={routeForm.authType} onChange={e => setRouteForm({ ...routeForm, authType: e.target.value })}><option>API_KEY_OR_JWT</option><option>API_KEY</option><option>JWT</option><option>HMAC</option><option>NONE</option></select></label><label>Rate limit<input type="number" min="1" value={routeForm.rateLimit} onChange={e => setRouteForm({ ...routeForm, rateLimit: e.target.value })} /></label></div>
                    <label>Required query params<input value={routeForm.requiredQueryParams} onChange={e => setRouteForm({ ...routeForm, requiredQueryParams: e.target.value })} placeholder="symbol,page" /></label>
                    <button className="primary-button" type="submit"><RouteIcon size={15} /> Publish route</button>
                  </form>
                  <div className="list-divider" />
                  {routes.length === 0 ? <EmptyState title="No routes" message="Configure a route to make this version callable through /gateway." /> : <div className="route-list">{routes.map(route => <div key={route.id} className="route-row"><div><strong className="mono">{route.path}</strong><span>{route.methods} → {route.targetUrl}</span></div><div className="row-gap"><StatusBadge status={route.status} /><button className="icon-button danger" title="Delete route" onClick={() => deleteRoute(route.id)}><Trash2 size={15} /></button></div></div>)}</div>}
                </Panel>
              </div>
            </>
          )}
        </>
      )}
    </div>
  );
}
