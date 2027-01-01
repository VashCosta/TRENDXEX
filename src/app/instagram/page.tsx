import { redirect } from 'next/navigation';

export default function RemovedPlatformRedirectPage() {
  redirect('/dashboard');
}
