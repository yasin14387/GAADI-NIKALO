package com.example

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ============================================================================
// SPLASH SCREEN
// ============================================================================
@Composable
fun SplashScreen(onSkip: () -> Unit) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .clickable(onClick = onSkip)
      .padding(24.dp),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier = Modifier
        .size(112.dp)
        .clip(RoundedCornerShape(28.dp))
        .background(GameConfig.CardBg)
        .border(2.5.dp, GameConfig.CardBorder, RoundedCornerShape(28.dp)),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.size(72.dp)) {
        translate(size.width / 2f, size.height / 2f) {
          drawVehicleLocal(
            w = size.width * 0.50f,
            h = size.height * 0.78f,
            baseColor = GameConfig.Primary,
            isTruck = false,
            skinId = "classic",
            timeSec = 0f,
          )
        }
      }
    }
    Spacer(modifier = Modifier.height(18.dp))
    Text(
      text = GameConfig.GAME_NAME,
      color = GameConfig.Primary,
      fontSize = 34.sp,
      fontWeight = FontWeight.Black,
      letterSpacing = 0.8.sp,
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = "CLEAR THE PARKING JAM",
      color = GameConfig.TextMuted,
      fontSize = 13.sp,
      fontWeight = FontWeight.ExtraBold,
      letterSpacing = 1.4.sp,
    )
  }
}

// ============================================================================
// HOME SCREEN
// ============================================================================
@Composable
fun HomeScreen(
  uiState: AppUiState,
  onPlay: () -> Unit,
  onOpenMap: () -> Unit,
  onOpenSkins: () -> Unit,
  onOpenDaily: () -> Unit,
  onOpenSettings: () -> Unit,
) {
  val currentLvl = uiState.save.highestLevel
  val isBoss = currentLvl >= GameConfig.BOSS_EVERY_N_LEVELS && currentLvl % GameConfig.BOSS_EVERY_N_LEVELS == 0
  val skinName = GameConfig.Skins.firstOrNull { it.id == uiState.save.selectedSkin }?.name ?: "Classic"

  Column(
    modifier = Modifier
      .fillMaxSize()
      .widthIn(max = 540.dp)
      .padding(horizontal = 16.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.SpaceBetween,
  ) {
    // Top bar
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      CoinPill(coins = uiState.save.coins)
      TactileButton(
        onClick = onOpenSettings,
        topColor = GameConfig.NeutralBtn,
        bottomEdgeColor = GameConfig.NeutralEdge,
        contentColor = Color.White,
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier
          .size(48.dp)
          .testTag("home_settings_button"),
      ) {
        Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = Color.White)
      }
    }

    // Hero Showcase
    Column(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth(),
      verticalArrangement = Arrangement.Center,
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      GameCard(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 360.dp),
        contentPadding = PaddingValues(18.dp),
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          // Mini Top-Down Road Banner drawn in Canvas
          Canvas(
            modifier = Modifier
              .fillMaxWidth()
              .height(78.dp)
              .clip(RoundedCornerShape(14.dp)),
          ) {
            drawRoundRect(
              color = GameConfig.Asphalt,
              size = size,
              cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
            )
            drawLine(
              color = GameConfig.Lane.copy(alpha = 0.45f),
              start = Offset(12.dp.toPx(), size.height / 2f),
              end = Offset(size.width - 12.dp.toPx(), size.height / 2f),
              strokeWidth = 2.5.dp.toPx(),
              pathEffect = PathEffect.dashPathEffect(floatArrayOf(14.dp.toPx(), 10.dp.toPx())),
            )
            val colors = listOf(Color(0xFFFF5A5F), GameConfig.Primary, GameConfig.Secondary)
            val xs = listOf(size.width * 0.22f, size.width * 0.50f, size.width * 0.78f)
            for (i in 0..2) {
              translate(xs[i], size.height * 0.5f) {
                rotate(90f, Offset.Zero) {
                  drawVehicleLocal(
                    w = 28.dp.toPx(),
                    h = 54.dp.toPx(),
                    baseColor = colors[i],
                    isTruck = false,
                    skinId = uiState.save.selectedSkin,
                    timeSec = 0.6f,
                  )
                }
              }
            }
          }
          Spacer(modifier = Modifier.height(14.dp))
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = "NIKALO ",
              color = Color.White,
              fontSize = 30.sp,
              fontWeight = FontWeight.Black,
            )
            Text(
              text = "GAADI",
              color = GameConfig.Primary,
              fontSize = 30.sp,
              fontWeight = FontWeight.Black,
            )
          }
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "Tap vehicles in the right order to clear every lot!",
            color = GameConfig.TextMuted,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
          )
        }
      }
    }

    // Primary CTA & Feature Tiles
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      TactileButton(
        onClick = onPlay,
        modifier = Modifier
          .fillMaxWidth()
          .height(60.dp)
          .testTag("home_play_button"),
      ) {
        Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = GameConfig.PrimaryText, modifier = Modifier.size(26.dp))
        Text(
          text = "PLAY LEVEL $currentLvl",
          color = GameConfig.PrimaryText,
          fontWeight = FontWeight.Black,
          fontSize = 19.sp,
        )
        if (isBoss) {
          Spacer(modifier = Modifier.width(4.dp))
          BossPill()
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        HomeTileButton(
          icon = Icons.Filled.Map,
          iconTint = GameConfig.Secondary,
          title = "Levels",
          subtitle = "${uiState.save.totalStars} ★",
          showDot = false,
          onClick = onOpenMap,
          modifier = Modifier
            .weight(1f)
            .testTag("home_map_button"),
        )
        HomeTileButton(
          icon = Icons.Filled.DirectionsCar,
          iconTint = Color(0xFFA66CFF),
          title = "Skins",
          subtitle = skinName,
          showDot = false,
          onClick = onOpenSkins,
          modifier = Modifier
            .weight(1f)
            .testTag("home_skins_button"),
        )
        HomeTileButton(
          icon = Icons.Filled.CardGiftcard,
          iconTint = GameConfig.Primary,
          title = "Daily",
          subtitle = if (uiState.dailyStatus.canClaim) "Day ${uiState.dailyStatus.dayIndex + 1}" else "Claimed",
          showDot = uiState.dailyStatus.canClaim,
          onClick = onOpenDaily,
          modifier = Modifier
            .weight(1f)
            .testTag("home_daily_button"),
        )
      }
    }
  }
}

