import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { ArrowLeft, Mail } from 'lucide-react';
import { AuthShell } from '../components/AuthShell';
import { CyberButton } from '../components/ui';
import { authService } from '../services/authService';
import { useToast } from '../store/ToastContext';

export function ForgotPasswordPage() {
  const navigate = useNavigate();
  const { showToast } = useToast();
  const [email, setEmail] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    if (!email.trim()) {
      setError('Please enter your email address.');
      return;
    }
    setLoading(true);
    try {
      const res = await authService.forgotPassword(email.trim());
      showToast(res.message || '6-digit verification OTP sent to your Gmail inbox.', 'success');
      navigate('/verify-otp', {
        state: {
          email: email.trim(),
          cooldown: res.resend_cooldown_seconds ?? 60,
          infoMessage: res.message,
        },
      });
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Unable to process recovery request.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <AuthShell
      title="Forgot Password?"
      subtitle="Enter your registered Gmail address to receive a 6-digit verification code."
      footer={
        <Link
          to="/login"
          className="inline-flex items-center gap-1.5 text-sm font-bold text-sky-600 hover:underline dark:text-sky-400"
        >
          <ArrowLeft className="h-4 w-4" /> Back to Sign In
        </Link>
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

        <CyberButton type="submit" loading={loading} size="lg" className="w-full">
          Send OTP
        </CyberButton>
      </form>
    </AuthShell>
  );
}
