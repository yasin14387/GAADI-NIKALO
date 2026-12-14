package com.example

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BridgeAdConfig(
  val adsEnabled: Boolean = true,
  val interstitialEvery: Int = 3,
  val interstitialMinGapSec: Int = 90,
  val firstInterstitialLevel: Int = 3,
)

enum class AppScreen { SPLASH, HOME, MAP, GAME, SKINS, SETTINGS }

enum class PowerUpType { HINT, TOW }

enum class ActiveModal { NONE, WIN, LOSE, POWERUP, DAILY, EXIT, RESET }

data class AppUiState(
  val screen: AppScreen = AppScreen.SPLASH,
  val modal: ActiveModal = ActiveModal.NONE,
  val save: SaveData = SaveData(),
  val dailyStatus: DailyStatus = DailyStatus(true, false, 0, GameConfig.DailyRewards.first()),
  val adConfig: BridgeAdConfig = GameConfig.DefaultAdConfig,
  val bannerVisible: Boolean = false,
  val bannerHeightDp: Int = 60,
  val interstitialActive: Boolean = false,
  val rewardedActive: Boolean = false,
  val isPaused: Boolean = false,
  // Gameplay HUD state
  val currentLevel: Int = 1,
  val gridSize: Int = 6,
  val isBossLevel: Boolean = false,
  val hasObstacles: Boolean = false,
  val hasGate: Boolean = false,
  val hearts: Int = GameConfig.MAX_HEARTS,
  val carsLeft: Int = 4,
  val totalCars: Int = 4,
  val towModeActive: Boolean = false,
  val pendingPowerUp: PowerUpType = PowerUpType.HINT,
  // Win screen state
  val lastWinStars: Int = 3,
  val lastWinCoins: Int = 35,
  val winCoinsDoubled: Boolean = false,
  // Map pagination
  val mapPage: Int = 0,
  // Toast notification
  val toastMessage: String? = null,
)

/**
 * Central ViewModel + AdMob-ready GameBridge Policy Controller.
 * Enforces every banner, interstitial, rewarded, back-button, and pause/resume rule.
 */
class GameViewModel(application: Application) : AndroidViewModel(application) {
  val storage = GameStorage(application.applicationContext)
  val sound = SoundEngine()

  private val _uiState = MutableStateFlow(AppUiState())
  val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

  private var bannerShownOnce = false
  private var levelsFinishedSinceInterstitial = 0
  private var lastInterstitialTimeMs = 0L
  private var rewardedWatchedThisRound = false
  private var onInterstitialDone: (() -> Unit)? = null
  private var onRewardedDone: ((Boolean) -> Unit)? = null
  private var toastJob: Job? = null

  val boardEngine: ParkingBoardEngine = ParkingBoardEngine(
    onProgress = { left, total ->
      _uiState.update { it.copy(carsLeft = left, totalCars = total) }
    },
    onBump = { hitType -> handleBump(hitType) },
    onGateOpen = { showToast("Pedestrian Gate Opened!") },
    onTowComplete = { _uiState.update { it.copy(towModeActive = false) } },
    onWinTriggered = { handleWin() },
    sound = sound,
    onVibrate = { ms -> vibrate(ms) },
  )

  init {
    val loaded = storage.load()
    sound.updateSettings(loaded.settings.sound, loaded.settings.music)
    _uiState.update {
      it.copy(
        save = loaded,
        dailyStatus = storage.getDailyStatus(loaded),
      )
    }
    // Smoothly transition splash -> home
    viewModelScope.launch {
      delay(950L)
      if (_uiState.value.screen == AppScreen.SPLASH) {
        goToHome()
      }
    }
  }

  fun onUserInteraction() {
    sound.unlock()
  }

  fun vibrate(ms: Int = 14) {
    storage.vibrate(_uiState.value.save.settings.vibration, ms)
  }

