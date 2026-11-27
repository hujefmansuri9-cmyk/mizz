import React, { useCallback, useEffect, useState } from 'react';
import { Award, BarChart3, Settings, ShieldCheck, Sliders, Users } from 'lucide-react';
// SplashScreen loaded lazily so Vite does not hard-fail in browser builds
let SplashScreen = null;
(async () => {
  try { ({ SplashScreen } = await import('@capacitor/splash-screen')); } catch { /* web build — no-op */ }
})();
import { api, setToken } from './api/client';
import { grayScrollNative } from './native/grayScrollNative';
import BrainMascot, { getMoodFromUsage } from './components/BrainMascot';
import UnlockChallengeModal from './components/UnlockChallengeModal';
import LoginPage from './pages/LoginPage';
import StatsPage from './pages/StatsPage';
import LimitsPage from './pages/LimitsPage';
import StreaksPage from './pages/StreaksPage';
import LeaderboardPage from './pages/LeaderboardPage';
import SettingsPage from './pages/SettingsPage';
import NativeSetupPage from './pages/NativeSetupPage';

const NAV_ITEMS = [
  { id: 'stats', label: 'Stats', icon: BarChart3 },
  { id: 'limits', label: 'Set Limits', icon: Sliders },
  { id: 'setup', label: 'Permissions & ADB', icon: ShieldCheck },
  { id: 'streaks', label: 'Streaks & Badges', icon: Award },
  { id: 'leaderboard', label: 'Leaderboard', icon: Users },
  { id: 'settings', label: 'Settings', icon: Settings }
];

function buildOfflineOverview(nativeCounts, nativeLimits) {
  const today = new Date().toISOString().slice(0, 10);
  const limit = nativeLimits?.limit || 30;
  const totalReels = nativeCounts?.total || 0;
  return {
    user: { id: 'local', name: 'On-Device User', email: 'local@grayscroll.app', inviteCode: '' },
    today: {
      date: today,
      totalReels,
      appTotals: {
        instagram: nativeCounts?.instagram || 0,
        youtube: nativeCounts?.youtube || 0,
        facebook: nativeCounts?.facebook || 0,
        snapchat: nativeCounts?.snapchat || 0
      },
      dailyLimit: limit,
      grayscaleTriggered: totalReels >= limit
    },
    limits: {
      globalDailyLimit: limit,
      perAppEnabled: Boolean(nativeLimits?.perAppEnabled),
      instagramLimit: nativeLimits?.instagramLimit || 15,
      youtubeLimit: nativeLimits?.youtubeLimit || 15,
      facebookLimit: nativeLimits?.facebookLimit || 10,
      snapchatLimit: nativeLimits?.snapchatLimit || 10,
      trustedPinHolder: ''
    },
    focusSchedules: [
      { name: 'Study Focus', modeType: 'STUDY', startHour: 9, startMinute: 0, endHour: 12, endMinute: 0, enabled: false },
      { name: 'Sleep Wind-Down', modeType: 'SLEEP', startHour: 22, startMinute: 30, endHour: 7, endMinute: 0, enabled: false }
    ],
    history30Days: [{ date: today, totalReels, dailyLimit: limit }],
    gamification: {
      currentStreak: totalReels < limit ? 1 : 0,
      bestStreak: totalReels < limit ? 1 : 0,
      totalReelsSaved: Math.max(0, limit - totalReels),
      achievements: []
    }
  };
}

