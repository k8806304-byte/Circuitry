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
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Plumbing
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Sync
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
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
import com.example.circuit.engine.physics.PressureEnclosedSolver
import com.example.circuit.engine.physics.VehicleHitboxes
import com.example.circuit.model.BuildToolMode
import com.example.circuit.model.GasPortRole
import com.example.circuit.model.PipeConnection
import com.example.circuit.model.PulleyConnection
import com.example.circuit.model.RotationPortRole
import com.example.circuit.model.VehicleCategory
import com.example.circuit.model.VehicleControlMode
import com.example.circuit.model.VehiclePart
import com.example.circuit.model.VehiclePartType
import com.example.circuit.model.VehicleWeld
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.ActionConfirmGreen
import com.example.ui.theme.ActionRotateBlue
import com.example.ui.theme.AirBagPlasticFill
import com.example.ui.theme.AirBagPlasticStroke
import com.example.ui.theme.AirPumpBlue
import com.example.ui.theme.AirTankMetalFill
import com.example.ui.theme.AirTankMetalStroke
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.AutoLayer2BackingFill
import com.example.ui.theme.AutoLayer2BackingStroke
import com.example.ui.theme.BorderActive
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CasterForkSteel
import com.example.ui.theme.ClutchViolet
import com.example.ui.theme.CombustionRustOrange
import com.example.ui.theme.DurabilityCriticalRed
import com.example.ui.theme.DurabilityStressAmber
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FlywheelBackingSlate
import com.example.ui.theme.FlywheelBrassGold
import com.example.ui.theme.GridMajor
import com.example.ui.theme.GridMinor
import com.example.ui.theme.IonTrailBlue
import com.example.ui.theme.IonTrailCore
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.JointPivotTeal
import com.example.ui.theme.ModeAccentArmament
import com.example.ui.theme.ModeAccentBuild
import com.example.ui.theme.ModeAccentPressure
import com.example.ui.theme.ModeAccentRotation
import com.example.ui.theme.MotorElectricBlue
import com.example.ui.theme.NodeBoolOrange
import com.example.ui.theme.NodeNumberGreen
import com.example.ui.theme.NodeVectorPurple
import com.example.ui.theme.PipeHighlight
import com.example.ui.theme.PipeTeal
import com.example.ui.theme.PneumaticPistonRod
import com.example.ui.theme.PneumaticPistonSlate
import com.example.ui.theme.PressureMeterEmerald
import com.example.ui.theme.PrismaticTrackCyan
import com.example.ui.theme.PropellerBladeSilver
import com.example.ui.theme.PulleyRopeAmber
import com.example.ui.theme.PulleyRopeShadow
import com.example.ui.theme.ScaleHandleBlue
import com.example.ui.theme.ScaleHandleRed
import com.example.ui.theme.SeparatorAccentAmber
import com.example.ui.theme.SpringLoadedGold
import com.example.ui.theme.SpringLoadedLime
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfacePanel
import com.example.ui.theme.SuspensionCoilMint
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TntBandWhite
import com.example.ui.theme.TntCrimson
import com.example.ui.theme.TrackLinkHighlight
import com.example.ui.theme.TrackSteelDark
import com.example.ui.theme.ValveAmber
import com.example.ui.theme.ValveClosedRed
import com.example.ui.theme.ValveOpenGreen
import com.example.ui.theme.VehicleBlockFill
import com.example.ui.theme.VehicleBlockStroke
import com.example.ui.theme.VehicleWedgeFill
import com.example.ui.theme.VehicleWheelFender
import com.example.ui.theme.VehicleWheelRim
import com.example.ui.theme.VehicleWheelTire
import com.example.ui.theme.VehicleWheelTread
import kotlin.math.PI
import kotlin.math.abs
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
  vehiclePulleys: List<PulleyConnection> = emptyList(),
  vehiclePipes: List<PipeConnection> = emptyList(),
  controlMode: VehicleControlMode = VehicleControlMode.STANDARD,
  buildToolMode: BuildToolMode,
  pendingWeldPartId: String?,
  pendingConnectPartId: String? = null,
  pendingPipePartId: String? = null,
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
  onConnectTapPart: (String) -> Unit = {},
  onConnectTogglePair: (String, String) -> Unit = { _, _ -> },
  onPipeTapPart: (String) -> Unit = {},
  onPipeTogglePair: (String, String) -> Unit = { _, _ -> },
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
  onUpdateSeparatorKeybind: (String) -> Unit = {},
  onUpdateSuspensionStiffness: (Float) -> Unit = {},
  onUpdateSuspensionDamping: (Float) -> Unit = {},
  onUpdateIonexThrust: (Float) -> Unit = {},
  onUpdateIonexPower: (Float) -> Unit = {},
  onUpdateIonexKeybind: (String) -> Unit = {},
  onUpdateWheelMaxSpeed: (Float) -> Unit = {},
  onUpdateWheelTorque: (Float) -> Unit = {},
  onUpdateWheelKeybinds: (String?, String?) -> Unit = { _, _ -> },
  onUpdateTrackKeybinds: (String?, String?) -> Unit = { _, _ -> },
  onUpdatePropellerThrust: (Float) -> Unit = {},
  onUpdatePropellerPower: (Float) -> Unit = {},
  onUpdatePropellerKeybinds: (String?, String?) -> Unit = { _, _ -> },
  onUpdateMotorForce: (Float) -> Unit = {},
  onUpdateMotorKeybind: (String) -> Unit = {},
  onUpdateMotorToggle: (Boolean) -> Unit = {},
  onUpdateClutchEngaged: (Boolean) -> Unit = {},
  onUpdateClutchKeybind: (String) -> Unit = {},
  onUpdateClutchToggle: (Boolean) -> Unit = {},
  onUpdateIsControllable: (Boolean) -> Unit = {},
  onUpdateDurability: (Float) -> Unit = {},
  onUpdatePistonHeight: (Float) -> Unit = {},
  onUpdatePistonKeybind: (String) -> Unit = {},
  onUpdatePistonToggle: (Boolean) -> Unit = {},
  onUpdateValveKeybind: (String) -> Unit = {},
  onUpdateValveToggle: (Boolean) -> Unit = {},
  onUpdateValveOpen: (Boolean) -> Unit = {},
  onUpdateSpringKeybind: (String) -> Unit = {},
  onUpdateTntForce: (Float) -> Unit = {},
  onUpdateTntRange: (Float) -> Unit = {},
  onUpdateTntPower: (Float) -> Unit = {},
  onUpdateGunpowderCompressed: (Int) -> Unit = {},
  onUpdatePressureMeterTarget: (String) -> Unit = {},
  onUpdateReliefPsuLimit: (Float) -> Unit = {},
  onUpdateFlowPercent: (Float) -> Unit = {},
  onUpdateFlowKeybinds: (String?, String?) -> Unit = { _, _ -> },
  onUpdateGasOutputKeybind: (String) -> Unit = {},
  onUpdateGasOutputToggle: (Boolean) -> Unit = {},
  onUpdateServoKeybinds: (String?, String?) -> Unit = { _, _ -> },
  onUpdateServoKeyAngleStep: (Float) -> Unit = {},
  onUpdateGovernorTargetRpm: (Float) -> Unit = {},
  onUpdateTachometerTarget: (String) -> Unit = {},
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
      vehiclePulleys = vehiclePulleys,
      vehiclePipes = vehiclePipes,
      buildToolMode = buildToolMode,
      pendingWeldPartId = pendingWeldPartId,
      pendingConnectPartId = pendingConnectPartId,
      pendingPipePartId = pendingPipePartId,
      selectedPart = if (buildToolMode != BuildToolMode.MOVE) null else selectedPart,
      cameraOffset = cameraOffset,
      cellPx = cellPx,
      trayGhostType = trayDragType,
      trayGhostGrid = trayDragType?.let { rootToGrid(trayDragPosRoot) },
      onBoundsChanged = { rootPos, sz ->
        canvasOriginRoot = rootPos
        canvasSizePx = sz
      },
      onTapPart = { partId ->
        when (buildToolMode) {
          BuildToolMode.WELD -> if (partId != null) onWeldTapPart(partId)
          BuildToolMode.CONNECT -> if (partId != null) onConnectTapPart(partId)
          BuildToolMode.PIPE -> if (partId != null) onPipeTapPart(partId)
          BuildToolMode.MOVE -> onSelectPart(partId)
        }
      },
      onWeldTogglePair = onWeldTogglePair,
      onConnectTogglePair = onConnectTogglePair,
      onPipeTogglePair = onPipeTogglePair,
      onMovePart = onMovePart,
      onScaleHorizontally = onScaleHorizontally,
      onScaleVertically = onScaleVertically,
      onPan = onPan,
      onZoom = onZoom,
    )

    // 1b. Left Vertical Ingrounds Tool Rail (Move / Weld / Connect / Pipe)
    VehicleBuildToolsRail(
      activeToolMode = buildToolMode,
      weldCount = vehicleWelds.size,
      pulleyCount = vehiclePulleys.size,
      pipeCount = vehiclePipes.size,
      onSelectTool = onSelectBuildToolMode,
      modifier = Modifier.align(Alignment.CenterStart),
    )

    // Subtle status pill when Weld or Connect tool is active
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
    } else if (buildToolMode == BuildToolMode.CONNECT) {
      Row(
        modifier =
          Modifier
            .align(Alignment.TopCenter)
            .statusBarsPadding()
            .padding(top = 10.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(SurfacePanel.copy(alpha = 0.94f))
            .border(1.dp, PulleyRopeAmber.copy(alpha = 0.75f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("connect_tool_hint_banner"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Rounded.Sync,
          contentDescription = null,
          tint = PulleyRopeAmber,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text =
            if (pendingConnectPartId == null) "Connect: tap or drag pulley to link Rotation ↔ Movement"
            else "Connect: tap 2nd pulley hub to link / unlink",
          style = MaterialTheme.typography.labelMedium,
          color = TextPrimary,
          fontWeight = FontWeight.SemiBold,
        )
      }
    } else if (buildToolMode == BuildToolMode.PIPE) {
      Row(
        modifier =
          Modifier
            .align(Alignment.TopCenter)
            .statusBarsPadding()
            .padding(top = 10.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(SurfacePanel.copy(alpha = 0.94f))
            .border(1.dp, PipeTeal.copy(alpha = 0.8f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("pipe_tool_hint_banner"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Rounded.Plumbing,
          contentDescription = null,
          tint = PipeTeal,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text =
            if (pendingPipePartId == null) "Pipe: tap or drag gas port (Air Pump, Tank, Bag, Shutoff, Relief, Flow, Out, Piston)"
            else "Pipe: tap 2nd compatible gas port to link / unlink",
          style = MaterialTheme.typography.labelMedium,
          color = TextPrimary,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }

    // 2. Top-Right Grid/Rotation Dropdown beside Configuration Panel
    // V3.05: Pressure Meter exclusively targets gas-storage blocks (Air Tank / Air Bag)
    val pressureTargets =
      remember(parts) {
        parts
          .filter { it.type.gasRole == GasPortRole.STORAGE }
          .map { it.id to "${it.type.shortLabel} #${it.tag}" }
      }
    val tachometerTargets =
      remember(parts) {
        parts
          .filter { it.type.rotationRole != RotationPortRole.NONE }
          .map { it.id to "${it.type.shortLabel} #${it.tag}" }
      }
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
        pressureTargets = pressureTargets,
        tachometerTargets = tachometerTargets,
        onRotate = onRotateSelected,
        onOpenConnections = { selectedPart?.let { onOpenConnectionsForPart(it.id) } },
        onDelete = onDeleteSelected,
        onUpdateWheelWedged = onUpdateWheelWedged,
        onUpdateWheelFlipWedge = onUpdateWheelFlipWedge,
        onUpdateRadarVision = onUpdateRadarVision,
        onUpdateSeparatorForce = onUpdateSeparatorForce,
        onUpdateSeparatorKeybind = onUpdateSeparatorKeybind,
        onUpdateSuspensionStiffness = onUpdateSuspensionStiffness,
        onUpdateSuspensionDamping = onUpdateSuspensionDamping,
        onUpdateIonexThrust = onUpdateIonexThrust,
        onUpdateIonexPower = onUpdateIonexPower,
        onUpdateIonexKeybind = onUpdateIonexKeybind,
        onUpdateWheelMaxSpeed = onUpdateWheelMaxSpeed,
        onUpdateWheelTorque = onUpdateWheelTorque,
        onUpdateWheelKeybinds = onUpdateWheelKeybinds,
        onUpdateTrackKeybinds = onUpdateTrackKeybinds,
        onUpdatePropellerThrust = onUpdatePropellerThrust,
        onUpdatePropellerPower = onUpdatePropellerPower,
        onUpdatePropellerKeybinds = onUpdatePropellerKeybinds,
        onUpdateMotorForce = onUpdateMotorForce,
        onUpdateMotorKeybind = onUpdateMotorKeybind,
        onUpdateMotorToggle = onUpdateMotorToggle,
        onUpdateClutchEngaged = onUpdateClutchEngaged,
        onUpdateClutchKeybind = onUpdateClutchKeybind,
        onUpdateClutchToggle = onUpdateClutchToggle,
        onUpdateIsControllable = onUpdateIsControllable,
        onUpdateDurability = onUpdateDurability,
        onUpdatePistonHeight = onUpdatePistonHeight,
        onUpdatePistonKeybind = onUpdatePistonKeybind,
        onUpdatePistonToggle = onUpdatePistonToggle,
        onUpdateValveKeybind = onUpdateValveKeybind,
        onUpdateValveToggle = onUpdateValveToggle,
        onUpdateValveOpen = onUpdateValveOpen,
        onUpdateSpringKeybind = onUpdateSpringKeybind,
        onUpdateTntForce = onUpdateTntForce,
        onUpdateTntRange = onUpdateTntRange,
        onUpdateTntPower = onUpdateTntPower,
        onUpdateGunpowderCompressed = onUpdateGunpowderCompressed,
        onUpdatePressureMeterTarget = onUpdatePressureMeterTarget,
        onUpdateReliefPsuLimit = onUpdateReliefPsuLimit,
        onUpdateFlowPercent = onUpdateFlowPercent,
        onUpdateFlowKeybinds = onUpdateFlowKeybinds,
        onUpdateGasOutputKeybind = onUpdateGasOutputKeybind,
        onUpdateGasOutputToggle = onUpdateGasOutputToggle,
        onUpdateServoKeybinds = onUpdateServoKeybinds,
        onUpdateServoKeyAngleStep = onUpdateServoKeyAngleStep,
        onUpdateGovernorTargetRpm = onUpdateGovernorTargetRpm,
        onUpdateTachometerTarget = onUpdateTachometerTarget,
      )
    }

    // 3. Bottom Build Menu Dock (centered compact tray, reserving bottom-right for global utilities)
    VehicleBuildBottomDock(
      activeBuildLayer = activeBuildLayer,
      controlMode = controlMode,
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
  pulleyCount: Int,
  pipeCount: Int,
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
    BuildToolRailButton(
      selected = activeToolMode == BuildToolMode.CONNECT,
      accent = PulleyRopeAmber,
      contentDescription = "Connect Rotational Pulley",
      badgeText = if (pulleyCount > 0) pulleyCount.toString() else null,
      testTag = "build_tool_connect",
      onClick = { onSelectTool(BuildToolMode.CONNECT) },
      icon = Icons.Rounded.Sync,
    )
    BuildToolRailButton(
      selected = activeToolMode == BuildToolMode.PIPE,
      accent = PipeTeal,
      contentDescription = "Pipe Tool (Air / Pressure)",
      badgeText = if (pipeCount > 0) pipeCount.toString() else null,
      testTag = "build_tool_pipe",
      onClick = { onSelectTool(BuildToolMode.PIPE) },
      icon = Icons.Rounded.Plumbing,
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
  vehiclePulleys: List<PulleyConnection> = emptyList(),
  vehiclePipes: List<PipeConnection> = emptyList(),
  buildToolMode: BuildToolMode,
  pendingWeldPartId: String?,
  pendingConnectPartId: String? = null,
  pendingPipePartId: String? = null,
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
  onConnectTogglePair: (String, String) -> Unit = { _, _ -> },
  onPipeTogglePair: (String, String) -> Unit = { _, _ -> },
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
  val latestOnConnectTogglePair by rememberUpdatedState(onConnectTogglePair)
  val latestOnPipeTogglePair by rememberUpdatedState(onPipeTogglePair)
  val latestOnMovePart by rememberUpdatedState(onMovePart)
  val latestOnScaleH by rememberUpdatedState(onScaleHorizontally)
  val latestOnScaleV by rememberUpdatedState(onScaleVertically)
  val latestOnPan by rememberUpdatedState(onPan)
  val latestOnZoom by rememberUpdatedState(onZoom)
  var weldDragFromPartId by remember { mutableStateOf<String?>(null) }
  var weldDragPointerPx by remember { mutableStateOf<Offset?>(null) }
  var connectDragFromPartId by remember { mutableStateOf<String?>(null) }
  var connectDragPointerPx by remember { mutableStateOf<Offset?>(null) }
  var pipeDragFromPartId by remember { mutableStateOf<String?>(null) }
  var pipeDragPointerPx by remember { mutableStateOf<Offset?>(null) }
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
              val targetLayer = if (latestToolMode != BuildToolMode.MOVE) 1 else latestActiveLayer
              val hit = latestParts.lastOrNull { it.buildLayer == targetLayer && it.containsPoint(wx, wy, padding = 0.25f) }
              if (hit != null) {
                when (latestToolMode) {
                  BuildToolMode.MOVE -> {
                    dragPartId = hit.id
                    dragStartPartPos = hit.gridX to hit.gridY
                  }
                  BuildToolMode.WELD -> {
                    weldDragFromPartId = hit.id
                    weldDragPointerPx = down.position
                  }
                  BuildToolMode.CONNECT -> {
                    if (hit.type.rotationRole != RotationPortRole.NONE) {
                      connectDragFromPartId = hit.id
                      connectDragPointerPx = down.position
                    }
                  }
                  BuildToolMode.PIPE -> {
                    if (hit.type.gasRole != GasPortRole.NONE) {
                      pipeDragFromPartId = hit.id
                      pipeDragPointerPx = down.position
                    }
                  }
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
                      val cOriginId = connectDragFromPartId
                      val pOriginId = pipeDragFromPartId
                      val movingId = dragPartId
                      if (latestToolMode == BuildToolMode.WELD && wOriginId != null) {
                        weldDragPointerPx = primary.position
                      } else if (latestToolMode == BuildToolMode.CONNECT && cOriginId != null) {
                        connectDragPointerPx = primary.position
                      } else if (latestToolMode == BuildToolMode.PIPE && pOriginId != null) {
                        pipeDragPointerPx = primary.position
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
            val finalConnectOrigin = connectDragFromPartId
            val finalConnectPtr = connectDragPointerPx
            val finalPipeOrigin = pipeDragFromPartId
            val finalPipePtr = pipeDragPointerPx
            weldDragFromPartId = null
            weldDragPointerPx = null
            connectDragFromPartId = null
            connectDragPointerPx = null
            pipeDragFromPartId = null
            pipeDragPointerPx = null

            if (movedPastSlop && !wasMultiTouch && latestToolMode == BuildToolMode.WELD && finalWeldOrigin != null && finalWeldPtr != null) {
              val wxEnd = (finalWeldPtr.x - ox0) / cPx0
              val wyEnd = (finalWeldPtr.y - oy0) / cPx0
              val target = latestParts.lastOrNull {
                it.buildLayer == 1 && it.id != finalWeldOrigin && it.containsPoint(wxEnd, wyEnd, padding = 0.35f)
              }
              if (target != null) {
                latestOnWeldTogglePair(finalWeldOrigin, target.id)
              }
            } else if (movedPastSlop && !wasMultiTouch && latestToolMode == BuildToolMode.CONNECT && finalConnectOrigin != null && finalConnectPtr != null) {
              val wxEnd = (finalConnectPtr.x - ox0) / cPx0
              val wyEnd = (finalConnectPtr.y - oy0) / cPx0
              val target = latestParts.lastOrNull {
                it.buildLayer == 1 &&
                  it.id != finalConnectOrigin &&
                  it.type.rotationRole != RotationPortRole.NONE &&
                  it.containsPoint(wxEnd, wyEnd, padding = 0.35f)
              }
              if (target != null) {
                latestOnConnectTogglePair(finalConnectOrigin, target.id)
              }
            } else if (movedPastSlop && !wasMultiTouch && latestToolMode == BuildToolMode.PIPE && finalPipeOrigin != null && finalPipePtr != null) {
              val wxEnd = (finalPipePtr.x - ox0) / cPx0
              val wyEnd = (finalPipePtr.y - oy0) / cPx0
              val target = latestParts.lastOrNull {
                it.buildLayer == 1 &&
                  it.id != finalPipeOrigin &&
                  it.containsPoint(wxEnd, wyEnd, padding = 0.35f)
              }
              if (target != null) {
                latestOnPipeTogglePair(finalPipeOrigin, target.id)
              }
            } else if (!movedPastSlop && !wasMultiTouch) {
              val wx = (down.position.x - ox0) / cPx0
              val wy = (down.position.y - oy0) / cPx0
              val targetLayer = if (latestToolMode != BuildToolMode.MOVE) 1 else latestActiveLayer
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

    // Draw placed vehicle parts: Layer 2 (legacy) first, then Layer 1 (with auto Layer 2 backing!)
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
      val isSelected =
        selectedPart?.id == part.id ||
          pendingWeldPartId == part.id ||
          pendingConnectPartId == part.id ||
          pendingPipePartId == part.id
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
        showAutoLayer2Backing = true,
      )
    }

    // Draw Pulley belt connections between rotational parts
    for (pulley in vehiclePulleys) {
      val a = partsById[pulley.fromPartId] ?: continue
      val b = partsById[pulley.toPartId] ?: continue
      val pa = Offset(ox + a.centerX * cellPx, oy + a.centerY * cellPx)
      val pb = Offset(ox + b.centerX * cellPx, oy + b.centerY * cellPx)
      drawPulleyBeltPair(
        centerA = pa,
        centerB = pb,
        radiusA = (a.pulleyRadius * cellPx * 0.48f).coerceIn(5f, 16f),
        radiusB = (b.pulleyRadius * cellPx * 0.48f).coerceIn(5f, 16f),
        alphaMultiplier = 0.92f,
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

    // Connect Tool Mode: draw pulley hub dots inside Rotation & Movement parts
    if (buildToolMode == BuildToolMode.CONNECT) {
      for (part in parts) {
        if (part.buildLayer != 1 || part.type.rotationRole == RotationPortRole.NONE) continue
        val pc = Offset(ox + part.centerX * cellPx, oy + part.centerY * cellPx)
        val isOrigin = pendingConnectPartId == part.id || connectDragFromPartId == part.id
        val hubColor =
          when {
            isOrigin -> AccentCyan
            part.type.rotationRole == RotationPortRole.OUTPUT -> MotorElectricBlue
            part.type.rotationRole == RotationPortRole.RELAY -> FlywheelBrassGold
            else -> ActionConfirmGreen
          }
        drawCircle(color = AmoledBlack, radius = if (isOrigin) 13.5f else 10.5f, center = pc)
        drawCircle(color = hubColor, radius = if (isOrigin) 10.5f else 7.6f, center = pc)
        drawCircle(color = Color.White.copy(alpha = 0.9f), radius = if (isOrigin) 10.5f else 7.6f, center = pc, style = Stroke(1.8f))
      }
      val dragOrigin = connectDragFromPartId?.let { partsById[it] }
      val dragPtr = connectDragPointerPx
      if (dragOrigin != null && dragPtr != null) {
        val start = Offset(ox + dragOrigin.centerX * cellPx, oy + dragOrigin.centerY * cellPx)
        drawLine(
          color = PulleyRopeAmber,
          start = start,
          end = dragPtr,
          strokeWidth = 3.6f,
          pathEffect = weldDashEffect,
        )
        drawCircle(color = PulleyRopeAmber, radius = 6.5f, center = dragPtr)
      }
    }

    // V2.9: Draw Pipe connections between gas/air/pressure parts
    for (pipe in vehiclePipes) {
      val a = partsById[pipe.fromPartId] ?: continue
      val b = partsById[pipe.toPartId] ?: continue
      val pa = Offset(ox + a.centerX * cellPx, oy + a.centerY * cellPx)
      val pb = Offset(ox + b.centerX * cellPx, oy + b.centerY * cellPx)
      drawLine(
        color = PipeTeal.copy(alpha = 0.9f),
        start = pa,
        end = pb,
        strokeWidth = 6.5f,
        cap = StrokeCap.Round,
      )
      drawLine(
        color = PipeHighlight.copy(alpha = 0.7f),
        start = pa,
        end = pb,
        strokeWidth = 2.2f,
        cap = StrokeCap.Round,
      )
      drawCircle(color = AmoledBlack, radius = 6.5f, center = pa)
      drawCircle(color = PipeTeal, radius = 4.4f, center = pa)
      drawCircle(color = AmoledBlack, radius = 6.5f, center = pb)
      drawCircle(color = PipeTeal, radius = 4.4f, center = pb)
    }

    // Pipe Tool Mode: draw port dots only on pressure/gas-capable parts
    if (buildToolMode == BuildToolMode.PIPE) {
      for (part in parts) {
        if (part.buildLayer != 1 || part.type.gasRole == GasPortRole.NONE) continue
        val pc = Offset(ox + part.centerX * cellPx, oy + part.centerY * cellPx)
        val isOrigin = pendingPipePartId == part.id || pipeDragFromPartId == part.id
        val portColor =
          when {
            isOrigin -> AccentCyan
            part.type.gasRole == GasPortRole.SOURCE -> AirPumpBlue
            part.type.gasRole == GasPortRole.STORAGE -> PipeTeal
            part.type.gasRole == GasPortRole.VALVE -> ValveAmber
            part.type.gasRole == GasPortRole.CONSUMER -> PneumaticPistonRod
            else -> PressureMeterEmerald
          }
        drawCircle(color = AmoledBlack, radius = if (isOrigin) 13.5f else 10.5f, center = pc)
        drawCircle(color = portColor, radius = if (isOrigin) 10.5f else 7.6f, center = pc)
        drawCircle(color = Color.White.copy(alpha = 0.9f), radius = if (isOrigin) 10.5f else 7.6f, center = pc, style = Stroke(1.8f))
      }
      val dragOrigin = pipeDragFromPartId?.let { partsById[it] }
      val dragPtr = pipeDragPointerPx
      if (dragOrigin != null && dragPtr != null) {
        val start = Offset(ox + dragOrigin.centerX * cellPx, oy + dragOrigin.centerY * cellPx)
        drawLine(
          color = PipeHighlight,
          start = start,
          end = dragPtr,
          strokeWidth = 4.0f,
          pathEffect = weldDashEffect,
        )
        drawCircle(color = PipeTeal, radius = 6.5f, center = dragPtr)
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

fun DrawScope.drawPulleyBeltPair(
  centerA: Offset,
  centerB: Offset,
  radiusA: Float,
  radiusB: Float,
  alphaMultiplier: Float = 1f,
) {
  val dx = centerB.x - centerA.x
  val dy = centerB.y - centerA.y
  val dist = hypot(dx, dy)
  if (dist > 2f) {
    val nx = -dy / dist
    val ny = dx / dist
    val a1 = Offset(centerA.x + nx * radiusA, centerA.y + ny * radiusA)
    val b1 = Offset(centerB.x + nx * radiusB, centerB.y + ny * radiusB)
    val a2 = Offset(centerA.x - nx * radiusA, centerA.y - ny * radiusA)
    val b2 = Offset(centerB.x - nx * radiusB, centerB.y - ny * radiusB)
    drawLine(
      color = PulleyRopeShadow.copy(alpha = 0.85f * alphaMultiplier),
      start = a1,
      end = b1,
      strokeWidth = 5f,
    )
    drawLine(
      color = PulleyRopeShadow.copy(alpha = 0.85f * alphaMultiplier),
      start = a2,
      end = b2,
      strokeWidth = 5f,
    )
    drawLine(
      color = PulleyRopeAmber.copy(alpha = 0.92f * alphaMultiplier),
      start = a1,
      end = b1,
      strokeWidth = 2.4f,
    )
    drawLine(
      color = PulleyRopeAmber.copy(alpha = 0.92f * alphaMultiplier),
      start = a2,
      end = b2,
      strokeWidth = 2.4f,
    )
  }
  drawCircle(color = PulleyRopeShadow.copy(alpha = alphaMultiplier), radius = 6.2f, center = centerA)
  drawCircle(color = PulleyRopeAmber.copy(alpha = alphaMultiplier), radius = 3.8f, center = centerA)
  drawCircle(color = PulleyRopeShadow.copy(alpha = alphaMultiplier), radius = 6.2f, center = centerB)
  drawCircle(color = PulleyRopeAmber.copy(alpha = alphaMultiplier), radius = 3.8f, center = centerB)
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
  casterFlipDir: Float = 1f,
  clutchEngaged: Boolean = true,
  rotationalSupply: Float = 0f,
  showAutoLayer2Backing: Boolean = false,
  flywheelAngleRad: Float = 0f,
  propellerAngleRad: Float = 0f,
  prismaticOffsetRatio: Float = 0f,
  pistonExtension: Float = 0f,
  springExtension: Float = 0f,
  valveOpen: Boolean = part.valveOpen,
  pressureRatio: Float = 0f,
  durabilityRatio: Float = 1f,
  reliefValveOpen: Boolean = false,
  flowPercent: Float = part.flowPercent,
  gasOutputActive: Boolean = false,
  rpmValue: Float = 0f,
) {
  val strokeColor = (if (isSelected) AccentCyan else VehicleBlockStroke).copy(alpha = alphaMultiplier)
  val strokeWidth = if (isSelected) 2.6f else 1.5f
  val scaleX = if (part.width > 0.001f) partSize.width / part.width else 1f
  val scaleY = if (part.height > 0.001f) partSize.height / part.height else 1f
  val rot = ((part.rotationSteps % 4) + 4) % 4
  val customDeg = part.rotationAngleDeg
  val isUpwardRotatableModel =
    part.type == VehiclePartType.SPRING_LOADED ||
      part.type == VehiclePartType.PNEUMATIC_PISTON ||
      part.type == VehiclePartType.GAS_OUTPUT
  val needsCustomRotate =
    (isUpwardRotatableModel && (rot != 0 || customDeg != null)) ||
      (customDeg != null &&
        part.type != VehiclePartType.WEDGE_1X1 &&
        part.type != VehiclePartType.WHEEL_2X2 &&
        kotlin.math.abs(customDeg - rot * 90f) > 0.1f)
  val centerPivot = Offset(topLeft.x + partSize.width * 0.5f, topLeft.y + partSize.height * 0.5f)
  val drawBody: DrawScope.() -> Unit = {
  // V2.8: Automatic Layer 2 structural backing rendered behind Layer 1 contents
  if (showAutoLayer2Backing) {
    val backOffset = 3.2f
    val backTopLeft = Offset(topLeft.x + backOffset, topLeft.y + backOffset)
    when (part.type) {
      VehiclePartType.WEDGE_1X1 -> {
        val poly = VehicleHitboxes.partGridPolygon(part)
        val backPath = scratchPath?.apply { reset() } ?: Path()
        if (poly.isNotEmpty()) {
          backPath.moveTo(
            backTopLeft.x + (poly[0].x - part.gridX) * scaleX,
            backTopLeft.y + (poly[0].y - part.gridY) * scaleY,
          )
          for (i in 1 until poly.size) {
            backPath.lineTo(
              backTopLeft.x + (poly[i].x - part.gridX) * scaleX,
              backTopLeft.y + (poly[i].y - part.gridY) * scaleY,
            )
          }
          backPath.close()
        }
        drawPath(path = backPath, color = AutoLayer2BackingFill.copy(alpha = 0.72f * alphaMultiplier))
        drawPath(
          path = backPath,
          color = AutoLayer2BackingStroke.copy(alpha = 0.65f * alphaMultiplier),
          style = Stroke(width = 1.1f),
        )
      }
      VehiclePartType.WHEEL_2X2,
      VehiclePartType.CASTER,
      -> {
        val r = minOf(partSize.width, partSize.height) * 0.44f
        val bc = Offset(topLeft.x + partSize.width * 0.5f + backOffset, topLeft.y + partSize.height * 0.5f + backOffset)
        drawCircle(color = AutoLayer2BackingFill.copy(alpha = 0.68f * alphaMultiplier), radius = r, center = bc)
      }
      VehiclePartType.TRACKS -> {
        val cornerR = minOf(partSize.width, partSize.height) * 0.46f
        drawRoundRect(
          color = AutoLayer2BackingFill.copy(alpha = 0.72f * alphaMultiplier),
          topLeft = backTopLeft,
          size = partSize,
          cornerRadius = CornerRadius(cornerR),
        )
      }
      VehiclePartType.PROPELLER -> {
        // Propeller is NOT a square block; omit square background plate
      }
      else -> {
        drawRoundRect(
          color = AutoLayer2BackingFill.copy(alpha = 0.74f * alphaMultiplier),
          topLeft = backTopLeft,
          size = partSize,
          cornerRadius = CornerRadius(5f),
        )
        drawRoundRect(
          color = AutoLayer2BackingStroke.copy(alpha = 0.65f * alphaMultiplier),
          topLeft = backTopLeft,
          size = partSize,
          cornerRadius = CornerRadius(5f),
          style = Stroke(width = 1.1f),
        )
      }
    }
  }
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

      // 1. Sleek solid tire & rim (never glows orange when moving)
      val rimStrokeColor = (if (isSelected) AccentCyan else VehicleWheelTread).copy(alpha = alphaMultiplier)
      drawCircle(color = VehicleWheelTire.copy(alpha = alphaMultiplier), radius = radius, center = center)
      drawCircle(
        color = rimStrokeColor,
        radius = radius,
        center = center,
        style = Stroke(width = if (isSelected) 2.8f else 1.8f),
      )
      drawCircle(color = VehicleWheelRim.copy(alpha = 0.28f * alphaMultiplier), radius = radius * 0.56f, center = center)
      drawCircle(
        color = VehicleWheelRim.copy(alpha = alphaMultiplier),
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
      drawPath(path = capPath, color = VehicleWheelFender.copy(alpha = alphaMultiplier))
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
      // Center chevron rotated to match the hazard split-seam bar on all 4 facings
      val chevPivot = Offset(topLeft.x + partSize.width * 0.5f, topLeft.y + partSize.height * 0.5f)
      val half = minOf(partSize.width, partSize.height) * 0.16f
      val chevPath = scratchPath?.apply { reset() } ?: Path()
      chevPath.moveTo(chevPivot.x - half, chevPivot.y + half * 0.5f)
      chevPath.lineTo(chevPivot.x, chevPivot.y - half * 0.5f)
      chevPath.lineTo(chevPivot.x + half, chevPivot.y + half * 0.5f)
      rotate(degrees = rot * 90f, pivot = chevPivot) {
        drawPath(
          path = chevPath,
          color = SeparatorAccentAmber.copy(alpha = fillAlpha),
          style = Stroke(width = 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
      }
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

    VehiclePartType.REVOLUTE_JOINT -> {
      val fillAlpha = alphaMultiplier
      drawRoundRect(
        color = VehicleBlockFill.copy(alpha = fillAlpha),
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(5f),
      )
      drawRoundRect(
        color = (if (isSelected) AccentCyan else JointPivotTeal).copy(alpha = fillAlpha),
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(5f),
        style = Stroke(width = strokeWidth + 0.4f),
      )
      val barThick = (minOf(partSize.width, partSize.height) * 0.17f).coerceAtLeast(4f)
      when (rot) {
        0 -> drawRect(color = JointPivotTeal.copy(alpha = fillAlpha), topLeft = topLeft, size = Size(partSize.width, barThick))
        1 -> drawRect(color = JointPivotTeal.copy(alpha = fillAlpha), topLeft = Offset(topLeft.x + partSize.width - barThick, topLeft.y), size = Size(barThick, partSize.height))
        2 -> drawRect(color = JointPivotTeal.copy(alpha = fillAlpha), topLeft = Offset(topLeft.x, topLeft.y + partSize.height - barThick), size = Size(partSize.width, barThick))
        else -> drawRect(color = JointPivotTeal.copy(alpha = fillAlpha), topLeft = topLeft, size = Size(barThick, partSize.height))
      }
      val cx = topLeft.x + partSize.width * 0.5f
      val cy = topLeft.y + partSize.height * 0.5f
      val r = minOf(partSize.width, partSize.height) * 0.25f
      drawCircle(color = JointPivotTeal.copy(alpha = 0.25f * fillAlpha), radius = r * 1.2f, center = Offset(cx, cy))
      drawCircle(color = JointPivotTeal.copy(alpha = fillAlpha), radius = r, center = Offset(cx, cy), style = Stroke(2.2f))
      drawCircle(color = Color.White.copy(alpha = 0.85f * fillAlpha), radius = r * 0.36f, center = Offset(cx, cy))
    }

    VehiclePartType.PRISMATIC_JOINT -> {
      val fillAlpha = alphaMultiplier
      drawRoundRect(
        color = VehicleBlockFill.copy(alpha = fillAlpha),
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(5f),
      )
      drawRoundRect(
        color = (if (isSelected) AccentCyan else PrismaticTrackCyan).copy(alpha = fillAlpha),
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(5f),
        style = Stroke(width = strokeWidth + 0.4f),
      )
      val barThick = (minOf(partSize.width, partSize.height) * 0.17f).coerceAtLeast(4f)
      when (rot) {
        0 -> drawRect(color = PrismaticTrackCyan.copy(alpha = fillAlpha), topLeft = topLeft, size = Size(partSize.width, barThick))
        1 -> drawRect(color = PrismaticTrackCyan.copy(alpha = fillAlpha), topLeft = Offset(topLeft.x + partSize.width - barThick, topLeft.y), size = Size(barThick, partSize.height))
        2 -> drawRect(color = PrismaticTrackCyan.copy(alpha = fillAlpha), topLeft = Offset(topLeft.x, topLeft.y + partSize.height - barThick), size = Size(partSize.width, barThick))
        else -> drawRect(color = PrismaticTrackCyan.copy(alpha = fillAlpha), topLeft = topLeft, size = Size(barThick, partSize.height))
      }
      val cx = topLeft.x + partSize.width * 0.5f
      val cy = topLeft.y + partSize.height * 0.5f
      val isVertSlide = rot == 1 || rot == 3
      val railHalfSpan = (if (isVertSlide) partSize.height else partSize.width) * 0.43f
      val slidePx = prismaticOffsetRatio.coerceIn(-1f, 1f) * (railHalfSpan * 0.72f)
      val tickHalf = minOf(partSize.width, partSize.height) * 0.14f
      if (isVertSlide) {
        drawLine(
          PrismaticTrackCyan.copy(alpha = 0.75f * fillAlpha),
          Offset(cx, cy - railHalfSpan),
          Offset(cx, cy + railHalfSpan),
          strokeWidth = 2.6f,
          cap = StrokeCap.Round,
        )
        drawLine(PrismaticTrackCyan.copy(alpha = fillAlpha), Offset(cx - tickHalf, cy - railHalfSpan), Offset(cx + tickHalf, cy - railHalfSpan), strokeWidth = 2f)
        drawLine(PrismaticTrackCyan.copy(alpha = fillAlpha), Offset(cx - tickHalf, cy + railHalfSpan), Offset(cx + tickHalf, cy + railHalfSpan), strokeWidth = 2f)
        val carY = cy + slidePx
        drawRoundRect(
          color = PrismaticTrackCyan.copy(alpha = fillAlpha),
          topLeft = Offset(cx - partSize.width * 0.22f, carY - minOf(partSize.width, partSize.height) * 0.16f),
          size = Size(partSize.width * 0.44f, minOf(partSize.width, partSize.height) * 0.32f),
          cornerRadius = CornerRadius(3f),
        )
      } else {
        drawLine(
          PrismaticTrackCyan.copy(alpha = 0.75f * fillAlpha),
          Offset(cx - railHalfSpan, cy),
          Offset(cx + railHalfSpan, cy),
          strokeWidth = 2.6f,
          cap = StrokeCap.Round,
        )
        drawLine(PrismaticTrackCyan.copy(alpha = fillAlpha), Offset(cx - railHalfSpan, cy - tickHalf), Offset(cx - railHalfSpan, cy + tickHalf), strokeWidth = 2f)
        drawLine(PrismaticTrackCyan.copy(alpha = fillAlpha), Offset(cx + railHalfSpan, cy - tickHalf), Offset(cx + railHalfSpan, cy + tickHalf), strokeWidth = 2f)
        val carX = cx + slidePx
        drawRoundRect(
          color = PrismaticTrackCyan.copy(alpha = fillAlpha),
          topLeft = Offset(carX - minOf(partSize.width, partSize.height) * 0.16f, cy - partSize.height * 0.22f),
          size = Size(minOf(partSize.width, partSize.height) * 0.32f, partSize.height * 0.44f),
          cornerRadius = CornerRadius(3f),
        )
      }
    }

    VehiclePartType.CASTER -> {
      val fillAlpha = alphaMultiplier
      val flip = if (casterFlipDir >= 0f) 1f else -1f
      val cx = topLeft.x + partSize.width * 0.5f
      val mountH = (partSize.height * 0.2f).coerceAtLeast(4f)
      // Top mounting bracket
      drawRoundRect(
        color = CasterForkSteel.copy(alpha = fillAlpha),
        topLeft = Offset(topLeft.x + partSize.width * 0.18f, topLeft.y),
        size = Size(partSize.width * 0.64f, mountH),
        cornerRadius = CornerRadius(3f),
      )
      // Swivel wheel center trails opposite/along casterFlipDir
      val wheelR = minOf(partSize.width, partSize.height) * 0.29f
      val wheelCenter =
        Offset(
          x = cx + flip * partSize.width * 0.16f,
          y = topLeft.y + partSize.height - wheelR - 1f,
        )
      // Angled steel fork arm
      drawLine(
        color = (if (isSelected) AccentCyan else CasterForkSteel).copy(alpha = fillAlpha),
        start = Offset(cx, topLeft.y + mountH * 0.7f),
        end = wheelCenter,
        strokeWidth = (minOf(partSize.width, partSize.height) * 0.15f).coerceAtLeast(3.5f),
      )
      drawCircle(color = VehicleWheelTire.copy(alpha = fillAlpha), radius = wheelR, center = wheelCenter)
      drawCircle(
        color = (if (isSelected) AccentCyan else CasterForkSteel).copy(alpha = fillAlpha),
        radius = wheelR,
        center = wheelCenter,
        style = Stroke(width = 2f),
      )
      drawCircle(color = VehicleWheelRim.copy(alpha = fillAlpha), radius = wheelR * 0.32f, center = wheelCenter)
      // V3.0: Distinct gray swivel circle centered on the Caster middle
      val midR = minOf(partSize.width, partSize.height) * 0.18f
      val midCenter = Offset(cx, topLeft.y + partSize.height * 0.5f)
      drawCircle(color = CasterForkSteel.copy(alpha = fillAlpha), radius = midR, center = midCenter)
      drawCircle(
        color = (if (isSelected) AccentCyan else VehicleBlockStroke).copy(alpha = fillAlpha),
        radius = midR,
        center = midCenter,
        style = Stroke(width = 1.6f),
      )
    }

    VehiclePartType.TRACKS -> {
      val fillAlpha = alphaMultiplier
      val heatNorm = ((partHeat - 2f) / 110f).coerceIn(0f, 1f)
      val beltColor = if (heatNorm > 0f) lerp(VehicleWheelTire, NodeBoolOrange, heatNorm * 0.38f) else VehicleWheelTire
      val beltStroke =
        when {
          isSelected -> AccentCyan
          heatNorm > 0f -> lerp(NodeBoolOrange, ErrorRed, heatNorm)
          else -> TrackLinkHighlight
        }
      val minDim = minOf(partSize.width, partSize.height)
      val maxDim = maxOf(partSize.width, partSize.height)
      val horizontal = partSize.width >= partSize.height
      val cornerR = minDim * 0.44f
      val cx = topLeft.x + partSize.width * 0.5f
      val cy = topLeft.y + partSize.height * 0.5f

      // Outer continuous crawler belt
      drawRoundRect(
        color = beltColor.copy(alpha = fillAlpha),
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(cornerR),
      )
      drawRoundRect(
        color = beltStroke.copy(alpha = fillAlpha),
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(cornerR),
        style = Stroke(width = if (isSelected) 2.8f else 2.4f),
      )

      // Recessed dark steel bogie frame inside the belt
      val frameInset = (minDim * 0.14f).coerceAtLeast(3f)
      drawRoundRect(
        color = TrackSteelDark.copy(alpha = 0.94f * fillAlpha),
        topLeft = Offset(topLeft.x + frameInset, topLeft.y + frameInset),
        size = Size((partSize.width - frameInset * 2f).coerceAtLeast(4f), (partSize.height - frameInset * 2f).coerceAtLeast(4f)),
        cornerRadius = CornerRadius((cornerR - frameInset).coerceAtLeast(2f)),
      )

      // Animated tread link cleats moving along the belt with wheelAngleRad (scales with length)
      val phase = ((wheelAngleRad / (2f * PI.toFloat())) % 1f + 1f) % 1f
      val cleatCount = ((maxDim / (minDim * 0.42f)).toInt()).coerceIn(6, 28)
      val runSpan = (maxDim - cornerR * 1.6f).coerceAtLeast(4f)
      for (i in 0 until cleatCount) {
        val frac = (i.toFloat() / cleatCount + phase) % 1f
        val offsetAlong = (frac - 0.5f) * runSpan
        if (horizontal) {
          val tx = cx + offsetAlong
          drawLine(
            color = TrackLinkHighlight.copy(alpha = 0.72f * fillAlpha),
            start = Offset(tx, topLeft.y + 1.2f),
            end = Offset(tx, topLeft.y + frameInset * 0.85f),
            strokeWidth = 2f,
            cap = StrokeCap.Round,
          )
          val bx = cx - offsetAlong
          drawLine(
            color = TrackLinkHighlight.copy(alpha = 0.72f * fillAlpha),
            start = Offset(bx, topLeft.y + partSize.height - 1.2f),
            end = Offset(bx, topLeft.y + partSize.height - frameInset * 0.85f),
            strokeWidth = 2f,
            cap = StrokeCap.Round,
          )
        } else {
          val ty = cy + offsetAlong
          drawLine(
            color = TrackLinkHighlight.copy(alpha = 0.72f * fillAlpha),
            start = Offset(topLeft.x + 1.2f, ty),
            end = Offset(topLeft.x + frameInset * 0.85f, ty),
            strokeWidth = 2f,
            cap = StrokeCap.Round,
          )
          val by = cy - offsetAlong
          drawLine(
            color = TrackLinkHighlight.copy(alpha = 0.72f * fillAlpha),
            start = Offset(topLeft.x + partSize.width - 1.2f, by),
            end = Offset(topLeft.x + partSize.width - frameInset * 0.85f, by),
            strokeWidth = 2f,
            cap = StrokeCap.Round,
          )
        }
      }

      // Central structural rail bar connecting the end sprockets & road wheels
      val endWheelR = minDim * 0.22f
      val endSpan = (maxDim * 0.5f - minDim * 0.32f).coerceAtLeast(3f)
      if (horizontal) {
        drawLine(
          color = CasterForkSteel.copy(alpha = 0.55f * fillAlpha),
          start = Offset(cx - endSpan, cy),
          end = Offset(cx + endSpan, cy),
          strokeWidth = (minDim * 0.10f).coerceAtLeast(2.2f),
        )
      } else {
        drawLine(
          color = CasterForkSteel.copy(alpha = 0.55f * fillAlpha),
          start = Offset(cx, cy - endSpan),
          end = Offset(cx, cy + endSpan),
          strokeWidth = (minDim * 0.10f).coerceAtLeast(2.2f),
        )
      }

      // Small tank sprocket / idler wheels at BOTH ends + dynamic road wheels when resized
      val midWheelR = minDim * 0.29f
      val drawTrackWheel: (Offset, Float, Boolean) -> Unit = { wc, r, isSprocket ->
        drawCircle(color = VehicleWheelFender.copy(alpha = fillAlpha), radius = r, center = wc)
        drawCircle(color = CasterForkSteel.copy(alpha = fillAlpha), radius = r, center = wc, style = Stroke(width = if (isSprocket) 1.5f else 1.8f))
        val spokeCount = if (isSprocket) 3 else 4
        for (s in 0 until spokeCount) {
          val a = wheelAngleRad + (s * 2f * PI.toFloat() / spokeCount)
          drawLine(
            color = PropellerBladeSilver.copy(alpha = 0.65f * fillAlpha),
            start = wc,
            end = Offset(wc.x + cos(a) * r * 0.72f, wc.y + sin(a) * r * 0.72f),
            strokeWidth = 1.4f,
          )
        }
        drawCircle(color = VehicleWheelRim.copy(alpha = fillAlpha), radius = r * 0.34f, center = wc)
      }

      // Both end small little sprocket/idler wheels
      val leftEnd = if (horizontal) Offset(cx - endSpan, cy) else Offset(cx, cy - endSpan)
      val rightEnd = if (horizontal) Offset(cx + endSpan, cy) else Offset(cx, cy + endSpan)
      drawTrackWheel(leftEnd, endWheelR, true)
      drawTrackWheel(rightEnd, endWheelR, true)

      // Dynamic inner road wheels — resizing adds extra wheel models evenly between both end wheels
      val midCount = VehicleHitboxes.trackIntermediateWheelCount(part.width, part.height)
      if (midCount > 0) {
        val innerHalfSpan = (endSpan - endWheelR * 1.15f - midWheelR * 0.9f).coerceAtLeast(0f)
        if (midCount == 1) {
          drawTrackWheel(Offset(cx, cy), midWheelR, false)
        } else {
          for (idx in 0 until midCount) {
            val frac = (idx.toFloat() / (midCount - 1)) * 2f - 1f
            val offsetAlong = frac * innerHalfSpan
            val wc = if (horizontal) Offset(cx + offsetAlong, cy) else Offset(cx, cy + offsetAlong)
            drawTrackWheel(wc, midWheelR, false)
          }
        }
      }
    }

    VehiclePartType.PNEUMATIC_PISTON -> {
      val fillAlpha = alphaMultiplier
      val ext = pistonExtension.coerceIn(0f, part.pistonTargetHeight.coerceAtLeast(1f))
      val rodLenPx = (ext * scaleY).coerceAtLeast(0f)
      // Base cylinder
      drawRoundRect(
        color = PneumaticPistonSlate.copy(alpha = fillAlpha),
        topLeft = Offset(topLeft.x + partSize.width * 0.1f, topLeft.y + partSize.height * 0.25f),
        size = Size(partSize.width * 0.8f, partSize.height * 0.72f),
        cornerRadius = CornerRadius(4f),
      )
      drawRoundRect(
        color = (if (isSelected) AccentCyan else PipeTeal).copy(alpha = fillAlpha),
        topLeft = Offset(topLeft.x + partSize.width * 0.1f, topLeft.y + partSize.height * 0.25f),
        size = Size(partSize.width * 0.8f, partSize.height * 0.72f),
        cornerRadius = CornerRadius(4f),
        style = Stroke(width = strokeWidth),
      )
      // Air hose inlet collar
      drawCircle(
        color = PipeTeal.copy(alpha = fillAlpha),
        radius = minOf(partSize.width, partSize.height) * 0.14f,
        center = Offset(topLeft.x + partSize.width * 0.5f, topLeft.y + partSize.height * 0.62f),
      )
      // Extending piston rod & head plate
      drawRoundRect(
        color = PneumaticPistonRod.copy(alpha = fillAlpha),
        topLeft = Offset(topLeft.x + partSize.width * 0.36f, topLeft.y - rodLenPx + partSize.height * 0.14f),
        size = Size(partSize.width * 0.28f, rodLenPx + partSize.height * 0.22f),
        cornerRadius = CornerRadius(2f),
      )
      drawRoundRect(
        color = (if (isSelected) AccentCyan else CasterForkSteel).copy(alpha = fillAlpha),
        topLeft = Offset(topLeft.x + partSize.width * 0.04f, topLeft.y - rodLenPx),
        size = Size(partSize.width * 0.92f, partSize.height * 0.22f),
        cornerRadius = CornerRadius(3f),
      )
    }

    VehiclePartType.AIR_PUMP -> {
      val fillAlpha = alphaMultiplier
      drawRoundRect(
        color = AirPumpBlue.copy(alpha = 0.88f * fillAlpha),
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(6f),
      )
      drawRoundRect(
        color = (if (isSelected) AccentCyan else PipeHighlight).copy(alpha = fillAlpha),
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(6f),
        style = Stroke(width = strokeWidth),
      )
      val cx = topLeft.x + partSize.width * 0.5f
      val cy = topLeft.y + partSize.height * 0.5f
      val r = minOf(partSize.width, partSize.height) * 0.3f
      drawCircle(color = AmoledBlack.copy(alpha = 0.55f * fillAlpha), radius = r, center = Offset(cx, cy))
      for (i in 0 until 3) {
        val a = flywheelAngleRad + i * (2f * PI.toFloat() / 3f)
        drawLine(
          color = PipeHighlight.copy(alpha = fillAlpha),
          start = Offset(cx, cy),
          end = Offset(cx + cos(a) * r * 0.85f, cy + sin(a) * r * 0.85f),
          strokeWidth = 2.6f,
          cap = StrokeCap.Round,
        )
      }
      drawCircle(color = PipeTeal.copy(alpha = fillAlpha), radius = r * 0.26f, center = Offset(cx, cy))
    }

    VehiclePartType.AIR_BAG -> {
      val fillAlpha = alphaMultiplier
      val clampedRatio = pressureRatio.coerceIn(0f, 1.3f)
      val visualFill = pressureRatio.coerceIn(0f, 1f)
      val inflate = clampedRatio * 0.08f
      val bagFill = if (pressureRatio > 0.85f) lerp(AirBagPlasticFill, DurabilityCriticalRed, ((pressureRatio - 0.85f) * 3f).coerceIn(0f, 1f)) else AirBagPlasticFill
      val bagStroke = if (isSelected) AccentCyan else if (pressureRatio > 0.85f) DurabilityCriticalRed else AirBagPlasticStroke
      val bagTop = topLeft.y - partSize.height * inflate * 0.5f
      val bagLeft = topLeft.x - partSize.width * inflate * 0.5f
      val bagW = partSize.width * (1f + inflate)
      val bagH = partSize.height * (1f + inflate)
      drawRoundRect(
        color = bagFill.copy(alpha = fillAlpha),
        topLeft = Offset(bagLeft, bagTop),
        size = Size(bagW, bagH),
        cornerRadius = CornerRadius(minOf(partSize.width, partSize.height) * 0.36f),
      )
      drawRoundRect(
        color = bagStroke.copy(alpha = fillAlpha),
        topLeft = Offset(bagLeft, bagTop),
        size = Size(bagW, bagH),
        cornerRadius = CornerRadius(minOf(partSize.width, partSize.height) * 0.36f),
        style = Stroke(width = strokeWidth + 0.3f),
      )
      // V3.05: Recessed sight-glass fill tube with ticks and color-graded air fill
      val gaugeW = (partSize.width * 0.30f).coerceAtLeast(6f)
      val gaugeH = partSize.height * 0.64f
      val gaugeX = topLeft.x + (partSize.width - gaugeW) * 0.5f
      val gaugeY = topLeft.y + (partSize.height - gaugeH) * 0.5f
      drawRoundRect(
        color = AmoledBlack.copy(alpha = 0.78f * fillAlpha),
        topLeft = Offset(gaugeX, gaugeY),
        size = Size(gaugeW, gaugeH),
        cornerRadius = CornerRadius(3f),
      )
      val fillColor =
        when {
          pressureRatio > 0.85f -> DurabilityCriticalRed
          pressureRatio > 0.6f -> DurabilityStressAmber
          else -> PipeHighlight
        }
      if (visualFill > 0.01f) {
        val barH = (gaugeH - 2f) * visualFill
        drawRoundRect(
          color = fillColor.copy(alpha = 0.92f * fillAlpha),
          topLeft = Offset(gaugeX + 1f, gaugeY + gaugeH - 1f - barH),
          size = Size((gaugeW - 2f).coerceAtLeast(2f), barH.coerceAtLeast(2f)),
          cornerRadius = CornerRadius(2f),
        )
      }
      val tickColor = TextPrimary.copy(alpha = 0.45f * fillAlpha)
      for (frac in listOf(0.25f, 0.5f, 0.75f)) {
        val ty = gaugeY + gaugeH * (1f - frac)
        drawLine(tickColor, Offset(gaugeX, ty), Offset(gaugeX + gaugeW * 0.42f, ty), 1.1f)
      }
      drawRoundRect(
        color = AirBagPlasticStroke.copy(alpha = 0.85f * fillAlpha),
        topLeft = Offset(gaugeX, gaugeY),
        size = Size(gaugeW, gaugeH),
        cornerRadius = CornerRadius(3f),
        style = Stroke(width = 1.2f),
      )
    }

    VehiclePartType.AIR_TANK -> {
      val fillAlpha = alphaMultiplier
      val visualFill = pressureRatio.coerceIn(0f, 1f)
      val tankStroke = if (isSelected) AccentCyan else if (pressureRatio > 0.85f) DurabilityCriticalRed else AirTankMetalStroke
      drawRoundRect(
        color = AirTankMetalFill.copy(alpha = fillAlpha),
        topLeft = Offset(topLeft.x + partSize.width * 0.06f, topLeft.y + partSize.height * 0.04f),
        size = Size(partSize.width * 0.88f, partSize.height * 0.92f),
        cornerRadius = CornerRadius(minOf(partSize.width, partSize.height) * 0.28f),
      )
      // Reinforcing metal ribs
      val ribColor = AirTankMetalStroke.copy(alpha = 0.55f * fillAlpha)
      drawLine(ribColor, Offset(topLeft.x + partSize.width * 0.08f, topLeft.y + partSize.height * 0.30f), Offset(topLeft.x + partSize.width * 0.92f, topLeft.y + partSize.height * 0.30f), 2.2f)
      drawLine(ribColor, Offset(topLeft.x + partSize.width * 0.08f, topLeft.y + partSize.height * 0.70f), Offset(topLeft.x + partSize.width * 0.92f, topLeft.y + partSize.height * 0.70f), 2.2f)
      // V3.05: Heavy steel sight-glass fill gauge with ticks & gradient fill
      val gaugeW = (partSize.width * 0.28f).coerceAtLeast(6f)
      val gaugeH = partSize.height * 0.72f
      val gaugeX = topLeft.x + (partSize.width - gaugeW) * 0.5f
      val gaugeY = topLeft.y + (partSize.height - gaugeH) * 0.5f
      drawRoundRect(
        color = AmoledBlack.copy(alpha = 0.82f * fillAlpha),
        topLeft = Offset(gaugeX, gaugeY),
        size = Size(gaugeW, gaugeH),
        cornerRadius = CornerRadius(3f),
      )
      val fillColor =
        when {
          pressureRatio > 0.85f -> DurabilityCriticalRed
          pressureRatio > 0.6f -> DurabilityStressAmber
          else -> PipeHighlight
        }
      if (visualFill > 0.01f) {
        val barH = (gaugeH - 2f) * visualFill
        drawRoundRect(
          color = fillColor.copy(alpha = 0.95f * fillAlpha),
          topLeft = Offset(gaugeX + 1f, gaugeY + gaugeH - 1f - barH),
          size = Size((gaugeW - 2f).coerceAtLeast(2f), barH.coerceAtLeast(2f)),
          cornerRadius = CornerRadius(2f),
        )
        // Bright liquid meniscus line
        val meniscusY = gaugeY + gaugeH - 1f - barH
        drawLine(
          color = TextPrimary.copy(alpha = 0.75f * fillAlpha),
          start = Offset(gaugeX + 1.5f, meniscusY),
          end = Offset(gaugeX + gaugeW - 1.5f, meniscusY),
          strokeWidth = 1.4f,
        )
      }
      val tickColor = TextPrimary.copy(alpha = 0.52f * fillAlpha)
      for (frac in listOf(0.25f, 0.5f, 0.75f)) {
        val ty = gaugeY + gaugeH * (1f - frac)
        drawLine(tickColor, Offset(gaugeX, ty), Offset(gaugeX + gaugeW * 0.44f, ty), 1.2f)
      }
      drawRoundRect(
        color = tankStroke.copy(alpha = 0.88f * fillAlpha),
        topLeft = Offset(gaugeX, gaugeY),
        size = Size(gaugeW, gaugeH),
        cornerRadius = CornerRadius(3f),
        style = Stroke(width = 1.3f),
      )
      drawRoundRect(
        color = tankStroke.copy(alpha = fillAlpha),
        topLeft = Offset(topLeft.x + partSize.width * 0.06f, topLeft.y + partSize.height * 0.04f),
        size = Size(partSize.width * 0.88f, partSize.height * 0.92f),
        cornerRadius = CornerRadius(minOf(partSize.width, partSize.height) * 0.28f),
        style = Stroke(width = strokeWidth + 0.4f),
      )
    }

    VehiclePartType.VALVE -> {
      val fillAlpha = alphaMultiplier
      val bodyColor = (if (valveOpen) ValveOpenGreen else ValveClosedRed).copy(alpha = fillAlpha)
      drawRoundRect(
        color = VehicleBlockFill.copy(alpha = fillAlpha),
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(5f),
      )
      // Horizontal pipe channel
      drawRect(
        color = PipeTeal.copy(alpha = 0.72f * fillAlpha),
        topLeft = Offset(topLeft.x, topLeft.y + partSize.height * 0.36f),
        size = Size(partSize.width, partSize.height * 0.28f),
      )
      // Center valve wheel indicator
      val cx = topLeft.x + partSize.width * 0.5f
      val cy = topLeft.y + partSize.height * 0.5f
      val r = minOf(partSize.width, partSize.height) * 0.30f
      drawCircle(color = AmoledBlack.copy(alpha = 0.75f * fillAlpha), radius = r, center = Offset(cx, cy))
      drawCircle(color = bodyColor, radius = r * 0.76f, center = Offset(cx, cy), style = Stroke(width = 3.2f))
      if (valveOpen) {
        drawLine(bodyColor, Offset(cx - r * 0.75f, cy), Offset(cx + r * 0.75f, cy), 3f, cap = StrokeCap.Round)
      } else {
        drawLine(bodyColor, Offset(cx, cy - r * 0.75f), Offset(cx, cy + r * 0.75f), 3f, cap = StrokeCap.Round)
      }
      drawRoundRect(
        color = (if (isSelected) AccentCyan else ValveAmber).copy(alpha = fillAlpha),
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(5f),
        style = Stroke(width = strokeWidth),
      )
    }

    VehiclePartType.SPRING_LOADED -> {
      val fillAlpha = alphaMultiplier
      val ext = springExtension.coerceIn(0f, 1f)
      val extPx = ext * partSize.height
      // V3.0: Gray block base housing with recessed spring coil & crisp white top panel
      drawRoundRect(
        color = VehicleWheelFender.copy(alpha = fillAlpha),
        topLeft = Offset(topLeft.x, topLeft.y + partSize.height * 0.18f),
        size = Size(partSize.width, partSize.height * 0.82f),
        cornerRadius = CornerRadius(4f),
      )
      drawRoundRect(
        color = (if (isSelected) AccentCyan else CasterForkSteel).copy(alpha = fillAlpha),
        topLeft = Offset(topLeft.x, topLeft.y + partSize.height * 0.18f),
        size = Size(partSize.width, partSize.height * 0.82f),
        cornerRadius = CornerRadius(4f),
        style = Stroke(width = strokeWidth),
      )
      // Subtle recessed seam lines on gray housing
      val seamCol = AmoledBlack.copy(alpha = 0.28f * fillAlpha)
      drawLine(
        color = seamCol,
        start = Offset(topLeft.x + partSize.width * 0.16f, topLeft.y + partSize.height * 0.56f),
        end = Offset(topLeft.x + partSize.width * 0.84f, topLeft.y + partSize.height * 0.56f),
        strokeWidth = 1.4f,
      )
      // Extending spring shaft/coil visible as the white panel launches outward (1 -> 2 blocks)
      if (ext > 0.02f) {
        val coilTop = topLeft.y + partSize.height * 0.20f - extPx
        val coilBot = topLeft.y + partSize.height * 0.34f
        val springPath = scratchPath?.apply { reset() } ?: Path()
        val zigs = 4
        springPath.moveTo(topLeft.x + partSize.width * 0.5f, coilBot)
        for (i in 1..zigs) {
          val t = i.toFloat() / zigs.toFloat()
          val y = coilBot + (coilTop - coilBot) * t
          val x = if (i % 2 == 1) topLeft.x + partSize.width * 0.26f else topLeft.x + partSize.width * 0.74f
          springPath.lineTo(x, y)
        }
        springPath.lineTo(topLeft.x + partSize.width * 0.5f, coilTop)
        drawPath(
          path = springPath,
          color = PropellerBladeSilver.copy(alpha = fillAlpha),
          style = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
      }
      // Crisp white panel sitting flush on top (extends straight out along rotated top face)
      val panelH = (partSize.height * 0.22f).coerceAtLeast(4f)
      val panelTop = topLeft.y - extPx
      drawRoundRect(
        color = TntBandWhite.copy(alpha = fillAlpha),
        topLeft = Offset(topLeft.x + partSize.width * 0.03f, panelTop),
        size = Size(partSize.width * 0.94f, panelH),
        cornerRadius = CornerRadius(3f),
      )
      drawRoundRect(
        color = (if (isSelected) AccentCyan else VehicleBlockStroke).copy(alpha = fillAlpha),
        topLeft = Offset(topLeft.x + partSize.width * 0.03f, panelTop),
        size = Size(partSize.width * 0.94f, panelH),
        cornerRadius = CornerRadius(3f),
        style = Stroke(width = if (isSelected) strokeWidth else 1.2f),
      )
      // Tiny upward direction chevron inside gray block pointing to the white launch panel
      val cx = topLeft.x + partSize.width * 0.5f
      val cy = topLeft.y + partSize.height * 0.62f
      val chev = minOf(partSize.width, partSize.height) * 0.13f
      val dirPath = Path().apply {
        moveTo(cx - chev, cy + chev * 0.5f)
        lineTo(cx, cy - chev * 0.5f)
        lineTo(cx + chev, cy + chev * 0.5f)
      }
      drawPath(
        path = dirPath,
        color = (if (ext > 0.1f) SpringLoadedLime else TntBandWhite).copy(alpha = 0.85f * fillAlpha),
        style = Stroke(width = 2.0f, cap = StrokeCap.Round, join = StrokeJoin.Round),
      )
    }

    VehiclePartType.TNT -> {
      val fillAlpha = alphaMultiplier
      drawRoundRect(
        color = TntCrimson.copy(alpha = fillAlpha),
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(4f),
      )
      // Subtle stick seams
      val seam = AmoledBlack.copy(alpha = 0.35f * fillAlpha)
      drawLine(seam, Offset(topLeft.x + partSize.width * 0.33f, topLeft.y), Offset(topLeft.x + partSize.width * 0.33f, topLeft.y + partSize.height), 1.6f)
      drawLine(seam, Offset(topLeft.x + partSize.width * 0.67f, topLeft.y), Offset(topLeft.x + partSize.width * 0.67f, topLeft.y + partSize.height), 1.6f)
      // White center label band
      drawRect(
        color = TntBandWhite.copy(alpha = 0.94f * fillAlpha),
        topLeft = Offset(topLeft.x, topLeft.y + partSize.height * 0.32f),
        size = Size(partSize.width, partSize.height * 0.36f),
      )
      drawRoundRect(
        color = (if (isSelected) AccentCyan else ErrorRed).copy(alpha = fillAlpha),
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(4f),
        style = Stroke(width = strokeWidth + 0.2f),
      )
    }

    VehiclePartType.GUNPOWDER -> {
      val fillAlpha = alphaMultiplier
      val comp = part.gunpowderCompressed.coerceIn(1, 5)
      // Dark charcoal powder crate body
      drawRoundRect(
        color = TrackSteelDark.copy(alpha = fillAlpha),
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(4f),
      )
      // Subtle powder grain dots
      val grain = TextPrimary.copy(alpha = 0.26f * fillAlpha)
      val r = (minOf(partSize.width, partSize.height) * 0.045f).coerceAtLeast(1.1f)
      drawCircle(grain, r, Offset(topLeft.x + partSize.width * 0.26f, topLeft.y + partSize.height * 0.30f))
      drawCircle(grain, r, Offset(topLeft.x + partSize.width * 0.54f, topLeft.y + partSize.height * 0.24f))
      drawCircle(grain, r, Offset(topLeft.x + partSize.width * 0.72f, topLeft.y + partSize.height * 0.42f))
      drawCircle(grain, r, Offset(topLeft.x + partSize.width * 0.34f, topLeft.y + partSize.height * 0.66f))
      drawCircle(grain, r, Offset(topLeft.x + partSize.width * 0.66f, topLeft.y + partSize.height * 0.72f))
      // Compression indicator stripes (1..5 amber/crimson bands)
      val bandW = (partSize.width * 0.14f).coerceAtLeast(2.5f)
      val bandGap = partSize.width * 0.03f
      val totalW = comp * bandW + (comp - 1) * bandGap
      var bx = topLeft.x + (partSize.width - totalW) * 0.5f
      val bandColor = (if (comp >= 4) TntCrimson else DurabilityStressAmber).copy(alpha = 0.92f * fillAlpha)
      repeat(comp) {
        drawRoundRect(
          color = bandColor,
          topLeft = Offset(bx, topLeft.y + partSize.height * 0.44f),
          size = Size(bandW, partSize.height * 0.14f),
          cornerRadius = CornerRadius(1.5f),
        )
        bx += bandW + bandGap
      }
      drawRoundRect(
        color = (if (isSelected) AccentCyan else DurabilityStressAmber).copy(alpha = fillAlpha),
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(4f),
        style = Stroke(width = strokeWidth + 0.2f),
      )
    }

    VehiclePartType.PRESSURE_METER -> {
      val fillAlpha = alphaMultiplier
      val cx = topLeft.x + partSize.width * 0.5f
      val cy = topLeft.y + partSize.height * 0.5f
      val r = minOf(partSize.width, partSize.height) * 0.44f
      drawRoundRect(
        color = VehicleBlockFill.copy(alpha = fillAlpha),
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(6f),
      )
      drawCircle(color = AmoledBlack.copy(alpha = 0.8f * fillAlpha), radius = r, center = Offset(cx, cy))
      drawCircle(
        color = (if (isSelected) AccentCyan else PressureMeterEmerald).copy(alpha = fillAlpha),
        radius = r,
        center = Offset(cx, cy),
        style = Stroke(width = 2.4f),
      )
      // Needle sweeps -135deg to +135deg with pressureRatio
      val needleRad = Math.toRadians((-135.0 + 270.0 * pressureRatio.coerceIn(0f, 1f))).toFloat()
      val nColor = if (pressureRatio > 0.85f) DurabilityCriticalRed else PressureMeterEmerald
      drawLine(
        color = nColor.copy(alpha = fillAlpha),
        start = Offset(cx, cy),
        end = Offset(cx + cos(needleRad) * r * 0.72f, cy + sin(needleRad) * r * 0.72f),
        strokeWidth = 2.6f,
        cap = StrokeCap.Round,
      )
      drawCircle(color = TextPrimary.copy(alpha = fillAlpha), radius = r * 0.14f, center = Offset(cx, cy))
    }

    VehiclePartType.PROPELLER -> {
      val fillAlpha = alphaMultiplier
      val minDim = minOf(partSize.width, partSize.height)
      val accentStroke = (if (isSelected) AccentCyan else CasterForkSteel).copy(alpha = fillAlpha)
      val cx = topLeft.x + partSize.width * 0.5f
      val cy = topLeft.y + partSize.height * 0.5f
      // Direction vector from base toward thrust face (0=up, 1=right, 2=down, 3=left)
      val (dirX, dirY) =
        when (rot) {
          0 -> 0f to -1f
          1 -> 1f to 0f
          2 -> 0f to 1f
          else -> -1f to 0f
        }
      val perpX = -dirY
      val perpY = dirX
      val alongSpan = abs(dirX) * partSize.width + abs(dirY) * partSize.height
      val crossSpan = abs(perpX) * partSize.width + abs(perpY) * partSize.height

      // 1. Thicker base mounting cap flush on the base edge (V3.07 remodel)
      val baseCenter = Offset(cx - dirX * (alongSpan * 0.39f), cy - dirY * (alongSpan * 0.39f))
      val baseHalfW = crossSpan * 0.34f
      val baseThick = (alongSpan * 0.24f).coerceAtLeast(6f)
      drawLine(
        color = VehicleWheelFender.copy(alpha = fillAlpha),
        start = Offset(baseCenter.x - perpX * baseHalfW, baseCenter.y - perpY * baseHalfW),
        end = Offset(baseCenter.x + perpX * baseHalfW, baseCenter.y + perpY * baseHalfW),
        strokeWidth = baseThick,
        cap = StrokeCap.Round,
      )
      drawLine(
        color = accentStroke,
        start = Offset(baseCenter.x - perpX * (baseHalfW * 0.90f), baseCenter.y - perpY * (baseHalfW * 0.90f)),
        end = Offset(baseCenter.x + perpX * (baseHalfW * 0.90f), baseCenter.y + perpY * (baseHalfW * 0.90f)),
        strokeWidth = 2.2f,
        cap = StrokeCap.Round,
      )

      // 2. Thicker central pillar extending from base cap to the blade hub
      val hubCenter = Offset(cx + dirX * (alongSpan * 0.14f), cy + dirY * (alongSpan * 0.14f))
      val pillarThick = (minDim * 0.26f).coerceAtLeast(6f)
      drawLine(
        color = CasterForkSteel.copy(alpha = fillAlpha),
        start = baseCenter,
        end = hubCenter,
        strokeWidth = pillarThick,
        cap = StrokeCap.Round,
      )
      drawLine(
        color = accentStroke,
        start = baseCenter,
        end = hubCenter,
        strokeWidth = pillarThick * 0.48f,
        cap = StrokeCap.Round,
      )

      // 3. Slim rotating blades at the pillar that extend & retract smoothly via |cos(propellerAngleRad)|
      val extendFactor = (0.14f + 0.86f * abs(cos(propellerAngleRad.toDouble())).toFloat()).coerceIn(0.14f, 1f)
      val bladeHalfSpan = crossSpan * 0.47f * extendFactor
      val bladeWidth = (minDim * 0.065f).coerceAtLeast(1.8f)
      val bladeTipA = Offset(hubCenter.x - perpX * bladeHalfSpan, hubCenter.y - perpY * bladeHalfSpan)
      val bladeTipB = Offset(hubCenter.x + perpX * bladeHalfSpan, hubCenter.y + perpY * bladeHalfSpan)
      drawLine(
        color = TrackSteelDark.copy(alpha = 0.65f * fillAlpha),
        start = bladeTipA,
        end = bladeTipB,
        strokeWidth = bladeWidth + 1.0f,
        cap = StrokeCap.Round,
      )
      drawLine(
        color = PropellerBladeSilver.copy(alpha = fillAlpha),
        start = bladeTipA,
        end = bladeTipB,
        strokeWidth = bladeWidth,
        cap = StrokeCap.Round,
      )
      // Subtle cyan tip highlights when actively extending/spinning
      if (bladeHalfSpan > 4f) {
        val tipMark = (bladeHalfSpan * 0.78f)
        drawLine(
          color = (if (rotationalSupply > 0.1f || isSelected) AccentCyan else PropellerBladeSilver).copy(alpha = 0.85f * fillAlpha),
          start = Offset(hubCenter.x - perpX * tipMark, hubCenter.y - perpY * tipMark),
          end = bladeTipA,
          strokeWidth = (bladeWidth * 0.75f).coerceAtLeast(1.2f),
          cap = StrokeCap.Round,
        )
        drawLine(
          color = (if (rotationalSupply > 0.1f || isSelected) AccentCyan else PropellerBladeSilver).copy(alpha = 0.85f * fillAlpha),
          start = Offset(hubCenter.x + perpX * tipMark, hubCenter.y + perpY * tipMark),
          end = bladeTipB,
          strokeWidth = (bladeWidth * 0.75f).coerceAtLeast(1.2f),
          cap = StrokeCap.Round,
        )
      }

      // 4. Thicker center spinner cap drawn ON TOP after the thin blades
      val capR = (minDim * 0.20f).coerceAtLeast(4.8f)
      drawCircle(color = VehicleWheelFender.copy(alpha = fillAlpha), radius = capR, center = hubCenter)
      drawCircle(color = accentStroke, radius = capR, center = hubCenter, style = Stroke(width = 2.4f))
      drawCircle(
        color = (if (rotationalSupply > 0.1f || isSelected) AccentCyan else PropellerBladeSilver).copy(alpha = fillAlpha),
        radius = capR * 0.46f,
        center = hubCenter,
      )
    }

    VehiclePartType.ELECTRICAL_MOTOR -> {
      val fillAlpha = alphaMultiplier
      drawRoundRect(
        color = VehicleBlockFill.copy(alpha = fillAlpha),
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(6f),
      )
      drawRoundRect(
        color = (if (isSelected) AccentCyan else MotorElectricBlue).copy(alpha = fillAlpha),
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(6f),
        style = Stroke(width = strokeWidth + 0.4f),
      )
      // Cooling stator fins
      for (i in 1..3) {
        val fy = topLeft.y + partSize.height * (i / 4f)
        drawLine(
          color = MotorElectricBlue.copy(alpha = 0.42f * fillAlpha),
          start = Offset(topLeft.x + 4f, fy),
          end = Offset(topLeft.x + partSize.width - 4f, fy),
          strokeWidth = 2f,
        )
      }
      val cx = topLeft.x + partSize.width * 0.5f
      val cy = topLeft.y + partSize.height * 0.5f
      val hubR = minOf(partSize.width, partSize.height) * 0.24f
      drawCircle(
        color = (if (rotationalSupply > 0.1f) AccentCyan else MotorElectricBlue).copy(alpha = fillAlpha),
        radius = hubR,
        center = Offset(cx, cy),
      )
      drawCircle(color = AmoledBlack.copy(alpha = fillAlpha), radius = hubR * 0.45f, center = Offset(cx, cy))
    }

    VehiclePartType.COMBUSTION_ENGINE -> {
      val fillAlpha = alphaMultiplier
      drawRoundRect(
        color = VehicleBlockFill.copy(alpha = fillAlpha),
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(5f),
      )
      drawRoundRect(
        color = (if (isSelected) AccentCyan else CombustionRustOrange).copy(alpha = fillAlpha),
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(5f),
        style = Stroke(width = strokeWidth + 0.4f),
      )
      // Exhaust stack & cylinder head ribs
      drawRoundRect(
        color = CombustionRustOrange.copy(alpha = 0.85f * fillAlpha),
        topLeft = Offset(topLeft.x + partSize.width * 0.15f, topLeft.y + 2f),
        size = Size(partSize.width * 0.22f, partSize.height * 0.28f),
        cornerRadius = CornerRadius(2f),
      )
      val cx = topLeft.x + partSize.width * 0.5f
      val cy = topLeft.y + partSize.height * 0.56f
      val hubR = minOf(partSize.width, partSize.height) * 0.23f
      drawCircle(color = CombustionRustOrange.copy(alpha = fillAlpha), radius = hubR, center = Offset(cx, cy))
      drawCircle(color = FlywheelBrassGold.copy(alpha = fillAlpha), radius = hubR * 0.45f, center = Offset(cx, cy))
    }

    VehiclePartType.CLUTCH -> {
      val fillAlpha = alphaMultiplier
      drawRoundRect(
        color = VehicleBlockFill.copy(alpha = fillAlpha),
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(5f),
      )
      drawRoundRect(
        color = (if (isSelected) AccentCyan else ClutchViolet).copy(alpha = fillAlpha),
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(5f),
        style = Stroke(width = strokeWidth + 0.4f),
      )
      val plateGap = if (clutchEngaged) 0.04f else 0.14f
      val plateColor = (if (clutchEngaged) ActionConfirmGreen else ClutchViolet).copy(alpha = fillAlpha)
      drawRoundRect(
        color = plateColor,
        topLeft = Offset(topLeft.x + partSize.width * (0.28f - plateGap), topLeft.y + partSize.height * 0.2f),
        size = Size(partSize.width * 0.16f, partSize.height * 0.6f),
        cornerRadius = CornerRadius(2f),
      )
      drawRoundRect(
        color = plateColor,
        topLeft = Offset(topLeft.x + partSize.width * (0.56f + plateGap), topLeft.y + partSize.height * 0.2f),
        size = Size(partSize.width * 0.16f, partSize.height * 0.6f),
        cornerRadius = CornerRadius(2f),
      )
    }

    VehiclePartType.FLYWHEEL -> {
      val fillAlpha = alphaMultiplier
      // V2.9: Solid square block background behind the machined steel flywheel
      drawRoundRect(
        color = FlywheelBackingSlate.copy(alpha = 0.94f * fillAlpha),
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(5f),
      )
      drawRoundRect(
        color = (if (isSelected) AccentCyan else VehicleBlockStroke).copy(alpha = fillAlpha),
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(5f),
        style = Stroke(width = if (isSelected) 2.2f else 1.2f),
      )
      val outerR = minOf(partSize.width, partSize.height) * 0.42f
      val center = Offset(topLeft.x + partSize.width * 0.5f, topLeft.y + partSize.height * 0.5f)
      val rimThick = (outerR * 0.28f).coerceAtLeast(3.5f)
      // Recessed all-steel machined disc web (zero black rubber)
      drawCircle(color = VehicleBlockFill.copy(alpha = fillAlpha), radius = outerR, center = center)
      drawCircle(color = VehicleWheelFender.copy(alpha = fillAlpha), radius = outerR * 0.68f, center = center)
      // Thick heavy steel flywheel outer rim
      drawCircle(
        color = CasterForkSteel.copy(alpha = fillAlpha),
        radius = outerR - rimThick * 0.5f,
        center = center,
        style = Stroke(width = rimThick),
      )
      drawCircle(
        color = (if (isSelected) AccentCyan else PropellerBladeSilver).copy(alpha = fillAlpha),
        radius = outerR,
        center = center,
        style = Stroke(width = if (isSelected) 2.8f else 1.8f),
      )
      // 4 machined steel spokes & rim balance lugs rotating strictly at flywheelAngleRad
      for (i in 0 until 4) {
        val spokeAng = flywheelAngleRad + (i * PI * 0.5).toFloat()
        val endPt = Offset(center.x + cos(spokeAng) * (outerR * 0.80f), center.y + sin(spokeAng) * (outerR * 0.80f))
        drawLine(
          color = PropellerBladeSilver.copy(alpha = 0.88f * fillAlpha),
          start = center,
          end = endPt,
          strokeWidth = (outerR * 0.16f).coerceAtLeast(2.4f),
          cap = StrokeCap.Round,
        )
        drawCircle(
          color = CasterForkSteel.copy(alpha = fillAlpha),
          radius = (outerR * 0.085f).coerceAtLeast(1.8f),
          center = endPt,
        )
      }
      // Solid steel center axle & inner collar
      drawCircle(color = CasterForkSteel.copy(alpha = fillAlpha), radius = outerR * 0.28f, center = center)
      drawCircle(color = PropellerBladeSilver.copy(alpha = fillAlpha), radius = outerR * 0.15f, center = center)
    }

    VehiclePartType.RELIEF_VALVE -> {
      val fillAlpha = alphaMultiplier
      val cx = topLeft.x + partSize.width * 0.5f
      val cy = topLeft.y + partSize.height * 0.5f
      val r = minOf(partSize.width, partSize.height) * 0.28f
      val stateColor = (if (reliefValveOpen) DurabilityCriticalRed else ValveAmber).copy(alpha = fillAlpha)
      drawRoundRect(
        color = VehicleBlockFill.copy(alpha = fillAlpha),
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(5f),
      )
      // Vertical safety vent chimney
      drawRect(
        color = PipeTeal.copy(alpha = 0.7f * fillAlpha),
        topLeft = Offset(topLeft.x + partSize.width * 0.36f, topLeft.y),
        size = Size(partSize.width * 0.28f, partSize.height * 0.56f),
      )
      // Horizontal inlet pipe
      drawRect(
        color = PipeTeal.copy(alpha = 0.55f * fillAlpha),
        topLeft = Offset(topLeft.x, topLeft.y + partSize.height * 0.42f),
        size = Size(partSize.width, partSize.height * 0.22f),
      )
      drawCircle(color = AmoledBlack.copy(alpha = 0.8f * fillAlpha), radius = r, center = Offset(cx, cy + partSize.height * 0.04f))
      drawCircle(color = stateColor, radius = r * 0.78f, center = Offset(cx, cy + partSize.height * 0.04f), style = Stroke(width = 2.6f))
      // Upward pop cap
      drawRoundRect(
        color = stateColor,
        topLeft = Offset(topLeft.x + partSize.width * 0.28f, topLeft.y - (if (reliefValveOpen) 4f else 0f)),
        size = Size(partSize.width * 0.44f, (partSize.height * 0.14f).coerceAtLeast(3f)),
        cornerRadius = CornerRadius(2f),
      )
      drawRoundRect(
        color = (if (isSelected) AccentCyan else if (reliefValveOpen) DurabilityCriticalRed else ValveAmber).copy(alpha = fillAlpha),
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(5f),
        style = Stroke(width = strokeWidth),
      )
    }

    VehiclePartType.FLOW_RESTRICTOR -> {
      val fillAlpha = alphaMultiplier
      val cx = topLeft.x + partSize.width * 0.5f
      val cy = topLeft.y + partSize.height * 0.5f
      val pct = (flowPercent / 100f).coerceIn(0f, 1f)
      drawRoundRect(
        color = VehicleBlockFill.copy(alpha = fillAlpha),
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(5f),
      )
      // Horizontal flow channel pinching vertically as flow drops
      drawRect(
        color = PipeTeal.copy(alpha = 0.78f * fillAlpha),
        topLeft = Offset(topLeft.x, topLeft.y + partSize.height * 0.34f),
        size = Size(partSize.width, partSize.height * 0.32f),
      )
      val gateGap = partSize.height * 0.28f * pct
      val gateH = (partSize.height * 0.36f - gateGap * 0.5f).coerceAtLeast(2f)
      drawRect(
        color = ValveAmber.copy(alpha = fillAlpha),
        topLeft = Offset(cx - 3f, topLeft.y + partSize.height * 0.18f),
        size = Size(6f, gateH),
      )
      drawRect(
        color = ValveAmber.copy(alpha = fillAlpha),
        topLeft = Offset(cx - 3f, topLeft.y + partSize.height * 0.82f - gateH),
        size = Size(6f, gateH),
      )
      // Tiny horizontal flow fill meter at bottom
      drawRoundRect(
        color = AmoledBlack.copy(alpha = 0.72f * fillAlpha),
        topLeft = Offset(topLeft.x + partSize.width * 0.14f, topLeft.y + partSize.height * 0.78f),
        size = Size(partSize.width * 0.72f, 4f),
        cornerRadius = CornerRadius(2f),
      )
      drawRoundRect(
        color = PipeHighlight.copy(alpha = fillAlpha),
        topLeft = Offset(topLeft.x + partSize.width * 0.14f, topLeft.y + partSize.height * 0.78f),
        size = Size(partSize.width * 0.72f * pct, 4f),
        cornerRadius = CornerRadius(2f),
      )
      drawRoundRect(
        color = (if (isSelected) AccentCyan else PipeHighlight).copy(alpha = fillAlpha),
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(5f),
        style = Stroke(width = strokeWidth),
      )
    }

    VehiclePartType.GAS_OUTPUT -> {
      val fillAlpha = alphaMultiplier
      val cx = topLeft.x + partSize.width * 0.5f
      // Flared thruster nozzle pointing up (rotatable via isUpwardRotatableModel)
      drawRoundRect(
        color = VehicleWheelFender.copy(alpha = fillAlpha),
        topLeft = Offset(topLeft.x + partSize.width * 0.18f, topLeft.y + partSize.height * 0.40f),
        size = Size(partSize.width * 0.64f, partSize.height * 0.58f),
        cornerRadius = CornerRadius(5f),
      )
      val nozzlePath = scratchPath?.apply { reset() } ?: Path()
      nozzlePath.moveTo(topLeft.x + partSize.width * 0.30f, topLeft.y + partSize.height * 0.46f)
      nozzlePath.lineTo(topLeft.x + partSize.width * 0.12f, topLeft.y + partSize.height * 0.08f)
      nozzlePath.lineTo(topLeft.x + partSize.width * 0.88f, topLeft.y + partSize.height * 0.08f)
      nozzlePath.lineTo(topLeft.x + partSize.width * 0.70f, topLeft.y + partSize.height * 0.46f)
      nozzlePath.close()
      drawPath(path = nozzlePath, color = PipeTeal.copy(alpha = fillAlpha))
      drawPath(
        path = nozzlePath,
        color = (if (isSelected) AccentCyan else if (gasOutputActive) PipeHighlight else AirTankMetalStroke).copy(alpha = fillAlpha),
        style = Stroke(width = strokeWidth),
      )
      if (gasOutputActive) {
        drawCircle(
          color = PipeHighlight.copy(alpha = 0.72f * fillAlpha),
          radius = minOf(partSize.width, partSize.height) * 0.24f,
          center = Offset(cx, topLeft.y + partSize.height * 0.06f),
        )
      }
      drawRoundRect(
        color = (if (isSelected) AccentCyan else PipeTeal).copy(alpha = fillAlpha),
        topLeft = Offset(topLeft.x + partSize.width * 0.18f, topLeft.y + partSize.height * 0.40f),
        size = Size(partSize.width * 0.64f, partSize.height * 0.58f),
        cornerRadius = CornerRadius(5f),
        style = Stroke(width = strokeWidth),
      )
    }

    VehiclePartType.RPM_GOVERNOR -> {
      val fillAlpha = alphaMultiplier
      val cx = topLeft.x + partSize.width * 0.5f
      val cy = topLeft.y + partSize.height * 0.5f
      val r = minOf(partSize.width, partSize.height) * 0.36f
      drawRoundRect(
        color = VehicleBlockFill.copy(alpha = fillAlpha),
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(5f),
      )
      // Centrifugal flyball governor ring & cap arms
      drawCircle(color = AmoledBlack.copy(alpha = 0.72f * fillAlpha), radius = r, center = Offset(cx, cy))
      drawCircle(
        color = (if (isSelected) AccentCyan else FlywheelBrassGold).copy(alpha = fillAlpha),
        radius = r,
        center = Offset(cx, cy),
        style = Stroke(width = 2.2f),
      )
      drawLine(PropellerBladeSilver.copy(alpha = fillAlpha), Offset(cx, cy - r * 0.72f), Offset(cx, cy + r * 0.72f), 2.4f)
      val spread = (rpmValue / 100f).coerceIn(0.28f, 0.72f)
      val ballL = Offset(cx - r * spread, cy)
      val ballR = Offset(cx + r * spread, cy)
      drawLine(CasterForkSteel.copy(alpha = fillAlpha), Offset(cx, cy - r * 0.58f), ballL, 1.8f)
      drawLine(CasterForkSteel.copy(alpha = fillAlpha), Offset(cx, cy - r * 0.58f), ballR, 1.8f)
      drawCircle(color = FlywheelBrassGold.copy(alpha = fillAlpha), radius = r * 0.22f, center = ballL)
      drawCircle(color = FlywheelBrassGold.copy(alpha = fillAlpha), radius = r * 0.22f, center = ballR)
      drawRoundRect(
        color = (if (isSelected) AccentCyan else ModeAccentRotation).copy(alpha = fillAlpha),
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(5f),
        style = Stroke(width = strokeWidth),
      )
    }

    VehiclePartType.TACHOMETER -> {
      val fillAlpha = alphaMultiplier
      val cx = topLeft.x + partSize.width * 0.5f
      val cy = topLeft.y + partSize.height * 0.5f
      val r = minOf(partSize.width, partSize.height) * 0.44f
      val rpmRatio = (rpmValue / 120f).coerceIn(0f, 1f)
      drawRoundRect(
        color = VehicleBlockFill.copy(alpha = fillAlpha),
        topLeft = topLeft,
        size = partSize,
        cornerRadius = CornerRadius(6f),
      )
      drawCircle(color = AmoledBlack.copy(alpha = 0.85f * fillAlpha), radius = r, center = Offset(cx, cy))
      drawCircle(
        color = (if (isSelected) AccentCyan else ModeAccentRotation).copy(alpha = fillAlpha),
        radius = r,
        center = Offset(cx, cy),
        style = Stroke(width = 2.4f),
      )
      val needleRad = Math.toRadians((-135.0 + 270.0 * rpmRatio)).toFloat()
      val nColor = if (rpmRatio > 0.82f) DurabilityCriticalRed else ModeAccentRotation
      drawLine(
        color = nColor.copy(alpha = fillAlpha),
        start = Offset(cx, cy),
        end = Offset(cx + cos(needleRad) * r * 0.72f, cy + sin(needleRad) * r * 0.72f),
        strokeWidth = 2.6f,
        cap = StrokeCap.Round,
      )
      drawCircle(color = TextPrimary.copy(alpha = fillAlpha), radius = r * 0.14f, center = Offset(cx, cy))
    }
  }
  // V2.9: Subtle durability stress/crack overlay when damaged
  if (durabilityRatio < 0.6f) {
    val stressColor = if (durabilityRatio < 0.3f) DurabilityCriticalRed else DurabilityStressAmber
    val stressAlpha = ((0.6f - durabilityRatio) / 0.6f).coerceIn(0f, 1f) * 0.45f * alphaMultiplier
    drawRoundRect(
      color = stressColor.copy(alpha = stressAlpha),
      topLeft = topLeft,
      size = partSize,
      cornerRadius = CornerRadius(4f),
      style = Stroke(width = 2.0f),
    )
    drawLine(
      color = stressColor.copy(alpha = stressAlpha * 1.4f),
      start = Offset(topLeft.x + partSize.width * 0.22f, topLeft.y + partSize.height * 0.18f),
      end = Offset(topLeft.x + partSize.width * 0.56f, topLeft.y + partSize.height * 0.54f),
      strokeWidth = 1.6f,
    )
    drawLine(
      color = stressColor.copy(alpha = stressAlpha * 1.4f),
      start = Offset(topLeft.x + partSize.width * 0.56f, topLeft.y + partSize.height * 0.54f),
      end = Offset(topLeft.x + partSize.width * 0.78f, topLeft.y + partSize.height * 0.42f),
      strokeWidth = 1.4f,
    )
  }
  }
  if (needsCustomRotate) {
    val rotDeg =
      if (isUpwardRotatableModel) part.effectiveRotationDeg
      else (customDeg ?: (rot * 90f)) - rot * 90f
    withTransform({
      rotate(degrees = rotDeg, pivot = centerPivot)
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
  pressureTargets: List<Pair<String, String>> = emptyList(),
  tachometerTargets: List<Pair<String, String>> = emptyList(),
  onRotate: () -> Unit,
  onOpenConnections: () -> Unit,
  onDelete: () -> Unit,
  onUpdateWheelWedged: (Boolean) -> Unit,
  onUpdateWheelFlipWedge: (Boolean) -> Unit,
  onUpdateRadarVision: (Float) -> Unit = {},
  onUpdateSeparatorForce: (Float) -> Unit = {},
  onUpdateSeparatorKeybind: (String) -> Unit = {},
  onUpdateSuspensionStiffness: (Float) -> Unit = {},
  onUpdateSuspensionDamping: (Float) -> Unit = {},
  onUpdateIonexThrust: (Float) -> Unit = {},
  onUpdateIonexPower: (Float) -> Unit = {},
  onUpdateIonexKeybind: (String) -> Unit = {},
  onUpdateWheelMaxSpeed: (Float) -> Unit = {},
  onUpdateWheelTorque: (Float) -> Unit = {},
  onUpdateWheelKeybinds: (String?, String?) -> Unit = { _, _ -> },
  onUpdateTrackKeybinds: (String?, String?) -> Unit = { _, _ -> },
  onUpdatePropellerThrust: (Float) -> Unit = {},
  onUpdatePropellerPower: (Float) -> Unit = {},
  onUpdatePropellerKeybinds: (String?, String?) -> Unit = { _, _ -> },
  onUpdateMotorForce: (Float) -> Unit = {},
  onUpdateMotorKeybind: (String) -> Unit = {},
  onUpdateMotorToggle: (Boolean) -> Unit = {},
  onUpdateClutchEngaged: (Boolean) -> Unit = {},
  onUpdateClutchKeybind: (String) -> Unit = {},
  onUpdateClutchToggle: (Boolean) -> Unit = {},
  onUpdateIsControllable: (Boolean) -> Unit = {},
  onUpdateDurability: (Float) -> Unit = {},
  onUpdatePistonHeight: (Float) -> Unit = {},
  onUpdatePistonKeybind: (String) -> Unit = {},
  onUpdatePistonToggle: (Boolean) -> Unit = {},
  onUpdateValveKeybind: (String) -> Unit = {},
  onUpdateValveToggle: (Boolean) -> Unit = {},
  onUpdateValveOpen: (Boolean) -> Unit = {},
  onUpdateSpringKeybind: (String) -> Unit = {},
  onUpdateTntForce: (Float) -> Unit = {},
  onUpdateTntRange: (Float) -> Unit = {},
  onUpdateTntPower: (Float) -> Unit = {},
  onUpdateGunpowderCompressed: (Int) -> Unit = {},
  onUpdatePressureMeterTarget: (String) -> Unit = {},
  onUpdateReliefPsuLimit: (Float) -> Unit = {},
  onUpdateFlowPercent: (Float) -> Unit = {},
  onUpdateFlowKeybinds: (String?, String?) -> Unit = { _, _ -> },
  onUpdateGasOutputKeybind: (String) -> Unit = {},
  onUpdateGasOutputToggle: (Boolean) -> Unit = {},
  onUpdateServoKeybinds: (String?, String?) -> Unit = { _, _ -> },
  onUpdateServoKeyAngleStep: (Float) -> Unit = {},
  onUpdateGovernorTargetRpm: (Float) -> Unit = {},
  onUpdateTachometerTarget: (String) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .width(228.dp)
        .heightIn(max = 310.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(SurfacePanel.copy(alpha = 0.94f))
        .border(
          1.dp,
          if (selectedPart != null) ModeAccentBuild.copy(alpha = 0.65f) else BorderSubtle,
          RoundedCornerShape(12.dp),
        )
        .verticalScroll(rememberScrollState())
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
      if (selectedPart.type == VehiclePartType.WHEEL_2X2) {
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
      }

      if (selectedPart.type.hasWheelConfig) {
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
        if (selectedPart.isControllable && selectedPart.type == VehiclePartType.WHEEL_2X2) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CompactKeybindField(
              label = "Rev",
              value = selectedPart.wheelReverseKeybind,
              accentColor = ActionConfirmGreen,
              testTag = "config_wheel_rev_keybind",
              onValueChange = { onUpdateWheelKeybinds(it, null) },
              modifier = Modifier.weight(1f),
            )
            CompactKeybindField(
              label = "Fwd",
              value = selectedPart.wheelForwardKeybind,
              accentColor = ActionConfirmGreen,
              testTag = "config_wheel_fwd_keybind",
              onValueChange = { onUpdateWheelKeybinds(null, it) },
              modifier = Modifier.weight(1f),
            )
          }
        } else if (selectedPart.isControllable && selectedPart.type == VehiclePartType.TRACKS) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CompactKeybindField(
              label = "Rev",
              value = selectedPart.trackReverseKeybind,
              accentColor = TrackLinkHighlight,
              testTag = "config_track_rev_keybind",
              onValueChange = { onUpdateTrackKeybinds(it, null) },
              modifier = Modifier.weight(1f),
            )
            CompactKeybindField(
              label = "Fwd",
              value = selectedPart.trackForwardKeybind,
              accentColor = TrackLinkHighlight,
              testTag = "config_track_fwd_keybind",
              onValueChange = { onUpdateTrackKeybinds(null, it) },
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      if (selectedPart.type == VehiclePartType.RADAR || selectedPart.type == VehiclePartType.HEAT_SEEKER_RADAR) {
        CompactConfigSlider(
          label = "Vision",
          valueText = "${selectedPart.radarVisionDegrees.roundToInt()}°",
          value = selectedPart.radarVisionDegrees.coerceIn(15f, 180f),
          valueRange = 15f..180f,
          accentColor = if (selectedPart.type == VehiclePartType.HEAT_SEEKER_RADAR) ErrorRed else AccentCyan,
          testTag = "config_radar_vision_slider",
          onValueChange = onUpdateRadarVision,
        )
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
        if (selectedPart.isControllable) {
          CompactKeybindField(
            label = "Separate Key",
            value = selectedPart.separatorKeybind,
            accentColor = SeparatorAccentAmber,
            testTag = "config_separator_keybind_input",
            onValueChange = onUpdateSeparatorKeybind,
          )
        }
      }

      if (selectedPart.type == VehiclePartType.PNEUMATIC_PISTON) {
        CompactConfigSlider(
          label = "Target Height",
          valueText = "${String.format(java.util.Locale.US, "%.1f", selectedPart.pistonTargetHeight)} blk",
          value = selectedPart.pistonTargetHeight.coerceIn(0.5f, 6f),
          valueRange = 0.5f..6f,
          accentColor = ModeAccentPressure,
          testTag = "config_piston_height_slider",
          onValueChange = onUpdatePistonHeight,
        )
        ConfigBooleanCheckboxRow(
          label = "Toggle",
          checked = selectedPart.pistonToggle,
          testTag = "config_piston_toggle_checkbox",
          onToggle = { onUpdatePistonToggle(!selectedPart.pistonToggle) },
        )
        if (selectedPart.isControllable) {
          CompactKeybindField(
            label = "Push Key",
            value = selectedPart.pistonKeybind,
            accentColor = ModeAccentPressure,
            testTag = "config_piston_keybind_input",
            onValueChange = onUpdatePistonKeybind,
          )
        }
      }

      if (selectedPart.type == VehiclePartType.AIR_BAG || selectedPart.type == VehiclePartType.AIR_TANK) {
        Text(
          text = "Capacity: ${selectedPart.airCapacity.roundToInt()} Air",
          style = MaterialTheme.typography.labelSmall,
          fontFamily = JetBrainsMonoFontFamily,
          color = PipeHighlight,
        )
      }

      if (selectedPart.type == VehiclePartType.VALVE) {
        ConfigBooleanCheckboxRow(
          label = "Default Open",
          checked = selectedPart.valveOpen,
          testTag = "config_valve_open_checkbox",
          onToggle = { onUpdateValveOpen(!selectedPart.valveOpen) },
        )
        ConfigBooleanCheckboxRow(
          label = "Toggle",
          checked = selectedPart.valveToggle,
          testTag = "config_valve_toggle_checkbox",
          onToggle = { onUpdateValveToggle(!selectedPart.valveToggle) },
        )
        if (selectedPart.isControllable) {
          CompactKeybindField(
            label = "Gas Open/Close",
            value = selectedPart.valveKeybind,
            accentColor = ValveAmber,
            testTag = "config_valve_keybind_input",
            onValueChange = onUpdateValveKeybind,
          )
        }
      }

      if (selectedPart.type == VehiclePartType.RELIEF_VALVE) {
        CompactConfigSlider(
          label = "PSU Limit",
          valueText = "${selectedPart.reliefPsuLimit.roundToInt()} PSU",
          value = selectedPart.reliefPsuLimit.coerceIn(5f, 150f),
          valueRange = 5f..150f,
          accentColor = DurabilityCriticalRed,
          testTag = "config_relief_psu_slider",
          onValueChange = onUpdateReliefPsuLimit,
        )
      }

      if (selectedPart.type == VehiclePartType.FLOW_RESTRICTOR) {
        CompactConfigSlider(
          label = "Flow",
          valueText = "${selectedPart.flowPercent.roundToInt()}%",
          value = selectedPart.flowPercent.coerceIn(0f, 100f),
          valueRange = 0f..100f,
          accentColor = PipeHighlight,
          testTag = "config_flow_percent_slider",
          onValueChange = onUpdateFlowPercent,
        )
        if (selectedPart.isControllable) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CompactKeybindField(
              label = "Dec",
              value = selectedPart.flowDecreaseKeybind,
              accentColor = PipeHighlight,
              testTag = "config_flow_dec_keybind",
              onValueChange = { onUpdateFlowKeybinds(null, it) },
              modifier = Modifier.weight(1f),
            )
            CompactKeybindField(
              label = "Inc",
              value = selectedPart.flowIncreaseKeybind,
              accentColor = PipeHighlight,
              testTag = "config_flow_inc_keybind",
              onValueChange = { onUpdateFlowKeybinds(it, null) },
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      if (selectedPart.type == VehiclePartType.GAS_OUTPUT) {
        Text(
          text = "Constantly vents incoming gas pressure",
          style = MaterialTheme.typography.labelSmall,
          color = PipeHighlight,
          modifier = Modifier.testTag("config_gas_output_constant_label"),
        )
      }

      if (selectedPart.type == VehiclePartType.SERVO) {
        CompactConfigSlider(
          label = "Key Angle",
          valueText = "${selectedPart.servoKeyAngleStep.roundToInt()}°",
          value = selectedPart.servoKeyAngleStep.coerceIn(5f, 180f),
          valueRange = 5f..180f,
          accentColor = JointPivotTeal,
          testTag = "config_servo_angle_step_slider",
          onValueChange = onUpdateServoKeyAngleStep,
        )
        if (selectedPart.isControllable) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CompactKeybindField(
              label = "Left",
              value = selectedPart.servoKeybindLeft,
              accentColor = JointPivotTeal,
              testTag = "config_servo_left_keybind",
              onValueChange = { onUpdateServoKeybinds(it, null) },
              modifier = Modifier.weight(1f),
            )
            CompactKeybindField(
              label = "Right",
              value = selectedPart.servoKeybindRight,
              accentColor = JointPivotTeal,
              testTag = "config_servo_right_keybind",
              onValueChange = { onUpdateServoKeybinds(null, it) },
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      if (selectedPart.type == VehiclePartType.RPM_GOVERNOR) {
        CompactConfigSlider(
          label = "Target RPM",
          valueText = "${selectedPart.governorTargetRpm.roundToInt()} RPM",
          value = selectedPart.governorTargetRpm.coerceIn(5f, 200f),
          valueRange = 5f..200f,
          accentColor = ModeAccentRotation,
          testTag = "config_governor_rpm_slider",
          onValueChange = onUpdateGovernorTargetRpm,
        )
      }

      if (selectedPart.type == VehiclePartType.TACHOMETER) {
        Text(
          text = if (tachometerTargets.isEmpty()) "Target: Add Rotating Part" else "Target Rotating Part",
          style = MaterialTheme.typography.labelSmall,
          color = TextSecondary,
        )
        if (tachometerTargets.isNotEmpty()) {
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            tachometerTargets.forEach { (id, label) ->
              val sel = selectedPart.tachometerTargetId == id
              Box(
                modifier =
                  Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (sel) ModeAccentRotation.copy(alpha = 0.24f) else SurfaceCard)
                    .border(1.dp, if (sel) ModeAccentRotation else BorderSubtle, RoundedCornerShape(8.dp))
                    .clickable { onUpdateTachometerTarget(id) }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("config_tachometer_target_$id"),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = label,
                  style = MaterialTheme.typography.labelSmall,
                  fontFamily = JetBrainsMonoFontFamily,
                  color = if (sel) ModeAccentRotation else TextPrimary,
                  maxLines = 1,
                )
              }
            }
          }
        }
      }

      if (selectedPart.type == VehiclePartType.SPRING_LOADED && selectedPart.isControllable) {
        CompactKeybindField(
          label = "Unload Key",
          value = selectedPart.springKeybind,
          accentColor = SpringLoadedGold,
          testTag = "config_spring_keybind_input",
          onValueChange = onUpdateSpringKeybind,
        )
      }

      if (selectedPart.type == VehiclePartType.TNT) {
        CompactConfigSlider(
          label = "Force",
          valueText = "${selectedPart.tntForce.roundToInt()} N",
          value = selectedPart.tntForce.coerceIn(50f, 3000f),
          valueRange = 50f..3000f,
          accentColor = ModeAccentArmament,
          testTag = "config_tnt_force_slider",
          onValueChange = onUpdateTntForce,
        )
        CompactConfigSlider(
          label = "Range",
          valueText = "${String.format(java.util.Locale.US, "%.1f", selectedPart.tntRange)} blk",
          value = selectedPart.tntRange.coerceIn(1f, 24f),
          valueRange = 1f..24f,
          accentColor = ModeAccentArmament,
          testTag = "config_tnt_range_slider",
          onValueChange = onUpdateTntRange,
        )
        CompactConfigSlider(
          label = "Power",
          valueText = "${selectedPart.tntPower.roundToInt()}",
          value = selectedPart.tntPower.coerceIn(10f, 1000f),
          valueRange = 10f..1000f,
          accentColor = ModeAccentArmament,
          testTag = "config_tnt_power_slider",
          onValueChange = onUpdateTntPower,
        )
      }

      if (selectedPart.type == VehiclePartType.GUNPOWDER) {
        val compLevel = selectedPart.gunpowderCompressed.coerceIn(1, 5)
        CompactConfigSlider(
          label = "Compressed",
          valueText = "${compLevel}x",
          value = compLevel.toFloat(),
          valueRange = 1f..5f,
          accentColor = ModeAccentArmament,
          testTag = "config_gunpowder_compressed_slider",
          onValueChange = { onUpdateGunpowderCompressed(it.roundToInt().coerceIn(1, 5)) },
        )
        Text(
          text = "Damage: ${String.format(java.util.Locale.US, "%.1f", 0.5f * compLevel)}x TNT  •  High Pressure",
          style = MaterialTheme.typography.labelSmall,
          color = TextSecondary,
        )
      }

      if (selectedPart.type == VehiclePartType.PRESSURE_METER) {
        Text(
          text = if (pressureTargets.isEmpty()) "Target: Add Tank / Bag" else "Target Gas Storage",
          style = MaterialTheme.typography.labelSmall,
          color = TextSecondary,
        )
        if (pressureTargets.isNotEmpty()) {
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            pressureTargets.forEach { (id, label) ->
              val sel = selectedPart.pressureMeterTargetId == id
              Box(
                modifier =
                  Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (sel) PressureMeterEmerald.copy(alpha = 0.24f) else SurfaceCard)
                    .border(1.dp, if (sel) PressureMeterEmerald else BorderSubtle, RoundedCornerShape(8.dp))
                    .clickable { onUpdatePressureMeterTarget(id) }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("config_pressure_target_$id"),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = label,
                  style = MaterialTheme.typography.labelSmall,
                  fontFamily = JetBrainsMonoFontFamily,
                  color = if (sel) PressureMeterEmerald else TextPrimary,
                  maxLines = 1,
                )
              }
            }
          }
        }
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
        if (selectedPart.isControllable) {
          CompactKeybindField(
            label = "Keybind",
            value = selectedPart.ionexKeybind,
            accentColor = IonTrailBlue,
            testTag = "config_ionex_keybind_input",
            onValueChange = onUpdateIonexKeybind,
          )
        }
      }

      if (selectedPart.type == VehiclePartType.PROPELLER) {
        CompactConfigSlider(
          label = "Thrust",
          valueText = "${selectedPart.propellerThrustPreset.roundToInt()}",
          value = selectedPart.propellerThrustPreset.coerceIn(0f, 400f),
          valueRange = 0f..400f,
          accentColor = PropellerBladeSilver,
          testTag = "config_propeller_thrust_slider",
          onValueChange = onUpdatePropellerThrust,
        )
        CompactConfigSlider(
          label = "Power",
          valueText = "${selectedPart.propellerPowerPreset.roundToInt()}%",
          value = selectedPart.propellerPowerPreset.coerceIn(0f, 100f),
          valueRange = 0f..100f,
          accentColor = PropellerBladeSilver,
          testTag = "config_propeller_power_slider",
          onValueChange = onUpdatePropellerPower,
        )
        if (selectedPart.isControllable) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CompactKeybindField(
              label = "Key A",
              value = selectedPart.propellerKeybindA,
              accentColor = PropellerBladeSilver,
              testTag = "config_propeller_key_a",
              onValueChange = { onUpdatePropellerKeybinds(it, null) },
              modifier = Modifier.weight(1f),
            )
            CompactKeybindField(
              label = "Key B",
              value = selectedPart.propellerKeybindB,
              accentColor = PropellerBladeSilver,
              testTag = "config_propeller_key_b",
              onValueChange = { onUpdatePropellerKeybinds(null, it) },
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      if (selectedPart.type == VehiclePartType.ELECTRICAL_MOTOR) {
        CompactConfigSlider(
          label = "Rotation Force",
          valueText = "${selectedPart.motorForce.roundToInt()}",
          value = selectedPart.motorForce.coerceIn(5f, 250f),
          valueRange = 5f..250f,
          accentColor = MotorElectricBlue,
          testTag = "config_motor_force_slider",
          onValueChange = onUpdateMotorForce,
        )
        ConfigBooleanCheckboxRow(
          label = "Toggle",
          checked = selectedPart.motorToggle,
          testTag = "config_motor_toggle_checkbox",
          onToggle = { onUpdateMotorToggle(!selectedPart.motorToggle) },
        )
        if (selectedPart.isControllable) {
          CompactKeybindField(
            label = "Keybind",
            value = selectedPart.motorKeybind,
            accentColor = MotorElectricBlue,
            testTag = "config_motor_keybind_input",
            onValueChange = onUpdateMotorKeybind,
          )
        }
      }

      if (selectedPart.type == VehiclePartType.CLUTCH) {
        ConfigBooleanCheckboxRow(
          label = "Engaged",
          checked = selectedPart.clutchEngaged,
          testTag = "config_clutch_engaged_toggle",
          onToggle = { onUpdateClutchEngaged(!selectedPart.clutchEngaged) },
        )
        ConfigBooleanCheckboxRow(
          label = "Toggle",
          checked = selectedPart.clutchToggle,
          testTag = "config_clutch_toggle_checkbox",
          onToggle = { onUpdateClutchToggle(!selectedPart.clutchToggle) },
        )
        if (selectedPart.isControllable) {
          CompactKeybindField(
            label = "Keybind",
            value = selectedPart.clutchKeybind,
            accentColor = ClutchViolet,
            testTag = "config_clutch_keybind_input",
            onValueChange = onUpdateClutchKeybind,
          )
        }
      }

      // V2.9: Controllable checkbox on every keybinded part
      if (selectedPart.hasKeybindSupport) {
        ConfigBooleanCheckboxRow(
          label = "Controllable",
          checked = selectedPart.isControllable,
          testTag = "config_part_controllable_checkbox",
          onToggle = { onUpdateIsControllable(!selectedPart.isControllable) },
        )
      }

      // V2.9: Material Durability slider for every part
      CompactConfigSlider(
        label = "Durability",
        valueText = "${selectedPart.durability.roundToInt()}",
        value = selectedPart.durability.coerceIn(5f, 1000f),
        valueRange = 5f..1000f,
        accentColor = DurabilityStressAmber,
        testTag = "config_part_durability_slider",
        onValueChange = onUpdateDurability,
      )
    }
  }
}

@Composable
private fun CompactKeybindField(
  label: String,
  value: String,
  accentColor: Color,
  testTag: String,
  onValueChange: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
    singleLine = true,
    textStyle =
      MaterialTheme.typography.labelMedium.copy(
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Bold,
        color = TextPrimary,
      ),
    colors =
      OutlinedTextFieldDefaults.colors(
        focusedBorderColor = accentColor,
        unfocusedBorderColor = BorderSubtle,
        focusedLabelColor = accentColor,
        unfocusedLabelColor = TextSecondary,
        cursorColor = accentColor,
        focusedContainerColor = SurfaceCard,
        unfocusedContainerColor = SurfaceCard,
      ),
    modifier = modifier.fillMaxWidth().testTag(testTag),
  )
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
  controlMode: VehicleControlMode = VehicleControlMode.STANDARD,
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
      modifier =
        Modifier
          .widthIn(max = 520.dp)
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      verticalAlignment = Alignment.Bottom,
    ) {
      for (cat in VehicleCategory.entries) {
        val lockedOnBg = activeBuildLayer == 2 && cat != VehicleCategory.STRUCTURE
        val selected = cat == activeCategory && !lockedOnBg
        val accent = if (cat == VehicleCategory.ARMAMENT) ModeAccentArmament else ModeAccentBuild
        val icon =
          when (cat) {
            VehicleCategory.STRUCTURE -> Icons.Rounded.Construction
            VehicleCategory.MOVEMENT -> Icons.Rounded.DirectionsCar
            VehicleCategory.SENSORS -> Icons.Rounded.Sensors
            VehicleCategory.CONTROL -> Icons.Rounded.Tune
            VehicleCategory.ARMAMENT -> Icons.Rounded.LocalFireDepartment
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
                if (selected) accent.copy(alpha = 0.7f) else BorderSubtle,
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
            tint = if (selected) accent else TextSecondary,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = cat.displayName,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) accent else TextSecondary,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
          )
        }
      }
    }

    // Subcategory chips when the active category has grouped parts (Rotation & Air Pump only appear in Pre-Hardmode / Hardmode)
    val categoryParts =
      remember(activeCategory, controlMode) {
        VehiclePartType.entries.filter { pt ->
          pt.category == activeCategory &&
            (controlMode.requiresRotationalForce || (pt.subcategory != "Rotation" && pt != VehiclePartType.AIR_PUMP))
        }
      }
    val subcategories =
      remember(categoryParts) {
        val subs = categoryParts.mapNotNull { it.subcategory }.distinct()
        if (subs.isEmpty()) emptyList() else listOf("General") + subs
      }
    var activeSubcategory by remember(activeCategory, subcategories) { mutableStateOf("General") }
    val effectiveSub =
      if (subcategories.isEmpty() || activeSubcategory in subcategories) activeSubcategory else "General"
    val items =
      remember(categoryParts, subcategories, effectiveSub) {
        if (subcategories.isEmpty()) categoryParts
        else if (effectiveSub == "General") categoryParts.filter { it.subcategory == null }
        else categoryParts.filter { it.subcategory == effectiveSub }
      }

    if (subcategories.isNotEmpty()) {
      Row(
        modifier =
          Modifier
            .widthIn(max = 520.dp)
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
          .widthIn(max = 520.dp)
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
