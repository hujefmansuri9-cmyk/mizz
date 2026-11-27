import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { createApp } from '../src/app.js';

function startTestServer() {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), 'grayscroll-test-'));
  const dbPath = path.join(tmpDir, 'store.json');
  const { app } = createApp({ dbPath });
  return new Promise((resolve) => {
    const server = app.listen(0, () => {
      const { port } = server.address();
      resolve({ server, baseUrl: `http://127.0.0.1:${port}`, tmpDir });
    });
  });
}

test('Auth, Pairing, Android Sync, Limits, AI Coach, and Leaderboard flow', async () => {
  const { server, baseUrl, tmpDir } = await startTestServer();

  try {
    // 1. Sign in (local demo Google flow)
    const loginRes = await fetch(`${baseUrl}/api/auth/google`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ demoEmail: 'tester@grayscroll.dev', demoName: 'Test User' })
    });
    assert.equal(loginRes.status, 200);
    const loginData = await loginRes.json();
    assert.ok(loginData.token);

    // 2. Web sets global limit to 20 & enables Study schedule
    const limitRes = await fetch(`${baseUrl}/api/dashboard/limits`, {
      method: 'PUT',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${loginData.token}`
      },
      body: JSON.stringify({
        limits: { globalDailyLimit: 20, perAppEnabled: true, instagramLimit: 10 },
        focusSchedules: [
          {
            name: 'Study Focus',
            modeType: 'STUDY',
            startHour: 9,
            startMinute: 0,
            endHour: 12,
            endMinute: 0,
            daysMask: 127,
            enabled: true
          }
        ]
      })
    });
    assert.equal(limitRes.status, 200);

    // 3. Issue pairing code & pair Android client
    const codeRes = await fetch(`${baseUrl}/api/auth/pairing-code`, {
      method: 'POST',
      headers: { Authorization: `Bearer ${loginData.token}` }
    });
    const { pairingCode } = await codeRes.json();
    assert.ok(pairingCode);

    const pairRes = await fetch(`${baseUrl}/api/sync/pair`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ pairingCode })
    });
    assert.equal(pairRes.status, 200);
    const pairData = await pairRes.json();
    assert.ok(pairData.token);

    // 4. Android uploads daily totals & receives updated web limit (20)
    const today = new Date().toISOString().slice(0, 10);
    const syncRes = await fetch(`${baseUrl}/api/sync/daily`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${pairData.token}`
      },
      body: JSON.stringify({
        date: today,
        totalReels: 12,
        appTotals: { instagram: 7, youtube: 5, facebook: 0, snapchat: 0 },
        dailyLimit: 20,
        grayscaleTriggered: false
      })
    });
    assert.equal(syncRes.status, 200);
    const syncData = await syncRes.json();
    assert.equal(syncData.limits.globalDailyLimit, 20);
    assert.equal(syncData.focusSchedules[0].enabled, true);

    // 5. AI summary & Friends leaderboard
    const aiRes = await fetch(`${baseUrl}/api/dashboard/ai-summary`, {
      headers: { Authorization: `Bearer ${loginData.token}` }
    });
    assert.equal(aiRes.status, 200);
    const aiData = await aiRes.json();
    assert.ok(aiData.headline);
    assert.equal(aiData.tips.length, 3);

    const lbRes = await fetch(`${baseUrl}/api/dashboard/friends/leaderboard`, {
      headers: { Authorization: `Bearer ${loginData.token}` }
    });
    assert.equal(lbRes.status, 200);
    const lbData = await lbRes.json();
    assert.ok(lbData.leaderboard.length >= 3);
  } finally {
    server.close();
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
});
