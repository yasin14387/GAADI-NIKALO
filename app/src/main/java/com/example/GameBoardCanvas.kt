package com.example

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private fun Color.shade(delta: Float): Color = Color(
  red = (red + delta).coerceIn(0f, 1f),
  green = (green + delta).coerceIn(0f, 1f),
  blue = (blue + delta).coerceIn(0f, 1f),
  alpha = alpha,
)

/**
 * Shared high-craft vehicle renderer centered at (0,0) facing UP (-Y).
 * Used on both the live 60fps Game Board and Skins Shop live preview cards.
 */
fun DrawScope.drawVehicleLocal(
  w: Float,
  h: Float,
  baseColor: Color,
  isTruck: Boolean,
  skinId: String,
  timeSec: Float,
  lift: Float = 0f,
) {
  val rad = if (skinId == "autorickshaw") w * 0.34f else minOf(w * 0.28f, 14f)
  val shadowOff = if (lift > 0f) 10f + lift * 18f else 5f
  val shadowAlpha = if (lift > 0f) (0.34f - lift * 0.2f).coerceAtLeast(0.08f) else 0.34f

  // 1. Soft drop shadow
  drawRoundRect(
    color = Color(0xFF080A16).copy(alpha = shadowAlpha),
    topLeft = Offset(-w / 2f + shadowOff * 0.4f, -h / 2f + shadowOff),
    size = Size(w, h),
    cornerRadius = CornerRadius(rad, rad),
  )

  val bodyColor: Color
  val bodyDark: Color
  val bodyLight: Color
  val roofColor: Color

  when (skinId) {
    "taxi" -> {
      bodyColor = Color(0xFFFFC928)
      bodyDark = Color(0xFFC78E00)
      bodyLight = Color(0xFFFFE27A)
      roofColor = Color(0xFFFFD859)
    }
    "neon" -> {
      bodyColor = Color(0xFF181C33)
      bodyDark = Color(0xFF0D1021)
      bodyLight = Color(0xFF262C4E)
      roofColor = Color(0xFF1E2340)
    }
    "autorickshaw" -> {
      bodyColor = Color(0xFF1E2438)
      bodyDark = Color(0xFF111524)
      bodyLight = Color(0xFF323A54)
      roofColor = baseColor
    }
    else -> {
      bodyColor = baseColor
      bodyDark = baseColor.shade(-0.18f)
      bodyLight = baseColor.shade(0.14f)
      roofColor = baseColor.shade(0.07f)
    }
  }

  // Neon pulsing outer glow halo
  if (skinId == "neon") {
    val pulse = 0.5f + 0.5f * sin(timeSec * 5f)
    drawRoundRect(
      color = baseColor.copy(alpha = 0.25f + pulse * 0.2f),
      topLeft = Offset(-w / 2f - 3f, -h / 2f - 3f),
      size = Size(w + 6f, h + 6f),
      cornerRadius = CornerRadius(rad + 3f, rad + 3f),
      style = Stroke(width = 4.5f),
    )
  }

  // 2. Subtle side tires
  val wheelW = maxOf(3f, w * 0.09f)
  val wheelH = maxOf(7f, h * 0.14f)
  val tireColor = Color(0xFF151824)
  drawRect(tireColor, Offset(-w / 2f - wheelW * 0.45f, -h * 0.32f), Size(wheelW, wheelH))
  drawRect(tireColor, Offset(w / 2f - wheelW * 0.55f, -h * 0.32f), Size(wheelW, wheelH))
  drawRect(tireColor, Offset(-w / 2f - wheelW * 0.45f, h * 0.22f), Size(wheelW, wheelH))
  drawRect(tireColor, Offset(w / 2f - wheelW * 0.55f, h * 0.22f), Size(wheelW, wheelH))

  // 3. Main rounded body shell
  val bodyBrush = Brush.linearGradient(
    colors = listOf(bodyLight, bodyColor, bodyDark),
    start = Offset(-w / 2f, -h / 2f),
    end = Offset(w / 2f, h / 2f),
  )

  if (skinId == "autorickshaw") {
    val path = Path().apply {
      moveTo(0f, -h / 2f)
      quadraticTo(w * 0.48f, -h * 0.46f, w / 2f, -h * 0.15f)
      lineTo(w / 2f, h / 2f - rad * 0.6f)
      quadraticTo(w / 2f, h / 2f, w / 2f - rad * 0.6f, h / 2f)
      lineTo(-w / 2f + rad * 0.6f, h / 2f)
      quadraticTo(-w / 2f, h / 2f, -w / 2f, h / 2f - rad * 0.6f)
      lineTo(-w / 2f, -h * 0.15f)
      quadraticTo(-w * 0.48f, -h * 0.46f, 0f, -h / 2f)
      close()
    }
    drawPath(path, bodyBrush)
  } else {
    drawRoundRect(
      brush = bodyBrush,
      topLeft = Offset(-w / 2f, -h / 2f),
      size = Size(w, h),
      cornerRadius = CornerRadius(rad, rad),
    )
  }

  // Crisp rim highlight
  drawRoundRect(
    color = if (skinId == "neon") baseColor else Color.White.copy(alpha = 0.24f),
    topLeft = Offset(-w / 2f + 1f, -h / 2f + 1f),
    size = Size(w - 2f, h - 2f),
    cornerRadius = CornerRadius(maxOf(2f, rad - 1f), maxOf(2f, rad - 1f)),
    style = Stroke(width = if (skinId == "neon") 2.4f else 1.4f),
  )

  // 4. Side mirrors
  if (skinId != "autorickshaw") {
    val mW = maxOf(3.5f, w * 0.12f)
    val mH = maxOf(3.5f, h * 0.055f)
    drawRect(bodyDark, Offset(-w / 2f - mW * 0.6f, -h * 0.22f), Size(mW, mH))
    drawRect(bodyDark, Offset(w / 2f - mW * 0.4f, -h * 0.22f), Size(mW, mH))
  }

  // 5. Front & Rear Windshields
  val glassW = w * 0.72f
  val frontGlassY = if (isTruck) -h * 0.37f else -h * 0.30f
  val frontGlassH = if (isTruck) h * 0.14f else h * 0.18f
  val glassColor = if (skinId == "neon") Color(0xFF0B0E1D) else Color(0xFF1E253D)
  val glassRad = minOf(7f, w * 0.16f)

  drawRoundRect(
    color = glassColor,
    topLeft = Offset(-glassW / 2f, frontGlassY),
    size = Size(glassW, frontGlassH),
    cornerRadius = CornerRadius(glassRad, glassRad),
  )

  // Glossy windshield reflection streak
  val streak = Path().apply {
    moveTo(-glassW * 0.36f, frontGlassY + 2f)
    lineTo(-glassW * 0.05f, frontGlassY + 2f)
    lineTo(-glassW * 0.24f, frontGlassY + frontGlassH - 2f)
    lineTo(-glassW * 0.42f, frontGlassY + frontGlassH - 2f)
    close()
  }
  drawPath(streak, if (skinId == "neon") baseColor.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.22f))

  if (!isTruck && skinId != "autorickshaw") {
    val rearH = h * 0.12f
    drawRoundRect(
      color = glassColor,
      topLeft = Offset(-glassW * 0.44f, h * 0.24f),
      size = Size(glassW * 0.88f, rearH),
      cornerRadius = CornerRadius(minOf(6f, w * 0.14f), minOf(6f, w * 0.14f)),
    )
  }

  // 6. Roof panel & skin details
  val roofW = w * 0.72f
  val roofY = frontGlassY + frontGlassH + h * 0.03f
  val roofH = if (isTruck) h * 0.50f else h * 0.34f

  if (skinId == "autorickshaw") {
    drawRoundRect(
      color = roofColor,
      topLeft = Offset(-w * 0.42f, -h * 0.12f),
      size = Size(w * 0.84f, h * 0.56f),
      cornerRadius = CornerRadius(w * 0.18f, w * 0.18f),
    )
    drawRect(Color(0xFFFFC928), Offset(-w * 0.42f, h * 0.32f), Size(w * 0.84f, maxOf(3.5f, h * 0.05f)))
    drawLine(Color.Black.copy(alpha = 0.22f), Offset(-w * 0.38f, h * 0.04f), Offset(w * 0.38f, h * 0.04f), 1.4f)
    drawLine(Color.Black.copy(alpha = 0.22f), Offset(-w * 0.38f, h * 0.22f), Offset(w * 0.38f, h * 0.22f), 1.4f)
  } else {
    drawRoundRect(
      color = roofColor,
      topLeft = Offset(-roofW / 2f, roofY),
      size = Size(roofW, roofH),
      cornerRadius = CornerRadius(minOf(8f, w * 0.16f), minOf(8f, w * 0.16f)),
    )
  }

  when (skinId) {
    "taxi" -> {
      val sq = maxOf(3.5f, w * 0.11f)
      val count = ((h * 0.62f) / sq).toInt()
      val startY = -h * 0.26f
      for (i in 0 until count) {
        val c = if (i % 2 == 0) Color(0xFF1B1F3B) else Color.White
        drawRect(c, Offset(-w / 2f + 2f, startY + i * sq), Size(sq * 0.7f, sq))
        drawRect(c, Offset(w / 2f - 2f - sq * 0.7f, startY + i * sq), Size(sq * 0.7f, sq))
      }
      drawRect(baseColor, Offset(-w * 0.36f, -h / 2f + 2f), Size(w * 0.72f, maxOf(3.5f, h * 0.045f)))
      drawRoundRect(
        Color(0xFF1B1F3B),
        Offset(-w * 0.22f, roofY - 1f),
        Size(w * 0.44f, maxOf(4.5f, h * 0.055f)),
        CornerRadius(3f, 3f),
      )
      drawRoundRect(
        Color(0xFFFFF5B8),
        Offset(-w * 0.14f, roofY),
        Size(w * 0.28f, maxOf(3f, h * 0.035f)),
        CornerRadius(2f, 2f),
      )
    }
    "truckart" -> {
      val borderColors = listOf(Color(0xFFFFC928), Color(0xFFFF5A5F), Color(0xFF2ECC71), Color(0xFF3DA5FF))
      drawRoundRect(
        color = Color(0xFFFFC928),
        topLeft = Offset(-roofW / 2f + 2.5f, roofY + 2.5f),
        size = Size(roofW - 5f, roofH - 5f),
        cornerRadius = CornerRadius(5f, 5f),
        style = Stroke(width = 2.2f),
      )
      val dotR = maxOf(2.4f, w * 0.055f)
      for (i in 0 until 4) {
        val dx = -w * 0.3f + (w * 0.6f * i) / 3f
        drawCircle(borderColors[i % 4], dotR, Offset(dx, -h * 0.42f))
        drawCircle(borderColors[(i + 2) % 4], dotR, Offset(dx, h * 0.42f))
      }
    }
    "neon" -> {
      drawLine(baseColor, Offset(-w * 0.22f, -h * 0.46f), Offset(-w * 0.22f, h * 0.46f), 2.2f)
      drawLine(baseColor, Offset(w * 0.22f, -h * 0.46f), Offset(w * 0.22f, h * 0.46f), 2.2f)
    }
  }

  // 7. Headlights & Taillights
  if (skinId == "autorickshaw") {
    drawCircle(Color(0xFFFFF9C4), maxOf(3.5f, w * 0.11f), Offset(0f, -h / 2f + maxOf(4.5f, h * 0.06f)))
  } else {
    val hlW = maxOf(4.5f, w * 0.18f)
    val hlH = maxOf(3f, h * 0.045f)
    val hlColor = if (skinId == "neon") Color(0xFFE0FFFF) else Color(0xFFFFF7C2)
    drawRoundRect(hlColor, Offset(-w * 0.38f, -h / 2f + 1.5f), Size(hlW, hlH), CornerRadius(2f, 2f))
    drawRoundRect(hlColor, Offset(w * 0.38f - hlW, -h / 2f + 1.5f), Size(hlW, hlH), CornerRadius(2f, 2f))
  }
  val tlW = maxOf(4.5f, w * 0.18f)
  val tlH = maxOf(2.5f, h * 0.038f)
  drawRoundRect(Color(0xFFFF3B4E), Offset(-w * 0.38f, h / 2f - tlH - 1.5f), Size(tlW, tlH), CornerRadius(1.5f, 1.5f))
  drawRoundRect(Color(0xFFFF3B4E), Offset(w * 0.38f - tlW, h / 2f - tlH - 1.5f), Size(tlW, tlH), CornerRadius(1.5f, 1.5f))

  // 8. Bold Directional Forward Arrow on Roof
  val arrowY = if (skinId == "autorickshaw") h * 0.12f else roofY + roofH * 0.5f
  val aSz = minOf(w * 0.34f, roofH * 0.42f, 18f)

  fun buildArrow(dy: Float): Path = Path().apply {
    moveTo(0f, arrowY - aSz * 0.92f + dy)
    lineTo(aSz * 0.78f, arrowY + aSz * 0.12f + dy)
    lineTo(aSz * 0.32f, arrowY + aSz * 0.12f + dy)
    lineTo(aSz * 0.32f, arrowY + aSz * 0.88f + dy)
    lineTo(-aSz * 0.32f, arrowY + aSz * 0.88f + dy)
    lineTo(-aSz * 0.32f, arrowY + aSz * 0.12f + dy)
    lineTo(-aSz * 0.78f, arrowY + aSz * 0.12f + dy)
    close()
  }

  drawPath(buildArrow(1.8f), Color(0xFF0E1127).copy(alpha = 0.34f))
  val arrowColor = when (skinId) {
    "neon" -> baseColor
    "taxi" -> Color(0xFF1B1F3B)
    else -> Color.White
  }
  drawPath(buildArrow(0f), arrowColor)
}

