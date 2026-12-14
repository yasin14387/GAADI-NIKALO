package com.example

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun ModalScrim(content: @Composable () -> Unit) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color(0xC8080A18))
      .padding(20.dp),
    contentAlignment = Alignment.Center,
  ) {
    GameCard(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 380.dp),
      contentPadding = PaddingValues(20.dp),
    ) {
      content()
    }
  }
}

@Composable
fun WinModal(
  uiState: AppUiState,
  onDoubleCoins: () -> Unit,
  onNext: () -> Unit,
  onReplay: () -> Unit,
  onHome: () -> Unit,
) {
  val shownCoins = if (uiState.winCoinsDoubled) uiState.lastWinCoins * 2 else uiState.lastWinCoins
  ModalScrim {
    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      if (uiState.isBossLevel) {
        BossPill("BOSS LOT CLEARED • 2X COINS")
        Spacer(modifier = Modifier.height(8.dp))
      }
      Text("Lot Cleared!", color = Color.White, fontWeight = FontWeight.Black, fontSize = 26.sp)
      Text(
        "Level ${uiState.currentLevel} Complete",
        color = GameConfig.TextMuted,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
      )
      Spacer(modifier = Modifier.height(12.dp))
      StarsRow(stars = uiState.lastWinStars, iconSize = 40.dp, spacing = 8.dp)
      Spacer(modifier = Modifier.height(14.dp))

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(14.dp))
          .background(GameConfig.BgBottom.copy(alpha = 0.6f))
          .border(1.dp, GameConfig.CardBorder, RoundedCornerShape(14.dp))
          .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        CoinBadgeIcon()
        Text("+$shownCoins", color = GameConfig.Primary, fontWeight = FontWeight.Black, fontSize = 22.sp)
      }

      Spacer(modifier = Modifier.height(14.dp))

      if (uiState.adConfig.adsEnabled && !uiState.winCoinsDoubled) {
        TactileButton(
          onClick = onDoubleCoins,
          topColor = GameConfig.Success,
          bottomEdgeColor = GameConfig.SuccessEdge,
          contentColor = GameConfig.BgBottom,
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("win_double_coins_button"),
        ) {
          WatchAdTvIcon(tint = GameConfig.BgBottom)
          Text("2X COINS", color = GameConfig.BgBottom, fontWeight = FontWeight.Black, fontSize = 16.sp)
        }
        Spacer(modifier = Modifier.height(10.dp))
      }

      TactileButton(
        onClick = onNext,
        modifier = Modifier
          .fillMaxWidth()
          .height(56.dp)
          .testTag("win_next_button"),
      ) {
        Text("NEXT LEVEL", color = GameConfig.PrimaryText, fontWeight = FontWeight.Black, fontSize = 18.sp)
      }

      Spacer(modifier = Modifier.height(10.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        TactileButton(
          onClick = onReplay,
          topColor = GameConfig.NeutralBtn,
          bottomEdgeColor = GameConfig.NeutralEdge,
          contentColor = Color.White,
          modifier = Modifier.weight(1f),
        ) {
          Text("Replay", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
        }
        TactileButton(
          onClick = onHome,
          topColor = GameConfig.NeutralBtn,
          bottomEdgeColor = GameConfig.NeutralEdge,
          contentColor = Color.White,
          modifier = Modifier.weight(1f),
        ) {
          Text("Home", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
        }
      }
    }
  }
}

