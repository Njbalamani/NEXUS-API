import { useMemo } from 'react';
import type { TrendPoint } from '../api/types';

export function TrendChart({ points }: { points: TrendPoint[] }) {
  const geometry = useMemo(() => {
    if (points.length === 0) return null;
    const width = 900;
    const height = 260;
    const padX = 36;
    const padY = 24;
    const max = Math.max(...points.map(p => p.requests), 1);
    const stepX = points.length === 1 ? width - padX * 2 : (width - padX * 2) / (points.length - 1);
    const coords = points.map((p, index) => ({
      x: padX + index * stepX,
      y: height - padY - (p.requests / max) * (height - padY * 2),
      point: p,
    }));
    const line = coords.map((c, i) => `${i === 0 ? 'M' : 'L'} ${c.x.toFixed(1)} ${c.y.toFixed(1)}`).join(' ');
    const area = `${line} L ${coords[coords.length - 1].x.toFixed(1)} ${height - padY} L ${coords[0].x.toFixed(1)} ${height - padY} Z`;
    return { width, height, padY, line, area, max, coords };
  }, [points]);

  if (!geometry) return <div className="empty-state"><strong>No traffic yet</strong><span>Send requests through the gateway to populate trends.</span></div>;

  return (
    <div className="chart-wrap">
      <svg viewBox={`0 0 ${geometry.width} ${geometry.height}`} role="img" aria-label="Request volume trend">
        <defs>
          <linearGradient id="trendFill" x1="0" x2="0" y1="0" y2="1">
            <stop offset="0%" stopColor="#3aa8ff" stopOpacity="0.38" />
            <stop offset="100%" stopColor="#3aa8ff" stopOpacity="0" />
          </linearGradient>
        </defs>
        {[0, 0.25, 0.5, 0.75, 1].map(ratio => {
          const y = geometry.padY + ratio * (geometry.height - geometry.padY * 2);
          return <line key={ratio} x1="36" x2={geometry.width - 36} y1={y} y2={y} className="chart-grid" />;
        })}
        <path d={geometry.area} fill="url(#trendFill)" />
        <path d={geometry.line} className="chart-line" />
        {geometry.coords.map((c, index) => (
          <circle key={`${c.point.bucket}-${index}`} cx={c.x} cy={c.y} r="3.5" className="chart-dot">
            <title>{`${new Date(c.point.bucket).toLocaleString()} — ${c.point.requests} requests, ${c.point.errors} errors`}</title>
          </circle>
        ))}
      </svg>
      <div className="chart-caption"><span>Peak: {geometry.max} req/bucket</span><span>{points.length} buckets</span></div>
    </div>
  );
}
