import { useEffect, useState } from 'react';
import { Bell, CheckCircle2, ClipboardCheck, Lock, LogOut, Mail, Moon, ShieldCheck, Sliders, Sun, Trash2, User } from 'lucide-react';
import { ConfirmDialog, CyberButton, CyberCard, LoadingSkeleton, PageHeader, StatTile } from '../components/ui';
import { incomingLinksService, profileService, scanService } from '../services/domainServices';
import { useAuth } from '../store/AuthContext';
import { useTheme } from '../store/ThemeContext';
import { useToast } from '../store/ToastContext';
import type { ProfileData, UserSettings } from '../types';

export function SettingsPage() {
  const { updateUserInfo, logout } = useAuth();
  const { isDark, setTheme } = useTheme();
  const { showToast } = useToast();

  const [profile, setProfile] = useState<ProfileData | null>(null);
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [settings, setSettings] = useState<UserSettings>({
    notifications_enabled: true,
    auto_scan_clipboard: true,
    dark_mode_enabled: isDark,
  });
  const [loading, setLoading] = useState(true);
  const [savingProfile, setSavingProfile] = useState(false);
  const [savingPrefKey, setSavingPrefKey] = useState<string | null>(null);
  const [confirmAction, setConfirmAction] = useState<'incoming' | 'history' | null>(null);
  const [clearing, setClearing] = useState(false);

  useEffect(() => {
    async function load() {
      setLoading(true);
      try {
        const [prof, userSettings] = await Promise.all([
          profileService.getProfile(),
          profileService.getSettings(),
        ]);
        setProfile(prof);
        setName(prof.name);
        setEmail(prof.email);
        setSettings(userSettings);
      } catch {
        showToast('Failed to load profile settings', 'error');
      } finally {
        setLoading(false);
      }
    }
    load();
  }, []);

  const handleSaveProfile = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim() || !email.trim()) {
      showToast('Name and email are required', 'error');
      return;
    }
    setSavingProfile(true);
    try {
      const updatedUser = await profileService.updateProfile(name.trim(), email.trim());
      updateUserInfo(updatedUser);
      setProfile((prev) => (prev ? { ...prev, name: updatedUser.name, email: updatedUser.email } : prev));
      showToast('Profile details updated', 'success');
    } catch (err: any) {
      showToast(err?.response?.data?.message || 'Failed to update profile', 'error');
    } finally {
      setSavingProfile(false);
    }
  };

  const toggleSetting = async (key: keyof UserSettings) => {
    const nextValue = !settings[key];
    const nextSettings = { ...settings, [key]: nextValue };
    setSettings(nextSettings);
    if (key === 'dark_mode_enabled') {
      setTheme(nextValue ? 'dark' : 'light');
    }
    setSavingPrefKey(key);
    try {
      const saved = await profileService.updateSettings({ [key]: nextValue });
      setSettings(saved);
      showToast('Preference synchronized', 'success');
    } catch {
      showToast('Failed to persist preference', 'error');
    } finally {
      setSavingPrefKey(null);
    }
  };

  const handlePrivacyClear = async () => {
    if (!confirmAction) return;
    setClearing(true);
    try {
      if (confirmAction === 'incoming') {
        await incomingLinksService.clearAll();
        showToast('Cleared all captured incoming links', 'info');
      } else {
        await scanService.clearHistory();
        showToast('Cleared all scan history', 'info');
        const prof = await profileService.getProfile();
        setProfile(prof);
      }
      setConfirmAction(null);
    } catch {
      showToast('Failed to execute cleanup', 'error');
    } finally {
      setClearing(false);
    }
  };

  if (loading) {
    return (
      <div className="space-y-6">
        <PageHeader eyebrow="Workspace Administration" title="Profile & Defense Settings" />
        <LoadingSkeleton rows={4} />
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Workspace Administration"
        title="Profile & Defense Settings"
        description="Manage operator credentials, notification behavior, appearance preferences, and local privacy controls."
        actions={
          <CyberButton variant="secondary" size="sm" onClick={logout}>
            <LogOut className="h-3.5 w-3.5" /> Sign Out
          </CyberButton>
        }
      />

      <CyberCard className="flex flex-wrap items-center justify-between gap-4 border-l-4 border-l-sky-600">
        <div className="flex items-center gap-4">
          <div className="flex h-14 w-14 items-center justify-center rounded-2xl bg-gradient-to-br from-sky-600 to-navy-900 text-xl font-black text-white shadow-sm">
            {(profile?.name || 'U').charAt(0).toUpperCase()}
          </div>
          <div>
            <h2 className="text-lg font-extrabold text-navy-950 dark:text-white">{profile?.name}</h2>
            <div className="text-sm text-slate-500 dark:text-slate-400">{profile?.email}</div>
            <div className="mt-1 inline-flex items-center gap-1.5 text-xs font-semibold text-sky-600 dark:text-sky-400">
              <CheckCircle2 className="h-3.5 w-3.5" />
              Active Security Operator &bull; Member since {profile?.member_since || '2026'}
            </div>
          </div>
        </div>
      </CyberCard>

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
        <StatTile
          label="Lifetime Scans"
          value={profile?.total_scans ?? 0}
          subtext="Account telemetry"
          icon={<ShieldCheck className="h-4.5 w-4.5" />}
          tone="blue"
        />
        <StatTile
          label="Verified Safe"
          value={profile?.safe_scans ?? 0}
          subtext="Legitimate links"
          icon={<CheckCircle2 className="h-4.5 w-4.5" />}
          tone="safe"
        />
        <StatTile
          label="Threats Blocked"
          value={profile?.threat_scans ?? 0}
          subtext="Suspicious / phishing"
          icon={<Lock className="h-4.5 w-4.5" />}
          tone="danger"
        />
      </div>

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        <CyberCard className="space-y-5">
          <div className="flex items-center gap-2 border-b border-slate-100 pb-3 dark:border-[#182840]">
            <User className="h-4.5 w-4.5 text-sky-600 dark:text-sky-400" />
            <h2 className="text-base font-extrabold text-navy-950 dark:text-white">Account Identity</h2>
          </div>
          <form onSubmit={handleSaveProfile} className="space-y-4">
            <div>
              <label className="mb-1.5 block text-xs font-bold uppercase tracking-wider text-slate-500 dark:text-slate-400">
                Full Name
              </label>
              <div className="relative">
                <User className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
                <input
                  type="text"
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                  className="w-full rounded-xl border border-slate-200/90 bg-slate-50 py-2.5 pl-10 pr-4 text-sm text-navy-950 outline-none focus:border-sky-500 focus:ring-4 focus:ring-sky-500/10 dark:border-[#1E2E48] dark:bg-[#08101D] dark:text-white"
                />
              </div>
            </div>
            <div>
              <label className="mb-1.5 block text-xs font-bold uppercase tracking-wider text-slate-500 dark:text-slate-400">
                Email Address
              </label>
              <div className="relative">
                <Mail className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
                <input
                  type="email"
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  className="w-full rounded-xl border border-slate-200/90 bg-slate-50 py-2.5 pl-10 pr-4 text-sm text-navy-950 outline-none focus:border-sky-500 focus:ring-4 focus:ring-sky-500/10 dark:border-[#1E2E48] dark:bg-[#08101D] dark:text-white"
                />
              </div>
            </div>
            <CyberButton type="submit" loading={savingProfile}>
              Save Profile Changes
            </CyberButton>
          </form>
        </CyberCard>

        <CyberCard className="space-y-4">
          <div className="flex items-center gap-2 border-b border-slate-100 pb-3 dark:border-[#182840]">
            <Sliders className="h-4.5 w-4.5 text-sky-600 dark:text-sky-400" />
            <h2 className="text-base font-extrabold text-navy-950 dark:text-white">Defense &amp; UI Preferences</h2>
          </div>

          <div className="space-y-3">
            {[
              {
                key: 'notifications_enabled' as const,
                icon: Bell,
                title: 'Threat Alert Notifications',
                desc: 'Generate security notifications whenever suspicious or phishing links are detected.',
                active: settings.notifications_enabled,
              },
              {
                key: 'auto_scan_clipboard' as const,
                icon: ClipboardCheck,
                title: 'Clipboard & Universal Paste Detection',
                desc: 'Automatically recognize URLs vs. full SMS/WhatsApp messages inside Universal Scanner.',
                active: settings.auto_scan_clipboard,
              },
              {
                key: 'dark_mode_enabled' as const,
                icon: isDark ? Moon : Sun,
                title: 'Dark SOC Interface Theme',
                desc: 'Switch between clean daylight white/blue surfaces and deep navy SOC dark mode.',
                active: settings.dark_mode_enabled,
              },
            ].map((pref) => {
              const Icon = pref.icon;
              return (
                <div
                  key={pref.key}
                  className="flex items-center justify-between gap-4 rounded-xl border border-slate-200/80 bg-slate-50/70 p-3.5 dark:border-[#1E2E48] dark:bg-[#08101D]"
                >
                  <div className="flex items-start gap-3">
                    <div className="mt-0.5 flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-sky-50 text-sky-600 dark:bg-sky-500/15 dark:text-sky-400">
                      <Icon className="h-4 w-4" />
                    </div>
                    <div>
                      <div className="text-sm font-bold text-navy-950 dark:text-white">{pref.title}</div>
                      <div className="mt-0.5 text-xs text-slate-500 dark:text-slate-400">{pref.desc}</div>
                    </div>
                  </div>
                  <button
                    type="button"
                    role="switch"
                    aria-label={pref.title}
                    aria-checked={pref.active}
                    disabled={savingPrefKey === pref.key}
                    onClick={() => toggleSetting(pref.key)}
                    className={`relative h-6 w-11 shrink-0 rounded-full transition-colors ${
                      pref.active ? 'bg-sky-600' : 'bg-slate-300 dark:bg-slate-700'
                    }`}
                  >
                    <span
                      className={`absolute top-0.5 h-5 w-5 rounded-full bg-white shadow transition-transform ${
                        pref.active ? 'left-5' : 'left-0.5'
                      }`}
                    />
                  </button>
                </div>
              );
            })}
          </div>
        </CyberCard>
      </div>

      <CyberCard className="space-y-4">
        <div className="flex items-center gap-2 border-b border-slate-100 pb-3 dark:border-[#182840]">
          <ShieldCheck className="h-4.5 w-4.5 text-emerald-600 dark:text-emerald-400" />
          <h2 className="text-base font-extrabold text-navy-950 dark:text-white">
            Privacy &amp; Security Monitoring Controls
          </h2>
        </div>
        <p className="text-sm leading-relaxed text-slate-500 dark:text-slate-400">
          Incoming Links Monitoring captures only extracted HTTP/HTTPS URLs and source app names. Complete private messages are never archived unless you run an explicit message scan.
        </p>
        <div className="flex flex-wrap gap-3">
          <CyberButton variant="secondary" onClick={() => setConfirmAction('incoming')}>
            <Trash2 className="h-4 w-4 text-rose-500" /> Clear Incoming Queue
          </CyberButton>
          <CyberButton variant="danger" onClick={() => setConfirmAction('history')}>
            <Trash2 className="h-4 w-4" /> Clear Scan History
          </CyberButton>
        </div>
      </CyberCard>

      <ConfirmDialog
        open={Boolean(confirmAction)}
        title={confirmAction === 'incoming' ? 'Clear Incoming Links Queue' : 'Clear All Scan History'}
        message={
          confirmAction === 'incoming'
            ? 'Permanently delete all captured incoming notification URLs synced from Android?'
            : 'Permanently delete every URL and message scan record in your LinkSafe AI history?'
        }
        confirmLabel="Clear Data"
        loading={clearing}
        onCancel={() => setConfirmAction(null)}
        onConfirm={handlePrivacyClear}
      />
    </div>
  );
}
