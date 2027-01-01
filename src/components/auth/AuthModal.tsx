'use client';

import React, { useEffect, useRef, useState } from 'react';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import {
  X,
  Sparkles,
  Mail,
  Lock,
  User,
  ArrowLeft,
  CheckCircle2,
  AlertCircle,
  Loader2,
  ShieldCheck,
  Eye,
  EyeOff,
  KeyRound,
  Fingerprint,
} from 'lucide-react';
import { useAuth } from './AuthContext';

function passwordScore(pw: string): { label: string; score: number; color: string } {
  if (!pw) return { label: '', score: 0, color: 'bg-slate-700' };
  let s = 0;
  if (pw.length >= 8) s++;
  if (/[A-Z]/.test(pw)) s++;
  if (/[a-z]/.test(pw)) s++;
  if (/\d/.test(pw)) s++;
  if (/[^A-Za-z0-9]/.test(pw)) s++;
  if (s <= 2) return { label: 'Weak', score: 33, color: 'bg-rose-400' };
  if (s <= 3) return { label: 'Fair', score: 66, color: 'bg-amber-400' };
  return { label: 'Strong', score: 100, color: 'bg-emerald-400' };
}

function AnimatedCheckmark({ title, subtitle }: { title: string; subtitle: string }) {
  return (
    <div className="py-6 text-center space-y-4 lg-view-swap">
      <div className="w-16 h-16 mx-auto rounded-full bg-emerald-500/15 border border-emerald-400/40 flex items-center justify-center shadow-[0_0_32px_-4px_rgba(16,185,129,0.5)]">
        <svg viewBox="0 0 24 24" className="w-8 h-8 text-emerald-300" fill="none" stroke="currentColor" strokeWidth="2.6" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
          <path d="M5 13l4 4L19 7" className="lg-check-draw" />
        </svg>
      </div>
      <div className="space-y-1">
        <h3 className="text-xl font-bold text-white">{title}</h3>
        <p className="text-xs text-slate-300">{subtitle}</p>
      </div>
    </div>
  );
}

