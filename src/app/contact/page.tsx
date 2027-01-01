import type { Metadata } from 'next';
import { SeoPageLayout } from '@/components/seo/SeoPageLayout';
import { ContactEnquiryForm } from '@/components/seo/ContactEnquiryForm';

export const metadata: Metadata = {
  title: 'Contact — Social Analytics Enquiries',
  description:
    'Send an enquiry to the TRENDVEX team about YouTube analytics, X content intelligence, custom reporting, or platform integrations.',
  alternates: { canonical: 'https://trendvex.in/contact' },
};

export default function ContactPage() {
  return (
    <SeoPageLayout
      breadcrumbs={[{ label: 'Home', href: '/' }, { label: 'Contact', href: '/contact' }]}
      badge="Contact"
      title="Let's Talk About Your Social Intelligence Goals"
      subtitle="Submit an enquiry below. Every submission is validated, stored securely, and routed to our team when transactional email delivery is configured."
    >
      <ContactEnquiryForm />
    </SeoPageLayout>
  );
}
