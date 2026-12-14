/* ============================================================================
 * Nikalo Gaadi — Application Controller & Screen Router (app.js)
 * Connects UI screens, Canvas game board, Ads Bridge, Back button, and Pause.
 * ============================================================================ */

(function () {
  const CFG = window.NG_CONFIG;
  const STORE = window.NG_STORAGE;
  const AUDIO = window.NG_AUDIO;
  const LEVELS = window.NG_LEVELS;
  const RENDERER = window.NG_RENDERER;
  const ADS = window.NG_ADS;

  const $ = (id) => document.getElementById(id);

  // Crisp SVG: small TV with play triangle for every Rewarded Ad button
  const TV_AD_SVG =
    '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' +
    '<rect x="2" y="5" width="20" height="14" rx="3" />' +
    '<polygon points="10 9 15 12 10 15 10 9" fill="currentColor" stroke="none" />' +
    '<line x1="8" y1="21" x2="16" y2="21" />' +
    '</svg>';

  const HEART_SVG =
    '<svg class="heart-icon" width="20" height="20" viewBox="0 0 24 24" fill="#FF4D5E" aria-hidden="true">' +
    '<path d="M12 21.35l-1.45-1.32C5.4 15.36 2 12.28 2 8.5 2 5.42 4.42 3 7.5 3c1.74 0 3.41.81 4.5 2.09C13.09 3.81 14.76 3 16.5 3 19.58 3 22 5.42 22 8.5c0 3.78-3.4 6.86-8.55 11.54L12 21.35z" />' +
    '</svg>';

  function starSvg(filled, size) {
    const s = size || 12;
    const fill = filled ? '#FFC928' : 'rgba(180,188,216,0.28)';
    return (
      '<svg width="' + s + '" height="' + s + '" viewBox="0 0 24 24" fill="' + fill + '" aria-hidden="true">' +
      '<path d="M12 2l3.09 6.26L22 9.27l-5 4.87L18.18 22 12 18.56 5.82 22 7 14.14l-5-4.87 6.91-1.01L12 2z" />' +
      '</svg>'
    );
  }

  const CROWN_SVG =
    '<svg width="11" height="11" viewBox="0 0 24 24" fill="#FFC928" aria-hidden="true">' +
    '<path d="M5 16L3 5l5.5 5L12 4l3.5 6L21 5l-2 11H5z" />' +
    '</svg>';

  const LOCK_SVG =
    '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' +
    '<rect x="5" y="11" width="14" height="10" rx="2" />' +
    '<path d="M8 11V7a4 4 0 0 1 8 0v4" />' +
    '</svg>';

  // Populate TV icons into every rewarded button slot
  document.querySelectorAll('.tv-icon-slot').forEach((slot) => {
    slot.innerHTML = TV_AD_SVG;
  });

  // App state
  let currentScreen = 'splash';
  let activeModal = null;
  let mapPage = 0; // 50 levels per page
  let currentLevelNum = 1;
  let currentLevelData = null;
  let hearts = CFG.ECONOMY.maxHearts;
  let towModeActive = false;
  let pendingPowerup = null; // 'hint' | 'tow'
  let lastWinCoins = 0;
  let winCoinsDoubled = false;
  let toastTimer = null;

  // Game canvas board instance
  const board = RENDERER.createGameBoard($('game-canvas'), {
    onProgress(left) {
      $('game-cars-left').textContent = left === 1 ? '1 car left' : left + ' cars left';
    },
    onBump(hitType) {
      if (hearts <= 0) return;
      hearts = Math.max(0, hearts - 1);
      renderHearts();
      if (hitType === 'gate') {
        showToast('Pedestrian gate is closed!');
      }
      if (hearts <= 0) {
        AUDIO.playLose();
        board.setPaused(true);
        openLoseModal();
      }
    },
    onGateOpen() {
      showToast('Pedestrian Gate Opened!');
    },
    onTowComplete() {
      setTowMode(false);
    },
    onWin() {
      handleLevelWin();
    }
  });

  function showToast(msg) {
    const el = $('toast');
    el.textContent = msg;
    el.classList.add('show');
    if (toastTimer) window.clearTimeout(toastTimer);
    toastTimer = window.setTimeout(() => {
      el.classList.remove('show');
    }, 2200);
  }

  function refreshCoinDisplays() {
    const c = STORE.state.coins;
    $('home-coins').textContent = String(c);
    $('game-coins').textContent = String(c);
    $('skins-coins').textContent = String(c);
  }

  function showScreen(name) {
    const screens = ['splash', 'home', 'map', 'game', 'skins', 'settings'];
    for (let i = 0; i < screens.length; i++) {
      const el = $('screen-' + screens[i]);
      if (el) el.classList.toggle('active', screens[i] === name);
    }
    currentScreen = name;

    if (name === 'home') {
      board.setPaused(true);
      updateHomeUI();
      ADS.showBannerOnceOnHome();
    } else if (name === 'game') {
      board.setPaused(false);
      board.start();
      window.requestAnimationFrame(() => board.resize());
    } else {
      board.setPaused(true);
      if (name === 'map') renderLevelMap();
      if (name === 'skins') renderSkinsShop();
      if (name === 'settings') renderSettings();
    }
  }

  function openModal(id) {
    closeAllModals();
    const el = $(id);
    if (el) {
      el.classList.add('open');
      activeModal = id;
    }
  }

  function closeAllModals() {
    if (!activeModal) return;
    const el = $(activeModal);
    if (el) el.classList.remove('open');
    activeModal = null;
  }

  function updateHomeUI() {
    refreshCoinDisplays();
    const lvl = STORE.state.highestLevel;
    $('home-play-label').textContent = 'PLAY LEVEL ' + lvl;
    const isBoss = lvl >= CFG.BOSS_EVERY_N_LEVELS && lvl % CFG.BOSS_EVERY_N_LEVELS === 0;
    $('home-boss-badge').classList.toggle('hidden', !isBoss);

    $('home-stars-label').textContent = STORE.getTotalStars() + ' ★';
    const skinObj = CFG.SKINS.find((s) => s.id === STORE.state.selectedSkin) || CFG.SKINS[0];
    $('home-skin-label').textContent = skinObj.name;

    const daily = STORE.getDailyStatus();
    $('daily-notif-dot').classList.toggle('hidden', !daily.canClaim);
    $('home-daily-label').textContent = daily.canClaim ? 'Day ' + (daily.dayIndex + 1) : 'Claimed';
  }

  function renderHearts() {
    const container = $('game-hearts');
    let html = '';
    for (let i = 0; i < CFG.ECONOMY.maxHearts; i++) {
      const lostClass = i >= hearts ? ' lost' : '';
      html += HEART_SVG.replace('class="heart-icon"', 'class="heart-icon' + lostClass + '"');
    }
    container.innerHTML = html;
  }

  function updatePowerupButtonLabels() {
    const adsOn = ADS.isAdsEnabled();
    $('hint-cost-label').textContent = adsOn
      ? CFG.ECONOMY.hintCost + ' / Free Ad'
      : CFG.ECONOMY.hintCost + ' Coins';
    $('tow-cost-label').textContent = adsOn
      ? CFG.ECONOMY.towCost + ' / Free Ad'
      : CFG.ECONOMY.towCost + ' Coins';
  }

  function setTowMode(active) {
    towModeActive = Boolean(active);
    board.setTowMode(towModeActive);
    $('tow-banner').classList.toggle('visible', towModeActive);
  }

  function startLevel(levelNumber) {
    closeAllModals();
    setTowMode(false);
    ADS.clearRewardedFlagForNewRound();

    currentLevelNum = Math.max(1, Math.floor(levelNumber));
    currentLevelData = LEVELS.generateLevel(currentLevelNum);
    hearts = CFG.ECONOMY.maxHearts;

    $('game-level-num').textContent = 'Level ' + currentLevelNum;
    $('game-boss-tag').classList.toggle('hidden', !currentLevelData.isBoss);
    $('game-grid-info').textContent =
      currentLevelData.gridSize + '×' + currentLevelData.gridSize +
      (currentLevelData.gates.length > 0 ? ' • Gate' : currentLevelData.obstacles.length > 0 ? ' • Obstacles' : ' Lot');

    renderHearts();
    refreshCoinDisplays();
    updatePowerupButtonLabels();

    showScreen('game');
    board.loadLevel(currentLevelData);
    window.requestAnimationFrame(() => board.resize());
  }

  function handleLevelWin() {
    AUDIO.playWin();
    STORE.vibrate(30);
    ADS.recordLevelWin();

    const starsEarned = Math.max(1, Math.min(3, hearts));
    const baseCoins = CFG.ECONOMY.baseWinCoins + starsEarned * CFG.ECONOMY.coinsPerStar;
    const mult = currentLevelData && currentLevelData.isBoss ? CFG.BOSS_COIN_MULTIPLIER : 1;
    lastWinCoins = baseCoins * mult;
    winCoinsDoubled = false;

    const prevStars = STORE.state.stars[String(currentLevelNum)] || 0;
    if (starsEarned > prevStars) {
      STORE.state.stars[String(currentLevelNum)] = starsEarned;
    }
    if (currentLevelNum >= STORE.state.highestLevel) {
      STORE.state.highestLevel = currentLevelNum + 1;
    }
    STORE.state.coins += lastWinCoins;
    STORE.state.stats.levelsCleared += 1;
    STORE.save();
    refreshCoinDisplays();

    $('win-boss-banner').classList.toggle('hidden', !(currentLevelData && currentLevelData.isBoss));
    $('win-sub').textContent = 'Level ' + currentLevelNum + ' Complete';
    $('win-coins-earned').textContent = '+' + lastWinCoins;

    let starsHtml = '';
    for (let i = 1; i <= 3; i++) {
      const dim = i > starsEarned ? ' dim' : '';
      starsHtml += '<span class="win-star' + dim + '">' + starSvg(i <= starsEarned, 42) + '</span>';
    }
    $('win-stars').innerHTML = starsHtml;

    const doubleBtn = $('btn-win-double');
    doubleBtn.classList.toggle('hidden', !ADS.isAdsEnabled());
    doubleBtn.disabled = false;

    openModal('modal-win');
  }

  function openLoseModal() {
    const adsOn = ADS.isAdsEnabled();
    $('btn-lose-ad-refill').classList.toggle('hidden', !adsOn);
    $('lose-coin-refill-label').textContent =
      'REFILL HEARTS (' + CFG.ECONOMY.refillHeartsCost + ' COINS)';
    openModal('modal-lose');
  }

  function refillHeartsAndContinue() {
    hearts = CFG.ECONOMY.maxHearts;
    renderHearts();
    closeAllModals();
    board.setPaused(false);
    AUDIO.playCoin();
    showToast('Hearts refilled!');
  }

  // ==================== Power-Ups (Hint & Tow Truck) ====================
  function triggerPowerupAction(type) {
    if (type === 'hint') {
      const ok = board.showHint();
      if (ok) {
        AUDIO.playHint();
        STORE.vibrate(14);
        showToast('Try the highlighted car!');
      } else {
        showToast('No hint needed!');
      }
    } else if (type === 'tow') {
      setTowMode(true);
      AUDIO.playTap();
      STORE.vibrate(14);
    }
  }

  function onPowerupRequested(type) {
    if (currentScreen !== 'game' || hearts <= 0) return;
    if (type === 'tow' && towModeActive) {
      setTowMode(false);
      return;
    }

    const cost = type === 'hint' ? CFG.ECONOMY.hintCost : CFG.ECONOMY.towCost;

    // When ads are disabled, never show any watch-ad option; spend coins directly
    if (!ADS.isAdsEnabled()) {
      if (STORE.state.coins < cost) {
        showToast('Need ' + cost + ' coins!');
        AUDIO.playBumpHonk();
        return;
      }
      STORE.state.coins -= cost;
      STORE.save();
      refreshCoinDisplays();
      triggerPowerupAction(type);
      return;
    }

    pendingPowerup = type;
    $('powerup-title').textContent = type === 'hint' ? 'Hint' : 'Tow Truck';
    $('powerup-desc').textContent =
      type === 'hint'
        ? 'Highlight a vehicle with a clear path out of the lot.'
        : 'Pick any vehicle and airlift it straight out of the lot!';
    $('btn-powerup-coins').textContent = 'USE ' + cost + ' COINS';
    $('btn-powerup-ad').classList.remove('hidden');
    openModal('modal-powerup');
  }

  // ==================== Level Map ====================
  function renderLevelMap() {
    const perPage = 50;
    const startLvl = mapPage * perPage + 1;
    const endLvl = startLvl + perPage - 1;
    const highest = STORE.state.highestLevel;

    $('map-total-stars').textContent = STORE.getTotalStars() + ' ★';
    $('map-range-label').textContent = 'Levels ' + startLvl + ' – ' + endLvl;
    $('btn-map-prev').disabled = mapPage <= 0;

    const grid = $('level-grid');
    grid.innerHTML = '';

    for (let lvl = startLvl; lvl <= endLvl; lvl++) {
      const btn = document.createElement('button');
      const unlocked = lvl <= highest;
      const isCurrent = lvl === highest;
      const isBoss = lvl >= CFG.BOSS_EVERY_N_LEVELS && lvl % CFG.BOSS_EVERY_N_LEVELS === 0;
      const stars = STORE.state.stars[String(lvl)] || 0;

      btn.className = 'lvl-cell' + (isCurrent ? ' current' : '') + (isBoss ? ' boss' : '') + (!unlocked ? ' locked' : '');
      btn.disabled = !unlocked;

      let inner = '';
      if (isBoss) {
        inner += '<span class="lvl-boss-crown">' + CROWN_SVG + '</span>';
      }
      if (!unlocked) {
        inner += LOCK_SVG + '<span style="font-size:11px;">' + lvl + '</span>';
      } else {
        inner += '<span>' + lvl + '</span>';
        inner += '<div class="lvl-stars">' +
          starSvg(stars >= 1, 11) +
          starSvg(stars >= 2, 11) +
          starSvg(stars >= 3, 11) +
          '</div>';
      }
      btn.innerHTML = inner;

      if (unlocked) {
        btn.addEventListener('click', () => {
          AUDIO.playTap();
          STORE.vibrate(12);
          startLevel(lvl);
        });
      }
      grid.appendChild(btn);
    }
  }

  // ==================== Skins Shop ====================
  function renderSkinsShop() {
    refreshCoinDisplays();
    const list = $('skins-list');
    list.innerHTML = '';

    for (let i = 0; i < CFG.SKINS.length; i++) {
      const skin = CFG.SKINS[i];
      const owned = STORE.state.ownedSkins.includes(skin.id);
      const equipped = STORE.state.selectedSkin === skin.id;

      const card = document.createElement('div');
      card.className = 'card skin-card' + (equipped ? ' equipped' : '');

      const preview = document.createElement('canvas');
      preview.className = 'skin-preview-canvas';
      RENDERER.renderSkinPreview(preview, skin.id);

      const info = document.createElement('div');
      info.className = 'skin-info';
      info.innerHTML =
        '<div class="skin-name">' + skin.name + '</div>' +
        '<div class="skin-tagline">' + skin.tagline + '</div>';

      const actionBtn = document.createElement('button');
      if (equipped) {
        actionBtn.className = 'btn btn-success';
        actionBtn.textContent = 'Equipped';
        actionBtn.disabled = true;
      } else if (owned) {
        actionBtn.className = 'btn btn-secondary';
        actionBtn.textContent = 'Equip';
        actionBtn.addEventListener('click', () => {
          AUDIO.playTap();
          STORE.vibrate(14);
          STORE.state.selectedSkin = skin.id;
          STORE.save();
          renderSkinsShop();
          showToast(skin.name + ' equipped!');
        });
      } else {
        actionBtn.className = 'btn btn-primary';
        actionBtn.textContent = skin.price + ' C';
        actionBtn.addEventListener('click', () => {
          if (STORE.state.coins < skin.price) {
            AUDIO.playBumpHonk();
            showToast('Need ' + skin.price + ' coins!');
            return;
          }
          AUDIO.playCoin();
          STORE.vibrate(20);
          STORE.state.coins -= skin.price;
          STORE.state.ownedSkins.push(skin.id);
          STORE.state.selectedSkin = skin.id;
          STORE.save();
          renderSkinsShop();
          showToast(skin.name + ' unlocked!');
        });
      }

      card.appendChild(preview);
      card.appendChild(info);
      card.appendChild(actionBtn);
      list.appendChild(card);
    }
  }

  // ==================== Daily Reward Modal ====================
  function openDailyModal() {
    const status = STORE.getDailyStatus();
    const grid = $('daily-grid');
    grid.innerHTML = '';

    for (let i = 0; i < CFG.DAILY_REWARDS.length; i++) {
      const box = document.createElement('div');
      const isDone = status.claimedToday ? i <= status.dayIndex : i < status.dayIndex;
      const isToday = i === status.dayIndex && status.canClaim;
      box.className = 'daily-day' + (i === 6 ? ' day7' : '') + (isToday ? ' today' : '') + (isDone ? ' done' : '');
      box.innerHTML =
        '<span>Day ' + (i + 1) + '</span>' +
        '<span class="daily-amt">+' + CFG.DAILY_REWARDS[i] + '</span>' +
        '<span style="font-size:10px;color:#B4BCD8;">' + (isDone ? 'Claimed' : isToday ? 'Today!' : 'Coins') + '</span>';
      grid.appendChild(box);
    }

    const claimBtn = $('btn-daily-claim');
    const doubleBtn = $('btn-daily-double');

    if (status.canClaim) {
      $('daily-sub').textContent = 'Day ' + (status.dayIndex + 1) + ' bonus: +' + status.amount + ' coins!';
      claimBtn.disabled = false;
      claimBtn.textContent = 'CLAIM +' + status.amount + ' COINS';
      $('daily-double-label').textContent = 'CLAIM 2X (+' + status.amount * 2 + ')';
      doubleBtn.classList.toggle('hidden', !ADS.isAdsEnabled());
      doubleBtn.disabled = false;
    } else {
      $('daily-sub').textContent = 'Already claimed today! Come back tomorrow.';
      claimBtn.disabled = true;
      claimBtn.textContent = 'CLAIMED TODAY';
      doubleBtn.classList.add('hidden');
    }

    openModal('modal-daily');
  }

  // ==================== Settings ====================
  function renderSettings() {
    const s = STORE.state.settings;
    setToggleState($('toggle-sound'), s.sound);
    setToggleState($('toggle-music'), s.music);
    setToggleState($('toggle-vibration'), s.vibration);
  }

  function setToggleState(el, on) {
    el.classList.toggle('on', Boolean(on));
    el.setAttribute('aria-checked', on ? 'true' : 'false');
  }

  // ==================== Wire Button Events ====================
  $('btn-home-play').addEventListener('click', () => {
    AUDIO.playTap();
    STORE.vibrate(14);
    startLevel(STORE.state.highestLevel);
  });

  $('btn-home-map').addEventListener('click', () => {
    AUDIO.playTap();
    STORE.vibrate(12);
    mapPage = Math.floor((STORE.state.highestLevel - 1) / 50);
    showScreen('map');
  });

  $('btn-home-skins').addEventListener('click', () => {
    AUDIO.playTap();
    STORE.vibrate(12);
    showScreen('skins');
  });

  $('btn-home-daily').addEventListener('click', () => {
    AUDIO.playTap();
    STORE.vibrate(12);
    openDailyModal();
  });

  $('btn-home-settings').addEventListener('click', () => {
    AUDIO.playTap();
    STORE.vibrate(12);
    showScreen('settings');
  });

  $('btn-map-back').addEventListener('click', () => { AUDIO.playTap(); showScreen('home'); });
  $('btn-skins-back').addEventListener('click', () => { AUDIO.playTap(); showScreen('home'); });
  $('btn-settings-back').addEventListener('click', () => { AUDIO.playTap(); showScreen('home'); });

  $('btn-map-prev').addEventListener('click', () => {
    if (mapPage > 0) {
      AUDIO.playTap();
      mapPage--;
      renderLevelMap();
    }
  });
  $('btn-map-next').addEventListener('click', () => {
    AUDIO.playTap();
    mapPage++;
    renderLevelMap();
  });

  $('btn-game-back').addEventListener('click', () => {
    AUDIO.playTap();
    setTowMode(false);
    showScreen('home');
  });

  $('btn-restart').addEventListener('click', () => {
    AUDIO.playTap();
    STORE.vibrate(12);
    startLevel(currentLevelNum);
  });

  $('btn-hint').addEventListener('click', () => {
    AUDIO.playTap();
    onPowerupRequested('hint');
  });

  $('btn-tow').addEventListener('click', () => {
    AUDIO.playTap();
    onPowerupRequested('tow');
  });

  $('btn-tow-cancel').addEventListener('click', () => {
    AUDIO.playTap();
    setTowMode(false);
  });

  // Power-Up Choice Modal
  $('btn-powerup-ad').addEventListener('click', async () => {
    AUDIO.playTap();
    const type = pendingPowerup;
    const btn = $('btn-powerup-ad');
    btn.disabled = true;
    const earned = await ADS.requestRewarded(showToast);
    btn.disabled = false;
    if (earned && type) {
      closeAllModals();
      triggerPowerupAction(type);
    }
  });

  $('btn-powerup-coins').addEventListener('click', () => {
    AUDIO.playTap();
    const type = pendingPowerup;
    const cost = type === 'hint' ? CFG.ECONOMY.hintCost : CFG.ECONOMY.towCost;
    if (STORE.state.coins < cost) {
      AUDIO.playBumpHonk();
      showToast('Need ' + cost + ' coins!');
      return;
    }
    STORE.state.coins -= cost;
    STORE.save();
    refreshCoinDisplays();
    closeAllModals();
    triggerPowerupAction(type);
  });

  $('btn-powerup-cancel').addEventListener('click', () => {
    AUDIO.playTap();
    closeAllModals();
  });

  // Win Modal Actions
  $('btn-win-double').addEventListener('click', async () => {
    if (winCoinsDoubled) return;
    AUDIO.playTap();
    const btn = $('btn-win-double');
    btn.disabled = true;
    const earned = await ADS.requestRewarded(showToast);
    if (earned) {
      winCoinsDoubled = true;
      STORE.state.coins += lastWinCoins;
      STORE.save();
      refreshCoinDisplays();
      $('win-coins-earned').textContent = '+' + (lastWinCoins * 2);
      btn.classList.add('hidden');
      AUDIO.playCoin();
      showToast('Coins doubled!');
    } else {
      btn.disabled = false;
    }
  });

  $('btn-win-next').addEventListener('click', async () => {
    AUDIO.playTap();
    STORE.vibrate(16);
    const btn = $('btn-win-next');
    btn.disabled = true;
    // Interstitial ONLY right after tapping NEXT on win screen
    await ADS.maybeShowInterstitialAfterWin(currentLevelNum);
    btn.disabled = false;
    startLevel(currentLevelNum + 1);
  });

  $('btn-win-replay').addEventListener('click', () => {
    AUDIO.playTap();
    startLevel(currentLevelNum);
  });

  $('btn-win-home').addEventListener('click', () => {
    AUDIO.playTap();
    closeAllModals();
    showScreen('home');
  });

  // Lose Modal Actions
  $('btn-lose-ad-refill').addEventListener('click', async () => {
    AUDIO.playTap();
    const btn = $('btn-lose-ad-refill');
    btn.disabled = true;
    const earned = await ADS.requestRewarded(showToast);
    btn.disabled = false;
    if (earned) {
      refillHeartsAndContinue();
    }
  });

  $('btn-lose-coin-refill').addEventListener('click', () => {
    AUDIO.playTap();
    const cost = CFG.ECONOMY.refillHeartsCost;
    if (STORE.state.coins < cost) {
      AUDIO.playBumpHonk();
      showToast('Need ' + cost + ' coins!');
      return;
    }
    STORE.state.coins -= cost;
    STORE.save();
    refreshCoinDisplays();
    refillHeartsAndContinue();
  });

  $('btn-lose-retry').addEventListener('click', () => {
    AUDIO.playTap();
    startLevel(currentLevelNum);
  });

  $('btn-lose-home').addEventListener('click', () => {
    AUDIO.playTap();
    closeAllModals();
    showScreen('home');
  });

  // Daily Modal Actions
  $('btn-daily-claim').addEventListener('click', () => {
    const earned = STORE.claimDaily(1);
    if (earned > 0) {
      AUDIO.playCoin();
      STORE.vibrate(20);
      refreshCoinDisplays();
      updateHomeUI();
      showToast('Claimed +' + earned + ' coins!');
      closeAllModals();
    }
  });

  $('btn-daily-double').addEventListener('click', async () => {
    AUDIO.playTap();
    const btn = $('btn-daily-double');
    btn.disabled = true;
    const ok = await ADS.requestRewarded(showToast);
    btn.disabled = false;
    if (ok) {
      const earned = STORE.claimDaily(2);
      if (earned > 0) {
        AUDIO.playCoin();
        STORE.vibrate(25);
        refreshCoinDisplays();
        updateHomeUI();
        showToast('Claimed 2X: +' + earned + ' coins!');
        closeAllModals();
      }
    }
  });

  $('btn-daily-close').addEventListener('click', () => {
    AUDIO.playTap();
    closeAllModals();
  });

  // Settings Toggles
  $('toggle-sound').addEventListener('click', () => {
    STORE.state.settings.sound = !STORE.state.settings.sound;
    STORE.save();
    renderSettings();
    if (STORE.state.settings.sound) AUDIO.playTap();
  });

  $('toggle-music').addEventListener('click', () => {
    STORE.state.settings.music = !STORE.state.settings.music;
    STORE.save();
    renderSettings();
    AUDIO.unlock();
    AUDIO.syncMusicState();
    AUDIO.playTap();
  });

  $('toggle-vibration').addEventListener('click', () => {
    STORE.state.settings.vibration = !STORE.state.settings.vibration;
    STORE.save();
    renderSettings();
    AUDIO.playTap();
    if (STORE.state.settings.vibration) STORE.vibrate(18);
  });

  $('btn-privacy').addEventListener('click', () => {
    AUDIO.playTap();
    ADS.openPrivacyUrl();
  });

  $('btn-reset-save').addEventListener('click', () => {
    AUDIO.playTap();
    openModal('modal-reset');
  });

  $('btn-reset-no').addEventListener('click', () => {
    AUDIO.playTap();
    closeAllModals();
  });

  $('btn-reset-yes').addEventListener('click', () => {
    STORE.reset();
    AUDIO.syncMusicState();
    closeAllModals();
    renderSettings();
    refreshCoinDisplays();
    showToast('Progress reset!');
  });

  // Exit Modal Actions
  $('btn-exit-no').addEventListener('click', () => {
    AUDIO.playTap();
    closeAllModals();
  });

  $('btn-exit-yes').addEventListener('click', () => {
    closeAllModals();
    try {
      if (window.GameBridge && typeof window.GameBridge.exitApp === 'function') {
        window.GameBridge.exitApp();
      }
    } catch (_err) {}
  });

  // ==================== Native Android Back Button Event ====================
  window.addEventListener('gamebridge:back', () => {
    if (activeModal) {
      if (activeModal === 'modal-win' || activeModal === 'modal-lose') {
        closeAllModals();
        showScreen('home');
      } else {
        closeAllModals();
      }
      return;
    }
    if (currentScreen === 'game' && towModeActive) {
      setTowMode(false);
      return;
    }
    if (currentScreen !== 'home' && currentScreen !== 'splash') {
      showScreen('home');
      return;
    }
    if (currentScreen === 'home') {
      openModal('modal-exit');
    }
  });

  // ==================== Pause / Resume & Visibility Handling ====================
  function onAppPause() {
    AUDIO.setPaused(true);
    board.setPaused(true);
  }

  function onAppResume() {
    AUDIO.setPaused(false);
    if (currentScreen === 'game' && !activeModal) {
      board.setPaused(false);
    }
  }

  window.addEventListener('gamebridge:pause', onAppPause);
  window.addEventListener('gamebridge:resume', onAppResume);
  document.addEventListener('visibilitychange', () => {
    if (document.hidden) onAppPause();
    else onAppResume();
  });

  window.addEventListener('resize', () => {
    if (currentScreen === 'game') board.resize();
  });

  window.addEventListener('gamebridge:banner', () => {
    if (currentScreen === 'game') {
      window.setTimeout(() => board.resize(), 40);
    }
  });

  // Prevent accidental context menu / pinch zoom
  window.addEventListener('contextmenu', (e) => e.preventDefault());

  // ==================== Boot Splash -> Home ====================
  $('splash-game-name').textContent = CFG.GAME_NAME;
  document.title = CFG.GAME_NAME;

  let splashDone = false;
  function leaveSplash() {
    if (splashDone) return;
    splashDone = true;
    showScreen('home');
  }

  $('screen-splash').addEventListener('pointerdown', leaveSplash, { once: true });
  window.setTimeout(leaveSplash, 1000);
})();
