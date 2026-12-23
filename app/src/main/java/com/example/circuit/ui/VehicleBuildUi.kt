package com.example.circuit.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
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
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.example.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
  onSelectCategory: (VehicleCategory) -> Unit,
  onSelectPartType: (VehiclePartType) -> Unit,
  onPlacePart: (VehiclePartType, Float, Float) -> Unit,
  onMovePart: (String, Float, Float) -> Unit,
  onSelectPart: (String?) -> Unit,
  onScaleHorizontally: (Float, Boolean) -> Unit,
  onScaleVertically: (Float, Boolean) -> Unit,
  onRotateSelected: () -> Unit,
  onDeleteSelected: () -> Unit,
  onUpdateWheelWedged: (Boolean) -> Unit,
  onPan: (Offset) -> Unit,
  onZoom: (Float) -> Unit,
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

    // 2. Top-Right Compact Configuration Panel
    VehicleConfigCornerPanel(
      selectedPart = selectedPart,
      onRotate = onRotateSelected,
      onDelete = onDeleteSelected,
      onScaleHorizontally = onScaleHorizontally,
      onScaleVertically = onScaleVertically,
      onUpdateWheelWedged = onUpdateWheelWedged,
      modifier = Modifier.align(Alignment.TopEnd),
    )

    // 3. Bottom Build Menu Dock (centered compact tray, reserving bottom-right for global utilities)
    VehicleBuildBottomDock(
      activeCategory = activeCategory,
      selectedPartType = selectedPartType,
      onSelectCategory = onSelectCategory,
      onSelectPartType = onSelectPartType,
      onTrayDragStart = { type, rootPos ->
        trayDragType = type
        trayDragPosRoot = rootPos
      },
      onTrayDragMove = { rootPos -> trayDragPosRoot = rootPos },
      onTrayDragEnd = { type, rootPos ->
        val (gx, gy) = rootToGrid(rootPos)
        // Only drop onto canvas above the bottom dock tray
        if (rootPos.y < canvasOriginRoot.y + canvasSizePx.height - with(density) { 116.dp.toPx() }) {
          onPlacePart(type, gx - type.defaultWidth * 0.5f, gy - type.defaultHeight * 0.5f)
        }
        trayDragType = null
      },
      onTrayDragCancel = { trayDragType = null },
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
  val latestOnTapPart by rememberUpdatedState(onTapPart)
  val latestOnMovePart by rememberUpdatedState(onMovePart)
  val latestOnScaleH by rememberUpdatedState(onScaleHorizontally)
  val latestOnScaleV by rememberUpdatedState(onScaleVertically)
  val latestOnPan by rememberUpdatedState(onPan)
  val latestOnZoom by rememberUpdatedState(onZoom)
  val handleSpacingPx = with(LocalDensity.current) { 20.dp.toPx() }
  val handleHitRadius = with(LocalDensity.current) { 34.dp.toPx() }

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
          awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val ox0 = size.width / 2f + latestCam.x
            val oy0 = size.height * 0.42f + latestCam.y
            val cPx0 = latestCellPx
            val sel0 = latestSelected

            var activeHandle = ActiveScaleHandle.NONE
            var anchorEdge = 0f
            var dragPartId: String? = null
            var dragStartPartPos = 0f to 0f

            if (sel0 != null) {
              val leftX = ox0 + sel0.gridX * cPx0 - handleSpacingPx
              val rightX = ox0 + (sel0.gridX + sel0.width) * cPx0 + handleSpacingPx
              val midY = oy0 + sel0.centerY * cPx0
              val midX = ox0 + sel0.centerX * cPx0
              val topY = oy0 + sel0.gridY * cPx0 - handleSpacingPx
              val botY = oy0 + (sel0.gridY + sel0.height) * cPx0 + handleSpacingPx

              when {
                hypot(down.position.x - leftX, down.position.y - midY) <= handleHitRadius -> {
                  activeHandle = ActiveScaleHandle.RED_LEFT
                  anchorEdge = sel0.gridX + sel0.width
                }
                hypot(down.position.x - rightX, down.position.y - midY) <= handleHitRadius -> {
                  activeHandle = ActiveScaleHandle.RED_RIGHT
                  anchorEdge = sel0.gridX
                }
                hypot(down.position.x - midX, down.position.y - topY) <= handleHitRadius -> {
                  activeHandle = ActiveScaleHandle.BLUE_TOP
                  anchorEdge = sel0.gridY + sel0.height
                }
                hypot(down.position.x - midX, down.position.y - botY) <= handleHitRadius -> {
                  activeHandle = ActiveScaleHandle.BLUE_BOTTOM
                  anchorEdge = sel0.gridY
                }
              }
            }

            if (activeHandle == ActiveScaleHandle.NONE) {
              val wx = (down.position.x - ox0) / cPx0
              val wy = (down.position.y - oy0) / cPx0
              val hit = latestParts.lastOrNull { it.containsPoint(wx, wy, padding = 0.25f) }
              if (hit != null) {
                dragPartId = hit.id
                dragStartPartPos = hit.gridX to hit.gridY
              }
            }

            var movedPastSlop = false
            var wasMultiTouch = false
            var lastCentroid = down.position
            var prevPointerCount = 1

            while (true) {
              val event = awaitPointerEvent()
              val pressed = event.changes.filter { it.pressed }
              if (pressed.isEmpty()) break

              if (pressed.size >= 2) {
                wasMultiTouch = true
                if (prevPointerCount < 2) {
                  lastCentroid = event.calculateCentroid(useCurrent = true)
                  prevPointerCount = pressed.size
                  continue
                }
                val zoomChange = event.calculateZoom()
                val panChange = event.calculatePan()
                if (kotlin.math.abs(zoomChange - 1f) > 0.005f) {
                  latestOnZoom(zoomChange)
                }
                if (panChange != Offset.Zero) {
                  latestOnPan(panChange)
                }
                lastCentroid = event.calculateCentroid(useCurrent = true)
                prevPointerCount = pressed.size
                event.changes.forEach { if (it.positionChanged()) it.consume() }
              } else {
                val primary = pressed.first()
                if (prevPointerCount >= 2) {
                  lastCentroid = primary.position
                  prevPointerCount = 1
                  continue
                }
                prevPointerCount = 1

                if (!movedPastSlop) {
                  val dist = hypot(primary.position.x - down.position.x, primary.position.y - down.position.y)
                  if (dist > viewConfiguration.touchSlop * 0.6f) {
                    movedPastSlop = true
                    lastCentroid = down.position
                  }
                }

                if (movedPastSlop && !wasMultiTouch) {
                  val ox = size.width / 2f + latestCam.x
                  val oy = size.height * 0.42f + latestCam.y
                  val cPx = latestCellPx
                  primary.consume()

                  when (activeHandle) {
                    ActiveScaleHandle.RED_LEFT -> {
                      val ptrWorldX = (primary.position.x + handleSpacingPx - ox) / cPx
                      latestOnScaleH(anchorEdge - ptrWorldX, true)
                    }
                    ActiveScaleHandle.RED_RIGHT -> {
                      val ptrWorldX = (primary.position.x - handleSpacingPx - ox) / cPx
                      latestOnScaleH(ptrWorldX - anchorEdge, false)
                    }
                    ActiveScaleHandle.BLUE_TOP -> {
                      val ptrWorldY = (primary.position.y + handleSpacingPx - oy) / cPx
                      latestOnScaleV(anchorEdge - ptrWorldY, true)
                    }
                    ActiveScaleHandle.BLUE_BOTTOM -> {
                      val ptrWorldY = (primary.position.y - handleSpacingPx - oy) / cPx
                      latestOnScaleV(ptrWorldY - anchorEdge, false)
                    }
                    ActiveScaleHandle.NONE -> {
                      val movingId = dragPartId
                      if (movingId != null) {
                        val dxGrid = (primary.position.x - down.position.x) / cPx
                        val dyGrid = (primary.position.y - down.position.y) / cPx
                        latestOnMovePart(movingId, dragStartPartPos.first + dxGrid, dragStartPartPos.second + dyGrid)
                      } else {
                        val delta = primary.position - lastCentroid
                        if (delta != Offset.Zero) {
                          latestOnPan(delta)
                        }
                      }
                    }
                  }
                  lastCentroid = primary.position
                }
              }
            }

            if (!movedPastSlop && !wasMultiTouch) {
              val wx = (down.position.x - ox0) / cPx0
              val wy = (down.position.y - oy0) / cPx0
              val hit = latestParts.lastOrNull { it.containsPoint(wx, wy, padding = 0.25f) }
              latestOnTapPart(hit?.id)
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

      // 1. Sleek solid tire & rim with no spoke/tread lines
      drawCircle(color = VehicleWheelTire, radius = radius, center = center)
      drawCircle(
        color = if (isSelected) AccentCyan else VehicleWheelTread,
        radius = radius,
        center = center,
        style = Stroke(width = if (isSelected) 2.8f else 1.8f),
      )
      drawCircle(color = VehicleWheelRim.copy(alpha = 0.28f), radius = radius * 0.56f, center = center)
      drawCircle(color = VehicleWheelRim, radius = radius * 0.20f, center = center)

      // 2. Pure opaque half-block OR wedged cap on top — completely hides the wheel behind it
      val capLeft = topLeft.x
      val capTop = topLeft.y
      val capW = partSize.width
      val capH = partSize.height * 0.52f
      val strokeColor = if (isSelected) AccentCyan else VehicleBlockStroke
      val strokeWidth = if (isSelected) 2.6f else 1.5f

      if (part.wedged) {
        val wedgePath = Path()
        val facingRight = ((part.rotationSteps % 2) + 2) % 2 == 0
        if (facingRight) {
          wedgePath.moveTo(capLeft, capTop + capH)
          wedgePath.lineTo(capLeft + capW, capTop + capH)
          wedgePath.lineTo(capLeft, capTop)
        } else {
          wedgePath.moveTo(capLeft, capTop + capH)
          wedgePath.lineTo(capLeft + capW, capTop + capH)
          wedgePath.lineTo(capLeft + capW, capTop)
        }
        wedgePath.close()
        drawPath(path = wedgePath, color = VehicleWheelFender)
        drawPath(path = wedgePath, color = strokeColor, style = Stroke(width = strokeWidth))
      } else {
        val fenderTopLeft = Offset(capLeft, capTop)
        val fenderSize = Size(capW, capH)
        drawRoundRect(
          color = VehicleWheelFender,
          topLeft = fenderTopLeft,
          size = fenderSize,
          cornerRadius = CornerRadius(4f),
        )
        drawRoundRect(
          color = strokeColor,
          topLeft = fenderTopLeft,
          size = fenderSize,
          cornerRadius = CornerRadius(4f),
          style = Stroke(width = strokeWidth),
        )
      }
    }
  }
}