@Composable
fun LoseModal(
  uiState: AppUiState,
  onAdRefill: () -> Unit,
  onCoinRefill: () -> Unit,
  onRetry: () -> Unit,
  onHome: () -> Unit,
) {
  ModalScrim {
    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text("Traffic Jammed!", color = GameConfig.Danger, fontWeight = FontWeight.Black, fontSize = 25.sp)
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        "You ran out of hearts. Refill all 3 hearts and keep going!",
        color = GameConfig.TextMuted,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(16.dp))

      if (uiState.adConfig.adsEnabled) {
        TactileButton(
          onClick = onAdRefill,
          topColor = GameConfig.Success,
          bottomEdgeColor = GameConfig.SuccessEdge,
          contentColor = GameConfig.BgBottom,
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("lose_ad_refill_button"),
        ) {
          WatchAdTvIcon(tint = GameConfig.BgBottom)
          Text("REFILL HEARTS (FREE)", color = GameConfig.BgBottom, fontWeight = FontWeight.Black, fontSize = 15.sp)
        }
        Spacer(modifier = Modifier.height(10.dp))
      }

      TactileButton(
        onClick = onCoinRefill,
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("lose_coin_refill_button"),
      ) {
        Text(
          "REFILL HEARTS (${GameConfig.REFILL_HEARTS_COST} COINS)",
          color = GameConfig.PrimaryText,
          fontWeight = FontWeight.Black,
          fontSize = 15.sp,
        )
      }

      Spacer(modifier = Modifier.height(10.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        TactileButton(
          onClick = onRetry,
          topColor = GameConfig.Secondary,
          bottomEdgeColor = GameConfig.SecondaryEdge,
          contentColor = Color.White,
          modifier = Modifier.weight(1f),
        ) {
          Text("Retry", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
        }
        TactileButton(
          onClick = onHome,
          topColor = GameConfig.NeutralBtn,
          bottomEdgeColor = GameConfig.NeutralEdge,
          contentColor = Color.White,
          modifier = Modifier.weight(1f),
        ) {
          Text("Home", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
        }
      }
    }
  }
}

@Composable
fun PowerUpModal(
  type: PowerUpType,
  adsEnabled: Boolean,
  onWatchAd: () -> Unit,
  onUseCoins: () -> Unit,
  onCancel: () -> Unit,
) {
  val title = if (type == PowerUpType.HINT) "Hint" else "Tow Truck"
  val desc = if (type == PowerUpType.HINT) {
    "Highlight a vehicle with a clear exit path right now."
  } else {
    "Pick any vehicle and airlift it straight out of the lot!"
  }
  val cost = if (type == PowerUpType.HINT) GameConfig.HINT_COST else GameConfig.TOW_COST

  ModalScrim {
    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(title, color = Color.White, fontWeight = FontWeight.Black, fontSize = 24.sp)
      Spacer(modifier = Modifier.height(6.dp))
      Text(desc, color = GameConfig.TextMuted, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, textAlign = TextAlign.Center)
      Spacer(modifier = Modifier.height(16.dp))

      if (adsEnabled) {
        TactileButton(
          onClick = onWatchAd,
          topColor = GameConfig.Success,
          bottomEdgeColor = GameConfig.SuccessEdge,
          contentColor = GameConfig.BgBottom,
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("powerup_ad_button"),
        ) {
          WatchAdTvIcon(tint = GameConfig.BgBottom)
          Text("WATCH AD (FREE)", color = GameConfig.BgBottom, fontWeight = FontWeight.Black, fontSize = 15.sp)
        }
        Spacer(modifier = Modifier.height(10.dp))
      }

      TactileButton(
        onClick = onUseCoins,
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("powerup_coins_button"),
      ) {
        Text("USE $cost COINS", color = GameConfig.PrimaryText, fontWeight = FontWeight.Black, fontSize = 15.sp)
      }
      Spacer(modifier = Modifier.height(10.dp))
      TactileButton(
        onClick = onCancel,
        topColor = GameConfig.NeutralBtn,
        bottomEdgeColor = GameConfig.NeutralEdge,
        contentColor = Color.White,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text("Cancel", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
      }
    }
  }
}

@Composable
fun DailyRewardModal(
  uiState: AppUiState,
  onClaim: () -> Unit,
  onClaimDouble: () -> Unit,
  onClose: () -> Unit,
) {
  val status = uiState.dailyStatus
  ModalScrim {
    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text("Daily Reward", color = Color.White, fontWeight = FontWeight.Black, fontSize = 24.sp)
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = if (status.canClaim) {
          "Day ${status.dayIndex + 1} bonus: +${status.amount} coins!"
        } else {
          "Already claimed today! Come back tomorrow."
        },
        color = GameConfig.TextMuted,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(12.dp))

      // Row 1: Days 1-4
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (i in 0..3) {
          DailyDayTile(index = i, status = status, modifier = Modifier.weight(1f))
        }
      }
      Spacer(modifier = Modifier.height(6.dp))
      // Row 2: Days 5-7 (Day 7 emphasized)
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        DailyDayTile(index = 4, status = status, modifier = Modifier.weight(1f))
        DailyDayTile(index = 5, status = status, modifier = Modifier.weight(1f))
        DailyDayTile(index = 6, status = status, modifier = Modifier.weight(2f))
      }

      Spacer(modifier = Modifier.height(16.dp))
      if (status.canClaim && uiState.adConfig.adsEnabled) {
        TactileButton(
          onClick = onClaimDouble,
          topColor = GameConfig.Success,
          bottomEdgeColor = GameConfig.SuccessEdge,
          contentColor = GameConfig.BgBottom,
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("daily_double_button"),
        ) {
          WatchAdTvIcon(tint = GameConfig.BgBottom)
          Text("CLAIM 2X (+${status.amount * 2})", color = GameConfig.BgBottom, fontWeight = FontWeight.Black, fontSize = 15.sp)
        }
        Spacer(modifier = Modifier.height(10.dp))
      }

      TactileButton(
        onClick = onClaim,
        enabled = status.canClaim,
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("daily_claim_button"),
      ) {
        Text(
          text = if (status.canClaim) "CLAIM +${status.amount} COINS" else "CLAIMED TODAY",
          color = GameConfig.PrimaryText,
          fontWeight = FontWeight.Black,
          fontSize = 15.sp,
        )
      }
      Spacer(modifier = Modifier.height(10.dp))
      TactileButton(
        onClick = onClose,
        topColor = GameConfig.NeutralBtn,
        bottomEdgeColor = GameConfig.NeutralEdge,
        contentColor = Color.White,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text("Close", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
      }
    }
  }
}

