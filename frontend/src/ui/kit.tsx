import React, { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState } from 'react';
import { Icon } from './icons';

/* ------------------------------------------------------------ helpers */
export function useNow(intervalMs = 1000): number {
  const [now, setNow] = useState(() => Date.now());
  useEffect(() => {
    const t = window.setInterval(() => setNow(Date.now()), intervalMs);
    return () => window.clearInterval(t);
  }, [intervalMs]);
  return now;
}

export async function copyText(text: string): Promise<boolean> {
  try {
    await navigator.clipboard.writeText(text);
    return true;
  } catch {
    const ta = document.createElement('textarea');
    ta.value = text; ta.style.position = 'fixed'; ta.style.opacity = '0';
    document.body.appendChild(ta); ta.select();
    const ok = document.execCommand('copy');
    ta.remove();
    return ok;
  }
}

export const shortHash = (h: string, n = 8): string => (h && h.length > n * 2 ? `${h.slice(0, n)}…${h.slice(-n)}` : h);
export const timeHM = (iso: string): string => {
  const d = new Date(iso);
  return Number.isNaN(d.getTime()) ? '—' : d.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', second: '2-digit' });
};
export const dateTime = (iso: string): string => {
  const d = new Date(iso);
  return Number.isNaN(d.getTime()) ? '—' : d.toLocaleString([], { month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' });
};
export function timeAgo(iso: string, now = Date.now()): string {
  const s = Math.max(0, Math.floor((now - Date.parse(iso)) / 1000));
  if (!Number.isFinite(s)) return '—';
  if (s < 10) return 'just now';
  if (s < 60) return `${s}s ago`;
  if (s < 3600) return `${Math.floor(s / 60)}m ago`;
  if (s < 86400) return `${Math.floor(s / 3600)}h ago`;
  return `${Math.floor(s / 86400)}d ago`;
}
export const buildShareUrl = (token: string): string => `${window.location.origin}/?share=${token}`;

/* ------------------------------------------------------------ toasts */
type ToastKind = 'ok' | 'err' | 'info';
const ToastCtx = createContext<(message: string, kind?: ToastKind) => void>(() => undefined);
export const useToast = () => useContext(ToastCtx);

export const ToastProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [items, setItems] = useState<Array<{ id: number; message: string; kind: ToastKind }>>([]);
  const counter = useRef(0);
  const push = useCallback((message: string, kind: ToastKind = 'info') => {
    const id = ++counter.current;
    setItems((p) => [...p.slice(-3), { id, message, kind }]);
    window.setTimeout(() => setItems((p) => p.filter((t) => t.id !== id)), 3600);
  }, []);
  return (
    <ToastCtx.Provider value={push}>
      {children}
      <div className="ss-toasts" role="status" aria-live="polite">
        {items.map((t) => (
          <div key={t.id} className={`ss-toast ${t.kind}`}>
            <Icon name={t.kind === 'err' ? 'alert' : 'check'} size={18} style={{ color: t.kind === 'err' ? 'var(--red)' : 'var(--green)' }} />
            <span>{t.message}</span>
          </div>
        ))}
      </div>
    </ToastCtx.Provider>
  );
};

/* ------------------------------------------------------------ animated number */
export const AnimatedNumber: React.FC<{ value: number; decimals?: number; suffix?: string }> = ({ value, decimals = 0, suffix = '' }) => {
  const [shown, setShown] = useState(value);
  const from = useRef(value);
  useEffect(() => {
    if (window.matchMedia?.('(prefers-reduced-motion: reduce)').matches) { setShown(value); from.current = value; return; }
    const start = performance.now(); const a = from.current; const dur = 800;
    let raf = 0;
    const tick = (t: number) => {
      const k = Math.min(1, (t - start) / dur); const e = 1 - Math.pow(1 - k, 3);
      setShown(a + (value - a) * e);
      if (k < 1) raf = requestAnimationFrame(tick); else from.current = value;
    };
    raf = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(raf);
  }, [value]);
  return <>{shown.toFixed(decimals)}{suffix}</>;
};

/* ------------------------------------------------------------ scramble text (cipher effect) */
const GLYPHS = '0123456789abcdef#$%&@*+=<>?';
export const ScrambleText: React.FC<{ text: string; duration?: number; className?: string }> = ({ text, duration = 900, className }) => {
  const [out, setOut] = useState(text);
  useEffect(() => {
    if (window.matchMedia?.('(prefers-reduced-motion: reduce)').matches) { setOut(text); return; }
    const start = performance.now(); let raf = 0;
    const tick = (t: number) => {
      const k = Math.min(1, (t - start) / duration);
      const settled = Math.floor(text.length * k);
      let s = '';
      for (let i = 0; i < text.length; i++) s += i < settled || text[i] === ' ' ? text[i] : GLYPHS[Math.floor(Math.random() * GLYPHS.length)];
      setOut(s);
      if (k < 1) raf = requestAnimationFrame(tick);
    };
    raf = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(raf);
  }, [text, duration]);
  return <span className={className}>{out}</span>;
};

/* ------------------------------------------------------------ 3D tilt card */
export const Tilt: React.FC<{ children: React.ReactNode; className?: string; max?: number }> = ({ children, className = '', max = 6 }) => {
  const ref = useRef<HTMLDivElement>(null);
  const move = (e: React.PointerEvent<HTMLDivElement>) => {
    const el = ref.current; if (!el || e.pointerType === 'touch') return;
    const r = el.getBoundingClientRect(); const x = (e.clientX - r.left) / r.width; const y = (e.clientY - r.top) / r.height;
    el.style.setProperty('--ry', `${(x - 0.5) * max * 2}deg`); el.style.setProperty('--rx', `${(0.5 - y) * max * 2}deg`);
    el.style.setProperty('--mx', `${x * 100}%`); el.style.setProperty('--my', `${y * 100}%`);
  };
  const leave = () => { const el = ref.current; if (el) { el.style.setProperty('--rx', '0deg'); el.style.setProperty('--ry', '0deg'); } };
  return <div ref={ref} className={`ss-tilt ${className}`} onPointerMove={move} onPointerLeave={leave}>{children}</div>;
};

/* ------------------------------------------------------------ countdown ring */
export const CountdownRing: React.FC<{ pct: number; size?: number; color?: string; children?: React.ReactNode }> = ({ pct, size = 72, color, children }) => {
  const r = (size - 10) / 2; const c = 2 * Math.PI * r; const p = Math.max(0, Math.min(1, pct));
  const col = color ?? (p > 0.5 ? 'var(--cyan)' : p > 0.2 ? 'var(--amber)' : 'var(--red)');
  return (
    <div className="ss-ring" style={{ width: size, height: size }}>
      <svg width={size} height={size}>
        <circle cx={size / 2} cy={size / 2} r={r} fill="none" stroke="rgba(255,255,255,.09)" strokeWidth="5" />
        <circle cx={size / 2} cy={size / 2} r={r} fill="none" stroke={col} strokeWidth="5" strokeLinecap="round"
          strokeDasharray={c} strokeDashoffset={c * (1 - p)} style={{ transition: 'stroke-dashoffset .8s, stroke .4s', filter: `drop-shadow(0 0 6px ${col})` }} />
      </svg>
      <div className="in">{children}</div>
    </div>
  );
};

/* ------------------------------------------------------------ charts */
function smooth(points: Array<[number, number]>, yMin = -Infinity, yMax = Infinity): string {
  const cl = (v: number) => Math.min(yMax, Math.max(yMin, v));
  if (points.length < 2) return '';
  let d = `M${points[0][0]},${points[0][1]}`;
  for (let i = 0; i < points.length - 1; i++) {
    const p0 = points[i - 1] ?? points[i]; const p1 = points[i]; const p2 = points[i + 1]; const p3 = points[i + 2] ?? p2;
    const c1x = p1[0] + (p2[0] - p0[0]) / 6; const c1y = cl(p1[1] + (p2[1] - p0[1]) / 6);
    const c2x = p2[0] - (p3[0] - p1[0]) / 6; const c2y = cl(p2[1] - (p3[1] - p1[1]) / 6);
    d += ` C${c1x.toFixed(1)},${c1y.toFixed(1)} ${c2x.toFixed(1)},${c2y.toFixed(1)} ${p2[0]},${p2[1]}`;
  }
  return d;
}

export const Sparkline: React.FC<{ values: number[]; color?: string; width?: number; height?: number }> = ({ values, color = '#22d3ee', width = 92, height = 34 }) => {
  const id = useMemo(() => `sp${Math.random().toString(36).slice(2, 8)}`, []);
  const max = Math.max(1, ...values);
  const pts: Array<[number, number]> = values.map((v, i) => [(i / Math.max(1, values.length - 1)) * width, height - 3 - (v / max) * (height - 8)]);
  const line = smooth(pts);
  return (
    <svg width={width} height={height} className="spark" aria-hidden="true">
      <defs><linearGradient id={id} x1="0" y1="0" x2="0" y2="1"><stop offset="0" stopColor={color} stopOpacity=".4" /><stop offset="1" stopColor={color} stopOpacity="0" /></linearGradient></defs>
      {line && <><path d={`${line} L${width},${height} L0,${height} Z`} fill={`url(#${id})`} /><path d={line} fill="none" stroke={color} strokeWidth="2" strokeLinecap="round" /></>}
    </svg>
  );
};

export const AreaChart: React.FC<{ labels: string[]; normal: number[]; attacks: number[]; height?: number }> = ({ labels, normal, attacks, height = 250 }) => {
  const W = 760; const H = height; const L = 34; const B = 26; const T = 14; const Rr = 8;
  const max = Math.max(4, ...normal, ...attacks);
  const x = (i: number) => L + (i / Math.max(1, labels.length - 1)) * (W - L - Rr);
  const y = (v: number) => T + (1 - v / max) * (H - T - B);
  const nPts = normal.map((v, i): [number, number] => [x(i), y(v)]);
  const aPts = attacks.map((v, i): [number, number] => [x(i), y(v)]);
  const nLine = smooth(nPts, T, H - B); const aLine = smooth(aPts, T, H - B);
  const ticks = [0, 0.25, 0.5, 0.75, 1].map((k) => Math.round(max * k));
  return (
    <svg viewBox={`0 0 ${W} ${H}`} width="100%" className="ss-chart" role="img" aria-label="Authentication events versus brute-force spikes over time">
      <defs>
        <linearGradient id="gN" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stopColor="#22d3ee" stopOpacity=".45" /><stop offset="1" stopColor="#22d3ee" stopOpacity="0" /></linearGradient>
        <linearGradient id="gA" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stopColor="#fb7185" stopOpacity=".5" /><stop offset="1" stopColor="#fb7185" stopOpacity="0" /></linearGradient>
        <filter id="glow"><feGaussianBlur stdDeviation="3" result="b" /><feMerge><feMergeNode in="b" /><feMergeNode in="SourceGraphic" /></feMerge></filter>
      </defs>
      {ticks.map((t) => (<g key={t}><line x1={L} x2={W - Rr} y1={y(t)} y2={y(t)} stroke="rgba(255,255,255,.07)" strokeDasharray="3 5" /><text x={L - 8} y={y(t) + 3} textAnchor="end">{t}</text></g>))}
      {labels.map((l, i) => (i % 2 === 0 ? <text key={i} x={x(i)} y={H - 6} textAnchor="middle">{l}</text> : null))}
      {nLine && <><path d={`${nLine} L${x(labels.length - 1)},${y(0)} L${x(0)},${y(0)} Z`} fill="url(#gN)" /><path d={nLine} fill="none" stroke="#22d3ee" strokeWidth="2.2" strokeLinecap="round" filter="url(#glow)" /></>}
      {aLine && <><path d={`${aLine} L${x(labels.length - 1)},${y(0)} L${x(0)},${y(0)} Z`} fill="url(#gA)" /><path d={aLine} fill="none" stroke="#fb7185" strokeWidth="2.2" strokeLinecap="round" filter="url(#glow)" /></>}
      {aPts.map(([px, py], i) => (attacks[i] > 0 ? <circle key={i} cx={px} cy={py} r="4" fill="#fb7185" stroke="#04060c" strokeWidth="2" /> : null))}
    </svg>
  );
};

/* ------------------------------------------------------------ modal */
export const Modal: React.FC<{ title: string; onClose: () => void; children: React.ReactNode }> = ({ title, onClose, children }) => {
  useEffect(() => {
    const h = (e: KeyboardEvent) => { if (e.key === 'Escape') onClose(); };
    window.addEventListener('keydown', h);
    return () => window.removeEventListener('keydown', h);
  }, [onClose]);
  return (
    <div className="ss-overlay" onMouseDown={(e) => { if (e.target === e.currentTarget) onClose(); }}>
      <div className="ss-card ss-modal glow" role="dialog" aria-modal="true" aria-label={title}>
        <div className="ss-row ss-between" style={{ marginBottom: 16 }}>
          <h3 className="ss-h" style={{ fontSize: 17 }}>{title}</h3>
          <button className="ss-btn ss-icon-btn" onClick={onClose} aria-label="Close"><Icon name="x" /></button>
        </div>
        {children}
      </div>
    </div>
  );
};

export const StatusChip: React.FC<{ status: string }> = ({ status }) => {
  const color = status === 'Active' ? 'green' : status === 'Exhausted' ? 'amber' : status === 'Expired' ? 'gray' : status === 'Revoked' ? 'red' : 'violet';
  return <span className={`ss-chip ${color}`}>{status}</span>;
};
