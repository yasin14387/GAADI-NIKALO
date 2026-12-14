package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.NikaloGaadiTheme

class MainActivity : ComponentActivity() {
  private val gameViewModel: GameViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(AndroidColor.parseColor("#1B1F3B")),
      navigationBarStyle = SystemBarStyle.dark(AndroidColor.parseColor("#0E1127")),
    )
    setContent {
      NikaloGaadiTheme {
        NikaloGaadiApp(
          viewModel = gameViewModel,
          onExitApp = { finish() },
        )
      }
    }
  }
}

@Composable
fun NikaloGaadiApp(
  viewModel: GameViewModel,
  onExitApp: () -> Unit,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val lifecycleOwner = LocalLifecycleOwner.current

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_PAUSE -> viewModel.setPaused(true)
        Lifecycle.Event.ON_RESUME -> viewModel.setPaused(false)
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  BackHandler(enabled = true) {
    viewModel.onBackPressed()
  }

  val adBottomPadding = if (uiState.bannerVisible) uiState.bannerHeightDp.dp else 0.dp

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Brush.verticalGradient(listOf(GameConfig.BgTop, GameConfig.BgBottom)))
      .windowInsetsPadding(WindowInsets.safeDrawing),
  ) {
    // Active screen container with bottom padding reserved for banner ad
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(bottom = adBottomPadding),
      contentAlignment = Alignment.Center,
    ) {
      AnimatedContent(
        targetState = uiState.screen,
        transitionSpec = {
          fadeIn(tween(240)) togetherWith fadeOut(tween(200))
        },
        label = "screen_transition",
      ) { screen ->
        when (screen) {
          AppScreen.SPLASH -> SplashScreen(
            onSkip = {
              viewModel.onUserInteraction()
              viewModel.goToHome()
            },
          )
          AppScreen.HOME -> HomeScreen(
            uiState = uiState,
            onPlay = { viewModel.startLevel(uiState.save.highestLevel) },
            onOpenMap = { viewModel.openLevelMap() },
            onOpenSkins = { viewModel.openSkins() },
            onOpenDaily = { viewModel.openDailyModal() },
            onOpenSettings = { viewModel.openSettings() },
          )
          AppScreen.MAP -> LevelMapScreen(
            uiState = uiState,
            onBack = { viewModel.goToHome() },
            onPrevPage = { viewModel.changeMapPage(-1) },
            onNextPage = { viewModel.changeMapPage(1) },
            onSelectLevel = { viewModel.startLevel(it) },
          )
          AppScreen.GAME -> GameplayScreen(
            uiState = uiState,
            engine = viewModel.boardEngine,
            onBack = { viewModel.goToHome() },
            onRestart = { viewModel.startLevel(uiState.currentLevel) },
            onHint = { viewModel.onPowerUpButtonTapped(PowerUpType.HINT) },
            onTow = { viewModel.onPowerUpButtonTapped(PowerUpType.TOW) },
            onCancelTow = { viewModel.cancelTowMode() },
          )
          AppScreen.SKINS -> SkinsScreen(
            uiState = uiState,
            onBack = { viewModel.goToHome() },
            onSkinAction = { viewModel.onSkinAction(it) },
          )
          AppScreen.SETTINGS -> SettingsScreen(
            uiState = uiState,
            onBack = { viewModel.goToHome() },
            onToggleSound = { viewModel.toggleSound() },
            onToggleMusic = { viewModel.toggleMusic() },
            onToggleVibration = { viewModel.toggleVibration() },
            onPrivacyPolicy = { viewModel.openPrivacyPolicy() },
            onRequestReset = { viewModel.openResetConfirm() },
          )
        }
      }

      // Active Modals (also safely above bottom banner ad)
      when (uiState.modal) {
        ActiveModal.WIN -> WinModal(
          uiState = uiState,
          onDoubleCoins = { viewModel.onDoubleWinCoinsClicked() },
          onNext = { viewModel.onNextLevelClicked() },
          onReplay = { viewModel.startLevel(uiState.currentLevel) },
          onHome = { viewModel.goToHome() },
        )
        ActiveModal.LOSE -> LoseModal(
          uiState = uiState,
          onAdRefill = { viewModel.onRefillHeartsWithAd() },
          onCoinRefill = { viewModel.onRefillHeartsWithCoins() },
          onRetry = { viewModel.startLevel(uiState.currentLevel) },
          onHome = { viewModel.goToHome() },
        )
        ActiveModal.POWERUP -> PowerUpModal(
          type = uiState.pendingPowerUp,
          adsEnabled = uiState.adConfig.adsEnabled,
          onWatchAd = { viewModel.onPowerUpAdConfirm() },
          onUseCoins = { viewModel.onPowerUpCoinsConfirm() },
          onCancel = { viewModel.closeModal() },
        )
        ActiveModal.DAILY -> DailyRewardModal(
          uiState = uiState,
          onClaim = { viewModel.claimDaily(1) },
          onClaimDouble = { viewModel.onClaimDailyDoubleClicked() },
          onClose = { viewModel.closeModal() },
        )
        ActiveModal.EXIT -> ConfirmModal(
          title = "Exit Game?",
          subtitle = "Your progress is automatically saved.",
          confirmLabel = "Exit",
          cancelLabel = "Stay",
          onCancel = { viewModel.closeModal() },
          onConfirm = onExitApp,
        )
        ActiveModal.RESET -> ConfirmModal(
          title = "Reset Progress?",
          subtitle = "This clears your level progress, stars, skins, and coins.",
          confirmLabel = "Reset",
          cancelLabel = "Cancel",
          titleColor = GameConfig.Danger,
          onCancel = { viewModel.closeModal() },
          onConfirm = { viewModel.resetAllProgress() },
        )
        ActiveModal.NONE -> Unit
      }

      // Toast Pill Notification
      AnimatedVisibility(
        visible = uiState.toastMessage != null,
        enter = fadeIn(tween(160)),
        exit = fadeOut(tween(180)),
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .padding(bottom = 68.dp),
      ) {
        val msg = uiState.toastMessage
        if (msg != null) {
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(999.dp))
              .background(Color(0xFF141830))
              .border(1.5.dp, GameConfig.Primary, RoundedCornerShape(999.dp))
              .padding(horizontal = 18.dp, vertical = 10.dp),
          ) {
            Text(
              text = msg,
              color = Color.White,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 13.sp,
            )
          }
        }
      }
    }

    // Native Bottom Banner Slot (pinned cleanly below content)
    AnimatedVisibility(
      visible = uiState.bannerVisible,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.align(Alignment.BottomCenter),
    ) {
      NativeBannerAdBar(heightDp = uiState.bannerHeightDp)
    }

    // Interstitial Overlay (between levels only)
    if (uiState.interstitialActive) {
      NativeInterstitialAdOverlay(onClose = { viewModel.finishInterstitial() })
    }

    // Rewarded Overlay (only when Watch Ad button tapped)
    if (uiState.rewardedActive) {
      NativeRewardedAdOverlay(onComplete = { earned -> viewModel.finishRewarded(earned) })
    }
  }
}
