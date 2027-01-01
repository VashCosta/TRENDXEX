import { redirect } from 'next/navigation';

export default function HookStrategyRedirectPage() {
  redirect('/dashboard');
}