  fun showToast(msg: String) {
    _uiState.update { it.copy(toastMessage = msg) }
    toastJob?.cancel()
    toastJob = viewModelScope.launch {
      delay(2200L)
      _uiState.update { it.copy(toastMessage = null) }
    }
  }

  // ==================== Navigation ====================
  fun goToHome() {
    val st = _uiState.value
    boardEngine.towMode = false
    val shouldShowBanner = !bannerShownOnce && st.adConfig.adsEnabled
    if (shouldShowBanner) bannerShownOnce = true

    _uiState.update {
      it.copy(
        screen = AppScreen.HOME,
        modal = ActiveModal.NONE,
        towModeActive = false,
        bannerVisible = if (shouldShowBanner) true else it.bannerVisible,
        dailyStatus = storage.getDailyStatus(it.save),
      )
    }
  }

  fun openLevelMap() {
    sound.unlock()
    sound.playTap()
    vibrate(12)
    val page = ((_uiState.value.save.highestLevel - 1) / 50).coerceAtLeast(0)
    _uiState.update { it.copy(screen = AppScreen.MAP, modal = ActiveModal.NONE, mapPage = page) }
  }

  fun changeMapPage(delta: Int) {
    sound.playTap()
    _uiState.update { it.copy(mapPage = (it.mapPage + delta).coerceAtLeast(0)) }
  }

  fun openSkins() {
    sound.unlock()
    sound.playTap()
    vibrate(12)
    _uiState.update { it.copy(screen = AppScreen.SKINS, modal = ActiveModal.NONE) }
  }

  fun openSettings() {
    sound.unlock()
    sound.playTap()
    vibrate(12)
    _uiState.update { it.copy(screen = AppScreen.SETTINGS, modal = ActiveModal.NONE) }
  }

  fun openDailyModal() {
    sound.unlock()
    sound.playTap()
    vibrate(12)
    _uiState.update {
      it.copy(
        modal = ActiveModal.DAILY,
        dailyStatus = storage.getDailyStatus(it.save),
      )
    }
  }

  fun closeModal() {
    sound.playTap()
    _uiState.update { it.copy(modal = ActiveModal.NONE) }
  }

  fun openResetConfirm() {
    sound.playTap()
    _uiState.update { it.copy(modal = ActiveModal.RESET) }
  }

  // ==================== Gameplay ====================
  fun startLevel(levelNumber: Int) {
    sound.unlock()
    val lvl = levelNumber.coerceAtLeast(1)
    val spec = LevelGenerator.generateLevel(lvl)
    rewardedWatchedThisRound = false
    boardEngine.loadLevel(spec)

    _uiState.update {
      it.copy(
        screen = AppScreen.GAME,
        modal = ActiveModal.NONE,
        currentLevel = lvl,
        gridSize = spec.gridSize,
        isBossLevel = spec.isBoss,
        hasObstacles = spec.obstacles.isNotEmpty(),
        hasGate = spec.gates.isNotEmpty(),
        hearts = GameConfig.MAX_HEARTS,
        carsLeft = spec.cars.size,
        totalCars = spec.cars.size,
        towModeActive = false,
      )
    }
  }

  private fun handleBump(hitType: HitBlockerType) {
    val cur = _uiState.value
    if (cur.hearts <= 0) return
    val nextHearts = (cur.hearts - 1).coerceAtLeast(0)
    if (hitType == HitBlockerType.GATE) {
      showToast("Pedestrian gate is closed!")
    }
    if (nextHearts == 0) {
      sound.playLose()
      _uiState.update { it.copy(hearts = 0, modal = ActiveModal.LOSE, towModeActive = false) }
    } else {
      _uiState.update { it.copy(hearts = nextHearts) }
    }
  }

