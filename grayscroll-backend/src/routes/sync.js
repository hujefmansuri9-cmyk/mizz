import express from 'express';
import { requireAuth, signToken } from '../middleware/auth.js';
import { sanitizeUser } from './auth.js';

export function createSyncRouter(store) {
  const router = express.Router();

  /**
   * Pairs an Android app instance using a 6-character code generated on the Web Dashboard.
   */
  router.post('/pair', (req, res) => {
    const { pairingCode } = req.body || {};
    if (!pairingCode) {
      return res.status(400).json({ error: 'pairingCode is required' });
    }
    const user = store.consumePairingCode(pairingCode);
    if (!user) {
      return res.status(400).json({ error: 'Invalid or expired pairing code' });
    }
    const token = signToken(user, 'android_sync');
    return res.json({
      token,
      user: sanitizeUser(user)
    });
  });

  /**
   * Android uploads ONLY daily aggregate totals per app (never screen content or swipe timestamps)
   * and receives the latest remote limits & focus schedules.
   */
  router.post('/daily', requireAuth(store), (req, res) => {
    const { date, totalReels, appTotals, dailyLimit, grayscaleTriggered } = req.body || {};
    if (!date || typeof totalReels !== 'number') {
      return res.status(400).json({ error: 'date and numeric totalReels are required' });
    }

    const user = req.user;
    user.dailyStats = user.dailyStats || {};
    user.dailyStats[date] = {
      date: String(date).slice(0, 10),
      totalReels: Math.max(0, Math.round(totalReels)),
      appTotals: {
        instagram: Math.max(0, Math.round(appTotals?.instagram || 0)),
        youtube: Math.max(0, Math.round(appTotals?.youtube || 0)),
        facebook: Math.max(0, Math.round(appTotals?.facebook || 0)),
        snapchat: Math.max(0, Math.round(appTotals?.snapchat || 0))
      },
      dailyLimit: Math.max(1, Math.round(dailyLimit || user.limits.globalDailyLimit)),
      grayscaleTriggered: Boolean(grayscaleTriggered),
      syncedAt: new Date().toISOString()
    };
    store.save();

    return res.json({
      limits: user.limits,
      focusSchedules: user.focusSchedules || [],
      updatedAt: user.updatedAt || new Date().toISOString()
    });
  });

  /**
   * Android polls latest limits and focus schedules configured on the Web Dashboard.
   */
  router.get('/config', requireAuth(store), (req, res) => {
    const user = req.user;
    res.json({
      limits: user.limits,
      focusSchedules: user.focusSchedules || [],
      updatedAt: user.updatedAt || new Date().toISOString()
    });
  });

  return router;
}
