package com.example.circuit.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.circuit.data.UpdateLogsRepository
import com.example.circuit.model.ComponentType
import com.example.circuit.model.VehiclePartType
import com.example.ui.theme.AdDarkGreenBg
import com.example.ui.theme.AdDarkGreenCircle
import com.example.ui.theme.AdDarkGreenDeep
import com.example.ui.theme.AdInkBlack
import com.example.ui.theme.AdInkSoft
import com.example.ui.theme.AdOceanBlue
import com.example.ui.theme.AdOceanDeep
import com.example.ui.theme.AdOceanHighlight
import com.example.ui.theme.AdOrangeBg
import com.example.ui.theme.AdOrangeDeep
import com.example.ui.theme.AdOrangeHighlight
import com.example.ui.theme.AdProductionBg
import com.example.ui.theme.AdProductionBorder
import com.example.ui.theme.AdProductionDot
import com.example.ui.theme.AdRealmBlack
import com.example.ui.theme.AdRealmBlue
import com.example.ui.theme.AdRealmCyan
import com.example.ui.theme.AdSpaceBlack
import com.example.ui.theme.AdSpaceMuted
import com.example.ui.theme.AdWhiteText
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SyneFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Slide 3: Ocean Blue background — "Ocean exists too" + white strand line + "Depth for you to explore of your own Creation"
@Composable
internal fun AdSlideOceanDepth(isActive: Boolean) {
  val enterAnim = remember { Animatable(0f) }
  LaunchedEffect(isActive) {
    if (isActive) {
      enterAnim.snapTo(0f)
      enterAnim.animateTo(1f, animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing))
    }
  }
  val infinite = rememberInfiniteTransition(label = "ad_slide3_ocean")
  val phase by infinite.animateFloat(
    initialValue = 0f,
    targetValue = (PI * 2.0).toFloat(),
    animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
    label = "ocean_strand_phase",
  )

  BoxWithConstraints(
    modifier =
      Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(AdOceanHighlight, AdOceanBlue, AdOceanDeep),
          ),
        )
        .testTag("advertisement_slide_3"),
  ) {
    // Subtle minimalist depth tick hairlines & drifting tiny bubbles
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height
      val tickX = w * 0.08f
      for (i in 1..6) {
        val ty = h * (i / 7f)
        drawLine(
          color = AdWhiteText.copy(alpha = 0.12f),
          start = Offset(tickX, ty),
          end = Offset(tickX + (if (i % 2 == 0) 20.dp.toPx() else 10.dp.toPx()), ty),
          strokeWidth = 1.dp.toPx(),
        )
      }
      val bubbles = listOf(0.76f to 0.78f, 0.84f to 0.52f, 0.68f to 0.66f, 0.90f to 0.34f, 0.72f to 0.25f)
      bubbles.forEachIndexed { idx, (bx, by) ->
        val drift = ((phase / (2f * PI.toFloat())) + idx * 0.2f) % 1f
        val y = ((by - drift * 0.18f) + 1f) % 1f
        drawCircle(
          color = AdWhiteText.copy(alpha = 0.22f),
          radius = (3f + (idx % 3) * 1.8f).dp.toPx(),
          center = Offset(w * bx + sin(phase + idx) * 6.dp.toPx(), h * y),
          style = Stroke(width = 1.dp.toPx()),
        )
      }
    }

    val isWide = maxWidth >= 560.dp
    val headlineSize = if (isWide) 40.sp else 30.sp

    Column(
      modifier =
        Modifier
          .align(Alignment.Center)
          .statusBarsPadding()
          .navigationBarsPadding()
          .widthIn(max = 780.dp)
          .fillMaxWidth()
          .padding(horizontal = if (isWide) 48.dp else 26.dp, vertical = 32.dp)
          .graphicsLayer {
            val t = enterAnim.value
            alpha = t
            translationY = (1f - t) * 24f
          },
      verticalArrangement = Arrangement.spacedBy(if (isWide) 20.dp else 14.dp),
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(modifier = Modifier.width(22.dp).height(1.5.dp).background(AdWhiteText.copy(alpha = 0.8f)))
        Text(
          text = "LAYER 02  •  ABYSS",
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 10.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 2.6.sp,
          color = AdWhiteText.copy(alpha = 0.72f),
        )
      }

      // Headline + minimalist white oceanic strand line beside it
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Ocean exists too",
          fontFamily = SyneFontFamily,
          fontWeight = FontWeight.ExtraBold,
          fontSize = headlineSize,
          lineHeight = headlineSize * 1.06f,
          letterSpacing = (-1.0).sp,
          color = AdWhiteText,
        )
        Canvas(
          modifier =
            Modifier
              .weight(1f)
              .height(34.dp),
        ) {
          val strandPath = Path()
          val midY = size.height * 0.5f
          val amp = size.height * 0.24f
          val steps = 48
          for (i in 0..steps) {
            val frac = i.toFloat() / steps
            val x = frac * size.width
            val envelope = sin(frac * PI).toFloat()
            val y = midY + sin(frac * 4.5f * PI.toFloat() - phase) * amp * (0.35f + 0.65f * envelope)
            if (i == 0) strandPath.moveTo(x, y) else strandPath.lineTo(x, y)
          }
          drawPath(
            path = strandPath,
            color = AdWhiteText.copy(alpha = 0.92f),
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
          )
          // Delicate secondary harmonic hair strand
          val echoPath = Path()
          for (i in 0..steps) {
            val frac = i.toFloat() / steps
            val x = frac * size.width
            val y = midY + 7.dp.toPx() + cos(frac * 3.8f * PI.toFloat() - phase * 0.8f) * amp * 0.35f
            if (i == 0) echoPath.moveTo(x, y) else echoPath.lineTo(x, y)
          }
          drawPath(
            path = echoPath,
            color = AdWhiteText.copy(alpha = 0.32f),
            style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round),
          )
        }
      }

      Text(
        text = "Depth for you to explore of your own Creation",
        fontFamily = SyneFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = if (isWide) 21.sp else 17.sp,
        lineHeight = if (isWide) 29.sp else 24.sp,
        color = AdWhiteText.copy(alpha = 0.82f),
      )

      Spacer(modifier = Modifier.height(6.dp))
      Row(
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "BUOYANCY",
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 10.sp,
          letterSpacing = 2.0.sp,
          color = AdWhiteText.copy(alpha = 0.56f),
        )
        Box(modifier = Modifier.size(3.dp).clip(CircleShape).background(AdWhiteText.copy(alpha = 0.45f)))
        Text(
          text = "PRESSURE",
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 10.sp,
          letterSpacing = 2.0.sp,
          color = AdWhiteText.copy(alpha = 0.56f),
        )
        Box(modifier = Modifier.size(3.dp).clip(CircleShape).background(AdWhiteText.copy(alpha = 0.45f)))
        Text(
          text = "RIPPLES",
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 10.sp,
          letterSpacing = 2.0.sp,
          color = AdWhiteText.copy(alpha = 0.56f),
        )
      }
    }
  }
}

