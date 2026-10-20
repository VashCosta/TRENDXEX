'use client';

import React from 'react';
import { ShieldCheck, Clock, CheckCircle2, XCircle, AlertTriangle, Database } from 'lucide-react';
import { DataTransparency } from '@/types/trendvex';

interface TransparencyCardProps {
  transparency: DataTransparency;
  isDemo?: boolean;
}

export function TransparencyCard({ transparency, isDemo }: TransparencyCardProps) {
  const {
    data_source,
    retrieved_fields = [],
    missing_fields = [],
    authorization_status,
    timestamp,
    processing_limitations = []
  } = transparency;

  return (
    <div className="p-6 rounded-2xl bg-[#12121a] border border-[#20202e] space-y-5">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2 border-b border-zinc-800/80 pb-4">
        <div>
          <h3 className="text-base font-bold text-white flex items-center gap-2">
            <ShieldCheck className="w-5 h-5 text-emerald-400" />
            <span>Data Transparency & Platform Audit</span>
          </h3>
          <p className="text-xs text-zinc-400 mt-0.5">
            Full disclosure of API retrieval paths, verified metrics, missing fields, and analytical bounds.
          </p>
        </div>

        {isDemo ? (
          <span className="px-3 py-1 rounded-full bg-red-950/80 border border-red-500/40 text-xs font-bold text-red-300 font-mono tracking-wider">
            DEMO DATA — NOT LIVE
          </span>
        ) : (
          <span className="px-3 py-1 rounded-full bg-emerald-950/80 border border-emerald-500/40 text-xs font-semibold text-emerald-300 font-mono">
            LIVE VERIFIED DATA
          </span>
        )}
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4 text-xs">
        {/* Source */}
        <div className="p-3.5 rounded-xl bg-zinc-900/60 border border-zinc-800/80 space-y-1">
          <span className="text-zinc-400 uppercase tracking-wider text-[10px] font-semibold flex items-center gap-1.5">
            <Database className="w-3.5 h-3.5 text-zinc-400" />
            Payload Source
          </span>
          <p className="font-semibold text-white truncate" title={data_source}>
            {data_source}
          </p>
        </div>

        {/* Auth Status */}
        <div className="p-3.5 rounded-xl bg-zinc-900/60 border border-zinc-800/80 space-y-1">
          <span className="text-zinc-400 uppercase tracking-wider text-[10px] font-semibold flex items-center gap-1.5">
            <CheckCircle2 className="w-3.5 h-3.5 text-emerald-400" />
            Authorization Status
          </span>
          <p className="font-semibold text-emerald-300 truncate" title={authorization_status}>
            {authorization_status}
          </p>
        </div>

        {/* Timestamp */}
        <div className="p-3.5 rounded-xl bg-zinc-900/60 border border-zinc-800/80 space-y-1">
          <span className="text-zinc-400 uppercase tracking-wider text-[10px] font-semibold flex items-center gap-1.5">
            <Clock className="w-3.5 h-3.5 text-zinc-400" />
            Retrieval Timestamp
          </span>
          <p className="font-mono text-zinc-300 truncate">
            {timestamp ? new Date(timestamp).toLocaleString() : 'N/A'}
          </p>
        </div>
      </div>

      {/* Fields Breakdown */}
      <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 text-xs">
        {/* Retrieved Fields */}
        <div className="p-3.5 rounded-xl bg-zinc-900/40 border border-zinc-800/80 space-y-2">
          <span className="text-emerald-400 font-semibold flex items-center gap-1.5 uppercase text-[11px] tracking-wider">
            <CheckCircle2 className="w-3.5 h-3.5" />
            Accessible Fields ({retrieved_fields.length})
          </span>
          <div className="flex flex-wrap gap-1.5">
            {retrieved_fields.map((f, i) => (
              <span key={i} className="px-2 py-0.5 rounded bg-zinc-800/80 border border-zinc-700/60 text-zinc-300 font-mono text-[10px]">
                {f}
              </span>
            ))}
          </div>
        </div>

        {/* Missing Fields */}
        <div className="p-3.5 rounded-xl bg-zinc-900/40 border border-zinc-800/80 space-y-2">
          <span className="text-zinc-400 font-semibold flex items-center gap-1.5 uppercase text-[11px] tracking-wider">
            <XCircle className="w-3.5 h-3.5 text-zinc-500" />
            Undisclosed / Missing Fields ({missing_fields.length})
          </span>
          <div className="flex flex-wrap gap-1.5">
            {missing_fields.length > 0 ? (
              missing_fields.map((f, i) => (
                <span key={i} className="px-2 py-0.5 rounded bg-zinc-900 border border-zinc-800 text-zinc-500 font-mono text-[10px]">
                  {f}
                </span>
              ))
            ) : (
              <span className="text-zinc-500 italic">None</span>
            )}
          </div>
        </div>
      </div>

      {/* Processing Limitations */}
      {processing_limitations.length > 0 && (
        <div className="p-3.5 rounded-xl bg-black/40 border border-zinc-800 text-xs space-y-1.5">
          <span className="text-zinc-400 font-semibold uppercase text-[10px] tracking-wider block">
            Processing Constraints & Guardrails
          </span>
          <ul className="list-disc list-inside space-y-1 text-zinc-400 font-sans leading-relaxed">
            {processing_limitations.map((limit, i) => (
              <li key={i}>{limit}</li>
            ))}
          </ul>
        </div>
      )}
    </div>
  );
}
