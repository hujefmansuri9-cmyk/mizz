import React, { useEffect, useState } from 'react';
import { RefreshCw, ShieldAlert, Sparkles } from 'lucide-react';
import BrainMascot, { getMoodFromUsage } from '../components/BrainMascot';
import { ReelHistoryChart } from '../components/UsageCharts';
import { api } from '../api/client';

const APP_META = [
  { key: 'instagram', label: 'Instagram Reels', color: 'bg-pink-500' },
  { key: 'youtube', label: 'YouTube Shorts', color: 'bg-rose-500' },
  { key: 'facebook', label: 'Facebook Reels', color: 'bg-blue-500' },
  { key: 'snapchat', label: 'Snapchat Spotlight', color: 'bg-yellow-400' }
];

export default function StatsPage({ overview, offlineMode = false, grayscaleActive = false, onOpenUnlock }) {
  const [range, setRange] = useState('weekly');
  const [aiReport, setAiReport] = useState(null);
  const [loadingAi, setLoadingAi] = useState(false);

  const loadAiSummary = async () => {
    if (offlineMode) return;
    setLoadingAi(true);
    try {
      const data = await api.getAiSummary();
      setAiReport(data);
    } catch {
      // ignore if offline
    } finally {
      setLoadingAi(false);
    }
  };

  useEffect(() => {
    loadAiSummary();
  }, [overview?.today?.totalReels, offlineMode]);

  const { today, limits, history30Days, gamification } = overview;
  const effectiveGrayscale = grayscaleActive || today.grayscaleTriggered;
  const mood = getMoodFromUsage(today.totalReels, limits.globalDailyLimit, effectiveGrayscale);
  const pct = Math.min(100, Math.round((today.totalReels / Math.max(limits.globalDailyLimit, 1)) * 100));
  const chartData = range === 'weekly' ? history30Days.slice(-7) : history30Days;

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h2 className="text-2xl font-bold text-white">Stats & Insights</h2>
          <p className="text-sm text-slate-400">
            All reel counting runs on-device. Only daily totals sync with your dashboard.
          </p>
        </div>
        <div className="rounded-full border border-amber-400/40 bg-amber-400/10 px-4 py-1.5 text-sm font-semibold text-amber-300">
          Current Streak: {gamification.currentStreak} days
        </div>
      </div>

      {effectiveGrayscale && (
        <div className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-rose-500/50 bg-rose-500/10 p-4">
          <div className="flex items-center gap-3">
            <ShieldAlert className="h-5 w-5 text-rose-400" />
            <div>
              <p className="text-sm font-bold text-white">Grayscale Mode Active</p>
              <p className="text-xs text-slate-300">
                Normal colors automatically restore at midnight, or pass an unlock challenge.
              </p>
            </div>
          </div>
          {onOpenUnlock && (
            <button
              onClick={onOpenUnlock}
              className="rounded-xl bg-indigo-500 px-4 py-2 text-xs font-semibold text-slate-950 hover:bg-indigo-400"
            >
              Unlock Challenge
            </button>
          )}
        </div>
      )}

      {/* Hero summary + Brain Mascot */}
      <div className="grid gap-4 md:grid-cols-3">
        <div className="flex items-center justify-between rounded-2xl border border-slate-800 bg-[#111827] p-6 md:col-span-2">
          <div>
            <span className="text-xs font-semibold uppercase tracking-wider text-slate-400">
              Today&apos;s Progress
            </span>
            <div className="mt-2 flex items-baseline gap-2">
              <span className="text-4xl font-bold text-white">{today.totalReels}</span>
              <span className="text-sm text-slate-400">/ {limits.globalDailyLimit} daily limit</span>
            </div>
            <div className="mt-4 h-2.5 w-64 max-w-full overflow-hidden rounded-full bg-slate-800">
              <div
                className={`h-full rounded-full transition-all ${
                  pct >= 100 ? 'bg-rose-400' : pct >= 80 ? 'bg-amber-400' : 'bg-indigo-400'
                }`}
                style={{ width: `${pct}%` }}
              />
            </div>
            <p className="mt-2 text-xs text-slate-400">
              {effectiveGrayscale
                ? 'Grayscale limit triggered today.'
                : `${Math.max(0, limits.globalDailyLimit - today.totalReels)} reels remaining before grayscale.`}
            </p>
          </div>
          <BrainMascot mood={mood} size={104} />
        </div>

        {/* Today Per-App */}
        <div className="rounded-2xl border border-slate-800 bg-[#111827] p-5">
          <h3 className="text-sm font-semibold text-white">Today by Platform</h3>
          <div className="mt-4 space-y-3">
            {APP_META.map((app) => {
              const count = today.appTotals?.[app.key] || 0;
              const widthPct = Math.min(100, Math.round((count / Math.max(today.totalReels, 1)) * 100));
              return (
                <div key={app.key}>
                  <div className="flex justify-between text-xs">
                    <span className="text-slate-300">{app.label}</span>
                    <span className="font-semibold text-slate-200">{count}</span>
                  </div>
                  <div className="mt-1 h-1.5 w-full rounded-full bg-slate-800">
                    <div className={`h-full rounded-full ${app.color}`} style={{ width: `${widthPct}%` }} />
                  </div>
                </div>
              );
            })}
          </div>
        </div>
      </div>

      {/* Weekly / Monthly Chart */}
      <div className="rounded-2xl border border-slate-800 bg-[#111827] p-6">
        <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
          <h3 className="text-base font-semibold text-white">
            {range === 'weekly' ? '7-Day Reel Activity' : '30-Day Monthly Trend'}
          </h3>
          <div className="inline-flex rounded-xl border border-slate-800 bg-slate-900 p-1">
            {['weekly', 'monthly'].map((tab) => (
              <button
                key={tab}
                onClick={() => setRange(tab)}
                className={`rounded-lg px-3 py-1.5 text-xs font-semibold capitalize transition ${
                  range === tab ? 'bg-indigo-500 text-slate-950' : 'text-slate-400 hover:text-white'
                }`}
              >
                {tab}
              </button>
            ))}
          </div>
        </div>
        <ReelHistoryChart
          data={chartData}
          dailyLimit={limits.globalDailyLimit}
          compact={range === 'monthly'}
        />
      </div>

      {/* Weekly AI Coach Summary & Tips */}
      {!offlineMode && (
        <div className="rounded-2xl border border-indigo-500/30 bg-gradient-to-br from-[#111827] to-[#171E36] p-6">
          <div className="flex items-center justify-between gap-3">
            <div className="flex items-center gap-2">
              <Sparkles className="h-5 w-5 text-indigo-400" />
              <h3 className="text-base font-semibold text-white">Weekly AI Coach Summary & Tips</h3>
            </div>
            <button
              onClick={loadAiSummary}
              disabled={loadingAi}
              className="inline-flex items-center gap-1.5 rounded-lg border border-slate-700 px-3 py-1.5 text-xs font-medium text-slate-300 hover:border-indigo-400 hover:text-white"
            >
              <RefreshCw className={`h-3.5 w-3.5 ${loadingAi ? 'animate-spin' : ''}`} />
              Refresh
            </button>
          </div>

          {aiReport ? (
            <div className="mt-4 space-y-3">
              <p className="text-lg font-semibold text-indigo-300">{aiReport.headline}</p>
              <p className="text-sm leading-relaxed text-slate-300">{aiReport.summary}</p>
              <ul className="mt-3 space-y-2">
                {aiReport.tips.map((tip, i) => (
                  <li
                    key={i}
                    className="flex items-start gap-2.5 rounded-xl border border-slate-800/80 bg-slate-900/60 p-3 text-xs text-slate-300"
                  >
                    <span className="mt-0.5 flex h-5 w-5 shrink-0 items-center justify-center rounded-full bg-indigo-500/20 text-[11px] font-bold text-indigo-300">
                      {i + 1}
                    </span>
                    <span>{tip}</span>
                  </li>
                ))}
              </ul>
            </div>
          ) : (
            <p className="mt-3 text-sm text-slate-400">Analyzing your weekly reel habits...</p>
          )}
        </div>
      )}
    </div>
  );
}
