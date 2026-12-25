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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Cable
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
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
import com.example.circuit.engine.physics.VehicleHitboxes
import com.example.circuit.model.BuildToolMode
import com.example.circuit.model.VehicleCategory
import com.example.circuit.model.VehiclePart
import com.example.circuit.model.VehiclePartType
import com.example.circuit.model.VehicleWeld
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.ActionConfirmGreen
import com.example.ui.theme.ActionRotateBlue
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.BorderActive
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GridMajor
import com.example.ui.theme.GridMinor
import com.example.ui.theme.IonTrailBlue
import com.example.ui.theme.IonTrailCore
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ModeAccentBuild
import com.example.ui.theme.NodeBoolOrange
import com.example.ui.theme.NodeNumberGreen
import com.example.ui.theme.NodeVectorPurple
import com.example.ui.theme.ScaleHandleBlue
import com.example.ui.theme.ScaleHandleRed
import com.example.ui.theme.SeparatorAccentAmber
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfacePanel
import com.example.ui.theme.SuspensionCoilMint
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
  activeBuildLayer: Int = 1,
  gridSnap: Float = 1f,
  rotationStepDeg: Float = 90f,
  vehicleWelds: List<VehicleWeld>,
  buildToolMode: BuildToolMode,
  pendingWeldPartId: String?,
  activeCategory: VehicleCategory,
  selectedPartType: VehiclePartType,
  cameraOffset: Offset,
  zoom: Float,
  onSelectCategory: (VehicleCategory) -> Unit,
  onSelectPartType: (VehiclePartType) -> Unit,
  onSelectBuildToolMode: (BuildToolMode) -> Unit,
  onStepGridSnap: (Boolean) -> Unit = {},
  onStepRotationDeg: (Boolean) -> Unit = {},
  onWeldTapPart: (String) -> Unit,
  onWeldTogglePair: (String, String) -> Unit = { _, _ -> },
  onOpenConnectionsForPart: (String) -> Unit = {},
  onPlacePart: (VehiclePartType, Float, Float) -> Unit,
  onMovePart: (String, Float, Float) -> Unit,
  onSelectPart: (String?) -> Unit,
  onScaleHorizontally: (Float, Boolean) -> Unit,
  onScaleVertically: (Float, Boolean) -> Unit,
  onRotateSelected: () -> Unit,
  onSetRotationSteps: (Int) -> Unit = {},
  onDeleteSelected: () -> Unit,
  onUpdateWheelWedged: (Boolean) -> Unit,
  onUpdateWheelFlipWedge: (Boolean) -> Unit,
  onUpdateRadarVision: (Float) -> Unit = {},
  onUpdateSeparatorForce: (Float) -> Unit = {},
  onUpdateSuspensionStiffness: (Float) -> Unit = {},
  onUpdateSuspensionDamping: (Float) -> Unit = {},
  onUpdateIonexThrust: (Float) -> Unit = {},
  onUpdateIonexPower: (Float) -> Unit = {},
  onUpdateIonexKeybind: (String) -> Unit = {},
  onUpdateWheelMaxSpeed: (Float) -> Unit = {},
  onUpdateWheelTorque: (Float) -> Unit = {},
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
      activeBuildLayer = activeBuildLayer,
      gridSnap = gridSnap,
      vehicleWelds = vehicleWelds,
      buildToolMode = buildToolMode,
      pendingWeldPartId = pendingWeldPartId,
      selectedPart = if (buildToolMode == BuildToolMode.WELD) null else selectedPart,
      cameraOffset = cameraOffset,
      cellPx = cellPx,
      trayGhostType = trayDragType,
      trayGhostGrid = trayDragType?.let { rootToGrid(trayDragPosRoot) },
      onBoundsChanged = { rootPos, sz ->
        canvasOriginRoot = rootPos
        canvasSizePx = sz
      },
      onTapPart = { partId ->
        if (buildToolMode == BuildToolMode.WELD) {
          if (partId != null) onWeldTapPart(partId)
        } else {
          // V2.6: Clicking a functional block only selects it; Connections opens from mini icon beside Rotate.
          onSelectPart(partId)
        }
      },
      onWeldTogglePair = onWeldTogglePair,
      onMovePart = onMovePart,
      onScaleHorizontally = onScaleHorizontally,
      onScaleVertically = onScaleVertically,
      onPan = onPan,
      onZoom = onZoom,
    )

    // 1b. Left Vertical Ingrounds Tool Rail (Move / Weld)
    VehicleBuildToolsRail(
      activeToolMode = buildToolMode,
      weldCount = vehicleWelds.size,
      onSelectTool = onSelectBuildToolMode,
      modifier = Modifier.align(Alignment.CenterStart),
    )

    // Subtle status pill when Weld tool is active
    if (buildToolMode == BuildToolMode.WELD) {
      Row(
        modifier =
          Modifier
            .align(Alignment.TopCenter)
            .statusBarsPadding()
            .padding(top = 10.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(SurfacePanel.copy(alpha = 0.94f))
            .border(1.dp, NodeBoolOrange.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("weld_tool_hint_banner"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Rounded.Link,
          contentDescription = null,
          tint = NodeBoolOrange,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text =
            if (pendingWeldPartId == null) "Weld: tap or drag dot to pair"
            else "Weld: tap 2nd part dot to weld / unweld",
          style = MaterialTheme.typography.labelMedium,
          color = TextPrimary,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }

    // 2. Top-Right Grid/Rotation Dropdown beside Configuration Panel
    Row(
      modifier =
        Modifier
          .align(Alignment.TopEnd)
          .statusBarsPadding()
          .padding(top = 8.dp, end = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.Top,
    ) {
      BuildGridRotationDropdown(
        gridSnap = gridSnap,
        rotationStepDeg = rotationStepDeg,
        onStepGridSnap = onStepGridSnap,
        onStepRotationDeg = onStepRotationDeg,
      )
      VehicleConfigCornerPanel(
        selectedPart = selectedPart,
        onRotate = onRotateSelected,
        onOpenConnections = { selectedPart?.let { onOpenConnectionsForPart(it.id) } },
        onDelete = onDeleteSelected,
        onUpdateWheelWedged = onUpdateWheelWedged,
        onUpdateWheelFlipWedge = onUpdateWheelFlipWedge,
        onUpdateRadarVision = onUpdateRadarVision,
        onUpdateSeparatorForce = onUpdateSeparatorForce,
        onUpdateSuspensionStiffness = onUpdateSuspensionStiffness,
        onUpdateSuspensionDamping = onUpdateSuspensionDamping,
        onUpdateIonexThrust = onUpdateIonexThrust,
        onUpdateIonexPower = onUpdateIonexPower,
        onUpdateIonexKeybind = onUpdateIonexKeybind,
        onUpdateWheelMaxSpeed = onUpdateWheelMaxSpeed,
        onUpdateWheelTorque = onUpdateWheelTorque,
      )
    }

    // 3. Bottom Build Menu Dock (centered compact tray, reserving bottom-right for global utilities)
    VehicleBuildBottomDock(
      activeBuildLayer = activeBuildLayer,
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
private fun VehicleBuildToolsRail(
  activeToolMode: BuildToolMode,
  weldCount: Int,
  onSelectTool: (BuildToolMode) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .padding(start = 10.dp)
        .clip(RoundedCornerShape(14.dp))
        .background(SurfacePanel.copy(alpha = 0.94f))
        .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
        .padding(4.dp)
        .testTag("build_tools_rail"),
    verticalArrangement = Arrangement.spacedBy(4.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    BuildToolRailButton(
      selected = activeToolMode == BuildToolMode.MOVE,
      accent = ModeAccentBuild,
      contentDescription = "Move & Select",
      badgeText = null,
      testTag = "build_tool_move",
      onClick = { onSelectTool(BuildToolMode.MOVE) },
      icon = Icons.Rounded.OpenWith,
    )
    BuildToolRailButton(
      selected = activeToolMode == BuildToolMode.WELD,
      accent = NodeBoolOrange,
      contentDescription = "Weld Tool",
      badgeText = if (weldCount > 0) weldCount.toString() else null,
      testTag = "build_tool_weld",
      onClick = { onSelectTool(BuildToolMode.WELD) },
      icon = Icons.Rounded.Link,
    )
  }
}

@Composable
private fun BuildToolRailButton(
  selected: Boolean,
  accent: Color,
  contentDescription: String,
  badgeText: String?,
  testTag: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  onClick: () -> Unit,
) {
  Box(
    modifier =
      Modifier
        .size(48.dp)
        .clip(RoundedCornerShape(11.dp))
        .background(if (selected) accent.copy(alpha = 0.22f) else Color.Transparent)
        .border(
          width = if (selected) 1.4.dp else 0.dp,
          color = if (selected) accent else Color.Transparent,
          shape = RoundedCornerShape(11.dp),
        )
        .clickable(onClick = onClick)
        .testTag(testTag),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = if (selected) accent else TextSecondary,
      modifier = Modifier.size(22.dp),
    )
    if (badgeText != null) {
      Box(
        modifier =
          Modifier
            .align(Alignment.TopEnd)
            .padding(4.dp)
            .clip(CircleShape)
            .background(accent)
            .padding(horizontal = 4.dp, vertical = 1.dp),
      ) {
        Text(
          text = badgeText,
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
          fontFamily = JetBrainsMonoFontFamily,
          color = AmoledBlack,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}

@Composable
private fun VehicleBuildCanvas(
  parts: List<VehiclePart>,
  vehicleWelds: List<VehicleWeld>,
  buildToolMode: BuildToolMode,
  pendingWeldPartId: String?,
  selectedPart: VehiclePart?,
  cameraOffset: Offset,
  cellPx: Float,
  trayGhostType: VehiclePartType?,
  trayGhostGrid: Pair<Float, Float>?,
  activeBuildLayer: Int = 1,
  gridSnap: Float = 1f,
  onBoundsChanged: (Offset, Size) -> Unit,
  onTapPart: (String?) -> Unit,
  onWeldTogglePair: (String, String) -> Unit,
  onMovePart: (String, Float, Float) -> Unit,
  onScaleHorizontally: (Float, Boolean) -> Unit,
  onScaleVertically: (Float, Boolean) -> Unit,
  onPan: (Offset) -> Unit,
  onZoom: (Float) -> Unit,
) {
  val latestParts by rememberUpdatedState(parts)
  val latestActiveLayer by rememberUpdatedState(activeBuildLayer)
  val latestSelected by rememberUpdatedState(selectedPart)
  val latestToolMode by rememberUpdatedState(buildToolMode)
  val latestCam by rememberUpdatedState(cameraOffset)
  val latestCellPx by rememberUpdatedState(cellPx)
  val latestOnTapPart by rememberUpdatedState(onTapPart)
  val latestOnWeldTogglePair by rememberUpdatedState(onWeldTogglePair)
  val latestOnMovePart by rememberUpdatedState(onMovePart)
  val latestOnScaleH by rememberUpdatedState(onScaleHorizontally)
  val latestOnScaleV by rememberUpdatedState(onScaleVertically)
  val latestOnPan by rememberUpdatedState(onPan)
  val latestOnZoom by rememberUpdatedState(onZoom)
  var weldDragFromPartId by remember { mutableStateOf<String?>(null) }
  var weldDragPointerPx by remember { mutableStateOf<Offset?>(null) }
  val handleSpacingPx = with(LocalDensity.current) { 20.dp.toPx() }
  val handleHitRadius = with(LocalDensity.current) { 34.dp.toPx() }
  val scratchPath = remember { Path() }
  val partsById = remember(parts) { parts.associateBy { it.id } }
  val weldDashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f) }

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
              val targetLayer = if (latestToolMode == BuildToolMode.WELD) 1 else latestActiveLayer
              val hit = latestParts.lastOrNull { it.buildLayer == targetLayer && it.containsPoint(wx, wy, padding = 0.25f) }
              if (hit != null) {
                if (latestToolMode == BuildToolMode.MOVE) {
                  dragPartId = hit.id
                  dragStartPartPos = hit.gridX to hit.gridY
                } else if (latestToolMode == BuildToolMode.WELD) {
                  weldDragFromPartId = hit.id
                  weldDragPointerPx = down.position
                }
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
                      val wOriginId = weldDragFromPartId
                      val movingId = dragPartId
                      if (latestToolMode == BuildToolMode.WELD && wOriginId != null) {
                        weldDragPointerPx = primary.position
                      } else if (movingId != null) {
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

            val finalWeldOrigin = weldDragFromPartId
            val finalWeldPtr = weldDragPointerPx
            weldDragFromPartId = null
            weldDragPointerPx = null

            if (movedPastSlop && !wasMultiTouch && latestToolMode == BuildToolMode.WELD && finalWeldOrigin != null && finalWeldPtr != null) {
              val wxEnd = (finalWeldPtr.x - ox0) / cPx0
              val wyEnd = (finalWeldPtr.y - oy0) / cPx0
              val target = latestParts.lastOrNull {
                it.buildLayer == 1 && it.id != finalWeldOrigin && it.containsPoint(wxEnd, wyEnd, padding = 0.35f)
              }
              if (target != null) {
                latestOnWeldTogglePair(finalWeldOrigin, target.id)
              }
            } else if (!movedPastSlop && !wasMultiTouch) {
              val wx = (down.position.x - ox0) / cPx0
              val wy = (down.position.y - oy0) / cPx0
              val targetLayer = if (latestToolMode == BuildToolMode.WELD) 1 else latestActiveLayer
              val hit = latestParts.lastOrNull { it.buildLayer == targetLayer && it.containsPoint(wx, wy, padding = 0.25f) }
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

    // Draw placed vehicle parts: Layer 2 (Background decor) first, then Layer 1 (Collidements)
    for (part in parts) {
      if (part.buildLayer != 2) continue
      val isSelected = selectedPart?.id == part.id
      val topLeft = Offset(ox + part.gridX * cellPx, oy + part.gridY * cellPx)
      val partSize = Size(part.width * cellPx, part.height * cellPx)
      drawVehiclePartVisual(
        part = part,
        topLeft = topLeft,
        partSize = partSize,
        isSelected = isSelected,
        wheelAngleRad = 0f,
        scratchPath = scratchPath,
        alphaMultiplier = if (activeBuildLayer == 2) 0.72f else 0.44f,
      )
    }
    for (part in parts) {
      if (part.buildLayer != 1) continue
      val isSelected = selectedPart?.id == part.id || pendingWeldPartId == part.id
      val topLeft = Offset(ox + part.gridX * cellPx, oy + part.gridY * cellPx)
      val partSize = Size(part.width * cellPx, part.height * cellPx)
      drawVehiclePartVisual(
        part = part,
        topLeft = topLeft,
        partSize = partSize,
        isSelected = isSelected,
        wheelAngleRad = 0f,
        scratchPath = scratchPath,
        alphaMultiplier = if (activeBuildLayer == 1) 1f else 0.36f,
      )
    }

    // Draw Weld links between welded part centers
    for (weld in vehicleWelds) {
      val a = partsById[weld.partAId] ?: continue
      val b = partsById[weld.partBId] ?: continue
      val pa = Offset(ox + a.centerX * cellPx, oy + a.centerY * cellPx)
      val pb = Offset(ox + b.centerX * cellPx, oy + b.centerY * cellPx)
      drawLine(
        color = NodeBoolOrange.copy(alpha = 0.85f),
        start = pa,
        end = pb,
        strokeWidth = 3.2f,
        pathEffect = weldDashEffect,
      )
      drawCircle(color = AmoledBlack, radius = 6.5f, center = pa)
      drawCircle(color = NodeBoolOrange, radius = 4.5f, center = pa)
      drawCircle(color = AmoledBlack, radius = 6.5f, center = pb)
      drawCircle(color = NodeBoolOrange, radius = 4.5f, center = pb)
    }

    // Weld Tool Mode: draw one clear clickable/draggable dot inside EVERY Layer 1 part
    if (buildToolMode == BuildToolMode.WELD) {
      for (part in parts) {
        if (part.buildLayer != 1) continue
        val pc = Offset(ox + part.centerX * cellPx, oy + part.centerY * cellPx)
        val isOrigin = pendingWeldPartId == part.id || weldDragFromPartId == part.id
        drawCircle(
          color = AmoledBlack,
          radius = if (isOrigin) 12.5f else 9.5f,
          center = pc,
        )
        drawCircle(
          color = if (isOrigin) AccentCyan else NodeBoolOrange,
          radius = if (isOrigin) 9.5f else 6.8f,
          center = pc,
        )
        drawCircle(
          color = Color.White.copy(alpha = 0.85f),
          radius = if (isOrigin) 9.5f else 6.8f,
          center = pc,
          style = Stroke(width = 1.6f),
        )
      }
      // Live drag-and-connect weld preview line
      val dragOrigin = weldDragFromPartId?.let { partsById[it] }
      val dragPtr = weldDragPointerPx
      if (dragOrigin != null && dragPtr != null) {
        val start = Offset(ox + dragOrigin.centerX * cellPx, oy + dragOrigin.centerY * cellPx)
        drawLine(
          color = AccentCyan,
          start = start,
          end = dragPtr,
          strokeWidth = 3.4f,
          pathEffect = weldDashEffect,
        )
        drawCircle(color = AccentCyan, radius = 6f, center = dragPtr)
      }
    }

    // Draw tray drag-and-drop preview ghost snapped to Grid setting
    if (trayGhostType != null && trayGhostGrid != null) {
      val snap = gridSnap.coerceAtLeast(0.125f)
      val snapX = (kotlin.math.round((trayGhostGrid.first - trayGhostType.defaultWidth * 0.5f) / snap) * snap)
      val snapY = (kotlin.math.round((trayGhostGrid.second - trayGhostType.defaultHeight * 0.5f) / snap) * snap)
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
  scratchPath: Path? = null,
  partHeat: Float = 0f,
  alphaMultiplier: Float = 1f,
  suspensionCompression: Float = 0f,
) {
  val strokeColor = (if (isSelected) AccentCyan else VehicleBlockStroke).copy(alpha = alphaMultiplier)
  val strokeWidth = if (isSelected) 2.6f else 1.5f
  val scaleX = if (part.width > 0.001f) partSize.width / part.width else 1f
  val scaleY = if (part.height > 0.001f) partSize.height / part.height else 1f
  val rot = ((part.rotationSteps % 4) + 4) % 4
  val customDeg = part.rotationAngleDeg
  val needsCustomRotate =
    customDeg != null &&
      part.type != VehiclePartType.WEDGE_1X1 &&
      part.type != VehiclePartType.WHEEL_2X2 &&
      kotlin.math.abs(customDeg - rot * 90f) > 0.1f
  val centerPivot = Offset(topLeft.x + partSize.width * 0.5f, topLeft.y + partSize.height * 0.5f)
  val drawBody: DrawScope.() -> Unit = {
  when (part.type) {
    VehiclePartType.BLOCK_1X1 -> {
      drawRoundRect(
        color = VehicleBlockFill.copy(alpha = alphaMultiplier),
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(4f),
      )
      drawRoundRect(
        color = strokeColor,
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(4f),
        style = Stroke(width = strokeWidth),
      )
      // Subtle bevel cross inside block
      drawRect(
        color = Color.White.copy(alpha = 0.08f),
        topLeft = Offset(topLeft.x + partSize.width * 0.18f, topLeft.y + partSize.height * 0.18f),
        size = Size(partSize.width * 0.64f, partSize.height * 0.64f),
        style = Stroke(width = 1.1f),
      )
      // Compact orientation tick so 4-way rotation (Up/Right/Down/Left) is clear
      val cx = topLeft.x + partSize.width * 0.5f
      val cy = topLeft.y + partSize.height * 0.5f
      val tickLen = minOf(partSize.width, partSize.height) * 0.14f
      val tickCenter =
        when (rot) {
          0 -> Offset(cx, topLeft.y + partSize.height * 0.22f)
          1 -> Offset(topLeft.x + partSize.width * 0.78f, cy)
          2 -> Offset(cx, topLeft.y + partSize.height * 0.78f)
          else -> Offset(topLeft.x + partSize.width * 0.22f, cy)
        }
      drawCircle(
        color = if (isSelected) AccentCyan.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.22f),
        radius = tickLen.coerceAtLeast(2.2f),
        center = tickCenter,
      )
    }

    VehiclePartType.WEDGE_1X1 -> {
      val path = scratchPath?.apply { reset() } ?: Path()
      val poly = VehicleHitboxes.partGridPolygon(part)
      if (poly.isNotEmpty()) {
        path.moveTo(
          topLeft.x + (poly[0].x - part.gridX) * scaleX,
          topLeft.y + (poly[0].y - part.gridY) * scaleY,
        )
        for (i in 1 until poly.size) {
          path.lineTo(
            topLeft.x + (poly[i].x - part.gridX) * scaleX,
            topLeft.y + (poly[i].y - part.gridY) * scaleY,
          )
        }
        path.close()
      }
      drawPath(path = path, color = VehicleWedgeFill.copy(alpha = alphaMultiplier))
      drawPath(path = path, color = strokeColor, style = Stroke(width = strokeWidth))
    }

    VehiclePartType.WHEEL_2X2 -> {
      val radius = minOf(partSize.width, partSize.height) * 0.46f
      val center = Offset(topLeft.x + partSize.width * 0.5f, topLeft.y + partSize.height * 0.5f)

      // 1. Sleek solid tire & rim with subtle thermal glow when heated in Grounds
      val heatNorm = ((partHeat - 2f) / 110f).coerceIn(0f, 1f)
      val tireColor = if (heatNorm > 0f) lerp(VehicleWheelTire, NodeBoolOrange, heatNorm * 0.45f) else VehicleWheelTire
      val rimStrokeColor =
        when {
          isSelected -> AccentCyan
          heatNorm > 0f -> lerp(NodeBoolOrange, ErrorRed, heatNorm)
          else -> VehicleWheelTread
        }
      drawCircle(color = tireColor, radius = radius, center = center)
      if (heatNorm > 0.05f) {
        drawCircle(
          color = lerp(NodeBoolOrange, ErrorRed, heatNorm).copy(alpha = 0.14f + heatNorm * 0.34f),
          radius = radius * (1.06f + heatNorm * 0.1f),
          center = center,
        )
      }
      drawCircle(
        color = rimStrokeColor,
        radius = radius,
        center = center,
        style = Stroke(width = if (isSelected) 2.8f else 1.8f + heatNorm * 1.4f),
      )
      drawCircle(color = VehicleWheelRim.copy(alpha = 0.28f), radius = radius * 0.56f, center = center)
      drawCircle(
        color = if (heatNorm > 0.2f) lerp(VehicleWheelRim, ErrorRed, heatNorm * 0.65f) else VehicleWheelRim,
        radius = radius * 0.20f,
        center = center,
      )

      // 2. Pure opaque half-block OR remodeled upside-down wedge cap (matches VehicleHitboxes 1:1)
      val capPoly = VehicleHitboxes.wheelCapGridPolygon(part)
      val capPath = scratchPath?.apply { reset() } ?: Path()
      if (capPoly.isNotEmpty()) {
        capPath.moveTo(
          topLeft.x + (capPoly[0].x - part.gridX) * scaleX,
          topLeft.y + (capPoly[0].y - part.gridY) * scaleY,
        )
        for (i in 1 until capPoly.size) {
          capPath.lineTo(
            topLeft.x + (capPoly[i].x - part.gridX) * scaleX,
            topLeft.y + (capPoly[i].y - part.gridY) * scaleY,
          )
        }
        capPath.close()
      }
      drawPath(path = capPath, color = VehicleWheelFender)
      drawPath(path = capPath, color = strokeColor, style = Stroke(width = strokeWidth))
    }

    VehiclePartType.ANGLE_SENSOR -> {
      drawRoundRect(color = VehicleBlockFill, topLeft = topLeft, size = partSize, cornerRadius = CornerRadius(5f))
      drawRoundRect(
        color = if (isSelected) AccentCyan else NodeVectorPurple,
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(5f),
        style = Stroke(width = strokeWidth + 0.3f),
      )
      val cx = topLeft.x + partSize.width * 0.5f
      val cy = topLeft.y + partSize.height * 0.5f
      val r = minOf(partSize.width, partSize.height) * 0.28f
      drawCircle(color = NodeVectorPurple.copy(alpha = 0.22f), radius = r, center = Offset(cx, cy))
      drawCircle(color = NodeVectorPurple, radius = r, center = Offset(cx, cy), style = Stroke(width = 1.6f))
      val ang = (rot * PI * 0.5 - PI * 0.5).toFloat()
      drawLine(
        color = AccentCyan,
        start = Offset(cx, cy),
        end = Offset(cx + cos(ang) * r * 1.15f, cy + sin(ang) * r * 1.15f),
        strokeWidth = 2.4f,
      )
    }

    VehiclePartType.WEIGHT_SENSOR -> {
      drawRoundRect(color = VehicleBlockFill, topLeft = topLeft, size = partSize, cornerRadius = CornerRadius(5f))
      drawRoundRect(
        color = if (isSelected) AccentCyan else NodeNumberGreen,
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(5f),
        style = Stroke(width = strokeWidth + 0.3f),
      )
      val pad = minOf(partSize.width, partSize.height) * 0.22f
      drawRect(
        color = NodeNumberGreen.copy(alpha = 0.25f),
        topLeft = Offset(topLeft.x + pad, topLeft.y + pad),
        size = Size(partSize.width - pad * 2f, partSize.height - pad * 2f),
      )
      drawLine(
        color = NodeNumberGreen,
        start = Offset(topLeft.x + pad, topLeft.y + partSize.height * 0.62f),
        end = Offset(topLeft.x + partSize.width - pad, topLeft.y + partSize.height * 0.62f),
        strokeWidth = 2.6f,
      )
      drawCircle(
        color = NodeNumberGreen,
        radius = (minOf(partSize.width, partSize.height) * 0.1f).coerceAtLeast(2.4f),
        center = Offset(topLeft.x + partSize.width * 0.5f, topLeft.y + partSize.height * 0.38f),
      )
    }

    VehiclePartType.RADAR,
    VehiclePartType.HEAT_SEEKER_RADAR,
    -> {
      val isHeat = part.type == VehiclePartType.HEAT_SEEKER_RADAR
      val accent = if (isHeat) ErrorRed else AccentCyan
      val accentSoft = if (isHeat) NodeBoolOrange else AccentCyan
      drawRoundRect(color = VehicleBlockFill, topLeft = topLeft, size = partSize, cornerRadius = CornerRadius(5f))
      drawRoundRect(
        color = if (isSelected) AccentCyan else accent,
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(5f),
        style = Stroke(width = strokeWidth + 0.35f),
      )
      val cx = topLeft.x + partSize.width * 0.5f
      val cy = topLeft.y + partSize.height * 0.5f
      val r = minOf(partSize.width, partSize.height) * 0.3f
      val startDeg =
        when (rot) {
          0 -> -135f
          1 -> -45f
          2 -> 45f
          else -> 135f
        }
      drawArc(
        color = accentSoft.copy(alpha = 0.9f),
        startAngle = startDeg,
        sweepAngle = 90f,
        useCenter = false,
        topLeft = Offset(cx - r, cy - r),
        size = Size(r * 2f, r * 2f),
        style = Stroke(width = 2.6f),
      )
      drawArc(
        color = accent.copy(alpha = 0.55f),
        startAngle = startDeg + 15f,
        sweepAngle = 60f,
        useCenter = false,
        topLeft = Offset(cx - r * 0.62f, cy - r * 0.62f),
        size = Size(r * 1.24f, r * 1.24f),
        style = Stroke(width = 1.8f),
      )
      drawCircle(color = accent, radius = (r * 0.28f).coerceAtLeast(2.8f), center = Offset(cx, cy))
      val faceBarThick = (minOf(partSize.width, partSize.height) * 0.12f).coerceAtLeast(3f)
      when (rot) {
        0 -> drawRect(color = accent, topLeft = topLeft, size = Size(partSize.width, faceBarThick))
        1 -> drawRect(color = accent, topLeft = Offset(topLeft.x + partSize.width - faceBarThick, topLeft.y), size = Size(faceBarThick, partSize.height))
        2 -> drawRect(color = accent, topLeft = Offset(topLeft.x, topLeft.y + partSize.height - faceBarThick), size = Size(partSize.width, faceBarThick))
        else -> drawRect(color = accent, topLeft = topLeft, size = Size(faceBarThick, partSize.height))
      }
    }

    VehiclePartType.SERVO -> {
      drawRoundRect(color = VehicleBlockFill, topLeft = topLeft, size = partSize, cornerRadius = CornerRadius(5f))
      drawRoundRect(
        color = if (isSelected) AccentCyan else NodeBoolOrange,
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(5f),
        style = Stroke(width = strokeWidth + 0.4f),
      )
      val cx = topLeft.x + partSize.width * 0.5f
      val cy = topLeft.y + partSize.height * 0.5f
      val r = minOf(partSize.width, partSize.height) * 0.22f
      drawCircle(color = NodeBoolOrange, radius = r, center = Offset(cx, cy))
      drawCircle(color = AmoledBlack, radius = r * 0.45f, center = Offset(cx, cy))
      // Bright actuator bar indicating the Servo's rotated TOP face (where controlled parts must weld)
      val barThick = (minOf(partSize.width, partSize.height) * 0.18f).coerceAtLeast(4f)
      when (rot) {
        0 -> drawRect(color = NodeBoolOrange, topLeft = topLeft, size = Size(partSize.width, barThick))
        1 -> drawRect(color = NodeBoolOrange, topLeft = Offset(topLeft.x + partSize.width - barThick, topLeft.y), size = Size(barThick, partSize.height))
        2 -> drawRect(color = NodeBoolOrange, topLeft = Offset(topLeft.x, topLeft.y + partSize.height - barThick), size = Size(partSize.width, barThick))
        else -> drawRect(color = NodeBoolOrange, topLeft = topLeft, size = Size(barThick, partSize.height))
      }
    }

    VehiclePartType.IONEX -> {
      val fillAlpha = alphaMultiplier
      drawRoundRect(
        color = VehicleBlockFill.copy(alpha = fillAlpha),
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(6f),
      )
      drawRoundRect(
        color = (if (isSelected) AccentCyan else IonTrailBlue).copy(alpha = fillAlpha),
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(6f),
        style = Stroke(width = strokeWidth + 0.3f),
      )
      val cx = topLeft.x + partSize.width * 0.5f
      val cy = topLeft.y + partSize.height * 0.5f
      val barThick = (minOf(partSize.width, partSize.height) * 0.14f).coerceAtLeast(3.5f)
      // Directional top thrust bar & glowing nozzle chamber at opposite face
      when (rot) {
        0 -> {
          drawRect(color = IonTrailBlue.copy(alpha = fillAlpha), topLeft = topLeft, size = Size(partSize.width, barThick))
          drawRoundRect(
            color = IonTrailCore.copy(alpha = 0.85f * fillAlpha),
            topLeft = Offset(topLeft.x + partSize.width * 0.22f, topLeft.y + partSize.height * 0.72f),
            size = Size(partSize.width * 0.56f, partSize.height * 0.22f),
            cornerRadius = CornerRadius(4f),
          )
        }
        1 -> {
          drawRect(color = IonTrailBlue.copy(alpha = fillAlpha), topLeft = Offset(topLeft.x + partSize.width - barThick, topLeft.y), size = Size(barThick, partSize.height))
          drawRoundRect(
            color = IonTrailCore.copy(alpha = 0.85f * fillAlpha),
            topLeft = Offset(topLeft.x + partSize.width * 0.06f, topLeft.y + partSize.height * 0.22f),
            size = Size(partSize.width * 0.22f, partSize.height * 0.56f),
            cornerRadius = CornerRadius(4f),
          )
        }
        2 -> {
          drawRect(color = IonTrailBlue.copy(alpha = fillAlpha), topLeft = Offset(topLeft.x, topLeft.y + partSize.height - barThick), size = Size(partSize.width, barThick))
          drawRoundRect(
            color = IonTrailCore.copy(alpha = 0.85f * fillAlpha),
            topLeft = Offset(topLeft.x + partSize.width * 0.22f, topLeft.y + partSize.height * 0.06f),
            size = Size(partSize.width * 0.56f, partSize.height * 0.22f),
            cornerRadius = CornerRadius(4f),
          )
        }
        else -> {
          drawRect(color = IonTrailBlue.copy(alpha = fillAlpha), topLeft = topLeft, size = Size(barThick, partSize.height))
          drawRoundRect(
            color = IonTrailCore.copy(alpha = 0.85f * fillAlpha),
            topLeft = Offset(topLeft.x + partSize.width * 0.72f, topLeft.y + partSize.height * 0.22f),
            size = Size(partSize.width * 0.22f, partSize.height * 0.56f),
            cornerRadius = CornerRadius(4f),
          )
        }
      }
      drawCircle(
        color = IonTrailBlue.copy(alpha = 0.35f * fillAlpha),
        radius = minOf(partSize.width, partSize.height) * 0.26f,
        center = Offset(cx, cy),
      )
      drawCircle(
        color = IonTrailCore.copy(alpha = fillAlpha),
        radius = minOf(partSize.width, partSize.height) * 0.13f,
        center = Offset(cx, cy),
      )
    }

    VehiclePartType.SEPARATOR -> {
      val fillAlpha = alphaMultiplier
      drawRoundRect(
        color = VehicleBlockFill.copy(alpha = fillAlpha),
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(5f),
      )
      drawRoundRect(
        color = (if (isSelected) AccentCyan else SeparatorAccentAmber).copy(alpha = fillAlpha),
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(5f),
        style = Stroke(width = strokeWidth + 0.35f),
      )
      val barThick = (minOf(partSize.width, partSize.height) * 0.2f).coerceAtLeast(4f)
      // Hazard split-seam bar on the separating top face
      when (rot) {
        0 -> {
          drawRect(color = SeparatorAccentAmber.copy(alpha = fillAlpha), topLeft = topLeft, size = Size(partSize.width, barThick))
          drawLine(
            color = AmoledBlack.copy(alpha = 0.75f * fillAlpha),
            start = Offset(topLeft.x + 3f, topLeft.y + barThick + 2f),
            end = Offset(topLeft.x + partSize.width - 3f, topLeft.y + barThick + 2f),
            strokeWidth = 2f,
          )
        }
        1 -> {
          drawRect(color = SeparatorAccentAmber.copy(alpha = fillAlpha), topLeft = Offset(topLeft.x + partSize.width - barThick, topLeft.y), size = Size(barThick, partSize.height))
          drawLine(
            color = AmoledBlack.copy(alpha = 0.75f * fillAlpha),
            start = Offset(topLeft.x + partSize.width - barThick - 2f, topLeft.y + 3f),
            end = Offset(topLeft.x + partSize.width - barThick - 2f, topLeft.y + partSize.height - 3f),
            strokeWidth = 2f,
          )
        }
        2 -> {
          drawRect(color = SeparatorAccentAmber.copy(alpha = fillAlpha), topLeft = Offset(topLeft.x, topLeft.y + partSize.height - barThick), size = Size(partSize.width, barThick))
          drawLine(
            color = AmoledBlack.copy(alpha = 0.75f * fillAlpha),
            start = Offset(topLeft.x + 3f, topLeft.y + partSize.height - barThick - 2f),
            end = Offset(topLeft.x + partSize.width - 3f, topLeft.y + partSize.height - barThick - 2f),
            strokeWidth = 2f,
          )
        }
        else -> {
          drawRect(color = SeparatorAccentAmber.copy(alpha = fillAlpha), topLeft = topLeft, size = Size(barThick, partSize.height))
          drawLine(
            color = AmoledBlack.copy(alpha = 0.75f * fillAlpha),
            start = Offset(topLeft.x + barThick + 2f, topLeft.y + 3f),
            end = Offset(topLeft.x + barThick + 2f, topLeft.y + partSize.height - 3f),
            strokeWidth = 2f,
          )
        }
      }
      // Center opposing chevrons indicating separation force
      val cx = topLeft.x + partSize.width * 0.5f
      val cy = topLeft.y + partSize.height * 0.54f
      val half = minOf(partSize.width, partSize.height) * 0.16f
      val chevPath = scratchPath?.apply { reset() } ?: Path()
      chevPath.moveTo(cx - half, cy + half * 0.5f)
      chevPath.lineTo(cx, cy - half * 0.5f)
      chevPath.lineTo(cx + half, cy + half * 0.5f)
      drawPath(
        path = chevPath,
        color = SeparatorAccentAmber.copy(alpha = fillAlpha),
        style = Stroke(width = 2.4f),
      )
    }

    VehiclePartType.SUSPENSION -> {
      val fillAlpha = alphaMultiplier
      val compPx = (suspensionCompression.coerceIn(0f, 0.48f)) * partSize.height
      val capH = (partSize.height * 0.16f).coerceAtLeast(4f)
      val topCapY = topLeft.y + compPx * 0.65f
      val botCapY = topLeft.y + partSize.height - capH
      // Inner piston housing
      drawRoundRect(
        color = VehicleBlockFill.copy(alpha = 0.85f * fillAlpha),
        topLeft = Offset(topLeft.x + partSize.width * 0.12f, topCapY),
        size = Size(partSize.width * 0.76f, (botCapY + capH - topCapY).coerceAtLeast(capH)),
        cornerRadius = CornerRadius(4f),
      )
      // Zig-zag compressing mint coil spring
      val springTop = topCapY + capH
      val springBot = botCapY
      val springSpan = (springBot - springTop).coerceAtLeast(6f)
      val coils = 4
      val coilPath = scratchPath?.apply { reset() } ?: Path()
      val leftX = topLeft.x + partSize.width * 0.2f
      val rightX = topLeft.x + partSize.width * 0.8f
      val midX = topLeft.x + partSize.width * 0.5f
      coilPath.moveTo(midX, springTop)
      for (i in 0 until coils) {
        val t1 = springTop + (i + 0.25f) * (springSpan / coils)
        val t2 = springTop + (i + 0.75f) * (springSpan / coils)
        coilPath.lineTo(leftX, t1)
        coilPath.lineTo(rightX, t2)
      }
      coilPath.lineTo(midX, springBot)
      drawPath(
        path = coilPath,
        color = SuspensionCoilMint.copy(alpha = fillAlpha),
        style = Stroke(width = 2.6f),
      )
      // Top & bottom mounting caps
      drawRoundRect(
        color = (if (isSelected) AccentCyan else SuspensionCoilMint).copy(alpha = fillAlpha),
        topLeft = Offset(topLeft.x + 2f, topCapY),
        size = Size(partSize.width - 4f, capH),
        cornerRadius = CornerRadius(3f),
      )
      drawRoundRect(
        color = (if (isSelected) AccentCyan else VehicleBlockStroke).copy(alpha = fillAlpha),
        topLeft = Offset(topLeft.x + 2f, botCapY),
        size = Size(partSize.width - 4f, capH),
        cornerRadius = CornerRadius(3f),
      )
    }
  }
  }
  if (needsCustomRotate && customDeg != null) {
    withTransform({
      rotate(degrees = customDeg - rot * 90f, pivot = centerPivot)
    }) {
      drawBody()
    }
  } else {
    drawBody()
  }
}

@Composable
private fun BuildGridRotationDropdown(
  gridSnap: Float,
  rotationStepDeg: Float,
  onStepGridSnap: (Boolean) -> Unit,
  onStepRotationDeg: (Boolean) -> Unit,
) {
  var expanded by remember { mutableStateOf(false) }
  val gridLabel =
    if (gridSnap == gridSnap.toInt().toFloat()) gridSnap.toInt().toString()
    else gridSnap.toString().trimEnd('0').trimEnd('.')
  val rotLabel = "${rotationStepDeg.roundToInt()}°"

  Column(
    horizontalAlignment = Alignment.End,
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Row(
      modifier =
        Modifier
          .heightIn(min = 48.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(SurfacePanel.copy(alpha = 0.94f))
          .border(
            1.dp,
            if (expanded) ModeAccentBuild.copy(alpha = 0.7f) else BorderSubtle,
            RoundedCornerShape(12.dp),
          )
          .clickable { expanded = !expanded }
          .padding(horizontal = 10.dp, vertical = 6.dp)
          .testTag("build_grid_rot_dropdown_button"),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = Icons.Rounded.GridOn,
        contentDescription = "Grid and Rotation settings",
        tint = if (expanded) ModeAccentBuild else TextSecondary,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = "$gridLabel | $rotLabel",
        style = MaterialTheme.typography.labelSmall,
        fontFamily = JetBrainsMonoFontFamily,
        color = TextPrimary,
        fontWeight = FontWeight.Bold,
      )
      Icon(
        imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
        contentDescription = if (expanded) "Collapse menu" else "Expand menu",
        tint = TextSecondary,
        modifier = Modifier.size(16.dp),
      )
    }

    AnimatedVisibility(visible = expanded, enter = fadeIn(), exit = fadeOut()) {
      Column(
        modifier =
          Modifier
            .width(172.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(SurfacePanel.copy(alpha = 0.96f))
            .border(1.dp, ModeAccentBuild.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
            .padding(8.dp)
            .testTag("build_grid_rot_dropdown_menu"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        CompactArrowValueChanger(
          label = "Grid",
          valueText = gridLabel,
          decTag = "build_grid_dec_button",
          incTag = "build_grid_inc_button",
          onDec = { onStepGridSnap(false) },
          onInc = { onStepGridSnap(true) },
        )
        CompactArrowValueChanger(
          label = "Rotation",
          valueText = rotLabel,
          decTag = "build_rot_dec_button",
          incTag = "build_rot_inc_button",
          onDec = { onStepRotationDeg(false) },
          onInc = { onStepRotationDeg(true) },
        )
      }
    }
  }
}

@Composable
private fun CompactArrowValueChanger(
  label: String,
  valueText: String,
  decTag: String,
  incTag: String,
  onDec: () -> Unit,
  onInc: () -> Unit,
) {
  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(8.dp))
        .background(SurfaceCard)
        .padding(start = 8.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = TextSecondary,
      fontWeight = FontWeight.SemiBold,
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
      IconButton(
        onClick = onDec,
        modifier = Modifier.size(48.dp).testTag(decTag),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
          contentDescription = "Decrease $label",
          tint = TextPrimary,
          modifier = Modifier.size(16.dp),
        )
      }
      Text(
        text = valueText,
        style = MaterialTheme.typography.labelSmall,
        fontFamily = JetBrainsMonoFontFamily,
        color = ModeAccentBuild,
        fontWeight = FontWeight.Bold,
      )
      IconButton(
        onClick = onInc,
        modifier = Modifier.size(48.dp).testTag(incTag),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
          contentDescription = "Increase $label",
          tint = TextPrimary,
          modifier = Modifier.size(16.dp),
        )
      }
    }
  }
}

@Composable
private fun VehicleConfigCornerPanel(
  selectedPart: VehiclePart?,
  onRotate: () -> Unit,
  onOpenConnections: () -> Unit,
  onDelete: () -> Unit,
  onUpdateWheelWedged: (Boolean) -> Unit,
  onUpdateWheelFlipWedge: (Boolean) -> Unit,
  onUpdateRadarVision: (Float) -> Unit = {},
  onUpdateSeparatorForce: (Float) -> Unit = {},
  onUpdateSuspensionStiffness: (Float) -> Unit = {},
  onUpdateSuspensionDamping: (Float) -> Unit = {},
  onUpdateIonexThrust: (Float) -> Unit = {},
  onUpdateIonexPower: (Float) -> Unit = {},
  onUpdateIonexKeybind: (String) -> Unit = {},
  onUpdateWheelMaxSpeed: (Float) -> Unit = {},
  onUpdateWheelTorque: (Float) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .width(228.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(SurfacePanel.copy(alpha = 0.94f))
        .border(
          1.dp,
          if (selectedPart != null) ModeAccentBuild.copy(alpha = 0.65f) else BorderSubtle,
          RoundedCornerShape(12.dp),
        )
        .padding(horizontal = 8.dp, vertical = 6.dp)
        .testTag("vehicle_config_panel"),
    verticalArrangement = Arrangement.spacedBy(6.dp),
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
          if (selectedPart.hasConnections) {
            IconButton(
              onClick = onOpenConnections,
              modifier = Modifier.size(48.dp).testTag("config_vehicle_connections_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Cable,
                contentDescription = "Open Connections",
                tint = AccentCyan,
                modifier = Modifier.size(18.dp),
              )
            }
          }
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

      if (selectedPart.type.hasWheelConfig) {
        ConfigBooleanCheckboxRow(
          label = "Wedged",
          checked = selectedPart.wedged,
          testTag = "config_wheel_wedged_toggle",
          onToggle = { onUpdateWheelWedged(!selectedPart.wedged) },
        )
        // Flip Wedge only appears when Wedged == true
        if (selectedPart.wedged) {
          ConfigBooleanCheckboxRow(
            label = "Flip Wedge",
            checked = selectedPart.flipWedge,
            testTag = "config_wheel_flip_wedge_toggle",
            onToggle = { onUpdateWheelFlipWedge(!selectedPart.flipWedge) },
          )
        }
        CompactConfigSlider(
          label = "Max Speed",
          valueText = "${selectedPart.wheelMaxSpeedPreset.roundToInt()}",
          value = selectedPart.wheelMaxSpeedPreset.coerceIn(5f, 140f),
          valueRange = 5f..140f,
          accentColor = ModeAccentBuild,
          testTag = "config_wheel_max_speed_slider",
          onValueChange = onUpdateWheelMaxSpeed,
        )
        CompactConfigSlider(
          label = "Torque",
          valueText = "${selectedPart.wheelTorquePreset.roundToInt()}",
          value = selectedPart.wheelTorquePreset.coerceIn(5f, 200f),
          valueRange = 5f..200f,
          accentColor = ModeAccentBuild,
          testTag = "config_wheel_torque_slider",
          onValueChange = onUpdateWheelTorque,
        )
      }

      if (selectedPart.type == VehiclePartType.RADAR || selectedPart.type == VehiclePartType.HEAT_SEEKER_RADAR) {
        Column(
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(8.dp))
              .background(SurfaceCard)
              .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Vision",
              style = MaterialTheme.typography.labelSmall,
              color = TextSecondary,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = "${selectedPart.radarVisionDegrees.roundToInt()}°",
              style = MaterialTheme.typography.labelSmall,
              fontFamily = JetBrainsMonoFontFamily,
              color = if (selectedPart.type == VehiclePartType.HEAT_SEEKER_RADAR) ErrorRed else AccentCyan,
              fontWeight = FontWeight.Bold,
            )
          }
          Slider(
            value = selectedPart.radarVisionDegrees.coerceIn(15f, 180f),
            onValueChange = { onUpdateRadarVision(it) },
            valueRange = 15f..180f,
            colors =
              SliderDefaults.colors(
                thumbColor = if (selectedPart.type == VehiclePartType.HEAT_SEEKER_RADAR) ErrorRed else AccentCyan,
                activeTrackColor = if (selectedPart.type == VehiclePartType.HEAT_SEEKER_RADAR) ErrorRed else AccentCyan,
                inactiveTrackColor = BorderSubtle,
              ),
            modifier = Modifier.fillMaxWidth().height(28.dp).testTag("config_radar_vision_slider"),
          )
        }
      }

      if (selectedPart.type == VehiclePartType.SEPARATOR) {
        CompactConfigSlider(
          label = "Force",
          valueText = "${selectedPart.separatorForce.roundToInt()} N",
          value = selectedPart.separatorForce.coerceIn(50f, 1500f),
          valueRange = 50f..1500f,
          accentColor = SeparatorAccentAmber,
          testTag = "config_separator_force_slider",
          onValueChange = onUpdateSeparatorForce,
        )
      }

      if (selectedPart.type == VehiclePartType.SUSPENSION) {
        CompactConfigSlider(
          label = "Stiffness",
          valueText = "${selectedPart.suspensionStiffness.roundToInt()}",
          value = selectedPart.suspensionStiffness.coerceIn(10f, 200f),
          valueRange = 10f..200f,
          accentColor = SuspensionCoilMint,
          testTag = "config_suspension_stiffness_slider",
          onValueChange = onUpdateSuspensionStiffness,
        )
        CompactConfigSlider(
          label = "Damping",
          valueText = "${selectedPart.suspensionDamping.roundToInt()}",
          value = selectedPart.suspensionDamping.coerceIn(1f, 40f),
          valueRange = 1f..40f,
          accentColor = SuspensionCoilMint,
          testTag = "config_suspension_damping_slider",
          onValueChange = onUpdateSuspensionDamping,
        )
      }

      if (selectedPart.type == VehiclePartType.IONEX) {
        CompactConfigSlider(
          label = "Thrust",
          valueText = "${selectedPart.ionexThrustPreset.roundToInt()}",
          value = selectedPart.ionexThrustPreset.coerceIn(0f, 500f),
          valueRange = 0f..500f,
          accentColor = IonTrailBlue,
          testTag = "config_ionex_thrust_slider",
          onValueChange = onUpdateIonexThrust,
        )
        CompactConfigSlider(
          label = "Power",
          valueText = "${selectedPart.ionexPowerPreset.roundToInt()}%",
          value = selectedPart.ionexPowerPreset.coerceIn(0f, 100f),
          valueRange = 0f..100f,
          accentColor = IonTrailBlue,
          testTag = "config_ionex_power_slider",
          onValueChange = onUpdateIonexPower,
        )
        OutlinedTextField(
          value = selectedPart.ionexKeybind,
          onValueChange = onUpdateIonexKeybind,
          label = { Text("Keybind", style = MaterialTheme.typography.labelSmall) },
          singleLine = true,
          textStyle =
            MaterialTheme.typography.labelMedium.copy(
              fontFamily = JetBrainsMonoFontFamily,
              fontWeight = FontWeight.Bold,
              color = TextPrimary,
            ),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedBorderColor = IonTrailBlue,
              unfocusedBorderColor = BorderSubtle,
              focusedLabelColor = IonTrailBlue,
              unfocusedLabelColor = TextSecondary,
              cursorColor = IonTrailBlue,
              focusedContainerColor = SurfaceCard,
              unfocusedContainerColor = SurfaceCard,
            ),
          modifier =
            Modifier
              .fillMaxWidth()
              .testTag("config_ionex_keybind_input"),
        )
      }
    }
  }
}

@Composable
private fun CompactConfigSlider(
  label: String,
  valueText: String,
  value: Float,
  valueRange: ClosedFloatingPointRange<Float>,
  accentColor: Color,
  testTag: String,
  onValueChange: (Float) -> Unit,
) {
  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(8.dp))
        .background(SurfaceCard)
        .padding(horizontal = 8.dp, vertical = 4.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = TextSecondary,
        fontWeight = FontWeight.SemiBold,
      )
      Text(
        text = valueText,
        style = MaterialTheme.typography.labelSmall,
        fontFamily = JetBrainsMonoFontFamily,
        color = accentColor,
        fontWeight = FontWeight.Bold,
      )
    }
    Slider(
      value = value,
      onValueChange = onValueChange,
      valueRange = valueRange,
      colors =
        SliderDefaults.colors(
          thumbColor = accentColor,
          activeTrackColor = accentColor,
          inactiveTrackColor = BorderSubtle,
        ),
      modifier = Modifier.fillMaxWidth().height(28.dp).testTag(testTag),
    )
  }
}

@Composable
private fun ConfigBooleanCheckboxRow(
  label: String,
  checked: Boolean,
  testTag: String,
  onToggle: () -> Unit,
) {
  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .heightIn(min = 48.dp)
        .clip(RoundedCornerShape(8.dp))
        .background(SurfaceCard)
        .clickable(onClick = onToggle)
        .padding(horizontal = 8.dp, vertical = 4.dp)
        .testTag(testTag),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = TextPrimary,
      fontWeight = FontWeight.SemiBold,
    )
    Box(
      modifier =
        Modifier
          .size(20.dp)
          .clip(RoundedCornerShape(5.dp))
          .background(if (checked) ActionConfirmGreen else AmoledBlack)
          .border(
            1.5.dp,
            if (checked) ActionConfirmGreen else BorderSubtle,
            RoundedCornerShape(5.dp),
          ),
      contentAlignment = Alignment.Center,
    ) {
      if (checked) {
        Icon(
          imageVector = Icons.Rounded.Check,
          contentDescription = "$label Enabled",
          tint = AmoledBlack,
          modifier = Modifier.size(14.dp),
        )
      }
    }
  }
}

