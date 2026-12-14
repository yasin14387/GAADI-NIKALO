/* ============================================================================
 * Nikalo Gaadi — Central Configuration File (config.js)
 * Edit values in this single file to tune branding, colors, difficulty,
 * economy, skins, daily rewards, and default ad settings.
 * ============================================================================ */

window.NG_CONFIG = Object.freeze({
  GAME_NAME: 'Nikalo Gaadi',
  VERSION: '1.0.0',
  PRIVACY_URL: 'https://example.github.io/privacy.html',
  SAVE_KEY: 'ng_save_v1',

  COLORS: Object.freeze({
    bgTop: '#1B1F3B',
    bgBottom: '#0E1127',
    asphalt: '#3A3F55',
    asphaltDark: '#2E3347',
    curb: '#545B7A',
    lane: '#F4F4F8',
    card: '#272C4F',
    cardBorder: '#383F6B',
    primary: '#FFC928',
    primaryEdge: '#C99600',
    primaryText: '#1B1F3B',
    secondary: '#3DA5FF',
    secondaryEdge: '#1B78CC',
    success: '#2ECC71',
    successEdge: '#1E9B52',
    danger: '#FF4D5E',
    dangerEdge: '#C42838',
    textMain: '#FFFFFF',
    textMuted: '#B4BCD8',
    carPalette: Object.freeze([
      '#FF5A5F',
      '#3DA5FF',
      '#2ECC71',
      '#FFC928',
      '#A66CFF',
      '#FF8A3D'
    ])
  }),

  DIFFICULTY_TABLE: Object.freeze([
    {
      minLevel: 1,
      maxLevel: 3,
      gridSize: 6,
      minCars: 4,
      maxCars: 6,
      minBlockedShare: 0.0,
      maxBlockedShare: 0.25,
      truckChance: 0.15,
      obstacles: 0,
      gates: 0
    },
    {
      minLevel: 4,
      maxLevel: 10,
      gridSize: 7,
      minCars: 8,
      maxCars: 12,
      minBlockedShare: 0.30,
      maxBlockedShare: 0.42,
      truckChance: 0.22,
      obstacles: 0,
      gates: 0
    },
    {
      minLevel: 11,
      maxLevel: 25,
      gridSize: 8,
      minCars: 14,
      maxCars: 18,
      minBlockedShare: 0.40,
      maxBlockedShare: 0.52,
      truckChance: 0.26,
      obstacles: 3,
      gates: 0
    },
    {
      minLevel: 26,
      maxLevel: 60,
      gridSize: 9,
      minCars: 18,
      maxCars: 24,
      minBlockedShare: 0.50,
      maxBlockedShare: 0.60,
      truckChance: 0.28,
      obstacles: 4,
      gates: 1
    },
    {
      minLevel: 61,
      maxLevel: Infinity,
      gridSize: 10,
      minCars: 24,
      maxCars: 30,
      minBlockedShare: 0.56,
      maxBlockedShare: 0.65,
      truckChance: 0.30,
      obstacles: 5,
      gates: 1
    }
  ]),

  BOSS_EVERY_N_LEVELS: 10,
  BOSS_EXTRA_CARS: 2,
  BOSS_COIN_MULTIPLIER: 2,

  ECONOMY: Object.freeze({
    startingCoins: 100,
    baseWinCoins: 20,
    coinsPerStar: 5,
    hintCost: 50,
    towCost: 100,
    refillHeartsCost: 80,
    maxHearts: 3
  }),

  SKINS: Object.freeze([
    {
      id: 'classic',
      name: 'Classic',
      tagline: 'Clean glossy city fleet',
      price: 0
    },
    {
      id: 'taxi',
      name: 'Taxi',
      tagline: 'Checkered cab & roof beacon',
      price: 150
    },
    {
      id: 'autorickshaw',
      name: 'Auto Rickshaw',
      tagline: 'Three-wheel canopy cruiser',
      price: 300
    },
    {
      id: 'truckart',
      name: 'Truck Art',
      tagline: 'Festive folk motifs & bunting',
      price: 500
    },
    {
      id: 'neon',
      name: 'Neon',
      tagline: 'Cyber glow & laser trim',
      price: 750
    }
  ]),

  DAILY_REWARDS: Object.freeze([30, 50, 75, 100, 140, 180, 300]),

  AD_DEFAULTS: Object.freeze({
    adsEnabled: true,
    interstitialEvery: 3,
    interstitialMinGapSec: 90,
    firstInterstitialLevel: 3
  })
});
