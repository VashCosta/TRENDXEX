'use client';

import React, { useState } from 'react';
import { Send, CheckCircle2, AlertCircle } from 'lucide-react';

export function ContactEnquiryForm() {
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [company, setCompany] = useState('');
  const [subject, setSubject] = useState('General TRENDVEX Consultation');
  const [message, setMessage] = useState('');
  const [website, setWebsite] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [result, setResult] = useState<{ ok: boolean; savedOnly?: boolean; text: string } | null>(null);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setResult(null);
    setSubmitting(true);
    try {
      const res = await fetch('/api/contact', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          name: name.trim(),
          email: email.trim(),
          company: company.trim(),
          subject: subject.trim(),
          service: subject.trim(),
          message: message.trim(),
          website,
        }),
      });
      const json = await res.json();
      if (!res.ok) throw new Error(json?.detail || 'Unable to submit enquiry.');
      const saved = Boolean(json.saved || json.email_delivered);
      setResult({
        ok: saved,
        savedOnly: false,
        text: saved ? (json.message || 'Your enquiry has been received successfully.') : (json.detail || 'Unable to submit enquiry.'),
      });
      if (saved) {
        setName('');
        setEmail('');
        setCompany('');
        setMessage('');
        setWebsite('');
      }
    } catch (err) {
      setResult({ ok: false, text: err instanceof Error ? err.message : 'Unable to send enquiry.' });
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <form onSubmit={handleSubmit} className="liquid-glass glass-glow-widget p-6 sm:p-8 space-y-4">
      <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
        <div>
          <label htmlFor="c-name" className="block text-xs font-medium text-[#14122B] mb-1">Full Name *</label>
          <input id="c-name" required value={name} onChange={(e) => setName(e.target.value)} placeholder="Your full name" className="w-full rounded-xl liquid-glass-input px-3.5 py-2.5 text-sm" />
        </div>
        <div>
          <label htmlFor="c-email" className="block text-xs font-medium text-[#14122B] mb-1">Email Address *</label>
          <input id="c-email" type="email" required value={email} onChange={(e) => setEmail(e.target.value)} placeholder="you@company.com" className="w-full rounded-xl liquid-glass-input px-3.5 py-2.5 text-sm" />
        </div>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
        <div>
          <label htmlFor="c-company" className="block text-xs font-medium text-[#14122B] mb-1">Company / Brand (optional)</label>
          <input id="c-company" value={company} onChange={(e) => setCompany(e.target.value)} placeholder="Brand or studio" className="w-full rounded-xl liquid-glass-input px-3.5 py-2.5 text-sm" />
        </div>
        <div>
          <label htmlFor="c-subject" className="block text-xs font-medium text-[#14122B] mb-1">Enquiry Subject *</label>
          <input id="c-subject" required value={subject} onChange={(e) => setSubject(e.target.value)} className="w-full rounded-xl liquid-glass-input px-3.5 py-2.5 text-sm" />
        </div>
      </div>

      <input type="text" name="website" value={website} onChange={(e) => setWebsite(e.target.value)} className="hidden" tabIndex={-1} autoComplete="off" aria-hidden="true" />

      <div>
        <label htmlFor="c-msg" className="block text-xs font-medium text-[#14122B] mb-1">Message *</label>
        <textarea id="c-msg" rows={5} required minLength={10} value={message} onChange={(e) => setMessage(e.target.value)} placeholder="Tell us about your YouTube or X analytics goals..." className="w-full rounded-xl liquid-glass-input px-3.5 py-2.5 text-sm" />
      </div>

      {result && (
        <div className={`flex items-center gap-2 rounded-xl px-3.5 py-2.5 text-xs border ${result.ok ? 'bg-emerald-50 border-emerald-200 text-emerald-800' : result.savedOnly ? 'bg-amber-50 border-amber-200 text-amber-800' : 'bg-rose-50 border-rose-200 text-rose-800'}`}>
          {result.ok ? <CheckCircle2 className="w-4 h-4 shrink-0" /> : <AlertCircle className="w-4 h-4 shrink-0" />}
          <span>{result.text}</span>
        </div>
      )}

      <button type="submit" disabled={submitting} className="liquid-glass-btn-primary px-6 py-2.5 rounded-full text-sm font-semibold inline-flex items-center gap-2 cursor-pointer disabled:opacity-50">
        <Send className="w-4 h-4" />
        <span>{submitting ? 'Sending...' : 'Send Enquiry'}</span>
      </button>
    </form>
  );
}