@Composable
private fun DailyDayTile(index: Int, status: DailyStatus, modifier: Modifier = Modifier) {
  val isDone = if (status.claimedToday) index <= status.dayIndex else index < status.dayIndex
  val isToday = index == status.dayIndex && status.canClaim
  val borderColor = when {
    isToday -> GameConfig.Primary
    isDone -> GameConfig.Success
    else -> GameConfig.CardBorder
  }
  val bg = if (isToday) GameConfig.Primary.copy(alpha = 0.16f) else GameConfig.BgBottom.copy(alpha = 0.55f)

  Column(
    modifier = modifier
      .clip(RoundedCornerShape(14.dp))
      .background(bg)
      .border(1.5.dp, borderColor, RoundedCornerShape(14.dp))
      .padding(vertical = 8.dp, horizontal = 4.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Text("Day ${index + 1}", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
    Text("+${GameConfig.DailyRewards[index]}", color = GameConfig.Primary, fontWeight = FontWeight.Black, fontSize = 15.sp)
    Text(
      text = when {
        isDone -> "Claimed"
        isToday -> "Today!"
        else -> "Coins"
      },
      color = GameConfig.TextMuted,
      fontWeight = FontWeight.Bold,
      fontSize = 10.sp,
    )
  }
}

@Composable
fun ConfirmModal(
  title: String,
  subtitle: String,
  confirmLabel: String,
  cancelLabel: String,
  titleColor: Color = Color.White,
  onCancel: () -> Unit,
  onConfirm: () -> Unit,
) {
  ModalScrim {
    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(title, color = titleColor, fontWeight = FontWeight.Black, fontSize = 23.sp)
      Spacer(modifier = Modifier.height(6.dp))
      Text(subtitle, color = GameConfig.TextMuted, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, textAlign = TextAlign.Center)
      Spacer(modifier = Modifier.height(18.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        TactileButton(
          onClick = onCancel,
          topColor = GameConfig.NeutralBtn,
          bottomEdgeColor = GameConfig.NeutralEdge,
          contentColor = Color.White,
          modifier = Modifier.weight(1f),
        ) {
          Text(cancelLabel, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
        }
        TactileButton(
          onClick = onConfirm,
          topColor = GameConfig.Danger,
          bottomEdgeColor = GameConfig.DangerEdge,
          contentColor = Color.White,
          modifier = Modifier.weight(1f),
        ) {
          Text(confirmLabel, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
        }
      }
    }
  }
}

// ============================================================================
// NATIVE AD BRIDGE TEST OVERLAYS (Ready to swap with AdMob SDK calls)
// ============================================================================
@Composable
fun NativeBannerAdBar(heightDp: Int) {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .height(heightDp.dp)
      .background(Color(0xFF474C61))
      .border(width = 1.dp, color = Color(0xFF636A84))
      .testTag("banner_ad_bar"),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = stringResource(R.string.ad_banner_label),
      color = Color(0xFFE6EAF5),
      fontWeight = FontWeight.ExtraBold,
      fontSize = 13.sp,
      letterSpacing = 0.6.sp,
    )
  }
}

@Composable
fun NativeInterstitialAdOverlay(onClose: () -> Unit) {
  var secondsLeft by remember { mutableIntStateOf(2) }
  LaunchedEffect(Unit) {
    while (secondsLeft > 0) {
      delay(1000)
      secondsLeft--
    }
  }

  Surface(
    modifier = Modifier
      .fillMaxSize()
      .testTag("interstitial_ad_overlay"),
    color = Color(0xF50A0C18),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(24.dp),
      verticalArrangement = Arrangement.Center,
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = stringResource(R.string.ad_interstitial_title),
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Black,
        color = Color.White,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(10.dp))
      Text(
        text = "Interstitial preview between levels",
        color = GameConfig.TextMuted,
        fontSize = 14.sp,
      )
      Spacer(modifier = Modifier.height(26.dp))
      Button(
        onClick = onClose,
        enabled = secondsLeft == 0,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = GameConfig.Primary,
          contentColor = GameConfig.PrimaryText,
        ),
        modifier = Modifier
          .widthIn(min = 180.dp)
          .height(52.dp)
          .testTag("interstitial_close_button"),
      ) {
        Text(
          text = if (secondsLeft > 0) stringResource(R.string.ad_skip_in, secondsLeft) else stringResource(R.string.ad_close),
          fontWeight = FontWeight.Black,
          fontSize = 16.sp,
        )
      }
    }
  }
}

