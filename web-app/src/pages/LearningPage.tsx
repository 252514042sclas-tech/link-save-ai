import { useEffect, useState } from 'react';
import { BookOpen, Clock, GraduationCap, X } from 'lucide-react';
import { CyberCard, EmptyState, LoadingSkeleton, PageHeader } from '../components/ui';
import { knowledgeService } from '../services/domainServices';
import { useToast } from '../store/ToastContext';
import type { LearningArticle } from '../types';

export function LearningPage() {
  const { showToast } = useToast();
  const [articles, setArticles] = useState<LearningArticle[]>([]);
  const [categories, setCategories] = useState<string[]>(['All']);
  const [selectedCategory, setSelectedCategory] = useState('All');
  const [loading, setLoading] = useState(true);
  const [activeArticle, setActiveArticle] = useState<LearningArticle | null>(null);

  useEffect(() => {
    async function load() {
      setLoading(true);
      try {
        const res = await knowledgeService.getLearningArticles(selectedCategory);
        setArticles(res.articles);
        if (res.categories && res.categories.length > 0) {
          setCategories(['All', ...res.categories]);
        }
      } catch {
        showToast('Failed to load learning modules', 'error');
      } finally {
        setLoading(false);
      }
    }
    load();
  }, [selectedCategory]);

  useEffect(() => {
    if (!activeArticle) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') setActiveArticle(null);
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [activeArticle]);

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Security Academy"
        title="Security Learning Center"
        description="Structured playbooks and technical briefs on URL forensics, SSL/TLS inspection, and phishing detection."
        actions={
          <span className="inline-flex items-center gap-1.5 rounded-full border border-sky-200 bg-sky-50 px-3 py-1 text-xs font-bold text-sky-700 dark:border-sky-500/25 dark:bg-sky-500/10 dark:text-sky-300">
            <GraduationCap className="h-3.5 w-3.5" />
            <span className="tabular-nums">{articles.length}</span> Modules
          </span>
        }
      />

      <div className="flex flex-wrap gap-2">
        {categories.map((cat) => (
          <button
            key={cat}
            type="button"
            onClick={() => setSelectedCategory(cat)}
            className={`rounded-full px-3.5 py-1.5 text-xs font-bold transition-colors ${
              selectedCategory === cat
                ? 'bg-sky-600 text-white shadow-sm'
                : 'border border-slate-200 bg-white text-slate-600 hover:bg-slate-50 dark:border-[#1E2E48] dark:bg-[#0D1626] dark:text-slate-300 dark:hover:bg-[#132035]'
            }`}
          >
            {cat}
          </button>
        ))}
      </div>

      {loading ? (
        <LoadingSkeleton rows={4} />
      ) : articles.length === 0 ? (
        <EmptyState
          icon={<BookOpen className="h-6 w-6" />}
          title="No Learning Modules"
          description="No educational articles found for this category."
        />
      ) : (
        <div className="grid grid-cols-1 gap-4 md:grid-cols-2 lg:grid-cols-3">
          {articles.map((article) => (
            <CyberCard
              key={article.id}
              onClick={() => setActiveArticle(article)}
              className="group flex flex-col justify-between gap-4 transition-transform duration-150 hover:-translate-y-0.5"
            >
              <div>
                <div className="flex items-center justify-between gap-2">
                  <span className="inline-flex items-center rounded-full border border-sky-200 bg-sky-50 px-2.5 py-0.5 text-[11px] font-bold uppercase tracking-wide text-sky-700 dark:border-sky-500/25 dark:bg-sky-500/10 dark:text-sky-300">
                    {article.category}
                  </span>
                  <span className="inline-flex items-center gap-1 text-xs text-slate-400">
                    <Clock className="h-3 w-3" /> 3 min read
                  </span>
                </div>
                <h3 className="mt-3 text-base font-extrabold text-navy-950 transition-colors group-hover:text-sky-600 dark:text-white dark:group-hover:text-sky-400">
                  {article.title}
                </h3>
                <p className="mt-1.5 line-clamp-3 text-sm leading-relaxed text-slate-500 dark:text-slate-400">
                  {article.summary}
                </p>
              </div>
              <div className="flex items-center gap-1.5 border-t border-slate-100 pt-3 text-xs font-bold text-sky-600 dark:border-[#182840] dark:text-sky-400">
                <BookOpen className="h-3.5 w-3.5" /> Read Full Briefing
              </div>
            </CyberCard>
          ))}
        </div>
      )}

      {activeArticle && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 p-4 backdrop-blur-sm"
          onClick={() => setActiveArticle(null)}
        >
          <div
            className="max-h-[85vh] w-full max-w-2xl overflow-y-auto rounded-2xl border border-slate-200 bg-white p-6 shadow-2xl dark:border-[#1E2E48] dark:bg-[#0D1626]"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-start justify-between gap-4 border-b border-slate-100 pb-4 dark:border-[#182840]">
              <div>
                <span className="inline-flex rounded-full border border-sky-200 bg-sky-50 px-2.5 py-0.5 text-[11px] font-bold uppercase tracking-wide text-sky-700 dark:border-sky-500/25 dark:bg-sky-500/10 dark:text-sky-300">
                  {activeArticle.category}
                </span>
                <h2 className="mt-2 text-xl font-extrabold text-navy-950 dark:text-white">{activeArticle.title}</h2>
              </div>
              <button
                type="button"
                onClick={() => setActiveArticle(null)}
                aria-label="Close briefing"
                className="rounded-lg p-1.5 text-slate-400 hover:bg-slate-100 hover:text-navy-950 dark:hover:bg-[#132035] dark:hover:text-white"
              >
                <X className="h-5 w-5" />
              </button>
            </div>
            <div className="mt-4 space-y-4 text-sm leading-relaxed text-slate-600 dark:text-slate-300">
              <p className="rounded-xl border border-slate-200/80 bg-slate-50/90 p-4 font-semibold text-navy-900 dark:border-[#1E2E48] dark:bg-[#08101D] dark:text-white">
                {activeArticle.summary}
              </p>
              <div className="whitespace-pre-line">{activeArticle.content}</div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
