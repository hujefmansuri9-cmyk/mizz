import React from 'react';

export function ReelHistoryChart({ data = [], dailyLimit = 30, compact = false }) {
  const maxVal = Math.max(dailyLimit, ...data.map((d) => d.totalReels || 0), 10);
  const limitPct = Math.min(100, (dailyLimit / maxVal) * 100);

  return (
    <div className="relative w-full">
      {/* Limit reference line */}
      <div
        className="pointer-events-none absolute left-0 right-0 z-10 border-t border-dashed border-amber-400/60"
        style={{ bottom: `calc(${limitPct}% * 0.8 + 24px)` }}
      >
        <span className="absolute -top-5 right-0 rounded bg-amber-400/15 px-1.5 py-0.5 text-[10px] font-semibold text-amber-300">
          Limit: {dailyLimit}
        </span>
      </div>

      <div className="flex h-48 items-end gap-1.5 pt-6">
        {data.map((item) => {
          const val = item.totalReels || 0;
          const heightPct = Math.max(4, Math.round((val / maxVal) * 100));
          const barColor =
            val >= dailyLimit
              ? 'bg-rose-400'
              : val >= dailyLimit * 0.8
              ? 'bg-amber-400'
              : 'bg-indigo-400';

          const label = compact ? item.date.slice(8) : item.date.slice(5);

          return (
            <div key={item.date} className="group flex flex-1 flex-col items-center gap-1.5 h-full justify-end">
              <div className="relative flex w-full flex-1 items-end justify-center">
                <div
                  className={`w-full max-w-[26px] rounded-t-md transition-all ${barColor}`}
                  style={{ height: `${heightPct}%` }}
                  title={`${item.date}: ${val} reels`}
                />
              </div>
              {(!compact || Number(label) % 5 === 0 || label === data[data.length - 1]?.date.slice(8)) && (
                <span className="text-[10px] text-slate-400">{label}</span>
              )}
              {compact && Number(label) % 5 !== 0 && label !== data[data.length - 1]?.date.slice(8) && (
                <span className="text-[10px] text-transparent">.</span>
              )}
            </div>
          );
        })}
      </div>
    </div>
  );
}