@Composable
fun NativeRewardedAdOverlay(onComplete: (Boolean) -> Unit) {
  var secondsLeft by remember { mutableIntStateOf(3) }
  LaunchedEffect(Unit) {
    while (secondsLeft > 0) {
      delay(1000)
      secondsLeft--
    }
  }

  Surface(
    modifier = Modifier
      .fillMaxSize()
      .testTag("rewarded_ad_overlay"),
    color = Color(0xF50A0C18),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(24.dp),
      verticalArrangement = Arrangement.Center,
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = stringResource(R.string.ad_rewarded_title),
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Black,
        color = Color.White,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(10.dp))
      Text(
        text = "Watch until countdown ends to earn your reward",
        color = GameConfig.TextMuted,
        fontSize = 14.sp,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(26.dp))
      Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (secondsLeft > 0) {
          OutlinedButton(
            onClick = { onComplete(false) },
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.outlinedButtonColors(
              containerColor = GameConfig.CardBg,
              contentColor = Color.White,
            ),
            modifier = Modifier
              .height(52.dp)
              .testTag("rewarded_close_early_button"),
          ) {
            Text(stringResource(R.string.ad_close_early), fontWeight = FontWeight.Bold, fontSize = 13.sp)
          }
        }
        Button(
          onClick = { onComplete(true) },
          enabled = secondsLeft == 0,
          shape = RoundedCornerShape(16.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = GameConfig.Success,
            contentColor = GameConfig.BgBottom,
          ),
          modifier = Modifier
            .height(52.dp)
            .testTag("rewarded_claim_button"),
        ) {
          Text(
            text = if (secondsLeft > 0) stringResource(R.string.ad_reward_in, secondsLeft) else stringResource(R.string.ad_reward_ready),
            fontWeight = FontWeight.Black,
            fontSize = 15.sp,
          )
        }
      }
    }
  }
}
