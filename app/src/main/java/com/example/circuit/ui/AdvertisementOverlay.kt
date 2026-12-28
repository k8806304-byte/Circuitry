package com.example.circuit.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AdInkBlack
import com.example.ui.theme.AdInkSoft
import com.example.ui.theme.AdOrangeBg
import com.example.ui.theme.AdOrangeDeep
import com.example.ui.theme.AdOrangeHighlight
import com.example.ui.theme.AdSpaceBlack
import com.example.ui.theme.AdSpaceMuted
import com.example.ui.theme.AdSpaceStar
import com.example.ui.theme.AdTrailCore
import com.example.ui.theme.AdTrailGlow
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SyneFontFamily
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

object AdvertisementConfig {
  const val TOTAL_SLIDES = 7
  const val READY_SLIDES = 7
}

@Composable
fun AdvertisementOverlay(
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val pagerState = rememberPagerState(initialPage = 0, pageCount = { AdvertisementConfig.READY_SLIDES })
  val scope = rememberCoroutineScope()
  val isLightSlide = pagerState.currentPage == 0 || pagerState.currentPage == 4
  val chromeInk by animateColorAsState(
    targetValue = if (isLightSlide) AdInkBlack else AdSpaceStar,
    animationSpec = tween(260),
    label = "ad_chrome_ink",
  )

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(if (isLightSlide) AdOrangeBg else AdSpaceBlack)
        .testTag("advertisement_overlay"),
  ) {
    HorizontalPager(
      state = pagerState,
      modifier = Modifier.fillMaxSize().testTag("advertisement_pager"),
    ) { page ->
      when (page) {
        0 -> AdSlideMeetCircuitry(isActive = pagerState.currentPage == 0)
        1 -> AdSlideSpaceExploration(isActive = pagerState.currentPage == 1)
        2 -> AdSlideOceanDepth(isActive = pagerState.currentPage == 2)
        3 -> AdSlideFourRealms(isActive = pagerState.currentPage == 3)
        4 -> AdSlideStatsAndJourney(isActive = pagerState.currentPage == 4)
        5 -> AdSlideFingertipChoice(isActive = pagerState.currentPage == 5)
        6 -> AdSlideDevelopmentProduction(isActive = pagerState.currentPage == 6)
      }
    }

    // Very small minimal X button in the top-right corner (preserves 48.dp touch target)
    Box(
      modifier =
        Modifier
          .align(Alignment.TopEnd)
          .statusBarsPadding()
          .padding(top = 4.dp, end = 6.dp)
          .size(48.dp)
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClose,
          )
          .testTag("advertisement_close_button"),
      contentAlignment = Alignment.Center,
    ) {
      Box(
        modifier =
          Modifier
            .size(20.dp)
            .clip(CircleShape)
            .border(0.8.dp, chromeInk.copy(alpha = 0.48f), CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.Close,
          contentDescription = "Close Advertisement",
          tint = chromeInk.copy(alpha = 0.85f),
          modifier = Modifier.size(11.dp),
        )
      }
    }

    // Minimalist bottom 7-slide progress indicator & prev/next controls
    Row(
      modifier =
        Modifier
          .align(Alignment.BottomCenter)
          .fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 18.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "${(pagerState.currentPage + 1).toString().padStart(2, '0')} / ${AdvertisementConfig.TOTAL_SLIDES.toString().padStart(2, '0')}",
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 1.6.sp,
        color = chromeInk.copy(alpha = 0.65f),
      )

      // 7-slide dot strip (slides 1-2 ready & tappable, slides 3-7 faint hollow reserved dots)
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        repeat(AdvertisementConfig.TOTAL_SLIDES) { idx ->
          val isCurrent = idx == pagerState.currentPage
          val isReady = idx < AdvertisementConfig.READY_SLIDES
          val dotWidth by animateDpAsState(
            targetValue = if (isCurrent) 22.dp else 6.dp,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "ad_dot_w_$idx",
          )
          Box(
            modifier =
              Modifier
                .then(
                  if (isReady) {
                    Modifier.clickable(
                      interactionSource = remember { MutableInteractionSource() },
                      indication = null,
                    ) { scope.launch { pagerState.animateScrollToPage(idx) } }
                  } else {
                    Modifier
                  },
                )
                .padding(vertical = 8.dp)
                .size(width = dotWidth, height = 6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(
                  when {
                    isCurrent -> chromeInk
                    isReady -> chromeInk.copy(alpha = 0.35f)
                    else -> Color.Transparent
                  },
                )
                .then(
                  if (!isReady) {
                    Modifier.border(0.8.dp, chromeInk.copy(alpha = 0.24f), RoundedCornerShape(3.dp))
                  } else {
                    Modifier
                  },
                )
                .testTag("advertisement_dot_$idx"),
          )
        }
      }

      Row(
        horizontalArrangement = Arrangement.spacedBy(0.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier
              .size(48.dp)
              .clickable(enabled = pagerState.currentPage > 0) {
                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
              }
              .testTag("advertisement_prev_button"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Previous slide",
            tint = chromeInk.copy(alpha = if (pagerState.currentPage > 0) 0.85f else 0.2f),
            modifier = Modifier.size(16.dp),
          )
        }
        Box(
          modifier =
            Modifier
              .size(48.dp)
              .clickable(enabled = pagerState.currentPage < AdvertisementConfig.READY_SLIDES - 1) {
                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
              }
              .testTag("advertisement_next_button"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = "Next slide",
            tint = chromeInk.copy(alpha = if (pagerState.currentPage < AdvertisementConfig.READY_SLIDES - 1) 0.85f else 0.2f),
            modifier = Modifier.size(16.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun AdSlideMeetCircuitry(isActive: Boolean) {
  val enterAnim = remember { Animatable(0f) }
  LaunchedEffect(isActive) {
    if (isActive) {
      enterAnim.snapTo(0f)
      enterAnim.animateTo(1f, animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing))
    }
  }
  val infinite = rememberInfiniteTransition(label = "ad_slide1_loop")
  val pulse by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
    label = "chip_pulse",
  )
  val worldSpin by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
    label = "world_spin",
  )

  BoxWithConstraints(
    modifier =
      Modifier
        .fillMaxSize()
        .background(
          Brush.radialGradient(
            colors = listOf(AdOrangeHighlight, AdOrangeBg, AdOrangeDeep),
            radius = 1200f,
          ),
        )
        .testTag("advertisement_slide_1"),
  ) {
    // Minimalist faint architectural blueprint lines
    Canvas(modifier = Modifier.fillMaxSize()) {
      val gridColor = AdInkBlack.copy(alpha = 0.055f)
      val step = 56.dp.toPx()
      var x = step
      while (x < size.width) {
        drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
        x += step
      }
      var y = step
      while (y < size.height) {
        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        y += step
      }
      // Subtle hairline corner registration marks
      val m = 18.dp.toPx()
      val len = 10.dp.toPx()
      val markColor = AdInkBlack.copy(alpha = 0.25f)
      drawLine(markColor, Offset(m, m), Offset(m + len, m), 1.2f)
      drawLine(markColor, Offset(m, m), Offset(m, m + len), 1.2f)
    }

    val isWide = maxWidth >= 560.dp
    val headlineSize = if (isWide) 40.sp else 30.sp
    val logoSize = if (isWide) 70.dp else 54.dp

    Column(
      modifier =
        Modifier
          .align(Alignment.Center)
          .statusBarsPadding()
          .navigationBarsPadding()
          .widthIn(max = 760.dp)
          .fillMaxWidth()
          .padding(horizontal = if (isWide) 48.dp else 26.dp, vertical = 32.dp)
          .graphicsLayer {
            val t = enterAnim.value
            alpha = t
            translationY = (1f - t) * 26f
          },
      verticalArrangement = Arrangement.spacedBy(if (isWide) 18.dp else 14.dp),
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(modifier = Modifier.width(22.dp).height(1.5.dp).background(AdInkBlack))
        Text(
          text = "CIRCUITRY  •  EDITION 3.0",
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 2.4.sp,
          color = AdInkSoft.copy(alpha = 0.78f),
        )
      }

      // Line 1: Meet Circuitry + animated sketched Component Chip logo
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Meet Circuitry",
          fontFamily = SyneFontFamily,
          fontWeight = FontWeight.ExtraBold,
          fontSize = headlineSize,
          lineHeight = headlineSize * 1.04f,
          letterSpacing = (-1.2).sp,
          color = AdInkBlack,
        )
        AnimatedComponentChipSketch(
          pulse = pulse,
          reveal = enterAnim.value,
          modifier = Modifier.size(logoSize),
        )
      }

      // Line 2: Now with Ingrounds + animated black sketched World logo
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        AnimatedWorldSketch(
          spinDeg = worldSpin,
          reveal = enterAnim.value,
          modifier = Modifier.size(logoSize),
        )
        Text(
          text = "Now with Ingrounds",
          fontFamily = SyneFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = headlineSize * 0.86f,
          lineHeight = headlineSize * 0.94f,
          letterSpacing = (-0.8).sp,
          color = AdInkBlack.copy(alpha = 0.92f),
        )
      }

      // Minimal hairline divider + tagline
      Box(
        modifier =
          Modifier
            .fillMaxWidth(0.42f * enterAnim.value.coerceAtLeast(0.05f))
            .height(1.2.dp)
            .background(AdInkBlack.copy(alpha = 0.55f)),
      )

      Text(
        text = "BUILD BEYOND BOUNDARIES",
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = if (isWide) 13.sp else 11.sp,
        letterSpacing = 3.2.sp,
        color = AdInkSoft,
      )
    }
  }
}