@Composable
private fun HomeTileButton(
  icon: ImageVector,
  iconTint: Color,
  title: String,
  subtitle: String,
  showDot: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(modifier = modifier) {
    TactileButton(
      onClick = onClick,
      topColor = GameConfig.CardBg,
      bottomEdgeColor = Color(0xFF171B36),
      contentColor = Color.White,
      cornerRadius = 18.dp,
      contentPadding = PaddingValues(vertical = 12.dp, horizontal = 6.dp),
      modifier = Modifier
        .fillMaxWidth()
        .height(86.dp),
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, contentDescription = title, tint = iconTint, modifier = Modifier.size(25.dp))
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = title, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
        Text(text = subtitle, color = GameConfig.TextMuted, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
      }
    }
    if (showDot) {
      Box(
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(8.dp)
          .size(11.dp)
          .clip(CircleShape)
          .background(GameConfig.Danger),
      )
    }
  }
}

// ============================================================================
// GAME SCREEN (100% Fit Without Scrolling)
// ============================================================================
@Composable
fun GameplayScreen(
  uiState: AppUiState,
  engine: ParkingBoardEngine,
  onBack: () -> Unit,
  onRestart: () -> Unit,
  onHint: () -> Unit,
  onTow: () -> Unit,
  onCancelTow: () -> Unit,
) {
  val adsOn = uiState.adConfig.adsEnabled

  Column(
    modifier = Modifier
      .fillMaxSize()
      .widthIn(max = 560.dp)
      .padding(horizontal = 12.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    // Top HUD
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      TactileButton(
        onClick = onBack,
        topColor = GameConfig.NeutralBtn,
        bottomEdgeColor = GameConfig.NeutralEdge,
        contentColor = Color.White,
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier
          .size(48.dp)
          .testTag("game_back_button"),
      ) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
      }

      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = "Level ${uiState.currentLevel}",
            color = Color.White,
            fontWeight = FontWeight.Black,
            fontSize = 17.sp,
          )
          if (uiState.isBossLevel) BossPill()
        }
        Spacer(modifier = Modifier.height(3.dp))
        HeartsRow(hearts = uiState.hearts)
      }

      CoinPill(coins = uiState.save.coins)
    }

    // Sub HUD Bar
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .background(GameConfig.CardBg.copy(alpha = 0.88f))
        .border(1.dp, GameConfig.CardBorder, RoundedCornerShape(14.dp))
        .padding(horizontal = 12.dp, vertical = 7.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(Icons.Filled.DirectionsCar, contentDescription = null, tint = GameConfig.Primary, modifier = Modifier.size(16.dp))
        Text(
          text = if (uiState.carsLeft == 1) "1 car left" else "${uiState.carsLeft} cars left",
          color = Color.White,
          fontWeight = FontWeight.ExtraBold,
          fontSize = 13.sp,
        )
      }
      val tag = when {
        uiState.hasGate -> " • Gate"
        uiState.hasObstacles -> " • Obstacles"
        else -> " Lot"
      }
      Text(
        text = "${uiState.gridSize}×${uiState.gridSize}$tag",
        color = GameConfig.TextMuted,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
      )
    }

    // Tow Mode Active Banner
    if (uiState.towModeActive) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(14.dp))
          .background(GameConfig.Secondary.copy(alpha = 0.22f))
          .border(1.5.dp, GameConfig.Secondary, RoundedCornerShape(14.dp))
          .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Tap any car to airlift it out!",
          color = Color.White,
          fontWeight = FontWeight.ExtraBold,
          fontSize = 13.sp,
        )
        TactileButton(
          onClick = onCancelTow,
          topColor = GameConfig.NeutralBtn,
          bottomEdgeColor = GameConfig.NeutralEdge,
          contentColor = Color.White,
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
          modifier = Modifier.height(40.dp),
        ) {
          Text("Cancel", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
      }
    }

    // Main High-DPI Canvas Board (fills remaining space cleanly without scrolling)
    ParkingGameBoard(
      engine = engine,
      skinId = uiState.save.selectedSkin,
      isPaused = uiState.isPaused || uiState.modal != ActiveModal.NONE || uiState.interstitialActive || uiState.rewardedActive,
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth(),
    )

    // Bottom Power-Up & Restart Dock
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      TactileButton(
        onClick = onRestart,
        topColor = GameConfig.NeutralBtn,
        bottomEdgeColor = GameConfig.NeutralEdge,
        contentColor = Color.White,
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier
          .size(54.dp)
          .testTag("game_restart_button"),
      ) {
        Icon(Icons.Filled.Refresh, contentDescription = "Restart Level", tint = Color.White)
      }

      TactileButton(
        onClick = onHint,
        topColor = GameConfig.Primary,
        bottomEdgeColor = GameConfig.PrimaryEdge,
        contentColor = GameConfig.PrimaryText,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        modifier = Modifier
          .weight(1f)
          .height(54.dp)
          .testTag("game_hint_button"),
      ) {
        Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = GameConfig.PrimaryText, modifier = Modifier.size(20.dp))
        Column {
          Text("Hint", color = GameConfig.PrimaryText, fontWeight = FontWeight.Black, fontSize = 13.sp)
          Text(
            text = if (adsOn) "${GameConfig.HINT_COST} / Free Ad" else "${GameConfig.HINT_COST} Coins",
            color = GameConfig.PrimaryText.copy(alpha = 0.85f),
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
          )
        }
      }

      TactileButton(
        onClick = onTow,
        topColor = GameConfig.Secondary,
        bottomEdgeColor = GameConfig.SecondaryEdge,
        contentColor = Color.White,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        modifier = Modifier
          .weight(1f)
          .height(54.dp)
          .testTag("game_tow_button"),
      ) {
        Icon(Icons.Filled.Build, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
        Column {
          Text("Tow Truck", color = Color.White, fontWeight = FontWeight.Black, fontSize = 13.sp)
          Text(
            text = if (adsOn) "${GameConfig.TOW_COST} / Free Ad" else "${GameConfig.TOW_COST} Coins",
            color = Color.White.copy(alpha = 0.9f),
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
          )
        }
      }
    }
  }
}

