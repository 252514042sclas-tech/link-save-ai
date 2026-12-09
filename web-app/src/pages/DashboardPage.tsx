import { useEffect, useMemo, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  Activity,
  AlertTriangle,
  ArrowRight,
  BarChart3,
  Bookmark,
  ChevronRight,
  Flag,
  HelpCircle,
  Inbox,
  Lightbulb,
  Lock,
  LockOpen,
  Radar,
  ScanSearch,
  ShieldCheck,
  Sparkles,
} from 'lucide-react';
import { CyberButton, CyberCard, LoadingSkeleton, PageHeader, StatTile, VerdictBadge } from '../components/ui';
import { dashboardService, incomingLinksService, scanService } from '../services/domainServices';
import { extractApiError } from '../services/apiClient';
import { useAuth } from '../store/AuthContext';
import { useToast } from '../store/ToastContext';
import type { DashboardData, ScanRecord } from '../types';
import { computeSecurityScore, getVerdictCategory, isThreatScan } from '../utils/url';

type ReportRange = '7d' | '30d' | 'all';

export function DashboardPage() {
  const { user } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();

  const [dashboard, setDashboard] = useState<DashboardData | null>(null);
  const [scans, setScans] = useState<ScanRecord[]>([]);
  const [pendingIncomingCount, setPendingIncomingCount] = useState(0);
  const [loading, setLoading] = useState(true);
  const [range, setRange] = useState<ReportRange>('7d');

  useEffect(() => {
    let active = true;
    async function loadData() {
      setLoading(true);
      try {
        const [dash, history, incomingRes] = await Promise.all([
          dashboardService.getDashboard(),
          scanService.getScans('All', '', 200),
          incomingLinksService.getAll('Pending', '', 1).catch(() => ({ total: 0, pending_count: 0, items: [] })),
        ]);
        if (!active) return;
        setDashboard(dash);
        setScans(history);
        setPendingIncomingCount(incomingRes.pending_count ?? 0);
      } catch (err) {
        if (active) showToast(extractApiError(err, 'Failed to load dashboard.'), 'error');
      } finally {
        if (active) setLoading(false);
      }
    }
    loadData();
    const onFocus = () => {
      if (active) {
        Promise.all([
          dashboardService.getDashboard(),
          scanService.getScans('All', '', 200),
          incomingLinksService.getAll('Pending', '', 1).catch(() => ({ total: 0, pending_count: 0, items: [] })),
        ])
          .then(([dash, history, inc]) => {
            if (!active) return;
            setDashboard(dash);
            setScans(history);
            setPendingIncomingCount(inc.pending_count ?? 0);
          })
          .catch(() => {});
      }
    };
    window.addEventListener('focus', onFocus);
    const interval = window.setInterval(onFocus, 10_000);
    return () => {
      active = false;
      window.removeEventListener('focus', onFocus);
      window.clearInterval(interval);
    };
  }, []);

  const totalCount = scans.length > 0 ? scans.length : dashboard?.total_scans ?? 0;
  const safeCount =
    scans.length > 0
      ? scans.filter((s) => getVerdictCategory(s.status, s.prediction) === 'safe').length
      : dashboard?.safe_scans ?? 0;
  const threatCount =
    scans.length > 0 ? scans.filter((s) => isThreatScan(s)).length : dashboard?.suspicious_scans ?? 0;
  const unverifiedCount = Math.max(0, totalCount - safeCount - threatCount);
  const score = computeSecurityScore(scans, totalCount, safeCount, threatCount);

  const scoreColor = score >= 80 ? '#10B981' : score >= 55 ? '#F59E0B' : '#EF4444';

  const reportStats = useMemo(() => {
    const now = Date.now();
    const cutoff =
      range === '7d' ? now - 7 * 86400_000 : range === '30d' ? now - 30 * 86400_000 : 0;

    const filtered = scans.filter((s) => {
      if (range === 'all') return true;
      const dt = s.created_at ? Date.parse(s.created_at.replace(' ', 'T')) : NaN;
      return Number.isNaN(dt) ? true : dt >= cutoff;
    });

    const buckets = range === '7d' ? ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'] : ['W1', 'W2', 'W3', 'W4'];
    const counts = new Array(buckets.length).fill(0);

    filtered.forEach((s) => {
      const dt = s.created_at ? new Date(s.created_at.replace(' ', 'T')) : new Date();
      if (range === '7d') {
        const dayIdx = (dt.getDay() + 6) % 7;
        counts[dayIdx] += 1;
      } else {
        const ageDays = Math.max(0, Math.floor((now - dt.getTime()) / 86400_000));
        const weekIdx = Math.min(3, Math.floor(ageDays / 7));
        counts[3 - weekIdx] += 1;
      }
    });

    const maxBar = Math.max(1, ...counts);
    const fSafe = filtered.filter((s) => getVerdictCategory(s.status, s.prediction) === 'safe').length;
    const fThreats = filtered.filter((s) => isThreatScan(s)).length;
    const fUnverified = Math.max(0, filtered.length - fSafe - fThreats);
    const cleanRate = filtered.length > 0 ? Math.round((fSafe / filtered.length) * 100) : 100;

    return { buckets, counts, maxBar, total: filtered.length, fSafe, fThreats, fUnverified, cleanRate };
  }, [scans, range]);

  const recentScans = scans.length > 0 ? scans.slice(0, 5) : dashboard?.recent_scans ?? [];

  if (loading) {
    return (
      <div className="space-y-6">
        <div className="h-16 w-80 rounded-2xl bg-white/80 dark:bg-[#101B30]/70 animate-pulse" />
        <div className="grid grid-cols-1 gap-5 lg:grid-cols-12">
          <div className="h-44 rounded-2xl bg-white/80 dark:bg-[#101B30]/70 animate-pulse lg:col-span-5" />
          <div className="h-44 rounded-2xl bg-white/80 dark:bg-[#101B30]/70 animate-pulse lg:col-span-7" />
        </div>
        <LoadingSkeleton rows={4} />
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Security Operations Center"
        title={`Hello, ${dashboard?.user?.name || user?.name || 'Operator'}`}
        description="Real-time threat intelligence & URL classification powered by Linear SVM (ONNX)"
        actions={
          <>
            <Link
              to="/incoming"
              className="inline-flex items-center gap-1.5 rounded-xl border border-[#DCE6F2] bg-white px-3 py-2 text-xs font-semibold text-slate-700 hover:border-sky-300 hover:bg-sky-50/50 dark:border-[#1E2F4C] dark:bg-[#101B30] dark:text-slate-200 dark:hover:bg-[#162440] transition-colors"
            >
              <Inbox className="h-3.5 w-3.5 text-[#0284C7] dark:text-[#38BDF8]" />
              Incoming ({pendingIncomingCount})
            </Link>
            <Link
              to="/saved"
              className="inline-flex items-center gap-1.5 rounded-xl border border-[#DCE6F2] bg-white px-3 py-2 text-xs font-semibold text-slate-700 hover:border-sky-300 hover:bg-sky-50/50 dark:border-[#1E2F4C] dark:bg-[#101B30] dark:text-slate-200 dark:hover:bg-[#162440] transition-colors"
            >
              <Bookmark className="h-3.5 w-3.5 text-[#2563EB] dark:text-[#38BDF8]" />
              Saved ({dashboard?.saved_links_count ?? 0})
            </Link>
            <Link
              to="/reports"
              className="inline-flex items-center gap-1.5 rounded-xl border border-[#DCE6F2] bg-white px-3 py-2 text-xs font-semibold text-slate-700 hover:border-sky-300 hover:bg-sky-50/50 dark:border-[#1E2F4C] dark:bg-[#101B30] dark:text-slate-200 dark:hover:bg-[#162440] transition-colors"
            >
              <Flag className="h-3.5 w-3.5 text-rose-500" />
              Reports ({dashboard?.reports_count ?? 0})
            </Link>
            <Link
              to="/tips"
              className="inline-flex items-center gap-1.5 rounded-xl border border-[#DCE6F2] bg-white px-3 py-2 text-xs font-semibold text-slate-700 hover:border-sky-300 hover:bg-sky-50/50 dark:border-[#1E2F4C] dark:bg-[#101B30] dark:text-slate-200 dark:hover:bg-[#162440] transition-colors"
            >
              <Lightbulb className="h-3.5 w-3.5 text-amber-500" />
              Tips
            </Link>
          </>
        }
      />

      {/* Top Row: Security Posture Gauge + Universal Scanner Operations Card */}
      <div className="grid grid-cols-1 gap-5 lg:grid-cols-12">
        <CyberCard className="lg:col-span-5 flex flex-col justify-between gap-4">
          <div className="flex items-center gap-5 sm:gap-6">
            <div className="relative flex h-28 w-28 shrink-0 items-center justify-center">
              <svg viewBox="0 0 100 100" className="h-full w-full -rotate-90">
                <circle
                  cx="50"
                  cy="50"
                  r="42"
                  fill="none"
                  stroke="currentColor"
                  strokeWidth="8.5"
                  className="text-slate-200/80 dark:text-slate-800"
                />
                <circle
                  cx="50"
                  cy="50"
                  r="42"
                  fill="none"
                  stroke={scoreColor}
                  strokeWidth="8.5"
                  strokeLinecap="round"
                  strokeDasharray={`${(score / 100) * 264} 264`}
                  className="transition-all duration-700 ease-out"
                />
              </svg>
              <div className="absolute text-center">
                <div className="text-2xl font-black tabular-nums text-[#0F172A] dark:text-white">{score}</div>
                <div className="text-[10px] font-bold uppercase tracking-widest text-slate-400">/ 100</div>
              </div>
            </div>

            <div className="min-w-0 flex-1">
              <span
                className={`inline-flex items-center gap-1.5 rounded-full border px-2.5 py-0.5 text-[10px] font-bold uppercase tracking-wider ${
                  threatCount > 0
                    ? 'border-rose-200 bg-rose-50 text-rose-700 dark:border-rose-800/60 dark:bg-rose-950/50 dark:text-rose-300'
                    : 'border-emerald-200 bg-emerald-50 text-emerald-700 dark:border-emerald-800/60 dark:bg-emerald-950/50 dark:text-emerald-300'
                }`}
              >
                <span className={`h-1.5 w-1.5 rounded-full ${threatCount > 0 ? 'bg-rose-500' : 'bg-emerald-500'}`} />
                {threatCount > 0 ? 'Attention Needed' : 'Optimal Defense'}
              </span>
              <h2 className="mt-2 text-lg font-extrabold text-[#0F172A] dark:text-white leading-snug">
                {dashboard?.protection_title || (threatCount > 0 ? 'Threat Activity Detected' : 'System Posture: Secure')}
              </h2>
              <p className="mt-1 text-xs text-slate-500 dark:text-slate-400 tabular-nums">
                {safeCount} safe &bull; {unverifiedCount} unverified &bull; {threatCount} threat(s) across {totalCount} scan(s)
              </p>
            </div>
          </div>

          <div className="flex items-center justify-between border-t border-slate-100 pt-3 dark:border-[#1B2B46]">
            <div className="flex items-center gap-3 text-xs">
              <span className="font-semibold text-emerald-600 dark:text-emerald-400">{safeCount} Safe</span>
              <span className="text-slate-300 dark:text-slate-700">|</span>
              <span className="font-semibold text-rose-600 dark:text-rose-400">{threatCount} Threats</span>
            </div>
            <Link
              to="/radar"
              className="inline-flex items-center gap-1 text-xs font-bold text-[#0284C7] hover:underline dark:text-[#38BDF8]"
            >
              Open Threat Radar <ArrowRight className="h-3.5 w-3.5" />
            </Link>
          </div>
        </CyberCard>

        <CyberCard className="lg:col-span-7 flex flex-col justify-between bg-gradient-to-br from-white via-white to-sky-50/60 dark:from-[#101B30] dark:via-[#101B30] dark:to-[#13223E]">
          <div>
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div className="flex items-center gap-3">
                <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-[#0F172A] text-white shadow-sm dark:bg-[#0284C7]">
                  <ScanSearch className="h-5 w-5" />
                </div>
                <div>
                  <h2 className="text-base font-extrabold text-[#0F172A] dark:text-white">
                    Universal URL &amp; Message Scanner
                  </h2>
                  <p className="text-xs text-slate-500 dark:text-slate-400">
                    Direct URLs, <code>.onion</code> checks &amp; SMS/WhatsApp extraction
                  </p>
                </div>
              </div>
              <span className="inline-flex items-center gap-1.5 rounded-full border border-sky-200 bg-sky-50 px-3 py-1 text-[11px] font-bold text-[#0284C7] dark:border-sky-800/60 dark:bg-sky-950/50 dark:text-[#38BDF8]">
                <Sparkles className="h-3 w-3" />
                LINEAR SVM (ONNX)
              </span>
            </div>

            <div className="mt-4 grid grid-cols-1 gap-2.5 sm:grid-cols-3 text-xs">
              <div className="rounded-xl border border-[#DCE6F2] bg-white/90 px-3 py-2 font-semibold text-slate-700 dark:border-[#1E2F4C] dark:bg-[#0B1426] dark:text-slate-200">
                Auto URL / SMS Detection
              </div>
              <div className="rounded-xl border border-[#DCE6F2] bg-white/90 px-3 py-2 font-semibold text-slate-700 dark:border-[#1E2F4C] dark:bg-[#0B1426] dark:text-slate-200">
                Multi-Link Extraction
              </div>
              <div className="rounded-xl border border-[#DCE6F2] bg-white/90 px-3 py-2 font-semibold text-slate-700 dark:border-[#1E2F4C] dark:bg-[#0B1426] dark:text-slate-200">
                Explainable AI Telemetry
              </div>
            </div>
          </div>

          <div className="mt-4 flex flex-wrap items-center justify-between gap-3 border-t border-slate-100 pt-3.5 dark:border-[#1B2B46]">
            <Link
              to="/incoming"
              className="inline-flex items-center gap-2 text-xs font-semibold text-slate-600 hover:text-[#0284C7] dark:text-slate-300 dark:hover:text-[#38BDF8]"
            >
              <Inbox className="h-4 w-4 text-[#0284C7]" />
              <span>
                <strong className="tabular-nums">{pendingIncomingCount}</strong> pending incoming link(s)
              </span>
              <ChevronRight className="h-3.5 w-3.5" />
            </Link>

            <CyberButton onClick={() => navigate('/scanner')} size="md">
              <ScanSearch className="h-4 w-4" />
              Open Universal Scanner
              <ArrowRight className="h-4 w-4" />
            </CyberButton>
          </div>
        </CyberCard>
      </div>

      {/* 4 Standardized KPI Stat Tiles */}
      <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
        <StatTile
          label="Total Scans"
          value={totalCount}
          subtext={`${dashboard?.today_scans ?? 0} today • ${dashboard?.https_percentage ?? 0}% HTTPS`}
          icon={<Activity className="h-5 w-5" />}
          tone="blue"
          onClick={() => navigate('/history')}
        />
        <StatTile
          label="Safe Links"
          value={safeCount}
          subtext={`${totalCount > 0 ? Math.round((safeCount / totalCount) * 100) : 100}% clean ratio`}
          icon={<ShieldCheck className="h-5 w-5" />}
          tone="safe"
          onClick={() => navigate('/history')}
        />
        <StatTile
          label="Threats Flagged"
          value={threatCount}
          subtext="Suspicious & Malicious"
          icon={<AlertTriangle className="h-5 w-5" />}
          tone="danger"
          onClick={() => navigate('/alerts')}
        />
        <StatTile
          label="Unverified"
          value={unverifiedCount}
          subtext="Offline / Inconclusive"
          icon={<HelpCircle className="h-5 w-5" />}
          tone="warning"
          onClick={() => navigate('/history')}
        />
      </div>

      {/* Bottom Row: Weekly Security Analytics + Recent Scan Activity */}
      <div className="grid grid-cols-1 gap-5 lg:grid-cols-12">
        <CyberCard className="lg:col-span-5 flex flex-col justify-between">
          <div>
            <div className="flex items-center justify-between gap-2">
              <div className="flex items-center gap-2">
                <BarChart3 className="h-4 w-4 text-[#0284C7] dark:text-[#38BDF8]" />
                <h2 className="text-sm font-extrabold uppercase tracking-wider text-[#0F172A] dark:text-white">
                  Weekly Security Analytics
                </h2>
              </div>
              <Link
                to="/weekly-report"
                className="shrink-0 whitespace-nowrap rounded-lg border border-[#DCE6F2] bg-slate-50 px-2.5 py-1 text-xs font-bold text-[#0284C7] hover:bg-sky-50 dark:border-[#1E2F4C] dark:bg-[#0B1426] dark:text-[#38BDF8]"
              >
                {reportStats.total} Total &bull; Full Report &rarr;
              </Link>
            </div>

            <div className="mt-3.5 grid grid-cols-3 gap-1 rounded-xl border border-[#E6EEF8] bg-slate-50 p-1 dark:border-[#1B2B46] dark:bg-[#0B1426]">
              {([
                ['7d', '7 Days'],
                ['30d', '30 Days'],
                ['all', 'All-Time'],
              ] as const).map(([key, label]) => (
                <button
                  key={key}
                  type="button"
                  onClick={() => setRange(key)}
                  className={`rounded-lg py-1.5 text-xs font-bold transition-all ${
                    range === key
                      ? 'bg-white text-[#0284C7] shadow-xs dark:bg-[#162440] dark:text-[#38BDF8]'
                      : 'text-slate-500 hover:text-slate-800 dark:text-slate-400 dark:hover:text-slate-200'
                  }`}
                >
                  {label}
                </button>
              ))}
            </div>

            <div className="mt-6 flex h-36 items-end justify-between gap-2 px-1">
              {reportStats.buckets.map((label, idx) => {
                const count = reportStats.counts[idx];
                const pct = count > 0 ? Math.max(14, Math.round((count / reportStats.maxBar) * 100)) : 8;
                return (
                  <div key={`${range}-${label}`} className="group flex flex-1 flex-col items-center gap-1.5">
                    <span className="text-[11px] font-bold tabular-nums text-slate-500 dark:text-slate-400">
                      {count > 0 ? count : '-'}
                    </span>
                    <div
                      className="flex h-24 w-full max-w-[26px] items-end rounded-full bg-slate-100 p-0.5 dark:bg-[#0B1426]"
                      title={`${label}: ${count} scan(s)`}
                    >
                      <div
                        style={{ height: `${pct}%` }}
                        className={`animate-bar-grow w-full rounded-full transition-all ${
                          count > 0
                            ? 'bg-gradient-to-t from-[#0284C7] to-[#38BDF8] group-hover:brightness-110'
                            : 'bg-slate-200 dark:bg-slate-800'
                        }`}
                      />
                    </div>
                    <span className="text-[11px] font-semibold text-slate-500 dark:text-slate-400">{label}</span>
                  </div>
                );
              })}
            </div>
          </div>

          <div className="mt-5 flex items-center justify-between border-t border-slate-100 pt-3 text-xs tabular-nums dark:border-[#1B2B46]">
            <span className="font-semibold text-emerald-600 dark:text-emerald-400">Safe: {reportStats.fSafe}</span>
            <span className="font-semibold text-rose-600 dark:text-rose-400">Threats: {reportStats.fThreats}</span>
            <span className="font-semibold text-amber-600 dark:text-amber-400">Unverified: {reportStats.fUnverified}</span>
            <span className="font-bold text-[#0F172A] dark:text-white">Clean: {reportStats.cleanRate}%</span>
          </div>
        </CyberCard>

        <CyberCard className="lg:col-span-7 flex flex-col justify-between">
          <div>
            <div className="mb-3 flex items-center justify-between">
              <div className="flex items-center gap-2">
                <Radar className="h-4 w-4 text-[#0284C7] dark:text-[#38BDF8]" />
                <h2 className="text-sm font-extrabold uppercase tracking-wider text-[#0F172A] dark:text-white">
                  Recent Scan Activity
                </h2>
              </div>
              <Link to="/history" className="text-xs font-bold text-[#0284C7] hover:underline dark:text-[#38BDF8]">
                View All ({totalCount})
              </Link>
            </div>

            {recentScans.length === 0 ? (
              <div className="py-10 text-center">
                <p className="text-sm text-slate-500 dark:text-slate-400">
                  No scans recorded yet. Use the Universal Scanner to inspect a URL or message.
                </p>
                <CyberButton variant="secondary" size="sm" onClick={() => navigate('/scanner')} className="mt-3">
                  Scan Now
                </CyberButton>
              </div>
            ) : (
              <div className="divide-y divide-slate-100 dark:divide-[#1B2B46]">
                {recentScans.map((item) => (
                  <button
                    type="button"
                    key={item.id}
                    onClick={() => navigate(`/scans/${item.id}`, { state: { scan: item } })}
                    className="flex w-full items-center justify-between gap-3 rounded-xl px-2.5 py-3 text-left hover:bg-slate-50 dark:hover:bg-[#0B1426] transition-colors"
                  >
                    <div className="min-w-0 flex-1">
                      <div className="flex items-center gap-2">
                        {item.isHttps ? (
                          <Lock className="h-3.5 w-3.5 shrink-0 text-emerald-500" />
                        ) : (
                          <LockOpen className="h-3.5 w-3.5 shrink-0 text-amber-500" />
                        )}
                        <span className="truncate font-mono text-xs font-semibold text-[#0F172A] dark:text-white">
                          {item.url}
                        </span>
                      </div>
                      <div className="mt-1 flex flex-wrap items-center gap-2 text-[11px] text-slate-500 dark:text-slate-400">
                        <span>{item.detection_method || 'Linear SVM (ONNX)'}</span>
                        <span>&bull;</span>
                        <span>{item.source || 'Universal Scanner'}</span>
                        <span>&bull;</span>
                        <span className="tabular-nums">{item.timestamp}</span>
                      </div>
                    </div>
                    <div className="flex items-center gap-2 shrink-0">
                      <VerdictBadge status={item.status} prediction={item.prediction} />
                      <ChevronRight className="h-4 w-4 text-slate-400" />
                    </div>
                  </button>
                ))}
              </div>
            )}
          </div>
        </CyberCard>
      </div>
    </div>
  );
}