export default function App() {
  const inviteParam = new URLSearchParams(window.location.search).get('invite') || '';
  const [activeTab, setActiveTab] = useState(inviteParam ? 'leaderboard' : 'stats');
  const [overview, setOverview] = useState(null);
  const [offlineMode, setOfflineMode] = useState(false);
  const [loading, setLoading] = useState(Boolean(localStorage.getItem('grayscroll_token')));
  const [nativeStatus, setNativeStatus] = useState({
    grayscaleActive: false,
    trustedPinEnabled: false,
    trustedPinHolder: 'Trusted Contact'
  });
  const [showOnboarding, setShowOnboarding] = useState(false);
  const [unlockModalOpen, setUnlockModalOpen] = useState(false);

  const syncNativeWithState = useCallback(async (remoteOverview, isOffline = false) => {
    try {
      const [counts, nativeLimits, permStatus] = await Promise.all([
        grayScrollNative.getCountsByApp(),
        grayScrollNative.getLimit(),
        grayScrollNative.getPermissionStatus()
      ]);

      setNativeStatus({
        grayscaleActive: Boolean(permStatus.grayscaleActive),
        trustedPinEnabled: Boolean(permStatus.trustedPinEnabled),
        trustedPinHolder: permStatus.trustedPinHolder || 'Trusted Contact'
      });

      if (grayScrollNative.isNative() && !localStorage.getItem('grayscroll_onboarding_done')) {
        if (!permStatus.accessibilityEnabled) {
          setShowOnboarding(true);
        } else {
          localStorage.setItem('grayscroll_onboarding_done', '1');
        }
      }

      if (isOffline || !remoteOverview) {
        return buildOfflineOverview(counts, nativeLimits);
      }

      // If running inside Capacitor Android, native on-device counts are source of truth for today
      if (grayScrollNative.isNative()) {
        const mergedToday = {
          ...remoteOverview.today,
          totalReels: counts.total,
          appTotals: {
            instagram: counts.instagram,
            youtube: counts.youtube,
            facebook: counts.facebook,
            snapchat: counts.snapchat
          },
          grayscaleTriggered: Boolean(permStatus.grayscaleActive)
        };

        // Upload ONLY daily aggregate totals to backend, and push web limits to native
        api.syncDailyNativeTotals({
          date: mergedToday.date,
          totalReels: counts.total,
          appTotals: mergedToday.appTotals,
          dailyLimit: remoteOverview.limits.globalDailyLimit,
          grayscaleTriggered: Boolean(permStatus.grayscaleActive)
        }).catch(() => {});

        await grayScrollNative.setLimit(remoteOverview.limits.globalDailyLimit, {
          perAppEnabled: remoteOverview.limits.perAppEnabled,
          instagramLimit: remoteOverview.limits.instagramLimit,
          youtubeLimit: remoteOverview.limits.youtubeLimit,
          facebookLimit: remoteOverview.limits.facebookLimit,
          snapchatLimit: remoteOverview.limits.snapchatLimit
        });
        await grayScrollNative.setFocusSchedules(remoteOverview.focusSchedules || []);

        return { ...remoteOverview, today: mergedToday };
      }

      return remoteOverview;
    } catch {
      return remoteOverview;
    }
  }, []);

  const loadOverview = useCallback(async () => {
    try {
      if (offlineMode) {
        const data = await syncNativeWithState(null, true);
        setOverview(data);
        return;
      }
      const remote = await api.getOverview();
      const merged = await syncNativeWithState(remote, false);
      setOverview(merged);
    } catch {
      setToken('');
      setOverview(null);
    } finally {
      setLoading(false);
    }
  }, [offlineMode, syncNativeWithState]);

  useEffect(() => {
    SplashScreen?.hide().catch(() => {});
    if (localStorage.getItem('grayscroll_token')) {
      loadOverview();
    }
  }, [loadOverview]);

  // Listen to native `onLimitReached` events + foreground focus refreshes
  useEffect(() => {
    let listenerHandle = null;
    grayScrollNative.addLimitReachedListener(() => {
      setUnlockModalOpen(true);
      loadOverview();
    }).then((h) => {
      listenerHandle = h;
    });

    const onFocus = () => {
      if (overview || offlineMode) loadOverview();
    };
    window.addEventListener('focus', onFocus);

    return () => {
      window.removeEventListener('focus', onFocus);
      listenerHandle?.remove?.();
    };
  }, [loadOverview, overview, offlineMode]);

  const handleAuthSuccess = async ({ token }) => {
    setOfflineMode(false);
    setToken(token);
    setLoading(true);
    await loadOverview();
  };

  const handleContinueOffline = async () => {
    setOfflineMode(true);
    const data = await syncNativeWithState(null, true);
    setOverview(data);
  };

  const handleSignOut = () => {
    setToken('');
    setOfflineMode(false);
    setOverview(null);
  };

  if (loading) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-[#090D16] text-slate-300">
        Loading GrayScroll...
      </div>
    );
  }

  if (!overview) {
    return (
      <LoginPage
        onSuccess={handleAuthSuccess}
        onContinueOffline={grayScrollNative.isNative() ? handleContinueOffline : null}
      />
    );
  }

  if (showOnboarding) {
    return (
      <div className="min-h-screen bg-[#090D16] p-5 text-slate-100 md:p-8">
        <div className="mx-auto max-w-4xl">
          <NativeSetupPage
            isOnboarding
            onCountsChanged={loadOverview}
            onCompleteOnboarding={() => {
              localStorage.setItem('grayscroll_onboarding_done', '1');
              setShowOnboarding(false);
              loadOverview();
            }}
          />
        </div>
      </div>
    );
  }

  const mood = getMoodFromUsage(
    overview.today.totalReels,
    overview.limits.globalDailyLimit,
    nativeStatus.grayscaleActive || overview.today.grayscaleTriggered
  );

  return (
    <div className="min-h-screen bg-[#090D16] text-slate-100 md:flex">
      {/* Sidebar / Mobile Header */}
      <aside className="border-b border-slate-800/80 bg-[#0D1320] p-4 md:flex md:w-64 md:shrink-0 md:flex-col md:justify-between md:border-b-0 md:border-r md:p-6">
        <div>
          <div className="flex items-center gap-3">
            <BrainMascot mood={mood} size={46} showCaption={false} />
            <div>
              <h1 className="text-lg font-bold tracking-tight text-white">GrayScroll</h1>
              <p className="text-[11px] text-slate-400">
                {grayScrollNative.isNative() ? 'Android Protection Active' : 'Mindful Reel Control'}
              </p>
            </div>
          </div>

          <nav className="mt-6 flex gap-1.5 overflow-x-auto md:flex-col">
            {NAV_ITEMS.map((item) => {
              const Icon = item.icon;
              const active = activeTab === item.id;
              return (
                <button
                  key={item.id}
                  onClick={() => setActiveTab(item.id)}
                  className={`flex shrink-0 items-center gap-3 rounded-xl px-3.5 py-2.5 text-sm font-medium transition ${
                    active
                      ? 'bg-indigo-500/15 text-indigo-300'
                      : 'text-slate-400 hover:bg-slate-800/60 hover:text-white'
                  }`}
                >
                  <Icon className="h-4 w-4" />
                  <span>{item.label}</span>
                </button>
              );
            })}
          </nav>
        </div>

        <div className="mt-6 hidden rounded-xl border border-slate-800 bg-[#111827] p-3.5 md:block">
          <p className="text-xs font-semibold text-white">{overview.user.name}</p>
          <p className="truncate text-[11px] text-slate-400">{overview.user.email}</p>
        </div>
      </aside>

      {/* Main Content */}
      <main className="flex-1 p-5 md:p-8">
        <div className="mx-auto max-w-5xl">
          {activeTab === 'stats' && (
            <StatsPage
              overview={overview}
              offlineMode={offlineMode}
              grayscaleActive={nativeStatus.grayscaleActive}
              onOpenUnlock={() => setUnlockModalOpen(true)}
            />
          )}
          {activeTab === 'limits' && (
            <LimitsPage overview={overview} offlineMode={offlineMode} onUpdated={loadOverview} />
          )}
          {activeTab === 'setup' && <NativeSetupPage onCountsChanged={loadOverview} />}
          {activeTab === 'streaks' && <StreaksPage overview={overview} />}
          {activeTab === 'leaderboard' &&
            (offlineMode ? (
              <div className="rounded-2xl border border-slate-800 bg-[#111827] p-6 text-sm text-slate-300">
                Sign in from Settings to sync and compete on the Friends Leaderboard.
              </div>
            ) : (
              <LeaderboardPage initialInvite={inviteParam} />
            ))}
          {activeTab === 'settings' && (
            <SettingsPage
              user={overview.user}
              offlineMode={offlineMode}
              onOpenSetup={() => setActiveTab('setup')}
              onSignOut={handleSignOut}
            />
          )}
        </div>
      </main>

      <UnlockChallengeModal
        open={unlockModalOpen}
        trustedPinEnabled={nativeStatus.trustedPinEnabled}
        trustedPinHolder={nativeStatus.trustedPinHolder}
        onUnlocked={() => {
          setUnlockModalOpen(false);
          loadOverview();
        }}
        onClose={() => setUnlockModalOpen(false)}
      />
    </div>
  );
}
