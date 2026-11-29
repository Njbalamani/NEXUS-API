import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Activity, AlertTriangle, BarChart3, Boxes, Clock3, Globe2, Network, Receipt } from 'lucide-react';
import { api } from '../api/client';
import type { ApiItem, PlatformSummary, RecentRequest, Summary, TrendPoint } from '../api/types';
import { EmptyState, ErrorBanner, Loading, Panel, StatCard } from '../components/Layout';
import { TrendChart } from '../components/TrendChart';
import { useAuth } from '../context/AuthContext';
import { formatDate, formatMs, formatNumber, formatPercent, statusTone } from '../utils/format';

interface ApiUsageItem { apiId: string; apiName: string; requests: number; errors: number; avgLatencyMs: number }

export function Dashboard() {
  const { user } = useAuth();
  const [summary, setSummary] = useState<Summary | null>(null);
  const [platform, setPlatform] = useState<PlatformSummary | null>(null);
  const [trend, setTrend] = useState<TrendPoint[]>([]);
  const [recent, setRecent] = useState<RecentRequest[]>([]);
  const [topApis, setTopApis] = useState<ApiUsageItem[]>([]);
  const [myApis, setMyApis] = useState<ApiItem[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let active = true;
    setLoading(true);
    const requests: Promise<unknown>[] = [
      api<Summary>('/api/v1/analytics/summary').then(value => active && setSummary(value)),
      api<TrendPoint[]>('/api/v1/analytics/trend').then(value => active && setTrend(value)),
      api<RecentRequest[]>('/api/v1/analytics/recent?limit=8').then(value => active && setRecent(value)),
      api<ApiUsageItem[]>('/api/v1/analytics/apis').then(value => active && setTopApis(value)),
      api<ApiItem[]>('/api/v1/apis/mine').then(value => active && setMyApis(value)),
    ];
    if (user?.role === 'ADMIN') requests.push(api<PlatformSummary>('/api/v1/admin/summary').then(value => active && setPlatform(value)));
    Promise.all(requests).catch(err => active && setError(err instanceof Error ? err.message : 'Unable to load dashboard')).finally(() => active && setLoading(false));
    return () => { active = false; };
  }, [user?.role]);

  if (loading) return <Loading />;
  if (error) return <ErrorBanner message={error} />;

  return (
    <div className="page-stack">
      <div className="hero-row">
        <div>
          <div className="eyebrow">OPERATIONS OVERVIEW</div>
          <h2>Good to see you, {user?.fullName?.split(' ')[0] ?? 'developer'}.</h2>
          <p className="muted">Live telemetry from your API ecosystem — last 24 hours.</p>
        </div>
        <div className="hero-actions"><Link className="primary-button" to="/catalog">Explore APIs <Network size={16} /></Link><Link className="secondary-button" to="/tester">Test endpoint</Link></div>
      </div>

      <div className="stat-grid">
        <StatCard label="Total requests" value={formatNumber(summary?.totalRequests ?? 0)} hint={`${formatNumber(summary?.uniqueApis ?? 0)} active APIs`} icon={<Activity size={20} />} />
        <StatCard tone="green" label="Success rate" value={formatPercent(summary ? 100 - summary.errorRate : 100)} hint={`${formatNumber(summary?.failedRequests ?? 0)} errors`} icon={<Globe2 size={20} />} />
        <StatCard tone="silver" label="Avg latency" value={formatMs(summary?.avgLatencyMs ?? 0)} hint={`p95 ${formatMs(summary?.p95LatencyMs ?? 0)}`} icon={<Clock3 size={20} />} />
        <StatCard tone="amber" label="Error rate" value={formatPercent(summary?.errorRate ?? 0)} hint="Gateway + upstream failures" icon={<AlertTriangle size={20} />} />
      </div>

      {platform && (
        <div className="stat-grid secondary">
          <StatCard label="Organizations" value={platform.organizations} icon={<Boxes size={20} />} />
          <StatCard label="Published APIs" value={`${platform.publishedApis}/${platform.apis}`} icon={<Network size={20} />} />
          <StatCard label="Pending approvals" value={platform.pendingSubscriptions} icon={<Receipt size={20} />} />
          <StatCard label="API keys" value={platform.apiKeys} icon={<BarChart3 size={20} />} />
        </div>
      )}

      <div className="dashboard-grid">
        <Panel title="Request volume" subtitle="Hourly traffic and error distribution">
          <TrendChart points={trend} />
        </Panel>
        <Panel title="Top APIs" subtitle="Ranked by gateway traffic">
          {topApis.length === 0 ? <EmptyState title="No usage yet" message="Requests routed through the gateway will appear here." /> : (
            <div className="table-scroll"><table><thead><tr><th>API</th><th>Requests</th><th>Errors</th><th>Avg</th></tr></thead><tbody>
              {topApis.slice(0, 6).map(item => <tr key={item.apiId}><td><strong>{item.apiName}</strong></td><td>{formatNumber(item.requests)}</td><td>{formatNumber(item.errors)}</td><td>{formatMs(item.avgLatencyMs)}</td></tr>)}
            </tbody></table></div>
          )}
        </Panel>
      </div>

      <div className="dashboard-grid">
        <Panel title="Recent activity" subtitle="Latest gateway requests">
          {recent.length === 0 ? <EmptyState title="No requests yet" message="Call a published route to generate live analytics." /> : (
            <div className="table-scroll"><table><thead><tr><th>Time</th><th>Method</th><th>Path</th><th>Status</th><th>Latency</th></tr></thead><tbody>
              {recent.map(item => <tr key={item.id}><td>{formatDate(item.timestamp)}</td><td><span className="method-chip">{item.method}</span></td><td className="mono">{item.path}</td><td><span className={`badge ${item.success ? 'good' : 'bad'}`}>{item.statusCode}</span></td><td>{formatMs(item.latencyMs)}</td></tr>)}
            </tbody></table></div>
          )}
        </Panel>
        <Panel title="Your APIs" subtitle={`${myApis.length} APIs in your workspace`} actions={<Link className="link-button" to="/my-apis">Manage</Link>}>
          {myApis.length === 0 ? <EmptyState title="No APIs created" message="Create your first API from the My APIs page." /> : (
            <div className="api-mini-list">{myApis.slice(0, 6).map(apiItem => <div key={apiItem.id} className="mini-row"><div><strong>{apiItem.name}</strong><span>{apiItem.slug}</span></div><span className={`badge ${statusTone(apiItem.status)}`}>{apiItem.status}</span></div>)}</div>
          )}
        </Panel>
      </div>
    </div>
  );
}