// Slide 4: Dark green background — Four overlapping blended hue circles (Blue / Black / Dark Green / Cyan)
@Composable
internal fun AdSlideFourRealms(isActive: Boolean) {
  val enterAnim = remember { Animatable(0f) }
  LaunchedEffect(isActive) {
    if (isActive) {
      enterAnim.snapTo(0f)
      enterAnim.animateTo(1f, animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing))
    }
  }
  val infinite = rememberInfiniteTransition(label = "ad_slide4_realms")
  val drift by infinite.animateFloat(
    initialValue = 0f,
    targetValue = (PI * 2.0).toFloat(),
    animationSpec = infiniteRepeatable(tween(7200, easing = LinearEasing), RepeatMode.Restart),
    label = "realm_orbit",
  )

  BoxWithConstraints(
    modifier =
      Modifier
        .fillMaxSize()
        .background(
          Brush.radialGradient(
            colors = listOf(AdDarkGreenBg, AdDarkGreenDeep),
            radius = 1200f,
          ),
        )
        .testTag("advertisement_slide_4"),
  ) {
    val isWide = maxWidth >= 560.dp

    if (isWide) {
      Row(
        modifier =
          Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 48.dp, vertical = 36.dp)
            .graphicsLayer {
              val t = enterAnim.value
              alpha = t
              translationY = (1f - t) * 20f
            },
        horizontalArrangement = Arrangement.spacedBy(28.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        FourRealmsCopyBlock(modifier = Modifier.weight(1.1f), isWide = true)
        FourRealmsCirclesCanvas(
          drift = drift,
          reveal = enterAnim.value,
          modifier = Modifier.weight(0.9f).size(260.dp),
        )
      }
    } else {
      Column(
        modifier =
          Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 42.dp)
            .graphicsLayer {
              val t = enterAnim.value
              alpha = t
              translationY = (1f - t) * 20f
            },
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        FourRealmsCopyBlock(modifier = Modifier.fillMaxWidth(), isWide = false)
        FourRealmsCirclesCanvas(
          drift = drift,
          reveal = enterAnim.value,
          modifier = Modifier.size(210.dp),
        )
      }
    }
  }
}