export function AuthModal() {
  const router = useRouter();
  const {
    modalOpen,
    modalView,
    modalBanner,
    authConfig,
    closeAuthModal,
    setModalView,
    setModalBanner,
    completeAuth,
  } = useAuth();

  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [acceptTerms, setAcceptTerms] = useState(false);
  const [rememberMe, setRememberMe] = useState(true);
  const [otpDigits, setOtpDigits] = useState<string[]>(['', '', '', '', '', '']);
  const [showPwd, setShowPwd] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [info, setInfo] = useState<string | null>(null);
  const [shakeOtp, setShakeOtp] = useState(false);
  const [successOverlay, setSuccessOverlay] = useState<{ title: string; subtitle: string } | null>(null);
  const [cooldown, setCooldown] = useState(0);
  const [otpExpirySec, setOtpExpirySec] = useState(0);
  const [otpPurpose, setOtpPurpose] = useState<'SIGNUP_VERIFY' | 'LOGIN_OTP' | 'PASSWORD_RESET'>('SIGNUP_VERIFY');
  const [otpDeliveryPending, setOtpDeliveryPending] = useState(false);
  const [emailDomainWarning, setEmailDomainWarning] = useState<string | null>(null);

  const digitRefs = useRef<Array<HTMLInputElement | null>>([]);
  const otpCode = otpDigits.join('');

  async function postAuthJson(url: string, body: Record<string, unknown>) {
    const controller = new AbortController();
    const timer = window.setTimeout(() => controller.abort(), 14000);
    try {
      const res = await fetch(url, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        credentials: 'same-origin',
        body: JSON.stringify(body),
        signal: controller.signal,
      });
      const text = await res.text();
      let data: Record<string, any> = {};
      if (text) {
        try {
          data = JSON.parse(text);
        } catch {
          data = { detail: res.ok ? 'Unexpected server response.' : `Server returned HTTP ${res.status}.` };
        }
      }
      return { res, data };
    } finally {
      window.clearTimeout(timer);
    }
  }

  useEffect(() => {
    if (!modalOpen) return;
    router.prefetch('/dashboard');
    if (!authConfig.email_delivery_enabled || !authConfig.email_delivery_configured) return;
    let active = true;
    fetch('/api/auth/email-health', { cache: 'no-store' })
      .then((r) => (r.ok ? r.json() : null))
      .then((data) => {
        if (!active || !data) return;
        if (data.sender_domain_verified === false && data.detail) {
          setEmailDomainWarning(String(data.detail));
        } else {
          setEmailDomainWarning(null);
        }
      })
      .catch(() => {
        // Non-blocking diagnostic check
      });
    return () => {
      active = false;
    };
  }, [modalOpen, authConfig.email_delivery_enabled, authConfig.email_delivery_configured, router]);

  useEffect(() => {
    if (cooldown <= 0) return;
    const t = window.setTimeout(() => setCooldown((c) => Math.max(0, c - 1)), 1000);
    return () => window.clearTimeout(t);
  }, [cooldown]);

  useEffect(() => {
    if (otpExpirySec <= 0) return;
    const t = window.setTimeout(() => setOtpExpirySec((c) => Math.max(0, c - 1)), 1000);
    return () => window.clearTimeout(t);
  }, [otpExpirySec]);

  useEffect(() => {
    setError(null);
    setInfo(null);
    setSuccessOverlay(null);
  }, [modalView, modalOpen]);

  useEffect(() => {
    if (modalOpen && (modalView === 'verify-otp' || modalView === 'reset-password')) {
      window.setTimeout(() => digitRefs.current[0]?.focus(), 80);
    }
  }, [modalOpen, modalView]);

  if (!modalOpen) return null;

  const strength = passwordScore(password);

  const triggerOtpShake = () => {
    setShakeOtp(false);
    window.requestAnimationFrame(() => {
      setShakeOtp(true);
      window.setTimeout(() => setShakeOtp(false), 450);
    });
  };

  const resetOtpBoxes = () => setOtpDigits(['', '', '', '', '', '']);

  const handleDigitChange = (idx: number, raw: string) => {
    const clean = raw.replace(/\D/g, '');
    if (!clean) {
      setOtpDigits((prev) => {
        const next = [...prev];
        next[idx] = '';
        return next;
      });
      return;
    }
    if (clean.length > 1) {
      const sliced = clean.slice(0, 6).split('');
      setOtpDigits((prev) => {
        const next = [...prev];
        for (let i = 0; i < 6; i++) next[i] = sliced[i] || '';
        return next;
      });
      digitRefs.current[Math.min(5, sliced.length - 1)]?.focus();
      return;
    }
    setOtpDigits((prev) => {
      const next = [...prev];
      next[idx] = clean;
      return next;
    });
    if (idx < 5) {
      digitRefs.current[idx + 1]?.focus();
    }
  };

  const handleDigitKeyDown = (idx: number, e: React.KeyboardEvent<HTMLInputElement>) => {
    if (e.key === 'Backspace' && !otpDigits[idx] && idx > 0) {
      digitRefs.current[idx - 1]?.focus();
    } else if (e.key === 'ArrowLeft' && idx > 0) {
      digitRefs.current[idx - 1]?.focus();
    } else if (e.key === 'ArrowRight' && idx < 5) {
      digitRefs.current[idx + 1]?.focus();
    }
  };

  const handleDigitPaste = (e: React.ClipboardEvent<HTMLInputElement>) => {
    const pasted = e.clipboardData.getData('text').replace(/\D/g, '').slice(0, 6);
    if (!pasted) return;
    e.preventDefault();
    const arr = pasted.split('');
    setOtpDigits([arr[0] || '', arr[1] || '', arr[2] || '', arr[3] || '', arr[4] || '', arr[5] || '']);
    digitRefs.current[Math.min(5, pasted.length - 1)]?.focus();
  };

  const handleRegister = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setInfo(null);
    if (password !== confirmPassword) {
      setError('Passwords do not match.');
      return;
    }
    if (!acceptTerms) {
      setError('Please accept the Terms of Service and Privacy Policy.');
      return;
    }
    setSubmitting(true);
    try {
      const { res, data } = await postAuthJson('/api/auth/register', {
        full_name: fullName,
        email,
        password,
        confirm_password: confirmPassword,
        accept_terms: acceptTerms,
      });
      if (!res.ok) {
        setError(data?.detail || 'Registration failed.');
        return;
      }
      // Instant password signup without OTP when AUTH_REQUIRE_EMAIL_OTP=false
      if (data?.requires_otp === false && data?.user) {
        const ranPending = completeAuth(data.user);
        if (!ranPending) {
          router.push('/dashboard');
        }
        return;
      }
      const isPendingDelivery =
        (data?.email_accepted !== true && data?.email_delivered === false) ||
        data?.code === 'EMAIL_DOMAIN_NOT_VERIFIED' ||
        data?.code === 'PENDING_EMAIL_CONFIG';
      setOtpPurpose('SIGNUP_VERIFY');
      setOtpDeliveryPending(isPendingDelivery);
      resetOtpBoxes();
      setCooldown(typeof data?.resend_cooldown_seconds === 'number' ? data.resend_cooldown_seconds : authConfig.otp_resend_cooldown_seconds);
      setOtpExpirySec((data?.otp_expiry_minutes || authConfig.otp_expiry_minutes) * 60);
      setModalView('verify-otp');
      setInfo(data?.message || (isPendingDelivery
        ? 'Your registration has been saved securely. Email verification is pending activation.'
        : 'Verification code sent to your email.'));
    } catch (err) {
      setError(err instanceof DOMException && err.name === 'AbortError'
        ? 'Authentication service timed out. Please try again.'
        : 'Network error while creating your account.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleVerifyOtp = async (e: React.FormEvent) => {
    e.preventDefault();
    if (otpCode.length !== 6) {
      setError('Please enter all 6 digits of your verification code.');
      triggerOtpShake();
      return;
    }
    setError(null);
    setSubmitting(true);
    try {
      const endpoint = otpPurpose === 'LOGIN_OTP' ? '/api/auth/login-otp/verify' : '/api/auth/verify-otp';
      const { res, data } = await postAuthJson(
        endpoint,
        otpPurpose === 'LOGIN_OTP'
          ? { email, otp: otpCode, remember_me: rememberMe }
          : { email, otp: otpCode }
      );
      if (!res.ok) {
        setError(data?.detail || 'Verification failed.');
        triggerOtpShake();
        return;
      }
      setOtpDeliveryPending(false);
      const ranPending = completeAuth(data.user);
      if (!ranPending) {
        router.push('/dashboard');
      }
    } catch (err) {
      setError(err instanceof DOMException && err.name === 'AbortError'
        ? 'Verification timed out. Please try again.'
        : 'Network error during verification.');
      triggerOtpShake();
    } finally {
      setSubmitting(false);
    }
  };

  const handleResendOtp = async () => {
    if (cooldown > 0) return;
    setError(null);
    setInfo(null);
    setSubmitting(true);
    try {
      const { res, data } = await postAuthJson('/api/auth/resend-otp', { email, purpose: otpPurpose });
      if (!res.ok) {
        setError(data?.detail || 'Unable to resend code.');
        return;
      }
      resetOtpBoxes();
      setCooldown(typeof data?.resend_cooldown_seconds === 'number' ? data.resend_cooldown_seconds : authConfig.otp_resend_cooldown_seconds);
      if ((data?.email_accepted !== true && data?.email_delivered === false) || data?.code === 'EMAIL_DOMAIN_NOT_VERIFIED' || data?.code === 'PENDING_EMAIL_CONFIG') {
        setOtpDeliveryPending(true);
        setInfo(data?.message || 'Email verification is pending configuration. Your account record remains saved safely.');
      } else {
        setOtpDeliveryPending(false);
        setOtpExpirySec(authConfig.otp_expiry_minutes * 60);
        setInfo(data?.message || 'A new verification code has been sent.');
      }
    } catch (err) {
      setError(err instanceof DOMException && err.name === 'AbortError'
        ? 'Request timed out. Please try again.'
        : 'Network error while resending code.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleLogin = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      const { res, data } = await postAuthJson('/api/auth/login', {
        email,
        password,
        remember_me: rememberMe,
      });
      if (!res.ok) {
        setError(data?.detail || 'Sign in failed.');
        return;
      }
      const ranPending = completeAuth(data.user);
      if (!ranPending) {
        router.push('/dashboard');
      }
    } catch (err) {
      setError(err instanceof DOMException && err.name === 'AbortError'
        ? 'Sign-in request timed out. Please try again.'
        : 'Network error while signing in.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleRequestLoginOtp = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setInfo(null);
    setSubmitting(true);
    try {
      const { res, data } = await postAuthJson('/api/auth/login-otp/request', { email });
      if (!res.ok) {
        setError(data?.detail || 'Unable to send login code.');
        return;
      }
      if ((data?.email_accepted !== true && data?.email_delivered === false) || data?.code === 'EMAIL_DOMAIN_NOT_VERIFIED' || data?.code === 'PENDING_EMAIL_CONFIG') {
        setInfo(data?.message || 'Email OTP sign-in is pending activation. Please sign in with Gmail & Password.');
        return;
      }
      setOtpDeliveryPending(false);
      setOtpPurpose('LOGIN_OTP');
      resetOtpBoxes();
      setCooldown(authConfig.otp_resend_cooldown_seconds);
      setOtpExpirySec(authConfig.otp_expiry_minutes * 60);
      setModalView('verify-otp');
      setInfo(data?.message || 'If your email is registered, a 6-digit sign-in code was sent.');
    } catch (err) {
      setError(err instanceof DOMException && err.name === 'AbortError'
        ? 'OTP request timed out. Please try again.'
        : 'Network error while requesting code.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleForgotPassword = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setInfo(null);
    setSubmitting(true);
    try {
      const { res, data } = await postAuthJson('/api/auth/forgot-password', { email });
      if (!res.ok) {
        setError(data?.detail || 'Unable to start password recovery.');
        return;
      }
      if ((data?.email_accepted !== true && data?.email_delivered === false) || data?.code === 'EMAIL_DOMAIN_NOT_VERIFIED' || data?.code === 'PENDING_EMAIL_CONFIG') {
        setInfo(data?.message || 'Password recovery emails are paused while email delivery is pending activation.');
        return;
      }
      setOtpPurpose('PASSWORD_RESET');
      resetOtpBoxes();
      setPassword('');
      setConfirmPassword('');
      setCooldown(authConfig.otp_resend_cooldown_seconds);
      setOtpExpirySec(authConfig.otp_expiry_minutes * 60);
      setModalView('reset-password');
      setInfo(data?.message || 'If an account exists for this email, a reset code has been sent.');
    } catch (err) {
      setError(err instanceof DOMException && err.name === 'AbortError'
        ? 'Password reset request timed out. Please try again.'
        : 'Network error while requesting reset.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleResetPassword = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    if (otpCode.length !== 6) {
      setError('Please enter the 6-digit recovery code.');
      triggerOtpShake();
      return;
    }
    if (password !== confirmPassword) {
      setError('Passwords do not match.');
      return;
    }
    setSubmitting(true);
    try {
      const { res, data } = await postAuthJson('/api/auth/reset-password', {
        email,
        otp: otpCode,
        new_password: password,
        confirm_password: confirmPassword,
      });
      if (!res.ok) {
        setError(data?.detail || 'Password reset failed.');
        triggerOtpShake();
        return;
      }
      setSuccessOverlay({
        title: 'Password Updated',
        subtitle: 'Returning to Sign In...',
      });
      window.setTimeout(() => {
        setSuccessOverlay(null);
        setPassword('');
        setConfirmPassword('');
        resetOtpBoxes();
        setModalView('login');
        setModalBanner(data?.message || 'Password updated. Please sign in with your new password.');
      }, 220);
    } catch (err) {
      setError(err instanceof DOMException && err.name === 'AbortError'
        ? 'Password update timed out. Please try again.'
        : 'Network error during password reset.');
    } finally {
      setSubmitting(false);
    }
  };

  const fmtTimer = (sec: number) => `${Math.floor(sec / 60)}:${String(sec % 60).padStart(2, '0')}`;

  return (
    <div
      className="fixed inset-0 z-[100] flex items-center justify-center p-4 bg-[#030714]/78 backdrop-blur-md"
      onClick={closeAuthModal}
      role="dialog"
      aria-modal="true"
      aria-labelledby="auth-modal-title"
    >
      {/* Subtle Ambient Liquid Glow Behind Modal */}
      <div className="pointer-events-none fixed inset-0 overflow-hidden" aria-hidden="true">
        <div className="absolute top-1/4 left-1/3 w-72 h-72 rounded-full bg-cyan-500/15 blur-[96px]" />
        <div className="absolute bottom-1/4 right-1/3 w-72 h-72 rounded-full bg-violet-600/18 blur-[100px]" />
      </div>

      <div
        className="relative w-full max-w-md auth-white-glass overflow-hidden lg-modal-enter"
        onClick={(e) => e.stopPropagation()}
      >
        {/* Subtle Instagram HDR Specular Top Edge */}
        <div className="h-[3px] w-full rounded-t-[1.75rem] bg-gradient-to-r from-[#4F5BD5] via-[#D62976] to-[#FA7E1E]" />

        <div className="p-6 sm:p-7 space-y-5 max-h-[88vh] overflow-y-auto">
          {/* Header Row */}
          <div className="flex items-center justify-between gap-3">
            <div className="flex items-center gap-2.5">
              {/* eslint-disable-next-line @next/next/no-img-element */}
              <img
                src="/images/trendvex-icon.png"
                alt="TRENDVEX"
                className="w-9 h-auto object-contain drop-shadow-[0_4px_12px_rgba(79,91,213,0.45)]"
              />
              <span className="text-sm font-extrabold tracking-[0.14em] uppercase text-[#14122B]">
                TREND<span className="ig-gradient-text">VEX</span>
              </span>
            </div>
            <button
              type="button"
              onClick={closeAuthModal}
              aria-label="Close authentication modal"
              className="p-1.5 rounded-full text-slate-400 hover:text-white hover:bg-white/10 transition cursor-pointer"
            >
              <X className="w-4 h-4" />
            </button>
          </div>

          {successOverlay ? (
            <AnimatedCheckmark title={successOverlay.title} subtitle={successOverlay.subtitle} />
          ) : (
            <>
              {modalBanner && (
                <div className="flex items-start gap-2 rounded-xl bg-cyan-500/12 border border-cyan-400/30 px-3.5 py-2.5 text-xs text-cyan-100 lg-view-swap">
                  <ShieldCheck className="w-4 h-4 text-cyan-300 shrink-0 mt-0.5" />
                  <span>{modalBanner}</span>
                </div>
              )}

              {error && (
                <div className="flex flex-col gap-2 rounded-xl bg-rose-500/14 border border-rose-400/35 px-3.5 py-2.5 text-xs text-rose-100 lg-view-swap">
                  <div className="flex items-start gap-2">
                    <AlertCircle className="w-4 h-4 text-rose-300 shrink-0 mt-0.5" />
                    <span>{error}</span>
                  </div>
                  {modalView === 'login' && error.toLowerCase().includes('not verified') && email && (
                    <button
                      type="button"
                      onClick={() => {
                        setOtpPurpose('SIGNUP_VERIFY');
                        setModalView('verify-otp');
                      }}
                      className="self-start ml-6 text-[11px] font-semibold text-[#4F5BD5] hover:underline cursor-pointer"
                    >
                      Enter or resend verification OTP →
                    </button>
                  )}
                </div>
              )}

              {info && (
                <div className="flex items-start gap-2 rounded-xl bg-emerald-500/12 border border-emerald-400/30 px-3.5 py-2.5 text-xs text-emerald-100 lg-view-swap">
                  <CheckCircle2 className="w-4 h-4 text-emerald-300 shrink-0 mt-0.5" />
                  <span>{info}</span>
                </div>
              )}

              {/* VIEW: WELCOME (Two Sign-In Methods + Create Account) */}
              {modalView === 'welcome' && (
                <div className="space-y-5 lg-view-swap">
                  <div className="space-y-1.5">
                    <h2 id="auth-modal-title" className="text-2xl font-bold text-white tracking-tight">
                      Welcome to TRENDVEX
                    </h2>
                    <p className="text-xs sm:text-sm text-slate-300 leading-relaxed">
                      Sign in with your Gmail &amp; password or a one-time OTP code to unlock AI-powered social media intelligence.
                    </p>
                  </div>

                  <div className="space-y-3">
                    <button
                      type="button"
                      onClick={() => setModalView('login')}
                      className="w-full py-3 px-4 rounded-full liquid-glass-btn-primary font-semibold text-sm flex items-center justify-center gap-2 cursor-pointer"
                    >
                      <Lock className="w-4 h-4" />
                      <span>Sign in with Gmail &amp; Password</span>
                    </button>

                    <button
                      type="button"
                      onClick={() => setModalView('login-otp')}
                      className="w-full py-3 px-4 rounded-full bg-white/[0.06] hover:bg-white/[0.11] border border-white/16 text-white font-semibold text-sm flex items-center justify-center gap-2 transition cursor-pointer"
                    >
                      <ShieldCheck className="w-4 h-4 text-cyan-300" />
                      <span>Sign in with OTP</span>
                    </button>
                  </div>

                  <div className="text-center text-xs text-slate-400 pt-1 border-t border-white/10">
                    New to TRENDVEX?{' '}
                    <button
                      type="button"
                      onClick={() => setModalView('signup')}
                      className="text-cyan-300 hover:underline font-semibold cursor-pointer"
                    >
                      Create Account
                    </button>
                  </div>

                  <p className="text-[11px] text-center text-slate-400 leading-relaxed">
                    Protected with BCrypt password hashing, salted SHA-256 OTPs &amp; HttpOnly sessions.
                  </p>
                </div>
              )}

              {/* VIEW: SIGN UP */}
              {modalView === 'signup' && (
                <form onSubmit={handleRegister} className="space-y-3.5 lg-view-swap">
                  <div className="flex items-center gap-2">
                    <button type="button" onClick={() => setModalView('welcome')} className="text-slate-400 hover:text-white cursor-pointer" aria-label="Back">
                      <ArrowLeft className="w-4 h-4" />
                    </button>
                    <h2 id="auth-modal-title" className="text-xl font-bold text-white">Create your account</h2>
                  </div>

                  {authConfig.require_email_otp && (!authConfig.email_delivery_enabled || !authConfig.email_delivery_configured || emailDomainWarning) && (
                    <div className="rounded-xl bg-amber-500/12 border border-amber-400/30 px-3 py-2 text-[11px] text-amber-200 leading-relaxed">
                      {!authConfig.email_delivery_enabled
                        ? 'Email verification is temporarily paused.'
                        : !authConfig.email_delivery_configured
                          ? 'Email verification is currently pending configuration.'
                          : 'Email OTP delivery is limited in sandbox mode.'}
                    </div>
                  )}

                  <div>
                    <label htmlFor="auth-fullname" className="block text-xs text-slate-300 mb-1">Full Name</label>
                    <div className="relative">
                      <User className="w-4 h-4 text-slate-500 absolute left-3.5 top-1/2 -translate-y-1/2" />
                      <input
                        id="auth-fullname"
                        type="text"
                        required
                        value={fullName}
                        onChange={(e) => setFullName(e.target.value)}
                        placeholder="Alex Morgan"
                        className="w-full rounded-xl liquid-glass-input pl-10 pr-3.5 py-2.5 text-sm"
                      />
                    </div>
                  </div>

                  <div>
                    <label htmlFor="auth-email" className="block text-xs text-slate-300 mb-1">Email Address</label>
                    <div className="relative">
                      <Mail className="w-4 h-4 text-slate-500 absolute left-3.5 top-1/2 -translate-y-1/2" />
                      <input
                        id="auth-email"
                        type="email"
                        required
                        value={email}
                        onChange={(e) => setEmail(e.target.value)}
                        placeholder="you@company.com"
                        className="w-full rounded-xl liquid-glass-input pl-10 pr-3.5 py-2.5 text-sm"
                      />
                    </div>
                  </div>

                  <div>
                    <label htmlFor="auth-password" className="block text-xs text-slate-300 mb-1">Password</label>
                    <div className="relative">
                      <Lock className="w-4 h-4 text-slate-500 absolute left-3.5 top-1/2 -translate-y-1/2" />
                      <input
                        id="auth-password"
                        type={showPwd ? 'text' : 'password'}
                        required
                        value={password}
                        onChange={(e) => setPassword(e.target.value)}
                        placeholder="8+ chars, upper, lower & number"
                        className="w-full rounded-xl liquid-glass-input pl-10 pr-10 py-2.5 text-sm"
                      />
                      <button type="button" onClick={() => setShowPwd((v) => !v)} aria-label={showPwd ? 'Hide password' : 'Show password'} className="absolute right-3 top-1/2 -translate-y-1/2 text-slate-400 hover:text-white cursor-pointer">
                        {showPwd ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                      </button>
                    </div>
                    {password && (
                      <div className="mt-1.5 flex items-center gap-2">
                        <div className="flex-1 h-1 rounded-full bg-white/10 overflow-hidden">
                          <div className={`h-full transition-all duration-300 ${strength.color}`} style={{ width: `${strength.score}%` }} />
                        </div>
                        <span className="text-[10px] text-slate-300 font-medium">{strength.label}</span>
                      </div>
                    )}
                  </div>

                  <div>
                    <label htmlFor="auth-confirm" className="block text-xs text-slate-300 mb-1">Confirm Password</label>
                    <input
                      id="auth-confirm"
                      type={showPwd ? 'text' : 'password'}
                      required
                      value={confirmPassword}
                      onChange={(e) => setConfirmPassword(e.target.value)}
                      placeholder="Re-enter password"
                      className="w-full rounded-xl liquid-glass-input px-3.5 py-2.5 text-sm"
                    />
                  </div>

                  <label className="flex items-start gap-2.5 text-xs text-slate-300 pt-1">
                    <input
                      type="checkbox"
                      checked={acceptTerms}
                      onChange={(e) => setAcceptTerms(e.target.checked)}
                      className="mt-0.5 rounded border-slate-600 accent-cyan-400"
                    />
                    <span>
                      I agree to the{' '}
                      <Link href="/terms" onClick={closeAuthModal} className="text-cyan-300 hover:underline">
                        Terms of Service
                      </Link>{' '}
                      and{' '}
                      <Link href="/privacy" onClick={closeAuthModal} className="text-cyan-300 hover:underline">
                        Privacy Policy
                      </Link>
                      .
                    </span>
                  </label>

                  <button
                    type="submit"
                    disabled={submitting}
                    className="w-full py-2.5 rounded-full liquid-glass-btn-primary text-sm font-semibold flex items-center justify-center gap-2 disabled:opacity-60 cursor-pointer"
                  >
                    {submitting && <Loader2 className="w-4 h-4 animate-spin" />}
                    <span>
                      {submitting
                        ? 'Creating account...'
                        : authConfig.require_email_otp
                          ? 'Create Account & Send OTP'
                          : 'Create Account'}
                    </span>
                  </button>

                  <div className="text-center text-xs text-slate-400 pt-1">
                    Already registered?{' '}
                    <button type="button" onClick={() => setModalView('login')} className="text-cyan-300 hover:text-cyan-200 font-semibold cursor-pointer">
                      Sign In
                    </button>
                  </div>
                </form>
              )}

              {/* VIEW: 6-DIGIT INDIVIDUAL OTP BOXES */}
              {modalView === 'verify-otp' && (
                <form onSubmit={handleVerifyOtp} className="space-y-4 lg-view-swap">
                  <div className="space-y-1.5 text-center">
                    <div className="w-11 h-11 mx-auto rounded-2xl bg-cyan-500/15 border border-cyan-400/30 flex items-center justify-center">
                      <ShieldCheck className="w-5 h-5 text-cyan-300" />
                    </div>
                    <h2 id="auth-modal-title" className="text-xl font-bold text-white">
                      {otpDeliveryPending ? 'Registration saved — awaiting OTP' : 'Verify your email'}
                    </h2>
                    <p className="text-xs text-slate-400">
                      {otpDeliveryPending
                        ? <>Account saved for <span className="text-white font-medium">{email}</span>. Once email activation completes, click Resend OTP below.</>
                        : <>Enter the 6-digit code sent to <span className="text-white font-medium">{email}</span></>}
                    </p>
                  </div>

                  <div className={`grid grid-cols-6 gap-2 ${shakeOtp ? 'lg-shake' : ''}`} role="group" aria-label="6-digit verification code">
                    {otpDigits.map((digit, i) => (
                      <input
                        key={i}
                        ref={(el) => { digitRefs.current[i] = el; }}
                        type="text"
                        inputMode="numeric"
                        autoComplete={i === 0 ? 'one-time-code' : 'off'}
                        maxLength={6}
                        value={digit}
                        onChange={(e) => handleDigitChange(i, e.target.value)}
                        onKeyDown={(e) => handleDigitKeyDown(i, e)}
                        onPaste={handleDigitPaste}
                        aria-label={`Digit ${i + 1}`}
                        className={`h-12 sm:h-14 text-center font-mono text-xl font-bold rounded-xl liquid-glass-input ${digit ? 'lg-digit-pop border-cyan-400/60 text-cyan-200' : ''}`}
                      />
                    ))}
                  </div>

                  {otpExpirySec > 0 && (
                    <p className="text-center text-[11px] text-slate-400 font-mono">
                      Code expires in {fmtTimer(otpExpirySec)}
                    </p>
                  )}

                  <button
                    type="submit"
                    disabled={submitting || otpCode.length !== 6}
                    className="w-full py-2.5 rounded-full liquid-glass-btn-primary text-sm font-semibold flex items-center justify-center gap-2 disabled:opacity-50 cursor-pointer"
                  >
                    {submitting && <Loader2 className="w-4 h-4 animate-spin" />}
                    <span>{submitting ? 'Verifying...' : 'Verify & Continue'}</span>
                  </button>

                  <div className="flex items-center justify-between text-xs text-slate-400">
                    <button
                      type="button"
                      onClick={() => void handleResendOtp()}
                      disabled={cooldown > 0 || submitting}
                      className="text-cyan-300 disabled:text-slate-500 hover:underline cursor-pointer disabled:cursor-not-allowed"
                    >
                      {cooldown > 0 ? `Resend in ${cooldown}s` : 'Resend OTP'}
                    </button>
                    <button
                      type="button"
                      onClick={() => setModalView(otpPurpose === 'LOGIN_OTP' ? 'login-otp' : 'signup')}
                      className="hover:text-white cursor-pointer"
                    >
                      {otpPurpose === 'LOGIN_OTP' ? 'Change Email' : 'Back to Sign Up'}
                    </button>
                  </div>
                </form>
              )}

              {/* VIEW: LOGIN — TWO METHODS: GMAIL & PASSWORD / EMAIL OTP */}
              {(modalView === 'login' || modalView === 'login-otp') && (
                <div className="space-y-4 lg-view-swap">
                  <div className="space-y-1">
                    <div className="flex items-center gap-2">
                      <div className="w-8 h-8 rounded-xl bg-cyan-500/15 border border-cyan-400/30 flex items-center justify-center">
                        <Fingerprint className={`w-4 h-4 text-cyan-300 ${submitting ? 'animate-pulse' : ''}`} />
                      </div>
                      <h2 id="auth-modal-title" className="text-xl font-bold text-white">Sign in to TRENDVEX</h2>
                    </div>
                    <p className="text-xs text-slate-400">Choose your preferred sign-in method to access your workspace.</p>
                  </div>

                  {/* Two-option Segmented Switcher */}
                  <div
                    role="tablist"
                    aria-label="Sign-in method"
                    className="grid grid-cols-2 gap-1 p-1 rounded-2xl bg-[#4F5BD5]/[0.08] border border-[#4F5BD5]/15"
                  >
                    <button
                      type="button"
                      role="tab"
                      aria-selected={modalView === 'login'}
                      onClick={() => setModalView('login')}
                      className={`py-2 px-2.5 rounded-xl text-xs font-semibold flex items-center justify-center gap-1.5 transition-all cursor-pointer ${
                        modalView === 'login'
                          ? 'bg-white text-[#14122B] shadow-[0_4px_14px_-4px_rgba(79,91,213,0.35)] border border-[#4F5BD5]/20'
                          : 'text-[#5b5675] hover:text-[#14122B]'
                      }`}
                    >
                      <Lock className="w-3.5 h-3.5 text-[#4F5BD5]" />
                      <span>Gmail &amp; Password</span>
                    </button>
                    <button
                      type="button"
                      role="tab"
                      aria-selected={modalView === 'login-otp'}
                      onClick={() => setModalView('login-otp')}
                      className={`py-2 px-2.5 rounded-xl text-xs font-semibold flex items-center justify-center gap-1.5 transition-all cursor-pointer ${
                        modalView === 'login-otp'
                          ? 'bg-white text-[#14122B] shadow-[0_4px_14px_-4px_rgba(214,41,118,0.32)] border border-[#D62976]/20'
                          : 'text-[#5b5675] hover:text-[#14122B]'
                      }`}
                    >
                      <ShieldCheck className="w-3.5 h-3.5 text-[#D62976]" />
                      <span>Email OTP</span>
                    </button>
                  </div>

                  {modalView === 'login' ? (
                    <form onSubmit={handleLogin} className="space-y-4">
                      <div>
                        <label htmlFor="login-email" className="block text-xs text-slate-300 mb-1">Gmail / Email Address</label>
                        <div className="relative">
                          <Mail className="w-4 h-4 text-slate-500 absolute left-3.5 top-1/2 -translate-y-1/2" />
                          <input
                            id="login-email"
                            type="email"
                            required
                            value={email}
                            onChange={(e) => setEmail(e.target.value)}
                            placeholder="you@gmail.com"
                            className="w-full rounded-xl liquid-glass-input pl-10 pr-3.5 py-2.5 text-sm"
                          />
                        </div>
                      </div>

                      <div>
                        <div className="flex items-center justify-between mb-1">
                          <label htmlFor="login-password" className="text-xs text-slate-300">Password</label>
                          <button
                            type="button"
                            onClick={() => setModalView('forgot-password')}
                            className="text-[11px] text-cyan-300 hover:underline cursor-pointer"
                          >
                            Forgot Password?
                          </button>
                        </div>
                        <div className="relative">
                          <Lock className="w-4 h-4 text-slate-500 absolute left-3.5 top-1/2 -translate-y-1/2" />
                          <input
                            id="login-password"
                            type={showPwd ? 'text' : 'password'}
                            required
                            value={password}
                            onChange={(e) => setPassword(e.target.value)}
                            placeholder="Enter your password"
                            className="w-full rounded-xl liquid-glass-input pl-10 pr-10 py-2.5 text-sm"
                          />
                          <button type="button" onClick={() => setShowPwd((v) => !v)} aria-label={showPwd ? 'Hide password' : 'Show password'} className="absolute right-3 top-1/2 -translate-y-1/2 text-slate-400 hover:text-white cursor-pointer">
                            {showPwd ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                          </button>
                        </div>
                      </div>

                      <label className="flex items-center gap-2 text-xs text-slate-300 select-none">
                        <input
                          type="checkbox"
                          checked={rememberMe}
                          onChange={(e) => setRememberMe(e.target.checked)}
                          className="rounded border-slate-600 accent-cyan-400"
                        />
                        <span>Keep me signed in for 30 days</span>
                      </label>

                      <button
                        type="submit"
                        disabled={submitting}
                        className="w-full py-2.5 rounded-full liquid-glass-btn-primary text-sm font-semibold flex items-center justify-center gap-2 disabled:opacity-60 cursor-pointer"
                      >
                        {submitting && <Loader2 className="w-4 h-4 animate-spin" />}
                        <span>{submitting ? 'Authenticating...' : 'Sign In with Password'}</span>
                      </button>
                    </form>
                  ) : (
                    <form onSubmit={handleRequestLoginOtp} className="space-y-4">
                      {(!authConfig.email_delivery_enabled || !authConfig.email_delivery_configured || emailDomainWarning) && (
                        <div className="rounded-xl bg-amber-500/12 border border-amber-400/30 px-3 py-2 text-[11px] text-amber-200 leading-relaxed">
                          {!authConfig.email_delivery_enabled
                            ? 'Email OTP sign-in is paused. Please use Gmail & Password.'
                            : !authConfig.email_delivery_configured
                              ? 'Email OTP sign-in is pending configuration.'
                              : 'Email code sign-in is temporarily unavailable for this address. Please use Email & Password.'}
                        </div>
                      )}

                      <p className="text-xs text-slate-400 leading-relaxed">
                        Enter your registered Gmail or email address and we&apos;ll send a single-use 6-digit verification code.
                      </p>

                      <div>
                        <label htmlFor="otp-login-email" className="block text-xs text-slate-300 mb-1">Gmail / Email Address</label>
                        <div className="relative">
                          <Mail className="w-4 h-4 text-slate-500 absolute left-3.5 top-1/2 -translate-y-1/2" />
                          <input
                            id="otp-login-email"
                            type="email"
                            required
                            value={email}
                            onChange={(e) => setEmail(e.target.value)}
                            placeholder="you@gmail.com"
                            className="w-full rounded-xl liquid-glass-input pl-10 pr-3.5 py-2.5 text-sm"
                          />
                        </div>
                      </div>

                      <label className="flex items-center gap-2 text-xs text-slate-300 select-none">
                        <input
                          type="checkbox"
                          checked={rememberMe}
                          onChange={(e) => setRememberMe(e.target.checked)}
                          className="rounded border-slate-600 accent-cyan-400"
                        />
                        <span>Keep me signed in for 30 days</span>
                      </label>

                      <button
                        type="submit"
                        disabled={submitting}
                        className="w-full py-2.5 rounded-full liquid-glass-btn-primary text-sm font-semibold flex items-center justify-center gap-2 disabled:opacity-60 cursor-pointer"
                      >
                        {submitting && <Loader2 className="w-4 h-4 animate-spin" />}
                        <span>{submitting ? 'Sending OTP...' : 'Send 6-Digit OTP'}</span>
                      </button>
                    </form>
                  )}

                  <div className="flex items-center justify-between text-xs text-slate-400 pt-2 border-t border-white/10">
                    <span>New to TRENDVEX?</span>
                    <button type="button" onClick={() => setModalView('signup')} className="text-cyan-300 hover:text-cyan-200 font-semibold cursor-pointer">
                      Create Account
                    </button>
                  </div>
                </div>
              )}

              {/* VIEW: FORGOT PASSWORD */}
              {modalView === 'forgot-password' && (
                <form onSubmit={handleForgotPassword} className="space-y-4 lg-view-swap">
                  <div className="flex items-center gap-2">
                    <button type="button" onClick={() => setModalView('login')} className="text-slate-400 hover:text-white cursor-pointer" aria-label="Back">
                      <ArrowLeft className="w-4 h-4" />
                    </button>
                    <div className="w-8 h-8 rounded-xl bg-violet-500/15 border border-violet-400/30 flex items-center justify-center">
                      <KeyRound className={`w-4 h-4 text-violet-300 ${submitting ? 'animate-pulse' : ''}`} />
                    </div>
                    <h2 id="auth-modal-title" className="text-xl font-bold text-white">Reset your password</h2>
                  </div>
                  <p className="text-xs text-slate-400">
                    Enter your registered email address. If an account exists, we&apos;ll send a single-use 6-digit recovery code.
                  </p>
                  <input
                    type="email"
                    required
                    value={email}
                    onChange={(e) => setEmail(e.target.value)}
                    placeholder="you@company.com"
                    className="w-full rounded-xl liquid-glass-input px-3.5 py-2.5 text-sm"
                  />
                  <button
                    type="submit"
                    disabled={submitting}
                    className="w-full py-2.5 rounded-full liquid-glass-btn-primary text-sm font-semibold flex items-center justify-center gap-2 disabled:opacity-60 cursor-pointer"
                  >
                    {submitting && <Loader2 className="w-4 h-4 animate-spin" />}
                    <span>{submitting ? 'Sending recovery code...' : 'Send Recovery Code'}</span>
                  </button>
                </form>
              )}

              {/* VIEW: RESET PASSWORD (with 6-digit boxes) */}
              {modalView === 'reset-password' && (
                <form onSubmit={handleResetPassword} className="space-y-4 lg-view-swap">
                  <div className="space-y-1 text-center">
                    <h2 id="auth-modal-title" className="text-xl font-bold text-white">Set a new password</h2>
                    <p className="text-xs text-slate-400">
                      Enter the 6-digit recovery code sent to <span className="text-white font-medium">{email}</span>
                    </p>
                  </div>

                  <div className={`grid grid-cols-6 gap-2 ${shakeOtp ? 'lg-shake' : ''}`}>
                    {otpDigits.map((digit, i) => (
                      <input
                        key={i}
                        ref={(el) => { digitRefs.current[i] = el; }}
                        type="text"
                        inputMode="numeric"
                        maxLength={6}
                        value={digit}
                        onChange={(e) => handleDigitChange(i, e.target.value)}
                        onKeyDown={(e) => handleDigitKeyDown(i, e)}
                        onPaste={handleDigitPaste}
                        aria-label={`Recovery digit ${i + 1}`}
                        className={`h-11 text-center font-mono text-lg font-bold rounded-xl liquid-glass-input ${digit ? 'lg-digit-pop border-cyan-400/60 text-cyan-200' : ''}`}
                      />
                    ))}
                  </div>

                  <input
                    type="password"
                    required
                    value={password}
                    onChange={(e) => setPassword(e.target.value)}
                    placeholder="New password (8+ chars, upper, lower, digit)"
                    className="w-full rounded-xl liquid-glass-input px-3.5 py-2.5 text-sm"
                  />
                  <input
                    type="password"
                    required
                    value={confirmPassword}
                    onChange={(e) => setConfirmPassword(e.target.value)}
                    placeholder="Confirm new password"
                    className="w-full rounded-xl liquid-glass-input px-3.5 py-2.5 text-sm"
                  />

                  <button
                    type="submit"
                    disabled={submitting}
                    className="w-full py-2.5 rounded-full liquid-glass-btn-primary text-sm font-semibold flex items-center justify-center gap-2 disabled:opacity-60 cursor-pointer"
                  >
                    {submitting && <Loader2 className="w-4 h-4 animate-spin" />}
                    <span>{submitting ? 'Updating password...' : 'Update Password'}</span>
                  </button>

                  <div className="flex justify-between text-xs text-slate-400">
                    <button type="button" onClick={() => void handleResendOtp()} disabled={cooldown > 0} className="text-cyan-300 disabled:text-slate-500 cursor-pointer">
                      {cooldown > 0 ? `Resend in ${cooldown}s` : 'Resend code'}
                    </button>
                    <button type="button" onClick={() => setModalView('login')} className="hover:text-white cursor-pointer">
                      Cancel
                    </button>
                  </div>
                </form>
              )}
            </>
          )}
        </div>
      </div>
    </div>
  );
}
