package com.example

import androidx.compose.ui.graphics.Color

/**
 * Single centralized configuration for Nikalo Gaadi.
 * Adjust branding, colors, difficulty curve, economy, skins, daily rewards,
 * privacy policy URL, and default ad settings here.
 */
object GameConfig {
  const val GAME_NAME = "Nikalo Gaadi"
  const val VERSION = "1.0.0"
  const val PRIVACY_URL = "https://example.github.io/privacy.html"
  const val SAVE_KEY = "ng_save_v1"

  // Visual Design System Colors
  val BgTop = Color(0xFF1B1F3B)
  val BgBottom = Color(0xFF0E1127)
  val Asphalt = Color(0xFF3A3F55)
  val AsphaltRoad = Color(0xFF252A3F)
  val Curb = Color(0xFF545B7A)
  val Lane = Color(0xFFF4F4F8)
  val CardBg = Color(0xFF272C4F)
  val CardBorder = Color(0xFF3A4170)

  val Primary = Color(0xFFFFC928)
  val PrimaryEdge = Color(0xFFC79200)
  val PrimaryText = Color(0xFF1B1F3B)

  val Secondary = Color(0xFF3DA5FF)
  val SecondaryEdge = Color(0xFF1B75C7)

  val Success = Color(0xFF2ECC71)
  val SuccessEdge = Color(0xFF1D9951)

  val Danger = Color(0xFFFF4D5E)
  val DangerEdge = Color(0xFFC22737)

  val NeutralBtn = Color(0xFF353C68)
  val NeutralEdge = Color(0xFF212647)

  val TextMain = Color(0xFFFFFFFF)
  val TextMuted = Color(0xFFB4BCD8)

  val CarPalette = listOf(
    Color(0xFFFF5A5F),
    Color(0xFF3DA5FF),
    Color(0xFF2ECC71),
    Color(0xFFFFC928),
    Color(0xFFA66CFF),
    Color(0xFFFF8A3D),
  )

  // Economy & Boss Cadence
  const val BOSS_EVERY_N_LEVELS = 10
  const val BOSS_EXTRA_CARS = 2
  const val BOSS_COIN_MULTIPLIER = 2

  const val STARTING_COINS = 100
  const val BASE_WIN_COINS = 20
  const val COINS_PER_STAR = 5
  const val HINT_COST = 50
  const val TOW_COST = 100
  const val REFILL_HEARTS_COST = 80
  const val MAX_HEARTS = 3

  // Daily 7-Day Streak Coin Rewards
  val DailyRewards = listOf(30, 50, 75, 100, 140, 180, 300)

  data class DifficultyTier(
    val minLevel: Int,
    val maxLevel: Int,
    val gridSize: Int,
    val minCars: Int,
    val maxCars: Int,
    val minBlockedShare: Float,
    val maxBlockedShare: Float,
    val truckChance: Float,
    val obstacles: Int,
    val gates: Int,
  )

  val DifficultyTable = listOf(
    DifficultyTier(1, 3, 6, 4, 6, 0.0f, 0.25f, 0.15f, 0, 0),
    DifficultyTier(4, 10, 7, 8, 12, 0.30f, 0.42f, 0.22f, 0, 0),
    DifficultyTier(11, 25, 8, 14, 18, 0.40f, 0.52f, 0.26f, 3, 0),
    DifficultyTier(26, 60, 9, 18, 24, 0.50f, 0.60f, 0.28f, 4, 1),
    DifficultyTier(61, Int.MAX_VALUE, 10, 24, 30, 0.56f, 0.65f, 0.30f, 5, 1),
  )

  data class SkinSpec(
    val id: String,
    val name: String,
    val tagline: String,
    val price: Int,
  )

  val Skins = listOf(
    SkinSpec("classic", "Classic", "Clean glossy city fleet", 0),
    SkinSpec("taxi", "Taxi", "Checkered cab & roof beacon", 150),
    SkinSpec("autorickshaw", "Auto Rickshaw", "Three-wheel canopy cruiser", 300),
    SkinSpec("truckart", "Truck Art", "Festive folk motifs & bunting", 500),
    SkinSpec("neon", "Neon", "Cyber glow & laser trim", 750),
  )

  val DefaultAdConfig = BridgeAdConfig(
    adsEnabled = true,
    interstitialEvery = 3,
    interstitialMinGapSec = 90,
    firstInterstitialLevel = 3,
  )
}
