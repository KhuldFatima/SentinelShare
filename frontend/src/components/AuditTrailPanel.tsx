import React, { useCallback, useRef, useEffect, useMemo, useState } from 'react';
import {
  AuditAccessError,
  downloadAuditExport,
  fetchAuditAlerts,
  fetchAuditLogs,
} from '../api/auditApi';
import type { AuditLog, LogSentinelAlert } from '../types/audit';
import '../styles/AuditTrailPanel.css';

const EVENT_TYPE_OPTIONS = [
  'FILE_UPLOADED',
  'LINK_GENERATED',
  'FILE_DOWNLOADED',
  'INTEGRITY_VERIFIED',
  'INTEGRITY_FAILED',
  'ACCESS_DENIED',
  'FILE_EXPIRED_WIPED',
  'FILE_DESTROYED',
];

function formatTimestamp(value?: string | null): string {
  if (!value) return '-';
  const parsed = new Date(value);
  if (Number.isNaN(parsed.getTime())) return value;
  return parsed.toLocaleString(undefined, {
    year: 'numeric',
    month: 'short',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
  });
}

function getSeverityClass(severity: string): string {
  const normalized = severity.toUpperCase();
  if (normalized === 'HIGH') return 'atp-badge atp-badge-high';
  if (normalized === 'MEDIUM') return 'atp-badge atp-badge-medium';
  return 'atp-badge atp-badge-low';
}

