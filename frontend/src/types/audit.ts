export type AlertSeverity = 'HIGH' | 'MEDIUM' | 'LOW';

export interface AuditLog {
  id: number;
  eventType: string;
  tokenRef: string;
  timestamp: string;
  actorInfo?: string | null;
  details?: string | null;
}

export interface LogSentinelAlert {
  rule: string;
  severity: AlertSeverity | string;
  tokenRef?: string | null;
  timestamp?: string | null;
  message: string;
}

export interface AuditFilterParams {
  eventType?: string;
  tokenRef?: string;
  startDate?: string;
  endDate?: string;
}