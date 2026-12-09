import React, { useEffect } from 'react';
import { AlertTriangle, CheckCircle2, Clock, HelpCircle, Loader2, ShieldAlert } from 'lucide-react';
import type { VerdictStatus } from '../types';
import { getVerdictCategory } from '../utils/url';

export function CyberCard({
  children,
  className = '',
  onClick,
}: {
  children: React.ReactNode;
  className?: string;
  onClick?: () => void;
}) {
  const interactive = onClick
    ? 'cursor-pointer hover:-translate-y-0.5 hover:border-sky-300 hover:shadow-saas-hover dark:hover:border-sky-500/40 transition-all duration-200'
    : 'transition-colors duration-200';
  return (
    <div
      onClick={onClick}
      className={`rounded-2xl border border-[#DCE6F2] bg-white p-5 shadow-saas dark:border-[#1E2F4C] dark:bg-[#101B30] ${interactive} ${className}`}
    >
      {children}
    </div>
  );
}

export function PageHeader({
  eyebrow,
  title,
  description,
  actions,
}: {
  eyebrow?: string;
  title: string;
  description?: string;
  actions?: React.ReactNode;
}) {
  return (
    <div className="flex flex-col gap-3.5 sm:flex-row sm:items-end sm:justify-between">
      <div className="min-w-0">
        {eyebrow && (
          <div className="mb-1 inline-flex items-center gap-1.5 text-[11px] font-bold uppercase tracking-widest text-[#0284C7] dark:text-[#38BDF8]">
            {eyebrow}
          </div>
        )}
        <h1 className="text-2xl font-extrabold tracking-tight text-[#0F172A] dark:text-white sm:text-[26px]">
          {title}
        </h1>
        {description && (
          <p className="mt-1 text-sm text-slate-500 dark:text-slate-400">{description}</p>
        )}
      </div>
      {actions && <div className="flex flex-wrap items-center gap-2 shrink-0">{actions}</div>}
    </div>
  );
}

export function StatTile({
  label,
  value,
  subtext,
  icon,
  tone = 'blue',
  onClick,
}: {
  label: string;
  value: React.ReactNode;
  subtext?: string;
  icon: React.ReactNode;
  tone?: 'blue' | 'navy' | 'safe' | 'danger' | 'warning';
  onClick?: () => void;
}) {
  const iconTone = {
    blue: 'bg-sky-50 text-[#0284C7] border-sky-100 dark:bg-sky-950/50 dark:text-[#38BDF8] dark:border-sky-900/50',
    navy: 'bg-slate-100 text-[#0F172A] border-slate-200 dark:bg-slate-800/70 dark:text-slate-200 dark:border-slate-700',
    safe: 'bg-emerald-50 text-emerald-600 border-emerald-100 dark:bg-emerald-950/40 dark:text-emerald-400 dark:border-emerald-900/50',
    danger: 'bg-rose-50 text-rose-600 border-rose-100 dark:bg-rose-950/40 dark:text-rose-400 dark:border-rose-900/50',
    warning: 'bg-amber-50 text-amber-600 border-amber-100 dark:bg-amber-950/40 dark:text-amber-400 dark:border-amber-900/50',
  }[tone];

  const valTone = {
    blue: 'text-[#0F172A] dark:text-white',
    navy: 'text-[#0F172A] dark:text-white',
    safe: 'text-emerald-600 dark:text-emerald-400',
    danger: 'text-rose-600 dark:text-rose-400',
    warning: 'text-amber-600 dark:text-amber-400',
  }[tone];

  return (
    <CyberCard onClick={onClick} className="p-4 sm:p-5">
      <div className="flex items-start justify-between gap-3">
        <div className="min-w-0">
          <div className="text-[11px] font-bold uppercase tracking-wider text-slate-400 dark:text-slate-400">
            {label}
          </div>
          <div className={`mt-2 text-2xl font-extrabold tracking-tight tabular-nums sm:text-[28px] ${valTone}`}>
            {value}
          </div>
          {subtext && (
            <div className="mt-1.5 text-xs font-medium text-slate-500 dark:text-slate-400 truncate">
              {subtext}
            </div>
          )}
        </div>
        <div className={`flex h-10 w-10 shrink-0 items-center justify-center rounded-xl border ${iconTone}`}>
          {icon}
        </div>
      </div>
    </CyberCard>
  );
}

export function CyberButton({
  children,
  variant = 'primary',
  size = 'md',
  loading = false,
  disabled = false,
  type = 'button',
  onClick,
  className = '',
}: {
  children: React.ReactNode;
  variant?: 'primary' | 'secondary' | 'danger' | 'ghost';
  size?: 'sm' | 'md' | 'lg';
  loading?: boolean;
  disabled?: boolean;
  type?: 'button' | 'submit' | 'reset';
  onClick?: () => void;
  className?: string;
}) {
  const sizes = {
    sm: 'px-3 py-1.5 text-xs rounded-lg',
    md: 'px-4 py-2.5 text-sm rounded-xl',
    lg: 'px-5 py-3 text-sm rounded-xl',
  }[size];

  const variants = {
    primary:
      'bg-[#0284C7] text-white shadow-sm hover:bg-[#0369A1] active:scale-[0.99] dark:bg-[#0284C7] dark:hover:bg-[#0EA5E9] disabled:opacity-50',
    secondary:
      'border border-[#DCE6F2] bg-white text-[#0F172A] shadow-xs hover:bg-slate-50 hover:border-slate-300 active:scale-[0.99] dark:border-[#1E2F4C] dark:bg-[#0E1729] dark:text-[#F8FAFC] dark:hover:bg-[#162440] disabled:opacity-50',
    danger:
      'bg-rose-600 text-white shadow-sm hover:bg-rose-700 active:scale-[0.99] disabled:opacity-50',
    ghost:
      'text-slate-600 hover:bg-slate-100/90 hover:text-[#0F172A] dark:text-slate-300 dark:hover:bg-[#162440] dark:hover:text-white disabled:opacity-50',
  }[variant];

  return (
    <button
      type={type}
      disabled={disabled || loading}
      onClick={onClick}
      className={`inline-flex items-center justify-center gap-2 font-semibold transition-all duration-150 focus:outline-none focus:ring-2 focus:ring-sky-500/35 disabled:cursor-not-allowed ${sizes} ${variants} ${className}`}
    >
      {loading && <Loader2 className="h-4 w-4 animate-spin" />}
      {children}
    </button>
  );
}