// ============================================================================
// LEVEL MAP SCREEN
// ============================================================================
@Composable
fun LevelMapScreen(
  uiState: AppUiState,
  onBack: () -> Unit,
  onPrevPage: () -> Unit,
  onNextPage: () -> Unit,
  onSelectLevel: (Int) -> Unit,
) {
  val startLvl = uiState.mapPage * 50 + 1
  val endLvl = startLvl + 49

  Column(
    modifier = Modifier
      .fillMaxSize()
      .widthIn(max = 560.dp)
      .padding(horizontal = 14.dp, vertical = 10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      TactileButton(
        onClick = onBack,
        topColor = GameConfig.NeutralBtn,
        bottomEdgeColor = GameConfig.NeutralEdge,
        contentColor = Color.White,
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier
          .size(48.dp)
          .testTag("map_back_button"),
      ) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
      }
      Text("Level Map", color = Color.White, fontWeight = FontWeight.Black, fontSize = 20.sp)
      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(999.dp))
          .background(GameConfig.CardBg)
          .border(1.5.dp, GameConfig.CardBorder, RoundedCornerShape(999.dp))
          .padding(horizontal = 12.dp, vertical = 7.dp),
      ) {
        Text("${uiState.save.totalStars} ★", color = GameConfig.Primary, fontWeight = FontWeight.Black, fontSize = 14.sp)
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      TactileButton(
        onClick = onPrevPage,
        enabled = uiState.mapPage > 0,
        topColor = GameConfig.NeutralBtn,
        bottomEdgeColor = GameConfig.NeutralEdge,
        contentColor = Color.White,
        modifier = Modifier.height(44.dp),
      ) {
        Text("Prev", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
      }
      Text(
        text = "Levels $startLvl – $endLvl",
        color = GameConfig.TextMuted,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 14.sp,
      )
      TactileButton(
        onClick = onNextPage,
        topColor = GameConfig.NeutralBtn,
        bottomEdgeColor = GameConfig.NeutralEdge,
        contentColor = Color.White,
        modifier = Modifier.height(44.dp),
      ) {
        Text("Next", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    LazyVerticalGrid(
      columns = GridCells.Fixed(5),
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(8.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      contentPadding = PaddingValues(bottom = 12.dp),
    ) {
      items(50) { offset ->
        val lvl = startLvl + offset
        val unlocked = lvl <= uiState.save.highestLevel
        val isCurrent = lvl == uiState.save.highestLevel
        val isBoss = lvl >= GameConfig.BOSS_EVERY_N_LEVELS && lvl % GameConfig.BOSS_EVERY_N_LEVELS == 0
        val stars = uiState.save.stars[lvl] ?: 0

        Box(modifier = Modifier.aspectRatio(0.95f)) {
          TactileButton(
            onClick = { onSelectLevel(lvl) },
            enabled = unlocked,
            topColor = when {
              isCurrent -> GameConfig.Primary
              unlocked -> GameConfig.CardBg
              else -> GameConfig.CardBg.copy(alpha = 0.45f)
            },
            bottomEdgeColor = when {
              isCurrent -> GameConfig.PrimaryEdge
              isBoss && unlocked -> Color(0xFFFF8A3D)
              else -> Color(0xFF171B36)
            },
            contentColor = if (isCurrent) GameConfig.PrimaryText else Color.White,
            cornerRadius = 15.dp,
            contentPadding = PaddingValues(4.dp),
            modifier = Modifier.fillMaxSize(),
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              if (!unlocked) {
                Icon(Icons.Filled.Lock, contentDescription = "Locked", tint = GameConfig.TextMuted, modifier = Modifier.size(16.dp))
                Text(lvl.toString(), color = GameConfig.TextMuted, fontWeight = FontWeight.Bold, fontSize = 11.sp)
              } else {
                Text(
                  text = lvl.toString(),
                  color = if (isCurrent) GameConfig.PrimaryText else Color.White,
                  fontWeight = FontWeight.Black,
                  fontSize = 16.sp,
                )
                Spacer(modifier = Modifier.height(2.dp))
                StarsRow(stars = stars, iconSize = 11.dp, spacing = 1.dp)
              }
            }
          }

          if (isBoss) {
            Box(
              modifier = Modifier
                .align(Alignment.TopEnd)
                .size(18.dp)
                .clip(CircleShape)
                .background(GameConfig.Danger),
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Filled.EmojiEvents, contentDescription = "Boss Lot", tint = GameConfig.Primary, modifier = Modifier.size(12.dp))
            }
          }
        }
      }
    }
  }
}

// ============================================================================
// SKINS SHOP SCREEN
// ============================================================================
@Composable
fun SkinsScreen(
  uiState: AppUiState,
  onBack: () -> Unit,
  onSkinAction: (GameConfig.SkinSpec) -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .widthIn(max = 560.dp)
      .padding(horizontal = 14.dp, vertical = 10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      TactileButton(
        onClick = onBack,
        topColor = GameConfig.NeutralBtn,
        bottomEdgeColor = GameConfig.NeutralEdge,
        contentColor = Color.White,
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier
          .size(48.dp)
          .testTag("skins_back_button"),
      ) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
      }
      Text("Car Skins", color = Color.White, fontWeight = FontWeight.Black, fontSize = 20.sp)
      CoinPill(coins = uiState.save.coins)
    }

    Spacer(modifier = Modifier.height(12.dp))

    LazyColumn(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(10.dp),
      contentPadding = PaddingValues(bottom = 12.dp),
    ) {
      items(GameConfig.Skins) { skin ->
        val owned = skin.id in uiState.save.ownedSkins
        val equipped = uiState.save.selectedSkin == skin.id

        GameCard(
          modifier = Modifier.fillMaxWidth(),
          borderColor = if (equipped) GameConfig.Primary else GameConfig.CardBorder,
          contentPadding = PaddingValues(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            SkinPreviewCanvas(skinId = skin.id)
            Column(modifier = Modifier.weight(1f)) {
              Text(skin.name, color = Color.White, fontWeight = FontWeight.Black, fontSize = 16.sp)
              Text(skin.tagline, color = GameConfig.TextMuted, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            }
            TactileButton(
              onClick = { onSkinAction(skin) },
              enabled = !equipped,
              topColor = when {
                equipped -> GameConfig.Success
                owned -> GameConfig.Secondary
                else -> GameConfig.Primary
              },
              bottomEdgeColor = when {
                equipped -> GameConfig.SuccessEdge
                owned -> GameConfig.SecondaryEdge
                else -> GameConfig.PrimaryEdge
              },
              contentColor = if (!owned) GameConfig.PrimaryText else Color.White,
              contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            ) {
              Text(
                text = when {
                  equipped -> "Equipped"
                  owned -> "Equip"
                  else -> "${skin.price} C"
                },
                color = if (!owned || equipped) GameConfig.PrimaryText else Color.White,
                fontWeight = FontWeight.Black,
                fontSize = 13.sp,
              )
            }
          }
        }
      }
    }
  }
}

