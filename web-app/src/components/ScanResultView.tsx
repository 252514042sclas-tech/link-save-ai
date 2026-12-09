import { useState } from 'react';
import {
  AlertTriangle,
  Bookmark,
  BookmarkCheck,
  Check,
  CheckCircle2,
  Copy,
  Cpu,
  ExternalLink,
  Flag,
  Globe,
  HelpCircle,
  Lock,
  LockOpen,
  ShieldAlert,
  ShieldCheck,
  Sparkles,
} from 'lucide-react';
import { CyberButton, CyberCard, VerdictBadge } from './ui';
import type { ScanRecord } from '../types';
import { formatConfidencePercent, getVerdictCategory, isCalibratedSvmConfidence } from '../utils/url';

export function ScanResultView({
  scan,
  onToggleSave,
  onReport,
  saving = false,
}: {
  scan: ScanRecord;
  onToggleSave?: (scan: ScanRecord) => void;
  onReport?: (scan: ScanRecord) => void;
  saving?: boolean;
}) {
  const [copied, setCopied] = useState(false);

  const category = getVerdictCategory(scan.status, scan.prediction);
  const calibrated = isCalibratedSvmConfidence(scan);
  const features = scan.features;
  const xaiReasons = (scan.xai_reasons && scan.xai_reasons.length > 0 ? scan.xai_reasons : scan.risk_indicators) ?? [];

  const riskPercent =
    scan.risk_score !== null && scan.risk_score !== undefined
      ? Math.max(0, Math.min(100, Math.round(scan.risk_score <= 1 ? scan.risk_score * 100 : scan.risk_score)))
      : null;

  const headerTheme =
    category === 'safe'
      ? 'border-emerald-200/90 bg-emerald-50/70 dark:border-emerald-800/60 dark:bg-emerald-950/25'
      : category === 'malicious'
      ? 'border-rose-300 bg-rose-50/90 dark:border-rose-800/70 dark:bg-rose-950/35'
      : category === 'suspicious'
      ? 'border-rose-200/90 bg-rose-50/70 dark:border-rose-800/60 dark:bg-rose-950/25'
      : 'border-amber-200/90 bg-amber-50/70 dark:border-amber-800/60 dark:bg-amber-950/25';

  const BannerIcon =
    category === 'safe'
      ? ShieldCheck
      : category === 'malicious'
      ? ShieldAlert
      : category === 'suspicious'
      ? AlertTriangle
      : HelpCircle;

  const bannerTitle =
    category === 'safe'
      ? 'Low-Risk Classification (Safe)'
      : category === 'malicious'
      ? 'Confirmed Malicious Evidence'
      : category === 'suspicious'
      ? 'Suspicious Patterns Detected'
      : 'Unable to Fully Verify';

  const recommendedActions =
    category === 'safe'
      ? [
          'Available evidence and Linear SVM ONNX model analysis indicate low risk.',
          'No automated scan guarantees 100% safety—confirm root domain spelling before entering credentials.',
        ]
      : category === 'malicious' || category === 'suspicious'
      ? [
          'Do NOT open this link, sign in, or download attachments from this destination.',
          'Never share passwords, OTP codes, PINs, or payment details.',
          'Use "Report Link" above to submit this threat to security verification logs.',
        ]
      : [
          'Verification could not be completed automatically (unsupported protocol, .onion format, demonstration domain, or offline threat intel).',
          'Exercise caution and do not submit credentials unless independently verified.',
        ];

  const handleCopy = async () => {
    try {
      await navigator.clipboard.writeText(scan.url);
      setCopied(true);
      window.setTimeout(() => setCopied(false), 1800);
    } catch {}
  };

  return (
    <div className="space-y-5">
      {/* Verdict Hero Banner + Risk Score Meter */}
      <div className={`rounded-2xl border p-5 sm:p-6 shadow-saas ${headerTheme}`}>
        <div className="flex flex-col gap-4 lg:flex-row lg:items-start lg:justify-between">
          <div className="flex items-start gap-4 min-w-0">
            <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-2xl border border-white/80 bg-white shadow-sm dark:border-[#1E2F4C] dark:bg-[#101B30]">
              <BannerIcon
                className={`h-6 w-6 ${
                  category === 'safe'
                    ? 'text-emerald-600 dark:text-emerald-400'
                    : category === 'unverified'
                    ? 'text-amber-600 dark:text-amber-400'
                    : 'text-rose-600 dark:text-rose-400'
                }`}
              />
            </div>

            <div className="min-w-0 flex-1">
              <div className="flex flex-wrap items-center gap-2">
                <VerdictBadge status={scan.status} prediction={scan.prediction} />
                {calibrated && (
                  <span className="rounded-full border border-slate-200 bg-white/90 px-2.5 py-0.5 text-xs font-semibold text-slate-700 dark:border-[#1E2F4C] dark:bg-[#101B30] dark:text-[#38BDF8]">
                    Linear SVM {formatConfidencePercent(scan.confidence)} confidence
                  </span>
                )}
                {riskPercent !== null && (
                  <span className="rounded-full border border-slate-200 bg-white/90 px-2.5 py-0.5 text-xs font-bold tabular-nums text-[#0F172A] dark:border-[#1E2F4C] dark:bg-[#101B30] dark:text-white">
                    Risk Score: {riskPercent}/100
                  </span>
                )}
              </div>
              <h2 className="mt-2.5 text-xl font-extrabold tracking-tight text-[#0F172A] dark:text-white">
                {bannerTitle}
              </h2>
              <div className="mt-1.5 flex items-center gap-2">
                <p className="break-all font-mono text-xs font-medium text-slate-700 dark:text-slate-300">
                  {scan.url}
                </p>
                <button
                  type="button"
                  onClick={handleCopy}
                  className="shrink-0 rounded-lg border border-slate-200/80 bg-white/80 p-1 text-slate-500 hover:text-slate-800 dark:border-[#1E2F4C] dark:bg-[#101B30] dark:text-slate-300"
                  title="Copy URL"
                  aria-label="Copy URL"
                >
                  {copied ? <Check className="h-3.5 w-3.5 text-emerald-600" /> : <Copy className="h-3.5 w-3.5" />}
                </button>
              </div>
            </div>
          </div>

          <div className="flex flex-wrap gap-2 shrink-0">
            {onToggleSave && (
              <CyberButton variant="secondary" size="sm" loading={saving} onClick={() => onToggleSave(scan)}>
                {scan.isSaved ? <BookmarkCheck className="h-4 w-4 text-[#0284C7]" /> : <Bookmark className="h-4 w-4" />}
                {scan.isSaved ? 'Saved' : 'Save Link'}
              </CyberButton>
            )}
            {onReport && (
              <CyberButton variant="danger" size="sm" onClick={() => onReport(scan)}>
                <Flag className="h-4 w-4" />
                Report Link
              </CyberButton>
            )}
          </div>
        </div>

        <p className="mt-4 text-sm text-slate-700 dark:text-slate-300 leading-relaxed">{scan.details}</p>

        {riskPercent !== null && (
          <div className="mt-4 rounded-xl border border-white/70 bg-white/70 p-3 dark:border-[#1E2F4C] dark:bg-[#101B30]/75">
            <div className="mb-1.5 flex items-center justify-between text-xs font-bold">
              <span className="text-slate-600 dark:text-slate-300">Security Risk Exposure Score</span>
              <span
                className={`tabular-nums ${
                  riskPercent >= 65
                    ? 'text-rose-600 dark:text-rose-400'
                    : riskPercent >= 35
                    ? 'text-amber-600 dark:text-amber-400'
                    : 'text-emerald-600 dark:text-emerald-400'
                }`}
              >
                {riskPercent} / 100
              </span>
            </div>
            <div className="h-2 w-full overflow-hidden rounded-full bg-slate-200/80 dark:bg-slate-800">
              <div
                style={{ width: `${Math.max(4, riskPercent)}%` }}
                className={`h-full rounded-full transition-all duration-500 ${
                  riskPercent >= 65 ? 'bg-rose-500' : riskPercent >= 35 ? 'bg-amber-500' : 'bg-emerald-500'
                }`}
              />
            </div>
          </div>
        )}
      </div>

      {/* Telemetry + Domain/SSL/Redirect Grid */}
      <div className="grid grid-cols-1 gap-5 lg:grid-cols-2">
        <CyberCard>
          <div className="mb-4 flex items-center justify-between">
            <div className="flex items-center gap-2">
              <Cpu className="h-4 w-4 text-[#0284C7] dark:text-[#38BDF8]" />
              <h3 className="text-sm font-extrabold uppercase tracking-wider text-[#0F172A] dark:text-white">
                AI Model &amp; Threat Intelligence
              </h3>
            </div>
          </div>
          <dl className="divide-y divide-slate-100 dark:divide-[#1B2B46] text-sm">
            <div className="flex items-center justify-between gap-4 py-2.5">
              <dt className="text-slate-500 dark:text-slate-400">Final Classification</dt>
              <dd>
                <VerdictBadge status={scan.status} prediction={scan.prediction} />
              </dd>
            </div>
            {scan.ml_prediction_label && (
              <div className="flex justify-between gap-4 py-2.5">
                <dt className="text-slate-500 dark:text-slate-400">URL ML Model Prediction</dt>
                <dd className="text-right font-semibold text-[#0F172A] dark:text-slate-200">
                  {scan.ml_prediction_label}
                </dd>
              </div>
            )}
            {scan.verification_status && (
              <div className="flex justify-between gap-4 py-2.5">
                <dt className="text-slate-500 dark:text-slate-400">Threat Intel Verification</dt>
                <dd className="text-right font-semibold text-[#0F172A] dark:text-slate-200">
                  {scan.verification_status}
                </dd>
              </div>
            )}
            <div className="flex justify-between gap-4 py-2.5">
              <dt className="text-slate-500 dark:text-slate-400">Detection Engine</dt>
              <dd className="text-right font-medium text-[#0F172A] dark:text-slate-200">
                {scan.detection_method || 'Linear SVM (ONNX)'}
              </dd>
            </div>
            <div className="flex justify-between gap-4 py-2.5">
              <dt className="text-slate-500 dark:text-slate-400">Model Confidence</dt>
              <dd className="font-semibold tabular-nums text-[#0F172A] dark:text-slate-200">
                {calibrated ? formatConfidencePercent(scan.confidence) : 'Unverified / Heuristic'}
              </dd>
            </div>
            <div className="flex justify-between gap-4 py-2.5">
              <dt className="text-slate-500 dark:text-slate-400">Ingestion Source</dt>
              <dd className="font-medium text-[#0F172A] dark:text-slate-200">
                {scan.source || 'Universal Scanner'}
              </dd>
            </div>
            <div className="flex justify-between gap-4 py-2.5">
              <dt className="text-slate-500 dark:text-slate-400">Scan Timestamp</dt>
              <dd className="tabular-nums text-slate-600 dark:text-slate-300">{scan.timestamp}</dd>
            </div>
          </dl>
        </CyberCard>

        <CyberCard>
          <div className="mb-4 flex items-center gap-2">
            <Globe className="h-4 w-4 text-[#2563EB] dark:text-[#38BDF8]" />
            <h3 className="text-sm font-extrabold uppercase tracking-wider text-[#0F172A] dark:text-white">
              Domain, SSL/TLS &amp; Redirect Analysis
            </h3>
          </div>
          <dl className="divide-y divide-slate-100 dark:divide-[#1B2B46] text-sm">
            <div className="flex justify-between gap-4 py-2.5">
              <dt className="text-slate-500 dark:text-slate-400">Domain Host</dt>
              <dd className="font-mono text-xs font-semibold text-[#0F172A] dark:text-slate-200">{scan.domain}</dd>
            </div>
            <div className="flex justify-between gap-4 py-2.5">
              <dt className="text-slate-500 dark:text-slate-400">SSL/TLS Transport</dt>
              <dd className="inline-flex items-center gap-1.5 font-semibold">
                {scan.isHttps ? (
                  <span className="inline-flex items-center gap-1 text-emerald-600 dark:text-emerald-400">
                    <Lock className="h-3.5 w-3.5" /> HTTPS Encrypted
                  </span>
                ) : (
                  <span className="inline-flex items-center gap-1 text-amber-600 dark:text-amber-400">
                    <LockOpen className="h-3.5 w-3.5" /> HTTP Unencrypted
                  </span>
                )}
              </dd>
            </div>
            <div className="flex justify-between gap-4 py-2.5">
              <dt className="text-slate-500 dark:text-slate-400">Redirect Analysis</dt>
              <dd className="max-w-[260px] truncate text-right font-medium">
                {features?.has_redirect_param ? (
                  <span
                    className="inline-flex items-center gap-1 text-amber-600 dark:text-amber-400"
                    title={features.redirect_target || 'Embedded redirect target'}
                  >
                    <ExternalLink className="h-3.5 w-3.5 shrink-0" />
                    {features.redirect_target ? `Target: ${features.redirect_target}` : 'Redirect Param Detected'}
                  </span>
                ) : features?.tiny_url ? (
                  <span className="text-amber-600 dark:text-amber-400">URL Shortener Domain</span>
                ) : (
                  <span className="text-slate-600 dark:text-slate-300">No redirect parameters found</span>
                )}
              </dd>
            </div>
            <div className="flex justify-between gap-4 py-2.5">
              <dt className="text-slate-500 dark:text-slate-400">URL / Domain Length</dt>
              <dd className="font-medium tabular-nums text-[#0F172A] dark:text-slate-200">
                {features?.url_length ?? scan.url.length} / {features?.domain_length ?? scan.domain.length} chars
              </dd>
            </div>
            <div className="flex justify-between gap-4 py-2.5">
              <dt className="text-slate-500 dark:text-slate-400">Subdomains / Dots</dt>
              <dd className="font-medium tabular-nums text-[#0F172A] dark:text-slate-200">
                {features?.subdomain_count ?? 0} sub / {features?.dot_count ?? 0} dots
              </dd>
            </div>
            <div className="flex justify-between gap-4 py-2.5">
              <dt className="text-slate-500 dark:text-slate-400">Hyphens / Special Chars</dt>
              <dd className="font-medium tabular-nums text-[#0F172A] dark:text-slate-200">
                {features?.hyphen_count ?? 0} / {features?.special_char_count ?? 0}
              </dd>
            </div>
            <div className="flex justify-between gap-4 py-2.5">
              <dt className="text-slate-500 dark:text-slate-400">Host Structure &amp; TLD</dt>
              <dd className="font-mono text-xs font-semibold text-[#0F172A] dark:text-slate-200">
                {features?.has_ip ? 'Raw IP' : 'Domain'} {features?.tld ? `• .${features.tld}` : ''}
              </dd>
            </div>
          </dl>
        </CyberCard>
      </div>

      {/* Explainable AI & Security Recommendations */}
      <div className="grid grid-cols-1 gap-5 lg:grid-cols-2">
        <CyberCard>
          <div className="mb-3.5 flex items-center gap-2">
            <Sparkles className="h-4 w-4 text-[#0284C7] dark:text-[#38BDF8]" />
            <h3 className="text-sm font-extrabold uppercase tracking-wider text-[#0F172A] dark:text-white">
              Explainable AI (XAI) Findings
            </h3>
          </div>
          {xaiReasons.length > 0 ? (
            <ul className="space-y-2">
              {xaiReasons.map((reason, idx) => (
                <li
                  key={idx}
                  className="flex items-start gap-2.5 rounded-xl border border-[#E6EEF8] bg-slate-50/70 px-3.5 py-2.5 text-sm text-slate-700 dark:border-[#1B2B46] dark:bg-[#0B1426] dark:text-slate-200"
                >
                  <span
                    className={`mt-1.5 h-2 w-2 shrink-0 rounded-full ${
                      category === 'safe'
                        ? 'bg-emerald-500'
                        : category === 'unverified'
                        ? 'bg-amber-500'
                        : 'bg-rose-500'
                    }`}
                  />
                  <span>{reason}</span>
                </li>
              ))}
            </ul>
          ) : (
            <p className="text-sm text-slate-500 dark:text-slate-400">
              No additional anomaly indicators were flagged for this URL.
            </p>
          )}
        </CyberCard>

        <CyberCard>
          <div className="mb-3.5 flex items-center gap-2">
            <CheckCircle2 className="h-4 w-4 text-emerald-600 dark:text-emerald-400" />
            <h3 className="text-sm font-extrabold uppercase tracking-wider text-[#0F172A] dark:text-white">
              Security Recommendations
            </h3>
          </div>
          <ul className="space-y-2.5">
            {recommendedActions.map((act, i) => (
              <li
                key={i}
                className="flex items-start gap-2.5 rounded-xl border border-[#E6EEF8] bg-slate-50/70 px-3.5 py-2.5 text-sm text-slate-700 dark:border-[#1B2B46] dark:bg-[#0B1426] dark:text-slate-200 leading-relaxed"
              >
                <span className="mt-0.5 flex h-5 w-5 shrink-0 items-center justify-center rounded-full bg-sky-100 text-[11px] font-bold text-[#0284C7] dark:bg-sky-950/60 dark:text-[#38BDF8]">
                  {i + 1}
                </span>
                <span>{act}</span>
              </li>
            ))}
          </ul>
        </CyberCard>
      </div>
    </div>
  );
}