  private fun handleWin() {
    val cur = _uiState.value
    sound.playWin()
    vibrate(30)
    levelsFinishedSinceInterstitial++

    val starsEarned = cur.hearts.coerceIn(1, 3)
    val base = GameConfig.BASE_WIN_COINS + starsEarned * GameConfig.COINS_PER_STAR
    val mult = if (cur.isBossLevel) GameConfig.BOSS_COIN_MULTIPLIER else 1
    val earned = base * mult

    val prevStars = cur.save.stars[cur.currentLevel] ?: 0
    val updatedStars = cur.save.stars.toMutableMap().apply {
      if (starsEarned > prevStars) put(cur.currentLevel, starsEarned)
    }
    val updatedSave = cur.save.copy(
      highestLevel = maxOf(cur.save.highestLevel, cur.currentLevel + 1),
      stars = updatedStars,
      coins = cur.save.coins + earned,
      levelsCleared = cur.save.levelsCleared + 1,
    )
    storage.save(updatedSave)

    _uiState.update {
      it.copy(
        save = updatedSave,
        lastWinStars = starsEarned,
        lastWinCoins = earned,
        winCoinsDoubled = false,
        modal = ActiveModal.WIN,
      )
    }
  }

  fun onNextLevelClicked() {
    sound.playTap()
    vibrate(16)
    val completedLevel = _uiState.value.currentLevel
    maybeShowInterstitialAfterWin(completedLevel) {
      startLevel(completedLevel + 1)
    }
  }

  fun onDoubleWinCoinsClicked() {
    val cur = _uiState.value
    if (cur.winCoinsDoubled || !cur.adConfig.adsEnabled) return
    sound.playTap()
    requestRewardedAd { earned ->
      if (earned) {
        val updated = _uiState.value.save.copy(coins = _uiState.value.save.coins + cur.lastWinCoins)
        storage.save(updated)
        sound.playCoin()
        _uiState.update {
          it.copy(save = updated, winCoinsDoubled = true)
        }
        showToast("Coins doubled!")
      }
    }
  }

  // ==================== Power-Ups & Refills ====================
  fun onPowerUpButtonTapped(type: PowerUpType) {
    sound.unlock()
    sound.playTap()
    val cur = _uiState.value
    if (cur.screen != AppScreen.GAME || cur.hearts <= 0) return
    if (type == PowerUpType.TOW && cur.towModeActive) {
      cancelTowMode()
      return
    }
    val cost = if (type == PowerUpType.HINT) GameConfig.HINT_COST else GameConfig.TOW_COST
    if (!cur.adConfig.adsEnabled) {
      spendCoinsForPowerUp(type, cost)
    } else {
      _uiState.update { it.copy(pendingPowerUp = type, modal = ActiveModal.POWERUP) }
    }
  }

  fun onPowerUpCoinsConfirm() {
    val type = _uiState.value.pendingPowerUp
    val cost = if (type == PowerUpType.HINT) GameConfig.HINT_COST else GameConfig.TOW_COST
    spendCoinsForPowerUp(type, cost)
  }

  fun onPowerUpAdConfirm() {
    val type = _uiState.value.pendingPowerUp
    sound.playTap()
    requestRewardedAd { earned ->
      if (earned) {
        _uiState.update { it.copy(modal = ActiveModal.NONE) }
        activatePowerUp(type)
      }
    }
  }

  private fun spendCoinsForPowerUp(type: PowerUpType, cost: Int) {
    val cur = _uiState.value
    if (cur.save.coins < cost) {
      sound.playBumpHonk()
      showToast("Need $cost coins!")
      return
    }
    val updated = cur.save.copy(coins = cur.save.coins - cost)
    storage.save(updated)
    _uiState.update { it.copy(save = updated, modal = ActiveModal.NONE) }
    activatePowerUp(type)
  }

  private fun activatePowerUp(type: PowerUpType) {
    if (type == PowerUpType.HINT) {
      if (boardEngine.showHint()) {
        sound.playHint()
        vibrate(14)
        showToast("Try the highlighted car!")
      } else {
        showToast("No hint needed!")
      }
    } else {
      boardEngine.towMode = true
      vibrate(14)
      _uiState.update { it.copy(towModeActive = true) }
    }
  }