// ============================================================================
// SETTINGS SCREEN
// ============================================================================
@Composable
fun SettingsScreen(
  uiState: AppUiState,
  onBack: () -> Unit,
  onToggleSound: () -> Unit,
  onToggleMusic: () -> Unit,
  onToggleVibration: () -> Unit,
  onPrivacyPolicy: () -> Unit,
  onRequestReset: () -> Unit,
) {
  val settings = uiState.save.settings

  Column(
    modifier = Modifier
      .fillMaxSize()
      .widthIn(max = 560.dp)
      .padding(horizontal = 14.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      TactileButton(
        onClick = onBack,
        topColor = GameConfig.NeutralBtn,
        bottomEdgeColor = GameConfig.NeutralEdge,
        contentColor = Color.White,
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier
          .size(48.dp)
          .testTag("settings_back_button"),
      ) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
      }
      Text("Settings", color = Color.White, fontWeight = FontWeight.Black, fontSize = 20.sp)
      Spacer(modifier = Modifier.width(48.dp))
    }

    SettingToggleRow(
      icon = Icons.Filled.VolumeUp,
      iconTint = GameConfig.Primary,
      title = "Sound Effects",
      subtitle = "Engine, horn, and win audio",
      checked = settings.sound,
      onToggle = onToggleSound,
      tag = "toggle_sound",
    )

    SettingToggleRow(
      icon = Icons.Filled.MusicNote,
      iconTint = GameConfig.Secondary,
      title = "Background Music",
      subtitle = "Soft relaxing beat loop",
      checked = settings.music,
      onToggle = onToggleMusic,
      tag = "toggle_music",
    )

    SettingToggleRow(
      icon = Icons.Filled.Vibration,
      iconTint = GameConfig.Success,
      title = "Vibration",
      subtitle = "Haptic feedback on actions",
      checked = settings.vibration,
      onToggle = onToggleVibration,
      tag = "toggle_vibration",
    )

    Spacer(modifier = Modifier.height(6.dp))

    TactileButton(
      onClick = onPrivacyPolicy,
      topColor = GameConfig.NeutralBtn,
      bottomEdgeColor = GameConfig.NeutralEdge,
      contentColor = Color.White,
      modifier = Modifier
        .fillMaxWidth()
        .height(52.dp)
        .testTag("privacy_policy_button"),
    ) {
      Text("Privacy Policy", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
    }

    TactileButton(
      onClick = onRequestReset,
      topColor = GameConfig.Danger,
      bottomEdgeColor = GameConfig.DangerEdge,
      contentColor = Color.White,
      modifier = Modifier
        .fillMaxWidth()
        .height(52.dp)
        .testTag("reset_progress_button"),
    ) {
      Text("Reset All Progress", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
    }
  }
}

@Composable
private fun SettingToggleRow(
  icon: ImageVector,
  iconTint: Color,
  title: String,
  subtitle: String,
  checked: Boolean,
  onToggle: () -> Unit,
  tag: String,
) {
  GameCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.weight(1f),
      ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(24.dp))
        Column {
          Text(title, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
          Text(subtitle, color = GameConfig.TextMuted, fontWeight = FontWeight.Medium, fontSize = 12.sp)
        }
      }
      GameSwitch(checked = checked, onToggle = onToggle, modifier = Modifier.testTag(tag))
    }
  }
}
