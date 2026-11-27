import React from 'react';
import { Award, CheckCircle2, Flame, Lock, Shield } from 'lucide-react';

export default function StreaksPage({ overview }) {
  const { gamification } = overview;

  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-bold text-white">Streaks & Achievements</h2>
        <p className="text-sm text-slate-400">
          Every day you finish below your reel cap builds momentum and unlocks new milestones.
        </p>
      </div>

      {/* Top Metric Cards */}
      <div className="grid gap-4 sm:grid-cols-3">
        <div className="rounded-2xl border border-amber-400/30 bg-[#111827] p-5">
          <div className="flex items-center gap-2 text-xs font-semibold uppercase text-amber-300">
            <Flame className="h-4 w-4" />
            Current Streak
          </div>
          <p className="mt-2 text-3xl font-bold text-white">{gamification.currentStreak} days</p>
        </div>
        <div className="rounded-2xl border border-indigo-400/30 bg-[#111827] p-5">
          <div className="flex items-center gap-2 text-xs font-semibold uppercase text-indigo-300">
            <Award className="h-4 w-4" />
            Best Streak
          </div>
          <p className="mt-2 text-3xl font-bold text-white">{gamification.bestStreak} days</p>
        </div>
        <div className="rounded-2xl border border-emerald-400/30 bg-[#111827] p-5">
          <div className="flex items-center gap-2 text-xs font-semibold uppercase text-emerald-300">
            <Shield className="h-4 w-4" />
            Reels Reclaimed
          </div>
          <p className="mt-2 text-3xl font-bold text-white">{gamification.totalReelsSaved}</p>
        </div>
      </div>

      {/* Badges Grid */}
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
        {gamification.achievements.map((badge) => (
          <div
            key={badge.id}
            className={`rounded-2xl border p-5 transition ${
              badge.unlocked
                ? 'border-emerald-500/40 bg-[#111827]'
                : 'border-slate-800 bg-[#0D1320] opacity-75'
            }`}
          >
            <div className="flex items-start justify-between gap-2">
              <div
                className={`flex h-10 w-10 items-center justify-center rounded-xl ${
                  badge.unlocked ? 'bg-emerald-500/15 text-emerald-400' : 'bg-slate-800 text-slate-500'
                }`}
              >
                {badge.unlocked ? <CheckCircle2 className="h-5 w-5" /> : <Lock className="h-5 w-5" />}
              </div>
              <span className="rounded-full bg-slate-800 px-2.5 py-0.5 text-xs font-semibold text-slate-300">
                {badge.progress}
              </span>
            </div>
            <h3 className="mt-3 text-base font-semibold text-white">{badge.title}</h3>
            <p className="mt-1 text-xs leading-relaxed text-slate-400">{badge.description}</p>
          </div>
        ))}
      </div>
    </div>
  );
}
