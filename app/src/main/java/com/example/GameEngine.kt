package com.example

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

enum class CarAnimState { PARKED, EXITING, BUMPING, TOWING, GONE }

enum class HitBlockerType { CAR, OBSTACLE, GATE }

class LiveCar(
  val spec: CarSpec,
  var state: CarAnimState = CarAnimState.PARKED,
  var x: Float = 0f,
  var y: Float = 0f,
  var angleRad: Float = spec.dir.toRadians(),
  var scale: Float = 1f,
  var shake: Float = 0f,
  var wobble: Float = 0f,
  var lift: Float = 0f,
  // Exit animation fields
  var exitDelay: Float = 0f,
  var exitElapsed: Float = 0f,
  var exitDur1: Float = 0.25f,
  var exitDur2: Float = 0.28f,
  var startX: Float = 0f,
  var startY: Float = 0f,
  var roadX: Float = 0f,
  var roadY: Float = 0f,
  var offX: Float = 0f,
  var offY: Float = 0f,
  var startAngle: Float = 0f,
  var turnAngle: Float = 0f,
  var smokeTimer: Float = 0f,
  // Bump animation fields
  var bumpElapsed: Float = 0f,
  var bumpGoDur: Float = 0.14f,
  var bumpHoldDur: Float = 0.14f,
  var bumpBackDur: Float = 0.18f,
  var hitX: Float = 0f,
  var hitY: Float = 0f,
  var noseX: Float = 0f,
  var noseY: Float = 0f,
  var hitCar: LiveCar? = null,
  var hitType: HitBlockerType = HitBlockerType.CAR,
  var impacted: Boolean = false,
  // Tow animation fields
  var towElapsed: Float = 0f,
  var towDur: Float = 0.56f,
)

class LiveGate(
  val spec: GateSpec,
  var openAnim: Float = 0f,
  var wasOpen: Boolean = false,
)

class SmokePuff(
  var x: Float,
  var y: Float,
  val vx: Float,
  val vy: Float,
  var radius: Float,
  var life: Float = 0f,
  val maxLife: Float = 0.42f,
)

class SparkParticle(
  var x: Float,
  var y: Float,
  var vx: Float,
  var vy: Float,
  val color: Color,
  val radius: Float,
  var life: Float = 0f,
  val maxLife: Float = 0.34f,
)

class ShockRing(
  val x: Float,
  val y: Float,
  val startR: Float,
  val maxR: Float,
  val color: Color,
  var life: Float = 0f,
  val maxLife: Float = 0.32f,
)

class ConfettiPiece(
  var x: Float,
  var y: Float,
  val vx: Float,
  var vy: Float,
  val w: Float,
  val h: Float,
  var rot: Float,
  val vrot: Float,
  val color: Color,
  var life: Float = 0f,
  val maxLife: Float = 2.2f,
)

/**
 * Self-contained 60fps simulation engine for the Nikalo Gaadi parking lot.
 * Handles layout geometry, collision rays, rapid-tap anti-overlap staggering,
 * forgiving pointer hit-testing, swipe detection, gates, tow lift, and VFX.
 */
