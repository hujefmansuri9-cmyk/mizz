import express from 'express';
import { OAuth2Client } from 'google-auth-library';
import { requireAuth, signToken } from '../middleware/auth.js';

export function createAuthRouter(store) {
  const router = express.Router();
  const googleClientId = process.env.GOOGLE_CLIENT_ID || '';
  const oauthClient = googleClientId ? new OAuth2Client(googleClientId) : null;

  router.post('/google', async (req, res) => {
    try {
      const { credential, demoEmail, demoName } = req.body || {};

      let email;
      let name;
      let isDemo = false;

      if (credential && oauthClient) {
        const ticket = await oauthClient.verifyIdToken({
          idToken: credential,
          audience: googleClientId
        });
        const payload = ticket.getPayload();
        if (!payload?.email) {
          return res.status(401).json({ error: 'Google token missing email' });
        }
        email = payload.email;
        name = payload.name || email.split('@')[0];
      } else if (demoEmail) {
        // Local development / demo Google account mode when GOOGLE_CLIENT_ID is not configured
        email = String(demoEmail).trim();
        name = String(demoName || 'Alex Rivera').trim();
        isDemo = true;
      } else {
        return res.status(400).json({
          error: 'Provide a Google ID credential or demoEmail when running in local dev mode.'
        });
      }

      const user = store.upsertUser({ email, name, isDemo });
      const token = signToken(user, 'web');

      return res.json({
        token,
        googleClientConfigured: Boolean(googleClientId),
        user: sanitizeUser(user)
      });
    } catch (err) {
      return res.status(401).json({ error: err.message || 'Google sign-in failed' });
    }
  });

  router.get('/config', (_req, res) => {
    res.json({
      googleClientId: googleClientId || null,
      demoSignInAllowed: true
    });
  });

  router.get('/me', requireAuth(store), (req, res) => {
    res.json({ user: sanitizeUser(req.user) });
  });

  router.post('/pairing-code', requireAuth(store), (req, res) => {
    const code = store.issuePairingCode(req.user.id);
    res.json({ pairingCode: code, expiresInMinutes: 15 });
  });

  return router;
}

export function sanitizeUser(user) {
  return {
    id: user.id,
    email: user.email,
    name: user.name,
    avatarColor: user.avatarColor,
    inviteCode: user.inviteCode
  };
}
