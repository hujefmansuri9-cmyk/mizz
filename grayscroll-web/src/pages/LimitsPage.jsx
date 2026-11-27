import React, { useState } from 'react';
import { Clock, Plus, ShieldCheck, Trash2 } from 'lucide-react';
import { api } from '../api/client';
import { grayScrollNative } from '../native/grayScrollNative';

const APP_LIMIT_FIELDS = [
  { key: 'instagramLimit', label: 'Instagram Reels' },
  { key: 'youtubeLimit', label: 'YouTube Shorts' },
  { key: 'facebookLimit', label: 'Facebook Reels' },
  { key: 'snapchatLimit', label: 'Snapchat Spotlight' }
];

function pad2(n) {
  return String(n).padStart(2, '0');
}

export default function LimitsPage({ overview, offlineMode = false, onUpdated }) {
  const [limits, setLimits] = useState(overview.limits);
  const [schedules, setSchedules] = useState(overview.focusSchedules || []);
  const [saving, setSaving] = useState(false);
  const [savedMsg, setSavedMsg] = useState('');

  const [newName, setNewName] = useState('Evening Deep Work');
  const [newStart, setNewStart] = useState('18:00');
  const [newEnd, setNewEnd] = useState('20:00');

  const handleSave = async (nextLimits = limits, nextSchedules = schedules) => {
    setSaving(true);
    setSavedMsg('');
    try {
      // Apply immediately to the native Android plugin (or browser fallback)
      await grayScrollNative.setLimit(nextLimits.globalDailyLimit, {
        perAppEnabled: nextLimits.perAppEnabled,
        instagramLimit: nextLimits.instagramLimit,
        youtubeLimit: nextLimits.youtubeLimit,
        facebookLimit: nextLimits.facebookLimit,
        snapchatLimit: nextLimits.snapchatLimit
      });
      await grayScrollNative.setFocusSchedules(nextSchedules);

      if (!offlineMode) {
        const updated = await api.saveLimits({
          limits: nextLimits,
          focusSchedules: nextSchedules
        });
        setLimits(updated.limits);
        setSchedules(updated.focusSchedules);
      }

      setSavedMsg(
        grayScrollNative.isNative()
          ? 'Saved and applied immediately on your phone!'
          : 'Saved! Your Android app will apply these rules on next sync.'
      );
      onUpdated();
    } finally {
      setSaving(false);
    }
  };

  const addCustomSchedule = () => {
    const [sh, sm] = newStart.split(':').map(Number);
    const [eh, em] = newEnd.split(':').map(Number);
    const created = [
      ...schedules,
      {
        name: newName.trim() || 'Custom Focus',
        modeType: 'CUSTOM',
        startHour: sh || 18,
        startMinute: sm || 0,
        endHour: eh || 20,
        endMinute: em || 0,
        daysMask: 127,
        enabled: true
      }
    ];
    setSchedules(created);
    handleSave(limits, created);
  };

  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-bold text-white">Set Limits & Focus Schedules</h2>
        <p className="text-sm text-slate-400">
          {grayScrollNative.isNative()
            ? 'Updates apply immediately on-device and sync with your web account.'
            : 'Limits configured here automatically push down to your paired Android device.'}
        </p>
      </div>

      {savedMsg && (
        <div className="rounded-xl border border-emerald-500/40 bg-emerald-500/10 p-3.5 text-sm text-emerald-300">
          {savedMsg}
        </div>
      )}

      {/* Global + Per-App Limits */}
      <div className="rounded-2xl border border-slate-800 bg-[#111827] p-6 space-y-6">
        <div>
          <div className="flex items-center justify-between">
            <h3 className="text-base font-semibold text-white">Global Daily Reel Limit</h3>
            <input
              type="number"
              min={1}
              max={500}
              value={limits.globalDailyLimit}
              onChange={(e) =>
                setLimits({ ...limits, globalDailyLimit: Number(e.target.value) || 1 })
              }
              className="w-24 rounded-xl border border-slate-700 bg-slate-900 px-3 py-1.5 text-right text-sm font-bold text-white outline-none focus:border-indigo-400"
            />
          </div>
          <input
            type="range"
            min={5}
            max={200}
            value={Math.min(200, Math.max(5, limits.globalDailyLimit))}
            onChange={(e) => setLimits({ ...limits, globalDailyLimit: Number(e.target.value) })}
            className="mt-3 w-full accent-indigo-400"
          />
          <p className="mt-1 text-xs text-slate-400">
            Gentle notification at 80% ({Math.round(limits.globalDailyLimit * 0.8)} reels), grayscale at 100%.
          </p>
        </div>

        <div className="border-t border-slate-800 pt-5">
          <div className="flex items-center justify-between">
            <div>
              <h3 className="text-sm font-semibold text-white">Per-App Reel Caps</h3>
              <p className="text-xs text-slate-400">
                Trigger grayscale early if a single platform exceeds its cap.
              </p>
            </div>
            <label className="inline-flex cursor-pointer items-center gap-2">
              <input
                type="checkbox"
                checked={limits.perAppEnabled}
                onChange={(e) => setLimits({ ...limits, perAppEnabled: e.target.checked })}
                className="h-4 w-4 accent-indigo-400"
              />
              <span className="text-xs font-medium text-slate-300">Enabled</span>
            </label>
          </div>

          {limits.perAppEnabled && (
            <div className="mt-4 grid gap-4 sm:grid-cols-2">
              {APP_LIMIT_FIELDS.map((field) => (
                <div key={field.key} className="rounded-xl border border-slate-800 bg-slate-900/60 p-4">
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-medium text-slate-300">{field.label}</span>
                    <input
                      type="number"
                      min={1}
                      max={300}
                      value={limits[field.key]}
                      onChange={(e) =>
                        setLimits({ ...limits, [field.key]: Number(e.target.value) || 1 })
                      }
                      className="w-20 rounded-lg border border-slate-700 bg-slate-950 px-2 py-1 text-right text-xs font-semibold text-white"
                    />
                  </div>
                  <input
                    type="range"
                    min={1}
                    max={100}
                    value={Math.min(100, Math.max(1, limits[field.key]))}
                    onChange={(e) => setLimits({ ...limits, [field.key]: Number(e.target.value) })}
                    className="mt-2.5 w-full accent-indigo-400"
                  />
                </div>
              ))}
            </div>
          )}
        </div>

        <div className="border-t border-slate-800 pt-5">
          <div className="flex items-center gap-2 text-sm font-semibold text-white">
            <ShieldCheck className="h-4 w-4 text-emerald-400" />
            Trusted-Person Accountability Note
          </div>
          <p className="mt-1 text-xs text-slate-400">
            Configure the actual Trusted-Person PIN in the <span className="text-slate-200">Permissions &amp; ADB</span> tab on your phone.
          </p>
          <input
            type="text"
            placeholder="e.g., Mom or Best Friend"
            value={limits.trustedPinHolder || ''}
            onChange={(e) => setLimits({ ...limits, trustedPinHolder: e.target.value })}
            className="mt-2.5 w-full max-w-sm rounded-xl border border-slate-700 bg-slate-900 px-3.5 py-2 text-sm text-white outline-none focus:border-indigo-400"
          />
        </div>

        <button
          onClick={() => handleSave()}
          disabled={saving}
          className="rounded-xl bg-indigo-500 px-5 py-2.5 text-sm font-semibold text-slate-950 transition hover:bg-indigo-400 disabled:opacity-50"
        >
          {saving ? 'Saving...' : 'Save & Sync Limits'}
        </button>
      </div>

      {/* Scheduled Focus Modes */}
      <div className="rounded-2xl border border-slate-800 bg-[#111827] p-6">
        <div className="flex items-center gap-2">
          <Clock className="h-5 w-5 text-indigo-400" />
          <h3 className="text-base font-semibold text-white">Scheduled Focus Modes</h3>
        </div>
        <p className="mt-1 text-xs text-slate-400">
          Automatically switch the phone to grayscale during study or sleep windows.
        </p>

        <div className="mt-4 space-y-3">
          {schedules.map((s, idx) => (
            <div
              key={`${s.name}-${idx}`}
              className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-slate-800 bg-slate-900/60 p-4"
            >
              <div>
                <div className="flex items-center gap-2">
                  <span className="text-sm font-semibold text-white">{s.name}</span>
                  <span className="rounded bg-slate-800 px-2 py-0.5 text-[10px] font-semibold text-slate-300">
                    {s.modeType}
                  </span>
                </div>
                <p className="mt-0.5 text-xs text-slate-400">
                  {pad2(s.startHour)}:{pad2(s.startMinute)} – {pad2(s.endHour)}:{pad2(s.endMinute)} daily
                </p>
              </div>
              <div className="flex items-center gap-3">
                <label className="inline-flex cursor-pointer items-center gap-2 text-xs text-slate-300">
                  <input
                    type="checkbox"
                    checked={s.enabled}
                    onChange={(e) => {
                      const next = schedules.map((item, i) =>
                        i === idx ? { ...item, enabled: e.target.checked } : item
                      );
                      setSchedules(next);
                      handleSave(limits, next);
                    }}
                    className="h-4 w-4 accent-indigo-400"
                  />
                  Active
                </label>
                {s.modeType === 'CUSTOM' && (
                  <button
                    onClick={() => {
                      const next = schedules.filter((_, i) => i !== idx);
                      setSchedules(next);
                      handleSave(limits, next);
                    }}
                    className="text-slate-400 hover:text-rose-400"
                    title="Delete schedule"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                )}
              </div>
            </div>
          ))}
        </div>

        <div className="mt-5 flex flex-wrap items-end gap-3 border-t border-slate-800 pt-4">
          <div>
            <label className="mb-1 block text-xs text-slate-400">Schedule Name</label>
            <input
              type="text"
              value={newName}
              onChange={(e) => setNewName(e.target.value)}
              className="rounded-xl border border-slate-700 bg-slate-900 px-3 py-2 text-xs text-white"
            />
          </div>
          <div>
            <label className="mb-1 block text-xs text-slate-400">Start</label>
            <input
              type="time"
              value={newStart}
              onChange={(e) => setNewStart(e.target.value)}
              className="rounded-xl border border-slate-700 bg-slate-900 px-3 py-2 text-xs text-white"
            />
          </div>
          <div>
            <label className="mb-1 block text-xs text-slate-400">End</label>
            <input
              type="time"
              value={newEnd}
              onChange={(e) => setNewEnd(e.target.value)}
              className="rounded-xl border border-slate-700 bg-slate-900 px-3 py-2 text-xs text-white"
            />
          </div>
          <button
            onClick={addCustomSchedule}
            className="inline-flex items-center gap-1.5 rounded-xl border border-indigo-400/50 bg-indigo-500/15 px-4 py-2 text-xs font-semibold text-indigo-300 hover:bg-indigo-500/25"
          >
            <Plus className="h-3.5 w-3.5" />
            Add Focus Window
          </button>
        </div>
      </div>
    </div>
  );
}