@Composable
private fun AnimatedComponentChipSketch(
  pulse: Float,
  reveal: Float,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val cy = h * 0.5f
    val bodyW = w * 0.58f
    val bodyH = h * 0.58f
    val tl = Offset(cx - bodyW * 0.5f, cy - bodyH * 0.5f)
    val strokeW = (w * 0.036f).coerceAtLeast(1.8f)

    // 3 pins on each side with traveling signal pulse
    val pinLen = w * 0.16f
    val pinFracs = listOf(0.26f, 0.50f, 0.74f)
    pinFracs.forEachIndexed { i, frac ->
      val activePin = abs(((pulse * 3f) % 3f) - i) < 0.65f
      val pAlpha = (if (activePin) 1f else 0.62f) * reveal
      val pinColor = AdInkBlack.copy(alpha = pAlpha)
      val py = tl.y + bodyH * frac
      val px = tl.x + bodyW * frac
      // Left & Right
      drawLine(pinColor, Offset(tl.x - pinLen, py), Offset(tl.x, py), strokeW, cap = StrokeCap.Round)
      drawLine(pinColor, Offset(tl.x + bodyW, py), Offset(tl.x + bodyW + pinLen, py), strokeW, cap = StrokeCap.Round)
      // Top & Bottom
      drawLine(pinColor, Offset(px, tl.y - pinLen), Offset(px, tl.y), strokeW, cap = StrokeCap.Round)
      drawLine(pinColor, Offset(px, tl.y + bodyH), Offset(px, tl.y + bodyH + pinLen), strokeW, cap = StrokeCap.Round)
      if (activePin) {
        drawCircle(AdInkBlack, radius = strokeW * 1.15f, center = Offset(tl.x - pinLen, py))
        drawCircle(AdInkBlack, radius = strokeW * 1.15f, center = Offset(tl.x + bodyW + pinLen, py))
      }
    }

    // Outer double-sketched chip housing
    drawRoundRect(
      color = AdInkBlack,
      topLeft = tl,
      size = Size(bodyW, bodyH),
      cornerRadius = CornerRadius(w * 0.08f),
      style = Stroke(width = strokeW * 1.1f),
    )
    drawRoundRect(
      color = AdInkBlack.copy(alpha = 0.25f),
      topLeft = Offset(tl.x + strokeW * 0.7f, tl.y + strokeW * 0.7f),
      size = Size(bodyW, bodyH),
      cornerRadius = CornerRadius(w * 0.08f),
      style = Stroke(width = strokeW * 0.5f),
    )

    // Pin-1 registration notch
    drawCircle(
      color = AdInkBlack,
      radius = w * 0.032f,
      center = Offset(tl.x + bodyW * 0.2f, tl.y + bodyH * 0.2f),
    )

    // Breathing inner silicon die core
    val dieScale = 0.30f + 0.07f * sin(pulse * 2f * PI.toFloat())
    val dieSize = bodyW * dieScale
    drawRoundRect(
      color = AdInkBlack,
      topLeft = Offset(cx - dieSize * 0.5f, cy - dieSize * 0.5f),
      size = Size(dieSize, dieSize),
      cornerRadius = CornerRadius(w * 0.03f),
    )
    drawCircle(
      color = AdOrangeBg,
      radius = dieSize * 0.19f,
      center = Offset(cx, cy),
    )
  }
}

