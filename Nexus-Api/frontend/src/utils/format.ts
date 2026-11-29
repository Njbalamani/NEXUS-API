export function formatNumber(value: number): string {
  return new Intl.NumberFormat('en-US').format(value);
}

export function formatPercent(value: number): string {
  return `${Number.isFinite(value) ? value.toFixed(2) : '0.00'}%`;
}

export function formatMs(value: number): string {
  return value >= 1000 ? `${(value / 1000).toFixed(2)}s` : `${Math.round(value)}ms`;
}

export function formatDate(value: string | null | undefined): string {
  if (!value) return '—';
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? '—' : date.toLocaleString();
}

export function statusTone(status: string): 'good' | 'warn' | 'bad' | 'neutral' {
  const normalized = status.toUpperCase();
  if (['PUBLISHED', 'ACTIVE', 'PASSED', 'HEALTHY', 'SUCCESS'].includes(normalized)) return 'good';
  if (['PENDING', 'DRAFT', 'SUSPENDED', 'DEPRECATED', 'FAILED'].includes(normalized)) return 'warn';
  if (['REJECTED', 'CANCELLED', 'ERROR', 'REVOKED', 'EXPIRED'].includes(normalized)) return 'bad';
  return 'neutral';
}
