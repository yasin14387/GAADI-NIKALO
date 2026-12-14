package com.example

import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

enum class Direction(val id: Int, val dr: Int, val dc: Int) {
  UP(0, -1, 0),
  RIGHT(1, 0, 1),
  DOWN(2, 1, 0),
  LEFT(3, 0, -1);

  val isVertical: Boolean get() = this == UP || this == DOWN

  fun toRadians(): Float = when (this) {
    UP -> 0f
    RIGHT -> (Math.PI * 0.5).toFloat()
    DOWN -> Math.PI.toFloat()
    LEFT -> (-Math.PI * 0.5).toFloat()
  }
}

enum class ObstacleType { CONE, WALL }

enum class GateSide { TOP, RIGHT, BOTTOM, LEFT }

data class GridCell(val r: Int, val c: Int)

data class CarSpec(
  val id: Int,
  val r: Int,
  val c: Int,
  val len: Int,
  val dir: Direction,
  val color: Color,
  val isTruck: Boolean,
)

data class ObstacleSpec(
  val id: String,
  val r: Int,
  val c: Int,
  val type: ObstacleType,
)

data class GateSpec(
  val id: String,
  val side: GateSide,
  val start: Int,
  val span: Int,
  val openAfter: Int,
)

data class LevelSpec(
  val level: Int,
  val gridSize: Int,
  val isBoss: Boolean,
  val isTutorial: Boolean,
  val tutorialCarId: Int?,
  val cars: List<CarSpec>,
  val obstacles: List<ObstacleSpec>,
  val gates: List<GateSpec>,
)

/**
 * Deterministic seeded puzzle generator using reverse-placement construction
 * paired with an independent forward solver so every level (1..infinity) is
 * guaranteed solvable.
 */
object LevelGenerator {

  private class Mulberry32(seed: Int) {
    private var state: Int = seed

    fun nextFloat(): Float {
      state += 0x6D2B79F5
      var t = state
      t = (t xor (t ushr 15)) * (t or 1)
      t = t xor (t + ((t xor (t ushr 7)) * (t or 61)))
      val unsigned = (t xor (t ushr 14)).toUInt().toDouble()
      return (unsigned / 4294967296.0).toFloat()
    }

    fun nextInt(bound: Int): Int = if (bound <= 1) 0 else floor(nextFloat() * bound).toInt().coerceIn(0, bound - 1)
  }

  private data class LevelParams(
    val level: Int,
    val gridSize: Int,
    val targetCars: Int,
    val blockedShare: Float,
    val truckChance: Float,
    val obstacles: Int,
    val gates: Int,
    val isBoss: Boolean,
  )

  private data class Candidate(val r: Int, val c: Int, val len: Int, val dir: Direction)

  private data class ScoredCandidate(
    val cand: Candidate,
    val score: Float,
    val hitIds: Set<Int>,
    val ray: List<GridCell>,
  )

  fun getCarCells(car: CarSpec): List<GridCell> =
    List(car.len) { i ->
      if (car.dir.isVertical) GridCell(car.r + i, car.c) else GridCell(car.r, car.c + i)
    }

  fun getForwardRay(r0: Int, c0: Int, len: Int, dir: Direction, gridSize: Int): List<GridCell> {
    val ray = mutableListOf<GridCell>()
    var r = if (dir == Direction.DOWN) r0 + len - 1 else r0
    var c = if (dir == Direction.RIGHT) c0 + len - 1 else c0
    r += dir.dr
    c += dir.dc
    while (r in 0 until gridSize && c in 0 until gridSize) {
      ray.add(GridCell(r, c))
      r += dir.dr
      c += dir.dc
    }
    return ray
  }

  fun getExitSlot(car: CarSpec): Pair<GateSide, Int> = when (car.dir) {
    Direction.UP -> GateSide.TOP to car.c
    Direction.DOWN -> GateSide.BOTTOM to car.c
    Direction.LEFT -> GateSide.LEFT to car.r
    Direction.RIGHT -> GateSide.RIGHT to car.r
  }

