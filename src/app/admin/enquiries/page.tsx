'use client';

import React, { useCallback, useEffect, useState } from 'react';
import Link from 'next/link';
import {
  Mail,
  RefreshCw,
  Search,
  ShieldAlert,
  CheckCircle2,
  Clock,
  AlertTriangle,
  Send,
  ExternalLink,
  Loader2,
  Inbox,
} from 'lucide-react';
import { AppLayout } from '@/components/layout/AppLayout';
import { useAuth } from '@/components/auth/AuthContext';

interface AdminEnquiry {
  id: string;
  name: string;
  email: string;
  company: string | null;
  subject: string;
  message: string;
  receiver_email: string | null;
  email_delivery_status: string | null;
  email_delivery_detail: string | null;
  email_provider_message_id: string | null;
  email_notification_pending: boolean;
  email_retry_count: number;
  email_next_retry_at: string | null;
  created_at: string | null;
}

interface SummaryCounts {
  delivered: number;
  api_accepted: number;
  pending: number;
  failed: number;
  bounced: number;
}

const STATUS_BADGE: Record<string, string> = {
  DELIVERED: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  RELAY_ACCEPTED: 'bg-cyan-50 text-cyan-700 border-cyan-200',
  API_ACCEPTED: 'bg-sky-50 text-sky-700 border-sky-200',
  PENDING: 'bg-amber-50 text-amber-700 border-amber-200',
  PENDING_EMAIL_CONFIG: 'bg-amber-50 text-amber-700 border-amber-200',
  FAILED: 'bg-rose-50 text-rose-700 border-rose-200',
  FAILED_PROVIDER_ERROR: 'bg-rose-50 text-rose-700 border-rose-200',
  EMAIL_DOMAIN_NOT_VERIFIED: 'bg-rose-50 text-rose-700 border-rose-200',
  DEAD_LETTER: 'bg-red-100 text-red-800 border-red-300',
  BOUNCED: 'bg-orange-50 text-orange-700 border-orange-200',
};

