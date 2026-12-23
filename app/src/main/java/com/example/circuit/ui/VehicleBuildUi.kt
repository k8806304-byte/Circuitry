package com.example.circuit.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.circuit.model.VehicleCategory
import com.example.circuit.model.VehiclePart
import com.example.circuit.model.VehiclePartType
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.ActionConfirmGreen
import com.example.ui.theme.ActionRotateBlue
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.BorderActive
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GridMajor
import com.example.ui.theme.GridMinor
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ModeAccentBuild
import com.example.ui.theme.NodeNumberGreen
import com.example.ui.theme.NodeVectorPurple
import com.example.ui.theme.ScaleHandleBlue
import com.example.ui.theme.ScaleHandleRed
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfacePanel
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VehicleBlockFill
import com.example.ui.theme.VehicleBlockStroke
import com.example.ui.theme.VehicleWedgeFill
import com.example.ui.theme.VehicleWheelFender
import com.example.ui.theme.VehicleWheelRim
import com.example.ui.theme.VehicleWheelTire
import com.example.ui.theme.VehicleWheelTread
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class ActiveScaleHandle {
  NONE,
  RED_LEFT,
  RED_RIGHT,
  BLUE_TOP,
  BLUE_BOTTOM,
}

@Composable
fun VehicleBuildWorkspace(
  parts: List<VehiclePart>,
  selectedPartId: String?,
  activeCategory: VehicleCategory,
  selectedPartType: VehiclePartType,
  cameraOffset: Offset,
  zoom: Float,
  hasUnreadBugReport: Boolean,
  isBugTesterRunning: Boolean,
  onSelectCategory: (VehicleCategory) -> Unit,
  onSelectPartType: (VehiclePartType) -> Unit,
  onPlacePart: (VehiclePartType, Float, Float) -> Unit,
  onMovePart: (String, Float, Float) -> Unit,
  onSelectPart: (String?) -> Unit,
  onScaleHorizontally: (Float, Boolean) -> Unit,
  onScaleVertically: (Float, Boolean) -> Unit,
  onRotateSelected: () -> Unit,
  onDeleteSelected: () -> Unit,
  onUpdateWheelConfig: (Double?, Double?) -> Unit,
  onPan: (Offset) -> Unit,
  onZoom: (Float) -> Unit,
  onOpenManual: () -> Unit,
  onOpenSaves: () -> Unit,
  onOpenBugTester: () -> Unit,
  onOpenUpdateLogs: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val density = LocalDensity.current
  val baseCellPx = with(density) { 42.dp.toPx() }
  val cellPx = (baseCellPx * zoom).coerceIn(22f, 96f)

  var canvasOriginRoot by remember { mutableStateOf(Offset.Zero) }
  var canvasSizePx by remember { mutableStateOf(Size.Zero) }

  // Active tray drag-and-drop ghost in root screen pixels
  var trayDragType by remember { mutableStateOf<VehiclePartType?>(null) }
  var trayDragPosRoot by remember { mutableStateOf(Offset.Zero) }

  fun rootToGrid(rootOffset: Offset): Pair<Float, Float> {
    val localX = rootOffset.x - canvasOriginRoot.x
    val localY = rootOffset.y - canvasOriginRoot.y
    val originX = canvasSizePx.width / 2f + cameraOffset.x
    val originY = canvasSizePx.height * 0.42f + cameraOffset.y
    return ((localX - originX) / cellPx) to ((localY - originY) / cellPx)
  }

  val selectedPart = remember(parts, selectedPartId) { parts.find { it.id == selectedPartId } }

  Box(modifier = modifier.fillMaxSize().background(AmoledBlack)) {
    // 1. Gridded Vehicle Build Canvas
    VehicleBuildCanvas(
      parts = parts,
      selectedPart = selectedPart,
      cameraOffset = cameraOffset,
      cellPx = cellPx,
      trayGhostType = trayDragType,
      trayGhostGrid = trayDragType?.let { rootToGrid(trayDragPosRoot) },
      onBoundsChanged = { rootPos, sz ->
        canvasOriginRoot = rootPos
        canvasSizePx = sz
      },
      onTapPart = onSelectPart,
      onMovePart = onMovePart,
      onScaleHorizontally = onScaleHorizontally,
      onScaleVertically = onScaleVertically,
      onPan = onPan,
      onZoom = onZoom,
    )

    // 2. Top-Right Small Configuration Panel Placeholder
    VehicleConfigCornerPanel(
      selectedPart = selectedPart,
      onRotate = onRotateSelected,
      onDelete = onDeleteSelected,
      onUpdateWheelConfig = onUpdateWheelConfig,
      modifier = Modifier.align(Alignment.TopEnd),
    )

    // 3. Bottom Build Menu Dock (matching Circuitry constant panel & aesthetics)
    VehicleBuildBottomDock(
      activeCategory = activeCategory,
      selectedPartType = selectedPartType,
      hasUnreadBugReport = hasUnreadBugReport,
      isBugTesterRunning = isBugTesterRunning,
      onSelectCategory = onSelectCategory,
      onSelectPartType = onSelectPartType,
      onTrayDragStart = { type, rootPos ->
        trayDragType = type
        trayDragPosRoot = rootPos
      },
      onTrayDragMove = { rootPos -> trayDragPosRoot = rootPos },
      onTrayDragEnd = { type, rootPos ->
        val (gx, gy) = rootToGrid(rootPos)
        // Only drop onto canvas above the bottom dock area
        if (rootPos.y < canvasOriginRoot.y + canvasSizePx.height - with(density) { 170.dp.toPx() }) {
          onPlacePart(type, gx - type.defaultWidth * 0.5f, gy - type.defaultHeight * 0.5f)
        }
        trayDragType = null
      },
      onTrayDragCancel = { trayDragType = null },
      onOpenManual = onOpenManual,
      onOpenSaves = onOpenSaves,
      onOpenBugTester = onOpenBugTester,
      onOpenUpdateLogs = onOpenUpdateLogs,
      modifier = Modifier.align(Alignment.BottomCenter),
    )

    // Floating badge at finger during tray drag
    trayDragType?.let { dragged ->
      val localX = (trayDragPosRoot.x - canvasOriginRoot.x - 42f).roundToInt()
      val localY = (trayDragPosRoot.y - canvasOriginRoot.y - 42f).roundToInt()
      Box(
        modifier =
          Modifier
            .offset { IntOffset(localX, localY) }
            .size(64.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(ModeAccentBuild.copy(alpha = 0.25f))
            .border(1.5.dp, ModeAccentBuild, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = dragged.shortLabel,
          style = MaterialTheme.typography.titleSmall,
          fontFamily = JetBrainsMonoFontFamily,
          color = ModeAccentBuild,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}

@Composable
private fun VehicleBuildCanvas(
  parts: List<VehiclePart>,
  selectedPart: VehiclePart?,
  cameraOffset: Offset,
  cellPx: Float,
  trayGhostType: VehiclePartType?,
  trayGhostGrid: Pair<Float, Float>?,
  onBoundsChanged: (Offset, Size) -> Unit,
  onTapPart: (String?) -> Unit,
  onMovePart: (String, Float, Float) -> Unit,
  onScaleHorizontally: (Float, Boolean) -> Unit,
  onScaleVertically: (Float, Boolean) -> Unit,
  onPan: (Offset) -> Unit,
  onZoom: (Float) -> Unit,
) {
  val latestParts by rememberUpdatedState(parts)
  val latestSelected by rememberUpdatedState(selectedPart)
  val latestCam by rememberUpdatedState(cameraOffset)
  val latestCellPx by rememberUpdatedState(cellPx)
  val handleSpacingPx = with(LocalDensity.current) { 20.dp.toPx() }
  val handleHitRadius = with(LocalDensity.current) { 28.dp.toPx() }

  Canvas(
    modifier =
      Modifier
        .fillMaxSize()
        .onGloballyPositioned { coords ->
          onBoundsChanged(
            coords.positionInRoot(),
            Size(coords.size.width.toFloat(), coords.size.height.toFloat()),
          )
        }
        .pointerInput(Unit) {
          detectTapGestures { pos ->
            val ox = size.width / 2f + latestCam.x
            val oy = size.height * 0.42f + latestCam.y
            val wx = (pos.x - ox) / latestCellPx
            val wy = (pos.y - oy) / latestCellPx
            val hit = latestParts.lastOrNull { it.containsPoint(wx, wy) }
            onTapPart(hit?.id)
          }
        }
        .pointerInput(Unit) {
          var dragPartId: String? = null
          var dragStartPartPos = 0f to 0f
          var dragStartPointer = Offset.Zero
          var activeHandle = ActiveScaleHandle.NONE

          detectDragGestures(
            onDragStart = { startPos ->
              val ox = size.width / 2f + latestCam.x
              val oy = size.height * 0.42f + latestCam.y
              val cPx = latestCellPx
              val sel = latestSelected

              activeHandle = ActiveScaleHandle.NONE
              dragPartId = null

              if (sel != null) {
                val leftX = ox + sel.gridX * cPx - handleSpacingPx
                val rightX = ox + (sel.gridX + sel.width) * cPx + handleSpacingPx
                val midY = oy + sel.centerY * cPx
                val midX = ox + sel.centerX * cPx
                val topY = oy + sel.gridY * cPx - handleSpacingPx
                val botY = oy + (sel.gridY + sel.height) * cPx + handleSpacingPx

                when {
                  hypot(startPos.x - leftX, startPos.y - midY) <= handleHitRadius ->
                    activeHandle = ActiveScaleHandle.RED_LEFT
                  hypot(startPos.x - rightX, startPos.y - midY) <= handleHitRadius ->
                    activeHandle = ActiveScaleHandle.RED_RIGHT
                  hypot(startPos.x - midX, startPos.y - topY) <= handleHitRadius ->
                    activeHandle = ActiveScaleHandle.BLUE_TOP
                  hypot(startPos.x - midX, startPos.y - botY) <= handleHitRadius ->
                    activeHandle = ActiveScaleHandle.BLUE_BOTTOM
                }
              }

              if (activeHandle == ActiveScaleHandle.NONE) {
                val wx = (startPos.x - ox) / cPx
                val wy = (startPos.y - oy) / cPx
                val hit = latestParts.lastOrNull { it.containsPoint(wx, wy) }
                if (hit != null) {
                  // Dragging moves the part without selecting it!
                  dragPartId = hit.id
                  dragStartPartPos = hit.gridX to hit.gridY
                  dragStartPointer = startPos
                }
              }
            },
            onDrag = { change, dragAmount ->
              change.consume()
              val ox = size.width / 2f + latestCam.x
              val oy = size.height * 0.42f + latestCam.y
              val cPx = latestCellPx
              val sel = latestSelected
              when (activeHandle) {
                ActiveScaleHandle.RED_LEFT -> if (sel != null) {
                  val ptrWorldX = (change.position.x + handleSpacingPx - ox) / cPx
                  val anchorX = sel.gridX + sel.width
                  onScaleHorizontally(anchorX - ptrWorldX, true)
                }
                ActiveScaleHandle.RED_RIGHT -> if (sel != null) {
                  val ptrWorldX = (change.position.x - handleSpacingPx - ox) / cPx
                  onScaleHorizontally(ptrWorldX - sel.gridX, false)
                }
                ActiveScaleHandle.BLUE_TOP -> if (sel != null) {
                  val ptrWorldY = (change.position.y + handleSpacingPx - oy) / cPx
                  val anchorY = sel.gridY + sel.height
                  onScaleVertically(anchorY - ptrWorldY, true)
                }
                ActiveScaleHandle.BLUE_BOTTOM -> if (sel != null) {
                  val ptrWorldY = (change.position.y - handleSpacingPx - oy) / cPx
                  onScaleVertically(ptrWorldY - sel.gridY, false)
                }
                ActiveScaleHandle.NONE -> {
                  val movingId = dragPartId
                  if (movingId != null) {
                    val dxGrid = (change.position.x - dragStartPointer.x) / cPx
                    val dyGrid = (change.position.y - dragStartPointer.y) / cPx
                    onMovePart(movingId, dragStartPartPos.first + dxGrid, dragStartPartPos.second + dyGrid)
                  } else {
                    onPan(dragAmount)
                  }
                }
              }
            },
            onDragEnd = {
              dragPartId = null
              activeHandle = ActiveScaleHandle.NONE
            },
            onDragCancel = {
              dragPartId = null
              activeHandle = ActiveScaleHandle.NONE
            },
          )
        }
        .pointerInput(Unit) {
          detectTransformGestures { _, _, zoomChange, _ ->
            if (kotlin.math.abs(zoomChange - 1f) > 0.01f) {
              onZoom(zoomChange)
            }
          }
        }
        .testTag("vehicle_build_canvas"),
  ) {
    val ox = size.width / 2f + cameraOffset.x
    val oy = size.height * 0.42f + cameraOffset.y

    // Draw background grid
    val startCol = kotlin.math.floor(-ox / cellPx).toInt() - 1
    val endCol = kotlin.math.ceil((size.width - ox) / cellPx).toInt() + 1
    val startRow = kotlin.math.floor(-oy / cellPx).toInt() - 1
    val endRow = kotlin.math.ceil((size.height - oy) / cellPx).toInt() + 1

    for (c in startCol..endCol) {
      val x = ox + c * cellPx
      val isMajor = c % 4 == 0
      drawLine(
        color = if (isMajor) GridMajor else GridMinor,
        start = Offset(x, 0f),
        end = Offset(x, size.height),
        strokeWidth = if (c == 0) 2.2f else if (isMajor) 1.3f else 0.7f,
      )
    }
    for (r in startRow..endRow) {
      val y = oy + r * cellPx
      val isMajor = r % 4 == 0
      drawLine(
        color = if (isMajor) GridMajor else GridMinor,
        start = Offset(0f, y),
        end = Offset(size.width, y),
        strokeWidth = if (r == 0) 2.2f else if (isMajor) 1.3f else 0.7f,
      )
    }

    // Draw placed vehicle parts
    for (part in parts) {
      val isSelected = selectedPart?.id == part.id
      val topLeft = Offset(ox + part.gridX * cellPx, oy + part.gridY * cellPx)
      val partSize = Size(part.width * cellPx, part.height * cellPx)
      drawVehiclePartVisual(
        part = part,
        topLeft = topLeft,
        partSize = partSize,
        isSelected = isSelected,
        wheelAngleRad = 0f,
      )
    }

    // Draw tray drag-and-drop preview ghost
    if (trayGhostType != null && trayGhostGrid != null) {
      val snapX = (kotlin.math.round((trayGhostGrid.first - trayGhostType.defaultWidth * 0.5f) * 2f) / 2f)
      val snapY = (kotlin.math.round((trayGhostGrid.second - trayGhostType.defaultHeight * 0.5f) * 2f) / 2f)
      val tl = Offset(ox + snapX * cellPx, oy + snapY * cellPx)
      val sz = Size(trayGhostType.defaultWidth * cellPx, trayGhostType.defaultHeight * cellPx)
      drawRoundRect(
        color = ModeAccentBuild.copy(alpha = 0.20f),
        topLeft = tl,
        size = sz,
        cornerRadius = CornerRadius(6f),
      )
      drawRoundRect(
        color = ModeAccentBuild,
        topLeft = tl,
        size = sz,
        cornerRadius = CornerRadius(6f),
        style = Stroke(width = 2.2f),
      )
    }

    // Selected Part Scale Dots:
    // - Red dots horizontally on opposite sides with spacing
    // - Blue dots on opposite heights (vertical) with spacing
    selectedPart?.let { sel ->
      val leftX = ox + sel.gridX * cellPx - handleSpacingPx
      val rightX = ox + (sel.gridX + sel.width) * cellPx + handleSpacingPx
      val midY = oy + sel.centerY * cellPx
      val midX = ox + sel.centerX * cellPx
      val topY = oy + sel.gridY * cellPx - handleSpacingPx
      val botY = oy + (sel.gridY + sel.height) * cellPx + handleSpacingPx
      val dotRadius = 11f

      // Subtle dashed connectors
      drawLine(ScaleHandleRed.copy(alpha = 0.45f), Offset(leftX, midY), Offset(ox + sel.gridX * cellPx, midY), 1.6f)
      drawLine(ScaleHandleRed.copy(alpha = 0.45f), Offset(rightX, midY), Offset(ox + (sel.gridX + sel.width) * cellPx, midY), 1.6f)
      drawLine(ScaleHandleBlue.copy(alpha = 0.45f), Offset(midX, topY), Offset(midX, oy + sel.gridY * cellPx), 1.6f)
      drawLine(ScaleHandleBlue.copy(alpha = 0.45f), Offset(midX, botY), Offset(midX, oy + (sel.gridY + sel.height) * cellPx), 1.6f)

      // Red horizontal opposite dots
      listOf(Offset(leftX, midY), Offset(rightX, midY)).forEach { pt ->
        drawCircle(color = AmoledBlack, radius = dotRadius + 2.5f, center = pt)
        drawCircle(color = ScaleHandleRed, radius = dotRadius, center = pt)
        drawCircle(color = Color.White, radius = dotRadius, center = pt, style = Stroke(1.6f))
      }

      // Blue vertical opposite dots
      listOf(Offset(midX, topY), Offset(midX, botY)).forEach { pt ->
        drawCircle(color = AmoledBlack, radius = dotRadius + 2.5f, center = pt)
        drawCircle(color = ScaleHandleBlue, radius = dotRadius, center = pt)
        drawCircle(color = Color.White, radius = dotRadius, center = pt, style = Stroke(1.6f))
      }
    }
  }
}

fun DrawScope.drawVehiclePartVisual(
  part: VehiclePart,
  topLeft: Offset,
  partSize: Size,
  isSelected: Boolean,
  wheelAngleRad: Float,
) {
  when (part.type) {
    VehiclePartType.BLOCK_1X1 -> {
      drawRoundRect(
        color = VehicleBlockFill,
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(4f),
      )
      drawRoundRect(
        color = if (isSelected) AccentCyan else VehicleBlockStroke,
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(4f),
        style = Stroke(width = if (isSelected) 2.6f else 1.5f),
      )
      // Subtle bevel cross inside block
      drawRect(
        color = Color.White.copy(alpha = 0.08f),
        topLeft = Offset(topLeft.x + partSize.width * 0.18f, topLeft.y + partSize.height * 0.18f),
        size = Size(partSize.width * 0.64f, partSize.height * 0.64f),
        style = Stroke(width = 1.1f),
      )
    }

    VehiclePartType.WEDGE_1X1 -> {
      val path = Path()
      val x0 = topLeft.x
      val y0 = topLeft.y
      val x1 = topLeft.x + partSize.width
      val y1 = topLeft.y + partSize.height
      when (((part.rotationSteps % 4) + 4) % 4) {
        0 -> {
          // Right-facing slope (bottom-left -> bottom-right -> top-left)
          path.moveTo(x0, y1)
          path.lineTo(x1, y1)
          path.lineTo(x0, y0)
        }
        1 -> {
          // Top-left -> Top-right -> Bottom-left
          path.moveTo(x0, y0)
          path.lineTo(x1, y0)
          path.lineTo(x0, y1)
        }
        2 -> {
          // Top-right -> Bottom-right -> Bottom-left
          path.moveTo(x1, y0)
          path.lineTo(x1, y1)
          path.lineTo(x0, y1)
        }
        else -> {
          // Left-facing slope (Top-right -> Bottom-right -> Top-left)
          path.moveTo(x1, y0)
          path.lineTo(x1, y1)
          path.lineTo(x0, y0)
        }
      }
      path.close()
      drawPath(path = path, color = VehicleWedgeFill)
      drawPath(
        path = path,
        color = if (isSelected) AccentCyan else VehicleBlockStroke,
        style = Stroke(width = if (isSelected) 2.6f else 1.5f),
      )
    }

    VehiclePartType.WHEEL_2X2 -> {
      val radius = minOf(partSize.width, partSize.height) * 0.46f
      val center = Offset(topLeft.x + partSize.width * 0.5f, topLeft.y + partSize.height * 0.5f)

      // 1. Rotating tire & spoke rim
      drawCircle(color = VehicleWheelTire, radius = radius, center = center)
      drawCircle(
        color = if (isSelected) AccentCyan else VehicleWheelTread,
        radius = radius,
        center = center,
        style = Stroke(width = if (isSelected) 3f else 2f),
      )
      drawCircle(color = VehicleWheelRim.copy(alpha = 0.22f), radius = radius * 0.58f, center = center)
      drawCircle(color = VehicleWheelRim, radius = radius * 0.22f, center = center)

      for (i in 0 until 6) {
        val a = wheelAngleRad + (i * PI.toFloat() / 3f)
        val inner = Offset(center.x + cos(a) * radius * 0.22f, center.y + sin(a) * radius * 0.22f)
        val outer = Offset(center.x + cos(a) * radius * 0.88f, center.y + sin(a) * radius * 0.88f)
        drawLine(
          color = VehicleWheelRim.copy(alpha = 0.8f),
          start = inner,
          end = outer,
          strokeWidth = 2.2f,
        )
      }

      // 2. Half-block fender on top overlapping upper half of the wheel
      val fenderTopLeft = Offset(topLeft.x + partSize.width * 0.04f, topLeft.y + partSize.height * 0.02f)
      val fenderSize = Size(partSize.width * 0.92f, partSize.height * 0.50f)
      drawRoundRect(
        color = VehicleWheelFender.copy(alpha = 0.94f),
        topLeft = fenderTopLeft,
        size = fenderSize,
        cornerRadius = CornerRadius(6f),
      )
      drawRoundRect(
        color = if (isSelected) AccentCyan else VehicleBlockStroke,
        topLeft = fenderTopLeft,
        size = fenderSize,
        cornerRadius = CornerRadius(6f),
        style = Stroke(width = if (isSelected) 2.6f else 1.5f),
      )
    }
  }
}

@Composable
private fun VehicleConfigCornerPanel(
  selectedPart: VehiclePart?,
  onRotate: () -> Unit,
  onDelete: () -> Unit,
  onUpdateWheelConfig: (Double?, Double?) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .statusBarsPadding()
        .padding(top = 8.dp, end = 12.dp)
        .widthIn(min = 190.dp, max = 250.dp)
        .clip(RoundedCornerShape(14.dp))
        .background(SurfacePanel.copy(alpha = 0.94f))
        .border(
          1.dp,
          if (selectedPart != null) ModeAccentBuild.copy(alpha = 0.65f) else BorderSubtle,
          RoundedCornerShape(14.dp),
        )
        .padding(10.dp)
        .testTag("vehicle_config_panel"),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = selectedPart?.type?.displayName ?: "Configuration",
          style = MaterialTheme.typography.labelLarge,
          color = TextPrimary,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text =
            if (selectedPart == null) "Tap a part to edit"
            else "${selectedPart.width}x${selectedPart.height} • ${(selectedPart.rotationSteps % 4) * 90}°",
          style = MaterialTheme.typography.labelSmall,
          fontFamily = JetBrainsMonoFontFamily,
          color = TextSecondary,
        )
      }
      if (selectedPart != null) {
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
          IconButton(
            onClick = onRotate,
            modifier = Modifier.size(48.dp).testTag("config_vehicle_rotate_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.RotateRight,
              contentDescription = stringResource(R.string.action_rotate),
              tint = ActionRotateBlue,
              modifier = Modifier.size(20.dp),
            )
          }
          IconButton(
            onClick = onDelete,
            modifier = Modifier.size(48.dp).testTag("config_vehicle_delete_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = stringResource(R.string.action_delete),
              tint = ErrorRed,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }
    }

    if (selectedPart != null) {
      if (selectedPart.type.hasWheelConfig) {
        Column(
          modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp).verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ConnectedValueChanger(
            label = "Speed",
            value = selectedPart.wheelSpeed,
            onValueChanged = { onUpdateWheelConfig(it, null) },
            testTagPrefix = "wheel_speed",
            accentColor = NodeNumberGreen,
            stateKey = selectedPart.id,
            initialStep = 10.0,
          )
          ConnectedValueChanger(
            label = "Torque",
            value = selectedPart.wheelTorque,
            onValueChanged = { onUpdateWheelConfig(null, it.coerceIn(1.0, 200.0)) },
            testTagPrefix = "wheel_torque",
            accentColor = ModeAccentBuild,
            stateKey = selectedPart.id,
            initialStep = 10.0,
          )
        }
      } else {
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .background(SurfaceCard)
              .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
          Text(
            text = "No configs",
            style = MaterialTheme.typography.labelMedium,
            color = TextMuted,
          )
        }
      }
    }
  }
}

@Composable
private fun VehicleBuildBottomDock(
  activeCategory: VehicleCategory,
  selectedPartType: VehiclePartType,
  hasUnreadBugReport: Boolean,
  isBugTesterRunning: Boolean,
  onSelectCategory: (VehicleCategory) -> Unit,
  onSelectPartType: (VehiclePartType) -> Unit,
  onTrayDragStart: (VehiclePartType, Offset) -> Unit,
  onTrayDragMove: (Offset) -> Unit,
  onTrayDragEnd: (VehiclePartType, Offset) -> Unit,
  onTrayDragCancel: () -> Unit,
  onOpenManual: () -> Unit,
  onOpenSaves: () -> Unit,
  onOpenBugTester: () -> Unit,
  onOpenUpdateLogs: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 6.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // Categories tabs flush on top of Build Tray
    Row(
      modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Bottom,
    ) {
      Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (cat in VehicleCategory.entries) {
          val selected = cat == activeCategory
          val icon =
            if (cat == VehicleCategory.STRUCTURE) Icons.Rounded.Construction
            else Icons.Rounded.DirectionsCar
          Row(
            modifier =
              Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                .background(if (selected) SurfacePanel else SurfaceCard.copy(alpha = 0.85f))
                .border(
                  1.dp,
                  if (selected) ModeAccentBuild.copy(alpha = 0.7f) else BorderSubtle,
                  RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
                )
                .clickable { onSelectCategory(cat) }
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .testTag("vehicle_cat_${cat.name.lowercase()}"),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(icon, contentDescription = cat.displayName, tint = if (selected) ModeAccentBuild else TextSecondary, modifier = Modifier.size(18.dp))
            Text(
              text = cat.displayName,
              style = MaterialTheme.typography.labelLarge,
              color = if (selected) ModeAccentBuild else TextSecondary,
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            )
          }
        }
      }

      // Utility shortcuts beside Build tray categories
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        DockUtilityIconButton(
          icon = Icons.AutoMirrored.Rounded.MenuBook,
          contentDescription = stringResource(R.string.tool_manual),
          tint = TextPrimary,
          borderColor = BorderActive,
          testTag = "vehicle_manual_button",
          onClick = onOpenManual,
        )
        DockUtilityIconButton(
          icon = Icons.Rounded.Save,
          contentDescription = stringResource(R.string.tool_saves),
          tint = ActionConfirmGreen,
          borderColor = ActionConfirmGreen.copy(alpha = 0.65f),
          testTag = "vehicle_saves_button",
          onClick = onOpenSaves,
        )
        DockUtilityIconButton(
          icon = Icons.Rounded.BugReport,
          contentDescription = stringResource(R.string.tool_bug_tester),
          tint = if (hasUnreadBugReport) ActionConfirmGreen else if (isBugTesterRunning) AccentCyan else NodeVectorPurple,
          borderColor = NodeVectorPurple.copy(alpha = 0.65f),
          testTag = "vehicle_debugger_button",
          onClick = onOpenBugTester,
        )
        DockUtilityIconButton(
          icon = Icons.Rounded.AutoAwesome,
          contentDescription = "Update Logs",
          tint = AccentCyan,
          borderColor = AccentCyan.copy(alpha = 0.65f),
          testTag = "vehicle_logs_button",
          onClick = onOpenUpdateLogs,
        )
      }
    }

    // Constant-height tray
    val items = remember(activeCategory) { VehiclePartType.entries.filter { it.category == activeCategory } }
    Row(
      modifier =
        Modifier
          .widthIn(max = 620.dp)
          .fillMaxWidth()
          .height(92.dp)
          .clip(RoundedCornerShape(topStart = 0.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp))
          .background(SurfacePanel)
          .border(1.dp, BorderSubtle, RoundedCornerShape(topStart = 0.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp))
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = 10.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      items.forEach { partType ->
        var tilePosRoot by remember { mutableStateOf(Offset.Zero) }
        val isSel = partType == selectedPartType
        Column(
          modifier =
            Modifier
              .width(104.dp)
              .fillMaxHeight()
              .onGloballyPositioned { coords -> tilePosRoot = coords.positionInRoot() }
              .clip(RoundedCornerShape(12.dp))
              .background(if (isSel) ModeAccentBuild.copy(alpha = 0.16f) else SurfaceCard)
              .border(
                width = if (isSel) 1.5.dp else 1.dp,
                color = if (isSel) ModeAccentBuild else BorderSubtle,
                shape = RoundedCornerShape(12.dp),
              )
              .pointerInput(partType) {
                detectTapGestures { onSelectPartType(partType) }
              }
              .pointerInput(partType) {
                var currentRoot = Offset.Zero
                detectDragGestures(
                  onDragStart = { start ->
                    onSelectPartType(partType)
                    currentRoot = tilePosRoot + start
                    onTrayDragStart(partType, currentRoot)
                  },
                  onDrag = { change, dragAmount ->
                    change.consume()
                    currentRoot += dragAmount
                    onTrayDragMove(currentRoot)
                  },
                  onDragEnd = { onTrayDragEnd(partType, currentRoot) },
                  onDragCancel = { onTrayDragCancel() },
                )
              }
              .padding(horizontal = 8.dp, vertical = 6.dp)
              .testTag("vehicle_tile_${partType.name.lowercase()}"),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = partType.shortLabel,
            style = MaterialTheme.typography.titleMedium,
            fontFamily = JetBrainsMonoFontFamily,
            color = if (isSel) ModeAccentBuild else TextPrimary,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = partType.displayName,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = if (partType.uniformScale) "Drag • 1x1..5x5" else "Drag • Free Scale",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = TextMuted,
          )
        }
      }
    }
  }
}

@Composable
private fun DockUtilityIconButton(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  contentDescription: String,
  tint: Color,
  borderColor: Color,
  testTag: String,
  onClick: () -> Unit,
) {
  Box(
    modifier =
      Modifier
        .size(48.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(SurfacePanel)
        .border(1.dp, borderColor, RoundedCornerShape(12.dp))
        .clickable(onClick = onClick)
        .testTag(testTag),
    contentAlignment = Alignment.Center,
  ) {
    Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(20.dp))
  }
}