  fun isBlockedByGate(car: CarSpec, gate: GateSpec, exitedCount: Int): Boolean {
    if (exitedCount >= gate.openAfter) return false
    val (side, idx) = getExitSlot(car)
    return side == gate.side && idx >= gate.start && idx < gate.start + gate.span
  }

  fun verifySolvable(spec: LevelSpec): Boolean {
    val remaining = spec.cars.toMutableList()
    val obsSet = spec.obstacles.map { it.r * spec.gridSize + it.c }.toSet()
    var exited = 0
    var progress = true

    while (progress && remaining.isNotEmpty()) {
      progress = false
      val occ = HashSet<Int>(remaining.size * 3)
      for (car in remaining) {
        for (cell in getCarCells(car)) {
          occ.add(cell.r * spec.gridSize + cell.c)
        }
      }

      for (i in remaining.indices.reversed()) {
        val car = remaining[i]
        if (spec.gates.any { isBlockedByGate(car, it, exited) }) continue
        val ray = getForwardRay(car.r, car.c, car.len, car.dir, spec.gridSize)
        val clear = ray.all { cell ->
          val key = cell.r * spec.gridSize + cell.c
          key !in obsSet && key !in occ
        }
        if (clear) {
          remaining.removeAt(i)
          exited++
          progress = true
          break
        }
      }
    }
    return remaining.isEmpty() && spec.cars.isNotEmpty()
  }

  fun generateLevel(levelNumber: Int): LevelSpec {
    val lvl = levelNumber.coerceAtLeast(1)
    if (lvl == 1) return buildLevel1Tutorial()

    val params = getDifficultyParams(lvl)
    val minAcceptableCars = maxOf(4, (params.targetCars * 0.72f).toInt())
    var bestFallback: LevelSpec? = null

    for (attempt in 0 until 25) {
      val seed = lvl * -1640531527 + attempt * 1013904223
      val candidate = generateAttempt(params, seed)
      if (verifySolvable(candidate)) {
        if (bestFallback == null || candidate.cars.size > bestFallback.cars.size) {
          bestFallback = candidate
        }
        if (candidate.cars.size >= minAcceptableCars) {
          return candidate
        }
      }
    }
    return bestFallback ?: buildLevel1Tutorial()
  }

  private fun getDifficultyParams(level: Int): LevelParams {
    val tier = GameConfig.DifficultyTable.firstOrNull { level in it.minLevel..it.maxLevel }
      ?: GameConfig.DifficultyTable.last()
    val span = if (tier.maxLevel == Int.MAX_VALUE) 40f else maxOf(1, tier.maxLevel - tier.minLevel).toFloat()
    val t = ((level - tier.minLevel) / span).coerceIn(0f, 1f)
    val isBoss = level >= GameConfig.BOSS_EVERY_N_LEVELS && level % GameConfig.BOSS_EVERY_N_LEVELS == 0

    val baseCars = (tier.minCars + (tier.maxCars - tier.minCars) * t).roundToInt()
    val targetCars = baseCars + if (isBoss) GameConfig.BOSS_EXTRA_CARS else 0
    val blockedShare = (tier.minBlockedShare + (tier.maxBlockedShare - tier.minBlockedShare) * t +
      if (isBoss) 0.05f else 0f).coerceAtMost(0.68f)

    return LevelParams(
      level = level,
      gridSize = tier.gridSize,
      targetCars = targetCars,
      blockedShare = blockedShare,
      truckChance = tier.truckChance,
      obstacles = tier.obstacles + if (isBoss && tier.obstacles > 0) 1 else 0,
      gates = tier.gates,
      isBoss = isBoss,
    )
  }

  private fun buildLevel1Tutorial(): LevelSpec {
    val p = GameConfig.CarPalette
    val cars = listOf(
      CarSpec(1, 2, 1, 2, Direction.RIGHT, p[0], false),
      CarSpec(2, 1, 3, 2, Direction.UP, p[3], false), // Clear tutorial target
      CarSpec(3, 4, 2, 2, Direction.LEFT, p[1], false),
      CarSpec(4, 3, 4, 2, Direction.DOWN, p[2], false),
    )
    return LevelSpec(
      level = 1,
      gridSize = 6,
      isBoss = false,
      isTutorial = true,
      tutorialCarId = 2,
      cars = cars,
      obstacles = emptyList(),
      gates = emptyList(),
    )
  }

