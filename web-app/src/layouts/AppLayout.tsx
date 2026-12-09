import { useEffect, useRef, useState } from 'react';
import { Link, NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import {
  BarChart3,
  Bell,
  Bookmark,
  BookOpen,
  CheckCheck,
  ChevronDown,
  Flag,
  HelpCircle,
  History,
  Inbox,
  LayoutDashboard,
  Lightbulb,
  LogOut,
  Menu,
  Moon,
  PanelLeftClose,
  PanelLeftOpen,
  Radar,
  ScanSearch,
  Settings,
  Shield,
  Sun,
  User as UserIcon,
  X,
} from 'lucide-react';
import {
  incomingLinksService,
  knowledgeService,
  notificationsService,
} from '../services/domainServices';
import { useAuth } from '../store/AuthContext';
import { useTheme } from '../store/ThemeContext';
import { useToast } from '../store/ToastContext';
import type { NotificationItem } from '../types';

const SIDEBAR_COLLAPSED_KEY = 'linksafe_sidebar_collapsed';

const navSections = [
  {
    label: 'Security Operations',
    items: [
      { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard },
      { to: '/incoming', label: 'Incoming Links', icon: Inbox },
      { to: '/scanner', label: 'Universal Scanner', icon: ScanSearch },
      { to: '/history', label: 'Scan History', icon: History },
      { to: '/alerts', label: 'Security Alerts', icon: Bell },
      { to: '/radar', label: 'Threat Radar', icon: Radar },
    ],
  },
  {
    label: 'Vault & Reporting',
    items: [
      { to: '/saved', label: 'Saved Links', icon: Bookmark },
      { to: '/reports', label: 'Report Phishing', icon: Flag },
    ],
  },
  {
    label: 'Knowledge & Config',
    items: [
      { to: '/tips', label: 'Security Tips', icon: Lightbulb },
      { to: '/learning', label: 'Learning Center', icon: BookOpen },
      { to: '/faqs', label: 'Help & FAQs', icon: HelpCircle },
      { to: '/settings', label: 'Profile & Settings', icon: Settings },
    ],
  },
];

const routeTitles: Record<string, string> = {
  '/dashboard': 'Security Operations Dashboard',
  '/incoming': 'Incoming Links Queue',
  '/scanner': 'Universal URL & Message Scanner',
  '/history': 'Threat Scan History',
  '/alerts': 'Security Alerts',
  '/radar': 'Autonomous Threat Radar',
  '/saved': 'Saved Links Vault',
  '/reports': 'Report Suspicious Link',
  '/tips': 'Security Tips',
  '/learning': 'Learning Center',
  '/faqs': 'Help & FAQs',
  '/weekly-report': 'Weekly Security Report',
  '/settings': 'Profile & Settings',
};

export function AppLayout() {
  const { user, logout } = useAuth();
  const { isDark, toggleTheme } = useTheme();
  const { showToast } = useToast();
  const navigate = useNavigate();
  const location = useLocation();

  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const [collapsed, setCollapsed] = useState<boolean>(() => {
    try {
      return localStorage.getItem(SIDEBAR_COLLAPSED_KEY) === 'true';
    } catch {
      return false;
    }
  });

  const [backendConnected, setBackendConnected] = useState<boolean>(true);
  const [onnxConfigured, setOnnxConfigured] = useState<boolean>(true);
  const [notifications, setNotifications] = useState<NotificationItem[]>([]);
  const [pendingIncoming, setPendingIncoming] = useState<number>(0);

  const [notifOpen, setNotifOpen] = useState(false);
  const [accountOpen, setAccountOpen] = useState(false);
  const notifRef = useRef<HTMLDivElement | null>(null);
  const accountRef = useRef<HTMLDivElement | null>(null);

  const unreadCount = notifications.filter((n) => n.is_unread === 1).length;

  useEffect(() => {
    let active = true;
    const refreshHeaderTelemetry = async () => {
      try {
        const [notifRes, intelRes, incRes] = await Promise.all([
          notificationsService.getNotifications().catch(() => null),
          knowledgeService.getIntelStatus().catch(() => null),
          incomingLinksService.getAll('Pending', '', 1).catch(() => null),
        ]);
        if (!active) return;
        if (notifRes) setNotifications(notifRes.notifications || []);
        if (incRes) setPendingIncoming(incRes.pending_count ?? 0);
        if (intelRes) {
          setBackendConnected(true);
          const ml = intelRes.engines?.python_ml;
          setOnnxConfigured(ml ? ml.configured : true);
        } else if (!notifRes) {
          setBackendConnected(false);
        }
      } catch {
        if (active) setBackendConnected(false);
      }
    };

    refreshHeaderTelemetry();
    const timer = window.setInterval(refreshHeaderTelemetry, 15_000);
    return () => {
      active = false;
      window.clearInterval(timer);
    };
  }, [location.pathname]);

  useEffect(() => {
    const onDocClick = (e: MouseEvent) => {
      const target = e.target as Node;
      if (notifRef.current && !notifRef.current.contains(target)) setNotifOpen(false);
      if (accountRef.current && !accountRef.current.contains(target)) setAccountOpen(false);
    };
    document.addEventListener('mousedown', onDocClick);
    return () => document.removeEventListener('mousedown', onDocClick);
  }, []);

  const toggleCollapse = () => {
    setCollapsed((prev) => {
      const next = !prev;
      try {
        localStorage.setItem(SIDEBAR_COLLAPSED_KEY, String(next));
      } catch {}
      return next;
    });
  };

  const handleLogout = async () => {
    setAccountOpen(false);
    await logout();
    showToast('Signed out securely.', 'info');
    navigate('/login');
  };

  const handleMarkAllRead = async () => {
    try {
      await notificationsService.markAllAsRead();
      setNotifications((prev) => prev.map((n) => ({ ...n, is_unread: 0 })));
      showToast('All alerts marked as read.', 'success');
    } catch {
      showToast('Unable to mark alerts as read.', 'error');
    }
  };

  const currentSectionTitle =
    location.pathname.startsWith('/scans/')
      ? 'Scan Forensic Inspection'
      : routeTitles[location.pathname] || 'LinkSafe AI';

  const renderSidebar = (isCompact: boolean) => (
    <div className="flex h-full flex-col justify-between p-3.5">
      <div>
        <div className={`mb-5 flex items-center ${isCompact ? 'justify-center' : 'justify-between px-1.5'} py-1`}>
          <Link
            to="/dashboard"
            onClick={() => setMobileMenuOpen(false)}
            className="flex items-center gap-2.5 min-w-0"
            title="LinkSafe AI"
          >
            <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-gradient-to-br from-[#0284C7] to-[#2563EB] text-white shadow-sm">
              <Shield className="h-[18px] w-[18px]" />
            </div>
            {!isCompact && (
              <div className="min-w-0">
                <div className="text-[15px] font-extrabold tracking-tight text-[#0F172A] dark:text-white leading-tight">
                  LinkSafe AI
                </div>
                <div className="text-[10px] font-bold uppercase tracking-widest text-[#0284C7] dark:text-[#38BDF8]">
                  Linear SVM ONNX
                </div>
              </div>
            )}
          </Link>

          {!isCompact && (
            <button
              type="button"
              onClick={toggleCollapse}
              className="hidden lg:inline-flex rounded-lg p-1.5 text-slate-400 hover:bg-slate-100 hover:text-slate-700 dark:hover:bg-[#162440] dark:hover:text-slate-200 transition-colors"
              title="Collapse sidebar"
              aria-label="Collapse sidebar"
            >
              <PanelLeftClose className="h-4 w-4" />
            </button>
          )}
        </div>

        {isCompact && (
          <div className="mb-4 hidden lg:flex justify-center">
            <button
              type="button"
              onClick={toggleCollapse}
              className="rounded-lg p-2 text-slate-400 hover:bg-slate-100 hover:text-slate-700 dark:hover:bg-[#162440] dark:hover:text-slate-200 transition-colors"
              title="Expand sidebar"
              aria-label="Expand sidebar"
            >
              <PanelLeftOpen className="h-4 w-4" />
            </button>
          </div>
        )}

        <nav className="space-y-4">
          {navSections.map((section) => (
            <div key={section.label}>
              {!isCompact ? (
                <div className="mb-1.5 px-2.5 text-[10px] font-bold uppercase tracking-widest text-slate-400 dark:text-slate-500">
                  {section.label}
                </div>
              ) : (
                <div className="mx-2 my-2 border-t border-[#E6EEF8] dark:border-[#1B2B46]" />
              )}
              <div className="space-y-0.5">
                {section.items.map((item) => {
                  const Icon = item.icon;
                  const badgeVal =
                    item.to === '/incoming' && pendingIncoming > 0
                      ? pendingIncoming
                      : item.to === '/alerts' && unreadCount > 0
                      ? unreadCount
                      : 0;

                  return (
                    <NavLink
                      key={item.to}
                      to={item.to}
                      onClick={() => setMobileMenuOpen(false)}
                      title={isCompact ? item.label : undefined}
                      className={({ isActive }) =>
                        `group relative flex items-center ${
                          isCompact ? 'justify-center px-2 py-2.5' : 'justify-between px-3 py-2'
                        } rounded-xl text-[13px] font-semibold transition-all duration-150 ${
                          isActive
                            ? 'bg-sky-50 text-[#0284C7] shadow-xs ring-1 ring-sky-200/80 dark:bg-sky-950/55 dark:text-[#38BDF8] dark:ring-sky-800/50'
                            : 'text-slate-600 hover:bg-slate-100/80 hover:text-[#0F172A] dark:text-slate-300 dark:hover:bg-[#162440]/80 dark:hover:text-white'
                        }`
                      }
                    >
                      <span className="flex items-center gap-2.5 min-w-0">
                        <Icon className="h-4 w-4 shrink-0" />
                        {!isCompact && <span className="truncate">{item.label}</span>}
                      </span>
                      {badgeVal > 0 && !isCompact && (
                        <span
                          className={`rounded-full px-1.5 py-0.5 text-[10px] font-bold tabular-nums ${
                            item.to === '/alerts'
                              ? 'bg-rose-100 text-rose-700 dark:bg-rose-950/70 dark:text-rose-300'
                              : 'bg-sky-100 text-sky-700 dark:bg-sky-950/70 dark:text-sky-300'
                          }`}
                        >
                          {badgeVal}
                        </span>
                      )}
                    </NavLink>
                  );
                })}
              </div>
            </div>
          ))}
        </nav>
      </div>

      <div className="mt-5 border-t border-[#E6EEF8] pt-3.5 dark:border-[#1B2B46]">
        <div
          className={`mb-2.5 flex items-center ${
            isCompact ? 'justify-center p-1.5' : 'gap-2.5 px-2.5 py-2'
          } rounded-xl border border-[#E6EEF8] bg-slate-50/80 dark:border-[#1B2B46] dark:bg-[#0B1426]`}
          title={isCompact ? `${user?.name || 'Operator'} (${user?.email || ''})` : undefined}
        >
          <div className="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-[#0F172A] text-xs font-bold text-white dark:bg-[#0284C7]">
            {user?.name?.charAt(0).toUpperCase() || 'U'}
          </div>
          {!isCompact && (
            <div className="min-w-0 flex-1">
              <div className="truncate text-xs font-bold text-[#0F172A] dark:text-white">
                {user?.name || 'Operator'}
              </div>
              <div className="truncate text-[11px] text-slate-500 dark:text-slate-400">
                {user?.email || ''}
              </div>
            </div>
          )}
        </div>

        <button
          onClick={handleLogout}
          title={isCompact ? 'Sign Out' : undefined}
          className={`flex w-full items-center justify-center gap-2 rounded-xl border border-rose-200/80 bg-rose-50/70 ${
            isCompact ? 'p-2' : 'px-3 py-2 text-xs'
          } font-semibold text-rose-700 hover:bg-rose-100 dark:border-rose-900/50 dark:bg-rose-950/30 dark:text-rose-300 dark:hover:bg-rose-950/60 transition-colors`}
        >
          <LogOut className="h-3.5 w-3.5 shrink-0" />
          {!isCompact && <span>Sign Out</span>}
        </button>
      </div>
    </div>
  );

  return (
    <div className="min-h-screen flex cyber-bg-light dark:cyber-bg-dark">
      {/* Desktop Collapsible Sidebar */}
      <aside
        className={`hidden lg:block shrink-0 border-r border-[#DCE6F2] bg-white/95 backdrop-blur-md dark:border-[#1E2F4C] dark:bg-[#081020]/95 sticky top-0 h-screen overflow-y-auto transition-all duration-200 ${
          collapsed ? 'w-[76px]' : 'w-64'
        }`}
      >
        {renderSidebar(collapsed)}
      </aside>

      {/* Mobile Drawer */}
      {mobileMenuOpen && (
        <div className="fixed inset-0 z-50 flex lg:hidden">
          <div
            className="fixed inset-0 bg-slate-950/60 backdrop-blur-sm"
            onClick={() => setMobileMenuOpen(false)}
          />
          <aside className="relative z-10 h-full w-72 max-w-[85vw] overflow-y-auto bg-white shadow-2xl dark:bg-[#081020]">
            <button
              onClick={() => setMobileMenuOpen(false)}
              className="absolute right-3 top-3 rounded-lg p-1.5 text-slate-500 hover:bg-slate-100 dark:hover:bg-[#162440]"
              aria-label="Close navigation menu"
            >
              <X className="h-5 w-5" />
            </button>
            {renderSidebar(false)}
          </aside>
        </div>
      )}

      {/* Main Workspace */}
      <div className="flex min-w-0 flex-1 flex-col">
        <header className="sticky top-0 z-30 flex items-center justify-between gap-3 border-b border-[#DCE6F2] bg-white/90 px-4 py-2.5 backdrop-blur-md sm:px-6 dark:border-[#1E2F4C] dark:bg-[#081020]/90">
          <div className="flex items-center gap-3 min-w-0">
            <button
              onClick={() => setMobileMenuOpen(true)}
              className="rounded-xl border border-[#DCE6F2] p-2 text-slate-700 hover:bg-slate-100 lg:hidden dark:border-[#1E2F4C] dark:text-slate-200 dark:hover:bg-[#162440]"
              aria-label="Open navigation menu"
            >
              <Menu className="h-4 w-4" />
            </button>

            <div className="hidden md:flex items-center gap-2 text-xs font-semibold text-slate-500 dark:text-slate-400">
              <span className="text-[#0F172A] dark:text-white font-bold">{currentSectionTitle}</span>
              <span>/</span>
              <span
                className={`inline-flex items-center gap-1.5 rounded-full border px-2.5 py-0.5 text-[11px] font-semibold ${
                  backendConnected
                    ? 'border-emerald-200 bg-emerald-50 text-emerald-700 dark:border-emerald-800/60 dark:bg-emerald-950/40 dark:text-emerald-300'
                    : 'border-amber-200 bg-amber-50 text-amber-700 dark:border-amber-800/60 dark:bg-amber-950/40 dark:text-amber-300'
                }`}
              >
                <span
                  className={`h-1.5 w-1.5 rounded-full ${
                    backendConnected ? 'bg-emerald-500 animate-pulse' : 'bg-amber-500'
                  }`}
                />
                {backendConnected
                  ? onnxConfigured
                    ? 'PHP + Linear SVM ONNX Connected'
                    : 'PHP API Connected'
                  : 'Checking Backend'}
              </span>
            </div>
          </div>

          <div className="flex items-center gap-2">
            {/* Scan Now Shortcut */}
            <Link
              to="/scanner"
              className="inline-flex items-center gap-1.5 rounded-xl bg-[#0284C7] px-3.5 py-2 text-xs font-bold text-white shadow-sm hover:bg-[#0369A1] transition-colors"
            >
              <ScanSearch className="h-3.5 w-3.5" />
              <span>Scan Now</span>
            </Link>

            {/* Notifications Dropdown */}
            <div className="relative" ref={notifRef}>
              <button
                type="button"
                onClick={() => {
                  setNotifOpen((p) => !p);
                  setAccountOpen(false);
                }}
                className="relative rounded-xl border border-[#DCE6F2] bg-white p-2 text-slate-600 hover:bg-slate-50 dark:border-[#1E2F4C] dark:bg-[#101B30] dark:text-slate-200 dark:hover:bg-[#162440]"
                aria-label="Open notifications"
              >
                <Bell className="h-4 w-4" />
                {unreadCount > 0 && (
                  <span className="absolute -right-1 -top-1 flex h-4 min-w-[16px] items-center justify-center rounded-full bg-rose-600 px-1 text-[10px] font-bold text-white tabular-nums">
                    {unreadCount > 9 ? '9+' : unreadCount}
                  </span>
                )}
              </button>

              {notifOpen && (
                <div className="absolute right-0 mt-2 w-80 max-w-[90vw] rounded-2xl border border-[#DCE6F2] bg-white p-3 shadow-xl dark:border-[#1E2F4C] dark:bg-[#101B30] animate-page-enter">
                  <div className="flex items-center justify-between border-b border-slate-100 pb-2.5 dark:border-[#1E2F4C]">
                    <span className="text-xs font-extrabold uppercase tracking-wider text-[#0F172A] dark:text-white">
                      Security Alerts ({unreadCount} unread)
                    </span>
                    {unreadCount > 0 && (
                      <button
                        type="button"
                        onClick={handleMarkAllRead}
                        className="inline-flex items-center gap-1 text-[11px] font-semibold text-[#0284C7] hover:underline dark:text-[#38BDF8]"
                      >
                        <CheckCheck className="h-3 w-3" />
                        Mark read
                      </button>
                    )}
                  </div>
                  <div className="my-2 max-h-60 space-y-1.5 overflow-y-auto">
                    {notifications.length === 0 ? (
                      <p className="py-5 text-center text-xs text-slate-500 dark:text-slate-400">
                        No security alerts right now.
                      </p>
                    ) : (
                      notifications.slice(0, 5).map((n) => (
                        <button
                          key={n.id}
                          type="button"
                          onClick={() => {
                            setNotifOpen(false);
                            navigate('/alerts');
                          }}
                          className={`w-full rounded-xl p-2.5 text-left transition-colors ${
                            n.is_unread === 1
                              ? 'bg-sky-50/70 hover:bg-sky-100/70 dark:bg-sky-950/35 dark:hover:bg-sky-950/60'
                              : 'hover:bg-slate-50 dark:hover:bg-[#162440]'
                          }`}
                        >
                          <div className="flex items-center justify-between gap-2">
                            <span className="truncate text-xs font-bold text-[#0F172A] dark:text-white">
                              {n.title}
                            </span>
                            {n.is_unread === 1 && (
                              <span className="h-1.5 w-1.5 shrink-0 rounded-full bg-rose-500" />
                            )}
                          </div>
                          <p className="mt-0.5 line-clamp-2 text-[11px] text-slate-500 dark:text-slate-400">
                            {n.message}
                          </p>
                        </button>
                      ))
                    )}
                  </div>
                  <Link
                    to="/alerts"
                    onClick={() => setNotifOpen(false)}
                    className="block rounded-xl bg-slate-50 py-2 text-center text-xs font-bold text-[#0284C7] hover:bg-slate-100 dark:bg-[#0B1426] dark:text-[#38BDF8]"
                  >
                    Open Security Alerts Center &rarr;
                  </Link>
                </div>
              )}
            </div>

            {/* Theme Toggle */}
            <button
              type="button"
              onClick={toggleTheme}
              className="rounded-xl border border-[#DCE6F2] bg-white p-2 text-slate-600 hover:bg-slate-50 dark:border-[#1E2F4C] dark:bg-[#101B30] dark:text-amber-300 dark:hover:bg-[#162440]"
              title={isDark ? 'Switch to Light Mode' : 'Switch to Cyber Dark Mode'}
              aria-label="Toggle theme"
            >
              {isDark ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
            </button>

            {/* User Account Menu */}
            <div className="relative" ref={accountRef}>
              <button
                type="button"
                onClick={() => {
                  setAccountOpen((p) => !p);
                  setNotifOpen(false);
                }}
                className="flex items-center gap-2 rounded-xl border border-[#DCE6F2] bg-white px-2.5 py-1.5 text-xs font-semibold text-[#0F172A] hover:bg-slate-50 dark:border-[#1E2F4C] dark:bg-[#101B30] dark:text-white dark:hover:bg-[#162440]"
                aria-label="User account menu"
              >
                <span className="flex h-6 w-6 items-center justify-center rounded-lg bg-[#0F172A] text-[11px] font-bold text-white dark:bg-[#0284C7]">
                  {user?.name?.charAt(0).toUpperCase() || 'U'}
                </span>
                <span className="hidden sm:inline max-w-[100px] truncate">{user?.name || 'Operator'}</span>
                <ChevronDown className="h-3.5 w-3.5 text-slate-400" />
              </button>

              {accountOpen && (
                <div className="absolute right-0 mt-2 w-56 rounded-2xl border border-[#DCE6F2] bg-white p-2 shadow-xl dark:border-[#1E2F4C] dark:bg-[#101B30] animate-page-enter">
                  <div className="border-b border-slate-100 px-3 py-2 dark:border-[#1E2F4C]">
                    <div className="truncate text-xs font-bold text-[#0F172A] dark:text-white">
                      {user?.name || 'Operator'}
                    </div>
                    <div className="truncate text-[11px] text-slate-500 dark:text-slate-400">
                      {user?.email || ''}
                    </div>
                  </div>
                  <div className="my-1 space-y-0.5">
                    <Link
                      to="/settings"
                      onClick={() => setAccountOpen(false)}
                      className="flex items-center gap-2 rounded-xl px-3 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-100 dark:text-slate-200 dark:hover:bg-[#162440]"
                    >
                      <UserIcon className="h-3.5 w-3.5" />
                      Profile &amp; Settings
                    </Link>
                    <Link
                      to="/weekly-report"
                      onClick={() => setAccountOpen(false)}
                      className="flex items-center gap-2 rounded-xl px-3 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-100 dark:text-slate-200 dark:hover:bg-[#162440]"
                    >
                      <BarChart3 className="h-3.5 w-3.5" />
                      Weekly Security Report
                    </Link>
                  </div>
                  <button
                    type="button"
                    onClick={handleLogout}
                    className="flex w-full items-center gap-2 rounded-xl px-3 py-2 text-xs font-semibold text-rose-600 hover:bg-rose-50 dark:text-rose-400 dark:hover:bg-rose-950/30"
                  >
                    <LogOut className="h-3.5 w-3.5" />
                    Sign Out
                  </button>
                </div>
              )}
            </div>
          </div>
        </header>

        <main className="mx-auto w-full max-w-7xl flex-1 p-4 sm:p-6 lg:p-8">
          <div key={location.pathname} className="animate-page-enter">
            <Outlet />
          </div>
        </main>
      </div>
    </div>
  );
}
