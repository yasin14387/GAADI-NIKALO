# Nikalo Gaadi

**Nikalo Gaadi** is a 100% offline, top-down parking jam escape puzzle game built with HTML5 Canvas 2D, SVG, plain CSS, and the Web Audio API, wrapped inside a Jetpack Compose Android host with an AdMob-ready `window.GameBridge` contract.

## Features
- **Unlimited Guaranteed-Solvable Levels:** Deterministic seeded generator with reverse-placement construction and an independent forward solver verifier (Levels 1–100+ verified solvable).
- **Gradual Progression:** Scales from 6×6 (with an animated Level 1 finger tutorial) up to 10×10 lots, introducing cones & hazard walls (Level 11+), animated pedestrian gates that open after N cars exit (Level 26+), and 2x coin **Boss Lots** every 10th level.
- **5 Custom Vehicle Skins:** Classic, Taxi, Auto Rickshaw, Truck Art, and Neon — all drawn in Canvas 2D with zero image files.
- **Tactile Gameplay & Power-Ups:** Tap or swipe along roof arrows, exhaust puffs, bump/honk animations, confetti, Hint highlighter, Tow Truck airlift, 7-day Daily Reward streak, Web Audio SFX + optional music loop, and haptics.
- **100% Offline:** No external CDNs, remote fonts, remote images, network calls, or API keys. All progress is saved safely under `localStorage["ng_save_v1"]`.

## Where `window.GameBridge` Is Used
- **Android Host (`app/src/main/java/com/example/GameBridge.kt` & `MainActivity.kt`):** Injects `window.GameBridge` before page scripts run, forwards `showBanner()`, `hideBanner()`, `showInterstitial()`, `showRewarded()`, `exitApp()`, and `config` to native Compose ad containers (ready to swap in Google Mobile Ads SDK calls), dispatches `gamebridge:banner`, `gamebridge:back`, `gamebridge:pause`, and `gamebridge:resume`, and enforces offline-only asset loading via `shouldInterceptRequest`.
- **Game Side (`app/src/main/assets/www/bridge.js` & `app.js`):** All ad calls, banner spacing (`--ad-h`), interstitial cadence (`firstInterstitialLevel`, `interstitialEvery`, `interstitialMinGapSec`), rewarded actions (Hint, Tow Truck, Refill Hearts, 2x Win Coins, 2x Daily Reward), and Android back/pause events flow exclusively through `window.GameBridge`. Includes a built-in browser mock bridge (`createMockBridge()`) when opened outside Android.

## Changing Settings (`config.js`)
Open `app/src/main/assets/www/config.js` to adjust all key game settings in one place:
- `GAME_NAME` & `PRIVACY_URL`
- `COLORS` (background gradient, asphalt, cards, buttons, car palette)
- `DIFFICULTY_TABLE` (grid sizes, car counts, blocked share, obstacles, gates, Boss Lot cadence)
- `ECONOMY` (win coins, star bonus, Hint / Tow Truck / Heart Refill costs)
- `SKINS` & `DAILY_REWARDS`
- `AD_DEFAULTS` (`adsEnabled`, `interstitialEvery`, `interstitialMinGapSec`, `firstInterstitialLevel`)