@Composable
private fun VehicleBuildBottomDock(
  activeBuildLayer: Int,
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
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Bottom,
    ) {
      Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (cat in VehicleCategory.entries) {
          val lockedOnBg = activeBuildLayer == 2 && cat != VehicleCategory.STRUCTURE
          val selected = cat == activeCategory && !lockedOnBg
          val icon =
            when (cat) {
              VehicleCategory.STRUCTURE -> Icons.Rounded.Construction
              VehicleCategory.MOVEMENT -> Icons.Rounded.DirectionsCar
              VehicleCategory.SENSORS -> Icons.Rounded.Sensors
              VehicleCategory.CONTROL -> Icons.Rounded.Tune
            }
          Row(
            modifier =
              Modifier
                .heightIn(min = 48.dp)
                .alpha(if (lockedOnBg) 0.4f else 1f)
                .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                .background(if (selected) SurfacePanel else SurfaceCard.copy(alpha = 0.85f))
                .border(
                  1.dp,
                  if (selected) ModeAccentBuild.copy(alpha = 0.7f) else BorderSubtle,
                  RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
                )
                .clickable(enabled = !lockedOnBg) { onSelectCategory(cat) }
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .testTag("vehicle_cat_${cat.name.lowercase()}"),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = if (lockedOnBg) Icons.Rounded.Lock else icon,
              contentDescription = if (lockedOnBg) "${cat.displayName} locked on Layer 2" else cat.displayName,
              tint = if (selected) ModeAccentBuild else TextSecondary,
              modifier = Modifier.size(16.dp),
            )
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

    // Subcategory chips when the active category has grouped parts (e.g. Movement -> Propulsion, Control -> Physics)
    val categoryParts = remember(activeCategory) { VehiclePartType.entries.filter { it.category == activeCategory } }
    val subcategories =
      remember(categoryParts) {
        val subs = categoryParts.mapNotNull { it.subcategory }.distinct()
        if (subs.isEmpty()) emptyList() else listOf("General") + subs
      }
    var activeSubcategory by remember(activeCategory) { mutableStateOf("General") }
    val items =
      remember(categoryParts, subcategories, activeSubcategory) {
        if (subcategories.isEmpty()) categoryParts
        else if (activeSubcategory == "General") categoryParts.filter { it.subcategory == null }
        else categoryParts.filter { it.subcategory == activeSubcategory }
      }

    if (subcategories.isNotEmpty()) {
      Row(
        modifier =
          Modifier
            .widthIn(max = 460.dp)
            .fillMaxWidth()
            .background(SurfacePanel.copy(alpha = 0.92f))
            .padding(horizontal = 10.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        subcategories.forEach { sub ->
          val subSel = activeSubcategory == sub
          Box(
            modifier =
              Modifier
                .minimumInteractiveComponentSize()
                .heightIn(min = 30.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (subSel) ModeAccentBuild.copy(alpha = 0.22f) else SurfaceCard)
                .border(
                  1.dp,
                  if (subSel) ModeAccentBuild else BorderSubtle,
                  RoundedCornerShape(8.dp),
                )
                .clickable { activeSubcategory = sub }
                .padding(horizontal = 10.dp, vertical = 4.dp)
                .testTag("vehicle_subcat_${sub.lowercase()}"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = sub,
              style = MaterialTheme.typography.labelSmall,
              color = if (subSel) ModeAccentBuild else TextSecondary,
              fontWeight = if (subSel) FontWeight.Bold else FontWeight.Medium,
            )
          }
        }
      }
    }

    // Constant-height tray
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
