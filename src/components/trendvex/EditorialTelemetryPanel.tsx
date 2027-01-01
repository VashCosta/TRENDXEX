'use client';

import React from 'react';

export interface TelemetryMetric {
  label: string;
  value: string;
  unit?: string;
  hint?: string;
}

export interface ScanCardMetric {
  eyebrow: string;
  value: string;
  unit?: string;
  label: string;
  scanCode: string;
}

interface EditorialTelemetryPanelProps {
  title: string;
  subtitle: string;
  badge?: string;
  metrics: TelemetryMetric[];
  /** Optional 0..100 values to shape the 32-bar equalizer spectrum from real data */
  series?: number[];
  active?: boolean;
  footnote?: string;
}

export function EditorialTelemetryPanel({
  title,
  subtitle,
  badge = 'Live Summary',
  metrics,
  active = false,
  footnote,
}: EditorialTelemetryPanelProps) {
  return (
    <section className="dash-rainbow-panel relative rounded-2xl p-6 sm:p-7 overflow-hidden">
      <div className="dash-rainbow-ribbon" aria-hidden="true" />
      <div className="relative z-10 space-y-5">
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div className="space-y-1">
            <h2 className="tvx-editorial-heading dash-rainbow-heading text-2xl sm:text-[28px] font-bold inline-block">
              {title}
            </h2>
            <p className="tvx-editorial-sans text-sm text-[#334155] max-w-2xl leading-relaxed">
              {subtitle}
            </p>
          </div>
          <span className="dash-rainbow-pill inline-flex items-center gap-2 px-3.5 py-1.5 rounded-full text-xs font-bold">
            <span
              className={`w-2 h-2 rounded-full bg-gradient-to-tr from-cyan-400 via-fuchsia-500 to-amber-400 ${
                active ? 'animate-ping' : 'animate-pulse'
              }`}
            />
            <span>{badge}</span>
          </span>
        </div>

        <div className="grid grid-cols-2 lg:grid-cols-4 gap-4 sm:gap-5 border-t border-slate-200/90 pt-5">
          {metrics.map((m, idx) => (
            <div
              key={m.label}
              className="dash-rainbow-stat group rounded-xl p-3.5 transition-all duration-300"
              data-hue={idx % 4}
            >
              <div className="text-xs uppercase tracking-[0.06em] text-[#475569] font-bold">
                {m.label}
              </div>
              <div className="flex items-baseline gap-1.5 mt-1">
                <span className="tvx-editorial-heading tvx-tabular dash-rainbow-stat-val text-2xl sm:text-3xl font-bold text-[#111827]">
                  {m.value}
                </span>
                {m.unit && (
                  <span className="text-sm font-bold text-fuchsia-700">{m.unit}</span>
                )}
              </div>
              {m.hint && (
                <div className="text-xs text-[#475569] leading-snug mt-0.5">{m.hint}</div>
              )}
            </div>
          ))}
        </div>

        {footnote && (
          <div className="pt-3 border-t border-slate-200/80 flex flex-wrap items-center justify-between gap-2 text-xs text-[#475569]">
            <span>{footnote}</span>
          </div>
        )}
      </div>
    </section>
  );
}

interface EditorialScanStripProps {
  items: [ScanCardMetric, ScanCardMetric, ScanCardMetric];
}

export function EditorialScanStrip({ items }: EditorialScanStripProps) {
  return (
    <div className="tvx-scan-grid">
      {items.map((item) => (
        <div key={item.label} className="tvx-scan-card group">
          <div className="tvx-scan-ruler" aria-hidden="true" />
          <div className="tvx-scan-laser" aria-hidden="true" />
          <div className="relative z-10 flex flex-col justify-between h-full space-y-5">
            <div className="flex items-center justify-between gap-2">
              <span className="text-xs uppercase tracking-[0.06em] text-[#475569] font-semibold">
                {item.eyebrow}
              </span>
              <span className="tvx-scan-readout text-[11px] font-semibold text-indigo-700">
                {item.scanCode}
              </span>
            </div>
            <div className="space-y-1">
              <div className="flex items-baseline gap-1.5">
                <span className="tvx-editorial-heading tvx-tabular text-3xl sm:text-4xl font-bold text-[#111827]">
                  {item.value}
                </span>
                {item.unit && (
                  <span className="text-sm font-semibold text-indigo-700">{item.unit}</span>
                )}
              </div>
              <p className="tvx-editorial-sans text-xs sm:text-[13px] text-[#334155]">{item.label}</p>
            </div>
          </div>
        </div>
      ))}
    </div>
  );
}