  fun cancelTowMode() {
    sound.playTap()
    boardEngine.towMode = false
    _uiState.update { it.copy(towModeActive = false) }
  }

  fun onRefillHeartsWithAd() {
    if (!_uiState.value.adConfig.adsEnabled) return
    sound.playTap()
    requestRewardedAd { earned ->
      if (earned) refillHearts()
    }
  }

  fun onRefillHeartsWithCoins() {
    val cur = _uiState.value
    val cost = GameConfig.REFILL_HEARTS_COST
    if (cur.save.coins < cost) {
      sound.playBumpHonk()
      showToast("Need $cost coins!")
      return
    }
    val updated = cur.save.copy(coins = cur.save.coins - cost)
    storage.save(updated)
    _uiState.update { it.copy(save = updated) }
    refillHearts()
  }

  private fun refillHearts() {
    sound.playCoin()
    vibrate(18)
    _uiState.update { it.copy(hearts = GameConfig.MAX_HEARTS, modal = ActiveModal.NONE) }
    showToast("Hearts refilled!")
  }

  // ==================== Skins & Daily ====================
  fun onSkinAction(skin: GameConfig.SkinSpec) {
    sound.unlock()
    val cur = _uiState.value.save
    when {
      cur.selectedSkin == skin.id -> Unit
      skin.id in cur.ownedSkins -> {
        sound.playTap()
        vibrate(14)
        val updated = cur.copy(selectedSkin = skin.id)
        storage.save(updated)
        _uiState.update { it.copy(save = updated) }
        showToast("${skin.name} equipped!")
      }
      cur.coins < skin.price -> {
        sound.playBumpHonk()
        showToast("Need ${skin.price} coins!")
      }
      else -> {
        sound.playCoin()
        vibrate(20)
        val updated = cur.copy(
          coins = cur.coins - skin.price,
          ownedSkins = cur.ownedSkins + skin.id,
          selectedSkin = skin.id,
        )
        storage.save(updated)
        _uiState.update { it.copy(save = updated) }
        showToast("${skin.name} unlocked!")
      }
    }
  }

  fun claimDaily(multiplier: Int = 1) {
    val cur = _uiState.value
    val status = storage.getDailyStatus(cur.save)
    if (!status.canClaim) return
    val earned = status.amount * if (multiplier == 2) 2 else 1
    val updated = cur.save.copy(
      coins = cur.save.coins + earned,
      daily = DailyStreakState(
        streak = (status.dayIndex + 1) % 7,
        lastClaimDate = storage.todayKey(),
      ),
    )
    storage.save(updated)
    sound.playCoin()
    vibrate(22)
    _uiState.update {
      it.copy(
        save = updated,
        dailyStatus = storage.getDailyStatus(updated),
        modal = ActiveModal.NONE,
      )
    }
    showToast(if (multiplier == 2) "Claimed 2X: +$earned coins!" else "Claimed +$earned coins!")
  }

  fun onClaimDailyDoubleClicked() {
    if (!_uiState.value.adConfig.adsEnabled) return
    sound.playTap()
    requestRewardedAd { earned ->
      if (earned) claimDaily(2)
    }
  }

  // ==================== Settings ====================
  fun toggleSound() {
    sound.unlock()
    val s = _uiState.value.save.settings
    val next = s.copy(sound = !s.sound)
    saveSettings(next)
    if (next.sound) sound.playTap()
  }

  fun toggleMusic() {
    sound.unlock()
    val s = _uiState.value.save.settings
    val next = s.copy(music = !s.music)
    saveSettings(next)
    sound.playTap()
  }

  fun toggleVibration() {
    sound.unlock()
    val s = _uiState.value.save.settings
    val next = s.copy(vibration = !s.vibration)
    saveSettings(next)
    sound.playTap()
    if (next.vibration) vibrate(18)
  }

