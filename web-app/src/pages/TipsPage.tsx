import { useEffect, useState } from 'react';
import { AlertCircle, CheckCircle2, ChevronRight, Lightbulb, Shield, X } from 'lucide-react';
import { CyberCard, EmptyState, LoadingSkeleton, PageHeader } from '../components/ui';
import { knowledgeService } from '../services/domainServices';
import { useToast } from '../store/ToastContext';
import type { SecurityTip } from '../types';

export function TipsPage() {
  const { showToast } = useToast();
  const [tips, setTips] = useState<SecurityTip[]>([]);
  const [loading, setLoading] = useState(true);
  const [selected, setSelected] = useState<SecurityTip | null>(null);

  useEffect(() => {
    async function load() {
      try {
        const list = await knowledgeService.getTips();
        setTips(list);
      } catch {
        showToast('Failed to load security tips', 'error');
      } finally {
        setLoading(false);
      }
    }
    load();
  }, []);

  useEffect(() => {
    if (!selected) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') setSelected(null);
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [selected]);

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Security Hygiene"
        title="Phishing Prevention Tips"
        description="Practical defensive guidelines to recognize deceptive domains, credential lures, and urgent social engineering."
        actions={
          <span className="inline-flex items-center gap-1.5 rounded-full border border-sky-200 bg-sky-50 px-3 py-1 text-xs font-bold text-sky-700 dark:border-sky-500/25 dark:bg-sky-500/10 dark:text-sky-300">
            <Lightbulb className="h-3.5 w-3.5" />
            <span className="tabular-nums">{tips.length}</span> Playbooks
          </span>
        }
      />

      {loading ? (
        <LoadingSkeleton rows={4} />
      ) : tips.length === 0 ? (
        <EmptyState
          icon={<Lightbulb className="h-6 w-6" />}
          title="No Tips Available"
          description="Security tips are curated by your LinkSafe AI backend."
        />
      ) : (
        <div className="grid grid-cols-1 gap-4 md:grid-cols-2 lg:grid-cols-3">
          {tips.map((tip, idx) => (
            <CyberCard
              key={tip.id}
              onClick={() => setSelected(tip)}
              className="group flex flex-col justify-between gap-4 transition-transform duration-150 hover:-translate-y-0.5"
            >
              <div className="space-y-3">
                <div className="flex items-center justify-between">
                  <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-sky-50 text-sky-600 dark:bg-sky-500/15 dark:text-sky-400">
                    <Shield className="h-5 w-5" />
                  </div>
                  <span className="rounded-full bg-slate-100 px-2.5 py-0.5 text-[11px] font-bold uppercase tracking-wide text-slate-500 tabular-nums dark:bg-[#132035] dark:text-slate-400">
                    Tip #{idx + 1}
                  </span>
                </div>
                <div>
                  <h3 className="text-base font-extrabold text-navy-950 transition-colors group-hover:text-sky-600 dark:text-white dark:group-hover:text-sky-400">
                    {tip.title}
                  </h3>
                  <p className="mt-1.5 line-clamp-3 text-sm leading-relaxed text-slate-500 dark:text-slate-400">
                    {tip.description}
                  </p>
                </div>
              </div>
              <div className="flex items-center justify-between border-t border-slate-100 pt-3 text-xs font-bold text-sky-600 dark:border-[#182840] dark:text-sky-400">
                <span>View Indicators &amp; Defense</span>
                <ChevronRight className="h-4 w-4 transition-transform group-hover:translate-x-0.5" />
              </div>
            </CyberCard>
          ))}
        </div>
      )}

      {selected && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 p-4 backdrop-blur-sm"
          onClick={() => setSelected(null)}
        >
          <div
            className="max-h-[85vh] w-full max-w-xl overflow-y-auto rounded-2xl border border-slate-200 bg-white p-6 shadow-2xl dark:border-[#1E2E48] dark:bg-[#0D1626]"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-start justify-between gap-3 border-b border-slate-100 pb-4 dark:border-[#182840]">
              <div className="flex items-center gap-3">
                <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-sky-50 text-sky-600 dark:bg-sky-500/15 dark:text-sky-400">
                  <Lightbulb className="h-5 w-5" />
                </div>
                <h2 className="text-xl font-extrabold text-navy-950 dark:text-white">{selected.title}</h2>
              </div>
              <button
                type="button"
                onClick={() => setSelected(null)}
                aria-label="Close modal"
                className="rounded-lg p-1.5 text-slate-400 hover:bg-slate-100 hover:text-navy-950 dark:hover:bg-[#132035] dark:hover:text-white"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="mt-4 space-y-5 text-sm leading-relaxed text-slate-600 dark:text-slate-300">
              {selected.overview && (
                <div>
                  <div className="mb-1.5 text-xs font-bold uppercase tracking-wider text-slate-400">Overview</div>
                  <p>{selected.overview}</p>
                </div>
              )}

              {selected.indicators && (
                <div className="rounded-xl border border-amber-200/80 bg-amber-50/70 p-4 dark:border-amber-500/20 dark:bg-amber-500/10">
                  <div className="mb-2 flex items-center gap-1.5 text-xs font-bold uppercase tracking-wider text-amber-700 dark:text-amber-400">
                    <AlertCircle className="h-4 w-4" /> Warning Indicators
                  </div>
                  <ul className="space-y-1.5 text-slate-700 dark:text-slate-200">
                    {selected.indicators
                      .split('\n')
                      .filter(Boolean)
                      .map((line, i) => (
                        <li key={i} className="flex items-start gap-2">
                          <span className="mt-1.5 h-1.5 w-1.5 shrink-0 rounded-full bg-amber-500" />
                          <span>{line.replace(/^[-•*]\s*/, '')}</span>
                        </li>
                      ))}
                  </ul>
                </div>
              )}

              {selected.best_practices && (
                <div className="rounded-xl border border-emerald-200/80 bg-emerald-50/70 p-4 dark:border-emerald-500/20 dark:bg-emerald-500/10">
                  <div className="mb-2 flex items-center gap-1.5 text-xs font-bold uppercase tracking-wider text-emerald-700 dark:text-emerald-400">
                    <CheckCircle2 className="h-4 w-4" /> Recommended Defense
                  </div>
                  <ul className="space-y-1.5 text-slate-700 dark:text-slate-200">
                    {selected.best_practices
                      .split('\n')
                      .filter(Boolean)
                      .map((line, i) => (
                        <li key={i} className="flex items-start gap-2">
                          <span className="mt-1.5 h-1.5 w-1.5 shrink-0 rounded-full bg-emerald-500" />
                          <span>{line.replace(/^[-•*]\s*/, '')}</span>
                        </li>
                      ))}
                  </ul>
                </div>
              )}
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
