package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.circuit.data.CircuitSaveCodec
import com.example.circuit.model.AppMode
import com.example.circuit.model.CategoryUiStyle
import com.example.circuit.model.GroundsLayer
import com.example.circuit.model.ToolMode
import com.example.circuit.ui.BottomCircuitDock
import com.example.circuit.ui.BottomRightUtilitiesCorner
import com.example.circuit.ui.BugTesterOverlay
import com.example.circuit.ui.CircuitCanvas
import com.example.circuit.ui.GroundsScreen
import com.example.circuit.ui.GroundsSpawnLayerDialog
import com.example.circuit.ui.LeftVerticalToolsRail
import com.example.circuit.ui.ManualBookOverlay
import com.example.circuit.ui.OverviewDisplayInspectorModal
import com.example.circuit.ui.OverviewDistancePlaneModal
import com.example.circuit.ui.OverviewTipsModal
import com.example.circuit.ui.RightBuildControls
import com.example.circuit.ui.RightVerticalCategoriesRail
import com.example.circuit.ui.SavesOverlay
import com.example.circuit.ui.AdvertisementOverlay
import com.example.circuit.ui.SettingsOverlay
import com.example.circuit.ui.TopComponentInfoBar
import com.example.circuit.ui.TopLeftModeNavigationBar
import com.example.circuit.ui.UpdateLogsOverlay
import com.example.circuit.ui.VehicleBuildWorkspace
import com.example.circuit.ui.VehicleConnectionsOverlay
import com.example.circuit.viewmodel.CircuitViewModel
import com.example.circuit.viewmodel.OverviewInspectTarget
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CircuitryTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
    )
    applyImmersiveFullscreen()
    setContent {
      CircuitryTheme {
        CircuitryGameScreen()
      }
    }
  }

  override fun onWindowFocusChanged(hasFocus: Boolean) {
    super.onWindowFocusChanged(hasFocus)
    if (hasFocus) {
      applyImmersiveFullscreen()
    }
  }

  private fun applyImmersiveFullscreen() {
    val controller = WindowCompat.getInsetsController(window, window.decorView)
    controller.systemBarsBehavior =
      WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    controller.hide(WindowInsetsCompat.Type.systemBars())
  }
}

