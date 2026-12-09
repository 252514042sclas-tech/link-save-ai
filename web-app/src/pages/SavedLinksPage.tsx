import { useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Bookmark, ExternalLink, Lock, RefreshCw, Search, ShieldAlert, ShieldCheck, Trash2, Unlock } from 'lucide-react';
import { ConfirmDialog, CyberButton, CyberCard, EmptyState, LoadingSkeleton, PageHeader, VerdictBadge } from '../components/ui';
import { savedService } from '../services/domainServices';
import { useToast } from '../store/ToastContext';
import type { ScanRecord } from '../types';
import { formatConfidencePercent, isThreatScan } from '../utils/url';

export function SavedLinksPage() {
  const navigate = useNavigate();
  const { showToast } = useToast();
  const [items, setItems] = useState<ScanRecord[]>([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [removeTarget, setRemoveTarget] = useState<ScanRecord | null>(null);
  const [removing, setRemoving] = useState(false);

  const load = async (silent = false) => {
    if (!silent) setLoading(true);
    try {
      const data = await savedService.getSavedLinks();
      setItems(data);
    } catch {
      if (!silent) showToast('Failed to load saved links', 'error');
    } finally {
      if (!silent) setLoading(false);
    }
  };

  useEffect(() => {
    load(false);
    const onFocus = () => {
      load(true);
    };
    window.addEventListener('focus', onFocus);
    const interval = window.setInterval(() => load(true), 10_000);
    return () => {
      window.removeEventListener('focus', onFocus);
      window.clearInterval(interval);
    };
  }, []);

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    if (!q) return items;
    return items.filter(
      (item) =>
        item.url.toLowerCase().includes(q) ||
        (item.custom_title || '').toLowerCase().includes(q) ||
        (item.category || '').toLowerCase().includes(q)
    );
  }, [items, search]);

  const handleRemove = async () => {
    if (!removeTarget) return;
    setRemoving(true);
    try {
      await savedService.removeSaved(removeTarget.id);
      setItems((prev) => prev.filter((item) => item.id !== removeTarget.id));
      showToast('Removed from Saved Links', 'info');
      setRemoveTarget(null);
    } catch {
      showToast('Could not remove saved link', 'error');
    } finally {
      setRemoving(false);
    }
  };

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Evidence & Bookmarks"
        title="Saved Links Vault"
        description="Preserved URL analyses, flagged evidence, and bookmarked domains synced across web and mobile."
        actions={
          <div className="flex items-center gap-2.5">
            <span className="inline-flex items-center gap-1.5 rounded-full border border-sky-200 bg-sky-50 px-3 py-1 text-xs font-bold text-sky-700 dark:border-sky-500/25 dark:bg-sky-500/10 dark:text-sky-300">
              <Bookmark className="h-3.5 w-3.5" />
              <span className="tabular-nums">{items.length}</span> Saved
            </span>
            <CyberButton variant="secondary" size="sm" onClick={() => load(false)} loading={loading}>
              <RefreshCw className="h-3.5 w-3.5" /> Refresh
            </CyberButton>
          </div>
        }
      />

      {items.length > 0 && (
        <div className="relative max-w-md">
          <Search className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Filter saved URLs, titles, or categories..."
            className="w-full rounded-xl border border-slate-200/90 bg-white py-2.5 pl-10 pr-4 text-sm text-navy-950 outline-none transition-all focus:border-sky-500 focus:ring-4 focus:ring-sky-500/10 dark:border-[#1E2E48] dark:bg-[#0D1626] dark:text-white"
          />
        </div>
      )}

      {loading ? (
        <LoadingSkeleton rows={4} />
      ) : items.length === 0 ? (
        <EmptyState
          icon={<Bookmark className="h-6 w-6" />}
          title="No Saved Links Yet"
          description="Save important safe URLs or suspicious threat evidence from scan results or incoming links."
          action={
            <CyberButton onClick={() => navigate('/scanner')}>
              Open Universal Scanner
            </CyberButton>
          }
        />
      ) : filtered.length === 0 ? (
        <EmptyState
          icon={<Search className="h-6 w-6" />}
          title="No Matching Saved Links"
          description="Try clearing or refining your search query."
          action={
            <CyberButton variant="secondary" onClick={() => setSearch('')}>
              Clear Search
            </CyberButton>
          }
        />
      ) : (
        <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
          {filtered.map((item) => {
            const threat = isThreatScan(item);
            const isHttps = item.url.toLowerCase().startsWith('https://');
            return (
              <CyberCard
                key={item.id}
                onClick={() => navigate(`/scans/${item.id}`, { state: { scan: item } })}
                className="flex flex-col justify-between gap-4 border-l-4 border-l-sky-500 transition-transform duration-150 hover:-translate-y-0.5"
              >
                <div className="space-y-3">
                  <div className="flex flex-wrap items-start justify-between gap-2">
                    <div className="flex min-w-0 flex-1 items-center gap-2.5">
                      <div
                        className={`flex h-9 w-9 shrink-0 items-center justify-center rounded-xl ${
                          threat
                            ? 'bg-rose-50 text-rose-600 dark:bg-rose-500/15 dark:text-rose-400'
                            : 'bg-emerald-50 text-emerald-600 dark:bg-emerald-500/15 dark:text-emerald-400'
                        }`}
                      >
                        {threat ? <ShieldAlert className="h-4.5 w-4.5" /> : <ShieldCheck className="h-4.5 w-4.5" />}
                      </div>
                      <div className="min-w-0 flex-1">
                        <div className="truncate text-sm font-bold text-navy-950 dark:text-white">
                          {item.custom_title || item.category || 'Bookmarked Scan'}
                        </div>
                        <div className="mt-0.5 flex items-center gap-2 text-xs text-slate-500 dark:text-slate-400">
                          <span className="inline-flex items-center gap-1">
                            {isHttps ? (
                              <Lock className="h-3 w-3 text-emerald-600 dark:text-emerald-400" />
                            ) : (
                              <Unlock className="h-3 w-3 text-amber-600 dark:text-amber-400" />
                            )}
                            {isHttps ? 'HTTPS' : 'HTTP'}
                          </span>
                          <span>&bull;</span>
                          <span className="tabular-nums">{item.timestamp}</span>
                        </div>
                      </div>
                    </div>
                    <VerdictBadge status={item.status} prediction={item.prediction} />
                  </div>

                  <div className="rounded-xl border border-slate-200/80 bg-slate-50/90 px-3 py-2 font-mono text-xs text-navy-900 dark:border-[#1E2E48] dark:bg-[#08101D] dark:text-slate-200">
                    <span className="block truncate">{item.url}</span>
                  </div>

                  <div className="flex flex-wrap items-center gap-x-4 gap-y-1 text-xs text-slate-500 dark:text-slate-400">
                    <span>
                      Engine: <strong className="font-semibold text-navy-900 dark:text-slate-200">{item.detection_method || 'Linear SVM (ONNX)'}</strong>
                    </span>
                    <span className="tabular-nums">
                      Confidence: <strong className="font-semibold text-navy-900 dark:text-slate-200">{formatConfidencePercent(item.confidence)}</strong>
                    </span>
                    {item.risk_score !== undefined && item.risk_score !== null && (
                      <span className="tabular-nums">
                        Risk Score: <strong className="font-semibold text-navy-900 dark:text-slate-200">{item.risk_score}/100</strong>
                      </span>
                    )}
                  </div>
                </div>

                <div
                  className="flex flex-wrap items-center justify-between gap-2 border-t border-slate-100 pt-3 dark:border-[#182840]"
                  onClick={(e) => e.stopPropagation()}
                >
                  <button
                    type="button"
                    onClick={() => navigate(`/scans/${item.id}`, { state: { scan: item } })}
                    className="inline-flex items-center gap-1.5 text-xs font-bold text-sky-600 hover:underline dark:text-sky-400"
                  >
                    <ExternalLink className="h-3.5 w-3.5" />
                    Inspect Forensics
                  </button>
                  <CyberButton variant="ghost" size="sm" onClick={() => setRemoveTarget(item)}>
                    <Trash2 className="h-3.5 w-3.5 text-rose-500" />
                    Remove
                  </CyberButton>
                </div>
              </CyberCard>
            );
          })}
        </div>
      )}

      <ConfirmDialog
        open={Boolean(removeTarget)}
        title="Remove Saved Link"
        message={removeTarget ? `Remove "${removeTarget.url}" from your Saved Links vault?` : ''}
        confirmLabel="Remove"
        loading={removing}
        onCancel={() => setRemoveTarget(null)}
        onConfirm={handleRemove}
      />
    </div>
  );
}