@Composable
private fun AnimatedWorldSketch(
  spinDeg: Float,
  reveal: Float,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val r = minOf(size.width, size.height) * 0.36f
    val sw = (size.width * 0.032f).coerceAtLeast(1.7f)
    val ink = AdInkBlack.copy(alpha = reveal)

    // Outer double hand-sketched sphere ring
    drawCircle(color = ink, radius = r, center = Offset(cx, cy), style = Stroke(width = sw * 1.15f))
    drawCircle(
      color = ink.copy(alpha = 0.32f * reveal),
      radius = r * 1.035f,
      center = Offset(cx + sw * 0.45f, cy - sw * 0.25f),
      style = Stroke(width = sw * 0.5f),
    )

    // Rotating longitude meridian ellipses
    val phaseRad = spinDeg * (PI / 180.0).toFloat()
    val w1 = abs(cos(phaseRad)).coerceAtLeast(0.08f) * r * 2f
    val w2 = abs(sin(phaseRad)).coerceAtLeast(0.08f) * r * 2f
    drawOval(
      color = ink.copy(alpha = 0.85f * reveal),
      topLeft = Offset(cx - w1 * 0.5f, cy - r),
      size = Size(w1, r * 2f),
      style = Stroke(width = sw * 0.7f),
    )
    drawOval(
      color = ink.copy(alpha = 0.50f * reveal),
      topLeft = Offset(cx - w2 * 0.5f, cy - r),
      size = Size(w2, r * 2f),
      style = Stroke(width = sw * 0.6f),
    )

    // Latitude wireframe rings + sketched horizon contour inside
    drawLine(ink.copy(alpha = 0.75f * reveal), Offset(cx - r, cy), Offset(cx + r, cy), sw * 0.65f)
    drawLine(ink.copy(alpha = 0.45f * reveal), Offset(cx - r * 0.82f, cy - r * 0.48f), Offset(cx + r * 0.82f, cy - r * 0.48f), sw * 0.55f)
    val terrainPath = Path().apply {
      moveTo(cx - r * 0.76f, cy + r * 0.38f)
      lineTo(cx - r * 0.36f, cy + r * 0.08f)
      lineTo(cx - r * 0.05f, cy + r * 0.30f)
      lineTo(cx + r * 0.30f, cy - r * 0.02f)
      lineTo(cx + r * 0.78f, cy + r * 0.36f)
    }
    drawPath(
      path = terrainPath,
      color = ink,
      style = Stroke(width = sw * 0.9f, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )

    // Dashed tilted orbital ring + moving satellite dot
    rotate(degrees = -22f, pivot = Offset(cx, cy)) {
      val orbitRx = r * 1.32f
      val orbitRy = r * 0.46f
      drawOval(
        color = ink.copy(alpha = 0.62f * reveal),
        topLeft = Offset(cx - orbitRx, cy - orbitRy),
        size = Size(orbitRx * 2f, orbitRy * 2f),
        style = Stroke(width = sw * 0.55f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f)),
      )
      val satAng = phaseRad * 1.5f
      val satX = cx + cos(satAng) * orbitRx
      val satY = cy + sin(satAng) * orbitRy
      drawCircle(color = ink, radius = sw * 1.45f, center = Offset(satX, satY))
    }
  }
}

