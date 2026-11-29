import { useCallback, useEffect, useMemo, useState, type FormEvent } from 'react';
import { useSearchParams } from 'react-router-dom';
import { Activity, FlaskConical, History, Play, RefreshCw } from 'lucide-react';
import { api } from '../api/client';
import type { ApiItem, ApiVersion, Endpoint, HealthResult, TestRun } from '../api/types';
import { EmptyState, ErrorBanner, Loading, Panel, StatusBadge } from '../components/Layout';
import { formatDate, formatMs } from '../utils/format';

interface VersionOption { version: ApiVersion; apiName: string }

export function Tester() {
  const [searchParams] = useSearchParams();
  const [options, setOptions] = useState<VersionOption[]>([]);
  const [selectedId, setSelectedId] = useState(searchParams.get('version') ?? '');
  const [endpoints, setEndpoints] = useState<Endpoint[]>([]);
  const [history, setHistory] = useState<TestRun[]>([]);
  const [health, setHealth] = useState<HealthResult[]>([]);
  const [form, setForm] = useState({ method: 'GET', path: '/v1/health', headers: '{\n  "Accept": "application/json"\n}', body: '', expectedStatus: '200', expectedBodyContains: '', baseUrl: 'http://localhost:8080' });
  const [error, setError] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [loading, setLoading] = useState(true);

  const selected = useMemo(() => options.find(option => option.version.id === selectedId) ?? null, [options, selectedId]);

  const loadHistory = useCallback(async (versionId: string) => {
    const suffix = versionId ? `?apiVersionId=${versionId}` : '';
    setHistory(await api<TestRun[]>(`/api/v1/testing/runs${suffix}`));
  }, []);

  useEffect(() => {
    let active = true;
    async function load() {
      const [mine, discoverable] = await Promise.all([
        api<ApiItem[]>('/api/v1/apis/mine'),
        api<ApiItem[]>('/api/v1/apis/discover'),
      ]);
      const all = Array.from(new Map([...mine, ...discoverable].map(item => [item.id, item])).values());
      const versionLists = await Promise.all(all.map(async item => {
        try { return (await api<ApiVersion[]>(`/api/v1/apis/${item.id}/versions`)).map(version => ({ version, apiName: item.name })); }
        catch { return [] as VersionOption[]; }
      }));
      const flattened = versionLists.flat();
      if (!active) return;
      setOptions(flattened);
      setSelectedId(current => current && flattened.some(option => option.version.id === current) ? current : flattened[0]?.version.id ?? '');
    }
    load().catch(err => { if (active) setError(err instanceof Error ? err.message : 'Unable to load API versions'); }).finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, []);

  useEffect(() => {
    if (!selectedId) { setEndpoints([]); return; }
    let active = true;
    Promise.all([api<Endpoint[]>(`/api/v1/apis/${selected?.version.apiId}/versions/${selectedId}/endpoints`).catch(() => [] as Endpoint[]), loadHistory(selectedId)])
      .then(([endpointData]) => { if (!active) return; setEndpoints(endpointData); })
      .catch(err => { if (active) setError(err instanceof Error ? err.message : 'Unable to load tester data'); });
    return () => { active = false; };
  }, [selectedId, selected?.version.apiId, loadHistory]);

  function useEndpoint(endpoint: Endpoint) {
    setForm(current => ({ ...current, method: endpoint.method, path: endpoint.path }));
  }

  async function runTest(event?: FormEvent) {
    event?.preventDefault();
    if (!selectedId) { setError('Select an API version first'); return; }
    setBusy(true);
    setError(null);
    setMessage(null);
    try {
      let headers: Record<string, string> = {};
      if (form.headers.trim()) headers = JSON.parse(form.headers) as Record<string, string>;
      const result = await api<TestRun>('/api/v1/testing/runs', {
        method: 'POST',
        body: JSON.stringify({
          apiVersionId: selectedId,
          method: form.method,
          path: form.path,
          headers,
          body: form.body,
          expectedStatus: form.expectedStatus ? Number(form.expectedStatus) : null,
          expectedBodyContains: form.expectedBodyContains || null,
          baseUrl: form.baseUrl || null,
        }),
      });
      setMessage(`Test ${result.result}: HTTP ${result.actualStatus ?? 'unreachable'} in ${formatMs(result.latencyMs)}`);
      await loadHistory(selectedId);
    } catch (err) { setError(err instanceof Error ? err.message : 'Test run failed'); }
    finally { setBusy(false); }
  }

  async function runHealth() {
    if (!selectedId) return;
    setError(null);
    try { setHealth(await api<HealthResult[]>(`/api/v1/testing/health?apiVersionId=${selectedId}`)); }
    catch (err) { setError(err instanceof Error ? err.message : 'Health check failed'); }
  }

  if (loading) return <Loading />;

  return (
    <div className="page-stack">
      <div className="page-heading"><div><div className="eyebrow">DEVELOPER TOOLS</div><h2>API Tester</h2><p className="muted">Execute real requests and validate responses against your contract.</p></div><div className="heading-glyph"><FlaskConical size={28} /></div></div>
      {error && <ErrorBanner message={error} />}
      {message && <div className="success-banner"><Activity size={16} /> {message}</div>}
      <div className="two-column">
        <Panel title="Request" subtitle="Runs through the NEXUSAPI gateway">
          <form className="form-stack" onSubmit={runTest}>
            <label>API version<select value={selectedId} onChange={e => setSelectedId(e.target.value)} required><option value="">Select version</option>{options.map(option => <option key={option.version.id} value={option.version.id}>{option.apiName} v{option.version.version}</option>)}</select></label>
            <div className="form-grid request-line"><label>Method<select value={form.method} onChange={e => setForm({ ...form, method: e.target.value })}>{['GET', 'POST', 'PUT', 'PATCH', 'DELETE'].map(method => <option key={method}>{method}</option>)}</select></label><label>Path<input value={form.path} onChange={e => setForm({ ...form, path: e.target.value })} required /></label></div>
            <label>Base URL<input value={form.baseUrl} onChange={e => setForm({ ...form, baseUrl: e.target.value })} /></label>
            <label>Headers (JSON)<textarea rows={4} className="mono" value={form.headers} onChange={e => setForm({ ...form, headers: e.target.value })} /></label>
            <label>Request body<textarea rows={5} className="mono" value={form.body} onChange={e => setForm({ ...form, body: e.target.value })} placeholder="{ }" /></label>
            <div className="form-grid"><label>Expected status<input type="number" value={form.expectedStatus} onChange={e => setForm({ ...form, expectedStatus: e.target.value })} /></label><label>Body contains<input value={form.expectedBodyContains} onChange={e => setForm({ ...form, expectedBodyContains: e.target.value })} /></label></div>
            <button className="primary-button" type="submit" disabled={busy}><Play size={16} /> {busy ? 'Running…' : 'Run request'}</button>
          </form>
        </Panel>
        <div className="page-stack">
          <Panel title="Contract endpoints" subtitle="Click to load an operation" actions={<button className="secondary-button" onClick={runHealth}><RefreshCw size={15} /> Health check</button>}>
            {endpoints.length === 0 ? <EmptyState title="No endpoints" message="Select a published version with an OpenAPI spec." /> : <div className="endpoint-list">{endpoints.map((endpoint, index) => <button key={`${endpoint.method}-${endpoint.path}-${index}`} className="endpoint-row" onClick={() => useEndpoint(endpoint)}><span className="method-chip">{endpoint.method}</span><span className="mono">{endpoint.path}</span><span>{endpoint.summary ?? ''}</span></button>)}</div>}
          </Panel>
          {health.length > 0 && <Panel title="Health results" subtitle="GET operations checked against upstream routes"><div className="kv-list">{health.map((item, index) => <div key={index}><span className="mono">{item.endpoint}</span><span className={`badge ${item.healthy ? 'good' : 'bad'}`}>{item.statusCode ?? '—'} · {formatMs(item.latencyMs)}</span></div>)}</div></Panel>}
        </div>
      </div>
      <Panel title="Run history" subtitle={`${history.length} recent executions`} actions={<History size={18} />}>
        {history.length === 0 ? <EmptyState title="No runs" message="Execute a request to create test history." /> : <div className="table-scroll"><table><thead><tr><th>Time</th><th>Request</th><th>Expected</th><th>Actual</th><th>Latency</th><th>Result</th><th>Validation</th></tr></thead><tbody>
          {history.map(run => <tr key={run.id}><td>{formatDate(run.createdAt)}</td><td><span className="method-chip">{run.method}</span> <span className="mono">{run.path}</span></td><td>{run.expectedStatus ?? '—'}</td><td>{run.actualStatus ?? '—'}</td><td>{formatMs(run.latencyMs)}</td><td><StatusBadge status={run.result} /></td><td>{run.validationMessage ?? '—'}</td></tr>)}
        </tbody></table></div>}
      </Panel>
    </div>
  );
}
