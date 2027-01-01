'use client';

import React, { Suspense } from 'react';
import { useParams, useRouter } from 'next/navigation';
import Link from 'next/link';
import { ArrowLeft, Loader2 } from 'lucide-react';
import { AppLayout } from '@/components/layout/AppLayout';
import { SameUiAnalysisWorkspace } from '@/components/landing/SameUiAnalysisWorkspace';

function UnifiedAnalysisView() {
  const params = useParams();
  const router = useRouter();
  const analysisId = (params?.id as string) || '';

  return (
    <AppLayout
      title="Results"
      subtitle="Same live results view across the landing page and workspace"
      hideGlobalFilters
      actions={
        <Link
          href="/dashboard"
          className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl bg-white/8 border border-white/15 hover:border-cyan-300/45 text-xs font-semibold text-white transition-colors"
        >
          <ArrowLeft className="w-3.5 h-3.5 text-cyan-300" />
          <span>Back to Results</span>
        </Link>
      }
    >
      <div className="dash-workspace-glow rounded-3xl">
        <SameUiAnalysisWorkspace
          activationTick={1}
          embedded
          loadRecordId={analysisId}
          onClearLoadedRecord={() => router.push('/dashboard')}
        />
      </div>
    </AppLayout>
  );
}

export default function AnalysisDetailPage() {
  return (
    <Suspense
      fallback={
        <AppLayout title="Loading..." hideGlobalFilters>
          <div className="py-24 flex flex-col items-center justify-center space-y-4">
            <Loader2 className="w-8 h-8 text-cyan-300 animate-spin" />
            <p className="text-sm text-slate-300">Loading your result...</p>
          </div>
        </AppLayout>
      }
    >
      <UnifiedAnalysisView />
    </Suspense>
  );
}
