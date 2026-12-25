package com.example.circuit.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.PathEffect
import com.example.circuit.engine.GroundsPhysicsEngine
import com.example.circuit.model.CircuitComponent
import com.example.circuit.model.ComponentType
import com.example.circuit.model.GroundsLayer
import com.example.circuit.model.GroundsParticleKind
import com.example.circuit.model.GroundsPhysicsState
import com.example.circuit.model.SignalValue
import com.example.circuit.model.VehiclePart
import com.example.circuit.model.formatNumberClean
import com.example.circuit.model.formatShort
import com.example.circuit.model.hexToComposeColor
import com.example.circuit.model.resolveHexSignalColor
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.ActionConfirmGreen
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.BubbleOutlineCyan
import com.example.ui.theme.GridMajor
import com.example.ui.theme.GridMinor
import com.example.ui.theme.GroundsBaseplate
import com.example.ui.theme.GroundsBaseplateTrim
import com.example.ui.theme.GroundsDirtDeep
import com.example.ui.theme.GroundsDirtLight
import com.example.ui.theme.GroundsDirtPebble
import com.example.ui.theme.GroundsGrassBright
import com.example.ui.theme.GroundsGrassDeep
import com.example.ui.theme.GroundsSkyHorizon
import com.example.ui.theme.GroundsSkyTop
import com.example.ui.theme.IonTrailBlue
import com.example.ui.theme.IonTrailCore
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LayerMismatchHue
import com.example.ui.theme.LowHueUiBorder
import com.example.ui.theme.LowHueUiSurface
import com.example.ui.theme.LowHueUiText
import com.example.ui.theme.ModeAccentGrounds
import com.example.ui.theme.ModeAccentSea
import com.example.ui.theme.NodeBoolOrange
import com.example.ui.theme.ScaleHandleBlue
import com.example.ui.theme.ScaleHandleRed
import com.example.ui.theme.SeaFloorDeep
import com.example.ui.theme.SeaFloorLight
import com.example.ui.theme.SeaSurfaceBright
import com.example.ui.theme.SeaWaterDeep
import com.example.ui.theme.SeaWaterTop
import com.example.ui.theme.SteamVaporWhite
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfacePanel
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