  private fun generateAttempt(params: LevelParams, seed: Int): LevelSpec {
    val rng = Mulberry32(seed)
    val n = params.gridSize
    val palette = GameConfig.CarPalette

    // 1. Place static interior obstacles (cones & walls) for level 11+
    val obstacles = mutableListOf<ObstacleSpec>()
    val obsGrid = BooleanArray(n * n)
    if (params.obstacles > 0) {
      val pts = mutableListOf<GridCell>()
      for (r in 1 until n - 1) {
        for (c in 1 until n - 1) pts.add(GridCell(r, c))
      }
      for (i in pts.lastIndex downTo 1) {
        val j = rng.nextInt(i + 1)
        val tmp = pts[i]
        pts[i] = pts[j]
        pts[j] = tmp
      }
      val usedRows = HashSet<Int>()
      val usedCols = HashSet<Int>()
      for (pt in pts) {
        if (obstacles.size >= params.obstacles) break
        if (pt.r in usedRows || pt.c in usedCols) continue
        if (obstacles.any { abs(it.r - pt.r) + abs(it.c - pt.c) <= 1 }) continue
        val type = if (obstacles.size % 2 == 0) ObstacleType.CONE else ObstacleType.WALL
        obstacles.add(ObstacleSpec("obs_${obstacles.size}", pt.r, pt.c, type))
        obsGrid[pt.r * n + pt.c] = true
        usedRows.add(pt.r)
        usedCols.add(pt.c)
      }
    }

    // 2. Reverse-placement of vehicles
    val cars = mutableListOf<CarSpec>()
    val occGrid = BooleanArray(n * n)
    val rayCoverage = Array(n * n) { mutableListOf<Int>() }
    val blockedSet = HashSet<Int>()

    val allPlacements = mutableListOf<Candidate>()
    for (len in 2..3) {
      for (dir in Direction.entries) {
        val maxR = if (dir.isVertical) n - len else n - 1
        val maxC = if (dir.isVertical) n - 1 else n - len
        for (r in 0..maxR) {
          for (c in 0..maxC) {
            allPlacements.add(Candidate(r, c, len, dir))
          }
        }
      }
    }

    var nextId = 1
    var colorCursor = rng.nextInt(palette.size)

    for (step in 0 until params.targetCars) {
      val wantTruck = n >= 7 && rng.nextFloat() < params.truckChance
      val curBlockedRatio = if (cars.isNotEmpty()) blockedSet.size.toFloat() / cars.size else 0f
      val needMoreBlocked = curBlockedRatio < params.blockedShare

      var bestScore = Float.NEGATIVE_INFINITY
      val topCandidates = mutableListOf<ScoredCandidate>()

      for (cand in allPlacements) {
        var bodyClear = true
        for (k in 0 until cand.len) {
          val rr = if (cand.dir.isVertical) cand.r + k else cand.r
          val cc = if (cand.dir.isVertical) cand.c else cand.c + k
          val idx = rr * n + cc
          if (occGrid[idx] || obsGrid[idx]) {
            bodyClear = false
            break
          }
        }
        if (!bodyClear) continue

        val ray = getForwardRay(cand.r, cand.c, cand.len, cand.dir, n)
        var rayClear = true
        for (cell in ray) {
          val idx = cell.r * n + cell.c
          if (occGrid[idx] || obsGrid[idx]) {
            rayClear = false
            break
          }
        }
        if (!rayClear) continue

        var newlyBlocked = 0
        var alreadyBlockedHits = 0
        val hitIds = HashSet<Int>()
        for (k in 0 until cand.len) {
          val rr = if (cand.dir.isVertical) cand.r + k else cand.r
          val cc = if (cand.dir.isVertical) cand.c else cand.c + k
          for (wid in rayCoverage[rr * n + cc]) {
            if (hitIds.add(wid)) {
              if (wid in blockedSet) alreadyBlockedHits++ else newlyBlocked++
            }
          }
        }

        var score = rng.nextFloat() * 1.4f
        score += when {
          cand.len == (if (wantTruck) 3 else 2) -> 1.6f
          cand.len == 3 -> -0.4f
          else -> 0f
        }

        val centerR = if (cand.dir.isVertical) cand.r + (cand.len - 1) * 0.5f else cand.r.toFloat()
        val centerC = if (cand.dir.isVertical) cand.c.toFloat() else cand.c + (cand.len - 1) * 0.5f
        val distCenter = abs(centerR - (n - 1) / 2f) + abs(centerC - (n - 1) / 2f)
        if (step < params.targetCars * 0.45f) score -= distCenter * 0.35f

        score += if (needMoreBlocked) {
          newlyBlocked * 4.2f + alreadyBlockedHits * 0.7f
        } else {
          -newlyBlocked * 3.0f
        }

        if (cars.isNotEmpty() && cars.last().dir.isVertical != cand.dir.isVertical) {
          score += 0.9f
        }

        if (score > bestScore - 0.5f) {
          if (score > bestScore) bestScore = score
          topCandidates.add(ScoredCandidate(cand, score, hitIds, ray))
        }
      }

      if (topCandidates.isEmpty()) break

      val filtered = topCandidates.filter { it.score >= bestScore - 0.55f }
      val pick = filtered[rng.nextInt(filtered.size)]
      val chosen = pick.cand
      val color = palette[colorCursor % palette.size]
      colorCursor += 1 + rng.nextInt(2)

      val car = CarSpec(
        id = nextId++,
        r = chosen.r,
        c = chosen.c,
        len = chosen.len,
        dir = chosen.dir,
        color = color,
        isTruck = chosen.len == 3,
      )
      cars.add(car)

      for (cell in getCarCells(car)) {
        occGrid[cell.r * n + cell.c] = true
      }
      blockedSet.addAll(pick.hitIds)
      for (cell in pick.ray) {
        rayCoverage[cell.r * n + cell.c].add(car.id)
      }
    }

    // 3. Pedestrian Gate (Level 26+)
    val gates = mutableListOf<GateSpec>()
    if (params.gates > 0 && cars.size >= 8) {
      val openAfter = (cars.size * 0.25f).toInt().plus(if (params.isBoss) 1 else 0).coerceIn(3, 6)
      val safeStart = cars.size - openAfter
      val forbidden = HashSet<Pair<GateSide, Int>>()
      for (i in safeStart until cars.size) {
        forbidden.add(getExitSlot(cars[i]))
      }
      val earlyCounts = HashMap<Pair<GateSide, Int>, Int>()
      for (i in 0 until safeStart) {
        val slot = getExitSlot(cars[i])
        earlyCounts[slot] = (earlyCounts[slot] ?: 0) + 1
      }

      data class GateChoice(val side: GateSide, val start: Int, val covered: Int)
      val choices = mutableListOf<GateChoice>()
      for (side in GateSide.entries) {
        for (start in 1..(n - 3)) {
          val k0 = side to start
          val k1 = side to (start + 1)
          if (k0 in forbidden || k1 in forbidden) continue
          val covered = (earlyCounts[k0] ?: 0) + (earlyCounts[k1] ?: 0)
          if (covered >= 1) choices.add(GateChoice(side, start, covered))
        }
      }
      if (choices.isNotEmpty()) {
        choices.sortByDescending { it.covered }
        val top = choices.take(minOf(4, choices.size))
        val picked = top[rng.nextInt(top.size)]
        gates.add(GateSpec("gate_1", picked.side, picked.start, 2, openAfter))
      }
    }

    return LevelSpec(
      level = params.level,
      gridSize = n,
      isBoss = params.isBoss,
      isTutorial = false,
      tutorialCarId = null,
      cars = cars,
      obstacles = obstacles,
      gates = gates,
    )
  }
}
