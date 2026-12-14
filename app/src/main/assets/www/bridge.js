/* ============================================================================
 * Nikalo Gaadi — Ads Bridge Contract & Browser Mock Bridge (bridge.js)
 * Talks to ads and native device actions ONLY through window.GameBridge.
 * ============================================================================ */

(function () {
  const CFG = window.NG_CONFIG;

  function setAdHeightCss(px) {
    const val = Math.max(0, Math.round(Number(px) || 0));
    document.documentElement.style.setProperty('--ad-h', val + 'px');
  }

  function createMockBridge() {
    let bannerEl = null;

    function ensureBannerEl() {
      if (bannerEl) return bannerEl;
      bannerEl = document.createElement('div');
      bannerEl.id = 'mock-banner-ad';
      bannerEl.style.cssText = [
        'position:fixed',
        'left:0',
        'right:0',
        'bottom:0',
        'height:60px',
        'background:#4A4F63',
        'border-top:2px solid #636A84',
        'color:#E6EAF5',
        'font-family:system-ui,-apple-system,"Segoe UI",Roboto,sans-serif',
        'font-size:13px',
        'font-weight:800',
        'letter-spacing:0.6px',
        'display:none',
        'align-items:center',
        'justify-content:center',
        'z-index:9000',
        'user-select:none'
      ].join(';');
      bannerEl.textContent = 'Test Banner Ad';
      document.body.appendChild(bannerEl);
      return bannerEl;
    }

    function createOverlay(titleText) {
      const overlay = document.createElement('div');
      overlay.style.cssText = [
        'position:fixed',
        'inset:0',
        'background:rgba(10,12,24,0.96)',
        'z-index:10000',
        'display:flex',
        'flex-direction:column',
        'align-items:center',
        'justify-content:center',
        'gap:18px',
        'padding:24px',
        'color:#FFFFFF',
        'font-family:system-ui,-apple-system,"Segoe UI",Roboto,sans-serif',
        'user-select:none'
      ].join(';');

      const badge = document.createElement('div');
      badge.textContent = 'AD PREVIEW';
      badge.style.cssText = 'font-size:11px;font-weight:800;letter-spacing:1.4px;color:#FFC928;background:#272C4F;padding:6px 12px;border-radius:999px;';

      const title = document.createElement('div');
      title.textContent = titleText;
      title.style.cssText = 'font-size:24px;font-weight:900;text-align:center;';

      const sub = document.createElement('div');
      sub.style.cssText = 'font-size:15px;color:#B4BCD8;font-weight:600;text-align:center;';

      const btnRow = document.createElement('div');
      btnRow.style.cssText = 'display:flex;gap:12px;margin-top:8px;';

      overlay.appendChild(badge);
      overlay.appendChild(title);
      overlay.appendChild(sub);
      overlay.appendChild(btnRow);
      document.body.appendChild(overlay);
      return { overlay, sub, btnRow };
    }

    return {
      isNative: false,
      config: Object.assign({}, CFG.AD_DEFAULTS),

      showBanner() {
        const el = ensureBannerEl();
        el.style.display = 'flex';
        setAdHeightCss(60);
        window.dispatchEvent(new CustomEvent('gamebridge:banner', { detail: { height: 60 } }));
      },

      hideBanner() {
        if (bannerEl) bannerEl.style.display = 'none';
        setAdHeightCss(0);
        window.dispatchEvent(new CustomEvent('gamebridge:banner', { detail: { height: 0 } }));
      },

      showInterstitial() {
        return new Promise((resolve) => {
          const ui = createOverlay('Test Interstitial Ad');
          let left = 2;
          const closeBtn = document.createElement('button');
          closeBtn.disabled = true;
          closeBtn.textContent = 'Close in ' + left + 's';
          closeBtn.style.cssText = 'min-height:48px;min-width:140px;padding:12px 22px;border-radius:14px;border:none;font-size:15px;font-weight:800;background:#3A3F55;color:#B4BCD8;cursor:not-allowed;';
          ui.sub.textContent = 'Interstitial preview between levels';
          ui.btnRow.appendChild(closeBtn);

          const timer = window.setInterval(() => {
            left--;
            if (left <= 0) {
              window.clearInterval(timer);
              closeBtn.disabled = false;
              closeBtn.textContent = 'Close Ad';
              closeBtn.style.background = '#FFC928';
              closeBtn.style.color = '#1B1F3B';
              closeBtn.style.cursor = 'pointer';
            } else {
              closeBtn.textContent = 'Close in ' + left + 's';
            }
          }, 1000);

          closeBtn.addEventListener('click', () => {
            if (closeBtn.disabled) return;
            window.clearInterval(timer);
            ui.overlay.remove();
            resolve();
          });
        });
      },

      showRewarded() {
        return new Promise((resolve) => {
          const ui = createOverlay('Test Rewarded Ad');
          let left = 3;
          let earned = false;

          const skipBtn = document.createElement('button');
          skipBtn.textContent = 'Close Early';
          skipBtn.style.cssText = 'min-height:48px;padding:12px 18px;border-radius:14px;border:2px solid #4A5178;font-size:14px;font-weight:800;background:#272C4F;color:#FFFFFF;cursor:pointer;';

          const claimBtn = document.createElement('button');
          claimBtn.disabled = true;
          claimBtn.textContent = 'Reward in ' + left + 's';
          claimBtn.style.cssText = 'min-height:48px;min-width:150px;padding:12px 20px;border-radius:14px;border:none;font-size:15px;font-weight:800;background:#3A3F55;color:#B4BCD8;cursor:not-allowed;';

          ui.sub.textContent = 'Watch until countdown ends to earn your reward';
          ui.btnRow.appendChild(skipBtn);
          ui.btnRow.appendChild(claimBtn);

          const timer = window.setInterval(() => {
            left--;
            if (left <= 0) {
              window.clearInterval(timer);
              earned = true;
              ui.sub.textContent = 'Reward unlocked!';
              skipBtn.style.display = 'none';
              claimBtn.disabled = false;
              claimBtn.textContent = 'Claim Reward';
              claimBtn.style.background = '#2ECC71';
              claimBtn.style.color = '#0E1127';
              claimBtn.style.cursor = 'pointer';
            } else {
              claimBtn.textContent = 'Reward in ' + left + 's';
            }
          }, 1000);

          skipBtn.addEventListener('click', () => {
            window.clearInterval(timer);
            ui.overlay.remove();
            resolve(false);
          });

          claimBtn.addEventListener('click', () => {
            if (!earned) return;
            window.clearInterval(timer);
            ui.overlay.remove();
            resolve(true);
          });
        });
      },

      exitApp() {
        // No-op in browser preview
      }
    };
  }

  if (!window.GameBridge) {
    window.GameBridge = createMockBridge();
  }

  window.addEventListener('gamebridge:banner', (event) => {
    const height = event && event.detail ? event.detail.height : 0;
    setAdHeightCss(height);
  });

  // Central Ad Policy Controller enforcing Section 2 rules
  let bannerShownOnce = false;
  let levelsFinishedSinceInterstitial = 0;
  let lastInterstitialTimestamp = 0;
  let rewardedWatchedRecently = false;
  let adInFlight = false;

  function getAdConfig() {
    const live = (window.GameBridge && window.GameBridge.config) || {};
    return {
      adsEnabled: live.adsEnabled !== undefined ? Boolean(live.adsEnabled) : CFG.AD_DEFAULTS.adsEnabled,
      interstitialEvery: Math.max(1, Number(live.interstitialEvery) || CFG.AD_DEFAULTS.interstitialEvery),
      interstitialMinGapSec: Math.max(0, Number(live.interstitialMinGapSec) || CFG.AD_DEFAULTS.interstitialMinGapSec),
      firstInterstitialLevel: Math.max(1, Number(live.firstInterstitialLevel) || CFG.AD_DEFAULTS.firstInterstitialLevel)
    };
  }

  function isAdsEnabled() {
    return getAdConfig().adsEnabled;
  }

  function showBannerOnceOnHome() {
    if (bannerShownOnce) return;
    const cfg = getAdConfig();
    if (!cfg.adsEnabled) {
      setAdHeightCss(0);
      return;
    }
    bannerShownOnce = true;
    try {
      window.GameBridge.showBanner();
    } catch (_err) {
      // Ignore bridge failure
    }
  }

  function recordLevelWin() {
    levelsFinishedSinceInterstitial++;
  }

  function clearRewardedFlagForNewRound() {
    rewardedWatchedRecently = false;
  }

  async function maybeShowInterstitialAfterWin(completedLevel) {
    const cfg = getAdConfig();
    if (!cfg.adsEnabled || adInFlight) return;
    if (completedLevel < cfg.firstInterstitialLevel) return;
    if (rewardedWatchedRecently) {
      rewardedWatchedRecently = false;
      return;
    }
    if (levelsFinishedSinceInterstitial < cfg.interstitialEvery) return;

    const now = Date.now();
    if (lastInterstitialTimestamp > 0 && now - lastInterstitialTimestamp < cfg.interstitialMinGapSec * 1000) {
      return;
    }

    adInFlight = true;
    levelsFinishedSinceInterstitial = 0;
    lastInterstitialTimestamp = now;
    try {
      await window.GameBridge.showInterstitial();
    } catch (_err) {
      // Never block progression if interstitial fails
    } finally {
      adInFlight = false;
    }
  }

  async function requestRewarded(onToast) {
    const cfg = getAdConfig();
    if (!cfg.adsEnabled || adInFlight) return false;
    adInFlight = true;
    try {
      const earned = await window.GameBridge.showRewarded();
      if (earned === true) {
        rewardedWatchedRecently = true;
        return true;
      }
      if (typeof onToast === 'function') {
        onToast('Ad not ready, try again');
      }
      return false;
    } catch (_err) {
      if (typeof onToast === 'function') {
        onToast('Ad not ready, try again');
      }
      return false;
    } finally {
      adInFlight = false;
    }
  }

  function openPrivacyUrl() {
    const url = CFG.PRIVACY_URL;
    try {
      if (window.GameBridge && typeof window.GameBridge.openUrl === 'function') {
        window.GameBridge.openUrl(url);
      } else {
        window.open(url, '_blank', 'noopener,noreferrer');
      }
    } catch (_err) {
      // Fallback safely
    }
  }

  window.NG_ADS = {
    getAdConfig,
    isAdsEnabled,
    showBannerOnceOnHome,
    recordLevelWin,
    clearRewardedFlagForNewRound,
    maybeShowInterstitialAfterWin,
    requestRewarded,
    openPrivacyUrl
  };
})();
