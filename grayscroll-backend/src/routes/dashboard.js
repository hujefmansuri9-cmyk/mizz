import express from 'express';
import { requireAuth } from '../middleware/auth.js';
import { computeStreakAndAchievements, generateWeeklyAiCoach } from '../services/statsAndAi.js';

function isoDaysAgo(daysAgo) {
  const d = new Date();
  d.setDate(d.getDate() - daysAgo);
  return d.toISOString().slice(0, 10);
}

export function createDashboardRouter(store) {
  const router = express.Router();
  router.use(requireAuth(store));

  router.get('/overview', (req, res) => {
    const user = req.user;
    const today = isoDaysAgo(0);
    const todayStat = user.dailyStats?.[today] || {
      date: today,
      totalReels: 0,
      appTotals: { instagram: 0, youtube: 0, facebook: 0, snapchat: 0 },
      dailyLimit: user.limits.globalDailyLimit,
      grayscaleTriggered: false
    };

    const last30Days = [];
    for (let i = 29; i >= 0; i--) {
      const d = isoDaysAgo(i);
      last30Days.push(
        user.dailyStats?.[d] || {
          date: d,
          totalReels: 0,
          appTotals: { instagram: 0, youtube: 0, facebook: 0, snapchat: 0 },
          dailyLimit: user.limits.globalDailyLimit,
          grayscaleTriggered: false
        }
      );
    }

    const gamification = computeStreakAndAchievements(user);

    res.json({
      user: {
        id: user.id,
        email: user.email,
        name: user.name,
        inviteCode: user.inviteCode
      },
      today: todayStat,
      limits: user.limits,
      focusSchedules: user.focusSchedules || [],
      history30Days: last30Days,
      gamification
    });
  });

  router.put('/limits', (req, res) => {
    const { limits, focusSchedules } = req.body || {};
    const user = req.user;

    if (limits) {
      user.limits = {
        globalDailyLimit: clampInt(limits.globalDailyLimit, 1, 500, user.limits.globalDailyLimit),
        perAppEnabled: Boolean(limits.perAppEnabled),
        instagramLimit: clampInt(limits.instagramLimit, 1, 300, user.limits.instagramLimit),
        youtubeLimit: clampInt(limits.youtubeLimit, 1, 300, user.limits.youtubeLimit),
        facebookLimit: clampInt(limits.facebookLimit, 1, 300, user.limits.facebookLimit),
        snapchatLimit: clampInt(limits.snapchatLimit, 1, 300, user.limits.snapchatLimit),
        trustedPinHolder: String(limits.trustedPinHolder ?? user.limits.trustedPinHolder ?? '').slice(0, 40)
      };
    }

    if (Array.isArray(focusSchedules)) {
      user.focusSchedules = focusSchedules.map((s) => ({
        name: String(s.name || 'Focus Mode').slice(0, 40),
        modeType: String(s.modeType || 'CUSTOM'),
        startHour: clampInt(s.startHour, 0, 23, 9),
        startMinute: clampInt(s.startMinute, 0, 59, 0),
        endHour: clampInt(s.endHour, 0, 23, 12),
        endMinute: clampInt(s.endMinute, 0, 59, 0),
        daysMask: clampInt(s.daysMask, 1, 127, 127),
        enabled: Boolean(s.enabled)
      }));
    }

    user.updatedAt = new Date().toISOString();
    store.save();

    res.json({
      limits: user.limits,
      focusSchedules: user.focusSchedules,
      updatedAt: user.updatedAt
    });
  });

  router.get('/ai-summary', async (req, res) => {
    const report = await generateWeeklyAiCoach(req.user);
    res.json(report);
  });

  router.get('/friends/leaderboard', (req, res) => {
    const user = req.user;
    const today = isoDaysAgo(0);
    const participants = [user.id, ...(user.friends || [])]
      .map((fid) => store.findUserById(fid))
      .filter(Boolean);

    const unique = Array.from(new Map(participants.map((p) => [p.id, p])).values());
    const rows = unique
      .map((member) => {
        const todayReels = member.dailyStats?.[today]?.totalReels ?? 0;
        const limit = member.limits?.globalDailyLimit || 30;
        const { currentStreak } = computeStreakAndAchievements(member);
        return {
          id: member.id,
          name: member.name,
          isSelf: member.id === user.id,
          avatarColor: member.avatarColor || '#818CF8',
          todayReels,
          dailyLimit: limit,
          underLimit: todayReels < limit,
          streakDays: currentStreak
        };
      })
      .sort((a, b) => a.todayReels - b.todayReels || b.streakDays - a.streakDays);

    res.json({
      inviteCode: user.inviteCode,
      leaderboard: rows
    });
  });

  router.post('/friends/join', (req, res) => {
    const { inviteCode } = req.body || {};
    if (!inviteCode) {
      return res.status(400).json({ error: 'inviteCode is required' });
    }
    const target = store.findUserByInviteCode(inviteCode);
    if (!target) {
      return res.status(404).json({ error: 'No GrayScroll user found for that invite code' });
    }
    if (target.id === req.user.id) {
      return res.status(400).json({ error: 'You cannot join your own invite link' });
    }

    req.user.friends = Array.from(new Set([...(req.user.friends || []), target.id]));
    target.friends = Array.from(new Set([...(target.friends || []), req.user.id]));
    store.save();

    res.json({ joinedUser: { id: target.id, name: target.name } });
  });

  return router;
}

function clampInt(val, min, max, fallback) {
  const num = Number(val);
  if (!Number.isFinite(num)) return fallback;
  return Math.max(min, Math.min(max, Math.round(num)));
}
