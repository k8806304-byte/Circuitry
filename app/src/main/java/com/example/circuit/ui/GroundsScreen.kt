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
import com.example.circuit.engine.GroundsPhysicsEngine
import com.example.circuit.model.CircuitComponent
import com.example.circuit.model.ComponentType
import com.example.circuit.model.GroundsPhysicsState
import com.example.circuit.model.VehiclePart
import com.example.circuit.model.formatNumberClean
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.ActionConfirmGreen
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.BorderSubtle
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
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ModeAccentGrounds
import com.example.ui.theme.NodeBoolOrange
import com.example.ui.theme.ScaleHandleBlue
import com.example.ui.theme.ScaleHandleRed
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

  BoxWithConstraints(
    modifier = modifier.fillMaxSize().background(GroundsSkyTop).testTag("grounds_screen"),
  ) {
    val screenW = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
    val screenH = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

    // 1. Infinite 2D Volumetric Grounds & Vehicle Canvas
    Canvas(modifier = Modifier.fillMaxSize().testTag("grounds_canvas")) {
      // Sky background
      drawRect(
        brush =
          Brush.verticalGradient(
            colors = listOf(GroundsSkyTop, GroundsSkyHorizon),
          ),
        size = size,
      )

      val camX = groundsState.vehicleX
      val groundBaselineY = size.height * 0.68f
      fun worldToScreen(wx: Float, wy: Float): Offset =
        Offset(
          x = size.width * 0.5f + (wx - camX) * pxPerUnit,
          y = groundBaselineY - wy * pxPerUnit,
        )

      val visibleHalfUnits = (size.width * 0.5f) / pxPerUnit + 4f
      val minVisibleX = camX - visibleHalfUnits
      val maxVisibleX = camX + visibleHalfUnits
      val stepX = 0.5f

      // Volumetric Terrain Strip (Grass cap + deep procedural dirt)
      val dirtPath = Path()
      val grassBandPath = Path()
      val grassTopPts = mutableListOf<Offset>()
      val grassBottomPts = mutableListOf<Offset>()

      var wx = floor(minVisibleX / stepX) * stepX
      while (wx <= maxVisibleX + stepX) {
        val h = GroundsPhysicsEngine.terrainHeightAt(wx)
        val topPt = worldToScreen(wx, h)
        val botPt = worldToScreen(wx, h - GroundsPhysicsEngine.GRASS_THICKNESS)
        grassTopPts.add(topPt)
        grassBottomPts.add(botPt)
        wx += stepX
      }

      if (grassTopPts.size >= 2) {
        dirtPath.moveTo(grassTopPts.first().x, size.height)
        grassTopPts.forEach { pt -> dirtPath.lineTo(pt.x, pt.y) }
        dirtPath.lineTo(grassTopPts.last().x, size.height)
        dirtPath.close()

        drawPath(
          path = dirtPath,
          brush =
            Brush.verticalGradient(
              colors = listOf(GroundsDirtLight, GroundsDirtDeep),
              startY = groundBaselineY - pxPerUnit * 2f,
              endY = size.height,
            ),
        )

        // Procedural Dirt Pebbles / Strata for volumetric depth
        val startCell = floor(minVisibleX).toInt()
        val endCell = ceil(maxVisibleX).toInt()
        for (cellX in startCell..endCell) {
          val surfaceH = GroundsPhysicsEngine.terrainHeightAt(cellX + 0.5f)
          for (layer in 1..4) {
            val hash = ((cellX * 73856093) xor (layer * 19349663))
            val rx = ((hash and 0xFF) / 255f) - 0.5f
            val ry = (((hash ushr 8) and 0xFF) / 255f) * 0.65f + layer * 1.15f
            val radius = 3.5f + (((hash ushr 16) and 0x7) * 1.1f)
            val pebblePt = worldToScreen(cellX + 0.5f + rx, surfaceH - GroundsPhysicsEngine.GRASS_THICKNESS - ry)
            if (pebblePt.y < size.height && pebblePt.y > groundBaselineY - pxPerUnit * 6f) {
              drawCircle(
                color = GroundsDirtPebble.copy(alpha = 0.68f),
                radius = radius,
                center = pebblePt,
              )
            }
          }
        }

        // Volumetric Grass Top Cap (rendered cleanly outside [-25, +25] spawn Baseplate)
        grassBandPath.moveTo(grassTopPts.first().x, grassTopPts.first().y)
        grassTopPts.forEach { pt -> grassBandPath.lineTo(pt.x, pt.y) }
        for (i in grassBottomPts.indices.reversed()) {
          grassBandPath.lineTo(grassBottomPts[i].x, grassBottomPts[i].y)
        }
        grassBandPath.close()

        drawPath(path = grassBandPath, color = GroundsGrassDeep)
        for (i in 0 until grassTopPts.size - 1) {
          drawLine(
            color = GroundsGrassBright,
            start = grassTopPts[i],
            end = grassTopPts[i + 1],
            strokeWidth = 4.2f,
          )
        }
      }

      // 50-Width Spawn Baseplate [-25f, +25f]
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
        drawRect(
          color = GroundsBaseplate,
          topLeft = bpTopLeft,
          size = bpSize,
        )
        // Bright engineered Baseplate top trim
        drawLine(
          color = GroundsBaseplateTrim,
          start = Offset(bpTopLeft.x, bpTopLeft.y),
          end = Offset(bpTopLeft.x + bpSize.width, bpTopLeft.y),
          strokeWidth = 5f,
        )
        // Grid seams every 5 units on baseplate
        var seam = -25f
        while (seam <= 25f) {
          if (seam in visibleStart..visibleEnd) {
            val top = worldToScreen(seam, 0f)
            val bot = worldToScreen(seam, -1.6f)
            drawLine(
              color = if (seam == 0f) ModeAccentGrounds.copy(alpha = 0.7f) else GroundsBaseplateTrim.copy(alpha = 0.45f),
              start = top,
              end = bot,
              strokeWidth = if (seam == 0f) 3f else 1.5f,
            )
          }
          seam += 5f
        }
      }

      // Live Vehicle
      if (vehicleParts.isNotEmpty()) {
        var minGX = Float.POSITIVE_INFINITY
        var maxGX = Float.NEGATIVE_INFINITY
        var maxGY = Float.NEGATIVE_INFINITY
        for (p in vehicleParts) {
          minGX = minOf(minGX, p.gridX)
          maxGX = maxOf(maxGX, p.gridX + p.width)
          maxGY = maxOf(maxGY, p.gridY + p.height)
        }
        val centerGridX = (minGX + maxGX) * 0.5f
        val contact = worldToScreen(groundsState.vehicleX, groundsState.vehicleY)
        val angleDeg = (-groundsState.angleRad * 180.0 / PI).toFloat()

        withTransform({
          rotate(degrees = angleDeg, pivot = contact)
        }) {
          for (part in vehicleParts) {
            val tl =
              Offset(
                x = contact.x + (part.gridX - centerGridX) * pxPerUnit,
                y = contact.y - (maxGY - part.gridY) * pxPerUnit,
              )
            val sz = Size(part.width * pxPerUnit, part.height * pxPerUnit)
            drawVehiclePartVisual(
              part = part,
              topLeft = tl,
              partSize = sz,
              isSelected = false,
              wheelAngleRad = groundsState.wheelAngleRad,
            )
          }
        }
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
        val onBaseplate = GroundsPhysicsEngine.isOnBaseplate(groundsState.vehicleX)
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
              text = if (onBaseplate) "BASEPLATE (±25m)" else "INFINITE GROUNDS",
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
              color = if (onBaseplate) ModeAccentGrounds else AccentCyan,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = balanceLabel,
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
              fontFamily = JetBrainsMonoFontFamily,
              color = balanceColor,
              fontWeight = FontWeight.Bold,
            )
          }
          Text(
            text = "X:${formatNumberClean(groundsState.vehicleX.toDouble())}m • V:${formatNumberClean(groundsState.vx.toDouble())} • ${formatNumberClean(groundsState.totalMass.toDouble())}kg • ${formatNumberClean(tiltDeg)}°",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            fontFamily = JetBrainsMonoFontFamily,
            color = TextPrimary,
          )
        }
        IconButton(
          onClick = onRespawn,
          modifier = Modifier.size(48.dp).testTag("grounds_respawn_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.RestartAlt,
            contentDescription = "Respawn on Baseplate",
            tint = ModeAccentGrounds,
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
              text = if (placer.config.uiPlacerToggleable) (if (active) "ON" else "TGL") else "HOLD",
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
              color = if (active) ActionConfirmGreen else TextMuted,
            )
          }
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
