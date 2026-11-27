import React, { useCallback, useEffect, useState } from 'react';
import { CheckCircle2, Copy, RefreshCw, Shield, Smartphone, Terminal } from 'lucide-react';
import { grayScrollNative } from '../native/grayScrollNative';

export default function NativeSetupPage({ isOnboarding = false, onCompleteOnboarding, onCountsChanged }) {
  const [status, setStatus] = useState({
    accessibilityEnabled: false,
    usageAccessGranted: false,
    notificationsGranted: false,
    overlayGranted: false,
    writeSecureSettingsGranted: false,
    grayscaleActive: false,
    trustedPinEnabled: false,
    trustedPinHolder: 'Trusted Contact',
    adbCommand: 'adb shell pm grant com.grayscroll.app android.permission.WRITE_SECURE_SETTINGS'
  });
  const [copied, setCopied] = useState(false);
  const [feedback, setFeedback] = useState('');
  const [pin, setPin] = useState('');
  const [pinHolder, setPinHolder] = useState('Trusted Contact');

  const refreshStatus = useCallback(async () => {
    try {
      const s = await grayScrollNative.getPermissionStatus();
      setStatus(s);
    } catch {
      // ignore in browser fallback
    }
  }, []);

  useEffect(() => {
    refreshStatus();
    const onFocus = () => refreshStatus();
    window.addEventListener('focus', onFocus);
    return () => window.removeEventListener('focus', onFocus);
  }, [refreshStatus]);

  const copyAdb = () => {
    navigator.clipboard?.writeText(status.adbCommand);
    setCopied(true);
    setTimeout(() => setCopied(false), 1800);
  };

  const handleVerifyAdb = async () => {
    const res = await grayScrollNative.checkSecureSettingsPermission();
    setStatus((prev) => ({ ...prev, writeSecureSettingsGranted: res.granted }));
    setFeedback(
      res.granted
        ? 'WRITE_SECURE_SETTINGS verified! Native monochrome is ready.'
        : 'Not granted yet — run the ADB command from your computer with USB Debugging enabled.'
    );
  };

  const handleSavePin = async (e) => {
    e.preventDefault();
    if (pin.length < 4) return;
    await grayScrollNative.setTrustedPin({ pin, holderName: pinHolder || 'Trusted Contact' });
    setPin('');
    setFeedback(`Trusted-Person PIN set for ${pinHolder || 'Trusted Contact'}.`);
    await refreshStatus();
  };

  const handleClearPin = async () => {
    await grayScrollNative.setTrustedPin({ pin: '', holderName: '' });
    setFeedback('Trusted-Person PIN removed.');
    await refreshStatus();
  };

  const handleSimulate = async (app) => {
    const res = await grayScrollNative.simulateSwipe(app);
    setFeedback(`Simulated +1 ${app} reel (total today: ${res.total ?? ''})`);
    if (onCountsChanged) onCountsChanged();
    await refreshStatus();
  };

  const steps = [
    {
      title: '1. Accessibility Service (Required)',
      desc: 'Detects reel/short swipes inside Instagram Reels, YouTube Shorts, Facebook Reels, and Snapchat Spotlight strictly on-device. Never records or uploads screen text.',
      granted: status.accessibilityEnabled,
      buttonLabel: status.accessibilityEnabled ? 'Enabled' : 'Open Accessibility Settings',
      onClick: () => grayScrollNative.openAccessibilitySettings()
    },
    {
      title: '2. Usage Access (Recommended)',
      desc: 'Detects when you leave a reel app so fallback gray overlays vanish immediately on your home screen.',
      granted: status.usageAccessGranted,
      buttonLabel: status.usageAccessGranted ? 'Granted' : 'Grant Usage Access',
      onClick: () => grayScrollNative.openUsageAccessSettings()
    },
    {
      title: '3. Notifications',
      desc: 'Sends gentle alerts at 80% of your limit, notifies you at 100%, and keeps the background tracker active.',
      granted: status.notificationsGranted,
      buttonLabel: status.notificationsGranted ? 'Allowed' : 'Allow Notifications',
      onClick: async () => {
        await grayScrollNative.requestNotificationPermission();
        await refreshStatus();
      }
    },
    {
      title: '4. Display Over Other Apps (Fallback)',
      desc: 'Fallback full-screen gray scrim over reel apps when ADB WRITE_SECURE_SETTINGS is not granted.',
      granted: status.overlayGranted,
      buttonLabel: status.overlayGranted ? 'Granted' : 'Allow Overlay',
      onClick: () => grayScrollNative.openOverlaySettings()
    }
  ];

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 className="text-2xl font-bold text-white">
            {isOnboarding ? 'Welcome to GrayScroll Setup' : 'Android Permissions & ADB Setup'}
          </h2>
          <p className="text-sm text-slate-400">
            All reel detection stays 100% on-device. Configure Android permissions below.
          </p>
        </div>
        <button
          onClick={refreshStatus}
          className="inline-flex items-center gap-1.5 rounded-xl border border-slate-700 px-3.5 py-2 text-xs font-semibold text-slate-200 hover:border-indigo-400"
        >
          <RefreshCw className="h-3.5 w-3.5" />
          Refresh Status
        </button>
      </div>

      {!grayScrollNative.isNative() && (
        <div className="rounded-xl border border-amber-500/40 bg-amber-500/10 p-3.5 text-xs text-amber-200">
          You are viewing this in a desktop/mobile browser. Install and run inside the Capacitor Android app for live OS permissions and system grayscale.
        </div>
      )}

      {feedback && (
        <div className="rounded-xl border border-indigo-500/40 bg-indigo-500/10 p-3.5 text-xs text-indigo-200">
          {feedback}
        </div>
      )}

      {/* Permission Cards */}
      <div className="grid gap-4 md:grid-cols-2">
        {steps.map((step) => (
          <div
            key={step.title}
            className={`rounded-2xl border p-5 ${
              step.granted ? 'border-emerald-500/40 bg-[#111827]' : 'border-slate-800 bg-[#111827]'
            }`}
          >
            <div className="flex items-start justify-between gap-2">
              <h3 className="text-sm font-semibold text-white">{step.title}</h3>
              <span
                className={`rounded-full px-2.5 py-0.5 text-[11px] font-semibold ${
                  step.granted ? 'bg-emerald-500/15 text-emerald-300' : 'bg-slate-800 text-slate-400'
                }`}
              >
                {step.granted ? 'Granted' : 'Needed'}
              </span>
            </div>
            <p className="mt-2 text-xs leading-relaxed text-slate-400">{step.desc}</p>
            <button
              onClick={step.onClick}
              disabled={step.granted}
              className="mt-4 rounded-xl border border-indigo-400/40 bg-indigo-500/15 px-3.5 py-2 text-xs font-semibold text-indigo-300 hover:bg-indigo-500/25 disabled:opacity-45"
            >
              {step.buttonLabel}
            </button>
          </div>
        ))}
      </div>

      {/* Guided ADB WRITE_SECURE_SETTINGS */}
      <div className="rounded-2xl border border-slate-800 bg-[#111827] p-6">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div className="flex items-center gap-2">
            <Terminal className="h-5 w-5 text-amber-400" />
            <h3 className="text-base font-semibold text-white">
              5. Native System Monochrome (ADB One-Time Setup)
            </h3>
          </div>
          <span
            className={`inline-flex items-center gap-1 rounded-full px-3 py-1 text-xs font-semibold ${
              status.writeSecureSettingsGranted
                ? 'bg-emerald-500/15 text-emerald-300'
                : 'bg-slate-800 text-slate-300'
            }`}
          >
            {status.writeSecureSettingsGranted && <CheckCircle2 className="h-3.5 w-3.5" />}
            {status.writeSecureSettingsGranted ? 'System Monochrome Ready' : 'Overlay Fallback Mode'}
          </span>
        </div>

        <p className="mt-2 text-xs leading-relaxed text-slate-400">
          Connect your phone with USB Debugging enabled and run this command once from your PC so GrayScroll can flip Android&apos;s native <code className="text-slate-200">Settings.Secure</code> monochrome filter:
        </p>

        <div className="mt-3 flex flex-wrap items-center gap-2 rounded-xl border border-slate-800 bg-slate-950 p-3">
          <code className="flex-1 break-all font-mono text-xs text-indigo-300">
            {status.adbCommand}
          </code>
          <button
            onClick={copyAdb}
            className="inline-flex items-center gap-1.5 rounded-lg bg-slate-800 px-3 py-1.5 text-xs font-semibold text-white hover:bg-slate-700"
          >
            <Copy className="h-3.5 w-3.5" />
            {copied ? 'Copied' : 'Copy'}
          </button>
        </div>

        <div className="mt-4 flex flex-wrap gap-2.5">
          <button
            onClick={handleVerifyAdb}
            className="rounded-xl border border-slate-700 px-3.5 py-2 text-xs font-semibold text-slate-200 hover:border-indigo-400"
          >
            Verify ADB Permission
          </button>
          <button
            onClick={async () => {
              await grayScrollNative.applyGrayscale();
              await refreshStatus();
            }}
            className="rounded-xl bg-indigo-500 px-3.5 py-2 text-xs font-semibold text-slate-950 hover:bg-indigo-400"
          >
            Test Grayscale ON
          </button>
          <button
            onClick={async () => {
              await grayScrollNative.removeGrayscale();
              await refreshStatus();
            }}
            className="rounded-xl border border-slate-700 px-3.5 py-2 text-xs font-semibold text-slate-200 hover:text-white"
          >
            Test Restore Color
          </button>
        </div>
      </div>

      {/* Trusted-Person PIN & Emulator Test Controls */}
      <div className="grid gap-4 md:grid-cols-2">
        <div className="rounded-2xl border border-slate-800 bg-[#111827] p-5">
          <div className="flex items-center gap-2">
            <Shield className="h-4 w-4 text-emerald-400" />
            <h3 className="text-sm font-semibold text-white">Trusted-Person PIN</h3>
          </div>
          <p className="mt-1 text-xs text-slate-400">
            Let a friend or parent hold the secret PIN required to unlock grayscale early.
          </p>

          {status.trustedPinEnabled ? (
            <div className="mt-3 space-y-2">
              <p className="text-xs font-medium text-emerald-300">
                Active PIN holder: {status.trustedPinHolder}
              </p>
              <button
                onClick={handleClearPin}
                className="rounded-xl border border-rose-500/40 bg-rose-500/10 px-3 py-1.5 text-xs font-semibold text-rose-300"
              >
                Remove PIN
              </button>
            </div>
          ) : (
            <form onSubmit={handleSavePin} className="mt-3 space-y-2.5">
              <input
                type="text"
                placeholder="Friend or Parent Name"
                value={pinHolder}
                onChange={(e) => setPinHolder(e.target.value)}
                className="w-full rounded-xl border border-slate-700 bg-slate-900 px-3 py-2 text-xs text-white"
              />
              <input
                type="password"
                inputMode="numeric"
                maxLength={6}
                placeholder="4–6 digit PIN"
                value={pin}
                onChange={(e) => setPin(e.target.value.replace(/\D/g, ''))}
                className="w-full rounded-xl border border-slate-700 bg-slate-900 px-3 py-2 text-xs text-white"
              />
              <button
                type="submit"
                disabled={pin.length < 4}
                className="rounded-xl bg-indigo-500 px-3.5 py-2 text-xs font-semibold text-slate-950 disabled:opacity-40"
              >
                Save Trusted PIN
              </button>
            </form>
          )}
        </div>

        <div className="rounded-2xl border border-slate-800 bg-[#111827] p-5">
          <div className="flex items-center gap-2">
            <Smartphone className="h-4 w-4 text-indigo-400" />
            <h3 className="text-sm font-semibold text-white">Emulator / QA Swipe Simulator</h3>
          </div>
          <p className="mt-1 text-xs text-slate-400">
            Test 80% warning, 100% limit screen, and grayscale enforcement without installing Instagram or YouTube.
          </p>
          <div className="mt-4 flex flex-wrap gap-2">
            <button
              onClick={() => handleSimulate('instagram')}
              className="rounded-xl border border-slate-700 px-3 py-2 text-xs font-semibold text-slate-200 hover:border-indigo-400"
            >
              +1 IG Reel
            </button>
            <button
              onClick={() => handleSimulate('youtube')}
              className="rounded-xl border border-slate-700 px-3 py-2 text-xs font-semibold text-slate-200 hover:border-indigo-400"
            >
              +1 YT Short
            </button>
          </div>
        </div>
      </div>

      {isOnboarding && onCompleteOnboarding && (
        <button
          onClick={onCompleteOnboarding}
          className="w-full rounded-2xl bg-indigo-500 py-3.5 text-sm font-bold text-slate-950 transition hover:bg-indigo-400"
        >
          Continue to Dashboard
        </button>
      )}
    </div>
  );
}
