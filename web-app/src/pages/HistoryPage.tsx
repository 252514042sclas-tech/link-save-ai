import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { ChevronRight, History, Lock, LockOpen, Search, Trash2 } from 'lucide-react';
import {
  ConfirmDialog,
  CyberButton,
  CyberCard,
  EmptyState,
  LoadingSkeleton,
  PageHeader,
  VerdictBadge,
} from '../components/ui';
import { useDebounce } from '../hooks/useDebounce';
import { scanService } from '../services/domainServices';
import { extractApiError } from '../services/apiClient';
import { useToast } from '../store/ToastContext';
import type { ScanRecord } from '../types';

const FILTERS = ['All', 'Safe', 'Suspicious', 'Malicious', 'Unable to Verify'];

export function HistoryPage() {
  const navigate = useNavigate();
  const { showToast } = useToast();

  const [filter, setFilter] = useState('All');
  const [search, setSearch] = useState('');
  const debouncedSearch = useDebounce(search, 300);

  const [scans, setScans] = useState<ScanRecord[]>([]);
  const [loading, setLoading] = useState(true);
  const [clearOpen, setClearOpen] = useState(false);
  const [clearing, setClearing] = useState(false);

  const loadHistory = async (silent = false) => {
    if (!silent) setLoading(true);
    try {
      const items = await scanService.getScans(filter, debouncedSearch);
      setScans(items);
    } catch (err) {
      if (!silent) showToast(extractApiError(err, 'Failed to load scan history.'), 'error');
    } finally {
      if (!silent) setLoading(false);
    }
  };

  useEffect(() => {
    loadHistory(false);
    const onFocus = () => loadHistory(true);
    window.addEventListener('focus', onFocus);
    const interval = window.setInterval(() => loadHistory(true), 10_000);
    return () => {
      window.removeEventListener('focus', onFocus);
      window.clearInterval(interval);
    };
  }, [filter, debouncedSearch]);

  const handleDeleteOne = async (id: string) => {
    try {
      await scanService.deleteScan(id);
      setScans((prev) => prev.filter((s) => s.id !== id));
      showToast('Scan record deleted.', 'info');
    } catch (err) {
      showToast(extractApiError(err, 'Unable to delete scan.'), 'error');
    }
  };

  const handleClearAll = async () => {
    setClearing(true);
    try {
      await scanService.clearHistory();
      setScans([]);
      setClearOpen(false);
      showToast('All scan history cleared.', 'success');
    } catch (err) {
      showToast(extractApiError(err, 'Failed to clear history.'), 'error');
    } finally {
      setClearing(false);
    }
  };

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Audit Trail"
        title="Threat Scan History"
        description="Synchronized scan records across Website and Android in MySQL"
        actions={
          scans.length > 0 && (
            <CyberButton variant="danger" size="sm" onClick={() => setClearOpen(true)}>
              <Trash2 className="h-3.5 w-3.5" />
              Clear All History
            </CyberButton>
          )
        }
      />

      <CyberCard className="space-y-4">
        <div className="flex flex-col gap-3 md:flex-row md:items-center md:justify-between">
          <div className="relative flex-1">
            <Search className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
            <input
              type="text"
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder="Search by domain or URL..."
              className="w-full rounded-xl border border-[#DCE6F2] bg-slate-50/70 py-2.5 pl-10 pr-4 text-sm text-[#0F172A] outline-none focus:border-[#0284C7] focus:bg-white dark:border-[#1E2F4C] dark:bg-[#0B1426] dark:text-white"
            />
          </div>

          <div className="flex flex-wrap gap-1.5">
            {FILTERS.map((f) => (
              <button
                key={f}
                onClick={() => setFilter(f)}
                className={`rounded-xl px-3.5 py-2 text-xs font-bold transition-all ${
                  filter === f
                    ? 'bg-[#0284C7] text-white shadow-sm'
                    : 'border border-[#DCE6F2] bg-slate-50/80 text-slate-600 hover:bg-slate-100 dark:border-[#1E2F4C] dark:bg-[#0B1426] dark:text-slate-300'
                }`}
              >
                {f}
              </button>
            ))}
          </div>
        </div>
      </CyberCard>

      {loading ? (
        <LoadingSkeleton rows={5} />
      ) : scans.length === 0 ? (
        <EmptyState
          icon={<History className="h-6 w-6" />}
          title="No Scan Records Found"
          description="Scanned URLs from the website or your Android companion app will appear here automatically."
          action={<CyberButton onClick={() => navigate('/scanner')}>Scan a URL Now</CyberButton>}
        />
      ) : (
        <>
          {/* Desktop Forensic Table */}
          <CyberCard className="hidden md:block p-0 overflow-hidden">
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="border-b border-[#DCE6F2] bg-slate-50/90 text-[11px] font-bold uppercase tracking-wider text-slate-500 dark:border-[#1E2F4C] dark:bg-[#0B1426] dark:text-slate-400">
                  <tr>
                    <th className="px-5 py-3.5">URL &amp; Domain</th>
                    <th className="px-4 py-3.5">Verdict</th>
                    <th className="px-4 py-3.5">Engine</th>
                    <th className="px-4 py-3.5">Source</th>
                    <th className="px-4 py-3.5">Timestamp</th>
                    <th className="px-5 py-3.5 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 dark:divide-[#1B2B46]">
                  {scans.map((item) => (
                    <tr
                      key={item.id}
                      className="hover:bg-slate-50/80 dark:hover:bg-[#0B1426]/80 transition-colors"
                    >
                      <td className="max-w-xs px-5 py-3.5">
                        <button
                          onClick={() => navigate(`/scans/${item.id}`, { state: { scan: item } })}
                          className="flex items-center gap-2 text-left font-bold text-[#0F172A] hover:text-[#0284C7] dark:text-white dark:hover:text-[#38BDF8]"
                        >
                          {item.isHttps ? (
                            <Lock className="h-3.5 w-3.5 shrink-0 text-emerald-500" />
                          ) : (
                            <LockOpen className="h-3.5 w-3.5 shrink-0 text-amber-500" />
                          )}
                          <span className="truncate">{item.domain}</span>
                        </button>
                        <div className="mt-0.5 truncate font-mono text-xs text-slate-500 dark:text-slate-400">
                          {item.url}
                        </div>
                      </td>
                      <td className="px-4 py-3.5">
                        <VerdictBadge status={item.status} prediction={item.prediction} />
                      </td>
                      <td className="px-4 py-3.5 text-xs text-slate-600 dark:text-slate-300">
                        {item.detection_method || 'Linear SVM (ONNX)'}
                      </td>
                      <td className="px-4 py-3.5 text-xs font-medium text-slate-500 dark:text-slate-400">
                        {item.source || 'Manual'}
                      </td>
                      <td className="px-4 py-3.5 text-xs tabular-nums text-slate-500 dark:text-slate-400">
                        {item.timestamp}
                      </td>
                      <td className="px-5 py-3.5 text-right">
                        <div className="inline-flex items-center gap-2">
                          <CyberButton
                            variant="secondary"
                            size="sm"
                            onClick={() => navigate(`/scans/${item.id}`, { state: { scan: item } })}
                          >
                            Forensics
                            <ChevronRight className="h-3.5 w-3.5" />
                          </CyberButton>
                          <button
                            onClick={() => handleDeleteOne(item.id)}
                            className="rounded-lg p-1.5 text-slate-400 hover:bg-rose-50 hover:text-rose-600 dark:hover:bg-rose-950/40"
                            title="Delete record"
                            aria-label="Delete scan"
                          >
                            <Trash2 className="h-4 w-4" />
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </CyberCard>

          {/* Mobile Responsive Card List */}
          <div className="space-y-3 md:hidden">
            {scans.map((item) => (
              <CyberCard key={item.id} className="space-y-3 p-4">
                <div className="flex items-start justify-between gap-2">
                  <div className="min-w-0 flex-1">
                    <div className="truncate font-bold text-sm text-[#0F172A] dark:text-white">{item.domain}</div>
                    <div className="mt-0.5 truncate font-mono text-xs text-[#0284C7] dark:text-[#38BDF8]">
                      {item.url}
                    </div>
                  </div>
                  <VerdictBadge status={item.status} prediction={item.prediction} />
                </div>
                <div className="flex flex-wrap items-center justify-between gap-2 border-t border-slate-100 pt-2.5 text-xs text-slate-500 dark:border-[#1B2B46]">
                  <span className="tabular-nums">
                    {item.source || 'Scanner'} &bull; {item.timestamp}
                  </span>
                  <div className="flex items-center gap-2">
                    <CyberButton
                      variant="secondary"
                      size="sm"
                      onClick={() => navigate(`/scans/${item.id}`, { state: { scan: item } })}
                    >
                      Details
                    </CyberButton>
                    <button
                      onClick={() => handleDeleteOne(item.id)}
                      className="rounded-lg p-1.5 text-rose-500 hover:bg-rose-50 dark:hover:bg-rose-950/40"
                      aria-label="Delete scan"
                    >
                      <Trash2 className="h-4 w-4" />
                    </button>
                  </div>
                </div>
              </CyberCard>
            ))}
          </div>
        </>
      )}

      <ConfirmDialog
        open={clearOpen}
        title="Clear All Scan History?"
        message="This permanently removes your scan history records from the MySQL database."
        confirmLabel="Clear History"
        loading={clearing}
        onConfirm={handleClearAll}
        onCancel={() => setClearOpen(false)}
      />
    </div>
  );
}
