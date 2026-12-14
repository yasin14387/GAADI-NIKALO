/* ============================================================================
 * Nikalo Gaadi — Safe LocalStorage Persistence & Haptics (storage.js)
 * Stores all progress under one key: "ng_save_v1"
 * ============================================================================ */

(function () {
  const CFG = window.NG_CONFIG;
  const SAVE_KEY = CFG.SAVE_KEY;

  function createDefaultSave() {
    return {
      v: 1,
      highestLevel: 1,
      stars: {},
      coins: CFG.ECONOMY.startingCoins,
      selectedSkin: 'classic',
      ownedSkins: ['classic'],
      settings: {
        sound: true,
        music: false,
        vibration: true
      },
      daily: {
        streak: 0,
        lastClaimDate: ''
      },
      stats: {
        levelsCleared: 0
      }
    };
  }

  function sanitizeSave(raw) {
    const def = createDefaultSave();
    if (!raw || typeof raw !== 'object') return def;

    const out = createDefaultSave();
    if (typeof raw.highestLevel === 'number' && Number.isFinite(raw.highestLevel) && raw.highestLevel >= 1) {
      out.highestLevel = Math.floor(raw.highestLevel);
    }
    if (typeof raw.coins === 'number' && Number.isFinite(raw.coins) && raw.coins >= 0) {
      out.coins = Math.floor(raw.coins);
    }
    if (raw.stars && typeof raw.stars === 'object') {
      const cleanStars = {};
      for (const k of Object.keys(raw.stars)) {
        const lvl = parseInt(k, 10);
        const val = raw.stars[k];
        if (Number.isFinite(lvl) && lvl >= 1 && typeof val === 'number' && val >= 1 && val <= 3) {
          cleanStars[String(lvl)] = Math.floor(val);
        }
      }
      out.stars = cleanStars;
    }

    const validSkinIds = new Set(CFG.SKINS.map((s) => s.id));
    if (Array.isArray(raw.ownedSkins)) {
      const owned = raw.ownedSkins.filter((id) => typeof id === 'string' && validSkinIds.has(id));
      if (!owned.includes('classic')) owned.unshift('classic');
      out.ownedSkins = Array.from(new Set(owned));
    }
    if (typeof raw.selectedSkin === 'string' && out.ownedSkins.includes(raw.selectedSkin)) {
      out.selectedSkin = raw.selectedSkin;
    }

    if (raw.settings && typeof raw.settings === 'object') {
      out.settings.sound = typeof raw.settings.sound === 'boolean' ? raw.settings.sound : true;
      out.settings.music = typeof raw.settings.music === 'boolean' ? raw.settings.music : false;
      out.settings.vibration = typeof raw.settings.vibration === 'boolean' ? raw.settings.vibration : true;
    }

    if (raw.daily && typeof raw.daily === 'object') {
      if (typeof raw.daily.streak === 'number' && Number.isFinite(raw.daily.streak) && raw.daily.streak >= 0) {
        out.daily.streak = Math.floor(raw.daily.streak) % 7;
      }
      if (typeof raw.daily.lastClaimDate === 'string') {
        out.daily.lastClaimDate = raw.daily.lastClaimDate;
      }
    }

    if (raw.stats && typeof raw.stats === 'object') {
      if (typeof raw.stats.levelsCleared === 'number' && Number.isFinite(raw.stats.levelsCleared) && raw.stats.levelsCleared >= 0) {
        out.stats.levelsCleared = Math.floor(raw.stats.levelsCleared);
      }
    }

    return out;
  }

  let state = createDefaultSave();

  function readRawSave() {
    let rawStr = null;
    try {
      rawStr = window.localStorage.getItem(SAVE_KEY);
    } catch (_err) {
      rawStr = null;
    }
    if (!rawStr && window.GameBridge && typeof window.GameBridge.loadSave === 'function') {
      try {
        rawStr = window.GameBridge.loadSave(SAVE_KEY);
      } catch (_err) {
        rawStr = null;
      }
    }
    return rawStr;
  }

  function load() {
    try {
      const rawStr = readRawSave();
      if (!rawStr) {
        state = createDefaultSave();
        return state;
      }
      const parsed = JSON.parse(rawStr);
      state = sanitizeSave(parsed);
    } catch (_err) {
      state = createDefaultSave();
    }
    return state;
  }

  function save() {
    const serialized = JSON.stringify(state);
    try {
      window.localStorage.setItem(SAVE_KEY, serialized);
    } catch (_err) {
      // Ignore storage quota or opaque-origin errors safely
    }
    try {
      if (window.GameBridge && typeof window.GameBridge.writeSave === 'function') {
        window.GameBridge.writeSave(SAVE_KEY, serialized);
      }
    } catch (_err) {
      // Ignore native bridge write errors safely
    }
  }

  function reset() {
    state = createDefaultSave();
    save();
    return state;
  }

  function getTodayKey() {
    const d = new Date();
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return y + '-' + m + '-' + day;
  }

  function getYesterdayKey() {
    const d = new Date();
    d.setDate(d.getDate() - 1);
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return y + '-' + m + '-' + day;
  }

  function getDailyStatus() {
    const today = getTodayKey();
    const yesterday = getYesterdayKey();
    const last = state.daily.lastClaimDate;
    const claimedToday = last === today;

    let currentDayIndex = 0; // 0..6
    if (claimedToday) {
      currentDayIndex = (state.daily.streak + 6) % 7;
    } else if (last === yesterday) {
      currentDayIndex = state.daily.streak % 7;
    } else {
      currentDayIndex = 0;
    }

    return {
      canClaim: !claimedToday,
      claimedToday: claimedToday,
      dayIndex: currentDayIndex,
      amount: CFG.DAILY_REWARDS[currentDayIndex]
    };
  }

  function claimDaily(multiplier) {
    const status = getDailyStatus();
    if (!status.canClaim) return 0;
    const mult = multiplier === 2 ? 2 : 1;
    const earned = status.amount * mult;
    state.coins += earned;
    state.daily.streak = (status.dayIndex + 1) % 7;
    state.daily.lastClaimDate = getTodayKey();
    save();
    return earned;
  }

  function getTotalStars() {
    let total = 0;
    for (const k of Object.keys(state.stars)) {
      total += state.stars[k] || 0;
    }
    return total;
  }

  function vibrate(ms) {
    if (!state.settings.vibration) return;
    const duration = Math.max(10, Math.min(40, ms || 16));
    try {
      if (window.GameBridge && typeof window.GameBridge.vibrate === 'function') {
        window.GameBridge.vibrate(duration);
      } else if (typeof navigator !== 'undefined' && typeof navigator.vibrate === 'function') {
        navigator.vibrate(duration);
      }
    } catch (_err) {
      // Haptics not supported
    }
  }

  load();

  window.NG_STORAGE = {
    get state() {
      return state;
    },
    load,
    save,
    reset,
    getDailyStatus,
    claimDaily,
    getTotalStars,
    vibrate
  };
})();
