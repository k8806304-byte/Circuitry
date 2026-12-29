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
import com.example.circuit.engine.physics.PistonGroupMeta
import com.example.circuit.engine.physics.PrismaticGroupMeta
import com.example.circuit.engine.physics.ServoGroupMeta
import com.example.circuit.model.CircuitComponent
import com.example.circuit.model.ComponentType
import com.example.circuit.model.GroundsLayer
import com.example.circuit.model.GroundsParticleKind
import com.example.circuit.model.GroundsPhysicsState
import com.example.circuit.model.KeybindActionRole
import com.example.circuit.model.KeybindGroup
import com.example.circuit.model.KeybindPlacement
import com.example.circuit.model.PipeConnection
import com.example.circuit.model.PulleyConnection
import com.example.circuit.model.SignalValue
import com.example.circuit.model.VehicleControlMode
import com.example.circuit.model.VehiclePart
import com.example.circuit.model.VehiclePartType
import com.example.circuit.model.VehicleWeld
import com.example.circuit.model.buildKeybindGroups
import com.example.circuit.model.defaultKeybindPlacement
import com.example.circuit.model.formatNumberClean
import com.example.circuit.model.formatShort
import com.example.circuit.model.hexToComposeColor
import com.example.circuit.model.resolveHexSignalColor
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.ActionConfirmGreen
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.BubbleOutlineCyan
import com.example.ui.theme.ClutchViolet
import com.example.ui.theme.EnclosedInteriorTint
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
import com.example.ui.theme.JointPivotTeal
import com.example.ui.theme.LayerMismatchHue
import com.example.ui.theme.LowHueUiBorder
import com.example.ui.theme.LowHueUiSurface
import com.example.ui.theme.LowHueUiText
import com.example.ui.theme.ModeAccentGrounds
import com.example.ui.theme.ModeAccentSea
import com.example.ui.theme.MotorElectricBlue
import com.example.ui.theme.NodeBoolOrange
import com.example.ui.theme.PipeHighlight
import com.example.ui.theme.PipeTeal
import com.example.ui.theme.PneumaticPistonRod
import com.example.ui.theme.PropellerBladeSilver
import com.example.ui.theme.ScaleHandleBlue
import com.example.ui.theme.ScaleHandleRed
import com.example.ui.theme.SeaAbyssBlack
import com.example.ui.theme.SeaFloorDeep
import com.example.ui.theme.SeaFloorLight
import com.example.ui.theme.SeaSurfaceBright
import com.example.ui.theme.SeaWaterDeep
import com.example.ui.theme.SeaWaterTop
import com.example.ui.theme.SeparatorAccentAmber
import com.example.ui.theme.SpringLoadedGold
import com.example.ui.theme.SteamVaporWhite
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfacePanel
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TntCrimson
import com.example.ui.theme.TrackLinkHighlight
import com.example.ui.theme.ValveAmber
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
  vehicleWelds: List<VehicleWeld> = emptyList(),
  vehiclePulleys: List<PulleyConnection> = emptyList(),
  vehiclePipes: List<PipeConnection> = emptyList(),
  components: List<CircuitComponent>,
  placingComponent: CircuitComponent?,
  easyModeEnabled: Boolean = false,
  controlMode: VehicleControlMode =
    if (easyModeEnabled) VehicleControlMode.EASY else VehicleControlMode.STANDARD,
  keybindLayouts: Map<String, KeybindPlacement> = emptyMap(),
  isPlacingKeybinds: Boolean = false,
  selectedKeybindGroupKey: String? = null,
  activeKeybindGroupKeys: Set<String> = emptySet(),
  onKeybindPressed: (String, Boolean) -> Unit = { _, _ -> },
  onSelectKeybindGroup: (String?) -> Unit = {},
  onUpdateKeybindPlacement: (String, KeybindPlacement, Float?, Float?, Float?, Float?) -> Unit = { _, _, _, _, _, _ -> },
  onFinishKeybindPlacement: () -> Unit = {},
  onUiPlacerPressed: (String, Boolean) -> Unit,
  onUpdateUiPlacementRect: (String, Float?, Float?, Float?, Float?) -> Unit,
  onFinishPlacement: () -> Unit,
  onRespawn: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val density = LocalDensity.current
  val pxPerUnit = with(density) { 26.dp.toPx() }
  val hideLogicsUi = controlMode.hideLogicsUi
  val uiPlacers =
    remember(components, hideLogicsUi) {
      if (hideLogicsUi) emptyList()
      else components.filter { it.type == ComponentType.UI_PLACER }
    }
  val screenUis =
    remember(components, hideLogicsUi) {
      if (hideLogicsUi) emptyList()
      else components.filter { it.type == ComponentType.SCREEN_UI }
    }
  val keybindGroups =
    remember(vehicleParts, controlMode) {
      if (controlMode.keybindsEnabled) buildKeybindGroups(vehicleParts, controlMode)
      else emptyList()
    }
  val defaultKeybindPlacements =
    remember(keybindGroups) {
      val roleCounts = mutableMapOf<KeybindActionRole, Int>()
      buildMap<String, KeybindPlacement> {
        for (group in keybindGroups) {
          val idx = roleCounts[group.role] ?: 0
          roleCounts[group.role] = idx + 1
          put(group.groupKey, defaultKeybindPlacement(group, idx))
        }
      }
    }
  val partsById = remember(vehicleParts) { vehicleParts.associateBy { it.id } }
  val bgParts = remember(vehicleParts) { vehicleParts.filter { it.buildLayer == 2 } }
  val fgParts = remember(vehicleParts) { vehicleParts.filter { it.buildLayer == 1 } }
  val clusterByBodyId =
    remember(fgParts, vehicleWelds, groundsState.triggeredSeparatorIds) {
      GroundsPhysicsEngine
        .clusterParts(fgParts, vehicleWelds, groundsState.triggeredSeparatorIds)
        .associateBy { it.bodyId }
    }
  val isSea = viewedLayer == GroundsLayer.SEA
  val isHuedOut = viewedLayer != groundsLayer
  val vehicleAlpha = if (isHuedOut) 0.34f else 1f

  // Reusable draw objects & primitive buffers to eliminate per-frame GC churn
  val dirtPath = remember { Path() }
  val grassBandPath = remember { Path() }
  val grassTopPath = remember { Path() }
  val scratchPartPath = remember { Path() }
  val trajectoryPath = remember { Path() }
  val seaWaveFillPath = remember { Path() }
  val seaWaveTopPath = remember { Path() }
  val seaFloorPath = remember { Path() }
  val terrainBufHolder = remember { object { var xs = FloatArray(512); var ys = FloatArray(512) } }
  val controlledToServoScratch = remember { HashMap<String, com.example.circuit.model.ServoGroupState>(8) }
  val controlledToRevoluteScratch = remember { HashMap<String, ServoGroupMeta>(8) }
  val controlledToPrismaticScratch = remember { HashMap<String, PrismaticGroupMeta>(8) }
  val controlledToPistonScratch = remember { HashMap<String, PistonGroupMeta>(8) }
  val trajectoryDash = remember { PathEffect.dashPathEffect(floatArrayOf(8f, 7f), 0f) }
  val pebbleColor = remember { GroundsDirtPebble.copy(alpha = 0.56f) }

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
      // V2.9: Follow camera tracks both X and Y everywhere (sky, hills, deep ocean abyss)
      val camY = groundsState.vehicleY + groundsState.comLocalY
      val anchorY = size.height * 0.56f
      val baselineY = anchorY
      fun worldToScreenX(wx: Float): Float = size.width * 0.5f + (wx - camX) * pxPerUnit
      fun worldToScreenY(wy: Float): Float = anchorY - (wy - camY) * pxPerUnit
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
      // Chunk-cached Volumetric Terrain Strip using primitive FloatArray buffers (zero Pair allocations)
      val visibleChunks = GroundsPhysicsEngine.getTerrainChunksInView(minVisibleX, maxVisibleX)
      val maxNeeded = visibleChunks.size * 34
      if (terrainBufHolder.xs.size < maxNeeded) {
        terrainBufHolder.xs = FloatArray(maxNeeded + 64)
        terrainBufHolder.ys = FloatArray(maxNeeded + 64)
      }
      val tXs = terrainBufHolder.xs
      val tYs = terrainBufHolder.ys
      var sampleCount = 0
      for (chunkIdx in visibleChunks.indices) {
        val chunk = visibleChunks[chunkIdx]
        val startI = if (chunkIdx == 0) 0 else 1
        for (i in startI until chunk.heights.size) {
          val wx = chunk.startX + i * chunk.stepX
          if (wx < minVisibleX - 1f || wx > maxVisibleX + 1f) continue
          tXs[sampleCount] = wx
          tYs[sampleCount] = chunk.heights[i]
          sampleCount++
        }
      }

      if (sampleCount >= 2) {
        dirtPath.reset()
        grassBandPath.reset()
        grassTopPath.reset()

        var lastSX = 0f
        for (i in 0 until sampleCount) {
          val sx = worldToScreenX(tXs[i])
          val sy = worldToScreenY(tYs[i])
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

        for (i in sampleCount - 1 downTo 0) {
          grassBandPath.lineTo(worldToScreenX(tXs[i]), worldToScreenY(tYs[i] - GroundsPhysicsEngine.GRASS_THICKNESS))
        }
        grassBandPath.close()

        drawPath(path = dirtPath, brush = dirtBrush)

        // Lightweight in-view pebbles (reduced stride for smooth low-end frame rates)
        for (chunk in visibleChunks) {
          val cStart = floor(chunk.startX).toInt()
          val cEnd = ceil(chunk.endX).toInt()
          var cellX = cStart and 3.inv()
          while (cellX < cEnd) {
            val wx = cellX + 0.5f
            if (wx in minVisibleX..maxVisibleX) {
              val hIdx = (((wx - chunk.startX) / chunk.stepX).toInt()).coerceIn(0, chunk.heights.lastIndex)
              val surfaceH = chunk.heights[hIdx]
              val hash = (cellX * 73856093) xor 19349663
              val rx = ((hash and 0xFF) / 255f) - 0.5f
              val ry = (((hash ushr 8) and 0xFF) / 255f) * 1.6f + 1.4f
              val radius = 4.5f + (((hash ushr 16) and 0x7) * 1.2f)
              val py = worldToScreenY(surfaceH - GroundsPhysicsEngine.GRASS_THICKNESS - ry)
              if (py < size.height && py > baselineY - pxPerUnit * 6f) {
                drawCircle(
                  color = pebbleColor,
                  radius = radius,
                  center = Offset(worldToScreenX(wx + rx), py),
                )
              }
            }
            cellX += 4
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

      // Live Free-Will Rigid Bodies (with Servo, Revolute, Prismatic sub-groups + Auto Layer 2 + Pulleys)
      if (groundsState.bodies.isNotEmpty()) {
        for (body in groundsState.bodies) {
          if (body.comX < minVisibleX - 14f || body.comX > maxVisibleX + 14f) continue
          val comScreen = worldToScreen(body.comX, body.comY)
          val angleDeg = (-body.angleRad * 180.0 / PI).toFloat()
          val cluster = clusterByBodyId[body.bodyId]
          controlledToServoScratch.clear()
          if (body.servoStates.isNotEmpty()) {
            for (sState in body.servoStates.values) {
              for (cid in sState.controlledPartIds) {
                controlledToServoScratch[cid] = sState
              }
            }
          }
          controlledToRevoluteScratch.clear()
          if (cluster != null && cluster.revoluteGroups.isNotEmpty()) {
            for (rMeta in cluster.revoluteGroups) {
              for (cid in rMeta.controlledPartIds) {
                controlledToRevoluteScratch[cid] = rMeta
              }
            }
          }
          controlledToPrismaticScratch.clear()
          if (cluster != null && cluster.prismaticGroups.isNotEmpty()) {
            for (pMeta in cluster.prismaticGroups) {
              for (cid in pMeta.controlledPartIds) {
                controlledToPrismaticScratch[cid] = pMeta
              }
            }
          }
          controlledToPistonScratch.clear()
          if (cluster != null && cluster.pistonGroups.isNotEmpty()) {
            for (pstMeta in cluster.pistonGroups) {
              for (cid in pstMeta.controlledPartIds) {
                controlledToPistonScratch[cid] = pstMeta
              }
            }
          }
          val controlledToServo = controlledToServoScratch
          val controlledToRevolute = controlledToRevoluteScratch
          val controlledToPrismatic = controlledToPrismaticScratch
          val controlledToPiston = controlledToPistonScratch

          withTransform({
            rotate(degrees = angleDeg, pivot = comScreen)
          }) {
            // Draw any legacy Layer 2 parts behind the primary body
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
            // Draw base body parts (not controlled by Servo / Revolute / Prismatic joints)
            for (partId in body.partIds) {
              if (partId in groundsState.brokenPartIds) continue
              if (partId in controlledToServo || partId in controlledToRevolute || partId in controlledToPrismatic) continue
              val part = partsById[partId] ?: continue
              val pstMeta = controlledToPiston[partId]
              val pstExt = if (pstMeta != null) groundsState.pistonExtensions[pstMeta.pistonPartId] ?: 0f else 0f
              val tl =
                Offset(
                  x = comScreen.x + (part.gridX - body.comGridX + (pstMeta?.topDirGridX ?: 0f) * pstExt) * pxPerUnit,
                  y = comScreen.y - (body.comGridY - part.gridY) * pxPerUnit + (pstMeta?.topDirGridY ?: 0f) * pstExt * pxPerUnit,
                )
              val prisRatio =
                if (part.type == VehiclePartType.PRISMATIC_JOINT) {
                  val maxS = cluster?.prismaticGroups?.find { it.jointPartId == partId }?.maxStroke ?: 0.5f
                  (body.prismaticOffsets[partId] ?: 0f) / maxS.coerceAtLeast(0.1f)
                } else {
                  0f
                }
              val pRatio =
                when (part.type) {
                  VehiclePartType.AIR_BAG, VehiclePartType.AIR_TANK ->
                    ((groundsState.partAirStored[partId] ?: 0f) / part.airCapacity.coerceAtLeast(1f)).coerceIn(0f, 1.4f)
                  VehiclePartType.PRESSURE_METER ->
                    ((groundsState.partPressurePsu[partId] ?: 0f) / 100f).coerceIn(0f, 1f)
                  else -> 0f
                }
              val dRatio =
                ((groundsState.partDurability[partId] ?: part.durability) / part.durability.coerceAtLeast(1f)).coerceIn(0f, 1f)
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
                casterFlipDir = body.casterFlipDir[partId] ?: 1f,
                clutchEngaged = groundsState.clutchEngagedByPart[partId] ?: part.clutchEngaged,
                rotationalSupply = body.rotationalSupplyByPart[partId] ?: 0f,
                showAutoLayer2Backing = true,
                flywheelAngleRad = body.flywheelAnglesRad[partId] ?: 0f,
                propellerAngleRad = body.propellerAnglesRad[partId] ?: 0f,
                prismaticOffsetRatio = prisRatio,
                pistonExtension = groundsState.pistonExtensions[partId] ?: 0f,
                springExtension = groundsState.springExtensions[partId] ?: 0f,
                valveOpen = groundsState.valveOpenByPart[partId] ?: part.valveOpen,
                pressureRatio = pRatio,
                durabilityRatio = dRatio,
                reliefValveOpen = groundsState.reliefValveOpenByPart[partId] == true,
                flowPercent = groundsState.flowPercentByPart[partId] ?: part.flowPercent,
                gasOutputActive = (groundsState.gasOutputActiveThrust[partId] ?: 0f) > 0.5f,
                rpmValue =
                  if (part.type == VehiclePartType.TACHOMETER) {
                    groundsState.rotationalRpmByPart[part.tachometerTargetId] ?: 0f
                  } else {
                    groundsState.rotationalRpmByPart[partId] ?: 0f
                  },
              )
              if (isHuedOut) {
                drawRect(
                  color = LayerMismatchHue.copy(alpha = 0.24f),
                  topLeft = tl,
                  size = Size(part.width * pxPerUnit, part.height * pxPerUnit),
                )
              }
            }
            // Draw Prismatic-only child groups translated along slide axis
            if (cluster != null) {
              for (pMeta in cluster.prismaticGroups) {
                val offset = body.prismaticOffsets[pMeta.jointPartId] ?: 0f
                val dxPx = pMeta.slideAxisGridX * offset * pxPerUnit
                val dyPx = pMeta.slideAxisGridY * offset * pxPerUnit
                withTransform({
                  translate(left = dxPx, top = dyPx)
                }) {
                  for (cid in pMeta.controlledPartIds) {
                    if (cid in groundsState.brokenPartIds) continue
                    if (cid in controlledToServo || cid in controlledToRevolute) continue
                    val part = partsById[cid] ?: continue
                    val pstMeta = controlledToPiston[cid]
                    val pstExt = if (pstMeta != null) groundsState.pistonExtensions[pstMeta.pistonPartId] ?: 0f else 0f
                    val tl =
                      Offset(
                        x = comScreen.x + (part.gridX - body.comGridX + (pstMeta?.topDirGridX ?: 0f) * pstExt) * pxPerUnit,
                        y = comScreen.y - (body.comGridY - part.gridY) * pxPerUnit + (pstMeta?.topDirGridY ?: 0f) * pstExt * pxPerUnit,
                      )
                    val prisRatio =
                      if (part.type == VehiclePartType.PRISMATIC_JOINT) {
                        val maxS = cluster.prismaticGroups.find { it.jointPartId == cid }?.maxStroke ?: 0.5f
                        (body.prismaticOffsets[cid] ?: 0f) / maxS.coerceAtLeast(0.1f)
                      } else {
                        0f
                      }
                    val pRatio =
                      when (part.type) {
                        VehiclePartType.AIR_BAG, VehiclePartType.AIR_TANK ->
                          ((groundsState.partAirStored[cid] ?: 0f) / part.airCapacity.coerceAtLeast(1f)).coerceIn(0f, 1.4f)
                        VehiclePartType.PRESSURE_METER ->
                          ((groundsState.partPressurePsu[cid] ?: 0f) / 100f).coerceIn(0f, 1f)
                        else -> 0f
                      }
                    val dRatio =
                      ((groundsState.partDurability[cid] ?: part.durability) / part.durability.coerceAtLeast(1f)).coerceIn(0f, 1f)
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
                      casterFlipDir = body.casterFlipDir[cid] ?: 1f,
                      clutchEngaged = groundsState.clutchEngagedByPart[cid] ?: part.clutchEngaged,
                      rotationalSupply = body.rotationalSupplyByPart[cid] ?: 0f,
                      showAutoLayer2Backing = true,
                      flywheelAngleRad = body.flywheelAnglesRad[cid] ?: 0f,
                      propellerAngleRad = body.propellerAnglesRad[cid] ?: 0f,
                      prismaticOffsetRatio = prisRatio,
                      pistonExtension = groundsState.pistonExtensions[cid] ?: 0f,
                      springExtension = groundsState.springExtensions[cid] ?: 0f,
                      valveOpen = groundsState.valveOpenByPart[cid] ?: part.valveOpen,
                      pressureRatio = pRatio,
                      durabilityRatio = dRatio,
                      reliefValveOpen = groundsState.reliefValveOpenByPart[cid] == true,
                      flowPercent = groundsState.flowPercentByPart[cid] ?: part.flowPercent,
                      gasOutputActive = (groundsState.gasOutputActiveThrust[cid] ?: 0f) > 0.5f,
                      rpmValue =
                        if (part.type == VehiclePartType.TACHOMETER) {
                          groundsState.rotationalRpmByPart[part.tachometerTargetId] ?: 0f
                        } else {
                          groundsState.rotationalRpmByPart[cid] ?: 0f
                        },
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
                  if (cid in groundsState.brokenPartIds) continue
                  val part = partsById[cid] ?: continue
                  val pMeta = controlledToPrismatic[cid]
                  val pOff = if (pMeta != null) body.prismaticOffsets[pMeta.jointPartId] ?: 0f else 0f
                  val pstMeta = controlledToPiston[cid]
                  val pstExt = if (pstMeta != null) groundsState.pistonExtensions[pstMeta.pistonPartId] ?: 0f else 0f
                  val tl =
                    Offset(
                      x = comScreen.x + (part.gridX - body.comGridX + (pMeta?.slideAxisGridX ?: 0f) * pOff + (pstMeta?.topDirGridX ?: 0f) * pstExt) * pxPerUnit,
                      y = comScreen.y - (body.comGridY - part.gridY) * pxPerUnit + ((pMeta?.slideAxisGridY ?: 0f) * pOff + (pstMeta?.topDirGridY ?: 0f) * pstExt) * pxPerUnit,
                    )
                  val prisRatio =
                    if (part.type == VehiclePartType.PRISMATIC_JOINT) {
                      val maxS = cluster?.prismaticGroups?.find { it.jointPartId == cid }?.maxStroke ?: 0.5f
                      (body.prismaticOffsets[cid] ?: 0f) / maxS.coerceAtLeast(0.1f)
                    } else {
                      0f
                    }
                  val pRatio =
                    when (part.type) {
                      VehiclePartType.AIR_BAG, VehiclePartType.AIR_TANK ->
                        ((groundsState.partAirStored[cid] ?: 0f) / part.airCapacity.coerceAtLeast(1f)).coerceIn(0f, 1.4f)
                      VehiclePartType.PRESSURE_METER ->
                        ((groundsState.partPressurePsu[cid] ?: 0f) / 100f).coerceIn(0f, 1f)
                      else -> 0f
                    }
                  val dRatio =
                    ((groundsState.partDurability[cid] ?: part.durability) / part.durability.coerceAtLeast(1f)).coerceIn(0f, 1f)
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
                    casterFlipDir = body.casterFlipDir[cid] ?: 1f,
                    clutchEngaged = groundsState.clutchEngagedByPart[cid] ?: part.clutchEngaged,
                    rotationalSupply = body.rotationalSupplyByPart[cid] ?: 0f,
                    showAutoLayer2Backing = true,
                    flywheelAngleRad = body.flywheelAnglesRad[cid] ?: 0f,
                    propellerAngleRad = body.propellerAnglesRad[cid] ?: 0f,
                    prismaticOffsetRatio = prisRatio,
                    pistonExtension = groundsState.pistonExtensions[cid] ?: 0f,
                    springExtension = groundsState.springExtensions[cid] ?: 0f,
                    valveOpen = groundsState.valveOpenByPart[cid] ?: part.valveOpen,
                    pressureRatio = pRatio,
                    durabilityRatio = dRatio,
                    reliefValveOpen = groundsState.reliefValveOpenByPart[cid] == true,
                    flowPercent = groundsState.flowPercentByPart[cid] ?: part.flowPercent,
                    gasOutputActive = (groundsState.gasOutputActiveThrust[cid] ?: 0f) > 0.5f,
                    rpmValue =
                      if (part.type == VehiclePartType.TACHOMETER) {
                        groundsState.rotationalRpmByPart[part.tachometerTargetId] ?: 0f
                      } else {
                        groundsState.rotationalRpmByPart[cid] ?: 0f
                      },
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
            // Draw Revolute Joint free-will child groups rotated around each Revolute pivot
            if (cluster != null) {
              for (rMeta in cluster.revoluteGroups) {
                val pivotScreen =
                  Offset(
                    x = comScreen.x + (rMeta.pivotGridX - body.comGridX) * pxPerUnit,
                    y = comScreen.y - (body.comGridY - rMeta.pivotGridY) * pxPerUnit,
                  )
                val revRad = body.revoluteAnglesRad[rMeta.servoPartId] ?: 0f
                val revDeg = Math.toDegrees(revRad.toDouble()).toFloat()
                withTransform({
                  rotate(degrees = revDeg, pivot = pivotScreen)
                }) {
                  for (cid in rMeta.controlledPartIds) {
                    if (cid in groundsState.brokenPartIds) continue
                    if (cid in controlledToServo) continue
                    val part = partsById[cid] ?: continue
                    val pMeta = controlledToPrismatic[cid]
                    val pOff = if (pMeta != null) body.prismaticOffsets[pMeta.jointPartId] ?: 0f else 0f
                    val pstMeta = controlledToPiston[cid]
                    val pstExt = if (pstMeta != null) groundsState.pistonExtensions[pstMeta.pistonPartId] ?: 0f else 0f
                    val tl =
                      Offset(
                        x = comScreen.x + (part.gridX - body.comGridX + (pMeta?.slideAxisGridX ?: 0f) * pOff + (pstMeta?.topDirGridX ?: 0f) * pstExt) * pxPerUnit,
                        y = comScreen.y - (body.comGridY - part.gridY) * pxPerUnit + ((pMeta?.slideAxisGridY ?: 0f) * pOff + (pstMeta?.topDirGridY ?: 0f) * pstExt) * pxPerUnit,
                      )
                    val prisRatio =
                      if (part.type == VehiclePartType.PRISMATIC_JOINT) {
                        val maxS = cluster.prismaticGroups.find { it.jointPartId == cid }?.maxStroke ?: 0.5f
                        (body.prismaticOffsets[cid] ?: 0f) / maxS.coerceAtLeast(0.1f)
                      } else {
                        0f
                      }
                    val pRatio =
                      when (part.type) {
                        VehiclePartType.AIR_BAG, VehiclePartType.AIR_TANK ->
                          ((groundsState.partAirStored[cid] ?: 0f) / part.airCapacity.coerceAtLeast(1f)).coerceIn(0f, 1.4f)
                        VehiclePartType.PRESSURE_METER ->
                          ((groundsState.partPressurePsu[cid] ?: 0f) / 100f).coerceIn(0f, 1f)
                        else -> 0f
                      }
                    val dRatio =
                      ((groundsState.partDurability[cid] ?: part.durability) / part.durability.coerceAtLeast(1f)).coerceIn(0f, 1f)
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
                      casterFlipDir = body.casterFlipDir[cid] ?: 1f,
                      clutchEngaged = groundsState.clutchEngagedByPart[cid] ?: part.clutchEngaged,
                      rotationalSupply = body.rotationalSupplyByPart[cid] ?: 0f,
                      showAutoLayer2Backing = true,
                      flywheelAngleRad = body.flywheelAnglesRad[cid] ?: 0f,
                      propellerAngleRad = body.propellerAnglesRad[cid] ?: 0f,
                      prismaticOffsetRatio = prisRatio,
                      pistonExtension = groundsState.pistonExtensions[cid] ?: 0f,
                      springExtension = groundsState.springExtensions[cid] ?: 0f,
                      valveOpen = groundsState.valveOpenByPart[cid] ?: part.valveOpen,
                      pressureRatio = pRatio,
                      durabilityRatio = dRatio,
                      reliefValveOpen = groundsState.reliefValveOpenByPart[cid] == true,
                      flowPercent = groundsState.flowPercentByPart[cid] ?: part.flowPercent,
                      gasOutputActive = (groundsState.gasOutputActiveThrust[cid] ?: 0f) > 0.5f,
                      rpmValue =
                        if (part.type == VehiclePartType.TACHOMETER) {
                          groundsState.rotationalRpmByPart[part.tachometerTargetId] ?: 0f
                        } else {
                          groundsState.rotationalRpmByPart[cid] ?: 0f
                        },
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
        }
        // Render rotational Pulley drive belts between world-transformed part centers
        if (vehiclePulleys.isNotEmpty() && groundsState.partWorldCenters.isNotEmpty()) {
          for (pulley in vehiclePulleys) {
            val partA = partsById[pulley.fromPartId] ?: continue
            val partB = partsById[pulley.toPartId] ?: continue
            val wcA = groundsState.partWorldCenters[pulley.fromPartId] ?: continue
            val wcB = groundsState.partWorldCenters[pulley.toPartId] ?: continue
            if (wcA.first < minVisibleX - 14f && wcB.first < minVisibleX - 14f) continue
            if (wcA.first > maxVisibleX + 14f && wcB.first > maxVisibleX + 14f) continue
            drawPulleyBeltPair(
              centerA = worldToScreen(wcA.first, wcA.second),
              centerB = worldToScreen(wcB.first, wcB.second),
              radiusA = partA.pulleyRadius * pxPerUnit * 0.65f,
              radiusB = partB.pulleyRadius * pxPerUnit * 0.65f,
              alphaMultiplier = vehicleAlpha,
            )
          }
        }
        // V2.9: Render pressure Pipes between world-transformed part centers
        if (vehiclePipes.isNotEmpty() && groundsState.partWorldCenters.isNotEmpty()) {
          for (pipe in vehiclePipes) {
            val wcA = groundsState.partWorldCenters[pipe.fromPartId] ?: continue
            val wcB = groundsState.partWorldCenters[pipe.toPartId] ?: continue
            if (pipe.fromPartId in groundsState.brokenPartIds || pipe.toPartId in groundsState.brokenPartIds) continue
            val sA = worldToScreen(wcA.first, wcA.second)
            val sB = worldToScreen(wcB.first, wcB.second)
            drawLine(
              color = PipeTeal.copy(alpha = 0.88f * vehicleAlpha),
              start = sA,
              end = sB,
              strokeWidth = 6.5f,
              cap = androidx.compose.ui.graphics.StrokeCap.Round,
            )
            drawLine(
              color = PipeHighlight.copy(alpha = 0.65f * vehicleAlpha),
              start = sA,
              end = sB,
              strokeWidth = 2.2f,
              cap = androidx.compose.ui.graphics.StrokeCap.Round,
            )
          }
        }
        // V2.9: Subtle airtight detection marks for enclosed vehicle interiors
        if (groundsState.enclosedSpaces.isNotEmpty()) {
          val primaryBody = groundsState.bodies.firstOrNull()
          if (primaryBody != null) {
            val comScreen = worldToScreen(primaryBody.comX, primaryBody.comY)
            val angleDeg = (-primaryBody.angleRad * 180.0 / PI).toFloat()
            withTransform({
              rotate(degrees = angleDeg, pivot = comScreen)
            }) {
              for (space in groundsState.enclosedSpaces) {
                val pRatio = (space.pressurePsu / space.maxSafePsu.coerceAtLeast(1f)).coerceIn(0f, 1.5f)
                val fillTint =
                  if (pRatio > 0.8f) TntCrimson.copy(alpha = 0.16f)
                  else EnclosedInteriorTint.copy(alpha = 0.12f)
                for ((gx, gy) in space.cellCoords) {
                  val tl =
                    Offset(
                      x = comScreen.x + (gx - primaryBody.comGridX) * pxPerUnit,
                      y = comScreen.y - (primaryBody.comGridY - gy) * pxPerUnit,
                    )
                  drawRect(
                    color = fillTint,
                    topLeft = tl,
                    size = Size(pxPerUnit, pxPerUnit),
                  )
                  drawRect(
                    color = EnclosedInteriorTint.copy(alpha = 0.35f),
                    topLeft = tl,
                    size = Size(pxPerUnit, pxPerUnit),
                    style = Stroke(width = 1.2f),
                  )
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
              showAutoLayer2Backing = part.buildLayer == 1,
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

      // Live VFX particles (skip off-screen particles for low-end performance)
      val alphaScale = if (isHuedOut) 0.35f else 1f
      for (p in groundsState.vfxParticles) {
        val spX = worldToScreenX(p.x)
        val rPx = (p.radius * pxPerUnit).coerceAtLeast(2f)
        if (spX < -rPx * 2f || spX > size.width + rPx * 2f) continue
        val spY = worldToScreenY(p.y)
        if (spY < -rPx * 2f || spY > size.height + rPx * 2f) continue
        val lifeFrac = (1f - p.ageSec / p.maxAgeSec).coerceIn(0f, 1f)
        val sp = Offset(spX, spY)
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
          GroundsParticleKind.EXPLOSION -> {
            drawCircle(
              color = TntCrimson.copy(alpha = lifeFrac * 0.72f),
              radius = rPx * 1.15f,
              center = sp,
            )
            drawCircle(
              color = SpringLoadedGold.copy(alpha = lifeFrac * 0.85f),
              radius = rPx * 0.58f,
              center = sp,
            )
          }
          GroundsParticleKind.DEBRIS -> {
            drawRect(
              color = TextSecondary.copy(alpha = lifeFrac * 0.9f),
              topLeft = Offset(sp.x - rPx * 0.5f, sp.y - rPx * 0.5f),
              size = Size(rPx, rPx),
            )
          }
          GroundsParticleKind.SPRING_BURST -> {
            drawCircle(
              color = SpringLoadedGold.copy(alpha = lifeFrac * 0.85f),
              radius = rPx,
              center = sp,
            )
          }
          GroundsParticleKind.AIR_POP -> {
            drawCircle(
              color = SteamVaporWhite.copy(alpha = lifeFrac * 0.52f),
              radius = rPx,
              center = sp,
            )
          }
        }
      }

      // Translucent calm ripple-reactive Sea water overlay (2-vertex flat-line fast path when calm)
      if (isSea) {
        if (groundsState.seaRipples.isEmpty()) {
          val flatY = worldToScreenY(GroundsPhysicsEngine.SEA_SURFACE_Y)
          drawRect(
            brush = seaWaterBrush,
            topLeft = Offset(0f, flatY),
            size = Size(size.width, (size.height - flatY).coerceAtLeast(1f)),
          )
          drawLine(
            color = SeaSurfaceBright,
            start = Offset(0f, flatY),
            end = Offset(size.width, flatY),
            strokeWidth = 3.8f,
          )
        } else {
          seaWaveFillPath.reset()
          seaWaveTopPath.reset()
          val waveStep = 0.75f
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
        // V2.9: Ocean depth & sunlight attenuation darkness overlay (fades to abyss pitch-dark)
        val darkness = (1f - groundsState.lightFactor).coerceIn(0f, 0.92f)
        if (darkness > 0.02f) {
          drawRect(
            color = SeaAbyssBlack.copy(alpha = darkness),
            topLeft = Offset.Zero,
            size = size,
          )
        }
      }
    }

    // 2. Live Runtime HUD Buttons (when NOT in Paused Placement Mode)
    if (placingComponent == null && !isPlacingKeybinds) {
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
            if (isSea) {
              val depthTxt = formatNumberClean(groundsState.depthMeters.toDouble())
              val psuTxt = formatNumberClean(groundsState.ambientWaterPressurePsu.toDouble())
              " • ${depthTxt}m • ${psuTxt} PSU • BUOY:${formatNumberClean(groundsState.buoyancyForce.toDouble())}N"
            } else {
              ""
            }
          val encSuffix =
            if (groundsState.enclosedSpaces.isNotEmpty()) " • ENC:${groundsState.enclosedSpaces.size}" else ""
          val forceMag = kotlin.math.hypot(groundsState.netForceX, groundsState.netForceY)
          Text(
            text = "SPD:${formatNumberClean(groundsState.speed.toDouble())} • P:${formatNumberClean(groundsState.momentumMag.toDouble())} • F:${formatNumberClean(forceMag.toDouble())}N$buoySuffix$encSuffix$heatSuffix$bodyCountSuffix",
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

      // Easy Mode preloaded grouped Keybind runtime buttons
      keybindGroups.forEach { group ->
        val defaultPos = defaultKeybindPlacements[group.groupKey] ?: defaultKeybindPlacement(group)
        val placement = keybindLayouts[group.groupKey] ?: defaultPos
        val wDp = placement.widthDp.coerceIn(48f, 240f)
        val hDp = placement.heightDp.coerceIn(48f, 200f)
        val wPx = with(density) { wDp.dp.toPx() }
        val hPx = with(density) { hDp.dp.toPx() }
        val leftPx = (placement.normX * screenW - wPx * 0.5f).coerceIn(0f, (screenW - wPx).coerceAtLeast(0f))
        val topPx = (placement.normY * screenH - hPx * 0.5f).coerceIn(0f, (screenH - hPx).coerceAtLeast(0f))
        val active = group.groupKey in activeKeybindGroupKeys
        val accent = keybindAccentColor(group.role)
        val roleSubLabel = keybindRoleSubLabel(group.role)

        Box(
          modifier =
            Modifier
              .offset { IntOffset(leftPx.roundToInt(), topPx.roundToInt()) }
              .size(width = wDp.dp, height = hDp.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(if (active) accent.copy(alpha = 0.30f) else SurfacePanel.copy(alpha = 0.88f))
              .border(
                width = if (active) 2.dp else 1.5.dp,
                color = if (active) accent else accent.copy(alpha = 0.72f),
                shape = RoundedCornerShape(14.dp),
              )
              .pointerInput(group.groupKey) {
                detectTapGestures(
                  onPress = {
                    onKeybindPressed(group.groupKey, true)
                    tryAwaitRelease()
                    onKeybindPressed(group.groupKey, false)
                  },
                )
              }
              .padding(6.dp)
              .testTag("hud_keybind_${group.groupKey}"),
          contentAlignment = Alignment.Center,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = group.keyLabel,
              style = MaterialTheme.typography.labelLarge,
              fontFamily = JetBrainsMonoFontFamily,
              color = if (active) accent else TextPrimary,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = roleSubLabel,
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
              color = if (active) accent else TextMuted,
              maxLines = 1,
            )
          }
        }
      }
    } else if (isPlacingKeybinds) {
      // 2b. PAUSED EASY MODE KEYBINDS PLACEMENT MODE (drag to move, red/blue single-edge resize, hover name + tag)
      Box(
        modifier =
          Modifier
            .fillMaxSize()
            .background(AmoledBlack.copy(alpha = 0.36f))
            .pointerInput(Unit) {
              detectTapGestures(onTap = { onSelectKeybindGroup(null) })
            }
            .testTag("keybinds_placement_overlay"),
      ) {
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
                .clickable(onClick = onFinishKeybindPlacement)
                .padding(horizontal = 22.dp, vertical = 10.dp)
                .testTag("keybinds_done_button"),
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
            text = "Keybinds Placement • Tap to select • Drag to move • Red/Blue arrows to resize",
            style = MaterialTheme.typography.labelSmall,
            color = TextPrimary,
            modifier =
              Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(SurfacePanel.copy(alpha = 0.88f))
                .padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }

        if (keybindGroups.isEmpty()) {
          Box(
            modifier =
              Modifier
                .align(Alignment.Center)
                .clip(RoundedCornerShape(14.dp))
                .background(SurfacePanel.copy(alpha = 0.92f))
                .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp),
          ) {
            Text(
              text = "Add controllable parts (Wheel, Tracks, Ionex, Propeller, Separator, Motor, Clutch, Piston, Valve, Spring) in Build to preload keybinds.",
              style = MaterialTheme.typography.labelMedium,
              color = TextSecondary,
            )
          }
        }

        // Draw unselected keybinds first (low hue), then selected keybind with handles + hovering name & tag pill
        val unselectedGroups = keybindGroups.filter { it.groupKey != selectedKeybindGroupKey }
        unselectedGroups.forEach { group ->
          val defaultPos = defaultKeybindPlacements[group.groupKey] ?: defaultKeybindPlacement(group)
          val placement = keybindLayouts[group.groupKey] ?: defaultPos
          val wDp = placement.widthDp.coerceIn(48f, 240f)
          val hDp = placement.heightDp.coerceIn(48f, 200f)
          val wPx = with(density) { wDp.dp.toPx() }
          val hPx = with(density) { hDp.dp.toPx() }
          val leftPx = (placement.normX * screenW - wPx * 0.5f).coerceIn(0f, (screenW - wPx).coerceAtLeast(0f))
          val topPx = (placement.normY * screenH - hPx * 0.5f).coerceIn(0f, (screenH - hPx).coerceAtLeast(0f))
          Box(
            modifier =
              Modifier
                .offset { IntOffset(leftPx.roundToInt(), topPx.roundToInt()) }
                .size(width = wDp.dp, height = hDp.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(LowHueUiSurface.copy(alpha = 0.42f))
                .border(1.2.dp, LowHueUiBorder.copy(alpha = 0.72f), RoundedCornerShape(14.dp))
                .clickable { onSelectKeybindGroup(group.groupKey) }
                .padding(6.dp)
                .testTag("placement_keybind_${group.groupKey}"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = group.keyLabel,
              style = MaterialTheme.typography.labelMedium,
              fontFamily = JetBrainsMonoFontFamily,
              color = LowHueUiText.copy(alpha = 0.85f),
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        val selectedGroup = keybindGroups.find { it.groupKey == selectedKeybindGroupKey }
        if (selectedGroup != null) {
          val defaultPos = defaultKeybindPlacements[selectedGroup.groupKey] ?: defaultKeybindPlacement(selectedGroup)
          val latestPlacement by rememberUpdatedState(keybindLayouts[selectedGroup.groupKey] ?: defaultPos)
          val wDp = latestPlacement.widthDp.coerceIn(48f, 240f)
          val hDp = latestPlacement.heightDp.coerceIn(48f, 200f)
          val wPx = with(density) { wDp.dp.toPx() }
          val hPx = with(density) { hDp.dp.toPx() }
          val centerX = (latestPlacement.normX * screenW).coerceIn(wPx * 0.5f, (screenW - wPx * 0.5f).coerceAtLeast(wPx * 0.5f))
          val centerY = (latestPlacement.normY * screenH).coerceIn(hPx * 0.5f, (screenH - hPx * 0.5f).coerceAtLeast(hPx * 0.5f))
          val leftPx = centerX - wPx * 0.5f
          val topPx = centerY - hPx * 0.5f
          val arrowSizePx = with(density) { 48.dp.toPx() }
          val gapPx = with(density) { 6.dp.toPx() }
          val accent = keybindAccentColor(selectedGroup.role)

          // Small hovering name + tag(s) pill directly above (or below if near top edge)
          val pillAboveY = (topPx - arrowSizePx - gapPx - with(density) { 26.dp.toPx() })
          val pillY = if (pillAboveY >= 64f) pillAboveY else (topPx + hPx + arrowSizePx + gapPx + 4f)
          val pillX = (centerX - with(density) { 80.dp.toPx() }).coerceIn(8f, (screenW - with(density) { 160.dp.toPx() }).coerceAtLeast(8f))
          Box(
            modifier =
              Modifier
                .offset { IntOffset(pillX.roundToInt(), pillY.roundToInt()) }
                .clip(RoundedCornerShape(8.dp))
                .background(SurfacePanel.copy(alpha = 0.94f))
                .border(1.dp, accent.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 3.dp)
                .testTag("keybind_selected_info_pill"),
          ) {
            Text(
              text = selectedGroup.hoverSummary,
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
              fontFamily = JetBrainsMonoFontFamily,
              color = accent,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          // Draggable selected keybind box
          Box(
            modifier =
              Modifier
                .offset { IntOffset(leftPx.roundToInt(), topPx.roundToInt()) }
                .size(width = wDp.dp, height = hDp.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(SurfaceCard.copy(alpha = 0.94f))
                .border(2.dp, accent, RoundedCornerShape(14.dp))
                .pointerInput(selectedGroup.groupKey) {
                  detectDragGestures { change, dragAmount ->
                    change.consume()
                    val nx = latestPlacement.normX + dragAmount.x / screenW
                    val ny = latestPlacement.normY + dragAmount.y / screenH
                    onUpdateKeybindPlacement(selectedGroup.groupKey, defaultPos, nx, ny, null, null)
                  }
                }
                .padding(6.dp)
                .testTag("keybind_drag_box"),
            contentAlignment = Alignment.Center,
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = selectedGroup.keyLabel,
                style = MaterialTheme.typography.labelLarge,
                fontFamily = JetBrainsMonoFontFamily,
                color = accent,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "${wDp.roundToInt()}×${hDp.roundToInt()}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                fontFamily = JetBrainsMonoFontFamily,
                color = TextSecondary,
              )
            }
          }

          PlacementResizeArrow(
            icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
            contentDescription = "Resize Keybind Left",
            tint = ScaleHandleRed,
            offset = IntOffset((leftPx - arrowSizePx - gapPx).roundToInt(), (centerY - arrowSizePx * 0.5f).roundToInt()),
            testTag = "keybind_red_left",
            onDragDelta = { dx, _ ->
              val res =
                computeSingleEdgeUiResize(
                  edge = UiResizeEdge.LEFT,
                  currentNormX = latestPlacement.normX,
                  currentNormY = latestPlacement.normY,
                  currentWidthDp = latestPlacement.widthDp,
                  currentHeightDp = latestPlacement.heightDp,
                  deltaPx = dx,
                  density = density.density,
                  screenWidthPx = screenW,
                  screenHeightPx = screenH,
                )
              onUpdateKeybindPlacement(selectedGroup.groupKey, defaultPos, res.nextNormX, null, res.nextWidthDp, null)
            },
          )
          PlacementResizeArrow(
            icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = "Resize Keybind Right",
            tint = ScaleHandleRed,
            offset = IntOffset((leftPx + wPx + gapPx).roundToInt(), (centerY - arrowSizePx * 0.5f).roundToInt()),
            testTag = "keybind_red_right",
            onDragDelta = { dx, _ ->
              val res =
                computeSingleEdgeUiResize(
                  edge = UiResizeEdge.RIGHT,
                  currentNormX = latestPlacement.normX,
                  currentNormY = latestPlacement.normY,
                  currentWidthDp = latestPlacement.widthDp,
                  currentHeightDp = latestPlacement.heightDp,
                  deltaPx = dx,
                  density = density.density,
                  screenWidthPx = screenW,
                  screenHeightPx = screenH,
                )
              onUpdateKeybindPlacement(selectedGroup.groupKey, defaultPos, res.nextNormX, null, res.nextWidthDp, null)
            },
          )
          PlacementResizeArrow(
            icon = Icons.Rounded.KeyboardArrowUp,
            contentDescription = "Resize Keybind Top",
            tint = ScaleHandleBlue,
            offset = IntOffset((centerX - arrowSizePx * 0.5f).roundToInt(), (topPx - arrowSizePx - gapPx).roundToInt()),
            testTag = "keybind_blue_top",
            onDragDelta = { _, dy ->
              val res =
                computeSingleEdgeUiResize(
                  edge = UiResizeEdge.TOP,
                  currentNormX = latestPlacement.normX,
                  currentNormY = latestPlacement.normY,
                  currentWidthDp = latestPlacement.widthDp,
                  currentHeightDp = latestPlacement.heightDp,
                  deltaPx = dy,
                  density = density.density,
                  screenWidthPx = screenW,
                  screenHeightPx = screenH,
                )
              onUpdateKeybindPlacement(selectedGroup.groupKey, defaultPos, null, res.nextNormY, null, res.nextHeightDp)
            },
          )
          PlacementResizeArrow(
            icon = Icons.Rounded.KeyboardArrowDown,
            contentDescription = "Resize Keybind Bottom",
            tint = ScaleHandleBlue,
            offset = IntOffset((centerX - arrowSizePx * 0.5f).roundToInt(), (topPx + hPx + gapPx).roundToInt()),
            testTag = "keybind_blue_bottom",
            onDragDelta = { _, dy ->
              val res =
                computeSingleEdgeUiResize(
                  edge = UiResizeEdge.BOTTOM,
                  currentNormX = latestPlacement.normX,
                  currentNormY = latestPlacement.normY,
                  currentWidthDp = latestPlacement.widthDp,
                  currentHeightDp = latestPlacement.heightDp,
                  deltaPx = dy,
                  density = density.density,
                  screenWidthPx = screenW,
                  screenHeightPx = screenH,
                )
              onUpdateKeybindPlacement(selectedGroup.groupKey, defaultPos, null, res.nextNormY, null, res.nextHeightDp)
            },
          )
        }
      }
    } else if (placingComponent != null) {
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

private fun keybindAccentColor(role: KeybindActionRole): Color =
  when (role) {
    KeybindActionRole.WHEEL_REVERSE,
    KeybindActionRole.WHEEL_FORWARD,
    -> ActionConfirmGreen
    KeybindActionRole.TRACK_REVERSE,
    KeybindActionRole.TRACK_FORWARD,
    -> TrackLinkHighlight
    KeybindActionRole.IONEX_THRUST -> IonTrailBlue
    KeybindActionRole.PROPELLER_A,
    KeybindActionRole.PROPELLER_B,
    -> PropellerBladeSilver
    KeybindActionRole.SEPARATOR_TRIGGER -> SeparatorAccentAmber
    KeybindActionRole.MOTOR_RUN -> MotorElectricBlue
    KeybindActionRole.CLUTCH_TOGGLE -> ClutchViolet
    KeybindActionRole.PISTON_PUSH -> PneumaticPistonRod
    KeybindActionRole.VALVE_TOGGLE -> ValveAmber
    KeybindActionRole.SPRING_UNLOAD -> SpringLoadedGold
    KeybindActionRole.SERVO_LEFT,
    KeybindActionRole.SERVO_RIGHT,
    -> JointPivotTeal
    KeybindActionRole.FLOW_INCREASE,
    KeybindActionRole.FLOW_DECREASE,
    KeybindActionRole.GAS_OUTPUT_VENT,
    -> PipeHighlight
  }

private fun keybindRoleSubLabel(role: KeybindActionRole): String =
  when (role) {
    KeybindActionRole.WHEEL_REVERSE, KeybindActionRole.TRACK_REVERSE -> "REV"
    KeybindActionRole.WHEEL_FORWARD, KeybindActionRole.TRACK_FORWARD -> "FWD"
    KeybindActionRole.IONEX_THRUST -> "HOLD"
    KeybindActionRole.PROPELLER_A -> "SPIN A"
    KeybindActionRole.PROPELLER_B -> "SPIN B"
    KeybindActionRole.SEPARATOR_TRIGGER -> "SPLIT"
    KeybindActionRole.MOTOR_RUN -> "RUN"
    KeybindActionRole.CLUTCH_TOGGLE -> "TGL"
    KeybindActionRole.PISTON_PUSH -> "PUSH"
    KeybindActionRole.VALVE_TOGGLE -> "GAS"
    KeybindActionRole.SPRING_UNLOAD -> "UNLOAD"
    KeybindActionRole.SERVO_LEFT -> "LEFT"
    KeybindActionRole.SERVO_RIGHT -> "RIGHT"
    KeybindActionRole.FLOW_INCREASE -> "FLOW+"
    KeybindActionRole.FLOW_DECREASE -> "FLOW-"
    KeybindActionRole.GAS_OUTPUT_VENT -> "VENT"
  }
