import { useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowUpRight, Network, Search, Sparkles } from 'lucide-react';
import { api } from '../api/client';
import type { ApiItem } from '../api/types';
import { EmptyState, ErrorBanner, Loading, Panel } from '../components/Layout';
import { formatDate, statusTone } from '../utils/format';

export function Catalog() {
  const [apis, setApis] = useState<ApiItem[]>([]);
  const [query, setQuery] = useState('');
  const [category, setCategory] = useState('ALL');
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let active = true;
    api<ApiItem[]>('/api/v1/apis/discover')
      .then(value => { if (active) setApis(value); })
      .catch(err => { if (active) setError(err instanceof Error ? err.message : 'Unable to load catalog'); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, []);

  const categories = useMemo(() => ['ALL', ...Array.from(new Set(apis.map(item => item.category ?? 'Uncategorized')))], [apis]);
  const filtered = useMemo(() => apis.filter(item => {
    const matchesCategory = category === 'ALL' || (item.category ?? 'Uncategorized') === category;
    const haystack = `${item.name} ${item.slug} ${item.description ?? ''} ${item.providerOrganizationName}`.toLowerCase();
    return matchesCategory && haystack.includes(query.toLowerCase());
  }), [apis, category, query]);

  if (loading) return <Loading />;
  if (error) return <ErrorBanner message={error} />;

  return (
    <div className="page-stack">
      <div className="page-heading">
        <div><div className="eyebrow">PUBLIC MARKETPLACE</div><h2>API Discovery</h2><p className="muted">Browse production-ready APIs available to your organization.</p></div>
        <div className="heading-glyph"><Network size={28} /></div>
      </div>
      <Panel title="Discover APIs" subtitle={`${filtered.length} result${filtered.length === 1 ? '' : 's'}`}>
        <div className="filter-row">
          <div className="search-field"><Search size={16} /><input value={query} onChange={e => setQuery(e.target.value)} placeholder="Search by name, provider or keyword" /></div>
          <select value={category} onChange={e => setCategory(e.target.value)} aria-label="Category filter">
            {categories.map(value => <option key={value} value={value}>{value === 'ALL' ? 'All categories' : value}</option>)}
          </select>
        </div>
        {filtered.length === 0 ? <EmptyState title="No APIs found" message="Try a different search term or category." /> : (
          <div className="card-grid">
            {filtered.map(item => (
              <Link key={item.id} to={`/catalog/${item.id}`} className="api-card">
                <div className="api-card-top"><div className="api-glyph"><Sparkles size={18} /></div><span className={`badge ${statusTone(item.status)}`}>{item.status}</span></div>
                <h3>{item.name}</h3>
                <p>{item.description ?? 'No description provided.'}</p>
                <div className="api-meta"><span>{item.category ?? 'General'}</span><span>{item.versionCount} version{item.versionCount === 1 ? '' : 's'}</span></div>
                <div className="api-card-footer"><span>by {item.providerOrganizationName}</span><span className="card-link">View API <ArrowUpRight size={14} /></span></div>
                <small>Added {formatDate(item.createdAt)}</small>
              </Link>
            ))}
          </div>
        )}
      </Panel>
    </div>
  );
}