@Composable
private fun FourRealmsCopyBlock(
  modifier: Modifier = Modifier,
  isWide: Boolean,
) {
  Column(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(if (isWide) 16.dp else 12.dp),
  ) {
    Row(
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(modifier = Modifier.width(22.dp).height(1.5.dp).background(AdRealmCyan))
      Text(
        text = "FOUR ENVIRONMENTS",
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 2.4.sp,
        color = AdWhiteText.copy(alpha = 0.72f),
      )
    }
    Text(
      text = "Four things exist in this one game",
      fontFamily = SyneFontFamily,
      fontWeight = FontWeight.ExtraBold,
      fontSize = if (isWide) 34.sp else 26.sp,
      lineHeight = if (isWide) 40.sp else 32.sp,
      letterSpacing = (-0.8).sp,
      color = AdWhiteText,
    )
    Text(
      text = "Ground, Sea, Sky, Space",
      fontFamily = JetBrainsMonoFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = if (isWide) 14.sp else 12.sp,
      letterSpacing = 1.6.sp,
      color = AdRealmCyan,
    )
    Text(
      text = "Each with different features for you to explore",
      fontFamily = SyneFontFamily,
      fontWeight = FontWeight.Medium,
      fontSize = if (isWide) 18.sp else 15.sp,
      lineHeight = if (isWide) 25.sp else 21.sp,
      color = AdWhiteText.copy(alpha = 0.80f),
    )
  }
}

@Composable
private fun FourRealmsCirclesCanvas(
  drift: Float,
  reveal: Float,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val r = minOf(size.width, size.height) * 0.28f * (0.72f + 0.28f * reveal)
    val spread = minOf(size.width, size.height) * (0.16f + 0.025f * sin(drift))

    // Four circular realms arranged harmoniously (Blue, Black, Dark Green, Cyan) with hue-blended intersections
    val centers =
      listOf(
        Offset(cx - spread, cy - spread * 0.85f) to AdDarkGreenCircle, // Ground
        Offset(cx + spread, cy - spread * 0.85f) to AdRealmBlue, // Sea
        Offset(cx - spread, cy + spread * 0.85f) to AdRealmCyan, // Sky
        Offset(cx + spread, cy + spread * 0.85f) to AdRealmBlack, // Space
      )

    centers.forEachIndexed { idx, (pos, color) ->
      val bob = Offset(cos(drift + idx * 1.57f) * 4.dp.toPx(), sin(drift + idx * 1.57f) * 4.dp.toPx())
      val center = pos + bob
      drawCircle(
        color = color.copy(alpha = if (idx == 3) 0.78f else 0.62f),
        radius = r,
        center = center,
        blendMode = if (idx == 3) BlendMode.SrcOver else BlendMode.Screen,
      )
      drawCircle(
        color = AdWhiteText.copy(alpha = if (idx == 3) 0.42f else 0.26f),
        radius = r,
        center = center,
        style = Stroke(width = 1.2.dp.toPx()),
      )
    }

    // Subtle unified core ring where all four realms converge
    drawCircle(
      color = AdWhiteText.copy(alpha = 0.55f),
      radius = 8.dp.toPx(),
      center = Offset(cx, cy),
      style = Stroke(width = 1.4.dp.toPx()),
    )
    drawCircle(
      color = AdRealmCyan.copy(alpha = 0.85f),
      radius = 2.6.dp.toPx(),
      center = Offset(cx, cy),
    )
  }
}

