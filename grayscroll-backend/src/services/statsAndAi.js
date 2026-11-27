function isoDaysAgo(daysAgo) {
  const d = new Date();
  d.setDate(d.getDate() - daysAgo);
  return d.toISOString().slice(0, 10);
}

export function computeStreakAndAchievements(user) {
  const limit = user.limits?.globalDailyLimit || 30;
  const stats = user.dailyStats || {};

  let currentStreak = 0;
  for (let offset = 1; offset <= 60; offset++) {
    const d = isoDaysAgo(offset);
    if (stats[d] && stats[d].totalReels < limit) {
      currentStreak++;
    } else {
      break;
    }
  }
  const todayStr = isoDaysAgo(0);
  if (!stats[todayStr] || stats[todayStr].totalReels < limit) {
    if (stats[todayStr]) currentStreak++;
  }

  // Best streak across recorded history
  const sortedDates = Object.keys(stats).sort();
  let bestStreak = 0;
  let running = 0;
  for (const d of sortedDates) {
    if (stats[d].totalReels < (stats[d].dailyLimit || limit)) {
      running++;
      bestStreak = Math.max(bestStreak, running);
    } else {
      running = 0;
    }
  }
  bestStreak = Math.max(bestStreak, currentStreak);

  const daysUnderLimit = Object.values(stats).filter((s) => s.totalReels < limit).length;
  const hasZeroReelDay = Object.values(stats).some((s) => s.totalReels === 0);
  const totalReelsSaved = Object.values(stats).reduce(
    (sum, s) => sum + Math.max(0, limit - s.totalReels),
    0
  );

  const achievements = [
    {
      id: 'first_day',
      title: 'First Mindful Day',
      description: 'Stay under your daily reel limit for 1 day.',
      unlocked: daysUnderLimit >= 1,
      progress: `${Math.min(daysUnderLimit, 1)}/1`
    },
    {
      id: 'streak_3',
      title: '3-Day Dopamine Reset',
      description: 'Maintain a 3-day streak under your daily limit.',
      unlocked: bestStreak >= 3,
      progress: `${Math.min(bestStreak, 3)}/3`
    },
    {
      id: 'streak_7',
      title: '7-Day Grayscale Monk',
      description: 'Complete a full week without crossing your cap.',
      unlocked: bestStreak >= 7,
      progress: `${Math.min(bestStreak, 7)}/7`
    },
    {
      id: 'saved_100',
      title: '100 Reels Reclaimed',
      description: 'Save at least 100 reels under your cumulative daily budget.',
      unlocked: totalReelsSaved >= 100,
      progress: `${Math.min(totalReelsSaved, 100)}/100`
    },
    {
      id: 'social_squad',
      title: 'Accountability Squad',
      description: 'Connect with at least 1 friend on the leaderboard.',
      unlocked: (user.friends || []).length >= 1,
      progress: `${Math.min((user.friends || []).length, 1)}/1`
    },
    {
      id: 'zero_day',
      title: 'Zero-Scroll Sanctuary',
      description: 'Log a full tracked day with 0 short-form reels.',
      unlocked: hasZeroReelDay,
      progress: hasZeroReelDay ? '1/1' : '0/1'
    }
  ];

  return {
    currentStreak,
    bestStreak,
    totalReelsSaved,
    daysUnderLimit,
    achievements
  };
}

