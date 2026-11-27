import React, { useEffect, useState } from 'react';
import { ShieldAlert, X } from 'lucide-react';
import { grayScrollNative } from '../native/grayScrollNative';

const REQUIRED_PHRASE = 'I choose to scroll mindfully';

export default function UnlockChallengeModal({
  open,
  trustedPinEnabled = false,
  trustedPinHolder = 'Trusted Contact',
  onUnlocked,
  onClose
}) {
  const modes = trustedPinEnabled ? ['pin', 'wait', 'phrase'] : ['wait', 'phrase'];
  const [mode, setMode] = useState(modes[0]);
  const [secondsLeft, setSecondsLeft] = useState(30);
  const [phrase, setPhrase] = useState('');
  const [pin, setPin] = useState('');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (!open) return;
    setError('');
    setPin('');
    setPhrase('');
    setMode(trustedPinEnabled ? 'pin' : 'wait');
  }, [open, trustedPinEnabled]);

  useEffect(() => {
    if (!open || mode !== 'wait') return undefined;
    setSecondsLeft(30);
    const id = setInterval(() => {
      setSecondsLeft((prev) => (prev > 0 ? prev - 1 : 0));
    }, 1000);
    return () => clearInterval(id);
  }, [open, mode]);

  if (!open) return null;

  const canConfirm =
    (mode === 'wait' && secondsLeft === 0) ||
    (mode === 'phrase' && phrase.trim() === REQUIRED_PHRASE) ||
    (mode === 'pin' && pin.length >= 4);

  const handleUnlock = async () => {
    setError('');
    setSubmitting(true);
    try {
      await grayScrollNative.unlockWithChallenge({ mode, pin });
      onUnlocked();
    } catch (err) {
      setError(err.message || 'Unlock challenge failed');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-4 backdrop-blur-sm">
      <div className="w-full max-w-md rounded-2xl border border-slate-700 bg-[#111827] p-6 shadow-2xl">
        <div className="flex items-start justify-between">
          <div className="flex items-center gap-2.5">
            <ShieldAlert className="h-5 w-5 text-rose-400" />
            <h3 className="text-lg font-bold text-white">Unlock Challenge</h3>
          </div>
          <button onClick={onClose} className="text-slate-400 hover:text-white">
            <X className="h-5 w-5" />
          </button>
        </div>

        <p className="mt-1 text-xs text-slate-400">
          Your daily reel limit was reached. Complete a mindful challenge to restore normal colors until midnight.
        </p>

        <div className="mt-4 flex gap-1.5 rounded-xl border border-slate-800 bg-slate-900 p-1">
          {modes.map((m) => (
            <button
              key={m}
              onClick={() => {
                setError('');
                setMode(m);
              }}
              className={`flex-1 rounded-lg px-2 py-1.5 text-xs font-semibold capitalize transition ${
                mode === m ? 'bg-indigo-500 text-slate-950' : 'text-slate-400 hover:text-white'
              }`}
            >
              {m === 'wait' ? '30s Wait' : m === 'phrase' ? 'Phrase' : `PIN (${trustedPinHolder})`}
            </button>
          ))}
        </div>

        <div className="mt-5">
          {mode === 'wait' && (
            <div className="space-y-3">
              <p className="text-sm text-slate-200">
                {secondsLeft > 0
                  ? `Pause and breathe. Colors unlock in ${secondsLeft}s...`
                  : '30-second pause complete. You may restore colors now.'}
              </p>
              <div className="h-2.5 w-full overflow-hidden rounded-full bg-slate-800">
                <div
                  className="h-full bg-indigo-400 transition-all duration-1000"
                  style={{ width: `${((30 - secondsLeft) / 30) * 100}%` }}
                />
              </div>
            </div>
          )}

          {mode === 'phrase' && (
            <div className="space-y-2">
              <p className="text-xs text-slate-400">Type this exact phrase to continue:</p>
              <p className="rounded-lg bg-slate-900 px-3 py-2 text-xs font-semibold text-indigo-300">
                {REQUIRED_PHRASE}
              </p>
              <input
                type="text"
                value={phrase}
                onChange={(e) => setPhrase(e.target.value)}
                placeholder={REQUIRED_PHRASE}
                className="w-full rounded-xl border border-slate-700 bg-slate-900 px-3.5 py-2.5 text-sm text-white outline-none focus:border-indigo-400"
              />
            </div>
          )}

          {mode === 'pin' && (
            <div className="space-y-2">
              <p className="text-xs text-slate-400">
                Ask <span className="text-white font-medium">{trustedPinHolder}</span> to enter the 4–6 digit PIN:
              </p>
              <input
                type="password"
                inputMode="numeric"
                maxLength={6}
                value={pin}
                onChange={(e) => setPin(e.target.value.replace(/\D/g, ''))}
                placeholder="Enter PIN"
                className="w-full rounded-xl border border-slate-700 bg-slate-900 px-3.5 py-2.5 text-sm tracking-widest text-white outline-none focus:border-indigo-400"
              />
            </div>
          )}

          {error && <p className="mt-2 text-xs text-rose-400">{error}</p>}
        </div>

        <div className="mt-6 flex justify-end gap-2.5">
          <button
            onClick={onClose}
            className="rounded-xl border border-slate-700 px-4 py-2 text-xs font-semibold text-slate-300 hover:text-white"
          >
            Stay Grayscale
          </button>
          <button
            onClick={handleUnlock}
            disabled={!canConfirm || submitting}
            className="rounded-xl bg-indigo-500 px-4 py-2 text-xs font-semibold text-slate-950 hover:bg-indigo-400 disabled:opacity-40"
          >
            {submitting ? 'Unlocking...' : 'Restore Colors'}
          </button>
        </div>
      </div>
    </div>
  );
}
