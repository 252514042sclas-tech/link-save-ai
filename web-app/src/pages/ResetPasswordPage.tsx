import React, { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { ArrowLeft, CheckCircle2, Eye, EyeOff, Lock } from 'lucide-react';
import { AuthShell } from '../components/AuthShell';
import { CyberButton } from '../components/ui';
import { authService } from '../services/authService';
import { extractApiError } from '../services/apiClient';
import { useToast } from '../store/ToastContext';

export function ResetPasswordPage() {
  const navigate = useNavigate();
  const location = useLocation();
  const { showToast } = useToast();

  const navState = location.state as {
    email?: string;
    resetGrant?: string;
  } | null;
  const verifiedEmail = navState?.email || '';
  const resetGrant = navState?.resetGrant || '';
  const hasGrant = Boolean(verifiedEmail && resetGrant);

  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [showNew, setShowNew] = useState(false);
  const [showConfirm, setShowConfirm] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const checks = {
    length: newPassword.length >= 8,
    upper: /[A-Z]/.test(newPassword),
    lower: /[a-z]/.test(newPassword),
    digit: /[0-9]/.test(newPassword),
    special: /[!@#$%^&*?_-]/.test(newPassword),
  };
  const passedCount = Object.values(checks).filter(Boolean).length;
  const isStrong = passedCount === 5;

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    if (!hasGrant) {
      setError('OTP verification session missing or expired. Please start from Forgot Password.');
      return;
    }
    if (!isStrong) {
      setError('Password must have 8+ chars, uppercase, lowercase, number, and special character (!@#$%^&*?_-).');
      return;
    }
    if (newPassword !== confirmPassword) {
      setError('Passwords do not match.');
      return;
    }

    setLoading(true);
    try {
      await authService.resetPassword(verifiedEmail, resetGrant, newPassword);
      showToast('Password updated! Please sign in with your new credentials.', 'success');
      navigate('/login', { replace: true });
    } catch (err) {
      setError(extractApiError(err, 'Unable to update password. Please verify a fresh OTP.'));
    } finally {
      setLoading(false);
    }
  };

  return (
    <AuthShell
      title="Set New Password"
      subtitle={
        verifiedEmail
          ? `Gmail OTP verified for ${verifiedEmail}. Choose a strong new password.`
          : 'Verify your Gmail OTP first before setting a new password.'
      }
      footer={
        <Link
          to="/login"
          className="inline-flex items-center gap-1.5 text-sm font-bold text-sky-600 hover:underline dark:text-sky-400"
        >
          <ArrowLeft className="h-4 w-4" /> Back to Sign In
        </Link>
      }
    >
      {hasGrant ? (
        <div className="mb-4 flex items-center gap-2 rounded-xl border border-emerald-200 bg-emerald-50 px-3.5 py-2.5 text-xs font-semibold text-emerald-700 dark:border-emerald-500/30 dark:bg-emerald-500/15 dark:text-emerald-300">
          <CheckCircle2 className="h-4 w-4 shrink-0" />
          Gmail OTP Verified &bull; {verifiedEmail}
        </div>
      ) : (
        <div className="mb-4 rounded-xl border border-amber-200 bg-amber-50 px-3.5 py-3 text-xs font-medium text-amber-800 dark:border-amber-500/30 dark:bg-amber-500/15 dark:text-amber-300">
          OTP verification is required before resetting your password.{' '}
          <Link to="/forgot-password" className="font-bold underline">
            Request Gmail OTP &rarr;
          </Link>
        </div>
      )}

      {error && (
        <div className="mb-4 rounded-xl border border-rose-200 bg-rose-50 px-3.5 py-2.5 text-sm font-medium text-rose-700 dark:border-rose-500/30 dark:bg-rose-500/15 dark:text-rose-300">
          {error}
        </div>
      )}

      <form onSubmit={handleSubmit} className="space-y-4">
        <div>
          <label className="mb-1.5 block text-xs font-bold uppercase tracking-wider text-slate-500 dark:text-slate-400">
            New Password
          </label>
          <div className="relative">
            <Lock className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
            <input
              type={showNew ? 'text' : 'password'}
              value={newPassword}
              onChange={(e) => setNewPassword(e.target.value)}
              placeholder="Create strong password"
              disabled={!hasGrant}
              required
              className="w-full rounded-xl border border-slate-200/90 bg-slate-50 py-2.5 pl-10 pr-10 text-sm text-navy-950 outline-none focus:border-sky-500 focus:ring-4 focus:ring-sky-500/10 disabled:opacity-50 dark:border-[#1E2E48] dark:bg-[#08101D] dark:text-white"
            />
            <button
              type="button"
              onClick={() => setShowNew((v) => !v)}
              aria-label={showNew ? 'Hide password' : 'Show password'}
              className="absolute right-3 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-600 dark:hover:text-slate-200"
            >
              {showNew ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
            </button>
          </div>
          {newPassword && (
            <div className="mt-2 space-y-1">
              <div className="flex gap-1">
                {[1, 2, 3, 4, 5].map((n) => (
                  <div
                    key={n}
                    className={`h-1.5 flex-1 rounded-full ${
                      passedCount >= n
                        ? passedCount === 5
                          ? 'bg-emerald-500'
                          : passedCount >= 3
                          ? 'bg-amber-500'
                          : 'bg-rose-500'
                        : 'bg-slate-200 dark:bg-[#1E2E48]'
                    }`}
                  />
                ))}
              </div>
              <p className="text-[11px] text-slate-500 dark:text-slate-400">
                Requires 8+ chars, uppercase, lowercase, number, and symbol (!@#$%^&*?_-).
              </p>
            </div>
          )}
        </div>

        <div>
          <label className="mb-1.5 block text-xs font-bold uppercase tracking-wider text-slate-500 dark:text-slate-400">
            Confirm New Password
          </label>
          <div className="relative">
            <Lock className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
            <input
              type={showConfirm ? 'text' : 'password'}
              value={confirmPassword}
              onChange={(e) => setConfirmPassword(e.target.value)}
              placeholder="Re-enter new password"
              disabled={!hasGrant}
              required
              className="w-full rounded-xl border border-slate-200/90 bg-slate-50 py-2.5 pl-10 pr-10 text-sm text-navy-950 outline-none focus:border-sky-500 focus:ring-4 focus:ring-sky-500/10 disabled:opacity-50 dark:border-[#1E2E48] dark:bg-[#08101D] dark:text-white"
            />
            <button
              type="button"
              onClick={() => setShowConfirm((v) => !v)}
              aria-label={showConfirm ? 'Hide password' : 'Show password'}
              className="absolute right-3 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-600 dark:hover:text-slate-200"
            >
              {showConfirm ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
            </button>
          </div>
        </div>

        <CyberButton type="submit" loading={loading} disabled={!hasGrant || !isStrong || !confirmPassword} size="lg" className="w-full">
          Update Password
        </CyberButton>
      </form>
    </AuthShell>
  );
}
