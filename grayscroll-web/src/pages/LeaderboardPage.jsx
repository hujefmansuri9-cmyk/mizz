import React, { useEffect, useState } from 'react';
import { Copy, Trophy, UserPlus } from 'lucide-react';
import { api } from '../api/client';

export default function LeaderboardPage({ initialInvite = '' }) {
  const [data, setData] = useState({ inviteCode: '', leaderboard: [] });
  const [joinCode, setJoinCode] = useState(initialInvite);
  const [feedback, setFeedback] = useState('');
  const [copied, setCopied] = useState(false);

  const loadLeaderboard = async () => {
    const res = await api.getLeaderboard();
    setData(res);
  };

  useEffect(() => {
    loadLeaderboard();
  }, []);

  const inviteUrl = `${window.location.origin}/?invite=${data.inviteCode}`;

  const handleCopy = () => {
    navigator.clipboard.writeText(inviteUrl);
    setCopied(true);
    setTimeout(() => setCopied(false), 2000);
  };

  const handleJoin = async (e) => {
    e.preventDefault();
    setFeedback('');
    try {
      const res = await api.joinFriendChallenge(joinCode.trim());
      setFeedback(`Joined ${res.joinedUser.name}'s challenge!`);
      setJoinCode('');
      await loadLeaderboard();
    } catch (err) {
      setFeedback(err.message);
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-bold text-white">Friends Challenge Leaderboard</h2>
        <p className="text-sm text-slate-400">
          Lowest daily reel count wins. Only daily totals are shared — never app activity or screen data.
        </p>
      </div>

      {/* Invite & Join Cards */}
      <div className="grid gap-4 md:grid-cols-2">
        <div className="rounded-2xl border border-slate-800 bg-[#111827] p-5">
          <h3 className="text-sm font-semibold text-white">Your Invite Link</h3>
          <p className="mt-1 text-xs text-slate-400">
            Share your invite code (<span className="font-mono text-indigo-300">{data.inviteCode}</span>) or link:
          </p>
          <div className="mt-3 flex items-center gap-2">
            <input
              readOnly
              value={inviteUrl}
              className="w-full rounded-xl border border-slate-700 bg-slate-900 px-3 py-2 text-xs text-slate-300"
            />
            <button
              onClick={handleCopy}
              className="inline-flex shrink-0 items-center gap-1.5 rounded-xl bg-indigo-500 px-3.5 py-2 text-xs font-semibold text-slate-950 hover:bg-indigo-400"
            >
              <Copy className="h-3.5 w-3.5" />
              {copied ? 'Copied' : 'Copy'}
            </button>
          </div>
        </div>

        <form onSubmit={handleJoin} className="rounded-2xl border border-slate-800 bg-[#111827] p-5">
          <h3 className="text-sm font-semibold text-white">Join a Friend&apos;s Challenge</h3>
          <p className="mt-1 text-xs text-slate-400">
            Try demo codes <code className="text-indigo-300">MAYA2026</code> or <code className="text-indigo-300">LIAM2026</code> or paste a friend&apos;s code.
          </p>
          <div className="mt-3 flex items-center gap-2">
            <input
              type="text"
              required
              placeholder="Enter invite code"
              value={joinCode}
              onChange={(e) => setJoinCode(e.target.value.toUpperCase())}
              className="w-full rounded-xl border border-slate-700 bg-slate-900 px-3 py-2 text-xs font-mono text-white outline-none focus:border-indigo-400"
            />
            <button
              type="submit"
              className="inline-flex shrink-0 items-center gap-1.5 rounded-xl border border-indigo-400/50 bg-indigo-500/15 px-3.5 py-2 text-xs font-semibold text-indigo-300 hover:bg-indigo-500/25"
            >
              <UserPlus className="h-3.5 w-3.5" />
              Join
            </button>
          </div>
          {feedback && <p className="mt-2 text-xs text-emerald-300">{feedback}</p>}
        </form>
      </div>

      {/* Ranked Daily Table */}
      <div className="overflow-hidden rounded-2xl border border-slate-800 bg-[#111827]">
        <div className="flex items-center gap-2 border-b border-slate-800 px-5 py-4">
          <Trophy className="h-5 w-5 text-amber-400" />
          <h3 className="text-sm font-semibold text-white">Today&apos;s Standings</h3>
        </div>
        <div className="divide-y divide-slate-800/80">
          {data.leaderboard.map((row, index) => (
            <div
              key={row.id}
              className={`flex items-center justify-between px-5 py-4 ${
                row.isSelf ? 'bg-indigo-500/10' : ''
              }`}
            >
              <div className="flex items-center gap-3.5">
                <span
                  className={`flex h-7 w-7 items-center justify-center rounded-full text-xs font-bold ${
                    index === 0
                      ? 'bg-amber-400 text-slate-950'
                      : 'bg-slate-800 text-slate-300'
                  }`}
                >
                  {index + 1}
                </span>
                <div>
                  <p className="text-sm font-semibold text-white">
                    {row.name} {row.isSelf && <span className="text-xs text-indigo-300">(You)</span>}
                  </p>
                  <p className="text-xs text-slate-400">
                    {row.streakDays}-day streak • Cap: {row.dailyLimit}/day
                  </p>
                </div>
              </div>
              <div className="text-right">
                <span className="text-lg font-bold text-white">{row.todayReels}</span>
                <span className="ml-1 text-xs text-slate-400">reels</span>
                <div
                  className={`text-[11px] font-medium ${
                    row.underLimit ? 'text-emerald-400' : 'text-rose-400'
                  }`}
                >
                  {row.underLimit ? 'Under limit' : 'Grayscale triggered'}
                </div>
              </div>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}
