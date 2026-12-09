import React from 'react';
import { CheckCircle2, Cpu, Moon, Shield, ShieldCheck, Sun } from 'lucide-react';
import { CyberCard } from './ui';
import { useTheme } from '../store/ThemeContext';

interface AuthShellProps {
  title: string;
  subtitle: string;
  children: React.ReactNode;
  footer?: React.ReactNode;
}

const HIGHLIGHTS = [
  'Linear SVM ONNX model with real-time URL & message layer inspection',
  'Incoming Android notification URL queue with zero private chat storage',
  'Forensic SSL/TLS, redirect analysis, XAI reasoning, and Threat Radar',
];

export function AuthShell({ title, subtitle, children, footer }: AuthShellProps) {
  const { isDark, toggleTheme } = useTheme();

  return (
    <div className="cyber-bg-light dark:cyber-bg-dark relative flex min-h-screen items-center justify-center p-4 sm:p-6">
      <button
        type="button"
        onClick={toggleTheme}
        aria-label="Toggle theme"
        className="fixed right-4 top-4 z-20 inline-flex items-center gap-1.5 rounded-xl border border-slate-200/90 bg-white/95 px-3 py-2 text-xs font-bold text-slate-700 shadow-sm backdrop-blur transition-colors hover:bg-slate-50 dark:border-[#1E2E48] dark:bg-[#0D1626]/95 dark:text-slate-200 dark:hover:bg-[#132035]"
      >
        {isDark ? <Sun className="h-4 w-4 text-amber-400" /> : <Moon className="h-4 w-4 text-sky-600" />}
        <span className="hidden sm:inline">{isDark ? 'Light Mode' : 'Dark Mode'}</span>
      </button>

      <div className="grid w-full max-w-4xl grid-cols-1 items-center gap-8 lg:grid-cols-12">
        {/* Left brand showcase on desktop */}
        <div className="hidden flex-col justify-between space-y-6 rounded-3xl border border-[#1E3A5F] bg-[#0F172A] bg-gradient-to-br from-[#0F172A] via-[#102A4C] to-[#0369A1] p-8 text-white shadow-xl lg:col-span-5 lg:flex">
          <div className="space-y-4">
            <div className="flex items-center gap-3">
              <div className="flex h-11 w-11 items-center justify-center rounded-2xl bg-sky-500/20 ring-1 ring-sky-400/40">
                <Shield className="h-6 w-6 text-sky-300" />
              </div>
              <div>
                <div className="text-lg font-extrabold tracking-tight">LinkSafe AI</div>
                <div className="text-[11px] font-bold uppercase tracking-widest text-sky-300">
                  Security Operations
                </div>
              </div>
            </div>
            <h2 className="text-2xl font-extrabold leading-tight tracking-tight">
              AI-Powered URL &amp; Phishing Intelligence
            </h2>
            <p className="text-sm leading-relaxed text-slate-300">
              Protect every click across web and mobile with dual-layer SMS wording detection and calibrated Linear SVM ONNX scoring.
            </p>
          </div>

          <ul className="space-y-3 text-xs text-slate-200">
            {HIGHLIGHTS.map((text) => (
              <li key={text} className="flex items-start gap-2.5">
                <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-sky-400" />
                <span className="leading-relaxed">{text}</span>
              </li>
            ))}
          </ul>

          <div className="flex items-center justify-between border-t border-white/10 pt-4 text-[11px] font-semibold text-sky-200">
            <span className="inline-flex items-center gap-1.5">
              <Cpu className="h-3.5 w-3.5" /> ONNX Inference Ready
            </span>
            <span className="inline-flex items-center gap-1.5">
              <ShieldCheck className="h-3.5 w-3.5 text-emerald-400" /> SOC Platform
            </span>
          </div>
        </div>

        {/* Right form panel */}
        <div className="mx-auto w-full max-w-md lg:col-span-7">
          <div className="mb-6 flex flex-col items-center text-center lg:hidden">
            <div className="mb-3 flex h-12 w-12 items-center justify-center rounded-2xl bg-gradient-to-br from-sky-600 to-navy-900 text-white shadow-md">
              <Shield className="h-6 w-6" />
            </div>
            <div className="text-xl font-extrabold tracking-tight text-navy-950 dark:text-white">LinkSafe AI</div>
          </div>

          <CyberCard className="!p-6 sm:!p-8">
            <div className="mb-6">
              <div className="text-[11px] font-bold uppercase tracking-widest text-sky-600 dark:text-sky-400">
                LinkSafe AI Platform
              </div>
              <h1 className="mt-1 text-2xl font-extrabold tracking-tight text-navy-950 dark:text-white">{title}</h1>
              <p className="mt-1 text-sm text-slate-500 dark:text-slate-400">{subtitle}</p>
            </div>

            {children}

            {footer && <div className="mt-6 border-t border-slate-100 pt-5 text-center dark:border-[#182840]">{footer}</div>}
          </CyberCard>
        </div>
      </div>
    </div>
  );
}
