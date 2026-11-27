import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';

const DEFAULT_DATA_PATH = path.resolve(process.cwd(), 'data', 'grayscroll-store.json');

function isoDaysAgo(daysAgo) {
  const d = new Date();
  d.setDate(d.getDate() - daysAgo);
  return d.toISOString().slice(0, 10);
}

function createInitialStore() {
  const peer1Id = 'user_maya_demo';
  const peer2Id = 'user_liam_demo';
  const today = isoDaysAgo(0);

  return {
    users: {
      [peer1Id]: {
        id: peer1Id,
        email: 'maya.focus@example.com',
        name: 'Maya Chen',
        avatarColor: '#34D399',
        inviteCode: 'MAYA2026',
        friends: [],
        limits: {
          globalDailyLimit: 25,
          perAppEnabled: false,
          instagramLimit: 12,
          youtubeLimit: 12,
          facebookLimit: 8,
          snapchatLimit: 8,
          trustedPinHolder: ''
        },
        focusSchedules: [],
        dailyStats: {
          [today]: { date: today, totalReels: 9, appTotals: { instagram: 5, youtube: 4, facebook: 0, snapchat: 0 }, dailyLimit: 25, grayscaleTriggered: false }
        }
      },
      [peer2Id]: {
        id: peer2Id,
        email: 'liam.zen@example.com',
        name: 'Liam Patel',
        avatarColor: '#F59E0B',
        inviteCode: 'LIAM2026',
        friends: [],
        limits: {
          globalDailyLimit: 30,
          perAppEnabled: false,
          instagramLimit: 15,
          youtubeLimit: 15,
          facebookLimit: 10,
          snapchatLimit: 10,
          trustedPinHolder: ''
        },
        focusSchedules: [],
        dailyStats: {
          [today]: { date: today, totalReels: 19, appTotals: { instagram: 11, youtube: 6, facebook: 0, snapchat: 2 }, dailyLimit: 30, grayscaleTriggered: false }
        }
      }
    },
    pairingCodes: {}
  };
}

export class Store {
  constructor(filePath = process.env.GRAYSCROLL_DB_PATH || DEFAULT_DATA_PATH) {
    this.filePath = filePath;
    this.data = this.#load();
  }

  #load() {
    const dir = path.dirname(this.filePath);
    if (!fs.existsSync(dir)) fs.mkdirSync(dir, { recursive: true });
    if (!fs.existsSync(this.filePath)) {
      const initial = createInitialStore();
      fs.writeFileSync(this.filePath, JSON.stringify(initial, null, 2));
      return initial;
    }
    try {
      return JSON.parse(fs.readFileSync(this.filePath, 'utf8'));
    } catch {
      const fallback = createInitialStore();
      fs.writeFileSync(this.filePath, JSON.stringify(fallback, null, 2));
      return fallback;
    }
  }

  save() {
    const tmpPath = `${this.filePath}.tmp`;
    fs.writeFileSync(tmpPath, JSON.stringify(this.data, null, 2));
    fs.renameSync(tmpPath, this.filePath);
  }

  findUserByEmail(email) {
    const normalized = String(email || '').trim().toLowerCase();
    return Object.values(this.data.users).find((u) => u.email.toLowerCase() === normalized) || null;
  }

  findUserById(id) {
    return this.data.users[id] || null;
  }

  findUserByInviteCode(code) {
    const normalized = String(code || '').trim().toUpperCase();
    return Object.values(this.data.users).find((u) => u.inviteCode === normalized) || null;
  }

  upsertUser({ email, name, isDemo = false }) {
    const existing = this.findUserByEmail(email);
    if (existing) {
      if (name && name !== existing.name) existing.name = name;
      this.save();
      return existing;
    }

    const id = `user_${crypto.randomBytes(6).toString('hex')}`;
    const inviteCode = crypto.randomBytes(3).toString('hex').toUpperCase();
    const user = {
      id,
      email: email.toLowerCase(),
      name: name || email.split('@')[0],
      avatarColor: '#818CF8',
      inviteCode,
      friends: ['user_maya_demo', 'user_liam_demo'],
      limits: {
        globalDailyLimit: 30,
        perAppEnabled: false,
        instagramLimit: 15,
        youtubeLimit: 15,
        facebookLimit: 10,
        snapchatLimit: 10,
        trustedPinHolder: ''
      },
      focusSchedules: [
        {
          name: 'Study Focus',
          modeType: 'STUDY',
          startHour: 9,
          startMinute: 0,
          endHour: 12,
          endMinute: 0,
          daysMask: 127,
          enabled: false
        },
        {
          name: 'Sleep Wind-Down',
          modeType: 'SLEEP',
          startHour: 22,
          startMinute: 30,
          endHour: 7,
          endMinute: 0,
          daysMask: 127,
          enabled: false
        }
      ],
      dailyStats: isDemo ? buildSeededHistory() : {},
      updatedAt: new Date().toISOString()
    };

    this.data.users[id] = user;
    this.save();
    return user;
  }

  issuePairingCode(userId) {
    // Purge expired codes
    const now = Date.now();
    for (const [code, entry] of Object.entries(this.data.pairingCodes)) {
      if (entry.expiresAt < now || entry.userId === userId) {
        delete this.data.pairingCodes[code];
      }
    }
    const code = crypto.randomBytes(3).toString('hex').toUpperCase();
    this.data.pairingCodes[code] = {
      userId,
      expiresAt: now + 15 * 60 * 1000
    };
    this.save();
    return code;
  }

  consumePairingCode(code) {
    const normalized = String(code || '').trim().toUpperCase();
    const entry = this.data.pairingCodes[normalized];
    if (!entry || entry.expiresAt < Date.now()) return null;
    delete this.data.pairingCodes[normalized];
    this.save();
    return this.findUserById(entry.userId);
  }
}

function buildSeededHistory() {
  const sample = [14, 22, 18, 34, 21, 16, 12, 26, 19, 28, 15, 11, 24, 14];
  const map = {};
  sample.forEach((total, idx) => {
    const date = isoDaysAgo(sample.length - 1 - idx);
    const ig = Math.round(total * 0.48);
    const yt = Math.round(total * 0.32);
    const fb = Math.round(total * 0.12);
    const snap = Math.max(0, total - ig - yt - fb);
    map[date] = {
      date,
      totalReels: total,
      appTotals: { instagram: ig, youtube: yt, facebook: fb, snapchat: snap },
      dailyLimit: 30,
      grayscaleTriggered: total >= 30
    };
  });
  return map;
}
