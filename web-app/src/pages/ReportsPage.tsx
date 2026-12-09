import React, { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import {
  CheckCircle2,
  Clock,
  Flag,
  Globe,
  Send,
  ShieldAlert,
  ShieldCheck,
} from 'lucide-react';
import { CyberButton, CyberCard, EmptyState, LoadingSkeleton, PageHeader, StatTile } from '../components/ui';
import { reportsService } from '../services/domainServices';
import { extractApiError } from '../services/apiClient';
import { useToast } from '../store/ToastContext';
import type { SecurityReportItem } from '../types';

const REPORT_CATEGORIES = [
  { value: 'Phishing', hint: 'Fake login or credential theft' },
  { value: 'Lookalike Domain', hint: 'Typosquatting or brand impersonation' },
  { value: 'Malware', hint: 'Malicious download or exploit payload' },
  { value: 'Scam / Fraud', hint: 'Financial, prize, or OTP scam' },
  { value: 'Unwanted Redirect', hint: 'Deceptive cloaked redirects' },
];

function getTimelineStage(status: string): number {
  const s = status.toLowerCase();
  if (s === 'confirmed' || s === 'rejected' || s === 'resolved') return 3;
  if (s.includes('review')) return 2;
  return 1;
}

function getStatusBadgeClass(status: string): string {
  const s = status.toLowerCase();
  if (s === 'confirmed') {
    return 'border-emerald-200 bg-emerald-50 text-emerald-700 dark:border-emerald-800/60 dark:bg-emerald-950/50 dark:text-emerald-300';
  }
  if (s === 'rejected') {
    return 'border-rose-200 bg-rose-50 text-rose-700 dark:border-rose-800/60 dark:bg-rose-950/50 dark:text-rose-300';
  }
  if (s.includes('review')) {
    return 'border-amber-200 bg-amber-50 text-amber-700 dark:border-amber-800/60 dark:bg-amber-950/50 dark:text-amber-300';
  }
  return 'border-sky-200 bg-sky-50 text-[#0284C7] dark:border-sky-800/60 dark:bg-sky-950/50 dark:text-[#38BDF8]';
}

export function ReportsPage() {
  const [searchParams] = useSearchParams();
  const { showToast } = useToast();

  const [url, setUrl] = useState(searchParams.get('url') || '');
  const scanIdParam = searchParams.get('scanId');
  const [reportType, setReportType] = useState('Phishing');
  const [description, setDescription] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const [reports, setReports] = useState<SecurityReportItem[]>([]);
  const [loading, setLoading] = useState(true);

  const loadReports = async (silent = false) => {
    try {
      const list = await reportsService.getMyReports();
      setReports(list);
    } catch (err) {
      if (!silent) showToast(extractApiError(err, 'Failed to load submitted reports.'), 'error');
    } finally {
      if (!silent) setLoading(false);
    }
  };

  useEffect(() => {
    loadReports(false);
    const onFocus = () => loadReports(true);
    window.addEventListener('focus', onFocus);
    const interval = window.setInterval(() => loadReports(true), 15_000);
    return () => {
      window.removeEventListener('focus', onFocus);
      window.clearInterval(interval);
    };
  }, []);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    const trimmedUrl = url.trim();
    if (!trimmedUrl) {
      showToast('Please enter a suspicious HTTP/HTTPS URL.', 'error');
      return;
    }
    setSubmitting(true);
    try {
      await reportsService.submitReport({
        url: trimmedUrl,
        report_type: reportType,
        description: description.trim(),
        scan_id: scanIdParam ? Number(scanIdParam) : null,
      });
      showToast('Threat report submitted and queued for verification!', 'success');
      setUrl('');
      setDescription('');
      await loadReports();
    } catch (err) {
      showToast(extractApiError(err, 'Unable to submit report.'), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  const confirmedCount = reports.filter((r) => r.status.toLowerCase() === 'confirmed').length;
  const activeReviewCount = reports.filter(
    (r) => r.status.toLowerCase() === 'submitted' || r.status.toLowerCase() === 'under review'
  ).length;

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Community Threat Reporting"
        title="Report Suspicious Link"
        description="Submit phishing, malware, or fraudulent domains directly to security review and track verification timelines"
      />

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
        <StatTile
          label="Total Reports"
          value={reports.length}
          subtext="Synced with MySQL security_reports"
          icon={<Flag className="h-5 w-5" />}
          tone="blue"
        />
        <StatTile
          label="In Review Queue"
          value={activeReviewCount}
          subtext="Submitted / Under Review"
          icon={<Clock className="h-5 w-5" />}
          tone="warning"
        />
        <StatTile
          label="Confirmed Threats"
          value={confirmedCount}
          subtext="Verified phishing / scam entries"
          icon={<ShieldCheck className="h-5 w-5" />}
          tone="safe"
        />
      </div>

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
        {/* Multi-Section Reporting Form */}
        <CyberCard className="lg:col-span-5">
          <div className="mb-4 flex items-center gap-2 border-b border-slate-100 pb-3 dark:border-[#1B2B46]">
            <ShieldAlert className="h-4 w-4 text-rose-500" />
            <h2 className="text-sm font-extrabold uppercase tracking-wider text-[#0F172A] dark:text-white">
              Submit New Threat Report
            </h2>
          </div>

          <form onSubmit={handleSubmit} className="space-y-5">
            {/* Step 1: Target URL */}
            <div>
              <label
                htmlFor="report-url-input"
                className="mb-1.5 block text-xs font-bold uppercase tracking-wider text-slate-500 dark:text-slate-400"
              >
                1. Suspicious URL (HTTP/HTTPS)
              </label>
              <div className="relative">
                <Globe className="pointer-events-none absolute left-3.5 top-3 h-4 w-4 text-[#0284C7] dark:text-[#38BDF8]" />
                <input
                  id="report-url-input"
                  type="text"
                  value={url}
                  onChange={(e) => setUrl(e.target.value)}
                  placeholder="https://suspicious-domain.xyz/login"
                  required
                  className="w-full rounded-xl border border-[#DCE6F2] bg-slate-50/70 py-2.5 pl-10 pr-3.5 font-mono text-xs text-[#0F172A] outline-none focus:border-[#0284C7] focus:bg-white focus:ring-2 focus:ring-sky-500/20 dark:border-[#1E2F4C] dark:bg-[#0B1426] dark:text-white"
                />
              </div>
            </div>

            {/* Step 2: Threat Category Selection */}
            <div>
              <span className="mb-2 block text-xs font-bold uppercase tracking-wider text-slate-500 dark:text-slate-400">
                2. Threat Category
              </span>
              <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
                {REPORT_CATEGORIES.map((cat) => {
                  const selected = reportType === cat.value;
                  return (
                    <button
                      type="button"
                      key={cat.value}
                      onClick={() => setReportType(cat.value)}
                      className={`rounded-xl border px-3 py-2.5 text-left transition-all ${
                        selected
                          ? 'border-[#0284C7] bg-sky-50/90 ring-1 ring-sky-300 dark:border-[#38BDF8] dark:bg-sky-950/50 dark:ring-sky-700'
                          : 'border-[#DCE6F2] bg-slate-50/50 hover:border-slate-300 dark:border-[#1E2F4C] dark:bg-[#0B1426] dark:hover:border-slate-600'
                      }`}
                    >
                      <div
                        className={`text-xs font-bold ${
                          selected ? 'text-[#0284C7] dark:text-[#38BDF8]' : 'text-[#0F172A] dark:text-white'
                        }`}
                      >
                        {cat.value}
                      </div>
                      <div className="mt-0.5 text-[10.5px] text-slate-500 dark:text-slate-400">{cat.hint}</div>
                    </button>
                  );
                })}
              </div>
            </div>

            {/* Step 3: Report Description */}
            <div>
              <label
                htmlFor="report-desc-input"
                className="mb-1.5 block text-xs font-bold uppercase tracking-wider text-slate-500 dark:text-slate-400"
              >
                3. Report Description &amp; Context
              </label>
              <textarea
                id="report-desc-input"
                rows={4}
                value={description}
                onChange={(e) => setDescription(e.target.value)}
                placeholder="Describe where you received this link (SMS, WhatsApp, email), impersonated brand, or suspicious behavior..."
                className="w-full rounded-xl border border-[#DCE6F2] bg-slate-50/70 p-3.5 text-sm text-[#0F172A] outline-none focus:border-[#0284C7] focus:bg-white focus:ring-2 focus:ring-sky-500/20 dark:border-[#1E2F4C] dark:bg-[#0B1426] dark:text-white"
              />
            </div>

            <CyberButton type="submit" loading={submitting} size="lg" className="w-full">
              <Send className="h-4 w-4" />
              Submit Threat Report
            </CyberButton>
          </form>
        </CyberCard>

        {/* My Reports & Verification Timeline */}
        <div className="lg:col-span-7 space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-sm font-extrabold uppercase tracking-wider text-[#0F172A] dark:text-white">
              My Reports ({reports.length})
            </h2>
            <span className="text-xs text-slate-500 dark:text-slate-400">Live verification tracking</span>
          </div>

          {loading ? (
            <LoadingSkeleton rows={3} />
          ) : reports.length === 0 ? (
            <EmptyState
              icon={<Flag className="h-6 w-6" />}
              title="No Threat Reports Submitted Yet"
              description="Submit any suspicious link using the form on the left to record it and track analyst verification status."
            />
          ) : (
            <div className="space-y-3.5">
              {reports.map((rep) => {
                const stage = getTimelineStage(rep.status);
                const finalLabel = rep.status.toLowerCase() === 'rejected' ? 'Closed (Rejected)' : 'Confirmed';

                return (
                  <CyberCard key={rep.id}>
                    <div className="flex flex-wrap items-start justify-between gap-2">
                      <div className="min-w-0 flex-1">
                        <div className="flex flex-wrap items-center gap-2">
                          <span className="rounded-md bg-slate-100 px-2 py-0.5 font-mono text-[11px] font-bold text-slate-600 dark:bg-[#0B1426] dark:text-slate-300">
                            Report #{rep.id}
                          </span>
                          <span className="rounded-md bg-indigo-50 px-2 py-0.5 text-[11px] font-bold text-indigo-700 dark:bg-indigo-950/60 dark:text-indigo-300">
                            {rep.report_type}
                          </span>
                          <span className="text-[11px] tabular-nums text-slate-400">{rep.formatted_time}</span>
                        </div>
                        <div className="mt-2 font-bold text-sm text-[#0F172A] dark:text-white">{rep.domain}</div>
                        <div className="mt-0.5 break-all font-mono text-xs text-[#0284C7] dark:text-[#38BDF8]">
                          {rep.url}
                        </div>
                      </div>

                      <span
                        className={`inline-flex shrink-0 items-center gap-1 rounded-full border px-2.5 py-1 text-xs font-bold ${getStatusBadgeClass(
                          rep.status
                        )}`}
                      >
                        {rep.status}
                      </span>
                    </div>

                    {rep.description && (
                      <p className="mt-3 rounded-xl border border-slate-100 bg-slate-50/70 px-3 py-2 text-xs text-slate-600 dark:border-[#1B2B46] dark:bg-[#0B1426] dark:text-slate-300 leading-relaxed">
                        {rep.description}
                      </p>
                    )}

                    {/* Verification Timeline */}
                    <div className="mt-4 border-t border-slate-100 pt-3 dark:border-[#1B2B46]">
                      <div className="mb-2 text-[10px] font-bold uppercase tracking-wider text-slate-400">
                        Verification Timeline
                      </div>
                      <div className="grid grid-cols-3 gap-2">
                        {[
                          { idx: 1, label: 'Submitted' },
                          { idx: 2, label: 'Under Review' },
                          { idx: 3, label: finalLabel },
                        ].map((step) => {
                          const completed = stage >= step.idx;
                          return (
                            <div key={step.idx} className="flex flex-col gap-1.5">
                              <div
                                className={`h-1.5 w-full rounded-full ${
                                  completed ? 'bg-[#0284C7] dark:bg-[#38BDF8]' : 'bg-slate-200 dark:bg-slate-800'
                                }`}
                              />
                              <div className="flex items-center gap-1 text-[11px] font-semibold">
                                <CheckCircle2
                                  className={`h-3 w-3 shrink-0 ${
                                    completed ? 'text-[#0284C7] dark:text-[#38BDF8]' : 'text-slate-300 dark:text-slate-600'
                                  }`}
                                />
                                <span
                                  className={
                                    completed ? 'text-[#0F172A] dark:text-slate-200' : 'text-slate-400 dark:text-slate-500'
                                  }
                                >
                                  {step.label}
                                </span>
                              </div>
                            </div>
                          );
                        })}
                      </div>
                    </div>
                  </CyberCard>
                );
              })}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
