import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { ArrowRight, Eye, EyeOff, Lock, Mail } from 'lucide-react';
import { AuthShell } from '../components/AuthShell';
import { CyberButton } from '../components/ui';
import { authService } from '../services/authService';
import { useAuth } from '../store/AuthContext';
import { useToast } from '../store/ToastContext';

export function LoginPage() {
  const navigate = useNavigate();
  const { setAuthSession } = useAuth();
  const { showToast } = useToast();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPw, setShowPw] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    if (!email.trim() || !password) {
      setError('Please enter both email and password.');
      return;
    }
    setLoading(true);
    try {
      const data = await authService.login(email.trim(), password);
      setAuthSession(data.user, data.token);
      showToast('Welcome back to LinkSafe AI!', 'success');
      navigate('/dashboard', { replace: true });
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Invalid email or password.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <AuthShell
      title="Welcome Back"
      subtitle="Sign in to access your real-time phishing intelligence workspace."
      footer={
        <p className="text-sm text-slate-500 dark:text-slate-400">
          Don&apos;t have an account?{' '}
          <Link to="/register" className="font-bold text-sky-600 hover:underline dark:text-sky-400">
            Create Account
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
          <div className="mb-1.5 flex items-center justify-between">
            <label className="text-xs font-bold uppercase tracking-wider text-slate-500 dark:text-slate-400">
              Password
            </label>
            <Link to="/forgot-password" className="text-xs font-bold text-sky-600 hover:underline dark:text-sky-400">
              Forgot Password?
            </Link>
          </div>
          <div className="relative">
            <Lock className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
            <input
              type={showPw ? 'text' : 'password'}
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="Enter your password"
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

        <CyberButton type="submit" loading={loading} size="lg" className="w-full">
          Sign In <ArrowRight className="h-4 w-4" />
        </CyberButton>
      </form>
    </AuthShell>
  );
}
