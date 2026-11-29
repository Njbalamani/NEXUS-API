import { useCallback, useEffect, useMemo, useState } from 'react';
import { BarChart3, Download, Filter } from 'lucide-react';
import { api, downloadReport } from '../api/client';
import type { EndpointPerformance, RecentRequest, Summary, TrendPoint } from '../api/types';
import { EmptyState, ErrorBanner, Loading, Panel, StatCard } from '../components/Layout';
import { TrendChart } from '../components/TrendChart';
import { formatDate, formatMs, formatNumber, formatPercent } from '../utils/format';

type Range = '24h' | '7d' | '30d';

function rangeParams(range: Range) {
  const to = new Date();
  const from = new Date(to.getTime() - (range === '24h' ? 86_400_000 : range === '7d' ? 604_800_000 : 2_592_000_000));
  return `from=${encodeURIComponent(from.toISOString())}&to=${encodeURIComponent(to.toISOString())}`;
}

export function Analytics() {
  const [range, setRange] = useState<Range>('24h');
  const [summary, setSummary] = useState<Summary | null>(null);
  const [trend, setTrend] = useState<TrendPoint[]>([]);
  const [endpoints, setEndpoints] = useState<EndpointPerformance[]>([]);
  const [recent, setRecent] = useState<RecentRequest[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  const params = useMemo(() => rangeParams(range), [range]);

  const load = useCallback(async () => {
    const [summaryData, trendData, endpointData, recentData] = await Promise.all([
      api<Summary>(`/api/v1/analytics/summary?${params}`),
      api<TrendPoint[]>(`/api/v1/analytics/trend?${params}`),
      api<EndpointPerformance[]>(`/api/v1/analytics/endpoints?${params}`),
      api<RecentRequest[]>(`/api/v1/analytics/recent?${params}&limit=25`),
    ]);
    setSummary(summaryData);
    setTrend(trendData);
    setEndpoints(endpointData);
    setRecent(recentData);
  }, [params]);

  useEffect(() => {
    let active = true;
    setLoading(true);
    load().catch(err => { if (active) setError(err instanceof Error ? err.message : 'Unable to load analytics'); }).finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [load]);

  async function download() {
    try { await downloadReport(`/api/v1/analytics/usage-report?${params}`, `nexusapi-usage-${range}.csv`); }
    catch (err) { setError(err instanceof Error ? err.message : 'Unable to download report'); }
  }

  if (loading) return <Loading />;

  return (
    <div className="page-stack">
      <div className="page-heading"><div><div className="eyebrow">OBSERVABILITY</div><h2>Analytics</h2><p className="muted">Gateway traffic, reliability and latency intelligence.</p></div><div className="heading-glyph"><BarChart3 size={28} /></div></div>
      {error && <ErrorBanner message={error} />}
      <div className="filter-row end">
        <div className="range-group"><Filter size={16} />{(['24h', '7d', '30d'] as Range[]).map(value => <button key={value} className={`range-button${range === value ? ' active' : ''}`} onClick={() => setRange(value)}>{value}</button>)}</div>
        <button className="secondary-button" onClick={download}><Download size={15} /> Export CSV</button>
      </div>
      <div className="stat-grid">
        <StatCard label="Requests" value={formatNumber(summary?.totalRequests ?? 0)} icon={<BarChart3 size={20} />} />
        <StatCard tone="green" label="Success" value={formatNumber(summary?.successfulRequests ?? 0)} icon={<Download size={20} />} />
        <StatCard tone="amber" label="Errors" value={formatNumber(summary?.failedRequests ?? 0)} hint={formatPercent(summary?.errorRate ?? 0)} icon={<Filter size={20} />} />
        <StatCard tone="silver" label="p95 latency" value={formatMs(summary?.p95LatencyMs ?? 0)} icon={<BarChart3 size={20} />} />
      </div>
      <Panel title="Traffic trend" subtitle="Requests per bucket with error detail"><TrendChart points={trend} /></Panel>
      <div className="two-column">
        <Panel title="Endpoint performance" subtitle="Slowest and busiest operations">
          {endpoints.length === 0 ? <EmptyState title="No endpoints" message="No requests in the selected range." /> : <div className="table-scroll"><table><thead><tr><th>Endpoint</th><th>Requests</th><th>Errors</th><th>Avg</th><th>p95</th></tr></thead><tbody>
            {endpoints.slice(0, 12).map((item, index) => <tr key={`${item.method}-${item.path}-${index}`}><td><span className="method-chip">{item.method}</span> <span className="mono">{item.path}</span></td><td>{formatNumber(item.requests)}</td><td>{formatNumber(item.errors)}</td><td>{formatMs(item.avgLatencyMs)}</td><td>{formatMs(item.p95LatencyMs)}</td></tr>)}
          </tbody></table></div>}
        </Panel>
        <Panel title="Raw events" subtitle="Most recent gateway requests">
          {recent.length === 0 ? <EmptyState title="No events" message="Gateway activity will appear here." /> : <div className="table-scroll"><table><thead><tr><th>Time</th><th>Request</th><th>Status</th><th>Latency</th></tr></thead><tbody>
            {recent.map(item => <tr key={item.id}><td>{formatDate(item.timestamp)}</td><td><span className="method-chip">{item.method}</span> <span className="mono">{item.path}</span></td><td><span className={`badge ${item.success ? 'good' : 'bad'}`}>{item.statusCode}</span></td><td>{formatMs(item.latencyMs)}</td></tr>)}
          </tbody></table></div>}
        </Panel>
      </div>
    </div>
  );
}
