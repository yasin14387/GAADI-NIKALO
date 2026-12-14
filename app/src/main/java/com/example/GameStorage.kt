package com.example

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class GameSettings(
  val sound: Boolean = true,
  val music: Boolean = false,
  val vibration: Boolean = true,
)

data class DailyStreakState(
  val streak: Int = 0,
  val lastClaimDate: String = "",
)

data class DailyStatus(
  val canClaim: Boolean,
  val claimedToday: Boolean,
  val dayIndex: Int,
  val amount: Int,
)

data class SaveData(
  val highestLevel: Int = 1,
  val stars: Map<Int, Int> = emptyMap(),
  val coins: Int = GameConfig.STARTING_COINS,
  val selectedSkin: String = "classic",
  val ownedSkins: List<String> = listOf("classic"),
  val settings: GameSettings = GameSettings(),
  val daily: DailyStreakState = DailyStreakState(),
  val levelsCleared: Int = 0,
) {
  val totalStars: Int get() = stars.values.sum()
}

/**
 * Fault-tolerant single-key ("ng_save_v1") local persistence & haptics manager.
 */
class GameStorage(private val context: Context) {
  private val prefs = context.getSharedPreferences("nikalo_gaadi_prefs", Context.MODE_PRIVATE)
  private val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

  fun load(): SaveData {
    val raw = prefs.getString(GameConfig.SAVE_KEY, null) ?: return SaveData()
    return try {
      val root = JSONObject(raw)
      val highestLevel = root.optInt("highestLevel", 1).coerceAtLeast(1)
      val coins = root.optInt("coins", GameConfig.STARTING_COINS).coerceAtLeast(0)

      val starsMap = mutableMapOf<Int, Int>()
      val starsObj = root.optJSONObject("stars")
      if (starsObj != null) {
        val keys = starsObj.keys()
        while (keys.hasNext()) {
          val k = keys.next()
          val lvl = k.toIntOrNull()
          val v = starsObj.optInt(k, 0)
          if (lvl != null && lvl >= 1 && v in 1..3) {
            starsMap[lvl] = v
          }
        }
      }

      val validSkins = GameConfig.Skins.map { it.id }.toSet()
      val ownedList = mutableListOf("classic")
      val ownedArr = root.optJSONArray("ownedSkins")
      if (ownedArr != null) {
        for (i in 0 until ownedArr.length()) {
          val id = ownedArr.optString(i, "")
          if (id in validSkins && id !in ownedList) {
            ownedList.add(id)
          }
        }
      }

      val rawSelected = root.optString("selectedSkin", "classic")
      val selectedSkin = if (rawSelected in ownedList) rawSelected else "classic"

      val settingsObj = root.optJSONObject("settings")
      val settings = GameSettings(
        sound = settingsObj?.optBoolean("sound", true) ?: true,
        music = settingsObj?.optBoolean("music", false) ?: false,
        vibration = settingsObj?.optBoolean("vibration", true) ?: true,
      )

      val dailyObj = root.optJSONObject("daily")
      val daily = DailyStreakState(
        streak = (dailyObj?.optInt("streak", 0) ?: 0).coerceAtLeast(0) % 7,
        lastClaimDate = dailyObj?.optString("lastClaimDate", "") ?: "",
      )

      val levelsCleared = root.optInt("levelsCleared", 0).coerceAtLeast(0)

      SaveData(
        highestLevel = highestLevel,
        stars = starsMap,
        coins = coins,
        selectedSkin = selectedSkin,
        ownedSkins = ownedList,
        settings = settings,
        daily = daily,
        levelsCleared = levelsCleared,
      )
    } catch (_err: Exception) {
      SaveData()
    }
  }

  fun save(data: SaveData) {
    try {
      val root = JSONObject().apply {
        put("v", 1)
        put("highestLevel", data.highestLevel)
        put("coins", data.coins)
        put("selectedSkin", data.selectedSkin)
        put("ownedSkins", JSONArray(data.ownedSkins))
        put("levelsCleared", data.levelsCleared)
        put(
          "stars",
          JSONObject().apply {
            data.stars.forEach { (k, v) -> put(k.toString(), v) }
          },
        )
        put(
          "settings",
          JSONObject().apply {
            put("sound", data.settings.sound)
            put("music", data.settings.music)
            put("vibration", data.settings.vibration)
          },
        )
        put(
          "daily",
          JSONObject().apply {
            put("streak", data.daily.streak)
            put("lastClaimDate", data.daily.lastClaimDate)
          },
        )
      }
      prefs.edit().putString(GameConfig.SAVE_KEY, root.toString()).apply()
    } catch (_err: Exception) {
      // Fail safely without crashing gameplay
    }
  }

  fun todayKey(): String = dateFmt.format(Calendar.getInstance().time)

  private fun yesterdayKey(): String {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, -1)
    return dateFmt.format(cal.time)
  }

  fun getDailyStatus(data: SaveData): DailyStatus {
    val today = todayKey()
    val yesterday = yesterdayKey()
    val last = data.daily.lastClaimDate
    val claimedToday = last == today

    val dayIndex = when {
      claimedToday -> (data.daily.streak + 6) % 7
      last == yesterday -> data.daily.streak % 7
      else -> 0
    }
    return DailyStatus(
      canClaim = !claimedToday,
      claimedToday = claimedToday,
      dayIndex = dayIndex,
      amount = GameConfig.DailyRewards[dayIndex],
    )
  }

  fun vibrate(enabled: Boolean, durationMs: Int = 16) {
    if (!enabled) return
    val clamped = durationMs.coerceIn(10, 35).toLong()
    try {
      val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        mgr?.defaultVibrator
      } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
      }
      if (vibrator != null && vibrator.hasVibrator()) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          vibrator.vibrate(
            VibrationEffect.createOneShot(clamped, VibrationEffect.DEFAULT_AMPLITUDE)
          )
        } else {
          @Suppress("DEPRECATION")
          vibrator.vibrate(clamped)
        }
      }
    } catch (_err: Exception) {
      // Haptics unavailable on device
    }
  }
}