export async function generateWeeklyAiCoach(user) {
  const limit = user.limits?.globalDailyLimit || 30;
  const last7 = [];
  for (let i = 6; i >= 0; i--) {
    const d = isoDaysAgo(i);
    const entry = user.dailyStats?.[d] || {
      date: d,
      totalReels: 0,
      appTotals: { instagram: 0, youtube: 0, facebook: 0, snapchat: 0 }
    };
    last7.push(entry);
  }

  const totalWeek = last7.reduce((s, d) => s + d.totalReels, 0);
  const avgDaily = Math.round((totalWeek / 7) * 10) / 10;
  const appSums = last7.reduce(
    (acc, d) => ({
      instagram: acc.instagram + (d.appTotals?.instagram || 0),
      youtube: acc.youtube + (d.appTotals?.youtube || 0),
      facebook: acc.facebook + (d.appTotals?.facebook || 0),
      snapchat: acc.snapchat + (d.appTotals?.snapchat || 0)
    }),
    { instagram: 0, youtube: 0, facebook: 0, snapchat: 0 }
  );

  const topAppEntry = Object.entries(appSums).sort((a, b) => b[1] - a[1])[0];
  const topAppName = topAppEntry[1] > 0 ? capitalize(topAppEntry[0]) : 'None';
  const daysOverLimit = last7.filter((d) => d.totalReels >= limit).length;
  const peakDay = [...last7].sort((a, b) => b.totalReels - a.totalReels)[0];

  const geminiKey = process.env.GEMINI_API_KEY;
  if (geminiKey) {
    try {
      const prompt = [
        'You are GrayScroll Coach, a supportive digital-wellbeing assistant.',
        `User weekly stats: totalReels=${totalWeek}, avgDaily=${avgDaily}, dailyLimit=${limit}, daysOverLimit=${daysOverLimit}, topApp=${topAppName} (${topAppEntry[1]} reels), peakDay=${peakDay.date} (${peakDay.totalReels} reels).`,
        'Return strict JSON with keys: "headline" (string), "summary" (2 concise sentences), and "tips" (array of 3 short actionable bullet strings).'
      ].join('\n');

      const response = await fetch(
        `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=${geminiKey}`,
        {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({
            contents: [{ parts: [{ text: prompt }] }],
            generationConfig: { responseMimeType: 'application/json' }
          })
        }
      );
      if (response.ok) {
        const json = await response.json();
        const rawText = json?.candidates?.[0]?.content?.parts?.[0]?.text;
        if (rawText) {
          const parsed = JSON.parse(rawText);
          if (parsed.headline && parsed.summary && Array.isArray(parsed.tips)) {
            return {
              source: 'gemini',
              generatedAt: new Date().toISOString(),
              ...parsed
            };
          }
        }
      }
    } catch {
      // Fall back gracefully to deterministic coaching
    }
  }

  // Deterministic AI-style coaching fallback (always available offline)
  const headline =
    daysOverLimit === 0
      ? `Clean Sweep: ${avgDaily} reels/day average`
      : `${daysOverLimit} grayscale trigger${daysOverLimit > 1 ? 's' : ''} this week`;

  const summary =
    totalWeek === 0
      ? 'No reel sessions recorded in the past 7 days yet. Pair your Android phone in Settings to begin tracking on-device.'
      : `You averaged ${avgDaily} reels/day against your ${limit}/day goal (${totalWeek} total this week). ${topAppName} accounted for your biggest share (${topAppEntry[1]} reels), peaking on ${peakDay.date} with ${peakDay.totalReels} reels.`;

  const tips = [
    topAppEntry[1] > 0
      ? `Set a dedicated per-app cap on ${topAppName} (try ${Math.max(5, Math.round(limit * 0.45))}/day) so one feed doesn't eat your whole budget.`
      : 'Enable Study or Sleep focus schedules so grayscale kicks in automatically during your high-distraction hours.',
    daysOverLimit > 0
      ? 'Ask a friend or parent to hold your Trusted-Person PIN so late-night unlocks require real accountability.'
      : `You're consistently beating your ${limit}/day limit — consider nudging your cap down by 3 reels next week.`,
    'Keep ADB System Monochrome enabled; full-screen black & white lowers visual novelty far better than dimmers alone.'
  ];

  return {
    source: 'analyzer',
    generatedAt: new Date().toISOString(),
    headline,
    summary,
    tips
  };
}

function capitalize(str) {
  return str.charAt(0).toUpperCase() + str.slice(1);
}
