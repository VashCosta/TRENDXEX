import Link from 'next/link';

export default function PrivacyPage() {
  return (
    <main className="min-h-screen bg-[#080B14] text-slate-200 px-6 py-16">
      <div className="max-w-3xl mx-auto space-y-6">
        <Link href="/" className="text-xs text-cyan-300 hover:underline">&larr; Back to TRENDVEX</Link>
        <h1 className="text-3xl font-bold text-white">Privacy Policy</h1>
        <p className="text-sm leading-relaxed text-slate-300">
          TRENDVEX stores your account email, name, hashed passwords (never plaintext), salted SHA-256 hashes of one-time verification codes, and hashed session tokens solely to operate authentication and per-user data isolation.
        </p>
        <p className="text-sm leading-relaxed text-slate-300">
          Contact enquiries submitted through our website are stored in the database and delivered to our configured enquiry inbox with your email set as Reply-To. You may request account deletion at any time from your My Account page.
        </p>
      </div>
    </main>
  );
}
