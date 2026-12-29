import type { AuditFilterParams, AuditLog, LogSentinelAlert } from '../types/audit';

export class AuditAccessError extends Error {
  status: number;

  constructor(status: number, message: string) {
    super(message);
    this.name = 'AuditAccessError';
    this.status = status;
  }
}

function buildQueryString(params?: AuditFilterParams): string {
  if (!params) return '';
  const search = new URLSearchParams();
  if (params.eventType?.trim()) search.set('eventType', params.eventType.trim());
  if (params.tokenRef?.trim()) search.set('tokenRef', params.tokenRef.trim());
  if (params.startDate?.trim()) search.set('startDate', params.startDate.trim());
  if (params.endDate?.trim()) search.set('endDate', params.endDate.trim());
  const qs = search.toString();
  return qs ? `?${qs}` : '';
}

async function handleAuditResponse<T>(res: Response): Promise<T> {
  if (res.status === 401) {
    throw new AuditAccessError(401, 'Please sign in as an Administrator to view audit data.');
  }
  if (res.status === 403) {
    throw new AuditAccessError(403, 'Access denied. Administrator role is required.');
  }
  if (!res.ok) {
    throw new Error(`Audit API error: ${res.status} ${res.statusText}`);
  }
  return (await res.json()) as T;
}

export async function fetchAuditLogs(
  filters?: AuditFilterParams,
  headers?: HeadersInit,
): Promise<AuditLog[]> {
  const res = await fetch(`/api/audit/logs${buildQueryString(filters)}`, {
    method: 'GET',
    credentials: 'include',
    headers,
  });
  return handleAuditResponse<AuditLog[]>(res);
}

export async function fetchAuditAlerts(headers?: HeadersInit): Promise<LogSentinelAlert[]> {
  const res = await fetch('/api/audit/alerts', {
    method: 'GET',
    credentials: 'include',
    headers,
  });
  return handleAuditResponse<LogSentinelAlert[]>(res);
}

export async function downloadAuditExport(
  format: 'csv' | 'txt',
  filters?: AuditFilterParams,
  headers?: HeadersInit,
): Promise<void> {
  const res = await fetch(`/api/audit/export/${format}${buildQueryString(filters)}`, {
    method: 'GET',
    credentials: 'include',
    headers,
  });

  if (res.status === 401) {
    throw new AuditAccessError(401, 'Please sign in as an Administrator to export audit data.');
  }
  if (res.status === 403) {
    throw new AuditAccessError(403, 'Access denied. Administrator role is required to export.');
  }
  if (!res.ok) {
    throw new Error(`Export failed: ${res.status} ${res.statusText}`);
  }

  const blob = await res.blob();
  const disposition = res.headers.get('Content-Disposition') || '';
  const match = disposition.match(/filename="?([^";]+)"?/i);
  const filename = match ? match[1] : `audit_logs.${format}`;

  const url = window.URL.createObjectURL(blob);
  const anchor = document.createElement('a');
  anchor.href = url;
  anchor.download = filename;
  document.body.appendChild(anchor);
  anchor.click();
  anchor.remove();
  window.URL.revokeObjectURL(url);
}