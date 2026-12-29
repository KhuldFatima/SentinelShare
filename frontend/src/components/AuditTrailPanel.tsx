import React, { useEffect, useState } from 'react';
import { fetchAuditLogs, fetchAuditAlerts, AuditAccessError } from '../api/auditApi';
import type { AuditLog, LogSentinelAlert } from '../types/audit';

export const AuditTrailPanel: React.FC = () => {
  const [logs, setLogs] = useState<AuditLog[]>([]);
  const [alerts, setAlerts] = useState<LogSentinelAlert[]>([]);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);
  const [activeTab, setActiveTab] = useState<'logs' | 'alerts'>('logs');

  const loadData = async () => {
    setLoading(true);
    setError(null);
    try {
      const [logsData, alertsData] = await Promise.all([
        fetchAuditLogs(),
        fetchAuditAlerts(),
      ]);
      setLogs(logsData);
      setAlerts(alertsData);
    } catch (err) {
      if (err instanceof AuditAccessError) {
        setError(`Access denied (${err.status}): ${err.message}`);
      } else {
        setError('Failed to load audit logs and anomaly alerts.');
      }
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  return (
    <div style={{ padding: '1.5rem' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '1rem' }}>
        <h2>Audit Trail &amp; LogSentinel Alerts</h2>
        <div style={{ display: 'flex', gap: '0.5rem' }}>
          <button onClick={loadData}>Refresh</button>
          <a href="/api/audit/export/csv" download="audit_logs.csv">
            <button type="button">Export CSV</button>
          </a>
          <a href="/api/audit/export/txt" download="audit_logs.txt">
            <button type="button">Export TXT</button>
          </a>
        </div>
      </div>

      <div style={{ display: 'flex', gap: '0.5rem', marginBottom: '1rem' }}>
        <button
          onClick={() => setActiveTab('logs')}
          style={{ fontWeight: activeTab === 'logs' ? 'bold' : 'normal' }}
        >
          Audit Logs ({logs.length})
        </button>
        <button
          onClick={() => setActiveTab('alerts')}
          style={{ fontWeight: activeTab === 'alerts' ? 'bold' : 'normal' }}
        >
          Anomaly Alerts ({alerts.length})
        </button>
      </div>

      {loading && <p>Loading audit data...</p>}
      {error && <p style={{ color: 'red' }}>{error}</p>}

      {!loading && !error && activeTab === 'logs' && (
        <table style={{ width: '100%', borderCollapse: 'collapse' }}>
          <thead>
            <tr>
              <th style={{ textAlign: 'left', borderBottom: '1px solid #ccc', padding: '8px' }}>ID</th>
              <th style={{ textAlign: 'left', borderBottom: '1px solid #ccc', padding: '8px' }}>Event Type</th>
              <th style={{ textAlign: 'left', borderBottom: '1px solid #ccc', padding: '8px' }}>Token Ref</th>
              <th style={{ textAlign: 'left', borderBottom: '1px solid #ccc', padding: '8px' }}>Timestamp</th>
              <th style={{ textAlign: 'left', borderBottom: '1px solid #ccc', padding: '8px' }}>Details</th>
            </tr>
          </thead>
          <tbody>
            {logs.map((log) => (
              <tr key={log.id}>
                <td style={{ borderBottom: '1px solid #eee', padding: '8px' }}>{log.id}</td>
                <td style={{ borderBottom: '1px solid #eee', padding: '8px' }}>{log.eventType}</td>
                <td style={{ borderBottom: '1px solid #eee', padding: '8px' }}><code>{log.tokenRef}</code></td>
                <td style={{ borderBottom: '1px solid #eee', padding: '8px' }}>{log.timestamp}</td>
                <td style={{ borderBottom: '1px solid #eee', padding: '8px' }}>{log.details}</td>
              </tr>
            ))}
            {logs.length === 0 && (
              <tr>
                <td colSpan={5} style={{ padding: '12px', textAlign: 'center' }}>
                  No audit logs recorded yet.
                </td>
              </tr>
            )}
          </tbody>
        </table>
      )}

      {!loading && !error && activeTab === 'alerts' && (
        <table style={{ width: '100%', borderCollapse: 'collapse' }}>
          <thead>
            <tr>
              <th style={{ textAlign: 'left', borderBottom: '1px solid #ccc', padding: '8px' }}>Rule</th>
              <th style={{ textAlign: 'left', borderBottom: '1px solid #ccc', padding: '8px' }}>Severity</th>
              <th style={{ textAlign: 'left', borderBottom: '1px solid #ccc', padding: '8px' }}>Token Ref</th>
              <th style={{ textAlign: 'left', borderBottom: '1px solid #ccc', padding: '8px' }}>Message</th>
            </tr>
          </thead>
          <tbody>
            {alerts.map((alert, idx) => (
              <tr key={idx}>
                <td style={{ borderBottom: '1px solid #eee', padding: '8px' }}>{alert.rule}</td>
                <td style={{ borderBottom: '1px solid #eee', padding: '8px', fontWeight: 'bold' }}>
                  {alert.severity}
                </td>
                <td style={{ borderBottom: '1px solid #eee', padding: '8px' }}>
                  <code>{alert.tokenRef ?? '-'}</code>
                </td>
                <td style={{ borderBottom: '1px solid #eee', padding: '8px' }}>{alert.message}</td>
              </tr>
            ))}
            {alerts.length === 0 && (
              <tr>
                <td colSpan={4} style={{ padding: '12px', textAlign: 'center' }}>
                  No anomalies detected.
                </td>
              </tr>
            )}
          </tbody>
        </table>
      )}
    </div>
  );
};