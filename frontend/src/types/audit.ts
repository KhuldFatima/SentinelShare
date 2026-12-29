export interface AuditLog {
  id: number;
  eventType: string;
  tokenRef: string;
  timestamp: string;
  details: string;
}

export interface LogSentinelAlert {
  rule: string;
  severity: 'LOW' | 'MEDIUM' | 'HIGH' | string;
  tokenRef?: string;
  timestamp?: string;
  message: string;
}