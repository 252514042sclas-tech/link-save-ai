import React, { useMemo, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Check, Eye, EyeOff, Lock, Mail, User } from 'lucide-react';
import { AuthShell } from '../components/AuthShell';
import { CyberButton } from '../components/ui';
import { authService } from '../services/authService';
import { useAuth } from '../store/AuthContext';
import { useToast } from '../store/ToastContext';

export function RegisterPage() {
  const navigate = useNavigate();
  const { setAuthSession } = useAuth();
  const { showToast } = useToast();

  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [showPw, setShowPw] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const rules = useMemo(
    () => [
      { label: 'At least 8 characters', ok: password.length >= 8 },
      { label: 'Contains uppercase letter', ok: /[A-Z]/.test(password) },
      { label: 'Contains lowercase letter', ok: /[a-z]/.test(password) },
      { label: 'Contains a number', ok: /[0-9]/.test(password) },
      { label: 'Passwords match', ok: password.length > 0 && password === confirmPassword },
    ],
    [password, confirmPassword]
  );

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    if (!name.trim() || !email.trim()) {
      setError('Name and email are required.');
      return;
    }
    if (!rules.every((r) => r.ok)) {
      setError('Please meet all password requirements.');
      return;
    }

    setLoading(true);
    try {
      const data = await authService.register(name.trim(), email.trim(), password);
      setAuthSession(data.user, data.token);
      showToast('Account created successfully!', 'success');
      navigate('/dashboard', { replace: true });
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Registration failed. Try a different email.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <AuthShell
      title="Create Security Account"
      subtitle="Join LinkSafe AI to scan URLs, monitor incoming notifications, and inspect threat forensics."
      footer={
        <p className="text-sm text-slate-500 dark:text-slate-400">
          Already have an account?{' '}
          <Link to="/login" className="font-bold text-sky-600 hover:underline dark:text-sky-400">
            Sign In
          </Link>
        </p>
      }
    >
      {error && (
        <div className="mb-4 rounded-xl border border-rose-200 bg-rose-50 px-3.5 py-2.5 text-sm font-medium text-rose-700 dark:border-rose-500/30 dark:bg-rose-500/15 dark:text-rose-300">
          {error}
        </div>
      )}

      <form onSubmit={handleSubmit} className="space-y-4">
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
              placeholder="Alex Morgan"
              required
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
              placeholder="name@company.com"
              required
              className="w-full rounded-xl border border-slate-200/90 bg-slate-50 py-2.5 pl-10 pr-4 text-sm text-navy-950 outline-none focus:border-sky-500 focus:ring-4 focus:ring-sky-500/10 dark:border-[#1E2E48] dark:bg-[#08101D] dark:text-white"
            />
          </div>
        </div>

        <div>
          <label className="mb-1.5 block text-xs font-bold uppercase tracking-wider text-slate-500 dark:text-slate-400">
            Password
          </label>
          <div className="relative">
            <Lock className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
            <input
              type={showPw ? 'text' : 'password'}
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="Strong password"
              required
              className="w-full rounded-xl border border-slate-200/90 bg-slate-50 py-2.5 pl-10 pr-10 text-sm text-navy-950 outline-none focus:border-sky-500 focus:ring-4 focus:ring-sky-500/10 dark:border-[#1E2E48] dark:bg-[#08101D] dark:text-white"
            />
            <button
              type="button"
              onClick={() => setShowPw((v) => !v)}
              aria-label={showPw ? 'Hide password' : 'Show password'}
              className="absolute right-3 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-600 dark:hover:text-slate-200"
            >
              {showPw ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
            </button>
          </div>
        </div>

        <div>
          <label className="mb-1.5 block text-xs font-bold uppercase tracking-wider text-slate-500 dark:text-slate-400">
            Confirm Password
          </label>
          <div className="relative">
            <Lock className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
            <input
              type={showPw ? 'text' : 'password'}
              value={confirmPassword}
              onChange={(e) => setConfirmPassword(e.target.value)}
              placeholder="Re-enter password"
              required
              className="w-full rounded-xl border border-slate-200/90 bg-slate-50 py-2.5 pl-10 pr-4 text-sm text-navy-950 outline-none focus:border-sky-500 focus:ring-4 focus:ring-sky-500/10 dark:border-[#1E2E48] dark:bg-[#08101D] dark:text-white"
            />
          </div>
        </div>

        <div className="space-y-1.5 rounded-xl border border-slate-200/80 bg-slate-50/80 p-3 dark:border-[#1E2E48] dark:bg-[#08101D]">
          {rules.map((r) => (
            <div
              key={r.label}
              className={`flex items-center gap-2 text-xs ${
                r.ok ? 'font-semibold text-emerald-600 dark:text-emerald-400' : 'text-slate-500 dark:text-slate-400'
              }`}
            >
              <Check className={`h-3.5 w-3.5 ${r.ok ? 'opacity-100' : 'opacity-30'}`} />
              <span>{r.label}</span>
            </div>
          ))}
        </div>

        <CyberButton type="submit" loading={loading} size="lg" className="w-full">
          Create Account
        </CyberButton>
      </form>
    </AuthShell>
  );
}