@Composable
private fun AdSlideSpaceExploration(isActive: Boolean) {
  var replayNonce by remember { mutableIntStateOf(0) }
  val launchAnim = remember { Animatable(0f) }
  val copyAnim = remember { Animatable(0f) }

  LaunchedEffect(isActive, replayNonce) {
    if (isActive) {
      copyAnim.snapTo(0f)
      launchAnim.snapTo(0f)
      launch {
        copyAnim.animateTo(1f, animationSpec = tween(durationMillis = 760, easing = FastOutSlowInEasing))
      }
      launchAnim.animateTo(1f, animationSpec = tween(durationMillis = 2350, easing = FastOutSlowInEasing))
    }
  }

  val infinite = rememberInfiniteTransition(label = "ad_slide2_loop")
  val twinkle by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(3600, easing = LinearEasing), RepeatMode.Restart),
    label = "star_twinkle",
  )

  val stars =
    remember {
      listOf(
        Triple(0.08f, 0.14f, 1.4f),
        Triple(0.18f, 0.32f, 1.0f),
        Triple(0.26f, 0.12f, 1.8f),
        Triple(0.36f, 0.72f, 1.1f),
        Triple(0.45f, 0.22f, 1.3f),
        Triple(0.52f, 0.48f, 0.9f),
        Triple(0.61f, 0.16f, 1.6f),
        Triple(0.69f, 0.62f, 1.2f),
        Triple(0.77f, 0.26f, 1.0f),
        Triple(0.84f, 0.11f, 1.7f),
        Triple(0.91f, 0.42f, 1.3f),
        Triple(0.14f, 0.81f, 1.5f),
        Triple(0.42f, 0.86f, 1.1f),
        Triple(0.72f, 0.84f, 1.4f),
        Triple(0.88f, 0.74f, 1.0f),
        Triple(0.31f, 0.54f, 1.2f),
      )
    }

  BoxWithConstraints(
    modifier =
      Modifier
        .fillMaxSize()
        .background(AdSpaceBlack)
        .testTag("advertisement_slide_2"),
  ) {
    // Minimal drifting starfield
    Canvas(modifier = Modifier.fillMaxSize()) {
      stars.forEachIndexed { i, (fx, fy, radDp) ->
        val phase = twinkle * 2f * PI.toFloat() + i * 1.1f
        val a = (0.28f + 0.52f * (0.5f + 0.5f * sin(phase))).coerceIn(0.12f, 0.88f)
        drawCircle(
          color = AdSpaceStar.copy(alpha = a),
          radius = radDp.dp.toPx(),
          center = Offset(fx * size.width, fy * size.height),
        )
      }
    }

    val isWide = maxWidth >= 560.dp

    if (isWide) {
      Row(
        modifier =
          Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 48.dp, end = 36.dp, top = 28.dp, bottom = 52.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        SpaceCopyBlock(
          reveal = copyAnim.value,
          modifier = Modifier.weight(1.1f),
        )
        Box(modifier = Modifier.weight(0.95f).fillMaxSize()) {
          RocketLaunchSketchCanvas(
            launchProgress = launchAnim.value,
            twinkle = twinkle,
            modifier = Modifier.fillMaxSize(),
          )
          // Subtle replay button tucked below horizon line
          Box(
            modifier =
              Modifier
                .align(Alignment.BottomEnd)
                .size(48.dp)
                .clickable(
                  interactionSource = remember { MutableInteractionSource() },
                  indication = null,
                ) { replayNonce++ }
                .testTag("advertisement_replay_rocket_button"),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Replay,
              contentDescription = "Replay Rocket Launch",
              tint = AdSpaceMuted.copy(alpha = 0.72f),
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }
    } else {
      Column(
        modifier =
          Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 48.dp),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        SpaceCopyBlock(reveal = copyAnim.value, modifier = Modifier.fillMaxWidth())
        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
          RocketLaunchSketchCanvas(
            launchProgress = launchAnim.value,
            twinkle = twinkle,
            modifier = Modifier.fillMaxSize(),
          )
        }
      }
    }
  }
}

