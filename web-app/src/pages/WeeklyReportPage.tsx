import { useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Activity, AlertTriangle, BarChart3, ShieldAlert, ShieldCheck } from 'lucide-react';
import { CyberCard, EmptyState, LoadingSkeleton, PageHeader, StatTile, VerdictBadge } from '../components/ui';
import { scanService } from '../services/domainServices';
import { useToast } from '../store/ToastContext';
import type { ScanRecord } from '../types';
import { getVerdictCategory, isThreatScan } from '../utils/url';

type Period = '7d' | '30d' | 'all';

function parseTimestamp(scan: Pick<ScanRecord, 'created_at' | 'timestamp'>): number {
  if (scan.created_at) {
    const iso = scan.created_at.includes('T') ? scan.created_at : scan.created_at.replace(' ', 'T');
    const parsed = Date.parse(iso);
    if (!Number.isNaN(parsed)) return parsed;
  }
  const ts = scan.timestamp?.trim();
  if (!ts) return 0;
  // PHP DATE_FORMAT '%b %d, %h:%i %p' omits the year ("Dec 05, 09:21 AM"), which V8 parses as 2001.
  if (!/\b20\d{2}\b/.test(ts)) {
    const year = new Date().getFullYear();
    const withYear = ts.replace(/^([A-Za-z]{3}\s+\d{1,2}),\s*/, `$1, ${year} `);
    let parsed = Date.parse(withYear);
    if (!Number.isNaN(parsed)) {
      if (parsed > Date.now() + 86400 * 1000) {
        parsed = Date.parse(ts.replace(/^([A-Za-z]{3}\s+\d{1,2}),\s*/, `$1, ${year - 1} `));
      }
      if (!Number.isNaN(parsed)) return parsed;
    }
  }
  const isoLike = ts.includes('T') ? ts : ts.replace(' ', 'T');
  const parsed = Date.parse(isoLike);
  return Number.isNaN(parsed) ? 0 : parsed;
}