class ParkingBoardEngine(
  private val onProgress: (carsLeft: Int, total: Int) -> Unit,
  private val onBump: (HitBlockerType) -> Unit,
  private val onGateOpen: () -> Unit,
  private val onTowComplete: () -> Unit,
  private val onWinTriggered: () -> Unit,
  private val sound: SoundEngine,
  private val onVibrate: (Int) -> Unit,
) {
  var level: LevelSpec = LevelGenerator.generateLevel(1)
    private set
  val cars = mutableListOf<LiveCar>()
  val gates = mutableListOf<LiveGate>()
  val smoke = mutableListOf<SmokePuff>()
  val sparks = mutableListOf<SparkParticle>()
  val shockRings = mutableListOf<ShockRing>()
  val confetti = mutableListOf<ConfettiPiece>()

  var boardSizePx: Float = 360f
    private set
  var roadMarginPx: Float = 36f
    private set
  var lotOriginPx: Float = 36f
    private set
  var lotSizePx: Float = 288f
    private set
  var cellSizePx: Float = 48f
    private set

  var timeSec: Float = 0f
    private set
  var exitedCount: Int = 0
    private set
  var totalCars: Int = 0
    private set
  var finished: Boolean = false
    private set
  var hintCarId: Int? = null
  var towMode: Boolean = false
  var tutorialActive: Boolean = false
  var tutorialCarId: Int? = null

  private var winPendingTimer: Float = -1f
  private var dragCar: LiveCar? = null
  private var dragStart: Offset = Offset.Zero
  private var dragTriggered: Boolean = false

  fun loadLevel(spec: LevelSpec) {
    level = spec
    cars.clear()
    gates.clear()
    smoke.clear()
    sparks.clear()
    shockRings.clear()
    confetti.clear()

    exitedCount = 0
    finished = false
    winPendingTimer = -1f
    hintCarId = null
    towMode = false
    tutorialActive = spec.isTutorial
    tutorialCarId = spec.tutorialCarId

    updateGeometry(boardSizePx)

    for (c in spec.cars) {
      val center = restCenter(c)
      cars.add(LiveCar(spec = c, x = center.x, y = center.y, angleRad = c.dir.toRadians()))
    }
    for (g in spec.gates) {
      gates.add(LiveGate(spec = g))
    }
    totalCars = cars.size
    onProgress(totalCars, totalCars)
  }

  fun updateGeometry(sidePx: Float) {
    if (sidePx <= 40f) return
    val changed = kotlin.math.abs(sidePx - boardSizePx) > 0.5f
    boardSizePx = sidePx
    roadMarginPx = (sidePx * 0.105f).coerceIn(28f, 64f)
    lotOriginPx = roadMarginPx
    lotSizePx = sidePx - roadMarginPx * 2f
    cellSizePx = lotSizePx / level.gridSize.coerceAtLeast(1)

    if (changed) {
      for (car in cars) {
        if (car.state == CarAnimState.PARKED) {
          val c = restCenter(car.spec)
          car.x = c.x
          car.y = c.y
        }
      }
    }
  }

  fun restCenter(spec: CarSpec): Offset {
    val cx = lotOriginPx + (spec.c + if (spec.dir.isVertical) 0.5f else spec.len * 0.5f) * cellSizePx
    val cy = lotOriginPx + (spec.r + if (spec.dir.isVertical) spec.len * 0.5f else 0.5f) * cellSizePx
    return Offset(cx, cy)
  }

  fun showHint(): Boolean {
    if (finished) return false
    val n = level.gridSize
    val occ = HashSet<Int>()
    for (car in cars) {
      if (car.state == CarAnimState.PARKED || car.state == CarAnimState.BUMPING) {
        for (cell in LevelGenerator.getCarCells(car.spec)) occ.add(cell.r * n + cell.c)
      }
    }
    val obsSet = level.obstacles.map { it.r * n + it.c }.toSet()

    for (car in cars) {
      if (car.state != CarAnimState.PARKED) continue
      if (gates.any { LevelGenerator.isBlockedByGate(car.spec, it.spec, exitedCount) }) continue
      val ray = LevelGenerator.getForwardRay(car.spec.r, car.spec.c, car.spec.len, car.spec.dir, n)
      if (ray.all { (it.r * n + it.c).let { k -> k !in obsSet && k !in occ } }) {
        hintCarId = car.spec.id
        return true
      }
    }
    return false
  }

  fun onPointerDown(pos: Offset) {
    if (finished) return
    sound.unlock()
    dragCar = findCarAt(pos)
    dragStart = pos
    dragTriggered = false
  }

  fun onPointerDrag(pos: Offset) {
    val car = dragCar ?: return
    if (dragTriggered || finished) return
    val dx = pos.x - dragStart.x
    val dy = pos.y - dragStart.y
    val dist = hypot(dx, dy)
    if (dist >= (cellSizePx * 0.35f).coerceAtLeast(18f)) {
      val dot = (dx * car.spec.dir.dc + dy * car.spec.dir.dr) / dist
      if (dot > 0.45f) {
        dragTriggered = true
        triggerCar(car)
      }
    }
  }

  fun onPointerUp() {
    val car = dragCar
    if (car != null && !dragTriggered && !finished) {
      triggerCar(car)
    }
    dragCar = null
    dragTriggered = false
  }

  private fun findCarAt(pos: Offset): LiveCar? {
    val pad = maxOf(6f, cellSizePx * 0.14f)
    for (car in cars) {
      if (car.state != CarAnimState.PARKED) continue
      val s = car.spec
      val x1 = lotOriginPx + s.c * cellSizePx - pad
      val y1 = lotOriginPx + s.r * cellSizePx - pad
      val x2 = lotOriginPx + (s.c + if (s.dir.isVertical) 1 else s.len) * cellSizePx + pad
      val y2 = lotOriginPx + (s.r + if (s.dir.isVertical) s.len else 1) * cellSizePx + pad
      if (pos.x in x1..x2 && pos.y in y1..y2) return car
    }
    // Forgiving proximity hit-test for small 10x10 cars on narrow phones
    var best: LiveCar? = null
    var bestDist = cellSizePx * 0.46f
    for (car in cars) {
      if (car.state != CarAnimState.PARKED) continue
      val s = car.spec
      val x1 = lotOriginPx + s.c * cellSizePx
      val y1 = lotOriginPx + s.r * cellSizePx
      val x2 = lotOriginPx + (s.c + if (s.dir.isVertical) 1 else s.len) * cellSizePx
      val y2 = lotOriginPx + (s.r + if (s.dir.isVertical) s.len else 1) * cellSizePx
      val cx = pos.x.coerceIn(x1, x2)
      val cy = pos.y.coerceIn(y1, y2)
      val dist = hypot(pos.x - cx, pos.y - cy)
      if (dist < bestDist) {
        bestDist = dist
        best = car
      }
    }
    return best
  }

  private fun triggerCar(car: LiveCar) {
    if (car.state != CarAnimState.PARKED || finished) return
    if (towMode) {
      launchTow(car)
      return
    }
    val n = level.gridSize
    val ray = LevelGenerator.getForwardRay(car.spec.r, car.spec.c, car.spec.len, car.spec.dir, n)
    val occCar = HashMap<Int, LiveCar>()
    for (other in cars) {
      if (other.spec.id == car.spec.id) continue
      if (other.state == CarAnimState.PARKED || other.state == CarAnimState.BUMPING) {
        for (cell in LevelGenerator.getCarCells(other.spec)) {
          occCar[cell.r * n + cell.c] = other
        }
      }
    }
    val obsSet = level.obstacles.map { it.r * n + it.c }.toSet()

    for (step in ray.indices) {
      val key = ray[step].r * n + ray[step].c
      if (key in obsSet) {
        launchBump(car, step, HitBlockerType.OBSTACLE, null)
        return
      }
      val blocker = occCar[key]
      if (blocker != null) {
        launchBump(car, step, HitBlockerType.CAR, blocker)
        return
      }
    }

    if (gates.any { LevelGenerator.isBlockedByGate(car.spec, it.spec, exitedCount) }) {
      launchBump(car, ray.size, HitBlockerType.GATE, null)
      return
    }

    // Anti-overlap stagger if an exiting car is currently traversing our forward ray
    var delaySec = 0f
    for (other in cars) {
      if (other.spec.id == car.spec.id || other.state != CarAnimState.EXITING) continue
      val oCol = (other.x - lotOriginPx) / cellSizePx
      val oRow = (other.y - lotOriginPx) / cellSizePx
      for (cell in ray) {
        if (hypot(oCol - (cell.c + 0.5f), oRow - (cell.r + 0.5f)) < 1.35f) {
          delaySec = maxOf(delaySec, 0.14f)
          break
        }
      }
    }

    launchExit(car, delaySec)
  }

  private fun launchExit(car: LiveCar, delaySec: Float) {
    val rest = restCenter(car.spec)
    val roadLane = roadMarginPx * 0.52f
    var roadX = rest.x
    var roadY = rest.y
    when (car.spec.dir) {
      Direction.UP -> roadY = lotOriginPx - roadLane
      Direction.DOWN -> roadY = lotOriginPx + lotSizePx + roadLane
      Direction.LEFT -> roadX = lotOriginPx - roadLane
      Direction.RIGHT -> roadX = lotOriginPx + lotSizePx + roadLane
    }

    val startAngle = car.spec.dir.toRadians()
    val turnAngle = startAngle + (PI * 0.5).toFloat()
    val extraOff = cellSizePx * 2.5f + roadMarginPx
    var offX = roadX
    var offY = roadY
    when (car.spec.dir) {
      Direction.UP -> offX = boardSizePx + extraOff
      Direction.RIGHT -> offY = boardSizePx + extraOff
      Direction.DOWN -> offX = -extraOff
      Direction.LEFT -> offY = -extraOff
    }

    val dist1 = hypot(roadX - rest.x, roadY - rest.y)
    val dist2 = hypot(offX - roadX, offY - roadY)

    car.state = CarAnimState.EXITING
    car.exitDelay = delaySec
    car.exitElapsed = 0f
    car.exitDur1 = (0.18f + (dist1 / maxOf(120f, lotSizePx)) * 0.22f).coerceIn(0.18f, 0.36f)
    car.exitDur2 = (0.24f + (dist2 / maxOf(180f, boardSizePx)) * 0.18f).coerceIn(0.22f, 0.36f)
    car.startX = rest.x
    car.startY = rest.y
    car.roadX = roadX
    car.roadY = roadY
    car.offX = offX
    car.offY = offY
    car.startAngle = startAngle
    car.turnAngle = turnAngle
    car.smokeTimer = 0f

    if (hintCarId == car.spec.id) hintCarId = null
    if (tutorialActive) tutorialActive = false

    exitedCount++
    sound.playCarStart()
    onVibrate(14)
    checkGatesUnlocked()
    onProgress((totalCars - exitedCount).coerceAtLeast(0), totalCars)

    if (exitedCount >= totalCars && !finished) {
      finished = true
      spawnConfetti()
      sound.playCarExit()
      winPendingTimer = 0.54f
    }
  }

  private fun launchBump(car: LiveCar, stepsBeforeHit: Int, type: HitBlockerType, hitCar: LiveCar?) {
    val rest = restCenter(car.spec)
    val travelCells = maxOf(0.18f, stepsBeforeHit - 0.12f)
    val hitX = rest.x + car.spec.dir.dc * travelCells * cellSizePx
    val hitY = rest.y + car.spec.dir.dr * travelCells * cellSizePx
    val halfLen = (car.spec.len * cellSizePx) * 0.45f

    car.state = CarAnimState.BUMPING
    car.bumpElapsed = 0f
    car.bumpGoDur = (0.11f + travelCells * 0.025f).coerceIn(0.11f, 0.22f)
    car.bumpHoldDur = 0.14f
    car.bumpBackDur = (0.16f + travelCells * 0.025f).coerceIn(0.16f, 0.26f)
    car.startX = rest.x
    car.startY = rest.y
    car.hitX = hitX
    car.hitY = hitY
    car.noseX = hitX + car.spec.dir.dc * halfLen
    car.noseY = hitY + car.spec.dir.dr * halfLen
    car.hitCar = hitCar
    car.hitType = type
    car.impacted = false
  }

  private fun launchTow(car: LiveCar) {
    val rest = restCenter(car.spec)
    car.state = CarAnimState.TOWING
    car.towElapsed = 0f
    car.towDur = 0.56f
    car.startX = rest.x
    car.startY = rest.y

    towMode = false
    if (hintCarId == car.spec.id) hintCarId = null
    if (tutorialActive) tutorialActive = false

    exitedCount++
    sound.playTowLift()
    onVibrate(20)
    spawnSparks(rest.x, rest.y, GameConfig.Secondary)
    checkGatesUnlocked()
    onTowComplete()
    onProgress((totalCars - exitedCount).coerceAtLeast(0), totalCars)

    if (exitedCount >= totalCars && !finished) {
      finished = true
      spawnConfetti()
      winPendingTimer = 0.54f
    }
  }

  private fun checkGatesUnlocked() {
    for (gate in gates) {
      if (!gate.wasOpen && exitedCount >= gate.spec.openAfter) {
        gate.wasOpen = true
        sound.playGateOpen()
        val gx = when (gate.spec.side) {
          GateSide.LEFT -> lotOriginPx
          GateSide.RIGHT -> lotOriginPx + lotSizePx
          else -> lotOriginPx + (gate.spec.start + gate.spec.span * 0.5f) * cellSizePx
        }
        val gy = when (gate.spec.side) {
          GateSide.TOP -> lotOriginPx
          GateSide.BOTTOM -> lotOriginPx + lotSizePx
          else -> lotOriginPx + (gate.spec.start + gate.spec.span * 0.5f) * cellSizePx
        }
        spawnSparks(gx, gy, GameConfig.Success)
        onGateOpen()
      }
    }
  }

  private fun spawnSmoke(x: Float, y: Float, vx: Float, vy: Float) {
    smoke.add(
      SmokePuff(
        x = x,
        y = y,
        vx = vx + (Random.nextFloat() - 0.5f) * 18f,
        vy = vy + (Random.nextFloat() - 0.5f) * 18f,
        radius = maxOf(4f, cellSizePx * 0.12f),
      )
    )
  }

  private fun spawnSparks(x: Float, y: Float, color: Color) {
    for (i in 0 until 10) {
      val ang = (2.0 * PI * i / 10.0).toFloat() + Random.nextFloat() * 0.4f
      val spd = 75f + Random.nextFloat() * 130f
      sparks.add(
        SparkParticle(
          x = x,
          y = y,
          vx = cos(ang) * spd,
          vy = sin(ang) * spd,
          color = color,
          radius = 3f + Random.nextFloat() * 3f,
        )
      )
    }
    shockRings.add(ShockRing(x, y, 8f, maxOf(34f, cellSizePx * 0.85f), color))
  }

  private fun spawnConfetti() {
    val colors = GameConfig.CarPalette
    for (i in 0 until 85) {
      confetti.add(
        ConfettiPiece(
          x = boardSizePx * (0.15f + Random.nextFloat() * 0.7f),
          y = boardSizePx * (0.2f + Random.nextFloat() * 0.3f),
          vx = (Random.nextFloat() - 0.5f) * 320f,
          vy = -180f - Random.nextFloat() * 260f,
          w = 7f + Random.nextFloat() * 7f,
          h = 5f + Random.nextFloat() * 5f,
          rot = Random.nextFloat() * 6.28f,
          vrot = (Random.nextFloat() - 0.5f) * 10f,
          color = colors[i % colors.size],
          maxLife = 1.8f + Random.nextFloat() * 0.8f,
        )
      )
    }
  }

  fun step(dtRaw: Float) {
    val dt = dtRaw.coerceIn(0.001f, 0.05f)
    timeSec += dt

    if (winPendingTimer > 0f) {
      winPendingTimer -= dt
      if (winPendingTimer <= 0f) {
        winPendingTimer = -1f
        onWinTriggered()
      }
    }

    for (gate in gates) {
      val target = if (exitedCount >= gate.spec.openAfter) 1f else 0f
      gate.openAnim += (target - gate.openAnim) * (dt * 8f).coerceAtMost(1f)
    }

    for (car in cars) {
      if (car.wobble > 0f) car.wobble = (car.wobble - dt * 5f).coerceAtLeast(0f)

      when (car.state) {
        CarAnimState.EXITING -> {
          if (car.exitDelay > 0f) {
            car.exitDelay -= dt
          } else {
            car.exitElapsed += dt
            car.smokeTimer += dt
            if (car.exitElapsed <= car.exitDur1) {
              val t = easeInOutQuad((car.exitElapsed / car.exitDur1).coerceIn(0f, 1f))
              car.x = car.startX + (car.roadX - car.startX) * t
              car.y = car.startY + (car.roadY - car.startY) * t
              car.scale = 1f + sin(t * PI.toFloat()) * 0.04f
              if (car.smokeTimer > 0.055f) {
                car.smokeTimer = 0f
                val rear = car.spec.len * cellSizePx * 0.45f
                spawnSmoke(
                  car.x - car.spec.dir.dc * rear,
                  car.y - car.spec.dir.dr * rear,
                  -car.spec.dir.dc * 30f,
                  -car.spec.dir.dr * 30f,
                )
              }
            } else {
              val t2 = ((car.exitElapsed - car.exitDur1) / car.exitDur2).coerceIn(0f, 1f)
              val turnT = easeOutCubic((t2 * 3.2f).coerceIn(0f, 1f))
              car.angleRad = car.startAngle + (car.turnAngle - car.startAngle) * turnT
              val moveT = t2 * t2
              car.x = car.roadX + (car.offX - car.roadX) * moveT
              car.y = car.roadY + (car.offY - car.roadY) * moveT
              car.scale = 1f
              if (car.smokeTimer > 0.06f && t2 < 0.7f) {
                car.smokeTimer = 0f
                spawnSmoke(car.x, car.y, 0f, 0f)
              }
              if (t2 >= 1f) {
                car.state = CarAnimState.GONE
                sound.playCarExit()
              }
            }
          }
        }

        CarAnimState.BUMPING -> {
          car.bumpElapsed += dt
          when {
            car.bumpElapsed <= car.bumpGoDur -> {
              val t = easeOutCubic((car.bumpElapsed / car.bumpGoDur).coerceIn(0f, 1f))
              car.x = car.startX + (car.hitX - car.startX) * t
              car.y = car.startY + (car.hitY - car.startY) * t
            }
            car.bumpElapsed <= car.bumpGoDur + car.bumpHoldDur -> {
              if (!car.impacted) {
                car.impacted = true
                car.shake = 1f
                car.hitCar?.wobble = 1f
                spawnSparks(car.noseX, car.noseY, GameConfig.Danger)
                sound.playBumpHonk()
                onVibrate(28)
                onBump(car.hitType)
              }
              car.shake = 1f - ((car.bumpElapsed - car.bumpGoDur) / car.bumpHoldDur).coerceIn(0f, 1f)
              car.x = car.hitX
              car.y = car.hitY
            }
            else -> {
              val tBack = ((car.bumpElapsed - car.bumpGoDur - car.bumpHoldDur) / car.bumpBackDur).coerceIn(0f, 1f)
              val e = easeInOutQuad(tBack)
              car.x = car.hitX + (car.startX - car.hitX) * e
              car.y = car.hitY + (car.startY - car.hitY) * e
              car.shake = 0f
              if (tBack >= 1f) {
                car.x = car.startX
                car.y = car.startY
                car.state = CarAnimState.PARKED
              }
            }
          }
        }

        CarAnimState.TOWING -> {
          car.towElapsed += dt
          val t = (car.towElapsed / car.towDur).coerceIn(0f, 1f)
          val e = easeInOutQuad(t)
          car.lift = e
          car.scale = 1f + e * 0.25f
          car.y = car.startY - e * (boardSizePx * 0.78f)
          car.angleRad = car.spec.dir.toRadians() + sin(t * PI.toFloat() * 3f) * 0.12f
          if (t >= 1f) car.state = CarAnimState.GONE
        }

        else -> Unit
      }
    }

    val smokeIt = smoke.iterator()
    while (smokeIt.hasNext()) {
      val p = smokeIt.next()
      p.life += dt
      p.x += p.vx * dt
      p.y += p.vy * dt
      p.radius += dt * 18f
      if (p.life >= p.maxLife) smokeIt.remove()
    }

    val sparkIt = sparks.iterator()
    while (sparkIt.hasNext()) {
      val s = sparkIt.next()
      s.life += dt
      s.x += s.vx * dt
      s.y += s.vy * dt
      s.vx *= 0.92f
      s.vy *= 0.92f
      if (s.life >= s.maxLife) sparkIt.remove()
    }

    val ringIt = shockRings.iterator()
    while (ringIt.hasNext()) {
      val r = ringIt.next()
      r.life += dt
      if (r.life >= r.maxLife) ringIt.remove()
    }

    val confIt = confetti.iterator()
    while (confIt.hasNext()) {
      val c = confIt.next()
      c.life += dt
      c.vy += 460f * dt
      c.x += c.vx * dt
      c.y += c.vy * dt
      c.rot += c.vrot * dt
      if (c.life >= c.maxLife) confIt.remove()
    }
  }

  private fun easeOutCubic(t: Float): Float = 1f - (1f - t) * (1f - t) * (1f - t)

  private fun easeInOutQuad(t: Float): Float =
    if (t < 0.5f) 2f * t * t else 1f - (-2f * t + 2f) * (-2f * t + 2f) / 2f
}
