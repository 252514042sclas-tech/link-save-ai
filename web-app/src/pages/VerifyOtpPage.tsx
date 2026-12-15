import React, { useEffect, useRef, useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { ArrowLeft, RefreshCw, ShieldCheck, Timer } from 'lucide-react';
import { AuthShell } from '../components/AuthShell';
import { CyberButton } from '../components/ui';
import { authService } from '../services/authService';
import { extractApiError } from '../services/apiClient';
import { useToast } from '../store/ToastContext';

export function VerifyOtpPage() {
  const navigate = useNavigate();
  const location = useLocation();
  const { showToast } = useToast();

  const navState = location.state as { email?: string; cooldown?: number; infoMessage?: string } | null;
  const email = navState?.email || '';

  const [digits, setDigits] = useState<string[]>(['', '', '', '', '', '']);
  const [cooldown, setCooldown] = useState<number>(navState?.cooldown ?? 60);
  const [infoMessage, setInfoMessage] = useState<string>(
    navState?.infoMessage || (email ? `Enter the 6-digit verification OTP sent to ${email}.` : '')
  );
  const [loading, setLoading] = useState(false);
  const [resending, setResending] = useState(false);
  const [error, setError] = useState('');

  const inputRefs = useRef<Array<HTMLInputElement | null>>([]);

  useEffect(() => {
    if (!email) {
      navigate('/forgot-password', { replace: true });
    } else {
      inputRefs.current[0]?.focus();
    }
  }, [email, navigate]);

  useEffect(() => {
    if (cooldown <= 0) return;
    const timer = window.setTimeout(() => setCooldown((c) => Math.max(0, c - 1)), 1000);
    return () => window.clearTimeout(timer);
  }, [cooldown]);

  const handleDigitChange = (idx: number, raw: string) => {
    setError('');
    const clean = raw.replace(/\D/g, '');
    if (!clean) {
      setDigits((prev) => {
        const next = [...prev];
        next[idx] = '';
        return next;
      });
      return;
    }

    if (clean.length > 1) {
      const next = [...digits];
      let cursor = idx;
      for (const ch of clean) {
        if (cursor < 6) {
          next[cursor] = ch;
          cursor++;
        }
      }
      setDigits(next);
      inputRefs.current[Math.min(cursor, 5)]?.focus();
      return;
    }

    setDigits((prev) => {
      const next = [...prev];
      next[idx] = clean;
      return next;
    });
    if (idx < 5) {
      inputRefs.current[idx + 1]?.focus();
    }
  };

  const handleKeyDown = (idx: number, e: React.KeyboardEvent<HTMLInputElement>) => {
    if (e.key === 'Backspace' && !digits[idx] && idx > 0) {
      setDigits((prev) => {
        const next = [...prev];
        next[idx - 1] = '';
        return next;
      });
      inputRefs.current[idx - 1]?.focus();
    }
  };

  const handlePaste = (e: React.ClipboardEvent) => {
    const pasted = e.clipboardData.getData('text').replace(/\D/g, '').slice(0, 6);
    if (pasted.length > 0) {
      e.preventDefault();
      const next = ['', '', '', '', '', ''];
      for (let i = 0; i < pasted.length; i++) next[i] = pasted[i];
      setDigits(next);
      inputRefs.current[Math.min(pasted.length, 5)]?.focus();
    }
  };

  const handleVerify = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    const otp = digits.join('');
    if (otp.length !== 6) {
      setError('Please enter all 6 digits of your OTP.');
      return;
    }
    setLoading(true);
    try {
      const res = await authService.verifyOtp(email, otp);
      showToast('OTP verified! Please set your new password.', 'success');
      navigate('/reset-password', {
        replace: true,
        state: {
          email: res.email || email,
          resetGrant: res.reset_grant,
        },
      });
    } catch (err) {
      setError(extractApiError(err, 'Invalid or expired OTP.'));
    } finally {
      setLoading(false);
    }
  };

  const handleResend = async () => {
    if (cooldown > 0 || resending) return;
    setError('');
    setResending(true);
    try {
      const res = await authService.forgotPassword(email);
      setDigits(['', '', '', '', '', '']);
      setCooldown(res.resend_cooldown_seconds ?? 60);
      setInfoMessage('A new 6-digit verification code was sent to your Gmail. Previous codes are now invalid.');
      showToast('New OTP sent to your Gmail inbox.', 'success');
      inputRefs.current[0]?.focus();
    } catch (err) {
      setError(extractApiError(err, 'Unable to resend OTP right now.'));
    } finally {
      setResending(false);
    }
  };

  return (
    <AuthShell
      title="Verify 6-Digit OTP"
      subtitle={`Check ${email} for your 10-minute verification code.`}
      footer={
        <Link
          to="/forgot-password"
          className="inline-flex items-center gap-1.5 text-sm font-bold text-sky-600 hover:underline dark:text-sky-400"
        >
          <ArrowLeft className="h-4 w-4" /> Change Email Address
        </Link>
      }
    >
      {infoMessage && !error && (
        <div className="mb-4 rounded-xl border border-sky-200 bg-sky-50 px-3.5 py-2.5 text-xs font-medium leading-relaxed text-sky-800 dark:border-sky-500/30 dark:bg-sky-500/15 dark:text-sky-200">
          {infoMessage}
        </div>
      )}

      {error && (
        <div className="mb-4 rounded-xl border border-rose-200 bg-rose-50 px-3.5 py-2.5 text-sm font-medium text-rose-700 dark:border-rose-500/30 dark:bg-rose-500/15 dark:text-rose-300">
          {error}
        </div>
      )}

      <form onSubmit={handleVerify} className="space-y-5">
        <div>
          <label className="mb-2 block text-xs font-bold uppercase tracking-wider text-slate-500 dark:text-slate-400">
            6-Digit Verification Code
          </label>
          <div className="grid grid-cols-6 gap-2" onPaste={handlePaste}>
            {digits.map((digit, idx) => (
              <input
                key={idx}
                ref={(el) => {
                  inputRefs.current[idx] = el;
                }}
                type="text"
                inputMode="numeric"
                maxLength={1}
                value={digit}
                onFocus={(e) => e.currentTarget.select()}
                onChange={(e) => handleDigitChange(idx, e.target.value)}
                onKeyDown={(e) => handleKeyDown(idx, e)}
                aria-label={`OTP digit ${idx + 1}`}
                className="h-12 w-full rounded-xl border border-slate-200/90 bg-slate-50 text-center font-mono text-lg font-extrabold text-navy-950 outline-none focus:border-sky-500 focus:ring-4 focus:ring-sky-500/15 dark:border-[#1E2E48] dark:bg-[#08101D] dark:text-white"
              />
            ))}
          </div>
        </div>

        <CyberButton type="submit" loading={loading} disabled={digits.join('').length !== 6} size="lg" className="w-full">
          <ShieldCheck className="h-4 w-4" />
          Verify OTP
        </CyberButton>

        <div className="flex items-center justify-center pt-1 text-xs font-semibold">
          {cooldown > 0 ? (
            <span className="inline-flex items-center gap-1.5 text-slate-500 dark:text-slate-400">
              <Timer className="h-3.5 w-3.5" />
              Resend OTP in {cooldown}s
            </span>
          ) : (
            <button
              type="button"
              onClick={handleResend}
              disabled={resending}
              className="inline-flex items-center gap-1.5 text-sky-600 hover:underline disabled:opacity-50 dark:text-sky-400"
            >
              <RefreshCw className="h-3.5 w-3.5" />
              {resending ? 'Sending OTP...' : 'Resend OTP'}
            </button>
          )}
        </div>
      </form>
    </AuthShell>
  );
}