export const AuditTrailPanel: React.FC = () => {
  const [logs, setLogs] = useState<AuditLog[]>([]);
  const [alerts, setAlerts] = useState<LogSentinelAlert[]>([]);
  const [loading, setLoading] = useState<boolean>(true);
  const [exporting, setExporting] = useState<'csv' | 'txt' | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [activeTab, setActiveTab] = useState<'logs' | 'alerts'>('logs');

  const [eventTypeFilter, setEventTypeFilter] = useState<string>('');
  const [tokenSearch, setTokenSearch] = useState<string>('');
  const [startDate, setStartDate] = useState<string>('');
  const [endDate, setEndDate] = useState<string>('');

  const request = useRef({ version: 0 })
  const loadData = useCallback(async () => {
    const id = ++request.current.version
    try {
      const [logsData, alertsData] = await Promise.all([
        fetchAuditLogs(),
        fetchAuditAlerts(),
      ]);
      if (id !== request.current.version) return
      setLogs(logsData);
      setAlerts(alertsData);
    } catch (err) {
      if (id !== request.current.version) return
      setLogs([]);
      setAlerts([]);
      if (err instanceof AuditAccessError) {
        setError(`Access denied (${err.status}): ${err.message}`);
      } else {
        setError('Unable to load audit logs and anomaly alerts. Please try again.');
      }
    } finally {
      if (id === request.current.version) setLoading(false);
    }
  }, []);

  useEffect(() => {
    const tracker = request.current
    async function initialLoad() { await loadData() }
    void initialLoad()
    return () => { tracker.version++ }
  }, [loadData]);

  const handleExport = async (format: 'csv' | 'txt') => {
    setExporting(format);
    setError(null);
    try {
      await downloadAuditExport(format, {
        eventType: eventTypeFilter || undefined,
        tokenRef: tokenSearch || undefined,
        startDate: startDate || undefined,
        endDate: endDate || undefined,
      });
    } catch (err) {
      if (err instanceof AuditAccessError) {
        setLogs([]);
        setAlerts([]);
        setError(`Access denied (${err.status}): ${err.message}`);
      } else {
        setError(`Failed to export ${format.toUpperCase()} report. Please try again.`);
      }
    } finally {
      setExporting(null);
    }
  };

  const handleClearFilters = () => {
    setEventTypeFilter('');
    setTokenSearch('');
    setStartDate('');
    setEndDate('');
  };

  const filteredLogs = useMemo(() => {
    const query = tokenSearch.trim().toLowerCase();
    const startMs = startDate ? new Date(`${startDate}T00:00:00`).getTime() : null;
    const endMs = endDate ? new Date(`${endDate}T23:59:59.999`).getTime() : null;

    return logs.filter((log) => {
      if (eventTypeFilter && log.eventType !== eventTypeFilter) return false;
      if (query && !(log.tokenRef ?? '').toLowerCase().includes(query)) return false;
      if (startMs !== null || endMs !== null) {
        const logMs = new Date(log.timestamp).getTime();
        if (!Number.isNaN(logMs)) {
          if (startMs !== null && logMs < startMs) return false;
          if (endMs !== null && logMs > endMs) return false;
        }
      }
      return true;
    });
  }, [logs, eventTypeFilter, tokenSearch, startDate, endDate]);

  const filteredAlerts = useMemo(() => {
    const query = tokenSearch.trim().toLowerCase();
    const startMs = startDate ? new Date(`${startDate}T00:00:00`).getTime() : null;
    const endMs = endDate ? new Date(`${endDate}T23:59:59.999`).getTime() : null;

    return alerts.filter((alert) => {
      if (query && !(alert.tokenRef ?? '').toLowerCase().includes(query)) return false;
      if ((startMs !== null || endMs !== null) && alert.timestamp) {
        const alertMs = new Date(alert.timestamp).getTime();
        if (!Number.isNaN(alertMs)) {
          if (startMs !== null && alertMs < startMs) return false;
          if (endMs !== null && alertMs > endMs) return false;
        }
      }
      return true;
    });
  }, [alerts, tokenSearch, startDate, endDate]);

  const highSeverityCount = useMemo(
    () => alerts.filter((alert) => alert.severity.toUpperCase() === 'HIGH').length,
    [alerts],
  );

  return (
    <section className="atp-root" aria-label="Audit Trail and LogSentinel Alerts">
      <div className="atp-header">
        <h2 className="atp-title">Audit Trail &amp; LogSentinel Alerts</h2>
        <div className="atp-actions">
          <button
            type="button"
            className="atp-btn atp-btn-primary"
            onClick={() => { setLoading(true); setError(null); void loadData() }}
            disabled={loading}
          >
            {loading ? 'Refreshing...' : 'Refresh'}
          </button>
          <button
            type="button"
            className="atp-btn"
            onClick={() => void handleExport('csv')}
            disabled={exporting !== null}
          >
            {exporting === 'csv' ? 'Exporting CSV...' : 'Export CSV'}
          </button>
          <button
            type="button"
            className="atp-btn"
            onClick={() => void handleExport('txt')}
            disabled={exporting !== null}
          >
            {exporting === 'txt' ? 'Exporting TXT...' : 'Export TXT'}
          </button>
        </div>
      </div>

      <div className="atp-stats">
        <div className="atp-stat-card">
          <div className="atp-stat-label">Total Audit Events</div>
          <div className="atp-stat-value">{logs.length}</div>
        </div>
        <div className="atp-stat-card">
          <div className="atp-stat-label">Total Anomaly Alerts</div>
          <div className="atp-stat-value">{alerts.length}</div>
        </div>
        <div className="atp-stat-card">
          <div className="atp-stat-label">High-Severity Alerts</div>
          <div className="atp-stat-value atp-stat-high">{highSeverityCount}</div>
        </div>
      </div>

      <div className="atp-tabs" role="tablist">
        <button
          type="button"
          role="tab"
          aria-selected={activeTab === 'logs'}
          className={`atp-tab ${activeTab === 'logs' ? 'atp-tab-active' : ''}`}
          onClick={() => setActiveTab('logs')}
        >
          Audit Logs ({filteredLogs.length})
        </button>
        <button
          type="button"
          role="tab"
          aria-selected={activeTab === 'alerts'}
          className={`atp-tab ${activeTab === 'alerts' ? 'atp-tab-active' : ''}`}
          onClick={() => setActiveTab('alerts')}
        >
          LogSentinel Alerts ({filteredAlerts.length})
        </button>
      </div>

      <div className="atp-filters">
        <div className="atp-field">
          <label htmlFor="atp-token-search">Token Reference</label>
          <input
            id="atp-token-search"
            type="text"
            className="atp-input"
            placeholder="Search tokenRef..."
            value={tokenSearch}
            onChange={(e) => setTokenSearch(e.target.value)}
          />
        </div>

        <div className="atp-field">
          <label htmlFor="atp-event-type">Event Type</label>
          <select
            id="atp-event-type"
            className="atp-select"
            value={eventTypeFilter}
            onChange={(e) => setEventTypeFilter(e.target.value)}
            disabled={activeTab === 'alerts'}
          >
            <option value="">All Event Types</option>
            {EVENT_TYPE_OPTIONS.map((type) => (
              <option key={type} value={type}>
                {type}
              </option>
            ))}
          </select>
        </div>

        <div className="atp-field">
          <label htmlFor="atp-start-date">Start Date</label>
          <input
            id="atp-start-date"
            type="date"
            className="atp-input"
            value={startDate}
            onChange={(e) => setStartDate(e.target.value)}
          />
        </div>

        <div className="atp-field">
          <label htmlFor="atp-end-date">End Date</label>
          <input
            id="atp-end-date"
            type="date"
            className="atp-input"
            value={endDate}
            onChange={(e) => setEndDate(e.target.value)}
          />
        </div>

        <div className="atp-field">
          <button type="button" className="atp-btn" onClick={handleClearFilters}>
            Clear Filters
          </button>
        </div>
      </div>

      {error && (
        <div className="atp-error" role="alert">
          {error}
        </div>
      )}

      {loading && <div className="atp-status">Loading audit data...</div>}

      {!loading && !error && activeTab === 'logs' && (
        <div className="atp-table-wrap">
          <table className="atp-table">
            <thead>
              <tr>
                <th>Event ID</th>
                <th>Event Type</th>
                <th>Timestamp</th>
                <th>Actor Info</th>
                <th>Token Ref</th>
                <th>Details</th>
              </tr>
            </thead>
            <tbody>
              {filteredLogs.map((log) => (
                <tr key={log.id}>
                  <td>{log.id}</td>
                  <td>
                    <code className="atp-code">{log.eventType}</code>
                  </td>
                  <td>{formatTimestamp(log.timestamp)}</td>
                  <td>{log.actorInfo ?? '-'}</td>
                  <td>
                    <code className="atp-code">{log.tokenRef}</code>
                  </td>
                  <td>{log.details ?? '-'}</td>
                </tr>
              ))}
              {filteredLogs.length === 0 && (
                <tr>
                  <td colSpan={6} className="atp-status">
                    No audit logs match the current filters.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      )}

      {!loading && !error && activeTab === 'alerts' && (
        <div className="atp-table-wrap">
          <table className="atp-table">
            <thead>
              <tr>
                <th>Detection Rule</th>
                <th>Severity</th>
                <th>Timestamp</th>
                <th>Token Ref</th>
                <th>Alert Message</th>
              </tr>
            </thead>
            <tbody>
              {filteredAlerts.map((alert, idx) => (
                <tr key={`${alert.rule}-${alert.tokenRef ?? 'na'}-${idx}`}>
                  <td>
                    <code className="atp-code">{alert.rule}</code>
                  </td>
                  <td>
                    <span className={getSeverityClass(alert.severity)}>
                      {alert.severity.toUpperCase()}
                    </span>
                  </td>
                  <td>{formatTimestamp(alert.timestamp)}</td>
                  <td>
                    <code className="atp-code">{alert.tokenRef ?? '-'}</code>
                  </td>
                  <td>{alert.message}</td>
                </tr>
              ))}
              {filteredAlerts.length === 0 && (
                <tr>
                  <td colSpan={5} className="atp-status">
                    No anomalies detected.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
};