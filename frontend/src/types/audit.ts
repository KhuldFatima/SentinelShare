export interface AuditLog {
  id: number
  tokenRef: string | null
  eventType: string
  timestamp: string
  actorInfo: string | null
  details: string | null
}

export interface LogSentinelAlert {
  rule: string
  severity: string
  tokenRef: string | null
  timestamp: string
  message: string
}