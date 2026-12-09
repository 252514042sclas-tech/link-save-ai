import { useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Activity, CheckCircle2, ChevronRight, Cpu, Radar, ShieldAlert, ShieldCheck, Smartphone } from 'lucide-react';
import { CyberCard, LoadingSkeleton, PageHeader, StatTile, VerdictBadge } from '../components/ui';
import { knowledgeService, notificationsService, scanService } from '../services/domainServices';
import { extractApiError } from '../services/apiClient';
import { useToast } from '../store/ToastContext';
import type { EngineStatusItem, NotificationItem, ScanRecord } from '../types';
import { extractUrlsFromText, getVerdictCategory, isThreatScan } from '../utils/url';

export function RadarPage() {
  const { showToast } = useToast();
  const navigate = useNavigate();
  const [scans, setScans] = useState<ScanRecord[]>([]);
  const [alerts, setAlerts] = useState<NotificationItem[]>([]);
  const [engines, setEngines] = useState<Record<string, EngineStatusItem>>({});
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let active = true;
    async function load(silent = false) {
      try {
        const [scanData, notifData, intelData] = await Promise.all([
          scanService.getScans('All', '', 200),
          notificationsService.getNotifications(),
          knowledgeService.getIntelStatus(),
        ]);
        if (!active) return;
        setScans(scanData);
        setAlerts(notifData.notifications);
        setEngines(intelData.engines);
      } catch (err) {
        if (active && !silent) showToast(extractApiError(err, 'Failed to load Threat Radar.'), 'error');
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
    }, 10_000);
    return () => {
      active = false;
      window.removeEventListener('focus', onFocus);
      window.clearInterval(interval);
    };
  }, []);

  const uniqueThreatsCount = useMemo(() => {
    const keys = new Set<string>();
    scans.filter(isThreatScan).forEach((s) => {
      const k = s.url.trim().replace(/\/+$/, '').toLowerCase();
      if (k) keys.add(k);
    });
    alerts
      .filter((a) => a.type === 'ALERT')
      .forEach((a) => {
        const url = extractUrlsFromText(a.message)[0];
        if (url) keys.add(url.trim().replace(/\/+$/, '').toLowerCase());
        else keys.add(`alert_${a.id}`);
      });
    return keys.size;
  }, [scans, alerts]);

  const safeCount = scans.filter((s) => getVerdictCategory(s.status, s.prediction) === 'safe').length;
  const recentThreats = scans.filter(isThreatScan).slice(0, 6);

  if (loading) return <LoadingSkeleton rows={4} />;

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Engine Health & Threat Telemetry"
        title="Autonomous Threat Radar"
        description="Live Threat Intelligence engine status and deduplicated cross-platform threat telemetry"
      />

      <CyberCard className="border-sky-200/80 bg-sky-50/50 dark:border-sky-900/50 dark:bg-sky-950/20">
        <div className="flex items-start gap-3">
          <Smartphone className="mt-0.5 h-5 w-5 shrink-0 text-[#0284C7] dark:text-[#38BDF8]" />
          <div className="text-sm text-slate-700 dark:text-slate-300 leading-relaxed">
            <strong>Android Notification Listener Scope:</strong> Real-time passive WhatsApp/SMS notification interception runs natively on the Android app due to browser OS sandbox rules. Web Radar displays live synchronized scans and alerts from your shared MySQL backend.
          </div>
        </div>
      </CyberCard>

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
        <StatTile
          label="Total Inspections"
          value={scans.length}
          subtext="Across Website & Android"
          icon={<Activity className="h-5 w-5" />}
          tone="blue"
        />
        <StatTile
          label="Unique Threats Blocked"
          value={uniqueThreatsCount}
          subtext="Deduplicated across scans & alerts"
          icon={<ShieldAlert className="h-5 w-5" />}
          tone="danger"
        />
        <StatTile
          label="Verified Safe"
          value={safeCount}
          subtext="Low-risk classifications"
          icon={<ShieldCheck className="h-5 w-5" />}
          tone="safe"
        />
      </div>

      <div className="grid grid-cols-1 gap-5 lg:grid-cols-2">
        <CyberCard>
          <h2 className="mb-4 flex items-center gap-2 text-sm font-extrabold uppercase tracking-wider text-[#0F172A] dark:text-white">
            <Cpu className="h-4 w-4 text-[#0284C7] dark:text-[#38BDF8]" />
            Threat Intelligence &amp; ML Engines
          </h2>
          <div className="space-y-2.5">
            {Object.entries(engines).map(([key, eng]) => (
              <div
                key={key}
                className="flex items-center justify-between gap-3 rounded-xl border border-[#E6EEF8] bg-slate-50/70 px-4 py-3 dark:border-[#1B2B46] dark:bg-[#0B1426]"
              >
                <div className="text-sm font-semibold text-[#0F172A] dark:text-white">{eng.engine}</div>
                <span
                  className={`inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-xs font-bold ${
                    eng.configured
                      ? 'bg-emerald-50 text-emerald-700 border border-emerald-200 dark:border-emerald-800/50 dark:bg-emerald-950/50 dark:text-emerald-300'
                      : 'bg-slate-100 text-slate-600 border border-slate-200 dark:border-slate-700 dark:bg-slate-800 dark:text-slate-400'
                  }`}
                >
                  {eng.configured ? (
                    <>
                      <CheckCircle2 className="h-3.5 w-3.5" /> Active
                    </>
                  ) : (
                    'Standby'
                  )}
                </span>
              </div>
            ))}
          </div>
        </CyberCard>

        <CyberCard>
          <h2 className="mb-4 flex items-center gap-2 text-sm font-extrabold uppercase tracking-wider text-[#0F172A] dark:text-white">
            <Radar className="h-4 w-4 text-rose-500" />
            Recent Flagged Threats
          </h2>
          {recentThreats.length === 0 ? (
            <p className="py-10 text-center text-sm text-slate-500 dark:text-slate-400">
              No threats detected in recent scan logs.
            </p>
          ) : (
            <div className="space-y-2.5">
              {recentThreats.map((item) => (
                <button
                  type="button"
                  key={item.id}
                  onClick={() => navigate(`/scans/${item.id}`, { state: { scan: item } })}
                  className="flex w-full items-center justify-between gap-3 rounded-xl border border-rose-200/80 bg-rose-50/40 px-3.5 py-2.5 text-left hover:bg-rose-50 dark:border-rose-950/60 dark:bg-rose-950/20 dark:hover:bg-rose-950/40 transition-colors"
                >
                  <div className="min-w-0 flex-1 flex items-center gap-2.5">
                    <ShieldAlert className="h-4 w-4 shrink-0 text-rose-600" />
                    <div className="min-w-0">
                      <div className="truncate font-mono text-xs font-semibold text-[#0F172A] dark:text-white">
                        {item.url}
                      </div>
                      <div className="text-[11px] tabular-nums text-slate-500">
                        {item.source || 'Scanner'} &bull; {item.timestamp}
                      </div>
                    </div>
                  </div>
                  <div className="flex items-center gap-1.5 shrink-0">
                    <VerdictBadge status={item.status} prediction={item.prediction} />
                    <ChevronRight className="h-4 w-4 text-slate-400" />
                  </div>
                </button>
              ))}
            </div>
          )}
        </CyberCard>
      </div>
    </div>
  );
}
