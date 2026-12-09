import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  AlertTriangle,
  Bookmark,
  BookmarkCheck,
  CheckCircle2,
  ChevronDown,
  ChevronUp,
  Clock,
  Cpu,
  ExternalLink,
  Inbox,
  Lock,
  LockOpen,
  RefreshCw,
  ScanSearch,
  Search,
  Shield,
  ShieldAlert,
  ShieldCheck,
  Smartphone,
  Sparkles,
  Trash2,
} from 'lucide-react';
import {
  ConfirmDialog,
  CyberButton,
  CyberCard,
  EmptyState,
  LoadingSkeleton,
  PageHeader,
  VerdictBadge,
} from '../components/ui';
import { extractApiError } from '../services/apiClient';
import { incomingLinksService } from '../services/domainServices';
import { useToast } from '../store/ToastContext';
import type { IncomingLinkItem } from '../types';
import { formatConfidencePercent, getVerdictCategory } from '../utils/url';

const FILTERS = ['All', 'Pending', 'Safe', 'Suspicious', 'Unable to Verify'] as const;

export function IncomingLinksPage() {
  const { showToast } = useToast();

  const [items, setItems] = useState<IncomingLinkItem[]>([]);
  const [pendingCount, setPendingCount] = useState(0);
  const [statusFilter, setStatusFilter] = useState<(typeof FILTERS)[number]>('All');
  const [searchQuery, setSearchQuery] = useState('');
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [scanningId, setScanningId] = useState<number | null>(null);
  const [savingId, setSavingId] = useState<number | null>(null);
  const [deletingId, setDeletingId] = useState<number | null>(null);
  const [clearOpen, setClearOpen] = useState(false);
  const [clearing, setClearing] = useState(false);
  const [expandedIds, setExpandedIds] = useState<Record<number, boolean>>({});

  const fetchIncoming = useCallback(
    async (silent = false) => {
      if (!silent) setLoading(true);
      else setRefreshing(true);

      try {
        const res = await incomingLinksService.getAll(statusFilter, searchQuery, 150);
        setItems(res.items || []);
        setPendingCount(res.pending_count ?? 0);
      } catch (err) {
        if (!silent) {
          showToast(extractApiError(err, 'Failed to load incoming notification links.'), 'error');
        }
      } finally {
        setLoading(false);
        setRefreshing(false);
      }
    },
    [statusFilter, searchQuery, showToast]
  );

  useEffect(() => {
    fetchIncoming(false);
  }, [fetchIncoming]);

  useEffect(() => {
    const timer = window.setInterval(() => {
      fetchIncoming(true);
    }, 5000);
    return () => window.clearInterval(timer);
  }, [fetchIncoming]);

  const handleScan = async (item: IncomingLinkItem) => {
    setScanningId(item.id);
    try {
      const res = await incomingLinksService.scan(item.id);
      setItems((prev) => prev.map((row) => (row.id === item.id ? res.item : row)));
      setExpandedIds((prev) => ({ ...prev, [item.id]: true }));
      const newStatus = res.item.status;
      if (newStatus === 'Pending') {
        await fetchIncoming(true);
      } else {
        setPendingCount((c) => (item.status === 'Pending' ? Math.max(0, c - 1) : c));
      }
      showToast(
        `Scan complete: ${res.item.status}`,
        newStatus === 'Safe' ? 'success' : newStatus === 'Unable to Verify' ? 'info' : 'error'
      );
    } catch (err) {
      showToast(extractApiError(err, 'Failed to run Linear SVM ONNX scan.'), 'error');
    } finally {
      setScanningId(null);
    }
  };

  const handleSave = async (item: IncomingLinkItem) => {
    setSavingId(item.id);
    try {
      const res = await incomingLinksService.toggleSave(item.id);
      if (res.item) {
        setItems((prev) => prev.map((row) => (row.id === item.id ? res.item! : row)));
        if (item.status === 'Pending' && res.item.status !== 'Pending') {
          setPendingCount((c) => Math.max(0, c - 1));
        }
      } else {
        setItems((prev) =>
          prev.map((row) => (row.id === item.id ? { ...row, isSaved: res.isSaved } : row))
        );
      }
      showToast(
        res.isSaved ? 'Saved link to Saved Links.' : 'Removed link from Saved Links.',
        res.isSaved ? 'success' : 'info'
      );
    } catch (err) {
      showToast(extractApiError(err, 'Failed to save link.'), 'error');
    } finally {
      setSavingId(null);
    }
  };

  const handleDelete = async (item: IncomingLinkItem) => {
    setDeletingId(item.id);
    try {
      await incomingLinksService.deleteItem(item.id);
      setItems((prev) => prev.filter((row) => row.id !== item.id));
      if (item.status === 'Pending') {
        setPendingCount((c) => Math.max(0, c - 1));
      }
      showToast('Incoming link removed.', 'info');
    } catch (err) {
      showToast(extractApiError(err, 'Failed to delete incoming link.'), 'error');
    } finally {
      setDeletingId(null);
    }
  };

  const handleClearAll = async () => {
    setClearing(true);
    try {
      await incomingLinksService.clearAll();
      setItems([]);
      setPendingCount(0);
      setClearOpen(false);
      showToast('All incoming links cleared.', 'info');
    } catch (err) {
      showToast(extractApiError(err, 'Failed to clear incoming links.'), 'error');
    } finally {
      setClearing(false);
    }
  };

  const toggleExpand = (id: number) => {
    setExpandedIds((prev) => ({ ...prev, [id]: !prev[id] }));
  };

  const safeCount = items.filter((i) => getVerdictCategory(i.status, i.prediction ?? undefined) === 'safe').length;
  const threatCount = items.filter((i) => {
    const cat = getVerdictCategory(i.status, i.prediction ?? undefined);
    return cat === 'suspicious' || cat === 'malicious';
  }).length;

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Notification Interception Queue"
        title="Incoming Links"
        description="HTTP/HTTPS URLs detected from Android app notifications — inspect and verify safely on demand"
        actions={
          <>
            <span className="inline-flex items-center gap-1.5 rounded-full border border-emerald-200 bg-emerald-50 px-3 py-1.5 text-xs font-semibold text-emerald-700 dark:border-emerald-800/50 dark:bg-emerald-950/40 dark:text-emerald-300">
              <span className="h-2 w-2 rounded-full bg-emerald-500 animate-pulse" />
              Live Sync (5s)
            </span>
            <CyberButton variant="secondary" size="sm" loading={refreshing} onClick={() => fetchIncoming(true)}>
              <RefreshCw className="h-3.5 w-3.5" />
              Refresh
            </CyberButton>
            {items.length > 0 && (
              <CyberButton variant="danger" size="sm" onClick={() => setClearOpen(true)}>
                <Trash2 className="h-3.5 w-3.5" />
                Clear All
              </CyberButton>
            )}
          </>
        }
      />

      {/* Privacy Shield & Queue Summary */}
      <CyberCard className="border-sky-200/80 bg-gradient-to-r from-sky-50/60 via-white to-slate-50/80 dark:border-[#1E2F4C] dark:from-[#0E1A30] dark:via-[#101B30] dark:to-[#13223E]">
        <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
          <div className="flex items-start gap-3">
            <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl border border-sky-200 bg-white text-[#0284C7] shadow-xs dark:border-sky-800/60 dark:bg-[#0B1426] dark:text-[#38BDF8]">
              <Smartphone className="h-5 w-5" />
            </div>
            <div>
              <div className="text-sm font-bold text-[#0F172A] dark:text-white">
                Android Notification Listener Privacy Shield
              </div>
              <p className="mt-0.5 text-xs text-slate-600 dark:text-slate-300 leading-relaxed max-w-2xl">
                Only HTTP/HTTPS URLs, source application names, and timestamps are captured. Private chat bodies are never collected, and received links are never opened automatically.
              </p>
            </div>
          </div>

          <div className="flex shrink-0 items-center gap-2.5 text-xs tabular-nums">
            <div className="rounded-xl border border-[#DCE6F2] bg-white px-3.5 py-2 text-center dark:border-[#1E2F4C] dark:bg-[#0B1426]">
              <div className="text-base font-extrabold text-amber-600 dark:text-amber-400">{pendingCount}</div>
              <div className="text-[10.5px] font-semibold text-slate-500">Pending</div>
            </div>
            <div className="rounded-xl border border-[#DCE6F2] bg-white px-3.5 py-2 text-center dark:border-[#1E2F4C] dark:bg-[#0B1426]">
              <div className="text-base font-extrabold text-emerald-600 dark:text-emerald-400">{safeCount}</div>
              <div className="text-[10.5px] font-semibold text-slate-500">Safe</div>
            </div>
            <div className="rounded-xl border border-[#DCE6F2] bg-white px-3.5 py-2 text-center dark:border-[#1E2F4C] dark:bg-[#0B1426]">
              <div className="text-base font-extrabold text-rose-600 dark:text-rose-400">{threatCount}</div>
              <div className="text-[10.5px] font-semibold text-slate-500">Flagged</div>
            </div>
          </div>
        </div>
      </CyberCard>

      {/* Filter Pills & Search */}
      <div className="flex flex-col gap-3 md:flex-row md:items-center md:justify-between">
        <div className="flex flex-wrap gap-2">
          {FILTERS.map((filter) => {
            const active = statusFilter === filter;
            return (
              <button
                key={filter}
                type="button"
                onClick={() => setStatusFilter(filter)}
                className={`rounded-xl px-3.5 py-2 text-xs font-bold transition-all ${
                  active
                    ? 'bg-[#0284C7] text-white shadow-sm'
                    : 'border border-[#DCE6F2] bg-white text-slate-600 hover:bg-slate-50 dark:border-[#1E2F4C] dark:bg-[#101B30] dark:text-slate-300 dark:hover:bg-[#162440]'
                }`}
              >
                {filter}
                {filter === 'Pending' && pendingCount > 0 ? ` (${pendingCount})` : ''}
              </button>
            );
          })}
        </div>

        <div className="relative w-full md:w-72">
          <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
          <input
            type="text"
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            placeholder="Filter by URL, domain, or app..."
            className="w-full rounded-xl border border-[#DCE6F2] bg-white py-2 pl-9 pr-3 text-sm text-[#0F172A] outline-none focus:border-[#0284C7] dark:border-[#1E2F4C] dark:bg-[#101B30] dark:text-white"
          />
        </div>
      </div>

      {/* Queue List */}
      {loading ? (
        <LoadingSkeleton rows={4} />
      ) : items.length === 0 ? (
        <EmptyState
          icon={<Inbox className="h-6 w-6" />}
          title={statusFilter === 'All' ? 'No Incoming Links Yet' : `No ${statusFilter} Incoming Links`}
          description="Enable Notification Access in the LinkSafe AI Android companion app to receive HTTP/HTTPS links from WhatsApp, Instagram, Telegram, Facebook, or Chrome for safe manual inspection."
          action={
            <Link to="/scanner">
              <CyberButton>
                <ScanSearch className="h-4 w-4" />
                Open Universal Scanner
              </CyberButton>
            </Link>
          }
        />
      ) : (
        <div className="space-y-4">
          {items.map((item) => {
            const isPending = item.status === 'Pending';
            const cat = getVerdictCategory(item.status, item.prediction ?? undefined);
            const isExpanded = Boolean(expandedIds[item.id]);
            const hasConfidence =
              Boolean(item.confidence_calibrated) &&
              typeof item.confidence === 'number' &&
              item.confidence > 0;
            const reasons = item.xai_reasons ?? [];

            return (
              <CyberCard key={item.id} className="space-y-4">
                <div className="flex flex-col gap-3 lg:flex-row lg:items-start lg:justify-between">
                  <div className="min-w-0 flex-1 space-y-2.5">
                    <div className="flex flex-wrap items-center gap-2">
                      {isPending ? (
                        <span className="inline-flex items-center gap-1.5 rounded-full border border-sky-200 bg-sky-50 px-2.5 py-0.5 text-xs font-bold text-[#0284C7] dark:border-sky-800/60 dark:bg-sky-950/60 dark:text-[#38BDF8]">
                          <Clock className="h-3.5 w-3.5" />
                          Pending
                        </span>
                      ) : (
                        <VerdictBadge status={item.status} prediction={item.prediction ?? undefined} />
                      )}

                      <span className="inline-flex items-center gap-1.5 rounded-full border border-[#DCE6F2] bg-slate-50 px-2.5 py-0.5 text-xs font-semibold text-slate-700 dark:border-[#1E2F4C] dark:bg-[#0B1426] dark:text-slate-200">
                        <Smartphone className="h-3 w-3 text-[#0284C7] dark:text-[#38BDF8]" />
                        {item.source_app}
                      </span>

                      <span
                        className={`inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-[11px] font-semibold ${
                          item.isHttps
                            ? 'bg-emerald-50 text-emerald-700 dark:bg-emerald-950/50 dark:text-emerald-300'
                            : 'bg-rose-50 text-rose-700 dark:bg-rose-950/50 dark:text-rose-300'
                        }`}
                      >
                        {item.isHttps ? <Lock className="h-3 w-3" /> : <LockOpen className="h-3 w-3" />}
                        {item.isHttps ? 'HTTPS' : 'HTTP'}
                      </span>

                      {hasConfidence && (
                        <span className="inline-flex items-center gap-1 rounded-full border border-indigo-200 bg-indigo-50 px-2.5 py-0.5 text-xs font-bold text-indigo-700 dark:border-indigo-800/60 dark:bg-indigo-950/60 dark:text-indigo-300">
                          <Sparkles className="h-3 w-3" />
                          Linear SVM {formatConfidencePercent(item.confidence)} confidence
                        </span>
                      )}
                    </div>

                    <div className="rounded-xl border border-[#DCE6F2] bg-slate-50/90 px-3.5 py-2.5 dark:border-[#1E2F4C] dark:bg-[#0B1426]">
                      <div className="text-[10px] font-bold uppercase tracking-wider text-slate-400">
                        Received URL (Protected Preview — Not Opened)
                      </div>
                      <code className="mt-1 block break-all font-mono text-xs sm:text-sm font-semibold text-[#0F172A] dark:text-slate-100 select-all">
                        {item.url}
                      </code>
                    </div>

                    <div className="flex flex-wrap items-center gap-x-4 gap-y-1 text-xs text-slate-500 dark:text-slate-400">
                      <span>
                        Domain: <strong className="text-slate-700 dark:text-slate-200">{item.domain}</strong>
                      </span>
                      <span>
                        Received: <strong className="tabular-nums text-slate-700 dark:text-slate-200">{item.received_at}</strong>
                      </span>
                      {item.scanned_at && (
                        <span>
                          Scanned: <strong className="tabular-nums text-slate-700 dark:text-slate-200">{item.scanned_at}</strong>
                        </span>
                      )}
                    </div>
                  </div>

                  <div className="flex shrink-0 flex-wrap items-center gap-2">
                    <CyberButton size="sm" loading={scanningId === item.id} onClick={() => handleScan(item)}>
                      <ScanSearch className="h-3.5 w-3.5" />
                      {isPending ? 'Scan' : 'Re-Scan'}
                    </CyberButton>

                    <CyberButton
                      variant="secondary"
                      size="sm"
                      loading={savingId === item.id}
                      onClick={() => handleSave(item)}
                    >
                      {item.isSaved ? (
                        <>
                          <BookmarkCheck className="h-3.5 w-3.5 text-emerald-600 dark:text-emerald-400" />
                          Saved
                        </>
                      ) : (
                        <>
                          <Bookmark className="h-3.5 w-3.5 text-[#0284C7] dark:text-[#38BDF8]" />
                          Save
                        </>
                      )}
                    </CyberButton>

                    <CyberButton
                      variant="ghost"
                      size="sm"
                      loading={deletingId === item.id}
                      onClick={() => handleDelete(item)}
                      className="text-rose-600 hover:bg-rose-50 dark:text-rose-400 dark:hover:bg-rose-950/40"
                    >
                      <Trash2 className="h-3.5 w-3.5" />
                      Delete
                    </CyberButton>
                  </div>
                </div>

                {!isPending && (
                  <div className="rounded-xl border border-[#DCE6F2] bg-slate-50/70 p-3.5 dark:border-[#1E2F4C] dark:bg-[#0B1426]/80">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <div className="flex items-center gap-2 text-xs font-bold text-[#0F172A] dark:text-white">
                        {cat === 'safe' ? (
                          <ShieldCheck className="h-4 w-4 text-emerald-600 dark:text-emerald-400" />
                        ) : cat === 'malicious' ? (
                          <ShieldAlert className="h-4 w-4 text-rose-600" />
                        ) : (
                          <AlertTriangle className="h-4 w-4 text-amber-500" />
                        )}
                        <span>
                          {cat === 'safe'
                            ? 'Why LinkSafe AI Classified This as Safe'
                            : 'Why LinkSafe AI Flagged This Link'}
                        </span>
                      </div>

                      <div className="flex items-center gap-2">
                        {item.scan_id && (
                          <Link
                            to={`/scans/${item.scan_id}`}
                            className="inline-flex items-center gap-1 text-xs font-semibold text-[#0284C7] hover:underline dark:text-[#38BDF8]"
                          >
                            Full Forensics
                            <ExternalLink className="h-3 w-3" />
                          </Link>
                        )}
                        <button
                          type="button"
                          onClick={() => toggleExpand(item.id)}
                          className="inline-flex items-center gap-1 rounded-lg px-2 py-1 text-xs font-semibold text-slate-600 hover:bg-slate-200/70 dark:text-slate-300 dark:hover:bg-[#162440]"
                        >
                          {isExpanded ? 'Hide Checks' : 'View Reasons & Features'}
                          {isExpanded ? <ChevronUp className="h-3.5 w-3.5" /> : <ChevronDown className="h-3.5 w-3.5" />}
                        </button>
                      </div>
                    </div>

                    {item.explanation && (
                      <p className="mt-1.5 text-xs text-slate-600 dark:text-slate-300 leading-relaxed">
                        {item.explanation}
                      </p>
                    )}

                    {(isExpanded || reasons.length > 0) && (
                      <div className="mt-3 space-y-2 border-t border-[#DCE6F2] pt-3 dark:border-[#1E2F4C]">
                        {reasons.map((reason, idx) => (
                          <div key={idx} className="flex items-start gap-2 text-xs text-slate-700 dark:text-slate-200">
                            {cat === 'safe' ? (
                              <CheckCircle2 className="mt-0.5 h-3.5 w-3.5 shrink-0 text-emerald-600 dark:text-emerald-400" />
                            ) : (
                              <Shield className="mt-0.5 h-3.5 w-3.5 shrink-0 text-rose-500" />
                            )}
                            <span>{reason}</span>
                          </div>
                        ))}

                        {isExpanded && item.features && (
                          <div className="mt-2 grid grid-cols-2 gap-2 pt-2 text-[11px] sm:grid-cols-4">
                            <div className="rounded-lg border border-slate-100 bg-white px-2.5 py-1.5 dark:border-[#1E2F4C] dark:bg-[#101B30]">
                              <span className="text-slate-400">Engine</span>
                              <div className="font-bold text-slate-700 dark:text-slate-200 truncate">
                                <Cpu className="mr-1 inline h-3 w-3 text-[#0284C7]" />
                                {item.detection_method || 'Linear SVM (ONNX)'}
                              </div>
                            </div>
                            <div className="rounded-lg border border-slate-100 bg-white px-2.5 py-1.5 dark:border-[#1E2F4C] dark:bg-[#101B30]">
                              <span className="text-slate-400">URL Length</span>
                              <div className="font-bold tabular-nums text-slate-700 dark:text-slate-200">
                                {item.features.url_length ?? item.url.length} chars
                              </div>
                            </div>
                            <div className="rounded-lg border border-slate-100 bg-white px-2.5 py-1.5 dark:border-[#1E2F4C] dark:bg-[#101B30]">
                              <span className="text-slate-400">Subdomains</span>
                              <div className="font-bold tabular-nums text-slate-700 dark:text-slate-200">
                                {item.features.subdomain_count ?? 0}
                              </div>
                            </div>
                            <div className="rounded-lg border border-slate-100 bg-white px-2.5 py-1.5 dark:border-[#1E2F4C] dark:bg-[#101B30]">
                              <span className="text-slate-400">Keywords</span>
                              <div className="font-bold tabular-nums text-slate-700 dark:text-slate-200">
                                {item.features.keyword_count ?? 0} matched
                              </div>
                            </div>
                          </div>
                        )}
                      </div>
                    )}
                  </div>
                )}
              </CyberCard>
            );
          })}
        </div>
      )}

      <ConfirmDialog
        open={clearOpen}
        title="Clear All Incoming Links?"
        message="This permanently removes all captured notification URLs from your Incoming Links queue."
        confirmLabel="Clear Queue"
        loading={clearing}
        onConfirm={handleClearAll}
        onCancel={() => setClearOpen(false)}
      />
    </div>
  );
}
