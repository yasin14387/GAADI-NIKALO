package com.example

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Tactile game button with 16.dp radius, 4.dp darker bottom edge,
 * 100ms press-down travel, and minimum 48.dp touch target.
 */
@Composable
fun TactileButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  topColor: Color = GameConfig.Primary,
  bottomEdgeColor: Color = GameConfig.PrimaryEdge,
  contentColor: Color = GameConfig.PrimaryText,
  cornerRadius: Dp = 16.dp,
  contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
  content: @Composable RowScope.() -> Unit,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val pressed by interactionSource.collectIsPressedAsState()
  val pressOffset by animateDpAsState(
    targetValue = if (pressed && enabled) 3.dp else 0.dp,
    animationSpec = tween(durationMillis = 100),
    label = "btn_press",
  )

  val shape = RoundedCornerShape(cornerRadius)
  Box(
    modifier = modifier
      .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
      .alpha(if (enabled) 1f else 0.48f)
      .clip(shape)
      .background(bottomEdgeColor)
      .clickable(
        enabled = enabled,
        interactionSource = interactionSource,
        indication = null,
        onClick = onClick,
      ),
  ) {
    Row(
      modifier = Modifier
        .matchParentSize()
        .padding(bottom = 4.dp)
        .offset(y = pressOffset)
        .clip(shape)
        .background(
          Brush.verticalGradient(
            listOf(
              topColor.copy(alpha = 0.96f),
              topColor,
            )
          )
        )
        .padding(contentPadding),
      horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
      verticalAlignment = Alignment.CenterVertically,
      content = content,
    )
  }
}

@Composable
fun GameCard(
  modifier: Modifier = Modifier,
  borderColor: Color = GameConfig.CardBorder,
  contentPadding: PaddingValues = PaddingValues(16.dp),
  content: @Composable () -> Unit,
) {
  val shape = RoundedCornerShape(20.dp)
  Box(
    modifier = modifier
      .shadow(elevation = 10.dp, shape = shape, clip = false)
      .clip(shape)
      .background(GameConfig.CardBg)
      .border(1.5.dp, borderColor, shape)
      .padding(contentPadding),
  ) {
    content()
  }
}

/**
 * Custom crisp "Watch Ad" icon: small TV screen with a play triangle inside.
 */
@Composable
fun WatchAdTvIcon(
  tint: Color = GameConfig.BgBottom,
  modifier: Modifier = Modifier.size(20.dp),
) {
  Canvas(modifier = modifier) {
    val sw = 2.dp.toPx()
    // TV bezel
    drawRoundRect(
      color = tint,
      topLeft = Offset(sw, size.height * 0.18f),
      size = Size(size.width - sw * 2f, size.height * 0.62f),
      cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
      style = Stroke(width = sw),
    )
    // TV stand
    drawLine(
      color = tint,
      start = Offset(size.width * 0.30f, size.height * 0.92f),
      end = Offset(size.width * 0.70f, size.height * 0.92f),
      strokeWidth = sw,
      cap = StrokeCap.Round,
    )
    // Play triangle
    val tri = Path().apply {
      moveTo(size.width * 0.42f, size.height * 0.34f)
      lineTo(size.width * 0.66f, size.height * 0.49f)
      lineTo(size.width * 0.42f, size.height * 0.64f)
      close()
    }
    drawPath(tri, tint)
  }
}

@Composable
fun CoinBadgeIcon(modifier: Modifier = Modifier.size(18.dp)) {
  Canvas(modifier = modifier) {
    val r = minOf(size.width, size.height) / 2f
    drawCircle(GameConfig.Primary, r, center)
    drawCircle(GameConfig.PrimaryEdge, r * 0.72f, center, style = Stroke(2.dp.toPx()))
  }
}

@Composable
fun CoinPill(coins: Int, modifier: Modifier = Modifier) {
  Row(
    modifier = modifier
      .clip(RoundedCornerShape(999.dp))
      .background(GameConfig.CardBg)
      .border(1.5.dp, GameConfig.CardBorder, RoundedCornerShape(999.dp))
      .padding(horizontal = 12.dp, vertical = 7.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    CoinBadgeIcon()
    Text(
      text = coins.toString(),
      color = GameConfig.Primary,
      fontWeight = FontWeight.Black,
      fontSize = 14.sp,
    )
  }
}

@Composable
fun BossPill(text: String = "BOSS 2X", modifier: Modifier = Modifier) {
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(999.dp))
      .background(Brush.horizontalGradient(listOf(GameConfig.Danger, Color(0xFFFF8A3D))))
      .padding(horizontal = 9.dp, vertical = 3.dp),
  ) {
    Text(
      text = text,
      color = Color.White,
      fontWeight = FontWeight.Black,
      fontSize = 10.sp,
      letterSpacing = 0.6.sp,
    )
  }
}

@Composable
fun HeartsRow(hearts: Int, maxHearts: Int = GameConfig.MAX_HEARTS) {
  Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
    for (i in 0 until maxHearts) {
      val alive = i < hearts
      Icon(
        imageVector = Icons.Filled.Favorite,
        contentDescription = if (alive) "Heart" else "Lost heart",
        tint = if (alive) GameConfig.Danger else GameConfig.TextMuted.copy(alpha = 0.25f),
        modifier = Modifier.size(19.dp),
      )
    }
  }
}

@Composable
fun StarsRow(stars: Int, iconSize: Dp = 14.dp, spacing: Dp = 2.dp) {
  Row(horizontalArrangement = Arrangement.spacedBy(spacing)) {
    for (i in 1..3) {
      Icon(
        imageVector = Icons.Filled.Star,
        contentDescription = null,
        tint = if (i <= stars) GameConfig.Primary else GameConfig.TextMuted.copy(alpha = 0.24f),
        modifier = Modifier.size(iconSize),
      )
    }
  }
}

@Composable
fun GameSwitch(
  checked: Boolean,
  onToggle: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val thumbOffset by animateDpAsState(
    targetValue = if (checked) 24.dp else 0.dp,
    animationSpec = tween(160),
    label = "switch_thumb",
  )
  Box(
    modifier = modifier
      .size(width = 58.dp, height = 34.dp)
      .clip(RoundedCornerShape(999.dp))
      .background(if (checked) GameConfig.Success else GameConfig.Asphalt)
      .clickable(onClick = onToggle)
      .padding(3.dp),
  ) {
    Box(
      modifier = Modifier
        .offset(x = thumbOffset)
        .size(28.dp)
        .clip(CircleShape)
        .background(Color.White),
    )
  }
}
