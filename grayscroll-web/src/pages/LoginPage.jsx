import React, { useEffect, useRef, useState } from 'react';
import BrainMascot from '../components/BrainMascot';
import { api, getApiBaseUrl, setApiBaseUrl } from '../api/client';
import { grayScrollNative } from '../native/grayScrollNative';

export default function LoginPage({ onSuccess, onContinueOffline }) {
  const googleBtnRef = useRef(null);
  const [googleClientId, setGoogleClientId] = useState(import.meta.env.VITE_GOOGLE_CLIENT_ID || '');
  const [apiUrl, setApiUrl] = useState(getApiBaseUrl());
  const [demoEmail, setDemoEmail] = useState('alex.focus@gmail.com');
  const [demoName, setDemoName] = useState('Alex Rivera');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    api.getAuthConfig()
      .then((cfg) => {
        if (cfg.googleClientId) setGoogleClientId(cfg.googleClientId);
      })
      .catch(() => {});
  }, []);

  useEffect(() => {
    if (!googleClientId || !window.google?.accounts?.id || !googleBtnRef.current) return;
    window.google.accounts.id.initialize({
      client_id: googleClientId,
      callback: async (response) => {
        setLoading(true);
        setError('');
        try {
          const data = await api.signInGoogle({ credential: response.credential });
          onSuccess(data);
        } catch (err) {
          setError(err.message);
        } finally {
          setLoading(false);
        }
      }
    });
    window.google.accounts.id.renderButton(googleBtnRef.current, {
      theme: 'filled_black',
      size: 'large',
      width: 320,
      text: 'signin_with'
    });
  }, [googleClientId, onSuccess]);

  const handleDemoSignIn = async (e) => {
    e.preventDefault();
    setLoading(true);
    setError('');
    try {
      if (grayScrollNative.isNative()) {
        setApiBaseUrl(apiUrl);
      }
      const data = await api.signInGoogle({ demoEmail, demoName });
      onSuccess(data);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="flex min-h-screen items-center justify-center bg-[#090D16] p-4">
      <div className="w-full max-w-md rounded-2xl border border-slate-800 bg-[#111827] p-8 shadow-2xl">
        <div className="flex flex-col items-center text-center">
          <BrainMascot mood="fresh" size={92} />
          <h1 className="mt-4 text-2xl font-bold tracking-tight text-white">GrayScroll</h1>
          <p className="mt-1 text-sm text-slate-400">
            Control daily reel limits, turn your screen grayscale at your cap, and challenge friends.
          </p>
        </div>

        {error && (
          <div className="mt-4 rounded-xl border border-rose-500/40 bg-rose-500/10 p-3 text-xs text-rose-300">
            {error}
          </div>
        )}

        {googleClientId ? (
          <div className="mt-6 flex flex-col items-center gap-3">
            <div ref={googleBtnRef} />
            <span className="text-xs text-slate-500">or use local demo mode below</span>
          </div>
        ) : (
          <div className="mt-6 rounded-xl border border-indigo-500/30 bg-indigo-500/10 p-3 text-xs text-indigo-200">
            Running in local Google Demo Mode. Set <code className="font-mono">GOOGLE_CLIENT_ID</code> in{' '}
            <code className="font-mono">grayscroll-backend/.env</code> for live Google OAuth.
          </div>
        )}

        <form onSubmit={handleDemoSignIn} className="mt-5 space-y-3">
          {grayScrollNative.isNative() && (
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-400">
                Backend URL (Emulator: http://10.0.2.2:4000)
              </label>
              <input
                type="url"
                value={apiUrl}
                onChange={(e) => setApiUrl(e.target.value)}
                className="w-full rounded-xl border border-slate-700 bg-slate-900 px-3.5 py-2 text-xs text-white outline-none focus:border-indigo-400"
              />
            </div>
          )}
          <div>
            <label className="mb-1 block text-xs font-medium text-slate-400">Google Email</label>
            <input
              type="email"
              required
              value={demoEmail}
              onChange={(e) => setDemoEmail(e.target.value)}
              className="w-full rounded-xl border border-slate-700 bg-slate-900 px-3.5 py-2.5 text-sm text-white outline-none focus:border-indigo-400"
            />
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium text-slate-400">Display Name</label>
            <input
              type="text"
              required
              value={demoName}
              onChange={(e) => setDemoName(e.target.value)}
              className="w-full rounded-xl border border-slate-700 bg-slate-900 px-3.5 py-2.5 text-sm text-white outline-none focus:border-indigo-400"
            />
          </div>
          <button
            type="submit"
            disabled={loading}
            className="w-full rounded-xl bg-indigo-500 px-4 py-3 text-sm font-semibold text-slate-950 transition hover:bg-indigo-400 disabled:opacity-50"
          >
            {loading ? 'Signing in...' : 'Continue with Google'}
          </button>
        </form>

        {grayScrollNative.isNative() && onContinueOffline && (
          <button
            type="button"
            onClick={onContinueOffline}
            className="mt-3 w-full rounded-xl border border-slate-700 px-4 py-2.5 text-xs font-semibold text-slate-300 hover:border-slate-500 hover:text-white"
          >
            Continue Offline (On-Device Only)
          </button>
        )}
      </div>
    </div>
  );
}
