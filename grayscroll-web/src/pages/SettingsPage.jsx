import React, { useState } from 'react';
import { LogOut, Server, Smartphone, Terminal } from 'lucide-react';
import { api, getApiBaseUrl, setApiBaseUrl } from '../api/client';
import { grayScrollNative } from '../native/grayScrollNative';

export default function SettingsPage({ user, offlineMode = false, onOpenSetup, onSignOut }) {
  const [pairingCode, setPairingCode] = useState('');
  const [loading, setLoading] = useState(false);
  const [backendUrl, setBackendUrl] = useState(getApiBaseUrl());
  const [savedUrlMsg, setSavedUrlMsg] = useState('');

  const generateCode = async () => {
    setLoading(true);
    try {
      const res = await api.createPairingCode();
      setPairingCode(res.pairingCode);
    } finally {
      setLoading(false);
    }
  };

  const handleSaveBackendUrl = (e) => {
    e.preventDefault();
    setApiBaseUrl(backendUrl);
    setSavedUrlMsg('Backend URL updated.');
  };

  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-bold text-white">Settings & Sync</h2>
        <p className="text-sm text-slate-400">
          {offlineMode
            ? 'Running in On-Device Offline Mode'
            : `Signed in as ${user.name} (${user.email})`}
        </p>
      </div>

      {grayScrollNative.isNative() && (
        <div className="rounded-2xl border border-slate-800 bg-[#111827] p-6">
          <div className="flex items-center gap-2">
            <Server className="h-5 w-5 text-indigo-400" />
            <h3 className="text-base font-semibold text-white">Backend Server URL</h3>
          </div>
          <p className="mt-1 text-xs text-slate-400">
            Use <code className="text-slate-200">http://10.0.2.2:4000</code> for Android Emulator, or{' '}
            <code className="text-slate-200">http://&lt;your-PC-LAN-IP&gt;:4000</code> on a real phone over Wi-Fi.
          </p>
          <form onSubmit={handleSaveBackendUrl} className="mt-3 flex flex-wrap gap-2">
            <input
              type="url"
              value={backendUrl}
              onChange={(e) => setBackendUrl(e.target.value)}
              className="flex-1 min-w-[220px] rounded-xl border border-slate-700 bg-slate-900 px-3.5 py-2 text-xs text-white"
            />
            <button
              type="submit"
              className="rounded-xl bg-indigo-500 px-4 py-2 text-xs font-semibold text-slate-950 hover:bg-indigo-400"
            >
              Save URL
            </button>
          </form>
          {savedUrlMsg && <p className="mt-2 text-xs text-emerald-300">{savedUrlMsg}</p>}
        </div>
      )}

      {/* Pair Android Phone (for browser users) */}
      {!offlineMode && (
        <div className="rounded-2xl border border-slate-800 bg-[#111827] p-6">
          <div className="flex items-center gap-2">
            <Smartphone className="h-5 w-5 text-indigo-400" />
            <h3 className="text-base font-semibold text-white">Pair Another Android Device</h3>
          </div>
          <p className="mt-1 text-xs text-slate-400">
            Generate a one-time pairing code if linking a standalone device.
          </p>

          <div className="mt-4 flex flex-wrap items-center gap-4">
            <button
              onClick={generateCode}
              disabled={loading}
              className="rounded-xl bg-indigo-500 px-4 py-2.5 text-sm font-semibold text-slate-950 hover:bg-indigo-400 disabled:opacity-50"
            >
              {loading ? 'Generating...' : 'Generate Pairing Code'}
            </button>

            {pairingCode && (
              <div className="rounded-xl border border-emerald-500/40 bg-emerald-500/10 px-4 py-2 font-mono text-lg font-bold tracking-widest text-emerald-300">
                {pairingCode}
              </div>
            )}
          </div>
        </div>
      )}

      {/* ADB Quick Reference */}
      <div className="rounded-2xl border border-slate-800 bg-[#111827] p-6">
        <div className="flex items-center justify-between gap-2">
          <div className="flex items-center gap-2">
            <Terminal className="h-5 w-5 text-amber-400" />
            <h3 className="text-base font-semibold text-white">ADB System Grayscale Command</h3>
          </div>
          {onOpenSetup && (
            <button
              onClick={onOpenSetup}
              className="text-xs font-semibold text-indigo-300 hover:text-indigo-200"
            >
              Open Permissions Wizard &rarr;
            </button>
          )}
        </div>
        <pre className="mt-3 overflow-x-auto rounded-xl border border-slate-800 bg-slate-950 p-3.5 text-xs text-indigo-300">
          adb shell pm grant com.grayscroll.app android.permission.WRITE_SECURE_SETTINGS
        </pre>
      </div>

      {/* Sign Out / Switch Account */}
      <div className="rounded-2xl border border-slate-800 bg-[#111827] p-6">
        <button
          onClick={onSignOut}
          className="inline-flex items-center gap-2 rounded-xl border border-rose-500/40 bg-rose-500/10 px-4 py-2.5 text-sm font-semibold text-rose-300 hover:bg-rose-500/20"
        >
          <LogOut className="h-4 w-4" />
          {offlineMode ? 'Sign In to Cloud Sync' : 'Sign Out'}
        </button>
      </div>
    </div>
  );
}
