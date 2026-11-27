// Capacitor loaded lazily — Vite won't fail when building for the browser
let Capacitor = { isNativePlatform: () => false };
let GrayScrollNativePlugin = null;

(async () => {
  try {
    const cap = await import('@capacitor/core');
    Capacitor = cap.Capacitor;
    GrayScrollNativePlugin = cap.registerPlugin('GrayScrollNative');
  } catch { /* running in browser — plugin not available */ }
})();

const BROWSER_LIMIT_KEY = 'grayscroll_browser_limit';
const BROWSER_COUNTS_KEY = 'grayscroll_browser_counts';
const BROWSER_GRAYSCALE_KEY = 'grayscroll_browser_grayscale';
const BROWSER_PIN_KEY = 'grayscroll_browser_trusted_pin';

function todayIso() {
  return new Date().toISOString().slice(0, 10);
}

function readBrowserCounts() {
  try {
    const raw = JSON.parse(localStorage.getItem(BROWSER_COUNTS_KEY) || '{}');
    if (raw.date === todayIso()) return raw;
  } catch {
    // ignore corrupt storage
  }
  return { date: todayIso(), instagram: 0, youtube: 0, facebook: 0, snapchat: 0 };
}

/**
 * Unified JS bridge to the Kotlin `GrayScrollNative` Capacitor plugin.
 * Automatically falls back to localStorage mocks when running in a desktop/mobile browser.
 */
export const grayScrollNative = {
  isNative: () => Capacitor.isNativePlatform(),

  async getTodayCount() {
    if (Capacitor.isNativePlatform()) {
      return GrayScrollNativePlugin.getTodayCount();
    }
    const c = readBrowserCounts();
    return {
      count: c.instagram + c.youtube + c.facebook + c.snapchat,
      date: c.date
    };
  },

  async getCountsByApp() {
    if (Capacitor.isNativePlatform()) {
      return GrayScrollNativePlugin.getCountsByApp();
    }
    const c = readBrowserCounts();
    return {
      ...c,
      total: c.instagram + c.youtube + c.facebook + c.snapchat
    };
  },

  async setLimit(limit, perAppConfig = null) {
    const numeric = Math.max(1, Math.round(Number(limit) || 30));
    if (Capacitor.isNativePlatform()) {
      return GrayScrollNativePlugin.setLimit({
        limit: numeric,
        ...(perAppConfig ? { perApp: perAppConfig } : {})
      });
    }
    localStorage.setItem(BROWSER_LIMIT_KEY, String(numeric));
    return { limit: numeric };
  },

  async getLimit() {
    if (Capacitor.isNativePlatform()) {
      return GrayScrollNativePlugin.getLimit();
    }
    return {
      limit: Number(localStorage.getItem(BROWSER_LIMIT_KEY) || 30),
      perAppEnabled: false,
      instagramLimit: 15,
      youtubeLimit: 15,
      facebookLimit: 10,
      snapchatLimit: 10
    };
  },

  async setFocusSchedules(schedules) {
    if (Capacitor.isNativePlatform()) {
      return GrayScrollNativePlugin.setFocusSchedules({ schedules });
    }
    return { saved: schedules.length };
  },

  async isAccessibilityEnabled() {
    if (Capacitor.isNativePlatform()) {
      return GrayScrollNativePlugin.isAccessibilityEnabled();
    }
    return { enabled: false };
  },

  async openAccessibilitySettings() {
    if (Capacitor.isNativePlatform()) {
      return GrayScrollNativePlugin.openAccessibilitySettings();
    }
    return { opened: false };
  },

  async checkSecureSettingsPermission() {
    if (Capacitor.isNativePlatform()) {
      return GrayScrollNativePlugin.checkSecureSettingsPermission();
    }
    return {
      granted: false,
      adbCommand: 'adb shell pm grant com.grayscroll.app android.permission.WRITE_SECURE_SETTINGS'
    };
  },

  async getPermissionStatus() {
    if (Capacitor.isNativePlatform()) {
      return GrayScrollNativePlugin.getPermissionStatus();
    }
    return {
      accessibilityEnabled: false,
      usageAccessGranted: false,
      notificationsGranted: true,
      overlayGranted: false,
      writeSecureSettingsGranted: false,
      grayscaleActive: localStorage.getItem(BROWSER_GRAYSCALE_KEY) === 'true',
      trustedPinEnabled: Boolean(localStorage.getItem(BROWSER_PIN_KEY)),
      trustedPinHolder: 'Trusted Contact',
      adbCommand: 'adb shell pm grant com.grayscroll.app android.permission.WRITE_SECURE_SETTINGS'
    };
  },

  async openUsageAccessSettings() {
    if (Capacitor.isNativePlatform()) {
      return GrayScrollNativePlugin.openUsageAccessSettings();
    }
  },

  async openOverlaySettings() {
    if (Capacitor.isNativePlatform()) {
      return GrayScrollNativePlugin.openOverlaySettings();
    }
  },

  async requestNotificationPermission() {
    if (Capacitor.isNativePlatform()) {
      return GrayScrollNativePlugin.requestNotificationPermission();
    }
    return { granted: true };
  },

  async applyGrayscale() {
    if (Capacitor.isNativePlatform()) {
      return GrayScrollNativePlugin.applyGrayscale();
    }
    localStorage.setItem(BROWSER_GRAYSCALE_KEY, 'true');
    return { mode: 'browser_mock', active: true };
  },

  async removeGrayscale() {
    if (Capacitor.isNativePlatform()) {
      return GrayScrollNativePlugin.removeGrayscale();
    }
    localStorage.setItem(BROWSER_GRAYSCALE_KEY, 'false');
    return { active: false };
  },

  async unlockWithChallenge({ mode, pin = '' }) {
    if (Capacitor.isNativePlatform()) {
      return GrayScrollNativePlugin.unlockWithChallenge({ mode, pin });
    }
    if (mode === 'pin') {
      const saved = localStorage.getItem(BROWSER_PIN_KEY);
      if (saved && saved !== pin) throw new Error('Incorrect PIN');
    }
    localStorage.setItem(BROWSER_GRAYSCALE_KEY, 'false');
    return { unlocked: true };
  },

  async setTrustedPin({ pin, holderName }) {
    if (Capacitor.isNativePlatform()) {
      return GrayScrollNativePlugin.setTrustedPin({ pin, holderName });
    }
    if (!pin) localStorage.removeItem(BROWSER_PIN_KEY);
    else localStorage.setItem(BROWSER_PIN_KEY, pin);
    return { enabled: Boolean(pin) };
  },

  async simulateSwipe(app = 'instagram') {
    if (Capacitor.isNativePlatform()) {
      return GrayScrollNativePlugin.simulateSwipe({ app });
    }
    const c = readBrowserCounts();
    c[app] = (c[app] || 0) + 1;
    localStorage.setItem(BROWSER_COUNTS_KEY, JSON.stringify(c));
    return { total: c.instagram + c.youtube + c.facebook + c.snapchat };
  },

  async addLimitReachedListener(callback) {
    if (Capacitor.isNativePlatform()) {
      return GrayScrollNativePlugin.addListener('onLimitReached', callback);
    }
    return { remove: () => {} };
  }
};
