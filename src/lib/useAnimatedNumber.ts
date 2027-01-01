'use client';

import { useEffect, useState } from 'react';

export function useAnimatedNumber(target: number | null, durationMs = 550): number | null {
  const [display, setDisplay] = useState<number | null>(target);

  useEffect(() => {
    if (target === null || target === undefined || Number.isNaN(target)) {
      setDisplay(null);
      return;
    }

    if (typeof window !== 'undefined' && window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
      setDisplay(target);
      return;
    }

    let raf = 0;
    const startVal = display ?? 0;
    const startTime = performance.now();
    const isDecimal = !Number.isInteger(target);

    const tick = (now: number) => {
      const elapsed = now - startTime;
      const t = Math.min(1, elapsed / durationMs);
      const eased = 1 - Math.pow(1 - t, 3);
      const next = startVal + (target - startVal) * eased;
      setDisplay(isDecimal ? Math.round(next * 100) / 100 : Math.round(next));
      if (t < 1) {
        raf = requestAnimationFrame(tick);
      } else {
        setDisplay(target);
      }
    };

    raf = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(raf);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [target, durationMs]);

  return display;
}
