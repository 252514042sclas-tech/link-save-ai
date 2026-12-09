import { useEffect, useMemo, useState } from 'react';
import { ChevronDown, HelpCircle, Search } from 'lucide-react';
import { CyberCard, EmptyState, LoadingSkeleton, PageHeader } from '../components/ui';
import { knowledgeService } from '../services/domainServices';
import { useToast } from '../store/ToastContext';
import type { FaqItem } from '../types';

export function FaqsPage() {
  const { showToast } = useToast();
  const [faqs, setFaqs] = useState<FaqItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [openId, setOpenId] = useState<number | null>(null);
  const [search, setSearch] = useState('');

  useEffect(() => {
    async function load() {
      try {
        const list = await knowledgeService.getFaqs();
        setFaqs(list);
        if (list.length > 0) setOpenId(list[0].id);
      } catch {
        showToast('Failed to load FAQs', 'error');
      } finally {
        setLoading(false);
      }
    }
    load();
  }, []);

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    if (!q) return faqs;
    return faqs.filter(
      (f) => f.question.toLowerCase().includes(q) || f.answer.toLowerCase().includes(q)
    );
  }, [faqs, search]);

  return (
    <div className="mx-auto max-w-4xl space-y-6">
      <PageHeader
        eyebrow="Platform Support"
        title="Help & Frequently Asked Questions"
        description="Technical documentation covering Linear SVM ONNX scoring, privacy boundaries, and companion sync."
        actions={
          <span className="inline-flex items-center gap-1.5 rounded-full border border-sky-200 bg-sky-50 px-3 py-1 text-xs font-bold text-sky-700 dark:border-sky-500/25 dark:bg-sky-500/10 dark:text-sky-300">
            <HelpCircle className="h-3.5 w-3.5" />
            <span className="tabular-nums">{faqs.length}</span> Topics
          </span>
        }
      />

      {faqs.length > 0 && (
        <div className="relative max-w-md">
          <Search className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search questions or keywords..."
            className="w-full rounded-xl border border-slate-200/90 bg-white py-2.5 pl-10 pr-4 text-sm text-navy-950 outline-none transition-all focus:border-sky-500 focus:ring-4 focus:ring-sky-500/10 dark:border-[#1E2E48] dark:bg-[#0D1626] dark:text-white"
          />
        </div>
      )}

      {loading ? (
        <LoadingSkeleton rows={5} />
      ) : filtered.length === 0 ? (
        <EmptyState
          icon={<HelpCircle className="h-6 w-6" />}
          title={faqs.length === 0 ? 'No FAQs Found' : 'No Matching FAQs'}
          description={faqs.length === 0 ? 'Knowledge base articles are currently unavailable.' : 'Try adjusting your search keywords.'}
        />
      ) : (
        <div className="space-y-3">
          {filtered.map((faq) => {
            const isOpen = openId === faq.id;
            return (
              <CyberCard key={faq.id} className="overflow-hidden !p-0">
                <button
                  type="button"
                  onClick={() => setOpenId(isOpen ? null : faq.id)}
                  aria-expanded={isOpen}
                  className="flex w-full items-center justify-between gap-4 px-5 py-4 text-left transition-colors hover:bg-slate-50/80 dark:hover:bg-[#132035]/60"
                >
                  <div className="flex items-center gap-3">
                    <div
                      className={`flex h-8 w-8 shrink-0 items-center justify-center rounded-lg ${
                        isOpen
                          ? 'bg-sky-600 text-white'
                          : 'bg-sky-50 text-sky-600 dark:bg-sky-500/15 dark:text-sky-400'
                      }`}
                    >
                      <HelpCircle className="h-4 w-4" />
                    </div>
                    <span className="text-sm font-bold text-navy-950 dark:text-white">{faq.question}</span>
                  </div>
                  <ChevronDown
                    className={`h-4 w-4 shrink-0 text-slate-400 transition-transform duration-200 ${isOpen ? 'rotate-180 text-sky-600 dark:text-sky-400' : ''}`}
                  />
                </button>
                {isOpen && (
                  <div className="border-t border-slate-100 bg-slate-50/70 px-5 py-4 pl-16 text-sm leading-relaxed text-slate-600 dark:border-[#182840] dark:bg-[#08101D] dark:text-slate-300">
                    {faq.answer}
                  </div>
                )}
              </CyberCard>
            );
          })}
        </div>
      )}
    </div>
  );
}
