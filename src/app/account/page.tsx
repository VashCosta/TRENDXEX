'use client';

import React, { useState } from 'react';
import Link from 'next/link';
import {
  ShieldCheck,
  KeyRound,
  LogOut,
  AlertCircle,
  CheckCircle2,
  User,
  ArrowRight,
  Mail,
  Calendar,
} from 'lucide-react';
import { AppLayout } from '@/components/layout/AppLayout';
import { useAuth } from '@/components/auth/AuthContext';

export default function MyAccountPage() {
  const { user, loading, openAuthModal, logout, refreshAuth } = useAuth();
  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [pwdMsg, setPwdMsg] = useState<{ ok: boolean; text: string } | null>(null);
  const [saving, setSaving] = useState(false);

  const handleChangePassword = async (e: React.FormEvent) => {
    e.preventDefault();
    setPwdMsg(null);
    if (newPassword !== confirmPassword) {
      setPwdMsg({ ok: false, text: 'New passwords do not match.' });
      return;
    }
    setSaving(true);
    try {
      const res = await fetch('/api/auth/change-password', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          current_password: currentPassword,
          new_password: newPassword,
          confirm_password: confirmPassword,
        }),
      });
      const data = await res.json();
      if (!res.ok) {
        setPwdMsg({ ok: false, text: data?.detail || 'Could not update password.' });
        return;
      }
      setCurrentPassword('');
      setNewPassword('');
      setConfirmPassword('');
      setPwdMsg({ ok: true, text: data?.message || 'Password updated successfully.' });
      await refreshAuth();
    } catch {
      setPwdMsg({ ok: false, text: 'Network error while updating password.' });
    } finally {
      setSaving(false);
    }
  };

  return (
    <AppLayout
      title="My Account"
      subtitle="Manage your TRENDVEX identity, security credentials, and session access"
      hideGlobalFilters
    >
      <div className="max-w-3xl mx-auto space-y-6">
        {loading ? (
          <div className="account-white-card ws-motion-card p-10 text-center text-sm acct-muted">
            Checking your session...
          </div>
        ) : !user ? (
          <div className="account-white-card ws-motion-card p-10 text-center space-y-4">
            <div className="w-14 h-14 rounded-2xl bg-indigo-50 border border-indigo-200 flex items-center justify-center mx-auto">
              <User className="w-7 h-7 text-indigo-600" />
            </div>
            <h2 className="text-xl font-bold acct-heading">Sign in to manage your account</h2>
            <p className="text-sm acct-muted max-w-md mx-auto leading-relaxed">
              Your profile, saved YouTube and X analyses, and reports are private to your account. You are seeing this message because no active session was found.
            </p>
            <div className="flex flex-wrap items-center justify-center gap-3 pt-1">
              <button
                type="button"
                onClick={() => openAuthModal('login')}
                className="px-6 py-2.5 rounded-full liquid-glass-btn-primary text-sm font-semibold cursor-pointer"
              >
                Sign In / Create Account
              </button>
              <Link
                href="/"
                className="px-5 py-2.5 rounded-full border border-slate-300 bg-white text-sm font-medium text-slate-800 hover:bg-slate-50 transition-colors"
              >
                Back Home
              </Link>
            </div>
          </div>
        ) : (
          <>
            {/* Profile Summary Card — Crisp White High-Contrast */}
            <div className="account-white-card ws-motion-card p-6 sm:p-7 flex flex-col sm:flex-row sm:items-center justify-between gap-5">
              <div className="flex items-center gap-4 min-w-0">
                <div className="w-16 h-16 rounded-2xl ig-gradient-bg flex items-center justify-center text-xl font-extrabold text-white shadow-lg shrink-0">
                  {user.full_name.slice(0, 2).toUpperCase()}
                </div>
                <div className="space-y-1 min-w-0">
                  <div className="text-xl font-extrabold acct-heading truncate">{user.full_name}</div>
                  <div className="flex items-center gap-1.5 text-sm acct-muted truncate">
                    <Mail className="w-3.5 h-3.5 text-indigo-600 shrink-0" />
                    <span className="truncate">{user.email}</span>
                  </div>
                  <div className="flex flex-wrap items-center gap-2.5 pt-1">
                    <span
                      className={`inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-[11px] font-semibold border ${
                        user.email_verified
                          ? 'bg-emerald-50 border-emerald-300 text-emerald-800'
                          : 'bg-indigo-50 border-indigo-200 text-indigo-700'
                      }`}
                    >
                      <ShieldCheck className="w-3.5 h-3.5" />
                      {user.email_verified ? 'Email Verified' : 'Password Account'}
                    </span>
                    <span className="inline-flex items-center gap-1 text-xs acct-muted font-medium">
                      <Calendar className="w-3.5 h-3.5 text-slate-500" />
                      Joined {user.created_at ? new Date(user.created_at).toLocaleDateString() : 'Recently'}
                    </span>
                  </div>
                </div>
              </div>

              <div className="flex flex-wrap items-center gap-2.5 shrink-0">
                <Link
                  href="/dashboard"
                  className="inline-flex items-center gap-1.5 px-4 py-2.5 rounded-xl liquid-glass-btn-primary text-xs font-semibold"
                >
                  Analytics Dashboard <ArrowRight className="w-3.5 h-3.5" />
                </Link>
                <button
                  type="button"
                  onClick={() => void logout()}
                  className="inline-flex items-center gap-1.5 px-4 py-2.5 rounded-xl border border-rose-300 bg-rose-50 hover:bg-rose-100 text-xs font-semibold text-rose-700 transition-colors cursor-pointer"
                >
                  <LogOut className="w-3.5 h-3.5" /> Sign Out
                </button>
              </div>
            </div>

            {/* Password Card — Crisp White High-Contrast */}
            <form onSubmit={handleChangePassword} className="account-white-card ws-motion-card p-6 sm:p-7 space-y-4">
              <div>
                <div className="flex items-center gap-2 text-base font-bold acct-heading">
                  <KeyRound className="w-4 h-4 text-violet-600" />
                  {user.has_password ? 'Change Password' : 'Set Account Password'}
                </div>
                <p className="text-xs acct-muted mt-0.5">
                  Use at least 8 characters with uppercase, lowercase, and a number.
                </p>
              </div>

              {user.has_password && (
                <div className="space-y-1">
                  <label className="text-xs font-semibold acct-heading">Current Password</label>
                  <input
                    type="password"
                    required
                    value={currentPassword}
                    onChange={(e) => setCurrentPassword(e.target.value)}
                    placeholder="Enter your current password"
                    className="w-full rounded-xl acct-input px-3.5 py-2.5 text-sm"
                  />
                </div>
              )}

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3.5">
                <div className="space-y-1">
                  <label className="text-xs font-semibold acct-heading">New Password</label>
                  <input
                    type="password"
                    required
                    value={newPassword}
                    onChange={(e) => setNewPassword(e.target.value)}
                    placeholder="8+ chars, upper, lower, digit"
                    className="w-full rounded-xl acct-input px-3.5 py-2.5 text-sm"
                  />
                </div>
                <div className="space-y-1">
                  <label className="text-xs font-semibold acct-heading">Confirm New Password</label>
                  <input
                    type="password"
                    required
                    value={confirmPassword}
                    onChange={(e) => setConfirmPassword(e.target.value)}
                    placeholder="Re-enter new password"
                    className="w-full rounded-xl acct-input px-3.5 py-2.5 text-sm"
                  />
                </div>
              </div>

              {pwdMsg && (
                <div
                  className={`flex items-center gap-2 text-xs font-medium rounded-xl px-3.5 py-2.5 border ${
                    pwdMsg.ok
                      ? 'bg-emerald-50 border-emerald-300 text-emerald-800'
                      : 'bg-rose-50 border-rose-300 text-rose-800'
                  }`}
                >
                  {pwdMsg.ok ? (
                    <CheckCircle2 className="w-4 h-4 shrink-0" />
                  ) : (
                    <AlertCircle className="w-4 h-4 shrink-0" />
                  )}
                  <span>{pwdMsg.text}</span>
                </div>
              )}

              <button
                type="submit"
                disabled={saving}
                className="px-6 py-2.5 rounded-full liquid-glass-btn-primary text-xs font-semibold cursor-pointer disabled:opacity-50"
              >
                {saving ? 'Updating...' : 'Save Password'}
              </button>
            </form>
          </>
        )}
      </div>
    </AppLayout>
  );
}
