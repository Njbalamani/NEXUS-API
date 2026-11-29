export const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL as string | undefined)?.replace(/\/$/, '') ?? '';

export interface ApiOptions extends Omit<RequestInit, 'body'> {
  body?: string;
  skipAuth?: boolean;
}

export class ApiClientError extends Error {
  constructor(message: string, readonly status: number, readonly code: string) {
    super(message);
  }
}

export async function api<T>(path: string, options: ApiOptions = {}): Promise<T> {
  const { skipAuth, headers, ...rest } = options;
  const token = localStorage.getItem('nexus_token');
  const response = await fetch(`${API_BASE_URL}${path}`, {
    ...rest,
    headers: {
      ...(rest.body ? { 'Content-Type': 'application/json' } : {}),
      ...(token && !skipAuth ? { Authorization: `Bearer ${token}` } : {}),
      ...(headers as Record<string, string> | undefined),
    },
  });
  if (!response.ok) {
    let message = `Request failed (${response.status})`;
    let code = 'ERROR';
    try {
      const payload = await response.json() as { message?: string; code?: string };
      message = payload.message ?? message;
      code = payload.code ?? code;
    } catch {
      const text = await response.text();
      if (text) message = text;
    }
    throw new ApiClientError(message, response.status, code);
  }
  if (response.status === 204) return undefined as T;
  const contentType = response.headers.get('content-type') ?? '';
  const text = await response.text();
  if (!text) return undefined as T;
  if (contentType.includes('text/') || contentType.includes('yaml') || contentType.includes('xml')) return text as T;
  try { return JSON.parse(text) as T; } catch { return text as T; }
}

export async function downloadReport(path: string, filename: string): Promise<void> {
  const token = localStorage.getItem('nexus_token');
  const response = await fetch(`${API_BASE_URL}${path}`, {
    headers: token ? { Authorization: `Bearer ${token}` } : {},
  });
  if (!response.ok) throw new ApiClientError('Unable to download report', response.status, 'DOWNLOAD_FAILED');
  const blob = await response.blob();
  const url = URL.createObjectURL(blob);
  const anchor = document.createElement('a');
  anchor.href = url;
  anchor.download = filename;
  anchor.click();
  URL.revokeObjectURL(url);
}