@Composable
fun GroundsScreen(
  groundsState: GroundsPhysicsState,
  groundsLayer: GroundsLayer = GroundsLayer.INGROUNDS,
  viewedLayer: GroundsLayer = groundsLayer,
  vehicleParts: List<VehiclePart>,
  components: List<CircuitComponent>,
  placingComponent: CircuitComponent?,
  onUiPlacerPressed: (String, Boolean) -> Unit,
  onUpdateUiPlacementRect: (String, Float?, Float?, Float?, Float?) -> Unit,
  onFinishPlacement: () -> Unit,
  onRespawn: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val density = LocalDensity.current
  val pxPerUnit = with(density) { 26.dp.toPx() }
  val uiPlacers = remember(components) { components.filter { it.type == ComponentType.UI_PLACER } }
  val screenUis = remember(components) { components.filter { it.type == ComponentType.SCREEN_UI } }
  val partsById = remember(vehicleParts) { vehicleParts.associateBy { it.id } }
  val bgParts = remember(vehicleParts) { vehicleParts.filter { it.buildLayer == 2 } }
  val fgParts = remember(vehicleParts) { vehicleParts.filter { it.buildLayer == 1 } }
  val isSea = viewedLayer == GroundsLayer.SEA
  val isHuedOut = viewedLayer != groundsLayer
  val vehicleAlpha = if (isHuedOut) 0.34f else 1f

  // Reusable draw objects to eliminate per-frame GC churn
  val dirtPath = remember { Path() }
  val grassBandPath = remember { Path() }
  val grassTopPath = remember { Path() }
  val scratchPartPath = remember { Path() }
  val trajectoryPath = remember { Path() }
  val seaWaveFillPath = remember { Path() }
  val seaWaveTopPath = remember { Path() }
  val seaFloorPath = remember { Path() }
  val trajectoryDash = remember { PathEffect.dashPathEffect(floatArrayOf(8f, 7f), 0f) }

  BoxWithConstraints(
    modifier = modifier.fillMaxSize().background(GroundsSkyTop).testTag("grounds_screen"),
  ) {
    val screenW = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
    val screenH = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
    val groundBaselineY = screenH * 0.68f
    val skyBrush = remember {
      Brush.verticalGradient(colors = listOf(GroundsSkyTop, GroundsSkyHorizon))
    }
    val dirtBrush = remember(screenH, pxPerUnit) {
      Brush.verticalGradient(
        colors = listOf(GroundsDirtLight, GroundsDirtDeep),
        startY = groundBaselineY - pxPerUnit * 2f,
        endY = screenH,
      )
    }
    val seaWaterBrush = remember(screenH, groundBaselineY) {
      Brush.verticalGradient(
        colors = listOf(SeaWaterTop.copy(alpha = 0.72f), SeaWaterDeep.copy(alpha = 0.92f)),
        startY = groundBaselineY - pxPerUnit * 1.5f,
        endY = screenH,
      )
    }
    val seaFloorBrush = remember(screenH, pxPerUnit) {
      Brush.verticalGradient(
        colors = listOf(SeaFloorLight, SeaFloorDeep),
        startY = groundBaselineY + pxPerUnit * 18f,
        endY = screenH,
      )
    }

    // 1. Infinite 2D Volumetric Grounds / Sea & Free-Will Multi-Body Canvas
    Canvas(modifier = Modifier.fillMaxSize().testTag("grounds_canvas")) {
      // Sky background (cached brush)
      drawRect(brush = skyBrush, size = size)

      val camX = groundsState.vehicleX
      val baselineY = if (isSea) size.height * 0.56f else size.height * 0.68f
      fun worldToScreenX(wx: Float): Float = size.width * 0.5f + (wx - camX) * pxPerUnit
      fun worldToScreenY(wy: Float): Float = baselineY - wy * pxPerUnit
      fun worldToScreen(wx: Float, wy: Float): Offset = Offset(worldToScreenX(wx), worldToScreenY(wy))

      val visibleHalfUnits = (size.width * 0.5f) / pxPerUnit + 4f
      val minVisibleX = camX - visibleHalfUnits
      val maxVisibleX = camX + visibleHalfUnits

      if (isSea) {
        // Sea floor terrain behind deep water
        seaFloorPath.reset()
        val floorStep = 1.0f
        var fx = floor(minVisibleX) - 1f
        var firstFloor = true
        while (fx <= maxVisibleX + 2f) {
          val sx = worldToScreenX(fx)
          val sy = worldToScreenY(GroundsPhysicsEngine.seaFloorHeightAt(fx))
          if (firstFloor) {
            seaFloorPath.moveTo(sx, size.height)
            seaFloorPath.lineTo(sx, sy)
            firstFloor = false
          } else {
            seaFloorPath.lineTo(sx, sy)
          }
          fx += floorStep
        }
        seaFloorPath.lineTo(worldToScreenX(fx), size.height)
        seaFloorPath.close()
        drawPath(path = seaFloorPath, brush = seaFloorBrush)
      } else {
      // Chunk-cached Volumetric Terrain Strip (only processes chunks strictly in view)
      val visibleChunks = GroundsPhysicsEngine.getTerrainChunksInView(minVisibleX, maxVisibleX)
      val samplePoints = ArrayList<Pair<Float, Float>>(visibleChunks.size * 34)
      for (chunkIdx in visibleChunks.indices) {
        val chunk = visibleChunks[chunkIdx]
        val startI = if (chunkIdx == 0) 0 else 1
        for (i in startI until chunk.heights.size) {
          val wx = chunk.startX + i * chunk.stepX
          if (wx < minVisibleX - 1f || wx > maxVisibleX + 1f) continue
          samplePoints.add(wx to chunk.heights[i])
        }
      }

      if (samplePoints.size >= 2) {
        dirtPath.reset()
        grassBandPath.reset()
        grassTopPath.reset()

        var lastSX = 0f
        for (i in samplePoints.indices) {
          val (wx, h) = samplePoints[i]
          val sx = worldToScreenX(wx)
          val sy = worldToScreenY(h)
          if (i == 0) {
            dirtPath.moveTo(sx, size.height)
            dirtPath.lineTo(sx, sy)
            grassBandPath.moveTo(sx, sy)
            grassTopPath.moveTo(sx, sy)
          } else {
            dirtPath.lineTo(sx, sy)
            grassBandPath.lineTo(sx, sy)
            grassTopPath.lineTo(sx, sy)
          }
          lastSX = sx
        }
        dirtPath.lineTo(lastSX, size.height)
        dirtPath.close()

        for (i in samplePoints.indices.reversed()) {
          val (wx, h) = samplePoints[i]
          grassBandPath.lineTo(worldToScreenX(wx), worldToScreenY(h - GroundsPhysicsEngine.GRASS_THICKNESS))
        }
        grassBandPath.close()

        drawPath(path = dirtPath, brush = dirtBrush)

        // Cached in-view pebbles sampled directly from chunk array
        val pebbleColor = GroundsDirtPebble.copy(alpha = 0.62f)
        for (chunk in visibleChunks) {
          val cStart = floor(chunk.startX).toInt()
          val cEnd = ceil(chunk.endX).toInt()
          var cellX = cStart and 1.inv()
          while (cellX < cEnd) {
            val wx = cellX + 0.5f
            if (wx in minVisibleX..maxVisibleX) {
              val hIdx = (((wx - chunk.startX) / chunk.stepX).toInt()).coerceIn(0, chunk.heights.lastIndex)
              val surfaceH = chunk.heights[hIdx]
              for (layer in 1..2) {
                val hash = ((cellX * 73856093) xor (layer * 19349663))
                val rx = ((hash and 0xFF) / 255f) - 0.5f
                val ry = (((hash ushr 8) and 0xFF) / 255f) * 0.8f + layer * 1.9f
                val radius = 4f + (((hash ushr 16) and 0x7) * 1.2f)
                val py = worldToScreenY(surfaceH - GroundsPhysicsEngine.GRASS_THICKNESS - ry)
                if (py < size.height && py > baselineY - pxPerUnit * 6f) {
                  drawCircle(
                    color = pebbleColor,
                    radius = radius,
                    center = Offset(worldToScreenX(wx + rx), py),
                  )
                }
              }
            }
            cellX += 2
          }
        }

        drawPath(path = grassBandPath, color = GroundsGrassDeep)
        drawPath(path = grassTopPath, color = GroundsGrassBright, style = Stroke(width = 4.2f))
      }

      // 50-Width Spawn Baseplate [-25f, +25f] (Layer 1 Ingrounds only)
      val bpLeftX = -GroundsPhysicsEngine.BASEPLATE_HALF_WIDTH
      val bpRightX = GroundsPhysicsEngine.BASEPLATE_HALF_WIDTH
      if (maxVisibleX >= bpLeftX && minVisibleX <= bpRightX) {
        val visibleStart = maxOf(minVisibleX, bpLeftX)
        val visibleEnd = minOf(maxVisibleX, bpRightX)
        val bpTopLeft = worldToScreen(visibleStart, 0f)
        val bpBottomRight = worldToScreen(visibleEnd, -1.6f)
        val bpSize = Size(
          width = (bpBottomRight.x - bpTopLeft.x).coerceAtLeast(1f),
          height = (bpBottomRight.y - bpTopLeft.y).coerceAtLeast(1f),
        )
        drawRect(color = GroundsBaseplate, topLeft = bpTopLeft, size = bpSize)
        drawLine(
          color = GroundsBaseplateTrim,
          start = Offset(bpTopLeft.x, bpTopLeft.y),
          end = Offset(bpTopLeft.x + bpSize.width, bpTopLeft.y),
          strokeWidth = 5f,
        )
        var seam = -25f
        while (seam <= 25f) {
          if (seam in visibleStart..visibleEnd) {
            val sx = worldToScreenX(seam)
            drawLine(
              color = if (seam == 0f) ModeAccentGrounds.copy(alpha = 0.7f) else GroundsBaseplateTrim.copy(alpha = 0.45f),
              start = Offset(sx, bpTopLeft.y),
              end = Offset(sx, bpBottomRight.y),
              strokeWidth = if (seam == 0f) 3f else 1.5f,
            )
          }
          seam += 5f
        }
      }
      }

      // Trajectory preview arc when moving
      if (groundsState.trajectoryPoints.isNotEmpty() && groundsState.speed > 0.6f) {
        trajectoryPath.reset()
        val startPt = worldToScreen(groundsState.vehicleX, groundsState.vehicleY + groundsState.comLocalY)
        trajectoryPath.moveTo(startPt.x, startPt.y)
        for ((tx, ty) in groundsState.trajectoryPoints) {
          val sp = worldToScreen(tx, ty)
          trajectoryPath.lineTo(sp.x, sp.y)
        }
        drawPath(
          path = trajectoryPath,
          color = AccentCyan.copy(alpha = 0.55f),
          style = Stroke(width = 2.4f, pathEffect = trajectoryDash),
        )
        val last = groundsState.trajectoryPoints.last()
        drawCircle(
          color = AccentCyan.copy(alpha = 0.75f),
          radius = 5f,
          center = worldToScreen(last.first, last.second),
        )
      }

      // Live Free-Will Rigid Bodies (culled strictly to camera X view range, with Servo child sub-group rotation)
      if (groundsState.bodies.isNotEmpty()) {
        for (body in groundsState.bodies) {
          if (body.comX < minVisibleX - 14f || body.comX > maxVisibleX + 14f) continue
          val comScreen = worldToScreen(body.comX, body.comY)
          val angleDeg = (-body.angleRad * 180.0 / PI).toFloat()
          val controlledToServo = HashMap<String, com.example.circuit.model.ServoGroupState>()
          for (sState in body.servoStates.values) {
            for (cid in sState.controlledPartIds) {
              controlledToServo[cid] = sState
            }
          }
          withTransform({
            rotate(degrees = angleDeg, pivot = comScreen)
          }) {
            // Draw Layer 2 non-colliding background decor parts behind the primary body
            if (body === groundsState.bodies.firstOrNull() && bgParts.isNotEmpty()) {
              for (bgPart in bgParts) {
                val tl =
                  Offset(
                    x = comScreen.x + (bgPart.gridX - body.comGridX) * pxPerUnit,
                    y = comScreen.y - (body.comGridY - bgPart.gridY) * pxPerUnit,
                  )
                drawVehiclePartVisual(
                  part = bgPart,
                  topLeft = tl,
                  partSize = Size(bgPart.width * pxPerUnit, bgPart.height * pxPerUnit),
                  isSelected = false,
                  wheelAngleRad = body.wheelAngleRad,
                  scratchPath = scratchPartPath,
                  alphaMultiplier = 0.62f * vehicleAlpha,
                  suspensionCompression = groundsState.suspensionCompressions[bgPart.id] ?: 0f,
                )
              }
            }
            // Draw base body parts first
            for (partId in body.partIds) {
              if (partId in controlledToServo) continue
              val part = partsById[partId] ?: continue
              val tl =
                Offset(
                  x = comScreen.x + (part.gridX - body.comGridX) * pxPerUnit,
                  y = comScreen.y - (body.comGridY - part.gridY) * pxPerUnit,
                )
              drawVehiclePartVisual(
                part = part,
                topLeft = tl,
                partSize = Size(part.width * pxPerUnit, part.height * pxPerUnit),
                isSelected = false,
                wheelAngleRad = body.wheelAngleRad,
                scratchPath = scratchPartPath,
                partHeat = body.partHeat[partId] ?: 0f,
                alphaMultiplier = vehicleAlpha,
                suspensionCompression = groundsState.suspensionCompressions[partId] ?: 0f,
              )
              if (isHuedOut) {
                drawRect(
                  color = LayerMismatchHue.copy(alpha = 0.24f),
                  topLeft = tl,
                  size = Size(part.width * pxPerUnit, part.height * pxPerUnit),
                )
              }
            }
            // Draw Servo-controlled welded child groups rotated around each Servo pivot
            for (sState in body.servoStates.values) {
              val servoPart = partsById[sState.servoPartId] ?: continue
              val pivotScreen =
                Offset(
                  x = comScreen.x + (servoPart.centerX - body.comGridX) * pxPerUnit,
                  y = comScreen.y - (body.comGridY - servoPart.centerY) * pxPerUnit,
                )
              val servoDeg = Math.toDegrees(sState.currentAngleRad.toDouble()).toFloat()
              withTransform({
                rotate(degrees = servoDeg, pivot = pivotScreen)
              }) {
                for (cid in sState.controlledPartIds) {
                  val part = partsById[cid] ?: continue
                  val tl =
                    Offset(
                      x = comScreen.x + (part.gridX - body.comGridX) * pxPerUnit,
                      y = comScreen.y - (body.comGridY - part.gridY) * pxPerUnit,
                    )
                  drawVehiclePartVisual(
                    part = part,
                    topLeft = tl,
                    partSize = Size(part.width * pxPerUnit, part.height * pxPerUnit),
                    isSelected = false,
                    wheelAngleRad = body.wheelAngleRad,
                    scratchPath = scratchPartPath,
                    partHeat = body.partHeat[cid] ?: 0f,
                    alphaMultiplier = vehicleAlpha,
                    suspensionCompression = groundsState.suspensionCompressions[cid] ?: 0f,
                  )
                  if (isHuedOut) {
                    drawRect(
                      color = LayerMismatchHue.copy(alpha = 0.24f),
                      topLeft = tl,
                      size = Size(part.width * pxPerUnit, part.height * pxPerUnit),
                    )
                  }
                }
              }
            }
          }
        }
      } else if (vehicleParts.isNotEmpty()) {
        // First-frame fallback before first physics tick emits bodies
        val props = GroundsPhysicsEngine.computeMassProperties(fgParts.ifEmpty { vehicleParts })
        val comScreen = worldToScreen(groundsState.vehicleX, groundsState.vehicleY + props.comLocalY)
        val angleDeg = (-groundsState.angleRad * 180.0 / PI).toFloat()
        withTransform({
          rotate(degrees = angleDeg, pivot = comScreen)
        }) {
          for (part in bgParts + fgParts) {
            val tl =
              Offset(
                x = comScreen.x + (part.gridX - props.comGridX) * pxPerUnit,
                y = comScreen.y - (props.comGridY - part.gridY) * pxPerUnit,
              )
            drawVehiclePartVisual(
              part = part,
              topLeft = tl,
              partSize = Size(part.width * pxPerUnit, part.height * pxPerUnit),
              isSelected = false,
              wheelAngleRad = groundsState.wheelAngleRad,
              scratchPath = scratchPartPath,
              alphaMultiplier = (if (part.buildLayer == 2) 0.62f else 1f) * vehicleAlpha,
            )
            if (isHuedOut) {
              drawRect(
                color = LayerMismatchHue.copy(alpha = 0.24f),
                topLeft = tl,
                size = Size(part.width * pxPerUnit, part.height * pxPerUnit),
              )
            }
          }
        }
      }

      // Live VFX particles (Ionex blue trail, underwater evaporated steam, and evenly spaced bubbles)
      for (p in groundsState.vfxParticles) {
        val lifeFrac = (1f - p.ageSec / p.maxAgeSec).coerceIn(0f, 1f)
        val sp = worldToScreen(p.x, p.y)
        val rPx = (p.radius * pxPerUnit).coerceAtLeast(2f)
        val alphaScale = if (isHuedOut) 0.35f else 1f
        when (p.kind) {
          GroundsParticleKind.ION_TRAIL -> {
            drawCircle(
              color = IonTrailBlue.copy(alpha = lifeFrac * 0.42f * alphaScale),
              radius = rPx * 1.45f,
              center = sp,
            )
            drawCircle(
              color = IonTrailCore.copy(alpha = lifeFrac * 0.92f * alphaScale),
              radius = rPx * 0.7f,
              center = sp,
            )
          }
          GroundsParticleKind.STEAM -> {
            if (isSea) {
              drawCircle(
                color = SteamVaporWhite.copy(alpha = lifeFrac * 0.48f),
                radius = rPx,
                center = sp,
              )
            }
          }
          GroundsParticleKind.BUBBLE -> {
            if (isSea) {
              drawCircle(
                color = BubbleOutlineCyan.copy(alpha = lifeFrac * 0.16f),
                radius = rPx,
                center = sp,
              )
              drawCircle(
                color = BubbleOutlineCyan.copy(alpha = lifeFrac * 0.85f),
                radius = rPx,
                center = sp,
                style = Stroke(width = 1.6f),
              )
            }
          }
        }
      }

      // Translucent calm ripple-reactive Sea water overlay drawn in front of submerged hulls
      if (isSea) {
        seaWaveFillPath.reset()
        seaWaveTopPath.reset()
        val waveStep = 0.55f
        var wx = floor(minVisibleX) - 1f
        var firstWave = true
        while (wx <= maxVisibleX + 2f) {
          val sx = worldToScreenX(wx)
          val sy =
            worldToScreenY(
              GroundsPhysicsEngine.seaWaveHeightAt(
                worldX = wx,
                timeSec = groundsState.seaTimeSec,
                ripples = groundsState.seaRipples,
              ),
            )
          if (firstWave) {
            seaWaveFillPath.moveTo(sx, size.height)
            seaWaveFillPath.lineTo(sx, sy)
            seaWaveTopPath.moveTo(sx, sy)
            firstWave = false
          } else {
            seaWaveFillPath.lineTo(sx, sy)
            seaWaveTopPath.lineTo(sx, sy)
          }
          wx += waveStep
        }
        seaWaveFillPath.lineTo(worldToScreenX(wx), size.height)
        seaWaveFillPath.close()
        drawPath(path = seaWaveFillPath, brush = seaWaterBrush)
        drawPath(path = seaWaveTopPath, color = SeaSurfaceBright, style = Stroke(width = 3.8f))
      }
    }

    // 2. Live Runtime HUD Buttons (when NOT in Paused HUD Placement Mode)
    if (placingComponent == null) {
      // Telemetry + Respawn chip at top-right
      Row(
        modifier =
          Modifier
            .align(Alignment.TopEnd)
            .statusBarsPadding()
            .padding(top = 8.dp, end = 12.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(SurfacePanel.copy(alpha = 0.92f))
            .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
            .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        val tiltDeg = (-groundsState.angleRad * 180.0 / PI)
        val balanceLabel =
          when {
            groundsState.wheelCountGrounded == 0 && abs(groundsState.vy) > 0.25f -> "AIR"
            groundsState.isTipping -> "TIPPING"
            else -> "BALANCED"
          }
        val balanceColor =
          when (balanceLabel) {
            "TIPPING" -> NodeBoolOrange
            "AIR" -> AccentCyan
            else -> ActionConfirmGreen
          }
        Column {
          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = balanceLabel,
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
              fontFamily = JetBrainsMonoFontFamily,
              color = balanceColor,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "${formatNumberClean(groundsState.totalMass.toDouble())}kg • ${formatNumberClean(tiltDeg)}°",
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
              fontFamily = JetBrainsMonoFontFamily,
              color = TextSecondary,
            )
          }
          val bodyCountSuffix = if (groundsState.bodies.size > 1) " • ${groundsState.bodies.size} bodies" else ""
          val heatSuffix =
            if (groundsState.maxHeat >= 2f) " • ${formatNumberClean(groundsState.maxHeat.toDouble() + 20.0)}°C"
            else ""
          val buoySuffix =
            if (isSea) " • BUOY:${formatNumberClean(groundsState.buoyancyForce.toDouble())}N"
            else ""
          val forceMag = kotlin.math.hypot(groundsState.netForceX, groundsState.netForceY)
          Text(
            text = "SPD:${formatNumberClean(groundsState.speed.toDouble())} • P:${formatNumberClean(groundsState.momentumMag.toDouble())} • F:${formatNumberClean(forceMag.toDouble())}N$buoySuffix$heatSuffix$bodyCountSuffix",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            fontFamily = JetBrainsMonoFontFamily,
            color = if (groundsState.maxHeat >= 40f) NodeBoolOrange else TextPrimary,
          )
        }
        IconButton(
          onClick = onRespawn,
          modifier = Modifier.size(48.dp).testTag("grounds_respawn_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.RestartAlt,
            contentDescription = if (isSea) "Respawn on Sea" else "Respawn on Baseplate",
            tint = if (isSea) ModeAccentSea else ModeAccentGrounds,
            modifier = Modifier.size(20.dp),
          )
        }
      }

      if (vehicleParts.isEmpty()) {
        Box(
          modifier =
            Modifier
              .align(Alignment.BottomCenter)
              .padding(bottom = 18.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(SurfacePanel.copy(alpha = 0.9f))
              .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
              .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
          Text(
            text = "No vehicle parts placed yet — switch to Build to craft & wire wheels.",
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
          )
        }
      }

      // Active UI Placer HUD buttons placed on Grounds screen
      uiPlacers.forEach { placer ->
        val wDp = placer.config.uiPlacerWidthDp.coerceIn(48f, 240f)
        val hDp = placer.config.uiPlacerHeightDp.coerceIn(48f, 200f)
        val wPx = with(density) { wDp.dp.toPx() }
        val hPx = with(density) { hDp.dp.toPx() }
        val leftPx = (placer.config.uiPlacerX * screenW - wPx * 0.5f).coerceIn(0f, (screenW - wPx).coerceAtLeast(0f))
        val topPx = (placer.config.uiPlacerY * screenH - hPx * 0.5f).coerceIn(0f, (screenH - hPx).coerceAtLeast(0f))
        val active = placer.runtime.uiButtonActive

        Box(
          modifier =
            Modifier
              .offset { IntOffset(leftPx.roundToInt(), topPx.roundToInt()) }
              .size(width = wDp.dp, height = hDp.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(
                if (active) ActionConfirmGreen.copy(alpha = 0.28f)
                else SurfacePanel.copy(alpha = 0.86f),
              )
              .border(
                width = if (active) 2.dp else 1.5.dp,
                color = if (active) ActionConfirmGreen else NodeBoolOrange.copy(alpha = 0.85f),
                shape = RoundedCornerShape(14.dp),
              )
              .pointerInput(placer.id) {
                detectTapGestures(
                  onPress = {
                    onUiPlacerPressed(placer.id, true)
                    tryAwaitRelease()
                    onUiPlacerPressed(placer.id, false)
                  },
                )
              }
              .padding(6.dp)
              .testTag("hud_ui_placer_${placer.id}"),
          contentAlignment = Alignment.Center,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = placer.config.uiPlacerLabel.ifBlank { "BTN" },
              style = MaterialTheme.typography.labelLarge,
              fontFamily = JetBrainsMonoFontFamily,
              color = if (active) ActionConfirmGreen else TextPrimary,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = if (placer.config.uiPlacerHoldable) "HOLD" else (if (active) "ON" else "TGL"),
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
              color = if (active) ActionConfirmGreen else TextMuted,
            )
          }
        }
      }

      // Live Screen UI HUD readouts placed on Grounds screen
      screenUis.forEach { sui ->
        val wDp = sui.config.uiPlacerWidthDp.coerceIn(56f, 240f)
        val hDp = sui.config.uiPlacerHeightDp.coerceIn(48f, 200f)
        val wPx = with(density) { wDp.dp.toPx() }
        val hPx = with(density) { hDp.dp.toPx() }
        val leftPx = (sui.config.uiPlacerX * screenW - wPx * 0.5f).coerceIn(0f, (screenW - wPx).coerceAtLeast(0f))
        val topPx = (sui.config.uiPlacerY * screenH - hPx * 0.5f).coerceIn(0f, (screenH - hPx).coerceAtLeast(0f))
        val tintColor =
          resolveHexSignalColor(sui.runtime.inputs["color"])
            ?: hexToComposeColor(sui.config.screenUiDefaultHex, AccentCyan)
        val valueSig = sui.runtime.inputs["value"] ?: SignalValue.Unconnected
        val displayVal = if (valueSig != SignalValue.Unconnected) valueSig.formatShort() else "--"

        Column(
          modifier =
            Modifier
              .offset { IntOffset(leftPx.roundToInt(), topPx.roundToInt()) }
              .size(width = wDp.dp, height = hDp.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(SurfacePanel.copy(alpha = 0.88f))
              .border(1.5.dp, tintColor.copy(alpha = 0.9f), RoundedCornerShape(14.dp))
              .padding(horizontal = 8.dp, vertical = 6.dp)
              .testTag("hud_screen_ui_${sui.id}"),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          Text(
            text = sui.config.uiPlacerLabel.ifBlank { "UI" },
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = TextSecondary,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = displayVal,
            style = MaterialTheme.typography.labelLarge,
            fontFamily = JetBrainsMonoFontFamily,
            color = tintColor,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    } else {
      // 3. PAUSED HUD PLACEMENT MODE (from UI Placer -> Placement button)
      Box(
        modifier =
          Modifier
            .fillMaxSize()
            .background(AmoledBlack.copy(alpha = 0.34f))
            .testTag("ui_placer_placement_overlay"),
      ) {
        // HUD alignment grid
        val gridStepPx = with(density) { 24.dp.toPx() }
        Canvas(modifier = Modifier.fillMaxSize()) {
          var gx = 0f
          var col = 0
          while (gx <= size.width) {
            drawLine(
              color = if (col % 4 == 0) GridMajor else GridMinor.copy(alpha = 0.7f),
              start = Offset(gx, 0f),
              end = Offset(gx, size.height),
              strokeWidth = if (col % 4 == 0) 1.4f else 0.8f,
            )
            gx += gridStepPx
            col++
          }
          var gy = 0f
          var row = 0
          while (gy <= size.height) {
            drawLine(
              color = if (row % 4 == 0) GridMajor else GridMinor.copy(alpha = 0.7f),
              start = Offset(0f, gy),
              end = Offset(size.width, gy),
              strokeWidth = if (row % 4 == 0) 1.4f else 0.8f,
            )
            gy += gridStepPx
            row++
          }
        }

        // V2.6: Render all OTHER Logics UI elements with low hue so users can align against each other
        uiPlacers.forEach { other ->
          if (other.id == placingComponent.id) return@forEach
          val owDp = other.config.uiPlacerWidthDp.coerceIn(48f, 240f)
          val ohDp = other.config.uiPlacerHeightDp.coerceIn(48f, 200f)
          val owPx = with(density) { owDp.dp.toPx() }
          val ohPx = with(density) { ohDp.dp.toPx() }
          val oLeft = (other.config.uiPlacerX * screenW - owPx * 0.5f).coerceIn(0f, (screenW - owPx).coerceAtLeast(0f))
          val oTop = (other.config.uiPlacerY * screenH - ohPx * 0.5f).coerceIn(0f, (screenH - ohPx).coerceAtLeast(0f))
          Box(
            modifier =
              Modifier
                .offset { IntOffset(oLeft.roundToInt(), oTop.roundToInt()) }
                .size(width = owDp.dp, height = ohDp.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(LowHueUiSurface.copy(alpha = 0.28f))
                .border(1.2.dp, LowHueUiBorder.copy(alpha = 0.48f), RoundedCornerShape(14.dp))
                .padding(6.dp)
                .testTag("placement_ref_ui_placer_${other.id}"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = other.config.uiPlacerLabel.ifBlank { "BTN" },
              style = MaterialTheme.typography.labelMedium,
              fontFamily = JetBrainsMonoFontFamily,
              color = LowHueUiText.copy(alpha = 0.6f),
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        screenUis.forEach { other ->
          if (other.id == placingComponent.id) return@forEach
          val owDp = other.config.uiPlacerWidthDp.coerceIn(56f, 240f)
          val ohDp = other.config.uiPlacerHeightDp.coerceIn(48f, 200f)
          val owPx = with(density) { owDp.dp.toPx() }
          val ohPx = with(density) { ohDp.dp.toPx() }
          val oLeft = (other.config.uiPlacerX * screenW - owPx * 0.5f).coerceIn(0f, (screenW - owPx).coerceAtLeast(0f))
          val oTop = (other.config.uiPlacerY * screenH - ohPx * 0.5f).coerceIn(0f, (screenH - ohPx).coerceAtLeast(0f))
          Column(
            modifier =
              Modifier
                .offset { IntOffset(oLeft.roundToInt(), oTop.roundToInt()) }
                .size(width = owDp.dp, height = ohDp.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(LowHueUiSurface.copy(alpha = 0.28f))
                .border(1.2.dp, LowHueUiBorder.copy(alpha = 0.48f), RoundedCornerShape(14.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .testTag("placement_ref_screen_ui_${other.id}"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            Text(
              text = other.config.uiPlacerLabel.ifBlank { "UI" },
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
              color = LowHueUiText.copy(alpha = 0.55f),
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "UI",
              style = MaterialTheme.typography.labelMedium,
              fontFamily = JetBrainsMonoFontFamily,
              color = LowHueUiText.copy(alpha = 0.5f),
              fontWeight = FontWeight.Medium,
            )
          }
        }

        // Top-Middle Done Button
        Column(
          modifier =
            Modifier
              .align(Alignment.TopCenter)
              .statusBarsPadding()
              .padding(top = 10.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Row(
            modifier =
              Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(ActionConfirmGreen)
                .border(1.5.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
                .clickable(onClick = onFinishPlacement)
                .padding(horizontal = 22.dp, vertical = 10.dp)
                .testTag("ui_placer_done_button"),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.Check,
              contentDescription = "Done",
              tint = AmoledBlack,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = "Done",
              style = MaterialTheme.typography.titleSmall,
              color = AmoledBlack,
              fontWeight = FontWeight.Bold,
            )
          }
          Text(
            text = "Paused HUD Placement • Drag box to place • Red/Blue arrows to resize",
            style = MaterialTheme.typography.labelSmall,
            color = TextPrimary,
            modifier =
              Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(SurfacePanel.copy(alpha = 0.88f))
                .padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }

        // Target HUD Box + Red Horizontal Arrows + Blue Vertical Arrows
        val latestCfg by rememberUpdatedState(placingComponent.config)
        val wDp = latestCfg.uiPlacerWidthDp.coerceIn(48f, 240f)
        val hDp = latestCfg.uiPlacerHeightDp.coerceIn(48f, 200f)
        val wPx = with(density) { wDp.dp.toPx() }
        val hPx = with(density) { hDp.dp.toPx() }
        val centerX = (latestCfg.uiPlacerX * screenW).coerceIn(wPx * 0.5f, (screenW - wPx * 0.5f).coerceAtLeast(wPx * 0.5f))
        val centerY = (latestCfg.uiPlacerY * screenH).coerceIn(hPx * 0.5f, (screenH - hPx * 0.5f).coerceAtLeast(hPx * 0.5f))
        val leftPx = centerX - wPx * 0.5f
        val topPx = centerY - hPx * 0.5f
        val arrowSizePx = with(density) { 48.dp.toPx() }
        val gapPx = with(density) { 6.dp.toPx() }

        // Draggable button box
        Box(
          modifier =
            Modifier
              .offset { IntOffset(leftPx.roundToInt(), topPx.roundToInt()) }
              .size(width = wDp.dp, height = hDp.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(SurfaceCard.copy(alpha = 0.92f))
              .border(2.dp, AccentCyan, RoundedCornerShape(14.dp))
              .pointerInput(placingComponent.id) {
                detectDragGestures { change, dragAmount ->
                  change.consume()
                  val nx = latestCfg.uiPlacerX + dragAmount.x / screenW
                  val ny = latestCfg.uiPlacerY + dragAmount.y / screenH
                  onUpdateUiPlacementRect(placingComponent.id, nx, ny, null, null)
                }
              }
              .padding(6.dp)
              .testTag("ui_placer_drag_box"),
          contentAlignment = Alignment.Center,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = latestCfg.uiPlacerLabel.ifBlank { "BTN" },
              style = MaterialTheme.typography.labelLarge,
              fontFamily = JetBrainsMonoFontFamily,
              color = AccentCyan,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "${wDp.roundToInt()}×${hDp.roundToInt()}",
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
              fontFamily = JetBrainsMonoFontFamily,
              color = TextSecondary,
            )
          }
        }

        // Left & Right Red Horizontal Resize Arrows (each scales only its own edge)
        PlacementResizeArrow(
          icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
          contentDescription = "Resize Width Left",
          tint = ScaleHandleRed,
          offset = IntOffset((leftPx - arrowSizePx - gapPx).roundToInt(), (centerY - arrowSizePx * 0.5f).roundToInt()),
          testTag = "ui_placer_red_left",
          onDragDelta = { dx, _ ->
            val res =
              computeSingleEdgeUiResize(
                edge = UiResizeEdge.LEFT,
                currentNormX = latestCfg.uiPlacerX,
                currentNormY = latestCfg.uiPlacerY,
                currentWidthDp = latestCfg.uiPlacerWidthDp,
                currentHeightDp = latestCfg.uiPlacerHeightDp,
                deltaPx = dx,
                density = density.density,
                screenWidthPx = screenW,
                screenHeightPx = screenH,
              )
            onUpdateUiPlacementRect(placingComponent.id, res.nextNormX, null, res.nextWidthDp, null)
          },
        )
        PlacementResizeArrow(
          icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
          contentDescription = "Resize Width Right",
          tint = ScaleHandleRed,
          offset = IntOffset((leftPx + wPx + gapPx).roundToInt(), (centerY - arrowSizePx * 0.5f).roundToInt()),
          testTag = "ui_placer_red_right",
          onDragDelta = { dx, _ ->
            val res =
              computeSingleEdgeUiResize(
                edge = UiResizeEdge.RIGHT,
                currentNormX = latestCfg.uiPlacerX,
                currentNormY = latestCfg.uiPlacerY,
                currentWidthDp = latestCfg.uiPlacerWidthDp,
                currentHeightDp = latestCfg.uiPlacerHeightDp,
                deltaPx = dx,
                density = density.density,
                screenWidthPx = screenW,
                screenHeightPx = screenH,
              )
            onUpdateUiPlacementRect(placingComponent.id, res.nextNormX, null, res.nextWidthDp, null)
          },
        )

        // Top & Bottom Blue Vertical Resize Arrows (each scales only its own edge)
        PlacementResizeArrow(
          icon = Icons.Rounded.KeyboardArrowUp,
          contentDescription = "Resize Height Top",
          tint = ScaleHandleBlue,
          offset = IntOffset((centerX - arrowSizePx * 0.5f).roundToInt(), (topPx - arrowSizePx - gapPx).roundToInt()),
          testTag = "ui_placer_blue_top",
          onDragDelta = { _, dy ->
            val res =
              computeSingleEdgeUiResize(
                edge = UiResizeEdge.TOP,
                currentNormX = latestCfg.uiPlacerX,
                currentNormY = latestCfg.uiPlacerY,
                currentWidthDp = latestCfg.uiPlacerWidthDp,
                currentHeightDp = latestCfg.uiPlacerHeightDp,
                deltaPx = dy,
                density = density.density,
                screenWidthPx = screenW,
                screenHeightPx = screenH,
              )
            onUpdateUiPlacementRect(placingComponent.id, null, res.nextNormY, null, res.nextHeightDp)
          },
        )
        PlacementResizeArrow(
          icon = Icons.Rounded.KeyboardArrowDown,
          contentDescription = "Resize Height Bottom",
          tint = ScaleHandleBlue,
          offset = IntOffset((centerX - arrowSizePx * 0.5f).roundToInt(), (topPx + hPx + gapPx).roundToInt()),
          testTag = "ui_placer_blue_bottom",
          onDragDelta = { _, dy ->
            val res =
              computeSingleEdgeUiResize(
                edge = UiResizeEdge.BOTTOM,
                currentNormX = latestCfg.uiPlacerX,
                currentNormY = latestCfg.uiPlacerY,
                currentWidthDp = latestCfg.uiPlacerWidthDp,
                currentHeightDp = latestCfg.uiPlacerHeightDp,
                deltaPx = dy,
                density = density.density,
                screenWidthPx = screenW,
                screenHeightPx = screenH,
              )
            onUpdateUiPlacementRect(placingComponent.id, null, res.nextNormY, null, res.nextHeightDp)
          },
        )
      }
    }
  }
}

enum class UiResizeEdge {
  LEFT,
  RIGHT,
  TOP,
  BOTTOM,
}

data class UiResizeResult(
  val nextNormX: Float,
  val nextNormY: Float,
  val nextWidthDp: Float,
  val nextHeightDp: Float,
)

fun computeSingleEdgeUiResize(
  edge: UiResizeEdge,
  currentNormX: Float,
  currentNormY: Float,
  currentWidthDp: Float,
  currentHeightDp: Float,
  deltaPx: Float,
  density: Float,
  screenWidthPx: Float,
  screenHeightPx: Float,
): UiResizeResult {
  val safeDensity = density.coerceAtLeast(0.5f)
  val deltaDp = deltaPx / safeDensity
  val safeScreenW = screenWidthPx.coerceAtLeast(1f)
  val safeScreenH = screenHeightPx.coerceAtLeast(1f)
  return when (edge) {
    UiResizeEdge.LEFT -> {
      val nextW = (currentWidthDp - deltaDp).coerceIn(48f, 240f)
      val actualGrowthDp = nextW - currentWidthDp
      val shiftPx = -(actualGrowthDp * safeDensity) * 0.5f
      UiResizeResult(
        nextNormX = (currentNormX + shiftPx / safeScreenW).coerceIn(0.04f, 0.96f),
        nextNormY = currentNormY,
        nextWidthDp = nextW,
        nextHeightDp = currentHeightDp,
      )
    }
    UiResizeEdge.RIGHT -> {
      val nextW = (currentWidthDp + deltaDp).coerceIn(48f, 240f)
      val actualGrowthDp = nextW - currentWidthDp
      val shiftPx = (actualGrowthDp * safeDensity) * 0.5f
      UiResizeResult(
        nextNormX = (currentNormX + shiftPx / safeScreenW).coerceIn(0.04f, 0.96f),
        nextNormY = currentNormY,
        nextWidthDp = nextW,
        nextHeightDp = currentHeightDp,
      )
    }
    UiResizeEdge.TOP -> {
      val nextH = (currentHeightDp - deltaDp).coerceIn(48f, 200f)
      val actualGrowthDp = nextH - currentHeightDp
      val shiftPx = -(actualGrowthDp * safeDensity) * 0.5f
      UiResizeResult(
        nextNormX = currentNormX,
        nextNormY = (currentNormY + shiftPx / safeScreenH).coerceIn(0.06f, 0.94f),
        nextWidthDp = currentWidthDp,
        nextHeightDp = nextH,
      )
    }
    UiResizeEdge.BOTTOM -> {
      val nextH = (currentHeightDp + deltaDp).coerceIn(48f, 200f)
      val actualGrowthDp = nextH - currentHeightDp
      val shiftPx = (actualGrowthDp * safeDensity) * 0.5f
      UiResizeResult(
        nextNormX = currentNormX,
        nextNormY = (currentNormY + shiftPx / safeScreenH).coerceIn(0.06f, 0.94f),
        nextWidthDp = currentWidthDp,
        nextHeightDp = nextH,
      )
    }
  }
}

@Composable
private fun PlacementResizeArrow(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  contentDescription: String,
  tint: Color,
  offset: IntOffset,
  testTag: String,
  onDragDelta: (Float, Float) -> Unit,
) {
  val latestOnDrag by rememberUpdatedState(onDragDelta)
  Box(
    modifier =
      Modifier
        .offset { offset }
        .size(48.dp)
        .pointerInput(testTag) {
          detectDragGestures { change, dragAmount ->
            change.consume()
            latestOnDrag(dragAmount.x, dragAmount.y)
          }
        }
        .testTag(testTag),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier =
        Modifier
          .size(30.dp)
          .clip(CircleShape)
          .background(tint)
          .border(1.5.dp, Color.White, CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = Color.White,
        modifier = Modifier.size(20.dp),
      )
    }
  }
}