// Slide 5: Orange background — Real list/totals of physics & features + how long we made the game
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AdSlideStatsAndJourney(isActive: Boolean) {
  val enterAnim = remember { Animatable(0f) }
  LaunchedEffect(isActive) {
    if (isActive) {
      enterAnim.snapTo(0f)
      enterAnim.animateTo(1f, animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing))
    }
  }

  val componentTotal = remember { ComponentType.entries.size }
  val vehiclePartTotal = remember { VehiclePartType.entries.size }
  val releaseCount = remember { UpdateLogsRepository.versions.size }
  val physicsFeatures =
    remember {
      listOf(
        "Rigid-Body 360°",
        "Buoyancy & Ripples",
        "Pressure & Depth",
        "Durability & Blasts",
        "Heat & Melting",
        "Rotational Power",
        "Aerodynamics & 750+ Wind",
        "Joints & Strict Welds",
        "Radar & Sensors",
        "Pipe & Gas Networks",
      )
    }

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
        .testTag("advertisement_slide_5"),
  ) {
    val isWide = maxWidth >= 560.dp

    Column(
      modifier =
        Modifier
          .align(Alignment.Center)
          .statusBarsPadding()
          .navigationBarsPadding()
          .widthIn(max = 820.dp)
          .fillMaxWidth()
          .padding(horizontal = if (isWide) 44.dp else 22.dp, vertical = 28.dp)
          .graphicsLayer {
            val t = enterAnim.value
            alpha = t
            translationY = (1f - t) * 20f
          },
      verticalArrangement = Arrangement.spacedBy(if (isWide) 14.dp else 10.dp),
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(modifier = Modifier.width(22.dp).height(1.5.dp).background(AdInkBlack))
        Text(
          text = "V1.0  →  V3.0  •  $releaseCount RELEASES",
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 10.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 2.2.sp,
          color = AdInkSoft.copy(alpha = 0.85f),
        )
      }

      Text(
        text = "Everything we built, and how far it came",
        fontFamily = SyneFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = if (isWide) 30.sp else 23.sp,
        lineHeight = if (isWide) 36.sp else 28.sp,
        letterSpacing = (-0.8).sp,
        color = AdInkBlack,
      )

      // Totals strip (live enum counts — zero drift)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        AdStatCell(value = "$componentTotal", label = "LOGIC PARTS", modifier = Modifier.weight(1f))
        AdStatCell(value = "$vehiclePartTotal", label = "VEHICLE PARTS", modifier = Modifier.weight(1f))
        AdStatCell(value = "${physicsFeatures.size}", label = "PHYSICS SYSTEMS", modifier = Modifier.weight(1f))
        AdStatCell(value = "$releaseCount", label = "UPDATES", modifier = Modifier.weight(1f))
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        for (item in physicsFeatures) {
          Box(
            modifier =
              Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(AdInkBlack.copy(alpha = 0.10f))
                .border(0.8.dp, AdInkBlack.copy(alpha = 0.28f), RoundedCornerShape(6.dp))
                .padding(horizontal = 9.dp, vertical = 4.dp),
          ) {
            Text(
              text = item,
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = if (isWide) 10.sp else 9.sp,
              fontWeight = FontWeight.Medium,
              color = AdInkBlack,
            )
          }
        }
      }

      Text(
        text = "Built iteration by iteration from 1.0 Core Logic Canvas to 3.0 Ingrounds Sandbox.",
        fontFamily = SyneFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = if (isWide) 14.sp else 12.sp,
        color = AdInkSoft.copy(alpha = 0.85f),
      )
    }
  }
}

@Composable
private fun AdStatCell(
  value: String,
  label: String,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(10.dp))
        .background(AdInkBlack.copy(alpha = 0.08f))
        .border(1.dp, AdInkBlack.copy(alpha = 0.24f), RoundedCornerShape(10.dp))
        .padding(horizontal = 10.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Text(
      text = value,
      fontFamily = SyneFontFamily,
      fontWeight = FontWeight.ExtraBold,
      fontSize = 22.sp,
      color = AdInkBlack,
    )
    Text(
      text = label,
      fontFamily = JetBrainsMonoFontFamily,
      fontSize = 8.sp,
      fontWeight = FontWeight.Bold,
      letterSpacing = 1.2.sp,
      color = AdInkSoft.copy(alpha = 0.78f),
    )
  }
}