@Composable
fun CircuitryGameScreen(viewModel: CircuitViewModel = viewModel()) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val clipboardManager = LocalClipboardManager.current
  val lifecycleOwner = LocalLifecycleOwner.current
  var pendingExportJson by remember { mutableStateOf<String?>(null) }
  var pendingBugLogText by remember { mutableStateOf<String?>(null) }

  DisposableEffect(lifecycleOwner, viewModel) {
    val observer =
      LifecycleEventObserver { _, event ->
        if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
          viewModel.autoSaveWorkspace()
        }
      }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val createDocumentLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
      val payload = pendingExportJson
      pendingExportJson = null
      if (uri != null && payload != null) {
        runCatching {
          context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(payload.toByteArray(Charsets.UTF_8))
          } ?: error("Unable to open destination file")
        }.onSuccess {
          viewModel.showStatusHint("Circuit exported successfully")
        }.onFailure { err ->
          viewModel.showStatusHint("Export failed: ${err.message}", isError = true)
        }
      }
    }

  val createBugLogLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("text/plain"),
    ) { uri ->
      val payload = pendingBugLogText
      pendingBugLogText = null
      if (uri != null && payload != null) {
        runCatching {
          context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(payload.toByteArray(Charsets.UTF_8))
          } ?: error("Unable to open destination file")
        }.onSuccess {
          viewModel.showStatusHint("Playtest log exported successfully")
        }.onFailure { err ->
          viewModel.showStatusHint("Log export failed: ${err.message}", isError = true)
        }
      }
    }

  val openDocumentLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
      if (uri != null) {
        runCatching {
          context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
            it.readText()
          } ?: error("Unable to read selected file")
        }.onSuccess { rawJson ->
          viewModel.importCircuitJson(rawJson)
        }.onFailure { err ->
          viewModel.showStatusHint("Import failed: ${err.message}", isError = true)
        }
      }
    }

  BackHandler(
    enabled =
      !uiState.isUpdateLogOpen &&
        !uiState.isManualOpen &&
        !uiState.isSavesOpen &&
        !uiState.isBugTesterOpen &&
        (uiState.isAdvertisementOpen ||
          uiState.isSettingsOpen ||
          uiState.isGroundsLayerPickerOpen ||
          uiState.isConnectionsOpen ||
          uiState.placingUiComponentId != null ||
          uiState.isPlacingKeybinds ||
          (uiState.appMode == AppMode.BUILD && uiState.selectedVehiclePartId != null) ||
          uiState.overviewTipStep != null ||
          uiState.overviewInspectTarget != null ||
          uiState.pendingPlacement != null ||
          (uiState.appMode == AppMode.LOGICS && uiState.activeTool != ToolMode.INTERACT)),
  ) {
    when {
      uiState.isAdvertisementOpen -> viewModel.closeAdvertisement()
      uiState.isSettingsOpen -> viewModel.closeSettings()
      uiState.isGroundsLayerPickerOpen -> viewModel.dismissGroundsLayerPicker()
      uiState.isConnectionsOpen -> viewModel.toggleConnectionsPanel(false)
      uiState.placingUiComponentId != null -> viewModel.finishUiPlacement()
      uiState.isPlacingKeybinds -> viewModel.finishKeybindPlacement()
      uiState.appMode == AppMode.BUILD && uiState.selectedVehiclePartId != null ->
        viewModel.selectVehiclePart(null)
      uiState.overviewTipStep != null -> viewModel.skipOverviewTips()
      uiState.overviewInspectTarget != null -> viewModel.dismissOverviewInspector()
      uiState.pendingPlacement != null -> viewModel.cancelPendingPlacement()
      uiState.appMode == AppMode.LOGICS && uiState.activeTool != ToolMode.INTERACT ->
        viewModel.selectTool(uiState.activeTool)
    }
  }

  Box(
    modifier = Modifier.fillMaxSize().background(AmoledBlack),
  ) {
    when (uiState.appMode) {
      AppMode.GROUNDS -> {
        GroundsScreen(
          groundsState = uiState.groundsState,
          groundsLayer = uiState.groundsSpawnedLayer,
          viewedLayer = uiState.groundsViewedLayer,
          vehicleParts = uiState.vehicleParts,
          vehicleWelds = uiState.vehicleWelds,
          vehiclePulleys = uiState.vehiclePulleys,
          vehiclePipes = uiState.vehiclePipes,
          components = uiState.components,
          placingComponent = uiState.placingUiComponent,
          easyModeEnabled = uiState.easyModeEnabled,
          controlMode = uiState.controlMode,
          keybindLayouts = uiState.keybindLayouts,
          isPlacingKeybinds = uiState.isPlacingKeybinds,
          selectedKeybindGroupKey = uiState.selectedKeybindGroupKey,
          activeKeybindGroupKeys = uiState.activeKeybindGroupKeys,
          onKeybindPressed = viewModel::setKeybindPressed,
          onSelectKeybindGroup = viewModel::selectKeybindGroup,
          onUpdateKeybindPlacement = viewModel::updateKeybindPlacement,
          onFinishKeybindPlacement = viewModel::finishKeybindPlacement,
          onUiPlacerPressed = viewModel::setUiPlacerPressed,
          onUpdateUiPlacementRect = viewModel::updateUiPlacementRect,
          onFinishPlacement = viewModel::finishUiPlacement,
          onRespawn = viewModel::respawnGroundsVehicle,
          modifier = Modifier.fillMaxSize(),
        )
      }

      AppMode.BUILD -> {
        VehicleBuildWorkspace(
          parts = uiState.vehicleParts,
          selectedPartId = uiState.selectedVehiclePartId,
          activeBuildLayer = uiState.activeBuildLayer,
          gridSnap = uiState.buildGridSnap,
          rotationStepDeg = uiState.buildRotationStepDeg,
          vehicleWelds = uiState.vehicleWelds,
          vehiclePulleys = uiState.vehiclePulleys,
          vehiclePipes = uiState.vehiclePipes,
          controlMode = uiState.controlMode,
          buildToolMode = uiState.buildToolMode,
          pendingWeldPartId = uiState.pendingWeldPartId,
          pendingConnectPartId = uiState.pendingConnectPartId,
          pendingPipePartId = uiState.pendingPipePartId,
          activeCategory = uiState.activeVehicleCategory,
          selectedPartType = uiState.selectedVehiclePartType,
          cameraOffset = uiState.vehicleCameraOffset,
          zoom = uiState.vehicleZoom,
          onSelectCategory = viewModel::selectVehicleCategory,
          onSelectPartType = viewModel::selectVehiclePartType,
          onSelectBuildToolMode = viewModel::setBuildToolMode,
          onStepGridSnap = viewModel::stepBuildGridSnap,
          onStepRotationDeg = viewModel::stepBuildRotationDeg,
          onWeldTapPart = viewModel::handleWeldTap,
          onWeldTogglePair = viewModel::toggleWeldPair,
          onConnectTapPart = viewModel::handleConnectTap,
          onConnectTogglePair = viewModel::togglePulleyPair,
          onPipeTapPart = viewModel::handlePipeTap,
          onPipeTogglePair = viewModel::togglePipePair,
          onOpenConnectionsForPart = viewModel::openConnectionsForPart,
          onPlacePart = viewModel::placeVehiclePartAt,
          onMovePart = viewModel::moveVehiclePart,
          onSelectPart = viewModel::selectVehiclePart,
          onScaleHorizontally = viewModel::scaleSelectedVehiclePartHorizontally,
          onScaleVertically = viewModel::scaleSelectedVehiclePartVertically,
          onRotateSelected = viewModel::rotateSelectedVehiclePart,
          onSetRotationSteps = viewModel::setSelectedVehiclePartRotation,
          onDeleteSelected = viewModel::deleteSelectedVehiclePart,
          onUpdateWheelWedged = viewModel::updateSelectedWheelWedged,
          onUpdateWheelFlipWedge = viewModel::updateSelectedWheelFlipWedge,
          onUpdateRadarVision = viewModel::updateSelectedRadarVision,
          onUpdateSeparatorForce = viewModel::updateSelectedSeparatorForce,
          onUpdateSeparatorKeybind = viewModel::updateSelectedSeparatorKeybind,
          onUpdateSuspensionStiffness = viewModel::updateSelectedSuspensionStiffness,
          onUpdateSuspensionDamping = viewModel::updateSelectedSuspensionDamping,
          onUpdateIonexThrust = viewModel::updateSelectedIonexThrust,
          onUpdateIonexPower = viewModel::updateSelectedIonexPower,
          onUpdateIonexKeybind = viewModel::updateSelectedIonexKeybind,
          onUpdateWheelMaxSpeed = viewModel::updateSelectedWheelMaxSpeed,
          onUpdateWheelTorque = viewModel::updateSelectedWheelTorque,
          onUpdateWheelKeybinds = viewModel::updateSelectedWheelKeybinds,
          onUpdateTrackKeybinds = viewModel::updateSelectedTrackKeybinds,
          onUpdatePropellerThrust = viewModel::updateSelectedPropellerThrust,
          onUpdatePropellerPower = viewModel::updateSelectedPropellerPower,
          onUpdatePropellerKeybinds = viewModel::updateSelectedPropellerKeybinds,
          onUpdateMotorForce = viewModel::updateSelectedMotorForce,
          onUpdateMotorKeybind = viewModel::updateSelectedMotorKeybind,
          onUpdateMotorToggle = viewModel::updateSelectedMotorToggle,
          onUpdateClutchEngaged = viewModel::updateSelectedClutchEngaged,
          onUpdateClutchKeybind = viewModel::updateSelectedClutchKeybind,
          onUpdateClutchToggle = viewModel::updateSelectedClutchToggle,
          onUpdateIsControllable = viewModel::updateSelectedIsControllable,
          onUpdateDurability = viewModel::updateSelectedDurability,
          onUpdatePistonHeight = viewModel::updateSelectedPistonHeight,
          onUpdatePistonKeybind = viewModel::updateSelectedPistonKeybind,
          onUpdatePistonToggle = viewModel::updateSelectedPistonToggle,
          onUpdateValveKeybind = viewModel::updateSelectedValveKeybind,
          onUpdateValveToggle = viewModel::updateSelectedValveToggle,
          onUpdateValveOpen = viewModel::updateSelectedValveOpen,
          onUpdateSpringKeybind = viewModel::updateSelectedSpringKeybind,
          onUpdateTntForce = viewModel::updateSelectedTntForce,
          onUpdateTntRange = viewModel::updateSelectedTntRange,
          onUpdateTntPower = viewModel::updateSelectedTntPower,
          onUpdateGunpowderCompressed = viewModel::updateSelectedGunpowderCompressed,
          onUpdatePressureMeterTarget = viewModel::updateSelectedPressureMeterTarget,
          onUpdateReliefPsuLimit = viewModel::updateSelectedReliefPsuLimit,
          onUpdateFlowPercent = viewModel::updateSelectedFlowPercent,
          onUpdateFlowKeybinds = viewModel::updateSelectedFlowKeybinds,
          onUpdateGasOutputKeybind = viewModel::updateSelectedGasOutputKeybind,
          onUpdateGasOutputToggle = viewModel::updateSelectedGasOutputToggle,
          onUpdateServoKeybinds = viewModel::updateSelectedServoKeybinds,
          onUpdateServoKeyAngleStep = viewModel::updateSelectedServoKeyAngleStep,
          onUpdateGovernorTargetRpm = viewModel::updateSelectedGovernorTargetRpm,
          onUpdateTachometerTarget = viewModel::updateSelectedTachometerTarget,
          onPan = viewModel::panVehicleCanvas,
          onZoom = viewModel::zoomVehicleCanvas,
          modifier = Modifier.fillMaxSize(),
        )
      }

      AppMode.LOGICS -> {
        // 1. Pure Black AMOLED Grid Canvas with unconditional panning
        CircuitCanvas(
          uiState = uiState,
          onPan = viewModel::panBy,
          onZoom = viewModel::zoomBy,
          onGridTap = viewModel::onGridTap,
          onNodeTapped = viewModel::onNodeTapped,
          onConnectNodes = viewModel::connectNodes,
          modifier = Modifier.fillMaxSize(),
        )

        // 2. Top Informational Banner (cleared on left for TopLeftModeNavigationBar)
        TopComponentInfoBar(
          activeTool = uiState.activeTool,
          selectedBuildType = uiState.selectedBuildType,
          pendingPlacement = uiState.pendingPlacement,
          selectedComponent = uiState.selectedComponent,
          wires = uiState.wires,
          modifier = Modifier.align(Alignment.TopCenter),
        )

        // 3a. Left Vertical Tools Rail (expands briefly on selection)
        LeftVerticalToolsRail(
          activeTool = uiState.activeTool,
          onSelectTool = viewModel::selectTool,
          modifier = Modifier.align(Alignment.CenterStart),
        )

        // 3b. Right-Middle Vertical Categories Rail (when Build tool & Vertical Bar style)
        val showVerticalCategories =
          uiState.activeTool == ToolMode.BUILD &&
            uiState.categoryUiStyle == CategoryUiStyle.VERTICAL_BAR
        if (showVerticalCategories) {
          RightVerticalCategoriesRail(
            activeCategory = uiState.activeCategory,
            easyModeEnabled = uiState.easyModeEnabled,
            hideLogicsUi = uiState.hideLogicsUi,
            onSelectCategory = viewModel::selectCategory,
            modifier = Modifier.align(Alignment.CenterEnd),
          )
        }

        // 3c. Side Right: Double-step build Confirm (Green), Cancel (Gray), Rotate
        RightBuildControls(
          pendingPlacement = uiState.pendingPlacement,
          onConfirm = viewModel::confirmPendingPlacement,
          onCancel = viewModel::cancelPendingPlacement,
          onRotate = viewModel::rotatePendingPlacement,
          extraEndPadding = if (showVerticalCategories) 74.dp else 14.dp,
          modifier = Modifier.align(Alignment.CenterEnd),
        )

        // 4. Bottom: Component panel / Config partial panel / Overview panel
        BottomCircuitDock(
          activeTool = uiState.activeTool,
          activeCategory = uiState.activeCategory,
          categoryUiStyle = uiState.categoryUiStyle,
          easyModeEnabled = uiState.easyModeEnabled,
          hideLogicsUi = uiState.hideLogicsUi,
          selectedBuildType = uiState.selectedBuildType,
          selectedComponent = uiState.selectedComponent,
          components = uiState.components,
          wires = uiState.wires,
          statusHint = uiState.statusHint,
          statusHintIsError = uiState.statusHintIsError,
          onSelectCategory = viewModel::selectCategory,
          onSelectBuildType = viewModel::selectBuildComponent,
          onRotateSelected = viewModel::rotateSelectedComponent,
          onDeleteSelected = viewModel::deleteSelectedComponent,
          onClearWiresSelected = viewModel::clearWiresForSelected,
          onUpdateCounterStep = viewModel::updateCounterStep,
          onUpdateCounterDefault = viewModel::updateCounterDefault,
          onResetCounter = viewModel::resetCounterValue,
          onResetMemory = viewModel::resetMemoryValue,
          onUpdateMemoryStoredValue = viewModel::updateMemoryStoredValue,
          onUpdateMemoryDefaultConfig = viewModel::updateMemoryDefaultConfig,
          onUpdateMemory8Address = viewModel::updateMemory8Address,
          onUpdateMemory8SlotValue = viewModel::updateMemory8SlotValue,
          onClearMemory8Slot = viewModel::clearMemory8Slot,
          onResetAllMemory8Slots = viewModel::resetAllMemory8Slots,
          onUpdateConstantConfig = viewModel::updateConstantConfig,
          onUpdateRgbSourceHex = viewModel::updateRgbSourceHex,
          onUpdateHexEncoderRgb = viewModel::updateHexEncoderRgb,
          onUpdateHexParserAsNumeral = viewModel::updateHexParserAsNumeral,
          onUpdateLampDefaultHex = viewModel::updateLampDefaultHex,
          onUpdateButtonToggleable = viewModel::updateButtonToggleable,
          onUpdateDualButtonToggleable = viewModel::updateDualButtonToggleable,
          onUpdateScreenCustomText = viewModel::updateScreenCustomText,
          onUpdate8x8Config = viewModel::update8x8Config,
          onUpdateRoundDecimals = viewModel::updateRoundDecimals,
          onUpdateConstA = viewModel::updateConstA,
          onUpdateConstB = viewModel::updateConstB,
          onUpdateConstIn = viewModel::updateConstIn,
          onUpdateConstVecBX = viewModel::updateConstVecBX,
          onUpdateConstVecBY = viewModel::updateConstVecBY,
          onUpdateConstStrA = viewModel::updateConstStrA,
          onUpdateConstStrB = viewModel::updateConstStrB,
          onUpdateConstStrIn = viewModel::updateConstStrIn,
          onUpdateTouchscreenCoords = viewModel::updateTouchscreenCoords,
          onUpdateUiPlacerConfig = viewModel::updateUiPlacerConfig,
          onUpdateScreenUiConfig = viewModel::updateScreenUiConfig,
          onStartUiPlacement = viewModel::startUiPlacement,
          onClear8x8Pixels = viewModel::clear8x8Pixels,
          onOpenOverviewInspector = viewModel::openOverviewInspector,
          onReplayOverviewTips = viewModel::replayOverviewTips,
          onOpenBugTester = viewModel::openBugTester,
          isBugTesterOpen = uiState.isBugTesterOpen,
          isBugTesterRunning = uiState.isBugTesterRunning,
          bugTestProgress = uiState.bugTestProgress,
          hasUnreadBugReport = uiState.hasUnreadBugReport,
          bugTestReportPassed = uiState.bugTestReport?.allPassed,
          onStopBugTester = viewModel::cancelBugTester,
          onDismissUnreadBugReport = viewModel::dismissUnreadBugReport,
          modifier = Modifier.align(Alignment.BottomCenter),
        )

        // 4b. Overview Centered Display / Cartesian Distance Plane Modals
        val inspectTarget = uiState.overviewInspectTarget
        if (uiState.activeTool == ToolMode.OVERVIEW && inspectTarget != null) {
          when (inspectTarget) {
            is OverviewInspectTarget.Display -> {
              val targetComp = uiState.components.find { it.id == inspectTarget.componentId }
              if (targetComp != null) {
                OverviewDisplayInspectorModal(
                  comp = targetComp,
                  wires = uiState.wires,
                  onDismiss = viewModel::dismissOverviewInspector,
                )
              }
            }
            is OverviewInspectTarget.DistancePlane -> {
              val targetComp = uiState.components.find { it.id == inspectTarget.componentId }
              if (targetComp != null) {
                OverviewDistancePlaneModal(
                  comp = targetComp,
                  wires = uiState.wires,
                  onDismiss = viewModel::dismissOverviewInspector,
                )
              }
            }
          }
        }

        // 4c. Overview First-Visit / Replayable Interactive Tips (Tip 0/3 .. 3/3)
        val tipStep = uiState.overviewTipStep
        if (uiState.activeTool == ToolMode.OVERVIEW && tipStep != null) {
          OverviewTipsModal(
            step = tipStep,
            onBack = viewModel::prevOverviewTip,
            onNext = viewModel::advanceOverviewTip,
            onSkip = viewModel::skipOverviewTips,
          )
        }
      }
    }

    // Top-Left Mode Navigation (Grounds | Build | Logics + Layer 1/2 bar below)
    if (uiState.placingUiComponentId == null && !uiState.isPlacingKeybinds) {
      val headerLayer =
        if (uiState.appMode == AppMode.GROUNDS) {
          if (uiState.groundsViewedLayer == GroundsLayer.SEA) 2 else 1
        } else {
          uiState.activeBuildLayer
        }
      TopLeftModeNavigationBar(
        appMode = uiState.appMode,
        activeLayer = headerLayer,
        easyModeEnabled = uiState.easyModeEnabled,
        keybindsEnabled = uiState.keybindsEnabled,
        isPlacingKeybinds = uiState.isPlacingKeybinds,
        connectionCount = uiState.vehicleConnections.size,
        showConnectionsButton = false,
        onSelectMode = viewModel::selectAppMode,
        onOpenGroundsPicker = viewModel::openGroundsLayerPicker,
        onSelectLayer = viewModel::selectActiveLayer,
        onOpenKeybinds = viewModel::openKeybindPlacement,
        onOpenConnections = { viewModel.toggleConnectionsPanel() },
        modifier = Modifier.align(Alignment.TopStart),
      )
    }

    // Centered Spawn Layer Mini Menu (Layer 1: Ingrounds vs Layer 2: Sea)
    AnimatedVisibility(
      visible = uiState.isGroundsLayerPickerOpen,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      GroundsSpawnLayerDialog(
        onSelectLayer = viewModel::spawnGroundsAtLayer,
        onDismiss = viewModel::dismissGroundsLayerPicker,
      )
    }

    // Bottom-Right Corner Utilities (Manual Book, Saves, Two-in-One Settings)
    if (uiState.appMode != AppMode.GROUNDS) {
      BottomRightUtilitiesCorner(
        onOpenManual = viewModel::openManual,
        onOpenSaves = viewModel::openSaves,
        onOpenSettings = viewModel::openSettings,
        isBugTesterRunning = uiState.isBugTesterRunning,
        bugTestProgress = uiState.bugTestProgress,
        hasUnreadBugReport = uiState.hasUnreadBugReport,
        bugTestReportPassed = uiState.bugTestReport?.allPassed,
        modifier = Modifier.align(Alignment.BottomEnd),
      )
    }

    // Vehicle Build <-> Logics Connections Overlay
    AnimatedVisibility(
      visible = uiState.isConnectionsOpen,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      VehicleConnectionsOverlay(
        vehicleParts = uiState.vehicleParts,
        components = uiState.components,
        connections = uiState.vehicleConnections,
        initialSelectedPartId = uiState.selectedConnectionPartId,
        onConnect = { compId, portId, partId, inputId ->
          viewModel.connectCircuitOutputToWheel(compId, portId, partId, inputId)
        },
        onConnectTelemetry = { source, partId, compId ->
          viewModel.connectVehicleTelemetryToSourceInput(source, partId, compId)
        },
        onDisconnect = viewModel::removeVehicleConnection,
        onClose = { viewModel.toggleConnectionsPanel(false) },
      )
    }

    // 5. Full-screen Manual Book overlay
    AnimatedVisibility(
      visible = uiState.isManualOpen,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      ManualBookOverlay(onClose = viewModel::closeManual)
    }

    // 6. 3-Slot Saves & Download/Import overlay
    AnimatedVisibility(
      visible = uiState.isSavesOpen,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      SavesOverlay(
        slots = uiState.saveSlots,
        currentComponentCount = uiState.components.size,
        currentWireCount = uiState.wires.size,
        onSaveSlot = viewModel::saveToSlot,
        onLoadSlot = viewModel::loadFromSlot,
        onDeleteSlot = viewModel::deleteSaveSlot,
        onDownloadSlot = { slotIndex ->
          viewModel.getSlotExportJson(slotIndex).onSuccess { json ->
            pendingExportJson = json
            createDocumentLauncher.launch("circuitry_v${CircuitSaveCodec.CURRENT_APP_VERSION}_slot$slotIndex.circuitry.json")
          }.onFailure { err ->
            viewModel.showStatusHint(err.message ?: "Export failed", isError = true)
          }
        },
        onDownloadCurrent = {
          pendingExportJson = viewModel.buildCurrentExportJson("Circuit")
          createDocumentLauncher.launch("circuitry_v${CircuitSaveCodec.CURRENT_APP_VERSION}_build.circuitry.json")
        },
        onImportFile = {
          openDocumentLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
        },
        onClose = viewModel::closeSaves,
      )
    }

    // 7. Bug Tester Bot Loading Screen & Detailed Playtest Log overlay
    AnimatedVisibility(
      visible = uiState.isBugTesterOpen,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      BugTesterOverlay(
        isRunning = uiState.isBugTesterRunning,
        progress = uiState.bugTestProgress,
        report = uiState.bugTestReport,
        boardComponents = uiState.components,
        boardWires = uiState.wires,
        onRunPlaytest = viewModel::runBugTester,
        onRunInBackground = viewModel::minimizeBugTester,
        onCancelPlaytest = viewModel::cancelBugTester,
        onCopyLog = { logText ->
          clipboardManager.setText(AnnotatedString(logText))
          viewModel.showStatusHint("Debugger log copied to clipboard")
        },
        onExportLog = { logText ->
          pendingBugLogText = logText
          createBugLogLauncher.launch("circuitry_v26_debugger_log.txt")
        },
        onClose = viewModel::closeBugTester,
        onStepTick = viewModel::stepSimulationOnce,
        onConnectNodes = viewModel::connectNodes,
        onRemoveWire = viewModel::removeWire,
        onTriggerButton = viewModel::triggerButton,
        onTriggerDualButton = viewModel::triggerDualButton,
        onRotateComponent = viewModel::rotateComponent,
        onDeleteComponent = viewModel::deleteComponent,
        onUpdateCounterStep = viewModel::updateCounterStep,
        onUpdateCounterDefault = viewModel::updateCounterDefault,
        onResetCounter = viewModel::resetCounterValue,
        onResetMemory = viewModel::resetMemoryValue,
        onUpdateMemoryDefaultConfig = viewModel::updateMemoryDefaultConfig,
        onUpdateMemory8Address = viewModel::updateMemory8Address,
        onClearMemory8Slot = viewModel::clearMemory8Slot,
        onResetAllMemory8Slots = viewModel::resetAllMemory8Slots,
        onUpdateConstantConfig = viewModel::updateConstantConfig,
        onUpdateRgbSourceHex = viewModel::updateRgbSourceHex,
        onUpdateHexEncoderRgb = viewModel::updateHexEncoderRgb,
        onUpdateLampDefaultHex = viewModel::updateLampDefaultHex,
        onUpdateButtonToggleable = viewModel::updateButtonToggleable,
        onUpdateScreenCustomText = viewModel::updateScreenCustomText,
        onUpdate8x8Config = viewModel::update8x8Config,
        onClear8x8Pixels = viewModel::clear8x8Pixels,
        onUpdateRoundDecimals = viewModel::updateRoundDecimals,
        onUpdateConstA = viewModel::updateConstA,
        onUpdateConstB = viewModel::updateConstB,
        onUpdateConstIn = viewModel::updateConstIn,
        onUpdateConstVecBX = viewModel::updateConstVecBX,
        onUpdateConstVecBY = viewModel::updateConstVecBY,
        onUpdateConstStrA = viewModel::updateConstStrA,
        onUpdateConstStrB = viewModel::updateConstStrB,
        onUpdateConstStrIn = viewModel::updateConstStrIn,
        onUpdateTouchscreenCoords = viewModel::updateTouchscreenCoords,
      )
    }

    // 7b. Two-in-One Settings Modal (Debugger + Update Logs + Category UI Style)
    AnimatedVisibility(
      visible = uiState.isSettingsOpen,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      SettingsOverlay(
        categoryUiStyle = uiState.categoryUiStyle,
        easyModeEnabled = uiState.easyModeEnabled,
        controlMode = uiState.controlMode,
        isBugTesterRunning = uiState.isBugTesterRunning,
        bugTestProgress = uiState.bugTestProgress,
        hasUnreadBugReport = uiState.hasUnreadBugReport,
        bugTestReportPassed = uiState.bugTestReport?.allPassed,
        onSelectCategoryUiStyle = viewModel::setCategoryUiStyle,
        onToggleEasyMode = viewModel::setEasyModeEnabled,
        onSelectControlMode = viewModel::setControlMode,
        onOpenBugTester = viewModel::openBugTester,
        onOpenUpdateLogs = viewModel::openUpdateLogs,
        onOpenAdvertisement = viewModel::openAdvertisement,
        onClose = viewModel::closeSettings,
      )
    }

    // 8. One-time-per-launch Update Logs modal (also reopenable from Settings)
    AnimatedVisibility(
      visible = uiState.isUpdateLogOpen,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      UpdateLogsOverlay(onDismiss = viewModel::dismissUpdateLogs)
    }

    // 9. V2.95 Fullscreen Advertisement Showcase
    AnimatedVisibility(
      visible = uiState.isAdvertisementOpen,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      AdvertisementOverlay(
        onClose = viewModel::closeAdvertisement,
        modifier = Modifier.fillMaxSize(),
      )
    }
  }
}