  private fun saveSettings(settings: GameSettings) {
    sound.updateSettings(settings.sound, settings.music)
    val updated = _uiState.value.save.copy(settings = settings)
    storage.save(updated)
    _uiState.update { it.copy(save = updated) }
  }

  fun resetAllProgress() {
    val fresh = SaveData()
    storage.save(fresh)
    sound.updateSettings(fresh.settings.sound, fresh.settings.music)
    _uiState.update {
      it.copy(
        save = fresh,
        dailyStatus = storage.getDailyStatus(fresh),
        modal = ActiveModal.NONE,
      )
    }
    showToast("Progress reset!")
  }

  fun openPrivacyPolicy() {
    sound.playTap()
    try {
      val intent = Intent(Intent.ACTION_VIEW, Uri.parse(GameConfig.PRIVACY_URL)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      getApplication<Application>().startActivity(intent)
    } catch (_err: Exception) {
      showToast(GameConfig.PRIVACY_URL)
    }
  }

  // ==================== Ad Bridge Policy ====================
  private fun maybeShowInterstitialAfterWin(completedLevel: Int, onContinue: () -> Unit) {
    val cfg = _uiState.value.adConfig
    if (!cfg.adsEnabled || _uiState.value.interstitialActive || _uiState.value.rewardedActive) {
      onContinue()
      return
    }
    if (completedLevel < cfg.firstInterstitialLevel) {
      onContinue()
      return
    }
    if (rewardedWatchedThisRound) {
      rewardedWatchedThisRound = false
      onContinue()
      return
    }
    if (levelsFinishedSinceInterstitial < cfg.interstitialEvery) {
      onContinue()
      return
    }
    val now = System.currentTimeMillis()
    if (lastInterstitialTimeMs > 0L && now - lastInterstitialTimeMs < cfg.interstitialMinGapSec * 1000L) {
      onContinue()
      return
    }

    levelsFinishedSinceInterstitial = 0
    lastInterstitialTimeMs = now
    onInterstitialDone = onContinue
    _uiState.update { it.copy(interstitialActive = true) }
  }

  fun finishInterstitial() {
    _uiState.update { it.copy(interstitialActive = false) }
    val cb = onInterstitialDone
    onInterstitialDone = null
    cb?.invoke()
  }

  private fun requestRewardedAd(onResult: (Boolean) -> Unit) {
    val cfg = _uiState.value.adConfig
    if (!cfg.adsEnabled || _uiState.value.interstitialActive || _uiState.value.rewardedActive) {
      onResult(false)
      return
    }
    onRewardedDone = { earned ->
      if (earned) {
        rewardedWatchedThisRound = true
      } else {
        showToast("Ad not ready, try again")
      }
      onResult(earned)
    }
    _uiState.update { it.copy(rewardedActive = true) }
  }

  fun finishRewarded(earned: Boolean) {
    _uiState.update { it.copy(rewardedActive = false) }
    val cb = onRewardedDone
    onRewardedDone = null
    cb?.invoke(earned)
  }

  // ==================== Back Button & Lifecycle ====================
  fun onBackPressed() {
    val st = _uiState.value
    when {
      st.interstitialActive -> Unit // Wait for interstitial close button
      st.rewardedActive -> finishRewarded(false)
      st.modal != ActiveModal.NONE -> {
        if (st.modal == ActiveModal.WIN || st.modal == ActiveModal.LOSE) {
          goToHome()
        } else {
          closeModal()
        }
      }
      st.screen == AppScreen.GAME && st.towModeActive -> cancelTowMode()
      st.screen != AppScreen.HOME && st.screen != AppScreen.SPLASH -> goToHome()
      st.screen == AppScreen.HOME -> _uiState.update { it.copy(modal = ActiveModal.EXIT) }
    }
  }

  fun setPaused(paused: Boolean) {
    sound.setPaused(paused)
    _uiState.update { it.copy(isPaused = paused) }
  }

  override fun onCleared() {
    super.onCleared()
    sound.release()
  }
}
