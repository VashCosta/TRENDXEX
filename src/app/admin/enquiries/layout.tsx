import type { Metadata } from 'next';

export const metadata: Metadata = {
  title: 'Admin Enquiries — TRENDVEX',
  robots: { index: false, follow: false },
};

export default function AdminEnquiriesLayout({ children }: { children: React.ReactNode }) {
  return children;
}