export function WeeklyReportPage() {
  const navigate = useNavigate();
  const { showToast } = useToast();
  const [period, setPeriod] = useState<Period>('7d');
  const [scans, setScans] = useState<ScanRecord[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let active = true;
    async function load(silent = false) {
      if (!silent) setLoading(true);
      try {
        const list = await scanService.getScans('All', '', 300);
        if (active) setScans(list);
      } catch {
        if (active && !silent) showToast('Failed to load weekly security report', 'error');
      } finally {
        if (active && !silent) setLoading(false);
      }
    }
    load(false);
    const onFocus = () => {
      if (active) load(true);
    };
    window.addEventListener('focus', onFocus);
    const interval = window.setInterval(() => {
      if (active) load(true);
    }, 15_000);
    return () => {
      active = false;
      window.removeEventListener('focus', onFocus);
      window.clearInterval(interval);
    };
  }, []);

  const report = useMemo(() => {
    const now = Date.now();
    const cutoff =
      period === '7d'
        ? now - 7 * 86400 * 1000
        : period === '30d'
        ? now - 30 * 86400 * 1000
        : 0;

    const filtered = scans.filter((s) => {
      if (cutoff === 0) return true;
      const ms = parseTimestamp(s);
      return ms === 0 || ms >= cutoff;
    });

    const safeCount = filtered.filter((s) => getVerdictCategory(s.status, s.prediction) === 'safe').length;
    const threatCount = filtered.filter((s) => isThreatScan(s)).length;
    const unverifiedCount = Math.max(0, filtered.length - safeCount - threatCount);
    const cleanRatio = filtered.length > 0 ? Math.round((safeCount / filtered.length) * 100) : 100;

    const bucketCount = period === 'all' ? 6 : 7;
    const spanDays = period === '30d' ? 30 : period === 'all' ? 90 : 7;
    const stepMs = (spanDays * 86400 * 1000) / bucketCount;

    const counts = new Array(bucketCount).fill(0);
    const labels: string[] = [];
    for (let i = 0; i < bucketCount; i++) {
      const bucketEnd = now - (bucketCount - 1 - i) * stepMs;
      const d = new Date(bucketEnd);
      labels.push(
        period === '7d'
          ? d.toLocaleDateString(undefined, { weekday: 'short' })
          : d.toLocaleDateString(undefined, { month: 'short', day: 'numeric' })
      );
    }

    filtered.forEach((s) => {
      const ms = parseTimestamp(s) || now;
      const age = Math.max(0, now - ms);
      const bucketFromRight = Math.min(bucketCount - 1, Math.floor(age / stepMs));
      const idx = bucketCount - 1 - bucketFromRight;
      if (idx >= 0 && idx < bucketCount) counts[idx] += 1;
    });

    const maxBar = Math.max(1, ...counts);

    return { filtered, safeCount, threatCount, unverifiedCount, cleanRatio, labels, counts, maxBar };
  }, [scans, period]);

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Security Telemetry"
        title="Weekly Security Report"
        description="Real-time threat exposure analytics, cleanliness ratio, and chronological audit log computed from your database."
        actions={
          <div className="flex rounded-xl border border-slate-200/90 bg-white p-1 dark:border-[#1E2E48] dark:bg-[#0D1626]">
            {([
              { id: '7d', label: '7 Days' },
              { id: '30d', label: '30 Days' },
              { id: 'all', label: 'All Time' },
            ] as const).map((tab) => (
              <button
                key={tab.id}
                type="button"
                onClick={() => setPeriod(tab.id)}
                className={`rounded-lg px-3.5 py-1.5 text-xs font-bold transition-colors ${
                  period === tab.id
                    ? 'bg-sky-600 text-white shadow-sm'
                    : 'text-slate-600 hover:text-navy-950 dark:text-slate-300 dark:hover:text-white'
                }`}
              >
                {tab.label}
              </button>
            ))}
          </div>
        }
      />

      {loading ? (
        <LoadingSkeleton rows={4} />
      ) : (
        <>
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <StatTile
              label="Period Scans"
              value={report.filtered.length}
              subtext="Processed inspections"
              icon={<Activity className="h-4.5 w-4.5" />}
              tone="blue"
            />
            <StatTile
              label="Safe / Low Risk"
              value={report.safeCount}
              subtext={`${report.cleanRatio}% clean ratio`}
              icon={<ShieldCheck className="h-4.5 w-4.5" />}
              tone="safe"
            />
            <StatTile
              label="Threats Flagged"
              value={report.threatCount}
              subtext="Phishing / high risk"
              icon={<ShieldAlert className="h-4.5 w-4.5" />}
              tone="danger"
            />
            <StatTile
              label="Unverified Links"
              value={report.unverifiedCount}
              subtext="Review recommended"
              icon={<AlertTriangle className="h-4.5 w-4.5" />}
              tone="warning"
            />
          </div>

          <CyberCard>
            <div className="mb-5 flex flex-wrap items-center justify-between gap-2">
              <div className="flex items-center gap-2">
                <BarChart3 className="h-5 w-5 text-sky-600 dark:text-sky-400" />
                <h2 className="text-base font-extrabold text-navy-950 dark:text-white">Scan Activity Distribution</h2>
              </div>
              <span className="text-xs font-semibold text-slate-400 tabular-nums">
                Peak bucket: {Math.max(0, ...report.counts)} scans
              </span>
            </div>
            <div className="flex h-44 items-end justify-between gap-3 px-2">
              {report.labels.map((label, idx) => {
                const count = report.counts[idx];
                const pct = count > 0 ? Math.max(14, Math.round((count / report.maxBar) * 100)) : 6;
                return (
                  <div key={`${label}-${idx}`} className="flex flex-1 flex-col items-center gap-2">
                    <span className="text-xs font-bold text-slate-500 tabular-nums dark:text-slate-400">
                      {count > 0 ? count : '–'}
                    </span>
                    <div className="flex h-28 w-full max-w-[38px] items-end rounded-xl bg-slate-100 p-1 dark:bg-[#08101D]">
                      <div
                        style={{ height: `${pct}%` }}
                        className={`animate-bar-grow w-full rounded-lg ${
                          count > 0
                            ? 'bg-gradient-to-t from-sky-600 to-sky-400'
                            : 'bg-slate-200 dark:bg-slate-700/60'
                        }`}
                      />
                    </div>
                    <span className="text-xs font-semibold text-slate-500 dark:text-slate-400">{label}</span>
                  </div>
                );
              })}
            </div>
          </CyberCard>

          {report.filtered.length === 0 ? (
            <EmptyState
              icon={<ShieldCheck className="h-6 w-6" />}
              title="No Scans in Selected Period"
              description="Run a scan from the Universal Scanner or your Android app to populate this report."
            />
          ) : (
            <CyberCard className="space-y-3">
              <div className="flex items-center justify-between border-b border-slate-100 pb-3 dark:border-[#182840]">
                <h2 className="text-base font-extrabold text-navy-950 dark:text-white">
                  Scanned URLs in Period ({report.filtered.length})
                </h2>
                <span className="text-xs font-semibold text-slate-400">Click row for forensic breakdown</span>
              </div>
              <div className="divide-y divide-slate-100 dark:divide-[#182840]">
                {report.filtered.map((item) => (
                  <div
                    key={item.id}
                    onClick={() => navigate(`/scans/${item.id}`, { state: { scan: item } })}
                    className="flex cursor-pointer items-center justify-between gap-3 rounded-xl px-2.5 py-3 transition-colors hover:bg-slate-50 dark:hover:bg-[#132035]/60"
                  >
                    <div className="min-w-0 flex-1">
                      <div className="flex items-center gap-2">
                        {isThreatScan(item) ? (
                          <ShieldAlert className="h-4 w-4 shrink-0 text-rose-500" />
                        ) : (
                          <ShieldCheck className="h-4 w-4 shrink-0 text-emerald-500" />
                        )}
                        <span className="truncate font-mono text-sm font-semibold text-navy-950 dark:text-white">
                          {item.url}
                        </span>
                      </div>
                      <div className="mt-1 text-xs text-slate-500 dark:text-slate-400">
                        {item.source || 'Scanner'} &bull; {item.detection_method || 'Linear SVM (ONNX)'} &bull;{' '}
                        <span className="tabular-nums">{item.timestamp}</span>
                      </div>
                    </div>
                    <VerdictBadge status={item.status} prediction={item.prediction} />
                  </div>
                ))}
              </div>
            </CyberCard>
          )}
        </>
      )}
    </div>
  );
}