@Composable
private fun SpaceCopyBlock(
  reveal: Float,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier.graphicsLayer {
        alpha = reveal
        translationY = (1f - reveal) * 22f
      },
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Row(
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(modifier = Modifier.width(22.dp).height(1.5.dp).background(AdTrailGlow))
      Text(
        text = "EXTEND TO ORBIT",
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 2.6.sp,
        color = AdSpaceMuted,
      )
    }
    Text(
      text = "Space exploration exists with a reason to extend everything to what you want.",
      fontFamily = SyneFontFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = 26.sp,
      lineHeight = 34.sp,
      letterSpacing = (-0.5).sp,
      color = AdSpaceStar,
    )
    Box(
      modifier =
        Modifier
          .width(44.dp)
          .height(1.dp)
          .background(AdSpaceStar.copy(alpha = 0.25f)),
    )
  }
}

@Composable
private fun RocketLaunchSketchCanvas(
  launchProgress: Float,
  twinkle: Float,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val startX = w * 0.28f
    val startY = h * 0.84f
    // Rocket launches upward along a clean diagonal arc and STOPS mid-flight
    val stopX = w * 0.62f
    val stopY = h * 0.34f
    val p = launchProgress.coerceIn(0f, 1f)

    // Subtle sketched planetary horizon & launch pad
    val padY = startY + 26.dp.toPx()
    drawLine(
      color = AdSpaceMuted.copy(alpha = 0.35f),
      start = Offset(startX - 58.dp.toPx(), padY),
      end = Offset(startX + 58.dp.toPx(), padY),
      strokeWidth = 1.2.dp.toPx(),
      cap = StrokeCap.Round,
    )
    drawLine(
      color = AdSpaceMuted.copy(alpha = 0.22f),
      start = Offset(startX - 16.dp.toPx(), padY),
      end = Offset(startX - 8.dp.toPx(), padY - 12.dp.toPx()),
      strokeWidth = 1.dp.toPx(),
    )
    drawLine(
      color = AdSpaceMuted.copy(alpha = 0.22f),
      start = Offset(startX + 16.dp.toPx(), padY),
      end = Offset(startX + 8.dp.toPx(), padY - 12.dp.toPx()),
      strokeWidth = 1.dp.toPx(),
    )

    // Slight curve helper for trajectory
    fun posAt(t: Float): Offset {
      val ctrlX = w * 0.30f
      val ctrlY = h * 0.50f
      val u = 1f - t
      val x = u * u * startX + 2f * u * t * ctrlX + t * t * stopX
      val y = u * u * startY + 2f * u * t * ctrlY + t * t * stopY
      return Offset(x, y)
    }

    // Soft dashed ghost preview path remaining ahead to mid-flight stop point
    val ghostPath = Path().apply {
      moveTo(startX, startY)
      for (i in 1..20) {
        val pt = posAt(i / 20f)
        lineTo(pt.x, pt.y)
      }
    }
    drawPath(
      path = ghostPath,
      color = AdSpaceMuted.copy(alpha = 0.14f),
      style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 8f), 0f)),
    )

    // Active luminous exhaust trail drawn from launchpad up to the current rocket position
    val curPos = posAt(p)
    val prevPos = posAt((p - 0.02f).coerceAtLeast(0f))
    val angleRad = kotlin.math.atan2((curPos.y - prevPos.y).toDouble(), (curPos.x - prevPos.x).toDouble())
    val angleDeg = (angleRad * 180.0 / PI).toFloat() + 90f

    if (p > 0.02f) {
      val trailPath = Path().apply {
        val s0 = posAt(0f)
        moveTo(s0.x, s0.y)
        val steps = 32
        for (i in 1..steps) {
          val tt = (i.toFloat() / steps) * p
          val pt = posAt(tt)
          lineTo(pt.x, pt.y)
        }
      }
      // Ambient warm outer trail glow
      drawPath(
        path = trailPath,
        color = AdTrailGlow.copy(alpha = 0.30f),
        style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
      )
      // Mid exhaust ribbon
      drawPath(
        path = trailPath,
        color = AdTrailGlow.copy(alpha = 0.78f),
        style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
      )
      // Crisp bright white sketched core line
      drawPath(
        path = trailPath,
        color = AdTrailCore.copy(alpha = 0.92f),
        style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
      )
    }

    // Subtle mid-flight lock-on halo once rocket smoothly stops
    if (p > 0.90f) {
      val lockAlpha = ((p - 0.90f) / 0.10f).coerceIn(0f, 1f)
      val ringR = 34.dp.toPx() + 3.dp.toPx() * sin(twinkle * 2f * PI.toFloat())
      drawCircle(
        color = AdSpaceStar.copy(alpha = 0.22f * lockAlpha),
        radius = ringR,
        center = curPos,
        style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), twinkle * 20f)),
      )
    }

    // Sketched minimalist Rocket silhouette rotated along trajectory
    rotate(degrees = if (p < 0.01f) 0f else angleDeg, pivot = curPos) {
      val rw = 14.dp.toPx()
      val rh = 34.dp.toPx()
      val strokeW = 1.6.dp.toPx()

      // Exhaust plume calms down smoothly once mid-flight stop is reached
      val flameFactor = if (p < 0.95f) 1f else 0.45f + 0.12f * sin(twinkle * 8f * PI.toFloat())
      val flameLen = (14.dp.toPx() + 6.dp.toPx() * sin(twinkle * 12f * PI.toFloat())) * flameFactor
      val flamePath = Path().apply {
        moveTo(curPos.x - rw * 0.26f, curPos.y + rh * 0.44f)
        lineTo(curPos.x, curPos.y + rh * 0.44f + flameLen)
        lineTo(curPos.x + rw * 0.26f, curPos.y + rh * 0.44f)
        close()
      }
      drawPath(flamePath, color = AdTrailGlow.copy(alpha = 0.85f))
      drawPath(
        Path().apply {
          moveTo(curPos.x - rw * 0.12f, curPos.y + rh * 0.44f)
          lineTo(curPos.x, curPos.y + rh * 0.44f + flameLen * 0.55f)
          lineTo(curPos.x + rw * 0.12f, curPos.y + rh * 0.44f)
          close()
        },
        color = AdTrailCore,
      )

      // Fuselage body outline (white sketch on pure black)
      val bodyPath = Path().apply {
        moveTo(curPos.x, curPos.y - rh * 0.58f) // nose tip
        cubicTo(
          curPos.x + rw * 0.62f, curPos.y - rh * 0.25f,
          curPos.x + rw * 0.52f, curPos.y + rh * 0.26f,
          curPos.x + rw * 0.40f, curPos.y + rh * 0.44f,
        )
        lineTo(curPos.x - rw * 0.40f, curPos.y + rh * 0.44f)
        cubicTo(
          curPos.x - rw * 0.52f, curPos.y + rh * 0.26f,
          curPos.x - rw * 0.62f, curPos.y - rh * 0.25f,
          curPos.x, curPos.y - rh * 0.58f,
        )
        close()
      }
      drawPath(bodyPath, color = AdSpaceBlack)
      drawPath(bodyPath, color = AdSpaceStar, style = Stroke(width = strokeW, join = StrokeJoin.Round))

      // Side swept fins
      val leftFin = Path().apply {
        moveTo(curPos.x - rw * 0.42f, curPos.y + rh * 0.12f)
        lineTo(curPos.x - rw * 0.92f, curPos.y + rh * 0.46f)
        lineTo(curPos.x - rw * 0.40f, curPos.y + rh * 0.40f)
        close()
      }
      val rightFin = Path().apply {
        moveTo(curPos.x + rw * 0.42f, curPos.y + rh * 0.12f)
        lineTo(curPos.x + rw * 0.92f, curPos.y + rh * 0.46f)
        lineTo(curPos.x + rw * 0.40f, curPos.y + rh * 0.40f)
        close()
      }
      drawPath(leftFin, color = AdSpaceBlack)
      drawPath(leftFin, color = AdSpaceStar, style = Stroke(width = strokeW * 0.9f, join = StrokeJoin.Round))
      drawPath(rightFin, color = AdSpaceBlack)
      drawPath(rightFin, color = AdSpaceStar, style = Stroke(width = strokeW * 0.9f, join = StrokeJoin.Round))

      // Minimal porthole window
      drawCircle(
        color = AdSpaceStar,
        radius = rw * 0.20f,
        center = Offset(curPos.x, curPos.y - rh * 0.08f),
        style = Stroke(width = strokeW * 0.8f),
      )
    }
  }
}
