import type { AuditLog, LogSentinelAlert } from '../types/audit';

export class AuditAccessError extends Error {
  status: number;

  constructor(status: number, message: string) {
    super(message);
    this.name = 'AuditAccessError';
    this.status = status;
  }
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
  return res.json() as Promise<T>;
}

export async function fetchAuditLogs(headers?: HeadersInit): Promise<AuditLog[]> {
  const res = await fetch('/api/audit/logs', {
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