@Composable
private fun VehicleConfigCornerPanel(
  selectedPart: VehiclePart?,
  onRotate: () -> Unit,
  onDelete: () -> Unit,
  onScaleHorizontally: (Float, Boolean) -> Unit,
  onScaleVertically: (Float, Boolean) -> Unit,
  onUpdateWheelWedged: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .statusBarsPadding()
        .padding(top = 8.dp, end = 10.dp)
        .width(196.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(SurfacePanel.copy(alpha = 0.94f))
        .border(
          1.dp,
          if (selectedPart != null) ModeAccentBuild.copy(alpha = 0.65f) else BorderSubtle,
          RoundedCornerShape(12.dp),
        )
        .padding(horizontal = 8.dp, vertical = 6.dp)
        .testTag("vehicle_config_panel"),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = selectedPart?.type?.displayName ?: "Configuration",
          style = MaterialTheme.typography.labelMedium,
          color = TextPrimary,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (selectedPart != null) {
          val tagSuffix =
            if (selectedPart.hasConnections && selectedPart.tag.isNotBlank()) " • #${selectedPart.tag}"
            else ""
          Text(
            text = "${String.format(java.util.Locale.US, "%.1f", selectedPart.mass)}kg$tagSuffix",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            fontFamily = JetBrainsMonoFontFamily,
            color = TextSecondary,
            maxLines = 1,
          )
        }
      }
      if (selectedPart != null) {
        Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
          IconButton(
            onClick = onRotate,
            modifier = Modifier.size(48.dp).testTag("config_vehicle_rotate_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.RotateRight,
              contentDescription = stringResource(R.string.action_rotate),
              tint = ActionRotateBlue,
              modifier = Modifier.size(18.dp),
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
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }

    if (selectedPart != null) {
      if (selectedPart.type.uniformScale) {
        CompactConfigSlider(
          label = "Size",
          value = selectedPart.width,
          valueRange = selectedPart.type.minSize..selectedPart.type.maxSize,
          steps = 3,
          valueText = "${selectedPart.width.toInt()}x${selectedPart.height.toInt()}",
          accent = ModeAccentBuild,
          testTag = "config_wheel_size_slider",
          onValueChange = { onScaleHorizontally(it, false) },
        )
      } else {
        CompactConfigSlider(
          label = "W",
          value = selectedPart.width,
          valueRange = selectedPart.type.minSize..selectedPart.type.maxSize,
          steps = 0,
          valueText = String.format(java.util.Locale.US, "%.1f", selectedPart.width),
          accent = ScaleHandleRed,
          testTag = "config_part_width_slider",
          onValueChange = { onScaleHorizontally(it, false) },
        )
        CompactConfigSlider(
          label = "H",
          value = selectedPart.height,
          valueRange = selectedPart.type.minSize..selectedPart.type.maxSize,
          steps = 0,
          valueText = String.format(java.util.Locale.US, "%.1f", selectedPart.height),
          accent = ScaleHandleBlue,
          testTag = "config_part_height_slider",
          onValueChange = { onScaleVertically(it, false) },
        )
      }

      if (selectedPart.type.hasWheelConfig) {
        // Wedged fill-up checkbox (true/false)
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .clip(RoundedCornerShape(8.dp))
              .background(SurfaceCard)
              .clickable { onUpdateWheelWedged(!selectedPart.wedged) }
              .padding(horizontal = 8.dp, vertical = 4.dp)
              .testTag("config_wheel_wedged_toggle"),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Wedged",
            style = MaterialTheme.typography.labelMedium,
            color = TextPrimary,
            fontWeight = FontWeight.SemiBold,
          )
          Box(
            modifier =
              Modifier
                .size(20.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(if (selectedPart.wedged) ActionConfirmGreen else AmoledBlack)
                .border(
                  1.5.dp,
                  if (selectedPart.wedged) ActionConfirmGreen else BorderSubtle,
                  RoundedCornerShape(5.dp),
                ),
            contentAlignment = Alignment.Center,
          ) {
            if (selectedPart.wedged) {
              Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Wedged Enabled",
                tint = AmoledBlack,
                modifier = Modifier.size(14.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CompactConfigSlider(
  label: String,
  value: Float,
  valueRange: ClosedFloatingPointRange<Float>,
  steps: Int,
  valueText: String,
  accent: Color,
  testTag: String,
  onValueChange: (Float) -> Unit,
) {
  Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(0.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
        color = TextSecondary,
        fontWeight = FontWeight.SemiBold,
      )
      Text(
        text = valueText,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
        fontFamily = JetBrainsMonoFontFamily,
        color = accent,
        fontWeight = FontWeight.Bold,
      )
    }
    Slider(
      value = value.coerceIn(valueRange.start, valueRange.endInclusive),
      onValueChange = onValueChange,
      valueRange = valueRange,
      steps = steps,
      colors =
        SliderDefaults.colors(
          thumbColor = accent,
          activeTrackColor = accent,
          inactiveTrackColor = SurfaceCard,
        ),
      modifier = Modifier.fillMaxWidth().height(26.dp).testTag(testTag),
    )
  }
}

@Composable
private fun VehicleBuildBottomDock(
  activeCategory: VehicleCategory,
  selectedPartType: VehiclePartType,
  onSelectCategory: (VehicleCategory) -> Unit,
  onSelectPartType: (VehiclePartType) -> Unit,
  onTrayDragStart: (VehiclePartType, Offset) -> Unit,
  onTrayDragMove: (Offset) -> Unit,
  onTrayDragEnd: (VehiclePartType, Offset) -> Unit,
  onTrayDragCancel: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val scrollState = rememberScrollState()
  val latestOnSelectPart by rememberUpdatedState(onSelectPartType)
  val latestOnDragStart by rememberUpdatedState(onTrayDragStart)
  val latestOnDragMove by rememberUpdatedState(onTrayDragMove)
  val latestOnDragEnd by rememberUpdatedState(onTrayDragEnd)
  val latestOnDragCancel by rememberUpdatedState(onTrayDragCancel)

  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(start = 12.dp, end = 176.dp, top = 4.dp, bottom = 6.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // Categories tabs flush on top of Build Tray
    Row(
      modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
      horizontalArrangement = Arrangement.Start,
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
    }

    // Constant-height tray
    val items = remember(activeCategory) { VehiclePartType.entries.filter { it.category == activeCategory } }
    Row(
      modifier =
        Modifier
          .widthIn(max = 460.dp)
          .fillMaxWidth()
          .height(78.dp)
          .clip(RoundedCornerShape(topStart = 0.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp))
          .background(SurfacePanel)
          .border(1.dp, BorderSubtle, RoundedCornerShape(topStart = 0.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp))
          .horizontalScroll(scrollState)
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
                awaitEachGesture {
                  val down = awaitFirstDown(requireUnconsumed = false)
                  var dragging = false
                  var latestRoot = tilePosRoot + down.position
                  var cancelled = false

                  while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id }
                    if (change == null || !change.pressed) {
                      break
                    }
                    latestRoot = tilePosRoot + change.position
                    val dx = change.position.x - down.position.x
                    val dy = change.position.y - down.position.y
                    if (!dragging) {
                      val dist = hypot(dx, dy)
                      if (dist > viewConfiguration.touchSlop * 0.5f) {
                        val trayCanScroll = scrollState.canScrollForward || scrollState.canScrollBackward
                        if (!trayCanScroll || dy < -0.35f * kotlin.math.abs(dx) || kotlin.math.abs(dy) > 10f) {
                          dragging = true
                          latestOnSelectPart(partType)
                          change.consume()
                          latestOnDragStart(partType, latestRoot)
                        } else {
                          // User scrolling horizontally inside overflowing tray
                          cancelled = true
                          break
                        }
                      }
                    } else {
                      change.consume()
                      latestOnDragMove(latestRoot)
                    }
                  }

                  if (dragging) {
                    latestOnDragEnd(partType, latestRoot)
                  } else if (!cancelled) {
                    latestOnSelectPart(partType)
                  } else {
                    latestOnDragCancel()
                  }
                }
              }
              .padding(horizontal = 8.dp, vertical = 6.dp)
              .testTag("vehicle_tile_${partType.name.lowercase()}"),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          Text(
            text = partType.shortLabel,
            style = MaterialTheme.typography.titleMedium,
            fontFamily = JetBrainsMonoFontFamily,
            color = if (isSel) ModeAccentBuild else TextPrimary,
            fontWeight = FontWeight.Bold,
          )
          Spacer(Modifier.height(2.dp))
          Text(
            text = partType.displayName,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}
