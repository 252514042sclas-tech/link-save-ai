import { useEffect, useMemo, useState } from 'react';
import { Bell, CheckCheck, Info, ShieldAlert, Trash2 } from 'lucide-react';
import {
  ConfirmDialog,
  CyberButton,
  CyberCard,
  EmptyState,
  LoadingSkeleton,
  PageHeader,
} from '../components/ui';
import { notificationsService } from '../services/domainServices';
import { extractApiError } from '../services/apiClient';
import { useToast } from '../store/ToastContext';
import type { NotificationItem } from '../types';

export function AlertsPage() {
  const { showToast } = useToast();
  const [alerts, setAlerts] = useState<NotificationItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [filter, setFilter] = useState<'all' | 'unread' | 'alerts'>('all');
  const [clearOpen, setClearOpen] = useState(false);
  const [clearing, setClearing] = useState(false);

  const loadAlerts = async (silent = false) => {
    if (!silent) setLoading(true);
    try {
      const res = await notificationsService.getNotifications();
      setAlerts(res.notifications);
    } catch (err) {
      if (!silent) showToast(extractApiError(err, 'Failed to load security alerts.'), 'error');
    } finally {
      if (!silent) setLoading(false);
    }
  };

  useEffect(() => {
    loadAlerts(false);
    const onFocus = () => loadAlerts(true);
    window.addEventListener('focus', onFocus);
    const interval = window.setInterval(() => loadAlerts(true), 10_000);
    return () => {
      window.removeEventListener('focus', onFocus);
      window.clearInterval(interval);
    };
  }, []);

  const unreadCount = alerts.filter((a) => a.is_unread === 1).length;

  const filteredAlerts = useMemo(() => {
    if (filter === 'unread') return alerts.filter((a) => a.is_unread === 1);
    if (filter === 'alerts') return alerts.filter((a) => a.type === 'ALERT');
    return alerts;
  }, [alerts, filter]);

  const handleMarkRead = async (id: number) => {
    try {
      await notificationsService.markAsRead(id);
      setAlerts((prev) => prev.map((a) => (a.id === id ? { ...a, is_unread: 0 } : a)));
    } catch (err) {
      showToast(extractApiError(err, 'Unable to mark notification read.'), 'error');
    }
  };

  const handleMarkAllRead = async () => {
    try {
      await notificationsService.markAllAsRead();
      setAlerts((prev) => prev.map((a) => ({ ...a, is_unread: 0 })));
      showToast('All security alerts marked as read.', 'success');
    } catch (err) {
      showToast(extractApiError(err, 'Unable to mark all as read.'), 'error');
    }
  };

  const handleClearAll = async () => {
    setClearing(true);
    try {
      await notificationsService.clearAll();
      setAlerts([]);
      setClearOpen(false);
      showToast('Security alerts cleared.', 'success');
    } catch (err) {
      showToast(extractApiError(err, 'Failed to clear alerts.'), 'error');
    } finally {
      setClearing(false);
    }
  };

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Real-Time Incident Feed"
        title="Security Alerts"
        description={`${unreadCount} unread alert(s) synchronized across Website and Android`}
        actions={
          <>
            {unreadCount > 0 && (
              <CyberButton variant="secondary" size="sm" onClick={handleMarkAllRead}>
                <CheckCheck className="h-4 w-4 text-[#0284C7]" />
                Mark All Read
              </CyberButton>
            )}
            {alerts.length > 0 && (
              <CyberButton variant="danger" size="sm" onClick={() => setClearOpen(true)}>
                <Trash2 className="h-4 w-4" />
                Clear All
              </CyberButton>
            )}
          </>
        }
      />

      <div className="flex flex-wrap gap-2">
        {([
          ['all', `All (${alerts.length})`],
          ['unread', `Unread (${unreadCount})`],
          ['alerts', `Threat Alerts (${alerts.filter((a) => a.type === 'ALERT').length})`],
        ] as const).map(([key, label]) => (
          <button
            key={key}
            onClick={() => setFilter(key)}
            className={`rounded-xl px-4 py-2 text-xs font-bold transition-all ${
              filter === key
                ? 'bg-[#0284C7] text-white shadow-sm'
                : 'border border-[#DCE6F2] bg-white text-slate-600 hover:bg-slate-50 dark:border-[#1E2F4C] dark:bg-[#101B30] dark:text-slate-300'
            }`}
          >
            {label}
          </button>
        ))}
      </div>

      {loading ? (
        <LoadingSkeleton rows={4} />
      ) : filteredAlerts.length === 0 ? (
        <EmptyState
          icon={<Bell className="h-6 w-6" />}
          title="No Security Alerts"
          description="When a suspicious or malicious link is detected via URL Scan, Message Scan, or Android Incoming Links, an alert is logged here."
        />
      ) : (
        <div className="space-y-3">
          {filteredAlerts.map((alert) => {
            const isAlert = alert.type === 'ALERT';
            const unread = alert.is_unread === 1;
            return (
              <CyberCard
                key={alert.id}
                onClick={() => unread && handleMarkRead(alert.id)}
                className={`${
                  unread
                    ? 'border-sky-300/90 bg-sky-50/40 dark:border-sky-700/70 dark:bg-sky-950/20'
                    : ''
                }`}
              >
                <div className="flex items-start justify-between gap-4">
                  <div className="flex items-start gap-3.5 min-w-0">
                    <div
                      className={`mt-0.5 flex h-10 w-10 shrink-0 items-center justify-center rounded-xl border ${
                        isAlert
                          ? 'border-rose-200 bg-rose-50 text-rose-600 dark:border-rose-800/50 dark:bg-rose-950/50 dark:text-rose-400'
                          : 'border-sky-200 bg-sky-50 text-[#0284C7] dark:border-sky-800/50 dark:bg-sky-950/50 dark:text-[#38BDF8]'
                      }`}
                    >
                      {isAlert ? <ShieldAlert className="h-5 w-5" /> : <Info className="h-5 w-5" />}
                    </div>
                    <div className="min-w-0">
                      <div className="flex flex-wrap items-center gap-2">
                        <h3 className="font-bold text-sm text-[#0F172A] dark:text-white">{alert.title}</h3>
                        {unread && (
                          <span className="inline-flex items-center gap-1 rounded-full bg-[#0284C7] px-2 py-0.5 text-[10px] font-bold uppercase text-white">
                            New
                          </span>
                        )}
                      </div>
                      <p className="mt-1 text-sm text-slate-600 dark:text-slate-300 leading-relaxed">
                        {alert.message}
                      </p>
                      <div className="mt-2 text-xs tabular-nums text-slate-400">
                        {alert.formatted_time || alert.created_at}
                      </div>
                    </div>
                  </div>
                </div>
              </CyberCard>
            );
          })}
        </div>
      )}

      <ConfirmDialog
        open={clearOpen}
        title="Clear Security Alerts?"
        message="This removes all notification alerts from your MySQL account history."
        confirmLabel="Clear Alerts"
        loading={clearing}
        onConfirm={handleClearAll}
        onCancel={() => setClearOpen(false)}
      />
    </div>
  );
}