export default function AdminEnquiriesPage() {
  const { user, loading: authLoading, openAuthModal } = useAuth();
  const [enquiries, setEnquiries] = useState<AdminEnquiry[]>([]);
  const [summary, setSummary] = useState<SummaryCounts>({ delivered: 0, api_accepted: 0, pending: 0, failed: 0, bounced: 0 });
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [retryingId, setRetryingId] = useState<string | null>(null);
  const [toast, setToast] = useState<{ ok: boolean; text: string } | null>(null);

  const loadEnquiries = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const qs = new URLSearchParams();
      if (search.trim()) qs.set('search', search.trim());
      if (statusFilter !== 'ALL') qs.set('status', statusFilter);
      const res = await fetch(`/api/admin/enquiries?${qs.toString()}`, {
        cache: 'no-store',
        signal: AbortSignal.timeout(12000),
      });
      const data = await res.json();
      if (!res.ok) {
        setError(data?.detail || (res.status === 403 ? 'Admin authorization required.' : 'Unable to load enquiries.'));
        setEnquiries([]);
        return;
      }
      setEnquiries(Array.isArray(data.enquiries) ? data.enquiries : []);
      if (data.summary) setSummary(data.summary);
    } catch {
      setError('Unable to reach TRENDVEX backend service.');
    } finally {
      setLoading(false);
    }
  }, [search, statusFilter]);

  useEffect(() => {
    if (user?.is_admin) {
      void loadEnquiries();
    }
  }, [user, loadEnquiries]);

  const handleRetry = async (id: string) => {
    setRetryingId(id);
    setToast(null);
    try {
      const res = await fetch(`/api/admin/enquiries/${id}/retry`, {
        method: 'POST',
        signal: AbortSignal.timeout(14000),
      });
      const data = await res.json();
      if (!res.ok) {
        setToast({ ok: false, text: data?.detail || 'Retry request failed.' });
        return;
      }
      setToast({
        ok: data.status === 'RELAY_ACCEPTED' || data.status === 'API_ACCEPTED' || data.status === 'DELIVERED',
        text: `Outbox status: ${data.status}${data.last_error ? ` — ${data.last_error}` : ''}`,
      });
      await loadEnquiries();
    } catch {
      setToast({ ok: false, text: 'Retry request timed out.' });
    } finally {
      setRetryingId(null);
    }
  };

  return (
    <AppLayout
      title="Admin Enquiries"
      subtitle="Monitor customer enquiries, notification statuses, and retry pending alerts"
      hideGlobalFilters
    >
      <div className="space-y-6 max-w-6xl mx-auto">
        {authLoading ? (
          <div className="liquid-glass p-10 text-center text-sm text-[#6E6787]">Checking authorization...</div>
        ) : !user ? (
          <div className="liquid-glass p-10 text-center space-y-4">
            <ShieldAlert className="w-10 h-10 text-[#962FBF] mx-auto" />
            <h2 className="text-xl font-bold text-[#14122B]">Admin Sign-In Required</h2>
            <p className="text-sm text-[#5B5675] max-w-md mx-auto">
              Customer enquiries and email outbox controls are restricted to authorized TRENDVEX administrators.
            </p>
            <button
              type="button"
              onClick={() => openAuthModal('login')}
              className="px-6 py-2.5 rounded-full liquid-glass-btn-primary text-sm font-semibold cursor-pointer"
            >
              Sign In
            </button>
          </div>
        ) : !user.is_admin ? (
          <div className="liquid-glass p-10 text-center space-y-3">
            <ShieldAlert className="w-10 h-10 text-rose-500 mx-auto" />
            <h2 className="text-xl font-bold text-[#14122B]">Access Denied (403)</h2>
            <p className="text-sm text-[#5B5675] max-w-md mx-auto">
              Your account ({user.email}) does not have admin permission to view customer enquiries.
            </p>
            <Link href="/dashboard" className="inline-block px-5 py-2 rounded-full border border-[#DFD5F5] bg-white text-sm text-[#14122B]">
              Back to Dashboard
            </Link>
          </div>
        ) : (
          <>
            {/* KPI Summary Row */}
            <div className="grid grid-cols-2 sm:grid-cols-5 gap-3">
              {[
                { label: 'Delivered', value: summary.delivered, icon: CheckCircle2, tone: 'text-emerald-600' },
                { label: 'Relay / API Accepted', value: summary.api_accepted, icon: Send, tone: 'text-sky-600' },
                { label: 'Pending', value: summary.pending, icon: Clock, tone: 'text-amber-600' },
                { label: 'Failed', value: summary.failed, icon: AlertTriangle, tone: 'text-rose-600' },
                { label: 'Bounced', value: summary.bounced, icon: Mail, tone: 'text-orange-600' },
              ].map((card) => {
                const Icon = card.icon;
                return (
                  <div key={card.label} className="liquid-glass p-4 space-y-1">
                    <div className="flex items-center justify-between text-xs text-[#6E6787]">
                      <span>{card.label}</span>
                      <Icon className={`w-4 h-4 ${card.tone}`} />
                    </div>
                    <div className="text-2xl font-bold text-[#14122B]">{card.value}</div>
                  </div>
                );
              })}
            </div>

            {/* Search / Filter Bar */}
            <div className="liquid-glass p-4 flex flex-col sm:flex-row gap-3 items-stretch sm:items-center justify-between">
              <div className="relative flex-1">
                <Search className="w-4 h-4 text-[#6E6787] absolute left-3 top-1/2 -translate-y-1/2" />
                <input
                  value={search}
                  onChange={(e) => setSearch(e.target.value)}
                  onKeyDown={(e) => e.key === 'Enter' && void loadEnquiries()}
                  placeholder="Search name, email, company, subject..."
                  className="w-full rounded-xl liquid-glass-input pl-9 pr-3 py-2 text-sm"
                />
              </div>
              <div className="flex items-center gap-2">
                <select
                  value={statusFilter}
                  onChange={(e) => setStatusFilter(e.target.value)}
                  className="rounded-xl liquid-glass-input px-3 py-2 text-sm"
                >
                  <option value="ALL">All Statuses</option>
                  <option value="DELIVERED">Delivered</option>
                  <option value="RELAY_ACCEPTED">Relay Accepted</option>
            <option value="API_ACCEPTED">API Accepted</option>
                  <option value="PENDING">Pending</option>
                  <option value="PENDING_EMAIL_CONFIG">Pending Config</option>
                  <option value="FAILED">Failed</option>
                  <option value="DEAD_LETTER">Dead Letter</option>
                  <option value="BOUNCED">Bounced</option>
                </select>
                <button
                  type="button"
                  onClick={() => void loadEnquiries()}
                  disabled={loading}
                  className="px-4 py-2 rounded-xl border border-[#DFD5F5] bg-white hover:bg-[#F7F4FC] text-xs font-semibold text-[#14122B] inline-flex items-center gap-1.5 cursor-pointer disabled:opacity-50"
                >
                  <RefreshCw className={`w-3.5 h-3.5 ${loading ? 'animate-spin' : ''}`} />
                  Refresh
                </button>
              </div>
            </div>

            {toast && (
              <div className={`rounded-xl px-4 py-2.5 text-xs border ${toast.ok ? 'bg-emerald-50 border-emerald-200 text-emerald-800' : 'bg-amber-50 border-amber-200 text-amber-800'}`}>
                {toast.text}
              </div>
            )}

            {error && (
              <div className="rounded-xl px-4 py-3 text-xs bg-rose-50 border border-rose-200 text-rose-700">{error}</div>
            )}

            {/* Enquiries List */}
            {loading && enquiries.length === 0 ? (
              <div className="liquid-glass p-10 text-center text-sm text-[#6E6787]">Loading enquiries...</div>
            ) : enquiries.length === 0 ? (
              <div className="liquid-glass p-10 text-center space-y-2">
                <Inbox className="w-8 h-8 text-[#962FBF] mx-auto" />
                <p className="text-sm font-medium text-[#14122B]">No matching enquiries found</p>
              </div>
            ) : (
              <div className="space-y-3">
                {enquiries.map((enq) => {
                  const st = (enq.email_delivery_status || 'PENDING').toUpperCase();
                  const badge = STATUS_BADGE[st] || 'bg-slate-100 text-slate-700 border-slate-200';
                  const canRetry = st !== 'DELIVERED';
                  return (
                    <div key={enq.id} className="liquid-glass p-5 space-y-3">
                      <div className="flex flex-col sm:flex-row sm:items-start justify-between gap-3">
                        <div className="space-y-0.5 min-w-0">
                          <div className="flex flex-wrap items-center gap-2">
                            <h3 className="text-sm font-bold text-[#14122B]">{enq.subject}</h3>
                            <span className={`px-2 py-0.5 rounded-full text-[10px] font-semibold border ${badge}`}>{st}</span>
                          </div>
                          <div className="text-xs text-[#5B5675]">
                            <strong>{enq.name}</strong> ({enq.email})
                            {enq.company ? ` • ${enq.company}` : ''}
                            {enq.created_at ? ` • ${new Date(enq.created_at).toLocaleString()}` : ''}
                          </div>
                        </div>

                        <div className="flex flex-wrap items-center gap-2 shrink-0">
                          <a
                            href={`mailto:${encodeURIComponent(enq.email)}?subject=${encodeURIComponent(`Re: ${enq.subject}`)}`}
                            className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg border border-[#4F5BD5]/25 bg-[#4F5BD5]/10 text-[#4F5BD5] text-xs font-semibold hover:bg-[#4F5BD5]/15"
                          >
                            <ExternalLink className="w-3.5 h-3.5" /> Reply via Email
                          </a>
                          {canRetry && (
                            <button
                              type="button"
                              onClick={() => void handleRetry(enq.id)}
                              disabled={retryingId === enq.id}
                              className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg liquid-glass-btn-primary text-xs font-semibold cursor-pointer disabled:opacity-50"
                            >
                              {retryingId === enq.id ? <Loader2 className="w-3.5 h-3.5 animate-spin" /> : <RefreshCw className="w-3.5 h-3.5" />}
                              Retry Notification
                            </button>
                          )}
                        </div>
                      </div>

                      <p className="text-xs sm:text-sm text-[#14122B] bg-white/70 border border-[#EDE6F8] rounded-xl p-3 whitespace-pre-wrap">
                        {enq.message}
                      </p>

                      <div className="flex flex-wrap items-center gap-x-4 gap-y-1 text-[11px] text-[#6E6787]">
                        <span>Attempts: <strong>{enq.email_retry_count}</strong></span>
                        {enq.email_provider_message_id && (
                          <span className="font-mono">Msg ID: {enq.email_provider_message_id}</span>
                        )}
                        {enq.email_delivery_detail && (
                          <span className="truncate max-w-md">{enq.email_delivery_detail}</span>
                        )}
                      </div>
                    </div>
                  );
                })}
              </div>
            )}
          </>
        )}
      </div>
    </AppLayout>
  );
}