// Slide 6: Black background, white text — "Within your fingertip is in your own Choices" / "It's still a 2d sideswipe after all"
@Composable
internal fun AdSlideFingertipChoice(isActive: Boolean) {
  val enterAnim = remember { Animatable(0f) }
  LaunchedEffect(isActive) {
    if (isActive) {
      enterAnim.snapTo(0f)
      enterAnim.animateTo(1f, animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing))
    }
  }
  val infinite = rememberInfiniteTransition(label = "ad_slide6_swipe")
  val swipeT by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
    label = "fingertip_swipe",
  )

  BoxWithConstraints(
    modifier =
      Modifier
        .fillMaxSize()
        .background(AdSpaceBlack)
        .testTag("advertisement_slide_6"),
  ) {
    val isWide = maxWidth >= 560.dp

    Column(
      modifier =
        Modifier
          .align(Alignment.Center)
          .statusBarsPadding()
          .navigationBarsPadding()
          .widthIn(max = 720.dp)
          .fillMaxWidth()
          .padding(horizontal = if (isWide) 48.dp else 28.dp)
          .graphicsLayer {
            val t = enterAnim.value
            alpha = t
            translationY = (1f - t) * 20f
          },
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      Text(
        text = "Within your fingertip is in your own Choices",
        fontFamily = SyneFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = if (isWide) 34.sp else 25.sp,
        lineHeight = if (isWide) 42.sp else 32.sp,
        letterSpacing = (-0.6).sp,
        textAlign = TextAlign.Center,
        color = AdWhiteText,
      )

      // Minimalist animated 2D sideswipe gesture line with glowing fingertip ring
      Canvas(
        modifier =
          Modifier
            .width(if (isWide) 240.dp else 180.dp)
            .height(34.dp),
      ) {
        val midY = size.height * 0.5f
        val leftX = 16.dp.toPx()
        val rightX = size.width - 16.dp.toPx()
        val dotX = leftX + (rightX - leftX) * swipeT
        drawLine(
          color = AdWhiteText.copy(alpha = 0.22f),
          start = Offset(leftX, midY),
          end = Offset(rightX, midY),
          strokeWidth = 1.6.dp.toPx(),
          cap = StrokeCap.Round,
        )
        drawCircle(
          color = AdWhiteText.copy(alpha = 0.28f),
          radius = 12.dp.toPx(),
          center = Offset(dotX, midY),
          style = Stroke(width = 1.2.dp.toPx()),
        )
        drawCircle(
          color = AdWhiteText,
          radius = 4.2.dp.toPx(),
          center = Offset(dotX, midY),
        )
      }

      Text(
        text = "It's still a 2d sideswipe after all",
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = if (isWide) 13.sp else 11.sp,
        letterSpacing = 1.4.sp,
        textAlign = TextAlign.Center,
        color = AdWhiteText.copy(alpha = 0.72f),
      )
    }
  }
}

// Slide 7: Minimalist finale — "This game is in Development and Production"
@Composable
internal fun AdSlideDevelopmentProduction(isActive: Boolean) {
  val enterAnim = remember { Animatable(0f) }
  LaunchedEffect(isActive) {
    if (isActive) {
      enterAnim.snapTo(0f)
      enterAnim.animateTo(1f, animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing))
    }
  }
  val infinite = rememberInfiniteTransition(label = "ad_slide7_pulse")
  val pulse by infinite.animateFloat(
    initialValue = 0.35f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
    label = "status_pulse",
  )

  BoxWithConstraints(
    modifier =
      Modifier
        .fillMaxSize()
        .background(AdProductionBg)
        .testTag("advertisement_slide_7"),
  ) {
    val isWide = maxWidth >= 560.dp

    Column(
      modifier =
        Modifier
          .align(Alignment.Center)
          .statusBarsPadding()
          .navigationBarsPadding()
          .widthIn(max = 680.dp)
          .fillMaxWidth()
          .padding(horizontal = if (isWide) 48.dp else 28.dp)
          .graphicsLayer {
            val t = enterAnim.value
            alpha = t
            translationY = (1f - t) * 18f
          },
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
      Row(
        modifier =
          Modifier
            .clip(RoundedCornerShape(999.dp))
            .border(1.dp, AdProductionBorder, RoundedCornerShape(999.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier
              .size(7.dp)
              .clip(CircleShape)
              .background(AdProductionDot.copy(alpha = pulse)),
        )
        Text(
          text = "CIRCUITRY  •  V3.0",
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 10.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 2.2.sp,
          color = AdSpaceMuted,
        )
      }

      Text(
        text = "This game is in Development and Production",
        fontFamily = SyneFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = if (isWide) 36.sp else 26.sp,
        lineHeight = if (isWide) 44.sp else 33.sp,
        letterSpacing = (-0.8).sp,
        textAlign = TextAlign.Center,
        color = AdWhiteText,
      )

      Box(
        modifier =
          Modifier
            .width(56.dp)
            .height(1.5.dp)
            .background(AdWhiteText.copy(alpha = 0.25f)),
      )
    }
  }
}
