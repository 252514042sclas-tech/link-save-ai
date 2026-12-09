import React, { useEffect, useMemo, useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import {
  AlertCircle,
  CheckCircle2,
  ClipboardPaste,
  Cpu,
  Globe,
  Info,
  Link2,
  Loader2,
  Lock,
  MessageSquareText,
  ScanSearch,
  Sparkles,
  X,
} from 'lucide-react';
import { CyberButton, CyberCard, PageHeader } from '../components/ui';
import { ScanResultView } from '../components/ScanResultView';
import { knowledgeService, savedService, scanService } from '../services/domainServices';
import { extractApiError } from '../services/apiClient';
import { useToast } from '../store/ToastContext';
import type { MessageScanResponse, ScanRecord } from '../types';
import { detectScannerInput } from '../utils/url';

const SOURCE_OPTIONS = ['Universal Scanner', 'WhatsApp', 'SMS', 'Telegram', 'Instagram', 'Chrome', 'Manual'];

const QUICK_EXAMPLES = [
  { label: 'Safe URL', value: 'https://github.com' },
  { label: 'Suspicious URL', value: 'http://paypal-security-verify.xyz/login' },
  {
    label: 'Multi-URL SMS',
    value:
      'Urgent alert: Your account verification expires today. Compare official docs at https://github.com or confirm login at http://paypal-security-verify.xyz/login immediately.',
  },
  {
    label: 'Message Without URL',
    value: 'Hello, your bank OTP is 482910. Please call branch support if you did not request this.',
  },
];

const SCAN_STAGES = [
  'Parsing syntax & extracting lexical features',
  'Inspecting SSL/TLS transport & redirect parameters',
  'Running Linear SVM ONNX & Threat Intelligence',
  'Synthesizing Explainable AI verdict',
];

type UnifiedResultState =
  | { type: 'url'; scan: ScanRecord }
  | { type: 'message'; originalMessage: string; response: MessageScanResponse };

export function ScannerPage() {
  const { showToast } = useToast();
  const navigate = useNavigate();
  const location = useLocation();

  const initialPrefill = (location.state as { prefill?: string } | null)?.prefill || '';
  const [rawInput, setRawInput] = useState(initialPrefill);
  const [sourceApp, setSourceApp] = useState('Universal Scanner');
  const [loading, setLoading] = useState(false);
  const [scanStageIdx, setScanStageIdx] = useState(0);
  const [savingId, setSavingId] = useState<string | null>(null);
  const [result, setResult] = useState<UnifiedResultState | null>(null);
  const [onnxOnline, setOnnxOnline] = useState<boolean | null>(null);

  useEffect(() => {
    knowledgeService
      .getIntelStatus()
      .then((res) => setOnnxOnline(Boolean(res.engines?.python_ml?.configured)))
      .catch(() => setOnnxOnline(null));
  }, []);

  useEffect(() => {
    if (!loading) {
      setScanStageIdx(0);
      return;
    }
    const timer = window.setInterval(() => {
      setScanStageIdx((prev) => (prev + 1 < SCAN_STAGES.length ? prev + 1 : prev));
    }, 650);
    return () => window.clearInterval(timer);
  }, [loading]);

  const detected = useMemo(() => detectScannerInput(rawInput), [rawInput]);

  const handlePaste = async () => {
    try {
      const text = await navigator.clipboard.readText();
      if (!text) {
        showToast('Clipboard is empty.', 'info');
        return;
      }
      setRawInput(text);
    } catch {
      showToast('Clipboard permission blocked by browser. Paste directly with Ctrl+V.', 'info');
    }
  };

  const handleScanNow = async (e: React.FormEvent) => {
    e.preventDefault();
    const trimmed = rawInput.trim();
    if (!trimmed) {
      showToast('Paste a website URL or an SMS/WhatsApp message first.', 'error');
      return;
    }

    setLoading(true);
    setResult(null);

    try {
      if (detected.kind === 'url') {
        const res = await scanService.scanUrl(trimmed, sourceApp);
        setResult({ type: 'url', scan: res });
        showToast(`Scan complete: ${res.status}`, res.status === 'Safe' ? 'success' : 'info');
      } else {
        const res = await scanService.scanMessage(trimmed, true);
        setResult({ type: 'message', originalMessage: trimmed, response: res });
        if (res.extracted_urls_count === 0) {
          showToast('No scannable URL detected in message.', 'info');
        } else {
          showToast(
            `Analyzed ${res.extracted_urls_count} extracted URL(s) via Linear SVM ONNX.`,
            res.overall_status === 'Safe' ? 'success' : 'info'
          );
        }
      }
    } catch (err) {
      showToast(extractApiError(err, 'Scan failed. Verify PHP & FastAPI services are active.'), 'error');
    } finally {
      setLoading(false);
    }
  };

  const handleToggleSave = async (target: ScanRecord) => {
    const idNum = Number(target.id);
    if (!idNum) return;
    setSavingId(target.id);
    try {
      const res = await savedService.toggleSave(idNum, target.domain, 'General');
      setResult((prev) => {
        if (!prev) return prev;
        if (prev.type === 'url' && prev.scan.id === target.id) {
          return { ...prev, scan: { ...prev.scan, isSaved: res.isSaved } };
        }
        if (prev.type === 'message') {
          return {
            ...prev,
            response: {
              ...prev.response,
              url_results: prev.response.url_results.map((u) =>
                u.id === target.id ? { ...u, isSaved: res.isSaved } : u
              ),
            },
          };
        }
        return prev;
      });
      showToast(res.isSaved ? 'Saved to Saved Links Vault.' : 'Removed from Saved Links Vault.', 'success');
    } catch (err) {
      showToast(extractApiError(err, 'Unable to update bookmark.'), 'error');
    } finally {
      setSavingId(null);
    }
  };

  const handleClear = () => {
    setRawInput('');
    setResult(null);
  };

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Unified Inspection Engine"
        title="Universal URL & Message Scanner"
        description="Inspect single URLs, .onion formats, or full SMS / WhatsApp messages with multi-URL extraction"
        actions={
          <div className="flex flex-wrap items-center gap-2">
            <span
              className={`inline-flex items-center gap-1.5 rounded-full border px-3 py-1.5 text-xs font-bold ${
                onnxOnline === false
                  ? 'border-amber-200 bg-amber-50 text-amber-700 dark:border-amber-800/60 dark:bg-amber-950/40 dark:text-amber-300'
                  : 'border-emerald-200 bg-emerald-50 text-emerald-700 dark:border-emerald-800/60 dark:bg-emerald-950/40 dark:text-emerald-300'
              }`}
            >
              <Cpu className="h-3.5 w-3.5" />
              {onnxOnline === false ? 'ONNX Engine Offline' : 'Linear SVM ONNX Online'}
            </span>
            <span className="inline-flex items-center gap-1.5 rounded-full border border-sky-200 bg-sky-50 px-3 py-1.5 text-xs font-bold text-[#0284C7] dark:border-sky-800/60 dark:bg-sky-950/40 dark:text-[#38BDF8]">
              <Sparkles className="h-3.5 w-3.5" />
              XAI Telemetry
            </span>
          </div>
        }
      />

      {/* Unified Scanner Console Card */}
      <CyberCard>
        <form onSubmit={handleScanNow} className="space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <label
              htmlFor="universal-scanner-input"
              className="text-xs font-bold uppercase tracking-wider text-slate-500 dark:text-slate-400"
            >
              Website URL or Full SMS / WhatsApp Message
            </label>

            {detected.kind === 'url' && (
              <span className="inline-flex items-center gap-1.5 rounded-full border border-sky-200 bg-sky-50 px-3 py-1 text-xs font-bold text-[#0284C7] dark:border-sky-800/60 dark:bg-sky-950/50 dark:text-[#38BDF8]">
                <Globe className="h-3.5 w-3.5" />
                Auto-Detected: Direct URL
              </span>
            )}
            {detected.kind === 'message' && detected.detectedUrls.length > 0 && (
              <span className="inline-flex items-center gap-1.5 rounded-full border border-indigo-200 bg-indigo-50 px-3 py-1 text-xs font-bold text-indigo-700 dark:border-indigo-800/60 dark:bg-indigo-950/50 dark:text-indigo-300">
                <MessageSquareText className="h-3.5 w-3.5" />
                Auto-Detected: Message ({detected.detectedUrls.length} URL{detected.detectedUrls.length > 1 ? 's' : ''} found)
              </span>
            )}
            {detected.kind === 'message' && detected.detectedUrls.length === 0 && (
              <span className="inline-flex items-center gap-1.5 rounded-full border border-amber-200 bg-amber-50 px-3 py-1 text-xs font-bold text-amber-700 dark:border-amber-800/60 dark:bg-amber-950/50 dark:text-amber-300">
                <AlertCircle className="h-3.5 w-3.5" />
                Auto-Detected: Message Text (No URL found)
              </span>
            )}
          </div>

          <textarea
            id="universal-scanner-input"
            rows={4}
            value={rawInput}
            onChange={(e) => setRawInput(e.target.value)}
            maxLength={5000}
            placeholder="Paste a website URL (e.g. https://example.com/login) OR paste an entire SMS / WhatsApp message containing links..."
            className="w-full rounded-xl border border-[#DCE6F2] bg-slate-50/70 p-4 font-sans text-sm text-[#0F172A] outline-none transition-all focus:border-[#0284C7] focus:bg-white focus:ring-2 focus:ring-sky-500/20 dark:border-[#1E2F4C] dark:bg-[#0B1426] dark:text-white dark:focus:bg-[#0E1729]"
          />

          <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
            <div className="flex flex-wrap items-center gap-2">
              <CyberButton variant="secondary" size="sm" onClick={handlePaste}>
                <ClipboardPaste className="h-4 w-4" />
                Paste
              </CyberButton>
              {rawInput && (
                <CyberButton variant="ghost" size="sm" onClick={handleClear}>
                  <X className="h-4 w-4" />
                  Clear
                </CyberButton>
              )}
              <select
                value={sourceApp}
                onChange={(e) => setSourceApp(e.target.value)}
                aria-label="Source platform"
                className="rounded-xl border border-[#DCE6F2] bg-white px-3 py-1.5 text-xs font-semibold text-[#0F172A] outline-none focus:border-[#0284C7] dark:border-[#1E2F4C] dark:bg-[#0B1426] dark:text-white"
              >
                {SOURCE_OPTIONS.map((opt) => (
                  <option key={opt} value={opt}>
                    Source: {opt}
                  </option>
                ))}
              </select>
            </div>

            <CyberButton type="submit" loading={loading} size="lg" className="sm:min-w-[180px]">
              <ScanSearch className="h-4 w-4" />
              {loading ? 'Scanning...' : 'Scan Now'}
            </CyberButton>
          </div>

          <div className="flex flex-wrap items-center justify-between gap-3 border-t border-slate-100 pt-3.5 dark:border-[#1B2B46]">
            <div className="flex flex-wrap items-center gap-2 text-xs text-slate-500 dark:text-slate-400">
              <span className="font-bold">Test samples:</span>
              {QUICK_EXAMPLES.map((sample) => (
                <button
                  type="button"
                  key={sample.label}
                  onClick={() => {
                    setRawInput(sample.value);
                    setResult(null);
                  }}
                  className="rounded-lg border border-[#DCE6F2] bg-slate-50/80 px-2.5 py-1 font-medium text-slate-700 hover:border-sky-300 hover:bg-sky-50 hover:text-[#0284C7] dark:border-[#1E2F4C] dark:bg-[#0B1426] dark:text-slate-300 dark:hover:text-[#38BDF8] transition-colors"
                >
                  {sample.label}
                </button>
              ))}
            </div>
            <div className="inline-flex items-center gap-1.5 text-[11px] font-medium text-slate-500 dark:text-slate-400">
              <Lock className="h-3.5 w-3.5 text-[#0284C7] dark:text-[#38BDF8]" />
              Message text is inspected in memory only
            </div>
          </div>
        </form>
      </CyberCard>

      {/* Multi-Stage Live Scanning Progress Indicator */}
      {loading && (
        <CyberCard className="border-sky-200 dark:border-sky-900/60">
          <div className="flex items-center gap-3 mb-4">
            <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-sky-50 text-[#0284C7] dark:bg-sky-950/60 dark:text-[#38BDF8]">
              <Loader2 className="h-5 w-5 animate-spin" />
            </div>
            <div>
              <h3 className="text-sm font-extrabold text-[#0F172A] dark:text-white">
                Running Multi-Layer Security Analysis
              </h3>
              <p className="text-xs text-slate-500 dark:text-slate-400">
                Inspecting features via Linear SVM ONNX &amp; Threat Intelligence...
              </p>
            </div>
          </div>
          <div className="grid grid-cols-1 gap-2 sm:grid-cols-2 lg:grid-cols-4">
            {SCAN_STAGES.map((stage, idx) => {
              const done = idx < scanStageIdx;
              const active = idx === scanStageIdx;
              return (
                <div
                  key={stage}
                  className={`flex items-center gap-2 rounded-xl border px-3 py-2.5 text-xs font-semibold transition-all ${
                    done
                      ? 'border-emerald-200 bg-emerald-50/70 text-emerald-700 dark:border-emerald-800/50 dark:bg-emerald-950/30 dark:text-emerald-300'
                      : active
                      ? 'border-sky-300 bg-sky-50 text-[#0284C7] dark:border-sky-700 dark:bg-sky-950/50 dark:text-[#38BDF8]'
                      : 'border-slate-200 bg-slate-50/70 text-slate-400 dark:border-[#1E2F4C] dark:bg-[#0B1426]'
                  }`}
                >
                  {done ? (
                    <CheckCircle2 className="h-3.5 w-3.5 shrink-0" />
                  ) : active ? (
                    <Loader2 className="h-3.5 w-3.5 shrink-0 animate-spin" />
                  ) : (
                    <span className="h-2 w-2 shrink-0 rounded-full bg-current opacity-40" />
                  )}
                  <span className="truncate">{stage}</span>
                </div>
              );
            })}
          </div>
        </CyberCard>
      )}

      {/* Case 1: Direct URL Result */}
      {result?.type === 'url' && (
        <div className="animate-page-enter">
          <ScanResultView
            scan={result.scan}
            saving={savingId === result.scan.id}
            onToggleSave={handleToggleSave}
            onReport={(scan) => navigate(`/reports?url=${encodeURIComponent(scan.url)}&scanId=${scan.id}`)}
          />
        </div>
      )}

      {/* Case 2: Message Result (With or Without URLs) */}
      {result?.type === 'message' && (
        <div className="space-y-5 animate-page-enter">
          <CyberCard>
            <div className="mb-3 flex flex-wrap items-center justify-between gap-2">
              <div className="flex items-center gap-2">
                <MessageSquareText className="h-4 w-4 text-[#2563EB] dark:text-[#38BDF8]" />
                <h2 className="text-sm font-extrabold uppercase tracking-wider text-[#0F172A] dark:text-white">
                  Original Message
                </h2>
              </div>
              <span className="inline-flex items-center gap-1.5 rounded-full border border-[#DCE6F2] bg-slate-50 px-3 py-1 text-xs font-bold text-slate-700 dark:border-[#1E2F4C] dark:bg-[#0B1426] dark:text-slate-300">
                <Link2 className="h-3.5 w-3.5 text-[#0284C7] dark:text-[#38BDF8]" />
                {result.response.extracted_urls_count} Extracted URL
                {result.response.extracted_urls_count === 1 ? '' : 's'}
              </span>
            </div>
            <div className="rounded-xl border border-[#E6EEF8] bg-slate-50/70 p-4 text-sm text-slate-700 whitespace-pre-wrap break-words dark:border-[#1B2B46] dark:bg-[#0B1426] dark:text-slate-200">
              {result.originalMessage}
            </div>
          </CyberCard>

          <CyberCard
            className={
              result.response.overall_status === 'Suspicious'
                ? 'border-rose-200 bg-rose-50/50 dark:border-rose-800/50 dark:bg-rose-950/20'
                : result.response.overall_status === 'Low Risk' || result.response.overall_status === 'Safe'
                ? 'border-emerald-200 bg-emerald-50/50 dark:border-emerald-800/50 dark:bg-emerald-950/20'
                : 'border-amber-200 bg-amber-50/50 dark:border-amber-800/50 dark:bg-amber-950/20'
            }
          >
            <div className="mb-2 flex flex-wrap items-center justify-between gap-2">
              <div>
                <h3 className="text-base font-extrabold text-[#0F172A] dark:text-white">
                  Overall Security Assessment: {result.response.overall_status}
                </h3>
                <p className="mt-0.5 text-xs font-semibold text-slate-600 dark:text-slate-300">
                  Layer 1 Message Risk: {result.response.message_risk_level} &bull; Layer 2 Extracted URLs:{' '}
                  {result.response.extracted_urls_count}
                </p>
              </div>
            </div>
            {result.response.assessment_reason && (
              <p className="mb-3 text-sm text-slate-700 dark:text-slate-200 leading-relaxed">
                {result.response.assessment_reason}
              </p>
            )}
            <div className="rounded-xl border border-slate-200/80 bg-white/85 p-3.5 dark:border-[#1E2F4C] dark:bg-[#0B1426]/85">
              <div className="mb-2 text-xs font-bold uppercase tracking-wider text-slate-600 dark:text-slate-300">
                Message Wording Indicators ({result.response.message_risk_level})
              </div>
              {result.response.message_warnings.length === 0 ? (
                <p className="text-xs text-slate-600 dark:text-slate-400">
                  No suspicious urgency, suspension threats, prize claims, credential requests, or payment requests detected in message text.
                </p>
              ) : (
                <ul className="space-y-1.5 text-xs text-slate-700 dark:text-slate-300">
                  {result.response.message_warnings.map((w, idx) => (
                    <li key={idx}>
                      &bull; <strong>{w.category} ({w.severity}):</strong> {w.detail} ({w.indicator})
                    </li>
                  ))}
                </ul>
              )}
            </div>
          </CyberCard>

          {result.response.extracted_urls_count === 0 ? (
            <CyberCard className="border-amber-200 bg-amber-50/70 dark:border-amber-800/50 dark:bg-amber-950/20">
              <div className="flex items-start gap-3.5">
                <div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-2xl bg-white text-amber-600 shadow-sm dark:bg-[#101B30] dark:text-amber-400">
                  <Info className="h-6 w-6" />
                </div>
                <div>
                  <span className="inline-block rounded-full bg-amber-100 px-2.5 py-0.5 text-xs font-bold text-amber-800 dark:bg-amber-900/60 dark:text-amber-300">
                    No URL Detected in Message
                  </span>
                  <h3 className="mt-2 text-base font-extrabold text-[#0F172A] dark:text-white">
                    Only Message Wording Analysis Applied
                  </h3>
                  <p className="mt-1 text-sm text-slate-700 dark:text-slate-300 leading-relaxed">
                    No HTTP/HTTPS web links were found in this text, so Linear SVM (ONNX) URL analysis was not required.
                  </p>
                </div>
              </div>
            </CyberCard>
          ) : (
            <div className="space-y-6">
              {result.response.url_results.map((item, idx) => (
                <div key={`${item.id}-${idx}`} className="space-y-2.5">
                  <div className="flex items-center justify-between px-1">
                    <span className="text-xs font-extrabold uppercase tracking-wider text-[#0284C7] dark:text-[#38BDF8]">
                      Extracted URL #{idx + 1} of {result.response.url_results.length}
                    </span>
                  </div>
                  <ScanResultView
                    scan={item}
                    saving={savingId === item.id}
                    onToggleSave={handleToggleSave}
                    onReport={(s) => navigate(`/reports?url=${encodeURIComponent(s.url)}&scanId=${s.id}`)}
                  />
                </div>
              ))}
            </div>
          )}
        </div>
      )}
    </div>
  );
}