export function VerdictBadge({ status, prediction }: { status?: VerdictStatus; prediction?: string }) {
  if (status?.toLowerCase() === 'pending') {
    return (
      <span className="inline-flex items-center gap-1.5 rounded-full border border-sky-200 bg-sky-50 px-2.5 py-0.5 text-xs font-semibold text-sky-700 dark:border-sky-800/60 dark:bg-sky-950/50 dark:text-sky-300">
        <Clock className="h-3.5 w-3.5" />
        Pending
      </span>
    );
  }
  const cat = getVerdictCategory(status, prediction);
  if (cat === 'safe') {
    return (
      <span className="inline-flex items-center gap-1.5 rounded-full border border-emerald-200 bg-emerald-50 px-2.5 py-0.5 text-xs font-semibold text-emerald-700 dark:border-emerald-800/60 dark:bg-emerald-950/50 dark:text-emerald-300">
        <CheckCircle2 className="h-3.5 w-3.5" />
        Safe
      </span>
    );
  }
  if (cat === 'malicious') {
    return (
      <span className="inline-flex items-center gap-1.5 rounded-full border border-rose-700 bg-rose-600 px-2.5 py-0.5 text-xs font-semibold text-white">
        <ShieldAlert className="h-3.5 w-3.5" />
        Malicious
      </span>
    );
  }
  if (cat === 'suspicious') {
    return (
      <span className="inline-flex items-center gap-1.5 rounded-full border border-rose-200 bg-rose-50 px-2.5 py-0.5 text-xs font-semibold text-rose-700 dark:border-rose-800/60 dark:bg-rose-950/50 dark:text-rose-300">
        <AlertTriangle className="h-3.5 w-3.5" />
        Suspicious
      </span>
    );
  }
  return (
    <span className="inline-flex items-center gap-1.5 rounded-full border border-amber-200 bg-amber-50 px-2.5 py-0.5 text-xs font-semibold text-amber-700 dark:border-amber-800/60 dark:bg-amber-950/50 dark:text-amber-300">
      <HelpCircle className="h-3.5 w-3.5" />
      Unable to Verify
    </span>
  );
}

export function LoadingSkeleton({ rows = 3 }: { rows?: number }) {
  return (
    <div className="space-y-3 animate-pulse">
      {Array.from({ length: rows }).map((_, i) => (
        <div
          key={i}
          className="h-16 rounded-2xl border border-[#E6EEF8] bg-white/80 dark:border-[#192842] dark:bg-[#101B30]/70"
        />
      ))}
    </div>
  );
}

export function EmptyState({
  icon,
  title,
  description,
  action,
}: {
  icon: React.ReactNode;
  title: string;
  description: string;
  action?: React.ReactNode;
}) {
  return (
    <CyberCard className="flex flex-col items-center justify-center py-12 text-center">
      <div className="mb-3.5 flex h-12 w-12 items-center justify-center rounded-2xl border border-sky-100 bg-sky-50 text-[#0284C7] dark:border-sky-900/50 dark:bg-[#162440] dark:text-[#38BDF8]">
        {icon}
      </div>
      <h3 className="text-base font-bold text-[#0F172A] dark:text-white">{title}</h3>
      <p className="mt-1 max-w-md text-sm text-slate-500 dark:text-slate-400 leading-relaxed">{description}</p>
      {action && <div className="mt-5">{action}</div>}
    </CyberCard>
  );
}

export function ConfirmDialog({
  open,
  title,
  message,
  confirmLabel = 'Confirm',
  loading = false,
  onCancel,
  onConfirm,
}: {
  open: boolean;
  title: string;
  message: string;
  confirmLabel?: string;
  loading?: boolean;
  onCancel: () => void;
  onConfirm: () => void;
}) {
  useEffect(() => {
    if (!open) return;
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape' && !loading) onCancel();
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [open, loading, onCancel]);

  if (!open) return null;
  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 p-4 backdrop-blur-sm animate-page-enter"
      onClick={() => !loading && onCancel()}
    >
      <div
        className="w-full max-w-md rounded-2xl border border-[#DCE6F2] bg-white p-6 shadow-2xl dark:border-[#1E2F4C] dark:bg-[#101B30]"
        onClick={(e) => e.stopPropagation()}
      >
        <h3 className="text-lg font-extrabold text-[#0F172A] dark:text-white">{title}</h3>
        <p className="mt-2 text-sm text-slate-600 dark:text-slate-300 leading-relaxed">{message}</p>
        <div className="mt-6 flex justify-end gap-2.5">
          <CyberButton variant="secondary" size="sm" onClick={onCancel} disabled={loading}>
            Cancel
          </CyberButton>
          <CyberButton variant="danger" size="sm" onClick={onConfirm} loading={loading}>
            {confirmLabel}
          </CyberButton>
        </div>
      </div>
    </div>
  );
}
