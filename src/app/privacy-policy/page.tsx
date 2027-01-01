import type { Metadata } from 'next';
import { SeoPageLayout } from '@/components/seo/SeoPageLayout';

export const metadata: Metadata = {
  title: 'Privacy Policy',
  description:
    'How TRENDVEX handles account credentials, hashed passwords, OTP verification tokens, session cookies, website enquiries, and user data isolation.',
  alternates: { canonical: 'https://trendvex.in/privacy-policy' },
};

export default function PrivacyPolicyPage() {
  return (
    <SeoPageLayout
      breadcrumbs={[{ label: 'Home', href: '/' }, { label: 'Privacy Policy', href: '/privacy-policy' }]}
      badge="Legal"
      title="Privacy Policy"
      subtitle="Clear information on how TRENDVEX stores, protects, and isolates your account data."
    >
      <div className="liquid-glass p-6 sm:p-8 space-y-4 text-sm text-[#5B5675] leading-relaxed">
        <p>
          TRENDVEX collects your full name, email address, securely hashed password (BCrypt — never plaintext), salted SHA-256 hashes of single-use verification codes, and hashed opaque session tokens strictly to provide authentication and per-user data isolation.
        </p>
        <p>
          Saved social media analyses and reports are bound to your account identifier so other users cannot access them. Website enquiries submitted through the contact form are stored in the database and delivered to our configured enquiry inbox with your email address set as Reply-To.
        </p>
        <p>
          You may request account deletion at any time from your authenticated My Account page, which immediately revokes all active sessions.
        </p>
      </div>
    </SeoPageLayout>
  );
}