@Composable
fun SkinPreviewCanvas(skinId: String, modifier: Modifier = Modifier) {
  val sampleColor = when (skinId) {
    "taxi" -> Color(0xFFFFC928)
    "autorickshaw" -> Color(0xFF2ECC71)
    "truckart" -> Color(0xFFFF5A5F)
    "neon" -> Color(0xFF3DA5FF)
    else -> Color(0xFFFF5A5F)
  }
  Canvas(modifier = modifier.size(width = 86.dp, height = 60.dp)) {
    drawRoundRect(
      color = GameConfig.Asphalt,
      topLeft = Offset(2f, 2f),
      size = Size(size.width - 4f, size.height - 4f),
      cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
    )
    translate(size.width / 2f, size.height / 2f) {
      rotate(90f, pivot = Offset.Zero) {
        drawVehicleLocal(
          w = size.height * 0.48f,
          h = size.width * 0.68f,
          baseColor = sampleColor,
          isTruck = false,
          skinId = skinId,
          timeSec = 0.5f,
        )
      }
    }
  }
}

@Composable
fun ParkingGameBoard(
  engine: ParkingBoardEngine,
  skinId: String,
  isPaused: Boolean,
  modifier: Modifier = Modifier,
) {
  var frameTick by remember { mutableLongStateOf(0L) }

  // 60fps frame-synced loop, automatically suspended when paused
  LaunchedEffect(engine, isPaused) {
    if (isPaused) return@LaunchedEffect
    var prevNanos = 0L
    while (true) {
      withFrameNanos { now ->
        if (prevNanos != 0L) {
          val dt = (now - prevNanos) / 1_000_000_000f
          engine.step(dt)
          frameTick = now
        }
        prevNanos = now
      }
    }
  }

  val badgeTextPaint = remember {
    Paint().apply {
      color = android.graphics.Color.WHITE
      textAlign = Paint.Align.CENTER
      isAntiAlias = true
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
  }

  val tutorialPillPaint = remember {
    Paint().apply {
      color = GameConfig.PrimaryText.toArgb()
      textAlign = Paint.Align.CENTER
      isAntiAlias = true
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
  }

  BoxWithConstraints(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.Center,
  ) {
    val sideDp = minOf(maxWidth, maxHeight)
    Canvas(
      modifier = Modifier
        .size(sideDp)
        .aspectRatio(1f)
        .clipToBounds()
        .testTag("game_board_canvas")
        .pointerInput(engine, isPaused) {
          if (isPaused) return@pointerInput
          awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            down.consume()
            engine.onPointerDown(down.position)
            while (true) {
              val event = awaitPointerEvent()
              val change = event.changes.firstOrNull { it.id == down.id } ?: break
              if (change.pressed) {
                engine.onPointerDrag(change.position)
                change.consume()
              } else {
                engine.onPointerUp()
                change.consume()
                break
              }
            }
          }
        },
    ) {
      // Read frameTick so Compose invalidates draw on every animation frame
      val tickRead = frameTick
      if (tickRead < 0L) return@Canvas

      val side = minOf(size.width, size.height)
      engine.updateGeometry(side)

      val roadM = engine.roadMarginPx
      val lotO = engine.lotOriginPx
      val lotS = engine.lotSizePx
      val cell = engine.cellSizePx
      val n = engine.level.gridSize

      // 1. Perimeter Road & Dashed Lane Loop
      drawRoundRect(
        color = GameConfig.AsphaltRoad,
        topLeft = Offset.Zero,
        size = Size(side, side),
        cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
      )

      val midR = roadM * 0.5f
      drawRoundRect(
        color = GameConfig.Primary.copy(alpha = 0.35f),
        topLeft = Offset(midR, midR),
        size = Size(side - midR * 2f, side - midR * 2f),
        cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
        style = Stroke(
          width = 2.dp.toPx(),
          pathEffect = PathEffect.dashPathEffect(floatArrayOf(12.dp.toPx(), 10.dp.toPx())),
        ),
      )

      // Subtle directional road chevrons
      val chevPts = listOf(
        Triple(side * 0.5f, roadM * 0.5f, 90f),
        Triple(side - roadM * 0.5f, side * 0.5f, 180f),
        Triple(side * 0.5f, side - roadM * 0.5f, -90f),
        Triple(roadM * 0.5f, side * 0.5f, 0f),
      )
      for ((cx, cy, deg) in chevPts) {
        translate(cx, cy) {
          rotate(deg, Offset.Zero) {
            val chev = Path().apply {
              moveTo(0f, -6f)
              lineTo(6f, 5f)
              lineTo(-6f, 5f)
              close()
            }
            drawPath(chev, GameConfig.Lane.copy(alpha = 0.18f))
          }
        }
      }

      // 2. Curb & Parking Lot Asphalt
      drawRoundRect(
        color = GameConfig.Curb,
        topLeft = Offset(lotO - 5f, lotO - 5f),
        size = Size(lotS + 10f, lotS + 10f),
        cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
      )
      drawRoundRect(
        color = GameConfig.Asphalt,
        topLeft = Offset(lotO, lotO),
        size = Size(lotS, lotS),
        cornerRadius = CornerRadius(13.dp.toPx(), 13.dp.toPx()),
      )

      // Parking stall lane lines
      val lineColor = GameConfig.Lane.copy(alpha = 0.14f)
      for (i in 1 until n) {
        val px = lotO + i * cell
        val py = lotO + i * cell
        drawLine(lineColor, Offset(px, lotO + 6f), Offset(px, lotO + lotS - 6f), 1.4f)
        drawLine(lineColor, Offset(lotO + 6f, py), Offset(lotO + lotS - 6f, py), 1.4f)
      }

      // Corner bollards
      val bollards = listOf(
        Offset(lotO - 2f, lotO - 2f),
        Offset(lotO + lotS + 2f, lotO - 2f),
        Offset(lotO - 2f, lotO + lotS + 2f),
        Offset(lotO + lotS + 2f, lotO + lotS + 2f),
      )
      for (pt in bollards) {
        drawCircle(GameConfig.Primary, 5.5f, pt)
        drawCircle(GameConfig.BgTop, 2.4f, pt)
      }

      // 3. Static Obstacles (Cones & Hazard Walls)
      for (obs in engine.level.obstacles) {
        val cx = lotO + (obs.c + 0.5f) * cell
        val cy = lotO + (obs.r + 0.5f) * cell
        if (obs.type == ObstacleType.CONE) {
          val s = cell * 0.54f
          drawRoundRect(
            Color(0xFF0A0C18).copy(alpha = 0.35f),
            Offset(cx - s * 0.44f + 2f, cy - s * 0.44f + 3f),
            Size(s * 0.88f, s * 0.88f),
            CornerRadius(6f, 6f),
          )
          drawRoundRect(
            Color(0xFFE85D1A),
            Offset(cx - s * 0.44f, cy - s * 0.44f),
            Size(s * 0.88f, s * 0.88f),
            CornerRadius(6f, 6f),
          )
          drawCircle(Color(0xFFFF7A29), s * 0.34f, Offset(cx, cy))
          drawCircle(Color.White, s * 0.21f, Offset(cx, cy))
          drawCircle(Color(0xFFFF5A1F), s * 0.10f, Offset(cx, cy))
        } else {
          val w = cell * 0.78f
          val h = cell * 0.54f
          drawRoundRect(
            Color(0xFF0A0C18).copy(alpha = 0.38f),
            Offset(cx - w / 2f + 2f, cy - h / 2f + 3f),
            Size(w, h),
            CornerRadius(7f, 7f),
          )
          val clipRect = Path().apply {
            addRoundRect(
              androidx.compose.ui.geometry.RoundRect(
                left = cx - w / 2f,
                top = cy - h / 2f,
                right = cx + w / 2f,
                bottom = cy + h / 2f,
                cornerRadius = CornerRadius(7f, 7f),
              )
            )
          }
          drawPath(clipRect, GameConfig.Primary)
          clipPath(clipRect) {
            var sx = cx - w
            val step = maxOf(10f, w * 0.28f)
            while (sx < cx + w) {
              val stripe = Path().apply {
                moveTo(sx, cy - h / 2f)
                lineTo(sx + w * 0.14f, cy - h / 2f)
                lineTo(sx - w * 0.04f, cy + h / 2f)
                lineTo(sx - w * 0.18f, cy + h / 2f)
                close()
              }
              drawPath(stripe, GameConfig.BgTop)
              sx += step
            }
          }
          drawRoundRect(
            Color.White.copy(alpha = 0.28f),
            Offset(cx - w / 2f, cy - h / 2f),
            Size(w, h),
            CornerRadius(7f, 7f),
            style = Stroke(1.4f),
          )
        }
      }

      // 4. Pedestrian Gates (Level 26+)
      for (gate in engine.gates) {
        val rem = (gate.spec.openAfter - engine.exitedCount).coerceAtLeast(0)
        val isOpen = rem == 0
        val barLen = gate.spec.span * cell - 6f
        val barThick = maxOf(9f, cell * 0.20f)

        val hx: Float
        val hy: Float
        val baseDeg: Float
        val swingDir: Float
        when (gate.spec.side) {
          GateSide.TOP -> {
            hx = lotO + gate.spec.start * cell + 3f
            hy = lotO - 5f
            baseDeg = 0f
            swingDir = -1f
          }
          GateSide.BOTTOM -> {
            hx = lotO + gate.spec.start * cell + 3f
            hy = lotO + lotS + 5f
            baseDeg = 0f
            swingDir = 1f
          }
          GateSide.LEFT -> {
            hx = lotO - 5f
            hy = lotO + gate.spec.start * cell + 3f
            baseDeg = 90f
            swingDir = 1f
          }
          GateSide.RIGHT -> {
            hx = lotO + lotS + 5f
            hy = lotO + gate.spec.start * cell + 3f
            baseDeg = 90f
            swingDir = -1f
          }
        }

        val swingDeg = baseDeg + swingDir * gate.openAnim * 86f
        translate(hx, hy) {
          rotate(swingDeg, Offset.Zero) {
            drawRoundRect(
              color = if (isOpen) GameConfig.Success else GameConfig.Danger,
              topLeft = Offset(0f, -barThick / 2f),
              size = Size(barLen, barThick),
              cornerRadius = CornerRadius(4f, 4f),
            )
            var sx = 10f
            while (sx < barLen - 10f) {
              drawRect(Color.White, Offset(sx, -barThick / 2f + 1.5f), Size(8f, barThick - 3f))
              sx += 18f
            }
            drawCircle(GameConfig.CardBg, 8.5f, Offset.Zero)
            drawCircle(
              color = if (isOpen) GameConfig.Success else GameConfig.Primary,
              radius = 8.5f,
              center = Offset.Zero,
              style = Stroke(2.4f),
            )
          }
        }

        if (!isOpen) {
          val rad = (baseDeg * PI / 180.0).toFloat()
          val bx = hx + cos(rad) * (barLen * 0.5f)
          val by = hy + sin(rad) * (barLen * 0.5f)
          val badgeR = maxOf(13f, cell * 0.28f)
          drawCircle(GameConfig.BgTop, badgeR, Offset(bx, by))
          drawCircle(GameConfig.Danger, badgeR, Offset(bx, by), style = Stroke(2.6f))
          badgeTextPaint.textSize = badgeR * 1.15f
          drawContext.canvas.nativeCanvas.drawText(
            rem.toString(),
            bx,
            by + badgeTextPaint.textSize * 0.36f,
            badgeTextPaint,
          )
        }
      }

      // 5. Vehicles (ordered cleanly: parked -> bumping -> exiting -> towing)
      val drawOrder = listOf(
        CarAnimState.PARKED,
        CarAnimState.BUMPING,
        CarAnimState.EXITING,
        CarAnimState.TOWING,
      )
      for (state in drawOrder) {
        for (car in engine.cars) {
          if (car.state != state) continue
          val carW = cell * 0.78f
          val carH = (car.spec.len * cell) - cell * 0.16f
          val shakeX = if (car.shake > 0f) sin(engine.timeSec * 65f) * 4.5f * car.shake else 0f
          val wobbleX = if (car.wobble > 0f) sin(engine.timeSec * 55f) * 3f * car.wobble else 0f

          translate(car.x + shakeX + wobbleX, car.y) {
            rotate((car.angleRad * 180.0 / PI).toFloat(), Offset.Zero) {
              scale(car.scale, Offset.Zero) {
                // Hint glowing gold halo
                if (engine.hintCarId == car.spec.id && car.state == CarAnimState.PARKED) {
                  val pulse = 0.5f + 0.5f * sin(engine.timeSec * 7f)
                  drawRoundRect(
                    color = GameConfig.Primary.copy(alpha = 0.55f + pulse * 0.45f),
                    topLeft = Offset(-carW / 2f - 5f, -carH / 2f - 5f),
                    size = Size(carW + 10f, carH + 10f),
                    cornerRadius = CornerRadius(14f, 14f),
                    style = Stroke(width = 4.5f + pulse * 2.5f),
                  )
                }

                // Tow mode dashed selection reticle
                if (engine.towMode && car.state == CarAnimState.PARKED) {
                  drawRoundRect(
                    color = GameConfig.Secondary,
                    topLeft = Offset(-carW / 2f - 4.5f, -carH / 2f - 4.5f),
                    size = Size(carW + 9f, carH + 9f),
                    cornerRadius = CornerRadius(12f, 12f),
                    style = Stroke(
                      width = 3f,
                      pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)),
                    ),
                  )
                }

                drawVehicleLocal(
                  w = carW,
                  h = carH,
                  baseColor = car.spec.color,
                  isTruck = car.spec.isTruck,
                  skinId = skinId,
                  timeSec = engine.timeSec,
                  lift = car.lift,
                )
              }
            }
          }

          // Tow tractor beam
          if (car.state == CarAnimState.TOWING) {
            val beam = Path().apply {
              moveTo(car.x - 14f, 0f)
              lineTo(car.x + 14f, 0f)
              lineTo(car.x + carW * 0.72f, car.y)
              lineTo(car.x - carW * 0.72f, car.y)
              close()
            }
            drawPath(
              path = beam,
              brush = Brush.verticalGradient(
                colors = listOf(
                  GameConfig.Secondary.copy(alpha = 0.55f),
                  GameConfig.Secondary.copy(alpha = 0.05f),
                ),
                startY = 0f,
                endY = maxOf(10f, car.y),
              ),
            )
          }
        }
      }

      // 6. Exhaust Smoke, Shock Rings, Sparks
      for (p in engine.smoke) {
        val alpha = (1f - p.life / p.maxLife).coerceIn(0f, 1f) * 0.45f
        drawCircle(Color(0xFFEBF0FF).copy(alpha = alpha), p.radius, Offset(p.x, p.y))
      }
      for (r in engine.shockRings) {
        val t = (r.life / r.maxLife).coerceIn(0f, 1f)
        val rad = r.startR + (r.maxR - r.startR) * (1f - (1f - t) * (1f - t) * (1f - t))
        drawCircle(r.color.copy(alpha = 1f - t), rad, Offset(r.x, r.y), style = Stroke(3.5f * (1f - t) + 1f))
      }
      for (s in engine.sparks) {
        val alpha = (1f - s.life / s.maxLife).coerceIn(0f, 1f)
        drawCircle(s.color.copy(alpha = alpha), s.radius, Offset(s.x, s.y))
      }

      // 7. Level 1 Bouncing Finger Tutorial
      if (engine.tutorialActive && engine.tutorialCarId != null) {
        val target = engine.cars.firstOrNull {
          it.spec.id == engine.tutorialCarId && it.state == CarAnimState.PARKED
        }
        if (target != null) {
          val ringT = (engine.timeSec * 1.4f) % 1f
          drawCircle(
            color = GameConfig.Primary.copy(alpha = 1f - ringT),
            radius = 16f + ringT * 30f,
            center = Offset(target.x, target.y),
            style = Stroke(width = 3.5f),
          )
          val bounce = sin(engine.timeSec * 5.2f) * 9f
          val tx = target.x + 12f
          val ty = target.y + 22f + bounce
          // Stylized crisp pointer hand
          val hand = Path().apply {
            moveTo(tx - 7f, ty - 16f)
            lineTo(tx + 3f, ty - 16f)
            lineTo(tx + 3f, ty - 4f)
            lineTo(tx + 18f, ty + 2f)
            lineTo(tx + 20f, ty + 18f)
            quadraticTo(tx + 16f, ty + 28f, tx + 3f, ty + 28f)
            quadraticTo(tx - 11f, ty + 28f, tx - 12f, ty + 14f)
            lineTo(tx - 12f, ty - 2f)
            close()
          }
          drawPath(hand, Color.White)
          drawPath(hand, GameConfig.BgTop, style = Stroke(3f))

          // Tutorial badge pill
          val pillW = minOf(side * 0.56f, 210.dp.toPx())
          val pillH = 30.dp.toPx()
          val px = (target.x - pillW / 2f).coerceIn(12f, side - pillW - 12f)
          val py = maxOf(6f, lotO - pillH * 0.5f)
          drawRoundRect(GameConfig.Primary, Offset(px, py), Size(pillW, pillH), CornerRadius(pillH / 2f, pillH / 2f))
          tutorialPillPaint.textSize = 13.dp.toPx()
          drawContext.canvas.nativeCanvas.drawText(
            "TAP CAR TO EXIT!",
            px + pillW / 2f,
            py + pillH / 2f + tutorialPillPaint.textSize * 0.35f,
            tutorialPillPaint,
          )
        }
      }

      // 8. Win Confetti
      for (c in engine.confetti) {
        val alpha = (1f - (c.life / c.maxLife) * 0.7f).coerceIn(0f, 1f)
        translate(c.x, c.y) {
          rotate((c.rot * 180.0 / PI).toFloat(), Offset.Zero) {
            drawRect(c.color.copy(alpha = alpha), Offset(-c.w / 2f, -c.h / 2f), Size(c.w, c.h))
          }
        }
      }
    }
  }
}
