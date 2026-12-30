package com.example.circuit.viewmodel

import android.app.Application
import android.content.Context
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.circuit.data.CircuitSaveCodec
import com.example.circuit.data.CircuitSaveStorage
import com.example.circuit.data.SaveSlotInfo
import com.example.circuit.data.SavedCircuitSnapshot
import com.example.circuit.engine.BugTestProgress
import com.example.circuit.engine.BugTestReport
import com.example.circuit.engine.CircuitBugTesterBot
import com.example.circuit.engine.CircuitSimulator
import com.example.circuit.engine.DebuggerCategory
import com.example.circuit.engine.GroundsPhysicsEngine
import com.example.circuit.engine.WireValidationResult
import com.example.circuit.engine.physics.BodyCluster
import com.example.circuit.engine.physics.VehicleHitboxes
import com.example.circuit.model.AppMode
import com.example.circuit.model.BuildToolMode
import com.example.circuit.model.CategoryUiStyle
import com.example.circuit.model.CircuitComponent
import com.example.circuit.model.ComponentCategory
import com.example.circuit.model.ComponentConfig
import com.example.circuit.model.ComponentType
import com.example.circuit.model.ConstantMode
import com.example.circuit.model.GasPortRole
import com.example.circuit.model.GroundsLayer
import com.example.circuit.model.GroundsPhysicsState
import com.example.circuit.model.KeybindPlacement
import com.example.circuit.model.NodeRef
import com.example.circuit.model.PendingBuildPlacement
import com.example.circuit.model.PipeConnection
import com.example.circuit.model.PipePairResult
import com.example.circuit.model.PulleyConnection
import com.example.circuit.model.PulleyPairResult
import com.example.circuit.model.RotationPortRole
import com.example.circuit.model.SignalType
import com.example.circuit.model.SignalValue
import com.example.circuit.model.ToolMode
import com.example.circuit.model.VehicleCategory
import com.example.circuit.model.VehicleConnection
import com.example.circuit.model.VehicleConnectionDirection
import com.example.circuit.model.VehicleControlMode
import com.example.circuit.model.VehiclePart
import com.example.circuit.model.VehiclePartType
import com.example.circuit.model.VehicleTelemetrySource
import com.example.circuit.model.VehicleWeld
import com.example.circuit.model.Wire
import com.example.circuit.model.generateUniqueConnectionTag
import com.example.circuit.model.makeKeybindGroupKey
import com.example.circuit.model.normalizeHexColor
import com.example.circuit.model.rotateNormCoords
import com.example.circuit.model.roundMax3Decimals
import com.example.circuit.model.validatePipeConnection
import com.example.circuit.model.validatePulleyConnection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

sealed interface OverviewInspectTarget {
  data class Display(val componentId: String) : OverviewInspectTarget
  data class DistancePlane(val componentId: String) : OverviewInspectTarget
}

data class CircuitUiState(
  val appMode: AppMode = AppMode.BUILD,
  val components: List<CircuitComponent> = emptyList(),
  val wires: List<Wire> = emptyList(),
  val vehicleParts: List<VehiclePart> = emptyList(),
  val vehicleConnections: List<VehicleConnection> = emptyList(),
  val vehicleWelds: List<VehicleWeld> = emptyList(),
  val vehiclePulleys: List<PulleyConnection> = emptyList(),
  val vehiclePipes: List<PipeConnection> = emptyList(),
  val buildToolMode: BuildToolMode = BuildToolMode.MOVE,
  val pendingWeldPartId: String? = null,
  val pendingConnectPartId: String? = null,
  val pendingPipePartId: String? = null,
  val activeVehicleCategory: VehicleCategory = VehicleCategory.STRUCTURE,
  val selectedVehiclePartType: VehiclePartType = VehiclePartType.BLOCK_1X1,
  val selectedVehiclePartId: String? = null,
  val activeBuildLayer: Int = 1,
  val groundsLayer: GroundsLayer = GroundsLayer.INGROUNDS,
  val groundsSpawnedLayer: GroundsLayer = GroundsLayer.INGROUNDS,
  val groundsViewedLayer: GroundsLayer = GroundsLayer.INGROUNDS,
  val isGroundsLayerPickerOpen: Boolean = false,
  val buildGridSnap: Float = 1f,
  val buildRotationStepDeg: Float = 90f,
  val vehicleCameraOffset: Offset = Offset.Zero,
  val vehicleZoom: Float = 1f,
  val isConnectionsOpen: Boolean = false,
  val selectedConnectionPartId: String? = null,
  val placingUiComponentId: String? = null,
  val groundsState: GroundsPhysicsState = GroundsPhysicsState(),
  val activeTool: ToolMode = ToolMode.INTERACT,
  val activeCategory: ComponentCategory = ComponentCategory.DISPLAYS,
  val selectedBuildType: ComponentType = ComponentType.SCREEN,
  val pendingPlacement: PendingBuildPlacement? = null,
  val selectedComponentId: String? = null,
  val selectedWireOrigin: NodeRef? = null,
  val statusHint: String? = null,
  val statusHintIsError: Boolean = false,
  val cameraOffset: Offset = Offset.Zero,
  val zoom: Float = 1f,
  val isUpdateLogOpen: Boolean = true,
  val isManualOpen: Boolean = false,
  val isSavesOpen: Boolean = false,
  val isSettingsOpen: Boolean = false,
  val isAdvertisementOpen: Boolean = false,
  val categoryUiStyle: CategoryUiStyle = CategoryUiStyle.VERTICAL_BAR,
  val controlMode: VehicleControlMode = VehicleControlMode.STANDARD,
  val keybindLayouts: Map<String, KeybindPlacement> = emptyMap(),
  val isPlacingKeybinds: Boolean = false,
  val selectedKeybindGroupKey: String? = null,
  val activeKeybindGroupKeys: Set<String> = emptySet(),
  val isBugTesterOpen: Boolean = false,
  val isBugTesterRunning: Boolean = false,
  val hasUnreadBugReport: Boolean = false,
  val bugTestProgress: BugTestProgress? = null,
  val bugTestReport: BugTestReport? = null,
  val saveSlots: List<SaveSlotInfo> = emptyList(),
  val overviewInspectTarget: OverviewInspectTarget? = null,
  val overviewTipStep: Int? = null,
  val hasSeenOverviewTips: Boolean = false,
) {
  val easyModeEnabled: Boolean
    get() = controlMode == VehicleControlMode.EASY

  val keybindsEnabled: Boolean
    get() = controlMode.keybindsEnabled

  val hideLogicsUi: Boolean
    get() = controlMode.hideLogicsUi

  val selectedComponent: CircuitComponent?
    get() = components.find { it.id == selectedComponentId }

  val selectedVehiclePart: VehiclePart?
    get() = vehicleParts.find { it.id == selectedVehiclePartId }

  val placingUiComponent: CircuitComponent?
    get() = components.find { it.id == placingUiComponentId }
}

class CircuitViewModel(application: Application) : AndroidViewModel(application) {

  private val prefs = application.getSharedPreferences("circuitry_prefs", Context.MODE_PRIVATE)
  private val savesDir = application.filesDir.resolve("circuit_saves")
  private val saveStorage = CircuitSaveStorage(savesDir)

  private val _uiState =
    MutableStateFlow(
      CircuitUiState(
        saveSlots = saveStorage.listSlots(),
        hasSeenOverviewTips = prefs.getBoolean("has_seen_overview_tips", false),
        categoryUiStyle =
          runCatching {
            CategoryUiStyle.valueOf(
              prefs.getString("category_ui_style", CategoryUiStyle.VERTICAL_BAR.name)
                ?: CategoryUiStyle.VERTICAL_BAR.name,
            )
          }.getOrDefault(CategoryUiStyle.VERTICAL_BAR),
        controlMode =
          prefs.getString("control_mode", null)?.let { raw ->
            runCatching { VehicleControlMode.valueOf(raw) }.getOrNull()
          } ?: if (prefs.getBoolean("easy_mode_enabled", false)) {
            VehicleControlMode.EASY
          } else {
            VehicleControlMode.STANDARD
          },
      ),
    )
  val uiState: StateFlow<CircuitUiState> = _uiState.asStateFlow()

  private var bugTesterJob: Job? = null
  private var cachedClusterSource: List<VehiclePart>? = null
  private var cachedClusterWeldsSource: List<VehicleWeld>? = null
  private var cachedClusterDetachedSeparators: Set<String> = emptySet()
  private var cachedClusterSeveredWelds: Set<String> = emptySet()
  private var cachedClusters: List<BodyCluster> = emptyList()
  private var lastSyncComponents: List<CircuitComponent>? = null
  private var lastSyncParts: List<VehiclePart>? = null
  private var lastSyncConnections: List<VehicleConnection>? = null
  private var lastPhysicsTickNano: Long = 0L

  init {
    saveStorage.loadAutoSave()?.getOrNull()?.let { snapshot ->
      applyLoadedSnapshot(snapshot, hint = "", closeSaves = false)
    }
    viewModelScope.launch {
      lastPhysicsTickNano = System.nanoTime()
      while (isActive) {
        val state = _uiState.value
        val modalOpen =
          state.isUpdateLogOpen ||
            state.isManualOpen ||
            state.isSavesOpen ||
            state.isSettingsOpen ||
            state.isAdvertisementOpen ||
            state.isBugTesterOpen ||
            state.isConnectionsOpen
        val activeGrounds =
          state.appMode == AppMode.GROUNDS &&
            state.placingUiComponentId == null &&
            !state.isPlacingKeybinds &&
            !modalOpen
        delay(if (activeGrounds) 16L else 60L)
        val nowNano = System.nanoTime()
        val elapsedSec = ((nowNano - lastPhysicsTickNano) / 1_000_000_000f).coerceIn(0.008f, 0.05f)
        lastPhysicsTickNano = nowNano
        tickSimulation(dtSec = if (activeGrounds) elapsedSec else 0.05f)
      }
    }
  }

  private fun syncVehicleConnectionNodeTypes(
    components: List<CircuitComponent>,
    vehicleParts: List<VehiclePart>,
    vehicleConnections: List<VehicleConnection>,
  ): List<CircuitComponent> {
    val partsById = vehicleParts.associateBy { it.id }
    val outBoundByComp = mutableMapOf<String, SignalType>()
    val inBoundByComp = mutableMapOf<String, SignalType>()
    for (conn in vehicleConnections) {
      when (conn.direction) {
        VehicleConnectionDirection.LOGICS_TO_VEHICLE -> {
          val part = partsById[conn.toVehiclePartId] ?: continue
          val reqType = part.type.connectionPorts.find { it.id == conn.toInputId }?.signalType ?: SignalType.NUMBER
          outBoundByComp.putIfAbsent(conn.fromComponentId, reqType)
        }
        VehicleConnectionDirection.VEHICLE_TO_LOGICS -> {
          val telemetry = VehicleTelemetrySource.entries.find { it.id == conn.fromTelemetryId }
          if (telemetry != null) {
            inBoundByComp[conn.toComponentId] = telemetry.signalType
          }
        }
      }
    }
    return components.map { comp ->
      val expectedType =
        when (comp.type) {
          ComponentType.SOURCE_OUTPUT -> outBoundByComp[comp.id]
          ComponentType.SOURCE_INPUT -> inBoundByComp[comp.id]
          else -> return@map comp
        }
      if (comp.runtime.vehicleBoundSignalType == expectedType) {
        comp
      } else {
        comp.copy(runtime = comp.runtime.copy(vehicleBoundSignalType = expectedType))
      }
    }
  }

  private fun assignMissingTags(
    components: List<CircuitComponent>,
    vehicleParts: List<VehiclePart>,
  ): Pair<List<CircuitComponent>, List<VehiclePart>> {
    val used = mutableSetOf<String>()
    components.forEach { if (it.connectionTag.isNotBlank()) used.add(it.connectionTag) }
    vehicleParts.forEach { if (it.tag.isNotBlank()) used.add(it.tag) }
    val taggedComps =
      components.map { comp ->
        if (comp.isSourceBridge && comp.connectionTag.isBlank()) {
          val tag = generateUniqueConnectionTag(used)
          used.add(tag)
          comp.copy(connectionTag = tag)
        } else {
          comp
        }
      }
    val taggedParts =
      vehicleParts.map { part ->
        if (part.hasConnections && part.tag.isBlank()) {
          val tag = generateUniqueConnectionTag(used)
          used.add(tag)
          part.copy(tag = tag)
        } else {
          part
        }
      }
    return taggedComps to taggedParts
  }

  private fun applyVehicleTelemetryInputs(
    components: List<CircuitComponent>,
    vehicleConnections: List<VehicleConnection>,
    groundsState: GroundsPhysicsState,
    vehicleParts: List<VehiclePart>,
  ): List<CircuitComponent> {
    val compById = components.associateBy { it.id }
    val vehicleInputs =
      vehicleConnections.filter { it.direction == VehicleConnectionDirection.VEHICLE_TO_LOGICS }
        .associateBy { it.toComponentId }
    if (vehicleInputs.isEmpty() && components.none { it.type == ComponentType.SOURCE_INPUT }) {
      return components
    }
    return components.map { comp ->
      if (comp.type != ComponentType.SOURCE_INPUT) {
        comp
      } else {
        val conn = vehicleInputs[comp.id]
        val nextSignal =
          if (conn != null) {
            GroundsPhysicsEngine.resolveVehicleTelemetrySignal(
              conn = conn,
              state = groundsState,
              parts = vehicleParts,
              connections = vehicleConnections,
              componentsById = compById,
            )
          } else {
            SignalValue.Unconnected
          }
        if (nextSignal == comp.runtime.vehicleInputSignal) {
          comp
        } else {
          comp.copy(runtime = comp.runtime.copy(vehicleInputSignal = nextSignal))
        }
      }
    }
  }

  private fun getCachedClusters(
    parts: List<VehiclePart>,
    welds: List<VehicleWeld>,
    detachedSeparatorIds: Set<String>,
    severedWeldIds: Set<String> = emptySet(),
  ): List<BodyCluster> {
    if (
      parts !== cachedClusterSource ||
        welds !== cachedClusterWeldsSource ||
        detachedSeparatorIds != cachedClusterDetachedSeparators ||
        severedWeldIds != cachedClusterSeveredWelds
    ) {
      cachedClusterSource = parts
      cachedClusterWeldsSource = welds
      cachedClusterDetachedSeparators = detachedSeparatorIds
      cachedClusterSeveredWelds = severedWeldIds
      cachedClusters = GroundsPhysicsEngine.clusterParts(parts, welds, detachedSeparatorIds, severedWeldIds)
    }
    return cachedClusters
  }

  private fun tickSimulation(dtSec: Float = 0.05f) {
    val now = System.currentTimeMillis()
    _uiState.update { state ->
      val needsSync =
        state.components !== lastSyncComponents ||
          state.vehicleParts !== lastSyncParts ||
          state.vehicleConnections !== lastSyncConnections
      val withNodeTypes =
        if (needsSync) {
          val synced =
            syncVehicleConnectionNodeTypes(
              components = state.components,
              vehicleParts = state.vehicleParts,
              vehicleConnections = state.vehicleConnections,
            )
          lastSyncComponents = synced
          lastSyncParts = state.vehicleParts
          lastSyncConnections = state.vehicleConnections
          synced
        } else {
          state.components
        }
      val hasVehicleToLogics =
        state.vehicleConnections.any { it.direction == VehicleConnectionDirection.VEHICLE_TO_LOGICS }
      val withTelemetry =
        if (hasVehicleToLogics) {
          applyVehicleTelemetryInputs(
            components = withNodeTypes,
            vehicleConnections = state.vehicleConnections,
            groundsState = state.groundsState,
            vehicleParts = state.vehicleParts,
          )
        } else {
          withNodeTypes
        }
      val updated =
        if (withTelemetry.isEmpty()) withTelemetry
        else CircuitSimulator.step(withTelemetry, state.wires, now)
      val anyModalBlockingPhysics =
        state.isUpdateLogOpen ||
          state.isManualOpen ||
          state.isSavesOpen ||
          state.isSettingsOpen ||
          state.isAdvertisementOpen ||
          state.isBugTesterOpen ||
          state.isConnectionsOpen
      val nextGrounds =
        if (
          state.appMode == AppMode.GROUNDS &&
            state.placingUiComponentId == null &&
            !state.isPlacingKeybinds &&
            !anyModalBlockingPhysics
        ) {
          GroundsPhysicsEngine.stepVehicle(
            state = state.groundsState,
            parts = state.vehicleParts,
            connections = state.vehicleConnections,
            components = updated,
            dtSec = dtSec,
            cachedClusters =
              getCachedClusters(
                state.vehicleParts,
                state.vehicleWelds,
                state.groundsState.triggeredSeparatorIds,
                state.groundsState.severedWeldIds,
              ),
            welds = state.vehicleWelds,
            pulleyConnections = state.vehiclePulleys,
            layer = state.groundsSpawnedLayer,
            simTimeSec = state.groundsState.seaTimeSec,
            allParts = state.vehicleParts,
            weldsRef = state.vehicleWelds,
            easyModeEnabled = state.easyModeEnabled,
            activeKeybindGroupKeys = state.activeKeybindGroupKeys,
            controlMode = state.controlMode,
            pipeConnections = state.vehiclePipes,
          )
        } else {
          state.groundsState
        }
      val compsChanged = updated !== state.components && updated != state.components
      val groundsChanged = nextGrounds !== state.groundsState
      if (!compsChanged && !groundsChanged) {
        state
      } else {
        if (compsChanged) lastSyncComponents = updated
        state.copy(
          components = if (compsChanged) updated else state.components,
          groundsState = nextGrounds,
        )
      }
    }
  }

  fun stepSimulationOnce() {
    tickSimulation(dtSec = 0.05f)
  }

  fun openGroundsLayerPicker() {
    _uiState.update {
      it.copy(
        isGroundsLayerPickerOpen = true,
        isConnectionsOpen = false,
        statusHint = null,
        statusHintIsError = false,
      )
    }
  }

  fun dismissGroundsLayerPicker() {
    _uiState.update { it.copy(isGroundsLayerPickerOpen = false) }
  }

  fun spawnGroundsAtLayer(layer: GroundsLayer) {
    _uiState.update { state ->
      state.copy(
        appMode = AppMode.GROUNDS,
        groundsLayer = layer,
        groundsSpawnedLayer = layer,
        groundsViewedLayer = layer,
        isGroundsLayerPickerOpen = false,
        isConnectionsOpen = false,
        groundsState = GroundsPhysicsState(vehicleX = 0f, vehicleY = 0f, layer = layer),
        activeKeybindGroupKeys = emptySet(),
        statusHint = null,
        statusHintIsError = false,
      )
    }
  }

  fun selectActiveLayer(layer: Int) {
    val normalized = if (layer == 2) 2 else 1
    _uiState.update { state ->
      when (state.appMode) {
        AppMode.GROUNDS -> {
          val targetLayer = if (normalized == 2) GroundsLayer.SEA else GroundsLayer.INGROUNDS
          if (state.groundsViewedLayer == targetLayer) {
            state
          } else {
            // Switching layers in Grounds changes only the viewed layer; spawned vehicle stays on its layer (hued out).
            state.copy(groundsViewedLayer = targetLayer)
          }
        }
        AppMode.BUILD, AppMode.LOGICS -> {
          // Build unified on Layer 1 (automatically backs Layer 2).
          if (state.activeBuildLayer == 1) state else state.copy(activeBuildLayer = 1)
        }
      }
    }
  }

  fun stepBuildGridSnap(increase: Boolean) {
    val steps = listOf(0.25f, 0.5f, 1f, 2f, 4f)
    _uiState.update { state ->
      val idx = steps.indexOfFirst { kotlin.math.abs(it - state.buildGridSnap) < 0.01f }.takeIf { it >= 0 } ?: 2
      val nextIdx = (idx + if (increase) 1 else -1).coerceIn(0, steps.lastIndex)
      state.copy(buildGridSnap = steps[nextIdx])
    }
  }

  fun stepBuildRotationDeg(increase: Boolean) {
    val steps = listOf(15f, 30f, 45f, 90f, 180f)
    _uiState.update { state ->
      val idx = steps.indexOfFirst { kotlin.math.abs(it - state.buildRotationStepDeg) < 0.1f }.takeIf { it >= 0 } ?: 3
      val nextIdx = (idx + if (increase) 1 else -1).coerceIn(0, steps.lastIndex)
      state.copy(buildRotationStepDeg = steps[nextIdx])
    }
  }

  fun selectAppMode(mode: AppMode) {
    _uiState.update { state ->
      val nextGrounds =
        if (mode == AppMode.GROUNDS && state.appMode != AppMode.GROUNDS) {
          GroundsPhysicsState(vehicleX = 0f, vehicleY = 0f, layer = state.groundsSpawnedLayer)
        } else {
          state.groundsState
        }
      state.copy(
        appMode = mode,
        groundsViewedLayer = if (mode == AppMode.GROUNDS) state.groundsSpawnedLayer else state.groundsViewedLayer,
        isGroundsLayerPickerOpen = false,
        placingUiComponentId = if (mode == AppMode.GROUNDS) state.placingUiComponentId else null,
        isPlacingKeybinds = if (mode == AppMode.GROUNDS) state.isPlacingKeybinds else false,
        selectedKeybindGroupKey = if (mode == AppMode.GROUNDS) state.selectedKeybindGroupKey else null,
        activeKeybindGroupKeys = emptySet(),
        pendingWeldPartId = null,
        pendingConnectPartId = null,
        isConnectionsOpen = false,
        groundsState = nextGrounds,
        statusHint = null,
        statusHintIsError = false,
      )
    }
  }

  fun respawnGroundsVehicle() {
    _uiState.update { state ->
      state.copy(
        groundsViewedLayer = state.groundsSpawnedLayer,
        activeKeybindGroupKeys = emptySet(),
        groundsState = GroundsPhysicsState(vehicleX = 0f, vehicleY = 0f, layer = state.groundsSpawnedLayer),
      )
    }
  }

  fun openConnectionsForPart(partId: String) {
    _uiState.update { state ->
      val part = state.vehicleParts.find { it.id == partId } ?: return@update state
      if (!part.hasConnections) return@update state
      state.copy(
        selectedVehiclePartId = partId,
        selectedConnectionPartId = partId,
        isConnectionsOpen = true,
        isManualOpen = false,
        isSavesOpen = false,
        isSettingsOpen = false,
        isBugTesterOpen = false,
        isUpdateLogOpen = false,
      )
    }
  }

  fun toggleConnectionsPanel(open: Boolean? = null) {
    _uiState.update { state ->
      val target = open ?: !state.isConnectionsOpen
      state.copy(
        isConnectionsOpen = target,
        selectedConnectionPartId = if (target) state.selectedConnectionPartId ?: state.selectedVehiclePartId else null,
        isManualOpen = false,
        isSavesOpen = false,
        isSettingsOpen = false,
        isBugTesterOpen = false,
        isUpdateLogOpen = false,
      )
    }
  }

  fun selectVehicleCategory(category: VehicleCategory) {
    _uiState.update { state ->
      val defaultPart = VehiclePartType.entries.firstOrNull { it.category == category }
      state.copy(
        activeVehicleCategory = category,
        selectedVehiclePartType =
          if (state.selectedVehiclePartType.category == category) state.selectedVehiclePartType
          else defaultPart ?: state.selectedVehiclePartType,
      )
    }
  }

  fun selectVehiclePartType(partType: VehiclePartType) {
    _uiState.update {
      it.copy(
        activeVehicleCategory = partType.category,
        selectedVehiclePartType = partType,
      )
    }
  }

  fun placeVehiclePartAt(type: VehiclePartType, gridX: Float, gridY: Float) {
    _uiState.update { state ->
      val snap = state.buildGridSnap.coerceAtLeast(0.125f)
      val snapX = (kotlin.math.round(gridX / snap) * snap).coerceIn(-30f, 30f)
      val snapY = (kotlin.math.round(gridY / snap) * snap).coerceIn(-20f, 20f)
      val usedTags =
        buildSet {
          state.components.forEach { if (it.connectionTag.isNotBlank()) add(it.connectionTag) }
          state.vehicleParts.forEach { if (it.tag.isNotBlank()) add(it.tag) }
        }
      val tag = if (type.connectionPorts.isNotEmpty()) generateUniqueConnectionTag(usedTags) else ""
      val created =
        VehiclePart(
          type = type,
          gridX = snapX,
          gridY = snapY,
          width = type.defaultWidth,
          height = type.defaultHeight,
          rotationSteps = type.defaultRotationSteps,
          tag = tag,
          buildLayer = 1,
        )
      state.copy(
        vehicleParts = state.vehicleParts + created,
        selectedVehiclePartId = null, // Drag & drop does not auto-select until clicked
        statusHint = null,
        statusHintIsError = false,
      )
    }
  }

  fun moveVehiclePart(partId: String, newGridX: Float, newGridY: Float) {
    _uiState.update { state ->
      val snap = state.buildGridSnap.coerceAtLeast(0.125f)
      val snapX = (kotlin.math.round(newGridX / snap) * snap).coerceIn(-30f, 30f)
      val snapY = (kotlin.math.round(newGridY / snap) * snap).coerceIn(-20f, 20f)
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == partId) part.copy(gridX = snapX, gridY = snapY) else part
          },
      )
    }
  }

  fun selectVehiclePart(partId: String?) {
    _uiState.update { state ->
      state.copy(selectedVehiclePartId = partId)
    }
  }

  fun scaleSelectedVehiclePartHorizontally(newWidth: Float, anchorRight: Boolean) {
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      val snap = state.buildGridSnap
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id) part.scaledHorizontally(newWidth, anchorRight, gridSnap = snap) else part
          },
      )
    }
  }

  fun scaleSelectedVehiclePartVertically(newHeight: Float, anchorBottom: Boolean) {
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      val snap = state.buildGridSnap
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id) part.scaledVertically(newHeight, anchorBottom, gridSnap = snap) else part
          },
      )
    }
  }

  fun rotateSelectedVehiclePart() {
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      val stepDeg = state.buildRotationStepDeg
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id) {
              val nextDeg = ((part.effectiveRotationDeg + stepDeg) % 360f + 360f) % 360f
              val nearestStep = ((kotlin.math.round(nextDeg / 90f).toInt() % 4) + 4) % 4
              val isRightAngle = kotlin.math.abs(nextDeg - nearestStep * 90f) < 0.05f ||
                kotlin.math.abs(nextDeg - 360f) < 0.05f
              part.copy(
                rotationSteps = nearestStep,
                rotationAngleDeg = if (isRightAngle) null else nextDeg,
              )
            } else {
              part
            }
          },
      )
    }
  }

  fun setSelectedVehiclePartRotation(rotationSteps: Int) {
    val normalized = ((rotationSteps % 4) + 4) % 4
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id) part.copy(rotationSteps = normalized, rotationAngleDeg = null) else part
          },
      )
    }
  }

  fun deleteSelectedVehiclePart() {
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      val nextParts = state.vehicleParts.filterNot { it.id == id }
      val nextConns =
        state.vehicleConnections.filterNot {
          it.toVehiclePartId == id || it.fromVehiclePartId == id
        }
      val nextWelds = state.vehicleWelds.filterNot { it.references(id) }
      val nextPulleys = state.vehiclePulleys.filterNot { it.references(id) }
      val nextPipes = state.vehiclePipes.filterNot { it.references(id) }
      val synced = syncVehicleConnectionNodeTypes(state.components, nextParts, nextConns)
      state.copy(
        components = synced,
        vehicleParts = nextParts,
        vehicleConnections = nextConns,
        vehicleWelds = nextWelds,
        vehiclePulleys = nextPulleys,
        vehiclePipes = nextPipes,
        pendingWeldPartId = if (state.pendingWeldPartId == id) null else state.pendingWeldPartId,
        pendingConnectPartId = if (state.pendingConnectPartId == id) null else state.pendingConnectPartId,
        pendingPipePartId = if (state.pendingPipePartId == id) null else state.pendingPipePartId,
        selectedVehiclePartId = null,
      )
    }
  }

  fun updateSelectedWheelWedged(wedged: Boolean) {
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.WHEEL_2X2) {
              part.copy(wedged = wedged, flipWedge = if (wedged) part.flipWedge else false)
            } else {
              part
            }
          },
      )
    }
  }

  fun updateSelectedWheelFlipWedge(flipWedge: Boolean) {
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.WHEEL_2X2 && part.wedged) {
              part.copy(flipWedge = flipWedge)
            } else {
              part
            }
          },
      )
    }
  }

  fun updateSelectedRadarVision(degrees: Float) {
    val clamped = degrees.coerceIn(5f, 360f)
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id &&
              (part.type == VehiclePartType.RADAR || part.type == VehiclePartType.HEAT_SEEKER_RADAR)
            ) {
              part.copy(radarVisionDegrees = clamped)
            } else {
              part
            }
          },
      )
    }
  }

  fun updateSelectedSeparatorForce(force: Float) {
    val clamped = force.coerceIn(50f, 1500f)
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.SEPARATOR) {
              part.copy(separatorForce = clamped)
            } else {
              part
            }
          },
      )
    }
  }

  fun updateSelectedSuspensionStiffness(stiffness: Float) {
    val clamped = stiffness.coerceIn(10f, 200f)
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.SUSPENSION) {
              part.copy(suspensionStiffness = clamped)
            } else {
              part
            }
          },
      )
    }
  }

  fun updateSelectedSuspensionDamping(damping: Float) {
    val clamped = damping.coerceIn(1f, 40f)
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.SUSPENSION) {
              part.copy(suspensionDamping = clamped)
            } else {
              part
            }
          },
      )
    }
  }

  fun updateSelectedIonexThrust(thrust: Float) {
    val clamped = thrust.coerceIn(0f, 500f)
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.IONEX) {
              part.copy(ionexThrustPreset = clamped)
            } else {
              part
            }
          },
      )
    }
  }

  fun updateSelectedIonexPower(powerPct: Float) {
    val clamped = powerPct.coerceIn(0f, 100f)
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.IONEX) {
              part.copy(ionexPowerPreset = clamped)
            } else {
              part
            }
          },
      )
    }
  }

  fun updateSelectedIonexKeybind(rawKey: String) {
    val cleaned = rawKey.take(12)
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.IONEX) {
              part.copy(ionexKeybind = cleaned)
            } else {
              part
            }
          },
      )
    }
  }

  fun updateSelectedWheelMaxSpeed(maxSpeed: Float) {
    val clamped = maxSpeed.coerceIn(5f, 140f)
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id &&
              (part.type == VehiclePartType.WHEEL_2X2 || part.type == VehiclePartType.TRACKS)
            ) {
              part.copy(wheelMaxSpeedPreset = clamped)
            } else {
              part
            }
          },
      )
    }
  }

  fun updateSelectedWheelTorque(torque: Float) {
    val clamped = torque.coerceIn(5f, 200f)
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id &&
              (part.type == VehiclePartType.WHEEL_2X2 || part.type == VehiclePartType.TRACKS)
            ) {
              part.copy(wheelTorquePreset = clamped)
            } else {
              part
            }
          },
      )
    }
  }

  fun updateSelectedWheelKeybinds(reverseKey: String? = null, forwardKey: String? = null) {
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.WHEEL_2X2) {
              part.copy(
                wheelReverseKeybind = reverseKey?.take(8) ?: part.wheelReverseKeybind,
                wheelForwardKeybind = forwardKey?.take(8) ?: part.wheelForwardKeybind,
              )
            } else {
              part
            }
          },
      )
    }
  }

  fun updateSelectedTrackKeybinds(reverseKey: String? = null, forwardKey: String? = null) {
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.TRACKS) {
              part.copy(
                trackReverseKeybind = reverseKey?.take(8) ?: part.trackReverseKeybind,
                trackForwardKeybind = forwardKey?.take(8) ?: part.trackForwardKeybind,
              )
            } else {
              part
            }
          },
      )
    }
  }

  fun updateSelectedSeparatorKeybind(rawKey: String) {
    val cleaned = rawKey.take(12)
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.SEPARATOR) {
              part.copy(separatorKeybind = cleaned)
            } else {
              part
            }
          },
      )
    }
  }

  fun updateSelectedIsControllable(controllable: Boolean) {
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.hasKeybindSupport) part.copy(isControllable = controllable) else part
          },
      )
    }
  }

  fun updateSelectedDurability(durability: Float) {
    val clamped = durability.coerceIn(5f, 1000f)
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id) part.copy(durability = clamped) else part
          },
      )
    }
  }

  fun updateSelectedMotorToggle(toggle: Boolean) {
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.ELECTRICAL_MOTOR) {
              part.copy(motorToggle = toggle)
            } else part
          },
      )
    }
  }

  fun updateSelectedClutchToggle(toggle: Boolean) {
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.CLUTCH) {
              part.copy(clutchToggle = toggle)
            } else part
          },
      )
    }
  }

  fun updateSelectedPistonHeight(height: Float) {
    val clamped = height.coerceIn(0.5f, 6f)
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.PNEUMATIC_PISTON) {
              part.copy(pistonTargetHeight = clamped)
            } else part
          },
      )
    }
  }

  fun updateSelectedPistonKeybind(rawKey: String) {
    val cleaned = rawKey.take(12)
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.PNEUMATIC_PISTON) {
              part.copy(pistonKeybind = cleaned)
            } else part
          },
      )
    }
  }

  fun updateSelectedPistonToggle(toggle: Boolean) {
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.PNEUMATIC_PISTON) {
              part.copy(pistonToggle = toggle)
            } else part
          },
      )
    }
  }

  fun updateSelectedValveKeybind(rawKey: String) {
    val cleaned = rawKey.take(12)
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.VALVE) {
              part.copy(valveKeybind = cleaned)
            } else part
          },
      )
    }
  }

  fun updateSelectedValveToggle(toggle: Boolean) {
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.VALVE) {
              part.copy(valveToggle = toggle)
            } else part
          },
      )
    }
  }

  fun updateSelectedValveOpen(open: Boolean) {
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.VALVE) {
              part.copy(valveOpen = open)
            } else part
          },
      )
    }
  }

  fun updateSelectedSpringKeybind(rawKey: String) {
    val cleaned = rawKey.take(12)
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.SPRING_LOADED) {
              part.copy(springKeybind = cleaned)
            } else part
          },
      )
    }
  }

  fun updateSelectedTntForce(force: Float) {
    val clamped = force.coerceIn(10f, 3000f)
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.TNT) part.copy(tntForce = clamped) else part
          },
      )
    }
  }

  fun updateSelectedTntRange(range: Float) {
    val clamped = range.coerceIn(1f, 24f)
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.TNT) part.copy(tntRange = clamped) else part
          },
      )
    }
  }

  fun updateSelectedTntPower(power: Float) {
    val clamped = power.coerceIn(10f, 1000f)
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.TNT) part.copy(tntPower = clamped) else part
          },
      )
    }
  }

  fun updateSelectedGunpowderCompressed(level: Int) {
    val clamped = level.coerceIn(1, 5)
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.GUNPOWDER) {
              part.copy(gunpowderCompressed = clamped)
            } else {
              part
            }
          },
      )
    }
  }

  fun updateSelectedPressureMeterTarget(targetId: String) {
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.PRESSURE_METER &&
              (targetId.isEmpty() || state.vehicleParts.any { it.id == targetId && it.type.gasRole == GasPortRole.STORAGE })
            ) {
              part.copy(pressureMeterTargetId = targetId)
            } else part
          },
      )
    }
  }

  fun updateSelectedReliefPsuLimit(limit: Float) {
    val clamped = limit.coerceIn(5f, 150f)
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.RELIEF_VALVE) {
              part.copy(reliefPsuLimit = clamped)
            } else part
          },
      )
    }
  }

  fun updateSelectedFlowPercent(percent: Float) {
    val clamped = percent.coerceIn(0f, 100f)
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.FLOW_RESTRICTOR) {
              part.copy(flowPercent = clamped)
            } else part
          },
      )
    }
  }

  fun updateSelectedFlowKeybinds(incKey: String? = null, decKey: String? = null) {
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.FLOW_RESTRICTOR) {
              part.copy(
                flowIncreaseKeybind = incKey?.take(12) ?: part.flowIncreaseKeybind,
                flowDecreaseKeybind = decKey?.take(12) ?: part.flowDecreaseKeybind,
              )
            } else part
          },
      )
    }
  }

  fun updateSelectedGasOutputKeybind(rawKey: String) {
    val cleaned = rawKey.take(12)
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.GAS_OUTPUT) {
              part.copy(gasOutputKeybind = cleaned)
            } else part
          },
      )
    }
  }

  fun updateSelectedGasOutputToggle(toggle: Boolean) {
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.GAS_OUTPUT) {
              part.copy(gasOutputToggle = toggle)
            } else part
          },
      )
    }
  }

  fun updateSelectedServoKeybinds(leftKey: String? = null, rightKey: String? = null) {
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.SERVO) {
              part.copy(
                servoKeybindLeft = leftKey?.take(12) ?: part.servoKeybindLeft,
                servoKeybindRight = rightKey?.take(12) ?: part.servoKeybindRight,
              )
            } else part
          },
      )
    }
  }

  fun updateSelectedServoKeyAngleStep(stepDeg: Float) {
    val clamped = stepDeg.coerceIn(5f, 180f)
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.SERVO) {
              part.copy(servoKeyAngleStep = clamped)
            } else part
          },
      )
    }
  }

  fun updateSelectedGovernorTargetRpm(rpm: Float) {
    val clamped = rpm.coerceIn(5f, 200f)
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.RPM_GOVERNOR) {
              part.copy(governorTargetRpm = clamped)
            } else part
          },
      )
    }
  }

  fun updateSelectedTachometerTarget(targetId: String) {
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.TACHOMETER &&
              (targetId.isEmpty() || state.vehicleParts.any { it.id == targetId && it.type.rotationRole != RotationPortRole.NONE })
            ) {
              part.copy(tachometerTargetId = targetId)
            } else part
          },
      )
    }
  }

  fun updateSelectedPropellerThrust(thrust: Float) {
    val clamped = thrust.coerceIn(0f, 400f)
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.PROPELLER) {
              part.copy(propellerThrustPreset = clamped)
            } else {
              part
            }
          },
      )
    }
  }

  fun updateSelectedPropellerPower(powerPct: Float) {
    val clamped = powerPct.coerceIn(0f, 100f)
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.PROPELLER) {
              part.copy(propellerPowerPreset = clamped)
            } else {
              part
            }
          },
      )
    }
  }

  fun updateSelectedPropellerKeybinds(keyA: String? = null, keyB: String? = null) {
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.PROPELLER) {
              part.copy(
                propellerKeybindA = keyA?.take(8) ?: part.propellerKeybindA,
                propellerKeybindB = keyB?.take(8) ?: part.propellerKeybindB,
              )
            } else {
              part
            }
          },
      )
    }
  }

  fun updateSelectedMotorForce(force: Float) {
    val clamped = force.coerceIn(5f, 250f)
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.ELECTRICAL_MOTOR) {
              part.copy(motorForce = clamped)
            } else {
              part
            }
          },
      )
    }
  }

  fun updateSelectedMotorKeybind(rawKey: String) {
    val cleaned = rawKey.take(12)
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.ELECTRICAL_MOTOR) {
              part.copy(motorKeybind = cleaned)
            } else {
              part
            }
          },
      )
    }
  }

  fun updateSelectedClutchEngaged(engaged: Boolean) {
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.CLUTCH) {
              part.copy(clutchEngaged = engaged)
            } else {
              part
            }
          },
      )
    }
  }

  fun updateSelectedClutchKeybind(rawKey: String) {
    val cleaned = rawKey.take(12)
    _uiState.update { state ->
      val id = state.selectedVehiclePartId ?: return@update state
      state.copy(
        vehicleParts =
          state.vehicleParts.map { part ->
            if (part.id == id && part.type == VehiclePartType.CLUTCH) {
              part.copy(clutchKeybind = cleaned)
            } else {
              part
            }
          },
      )
    }
  }

  fun setBuildToolMode(mode: BuildToolMode) {
    _uiState.update {
      it.copy(
        buildToolMode = mode,
        pendingWeldPartId = null,
        pendingConnectPartId = null,
        pendingPipePartId = null,
      )
    }
  }

  fun handleWeldTap(partId: String) {
    _uiState.update { state ->
      val tapped = state.vehicleParts.find { it.id == partId } ?: return@update state
      if (tapped.buildLayer != 1) {
        return@update state.copy(
          statusHint = "Weld failed: part is not weldable",
          statusHintIsError = true,
        )
      }
      val first = state.pendingWeldPartId
      when {
        first == null -> state.copy(pendingWeldPartId = partId, statusHint = null, statusHintIsError = false)
        first == partId -> state.copy(pendingWeldPartId = null, statusHint = null, statusHintIsError = false)
        else -> {
          val existing = state.vehicleWelds.find { it.connects(first, partId) }
          if (existing != null) {
            return@update state.copy(
              vehicleWelds = state.vehicleWelds.filterNot { it.id == existing.id },
              pendingWeldPartId = null,
              statusHint = "Weld removed",
              statusHintIsError = false,
            )
          }
          val firstPart = state.vehicleParts.find { it.id == first }
            ?: return@update state.copy(pendingWeldPartId = null)
          if (firstPart.buildLayer != 1 || tapped.buildLayer != 1) {
            return@update state.copy(
              pendingWeldPartId = null,
              statusHint = "Weld failed: parts must be applicable",
              statusHintIsError = true,
            )
          }
          if (!VehicleHitboxes.partsSpatiallyTouch(firstPart, tapped, margin = 0.25f)) {
            return@update state.copy(
              pendingWeldPartId = null,
              statusHint = "Weld failed: parts must be touching",
              statusHintIsError = true,
            )
          }
          state.copy(
            vehicleWelds = state.vehicleWelds + VehicleWeld(partAId = first, partBId = partId),
            pendingWeldPartId = null,
            statusHint = "Welded: ${firstPart.type.shortLabel} ↔ ${tapped.type.shortLabel}",
            statusHintIsError = false,
          )
        }
      }
    }
  }

  fun toggleWeldPair(partAId: String, partBId: String) {
    if (partAId == partBId) return
    _uiState.update { state ->
      val partA = state.vehicleParts.find { it.id == partAId } ?: return@update state
      val partB = state.vehicleParts.find { it.id == partBId } ?: return@update state
      val existing = state.vehicleWelds.find { it.connects(partAId, partBId) }
      if (existing != null) {
        return@update state.copy(
          vehicleWelds = state.vehicleWelds.filterNot { it.id == existing.id },
          pendingWeldPartId = null,
          statusHint = "Weld removed",
          statusHintIsError = false,
        )
      }
      if (partA.buildLayer != 1 || partB.buildLayer != 1) {
        return@update state.copy(
          pendingWeldPartId = null,
          statusHint = "Weld failed: parts must be applicable",
          statusHintIsError = true,
        )
      }
      if (!VehicleHitboxes.partsSpatiallyTouch(partA, partB, margin = 0.25f)) {
        return@update state.copy(
          pendingWeldPartId = null,
          statusHint = "Weld failed: parts must be touching",
          statusHintIsError = true,
        )
      }
      state.copy(
        vehicleWelds = state.vehicleWelds + VehicleWeld(partAId = partAId, partBId = partBId),
        pendingWeldPartId = null,
        statusHint = "Welded: ${partA.type.shortLabel} ↔ ${partB.type.shortLabel}",
        statusHintIsError = false,
      )
    }
  }

  fun handleConnectTap(partId: String) {
    _uiState.update { state ->
      val tapped = state.vehicleParts.find { it.id == partId } ?: return@update state
      val firstId = state.pendingConnectPartId
      if (firstId == null) {
        if (tapped.type.rotationRole == com.example.circuit.model.RotationPortRole.NONE) {
          return@update state.copy(
            statusHint = "Connect only supports Rotation & Movement parts",
            statusHintIsError = true,
          )
        }
        return@update state.copy(
          pendingConnectPartId = partId,
          statusHint = null,
          statusHintIsError = false,
        )
      }
      if (firstId == partId) {
        return@update state.copy(pendingConnectPartId = null, statusHint = null, statusHintIsError = false)
      }
      val first = state.vehicleParts.find { it.id == firstId }
        ?: return@update state.copy(pendingConnectPartId = null)
      when (val result = validatePulleyConnection(first, tapped, state.vehiclePulleys)) {
        is PulleyPairResult.Valid ->
          state.copy(
            vehiclePulleys =
              state.vehiclePulleys +
                PulleyConnection(fromPartId = result.fromPartId, toPartId = result.toPartId),
            pendingConnectPartId = null,
            statusHint = "Pulley linked: ${first.type.shortLabel} ↔ ${tapped.type.shortLabel}",
            statusHintIsError = false,
          )
        is PulleyPairResult.RemoveExisting ->
          state.copy(
            vehiclePulleys = state.vehiclePulleys.filterNot { it.id == result.existingId },
            pendingConnectPartId = null,
            statusHint = "Pulley disconnected",
            statusHintIsError = false,
          )
        is PulleyPairResult.Invalid ->
          state.copy(
            pendingConnectPartId = null,
            statusHint = result.reason,
            statusHintIsError = true,
          )
      }
    }
  }

  fun togglePulleyPair(partAId: String, partBId: String) {
    if (partAId == partBId) return
    _uiState.update { state ->
      val partA = state.vehicleParts.find { it.id == partAId } ?: return@update state
      val partB = state.vehicleParts.find { it.id == partBId } ?: return@update state
      when (val result = validatePulleyConnection(partA, partB, state.vehiclePulleys)) {
        is PulleyPairResult.Valid ->
          state.copy(
            vehiclePulleys =
              state.vehiclePulleys +
                PulleyConnection(fromPartId = result.fromPartId, toPartId = result.toPartId),
            pendingConnectPartId = null,
            statusHint = "Pulley linked: ${partA.type.shortLabel} ↔ ${partB.type.shortLabel}",
            statusHintIsError = false,
          )
        is PulleyPairResult.RemoveExisting ->
          state.copy(
            vehiclePulleys = state.vehiclePulleys.filterNot { it.id == result.existingId },
            pendingConnectPartId = null,
            statusHint = "Pulley disconnected",
            statusHintIsError = false,
          )
        is PulleyPairResult.Invalid ->
          state.copy(
            pendingConnectPartId = null,
            statusHint = result.reason,
            statusHintIsError = true,
          )
      }
    }
  }

  fun handlePipeTap(partId: String) {
    _uiState.update { state ->
      val tapped = state.vehicleParts.find { it.id == partId } ?: return@update state
      val firstId = state.pendingPipePartId
      if (firstId == null) {
        if (tapped.type.gasRole == GasPortRole.NONE) {
          return@update state.copy(
            statusHint = "${tapped.type.displayName} does not accept Pressure/Gas",
            statusHintIsError = true,
          )
        }
        return@update state.copy(
          pendingPipePartId = partId,
          statusHint = null,
          statusHintIsError = false,
        )
      }
      if (firstId == partId) {
        return@update state.copy(pendingPipePartId = null, statusHint = null, statusHintIsError = false)
      }
      val first = state.vehicleParts.find { it.id == firstId }
        ?: return@update state.copy(pendingPipePartId = null)
      when (val result = validatePipeConnection(first, tapped, state.vehiclePipes)) {
        is PipePairResult.Valid ->
          state.copy(
            vehiclePipes =
              state.vehiclePipes +
                PipeConnection(fromPartId = result.fromPartId, toPartId = result.toPartId),
            pendingPipePartId = null,
            statusHint = "Pipe linked: ${first.type.shortLabel} ↔ ${tapped.type.shortLabel}",
            statusHintIsError = false,
          )
        is PipePairResult.RemoveExisting ->
          state.copy(
            vehiclePipes = state.vehiclePipes.filterNot { it.id == result.existingId },
            pendingPipePartId = null,
            statusHint = "Pipe disconnected",
            statusHintIsError = false,
          )
        is PipePairResult.Invalid ->
          state.copy(
            pendingPipePartId = null,
            statusHint = result.reason,
            statusHintIsError = true,
          )
      }
    }
  }

  fun togglePipePair(partAId: String, partBId: String) {
    if (partAId == partBId) return
    _uiState.update { state ->
      val partA = state.vehicleParts.find { it.id == partAId } ?: return@update state
      val partB = state.vehicleParts.find { it.id == partBId } ?: return@update state
      when (val result = validatePipeConnection(partA, partB, state.vehiclePipes)) {
        is PipePairResult.Valid ->
          state.copy(
            vehiclePipes =
              state.vehiclePipes +
                PipeConnection(fromPartId = result.fromPartId, toPartId = result.toPartId),
            pendingPipePartId = null,
            statusHint = "Pipe linked: ${partA.type.shortLabel} ↔ ${partB.type.shortLabel}",
            statusHintIsError = false,
          )
        is PipePairResult.RemoveExisting ->
          state.copy(
            vehiclePipes = state.vehiclePipes.filterNot { it.id == result.existingId },
            pendingPipePartId = null,
            statusHint = "Pipe disconnected",
            statusHintIsError = false,
          )
        is PipePairResult.Invalid ->
          state.copy(
            pendingPipePartId = null,
            statusHint = result.reason,
            statusHintIsError = true,
          )
      }
    }
  }

  fun panVehicleCanvas(delta: Offset) {
    _uiState.update { it.copy(vehicleCameraOffset = it.vehicleCameraOffset + delta) }
  }

  fun zoomVehicleCanvas(factor: Float) {
    _uiState.update { it.copy(vehicleZoom = (it.vehicleZoom * factor).coerceIn(0.45f, 2.2f)) }
  }

  fun connectCircuitOutputToWheel(
    fromComponentId: String,
    fromPortId: String,
    wheelPartId: String,
    inputId: String = "speed",
  ) {
    _uiState.update { state ->
      val srcComp = state.components.find { it.id == fromComponentId } ?: return@update state
      if (srcComp.type != ComponentType.SOURCE_OUTPUT) {
        return@update state.copy(
          statusHint = "Connections require Source Output",
          statusHintIsError = true,
        )
      }
      val targetPart = state.vehicleParts.find { it.id == wheelPartId } ?: return@update state
      val spec = targetPart.type.connectionPorts.find { it.id == inputId } ?: return@update state
      val boundType = srcComp.runtime.vehicleBoundSignalType
      if (boundType != null && boundType != spec.signalType) {
        return@update state.copy(
          statusHint = "Node locked to ${boundType.displayName}",
          statusHintIsError = true,
        )
      }
      val filtered =
        state.vehicleConnections.filterNot {
          it.direction == VehicleConnectionDirection.LOGICS_TO_VEHICLE &&
            it.toVehiclePartId == wheelPartId &&
            it.toInputId == inputId
        }
      val added =
        VehicleConnection(
          direction = VehicleConnectionDirection.LOGICS_TO_VEHICLE,
          fromComponentId = fromComponentId,
          fromPortId = fromPortId,
          toVehiclePartId = wheelPartId,
          toInputId = inputId,
        )
      val nextConns = filtered + added
      val synced = syncVehicleConnectionNodeTypes(state.components, state.vehicleParts, nextConns)
      val stepped = CircuitSimulator.step(synced, state.wires, System.currentTimeMillis())
      state.copy(
        vehicleConnections = nextConns,
        components = stepped,
        statusHint = "Linked ${spec.label} <-> SRCOUT #${srcComp.connectionTag.ifBlank { "---" }}",
        statusHintIsError = false,
      )
    }
  }

  fun connectVehicleTelemetryToSourceInput(
    telemetrySource: VehicleTelemetrySource,
    fromPartId: String = "",
    toComponentId: String,
  ) {
    _uiState.update { state ->
      val srcComp = state.components.find { it.id == toComponentId } ?: return@update state
      if (srcComp.type != ComponentType.SOURCE_INPUT) {
        return@update state
      }
      val boundType = srcComp.runtime.vehicleBoundSignalType
      if (boundType != null && boundType != telemetrySource.signalType) {
        return@update state.copy(
          statusHint = "Node locked to ${boundType.displayName}",
          statusHintIsError = true,
        )
      }
      val filtered =
        state.vehicleConnections.filterNot {
          it.direction == VehicleConnectionDirection.VEHICLE_TO_LOGICS &&
            it.toComponentId == toComponentId &&
            it.toPortId == "in"
        }
      val added =
        VehicleConnection(
          direction = VehicleConnectionDirection.VEHICLE_TO_LOGICS,
          fromVehiclePartId = fromPartId,
          fromTelemetryId = telemetrySource.id,
          toComponentId = toComponentId,
          toPortId = "in",
        )
      val nextConns = filtered + added
      val synced = syncVehicleConnectionNodeTypes(state.components, state.vehicleParts, nextConns)
      val withTelemetry =
        applyVehicleTelemetryInputs(
          components = synced,
          vehicleConnections = nextConns,
          groundsState = state.groundsState,
          vehicleParts = state.vehicleParts,
        )
      val stepped = CircuitSimulator.step(withTelemetry, state.wires, System.currentTimeMillis())
      state.copy(vehicleConnections = nextConns, components = stepped)
    }
  }

  fun removeVehicleConnection(connectionId: String) {
    _uiState.update { state ->
      val nextConns = state.vehicleConnections.filterNot { it.id == connectionId }
      val synced = syncVehicleConnectionNodeTypes(state.components, state.vehicleParts, nextConns)
      val stepped = CircuitSimulator.step(synced, state.wires, System.currentTimeMillis())
      state.copy(
        vehicleConnections = nextConns,
        components = stepped,
      )
    }
  }

  fun updateUiPlacerConfig(
    componentId: String,
    holdable: Boolean? = null,
    size: Double? = null,
    label: String? = null,
  ) {
    _uiState.update { state ->
      val updated =
        state.components.map { comp ->
          if (comp.id != componentId || comp.type != ComponentType.UI_PLACER) {
            comp
          } else {
            val nextHoldable = holdable ?: comp.config.uiPlacerHoldable
            val nextToggle = !nextHoldable
            val nextSize =
              if (size != null) roundMax3Decimals(size).coerceIn(36.0, 200.0)
              else comp.config.uiPlacerSize
            val ratio = (nextSize.toFloat() / comp.config.uiPlacerSize.toFloat().coerceAtLeast(1f))
            comp.copy(
              config =
                comp.config.copy(
                  uiPlacerHoldable = nextHoldable,
                  uiPlacerToggleable = nextToggle,
                  uiPlacerSize = nextSize,
                  uiPlacerWidthDp = (comp.config.uiPlacerWidthDp * ratio).coerceIn(48f, 240f),
                  uiPlacerHeightDp = (comp.config.uiPlacerHeightDp * ratio).coerceIn(48f, 200f),
                  uiPlacerLabel = label?.take(8) ?: comp.config.uiPlacerLabel,
                ),
              runtime =
                if (holdable == true) comp.runtime.copy(uiButtonActive = false)
                else comp.runtime,
            )
          }
        }
      val stepped = CircuitSimulator.step(updated, state.wires, System.currentTimeMillis())
      state.copy(components = stepped)
    }
  }

  fun updateScreenUiConfig(
    componentId: String,
    label: String? = null,
    defaultHex: String? = null,
  ) {
    _uiState.update { state ->
      val updated =
        state.components.map { comp ->
          if (comp.id != componentId || comp.type != ComponentType.SCREEN_UI) {
            comp
          } else {
            comp.copy(
              config =
                comp.config.copy(
                  uiPlacerLabel = label?.take(10) ?: comp.config.uiPlacerLabel,
                  screenUiDefaultHex =
                    if (defaultHex != null) normalizeHexColor(defaultHex, comp.config.screenUiDefaultHex)
                    else comp.config.screenUiDefaultHex,
                ),
            )
          }
        }
      state.copy(components = updated)
    }
  }

  fun setUiPlacerPressed(componentId: String, pressed: Boolean) {
    val now = System.currentTimeMillis()
    _uiState.update { state ->
      val updated =
        state.components.map { comp ->
          if (comp.id != componentId || comp.type != ComponentType.UI_PLACER) {
            comp
          } else if (!comp.config.uiPlacerHoldable) {
            if (pressed) {
              comp.copy(runtime = comp.runtime.copy(uiButtonActive = !comp.runtime.uiButtonActive))
            } else {
              comp
            }
          } else {
            comp.copy(runtime = comp.runtime.copy(uiButtonActive = pressed))
          }
        }
      val stepped = CircuitSimulator.step(updated, state.wires, now)
      state.copy(components = stepped)
    }
  }

  fun startUiPlacement(componentId: String) {
    _uiState.update { state ->
      if (state.components.none {
          it.id == componentId && (it.type == ComponentType.UI_PLACER || it.type == ComponentType.SCREEN_UI)
        }
      ) {
        return@update state
      }
      state.copy(
        appMode = AppMode.GROUNDS,
        placingUiComponentId = componentId,
        isConnectionsOpen = false,
        statusHint = "Drag HUD box or Red/Blue resize arrows",
        statusHintIsError = false,
      )
    }
  }

  fun updateUiPlacementRect(
    componentId: String,
    normX: Float? = null,
    normY: Float? = null,
    widthDp: Float? = null,
    heightDp: Float? = null,
  ) {
    updateComponentConfig(componentId) { cfg ->
      val w = (widthDp ?: cfg.uiPlacerWidthDp).coerceIn(48f, 240f)
      val h = (heightDp ?: cfg.uiPlacerHeightDp).coerceIn(48f, 200f)
      cfg.copy(
        uiPlacerX = (normX ?: cfg.uiPlacerX).coerceIn(0.04f, 0.96f),
        uiPlacerY = (normY ?: cfg.uiPlacerY).coerceIn(0.06f, 0.94f),
        uiPlacerWidthDp = w,
        uiPlacerHeightDp = h,
        uiPlacerSize = roundMax3Decimals(((w + h) * 0.5).toDouble()),
      )
    }
  }

  fun finishUiPlacement() {
    _uiState.update { state ->
      val placedId = state.placingUiComponentId
      state.copy(
        appMode = AppMode.LOGICS,
        activeTool = ToolMode.CONFIGURE,
        selectedComponentId = placedId ?: state.selectedComponentId,
        placingUiComponentId = null,
        statusHint = "UI Placer HUD position saved",
        statusHintIsError = false,
      )
    }
  }

  fun openUpdateLogs() {
    _uiState.update {
      it.copy(
        isUpdateLogOpen = true,
        isManualOpen = false,
        isSavesOpen = false,
        isSettingsOpen = false,
        isBugTesterOpen = false,
      )
    }
  }

  fun dismissUpdateLogs() {
    _uiState.update { it.copy(isUpdateLogOpen = false) }
  }

  fun openManual() {
    _uiState.update {
      it.copy(
        isManualOpen = true,
        isSavesOpen = false,
        isSettingsOpen = false,
        isBugTesterOpen = false,
        isUpdateLogOpen = false,
      )
    }
  }

  fun closeManual() {
    _uiState.update { it.copy(isManualOpen = false) }
  }

  fun openSaves() {
    _uiState.update {
      it.copy(
        isSavesOpen = true,
        isManualOpen = false,
        isSettingsOpen = false,
        isBugTesterOpen = false,
        isUpdateLogOpen = false,
        saveSlots = saveStorage.listSlots(),
      )
    }
  }

  fun closeSaves() {
    _uiState.update { it.copy(isSavesOpen = false) }
  }

  fun openSettings() {
    _uiState.update {
      it.copy(
        isSettingsOpen = true,
        isManualOpen = false,
        isSavesOpen = false,
        isBugTesterOpen = false,
        isUpdateLogOpen = false,
        isConnectionsOpen = false,
      )
    }
  }

  fun closeSettings() {
    _uiState.update { it.copy(isSettingsOpen = false) }
  }

  fun openAdvertisement() {
    _uiState.update {
      it.copy(
        isAdvertisementOpen = true,
        isSettingsOpen = false,
        isManualOpen = false,
        isSavesOpen = false,
        isBugTesterOpen = false,
        isUpdateLogOpen = false,
        isConnectionsOpen = false,
      )
    }
  }

  fun closeAdvertisement() {
    _uiState.update { it.copy(isAdvertisementOpen = false) }
  }

  fun setCategoryUiStyle(style: CategoryUiStyle) {
    prefs.edit().putString("category_ui_style", style.name).apply()
    _uiState.update { it.copy(categoryUiStyle = style) }
  }

  fun setControlMode(mode: VehicleControlMode) {
    prefs.edit()
      .putString("control_mode", mode.name)
      .putBoolean("easy_mode_enabled", mode == VehicleControlMode.EASY)
      .apply()
    _uiState.update { state ->
      val nextCat =
        if (mode.hideLogicsUi && state.activeCategory == ComponentCategory.UI) ComponentCategory.DISPLAYS
        else state.activeCategory
      val nextBuildType =
        if (mode.hideLogicsUi && state.selectedBuildType.category == ComponentCategory.UI) ComponentType.SCREEN
        else state.selectedBuildType
      state.copy(
        controlMode = mode,
        activeCategory = nextCat,
        selectedBuildType = nextBuildType,
        isPlacingKeybinds = if (!mode.keybindsEnabled) false else state.isPlacingKeybinds,
        selectedKeybindGroupKey = if (!mode.keybindsEnabled) null else state.selectedKeybindGroupKey,
        activeKeybindGroupKeys = if (!mode.keybindsEnabled) emptySet() else state.activeKeybindGroupKeys,
      )
    }
  }

  fun setEasyModeEnabled(enabled: Boolean) {
    setControlMode(if (enabled) VehicleControlMode.EASY else VehicleControlMode.STANDARD)
  }

  fun openKeybindPlacement() {
    _uiState.update { state ->
      if (!state.keybindsEnabled) return@update state
      state.copy(
        appMode = AppMode.GROUNDS,
        isPlacingKeybinds = true,
        placingUiComponentId = null,
        selectedKeybindGroupKey = null,
        activeKeybindGroupKeys = emptySet(),
        isGroundsLayerPickerOpen = false,
        isConnectionsOpen = false,
        isSettingsOpen = false,
        isSavesOpen = false,
        isManualOpen = false,
        isUpdateLogOpen = false,
        isBugTesterOpen = false,
      )
    }
  }

  fun finishKeybindPlacement() {
    _uiState.update {
      it.copy(
        isPlacingKeybinds = false,
        selectedKeybindGroupKey = null,
      )
    }
  }

  fun selectKeybindGroup(groupKey: String?) {
    _uiState.update { it.copy(selectedKeybindGroupKey = groupKey) }
  }

  fun updateKeybindPlacement(
    groupKey: String,
    defaultPlacement: KeybindPlacement,
    normX: Float? = null,
    normY: Float? = null,
    widthDp: Float? = null,
    heightDp: Float? = null,
  ) {
    _uiState.update { state ->
      val existing = state.keybindLayouts[groupKey] ?: defaultPlacement
      val next =
        existing.copy(
          groupKey = groupKey,
          normX = (normX ?: existing.normX).coerceIn(0.04f, 0.96f),
          normY = (normY ?: existing.normY).coerceIn(0.06f, 0.94f),
          widthDp = (widthDp ?: existing.widthDp).coerceIn(48f, 240f),
          heightDp = (heightDp ?: existing.heightDp).coerceIn(48f, 200f),
        )
      state.copy(keybindLayouts = state.keybindLayouts + (groupKey to next))
    }
  }

  fun setKeybindPressed(groupKey: String, pressed: Boolean) {
    _uiState.update { state ->
      // V2.9: Support Toggle mode on Clutch, Electrical Motor, Pneumatic Piston, and Valve
      val isToggleGroup =
        state.vehicleParts.any { part ->
          when (part.type) {
            VehiclePartType.ELECTRICAL_MOTOR ->
              part.motorToggle && makeKeybindGroupKey(part.type, part.motorKeybind) == groupKey
            VehiclePartType.CLUTCH ->
              part.clutchToggle && makeKeybindGroupKey(part.type, part.clutchKeybind) == groupKey
            VehiclePartType.PNEUMATIC_PISTON ->
              part.pistonToggle && makeKeybindGroupKey(part.type, part.pistonKeybind) == groupKey
            VehiclePartType.VALVE ->
              part.valveToggle && makeKeybindGroupKey(part.type, part.valveKeybind) == groupKey
            else -> false
          }
        }
      val nextKeys =
        if (isToggleGroup) {
          if (!pressed) state.activeKeybindGroupKeys
          else if (groupKey in state.activeKeybindGroupKeys) state.activeKeybindGroupKeys - groupKey
          else state.activeKeybindGroupKeys + groupKey
        } else {
          if (pressed) state.activeKeybindGroupKeys + groupKey
          else state.activeKeybindGroupKeys - groupKey
        }
      if (nextKeys == state.activeKeybindGroupKeys) state
      else state.copy(activeKeybindGroupKeys = nextKeys)
    }
  }

  fun openBugTester() {
    val state = _uiState.value
    _uiState.update {
      it.copy(
        isBugTesterOpen = true,
        isManualOpen = false,
        isSavesOpen = false,
        isSettingsOpen = false,
        isUpdateLogOpen = false,
        hasUnreadBugReport = false,
      )
    }
    if (!state.isBugTesterRunning && state.bugTestReport == null) {
      runBugTester()
    }
  }

  fun runBugTester() {
    bugTesterJob?.cancel()
    val snapshot = _uiState.value
    _uiState.update {
      it.copy(
        isBugTesterOpen = true,
        isSettingsOpen = false,
        isBugTesterRunning = true,
        hasUnreadBugReport = false,
        bugTestProgress =
          BugTestProgress(
            completedTests = 0,
            totalTests = CircuitBugTesterBot.expectedTotalSuites(snapshot.components.isNotEmpty()),
            currentCategory = DebuggerCategory.BACKEND,
            currentPhase = "Starting V2.1 Debugger",
            currentTarget =
              "Auditing backend & ${CircuitBugTesterBot.totalConnectionCombinations()} wiring combos...",
            currentTaskDetail =
              "Deep scan: 10 base + ${ComponentType.entries.size}x4 cross combos/part",
            ticksSimulated = 0,
            passedSoFar = 0,
            failedSoFar = 0,
            combosTestedSoFar = 0,
            totalConnectionCombos = CircuitBugTesterBot.totalConnectionCombinations(),
          ),
      )
    }
    bugTesterJob =
      viewModelScope.launch(Dispatchers.Default) {
        try {
          val report =
            CircuitBugTesterBot.runFullPlaytest(
              boardComponents = snapshot.components,
              boardWires = snapshot.wires,
              savesDir = savesDir,
              stepDelayMs = 24L,
            ) { progress ->
              _uiState.update { it.copy(bugTestProgress = progress) }
            }
          _uiState.update { state ->
            val finishedInBackground = !state.isBugTesterOpen
            state.copy(
              isBugTesterRunning = false,
              bugTestReport = report,
              bugTestProgress = null,
              hasUnreadBugReport = finishedInBackground,
              statusHint =
                if (finishedInBackground) {
                  if (report.allPassed) {
                    "Background Debugger finished: ALL ${report.entries.size} suites passed"
                  } else {
                    "Background Debugger finished: ${report.failedCount} issue(s) found"
                  }
                } else {
                  state.statusHint
                },
              statusHintIsError = if (finishedInBackground) !report.allPassed else state.statusHintIsError,
            )
          }
        } catch (_: CancellationException) {
          _uiState.update {
            it.copy(
              isBugTesterRunning = false,
              bugTestProgress = null,
            )
          }
        }
      }
  }

  fun minimizeBugTester() {
    _uiState.update { state ->
      state.copy(
        isBugTesterOpen = false,
        statusHint =
          if (state.isBugTesterRunning) {
            "Debugger playtesting in background..."
          } else {
            state.statusHint
          },
        statusHintIsError = false,
      )
    }
  }

  fun dismissUnreadBugReport() {
    _uiState.update { it.copy(hasUnreadBugReport = false) }
  }

  fun cancelBugTester() {
    bugTesterJob?.cancel()
    bugTesterJob = null
    _uiState.update {
      it.copy(
        isBugTesterRunning = false,
        bugTestProgress = null,
        hasUnreadBugReport = false,
        isBugTesterOpen = it.isBugTesterOpen && it.bugTestReport != null,
      )
    }
  }

  fun closeBugTester() {
    if (_uiState.value.isBugTesterRunning) {
      minimizeBugTester()
    } else {
      _uiState.update {
        it.copy(
          isBugTesterOpen = false,
          hasUnreadBugReport = false,
        )
      }
    }
  }

  fun showStatusHint(message: String, isError: Boolean = false) {
    _uiState.update { it.copy(statusHint = message, statusHintIsError = isError) }
  }

  fun currentWorkspaceSnapshot(): SavedCircuitSnapshot {
    val state = _uiState.value
    return SavedCircuitSnapshot(
      appVersion = CircuitSaveCodec.CURRENT_APP_VERSION,
      savedAtMs = System.currentTimeMillis(),
      cameraOffsetX = state.cameraOffset.x,
      cameraOffsetY = state.cameraOffset.y,
      zoom = state.zoom,
      components = state.components,
      wires = state.wires,
      vehicleParts = state.vehicleParts,
      vehicleConnections = state.vehicleConnections,
      vehicleWelds = state.vehicleWelds,
      vehiclePulleys = state.vehiclePulleys,
      vehiclePipes = state.vehiclePipes,
      controlMode = state.controlMode,
      vehicleCameraOffsetX = state.vehicleCameraOffset.x,
      vehicleCameraOffsetY = state.vehicleCameraOffset.y,
      vehicleZoom = state.vehicleZoom,
      keybindLayouts = state.keybindLayouts,
    )
  }

  fun autoSaveWorkspace() {
    saveStorage.saveAutoSave(currentWorkspaceSnapshot())
  }

  fun saveToSlot(slotIndex: Int) {
    val snapshot = currentWorkspaceSnapshot()
    saveStorage
      .saveToSlot(slotIndex, snapshot)
      .onSuccess {
        _uiState.update {
          it.copy(
            saveSlots = saveStorage.listSlots(),
            statusHint = "Saved to Slot $slotIndex",
            statusHintIsError = false,
          )
        }
      }
      .onFailure { err ->
        _uiState.update {
          it.copy(
            statusHint = err.message ?: "Failed to save Slot $slotIndex",
            statusHintIsError = true,
          )
        }
      }
  }

  fun loadFromSlot(slotIndex: Int) {
    saveStorage
      .loadFromSlot(slotIndex)
      .onSuccess { snapshot -> applyLoadedSnapshot(snapshot, "Loaded Slot $slotIndex") }
      .onFailure { err ->
        _uiState.update {
          it.copy(
            statusHint = err.message ?: "Failed to load Slot $slotIndex",
            statusHintIsError = true,
          )
        }
      }
  }

  fun deleteSaveSlot(slotIndex: Int) {
    saveStorage
      .deleteSlot(slotIndex)
      .onSuccess {
        _uiState.update {
          it.copy(
            saveSlots = saveStorage.listSlots(),
            statusHint = "Cleared Slot $slotIndex",
            statusHintIsError = false,
          )
        }
      }
  }

  fun getSlotExportJson(slotIndex: Int): Result<String> = saveStorage.encodeSlotForDownload(slotIndex)

  fun buildCurrentExportJson(slotName: String = "Circuit"): String =
    CircuitSaveCodec.encode(currentWorkspaceSnapshot(), slotName = slotName)

  fun importCircuitJson(rawJson: String): Boolean {
    val decoded = CircuitSaveCodec.decode(rawJson)
    return decoded.fold(
      onSuccess = { snapshot ->
        applyLoadedSnapshot(snapshot, "Imported circuit (${snapshot.components.size} parts)")
        true
      },
      onFailure = { err ->
        _uiState.update {
          it.copy(
            statusHint = "Import failed: ${err.message ?: "Invalid file"}",
            statusHintIsError = true,
          )
        }
        false
      },
    )
  }

  private fun applyLoadedSnapshot(
    snapshot: SavedCircuitSnapshot,
    hint: String,
    closeSaves: Boolean = true,
  ) {
    _uiState.update { state ->
      val (taggedComps, taggedParts) = assignMissingTags(snapshot.components, snapshot.vehicleParts)
      val synced =
        syncVehicleConnectionNodeTypes(
          components = taggedComps,
          vehicleParts = taggedParts,
          vehicleConnections = snapshot.vehicleConnections,
        )
      val withTelemetry =
        applyVehicleTelemetryInputs(
          components = synced,
          vehicleConnections = snapshot.vehicleConnections,
          groundsState = state.groundsState,
          vehicleParts = taggedParts,
        )
      val stepped =
        CircuitSimulator.step(withTelemetry, snapshot.wires, System.currentTimeMillis())
      val resolvedControlMode =
        if (snapshot.appVersion == CircuitSaveCodec.CURRENT_APP_VERSION ||
          snapshot.controlMode != VehicleControlMode.STANDARD
        ) {
          snapshot.controlMode
        } else {
          state.controlMode
        }
      state.copy(
        components = stepped,
        wires = snapshot.wires,
        vehicleParts = taggedParts,
        vehicleConnections = snapshot.vehicleConnections,
        vehicleWelds = snapshot.vehicleWelds,
        vehiclePulleys = snapshot.vehiclePulleys,
        vehiclePipes = snapshot.vehiclePipes,
        controlMode = resolvedControlMode,
        pendingWeldPartId = null,
        pendingConnectPartId = null,
        pendingPipePartId = null,
        selectedVehiclePartId = null,
        cameraOffset = Offset(snapshot.cameraOffsetX, snapshot.cameraOffsetY),
        zoom = snapshot.zoom.coerceIn(0.45f, 2.2f),
        vehicleCameraOffset = Offset(snapshot.vehicleCameraOffsetX, snapshot.vehicleCameraOffsetY),
        vehicleZoom = snapshot.vehicleZoom.coerceIn(0.45f, 2.2f),
        keybindLayouts = snapshot.keybindLayouts,
        activeKeybindGroupKeys = emptySet(),
        pendingPlacement = null,
        selectedComponentId = null,
        selectedWireOrigin = null,
        isSavesOpen = if (closeSaves) false else state.isSavesOpen,
        statusHint = hint.ifBlank { null },
        statusHintIsError = false,
      )
    }
  }

  fun selectTool(tool: ToolMode) {
    var shouldPersistSeenTips = false
    _uiState.update { state ->
      val nextTool = if (state.activeTool == tool) ToolMode.INTERACT else tool
      val showFirstTips = nextTool == ToolMode.OVERVIEW && !state.hasSeenOverviewTips
      if (showFirstTips) {
        shouldPersistSeenTips = true
      }
      state.copy(
        activeTool = nextTool,
        pendingPlacement = if (nextTool == ToolMode.BUILD) state.pendingPlacement else null,
        selectedWireOrigin = if (nextTool == ToolMode.WIRING) state.selectedWireOrigin else null,
        overviewInspectTarget =
          if (nextTool == ToolMode.OVERVIEW) state.overviewInspectTarget else null,
        overviewTipStep =
          when {
            showFirstTips -> 0
            nextTool == ToolMode.OVERVIEW -> state.overviewTipStep
            else -> null
          },
        hasSeenOverviewTips = state.hasSeenOverviewTips || showFirstTips,
        statusHint = null,
        statusHintIsError = false,
      )
    }
    if (shouldPersistSeenTips) {
      prefs.edit().putBoolean("has_seen_overview_tips", true).apply()
    }
  }

  fun advanceOverviewTip() {
    _uiState.update { state ->
      val step = state.overviewTipStep ?: return@update state
      state.copy(overviewTipStep = if (step < 3) step + 1 else null)
    }
  }

  fun prevOverviewTip() {
    _uiState.update { state ->
      val step = state.overviewTipStep ?: return@update state
      state.copy(overviewTipStep = (step - 1).coerceAtLeast(0))
    }
  }

  fun skipOverviewTips() {
    _uiState.update { it.copy(overviewTipStep = null) }
  }

  fun replayOverviewTips() {
    _uiState.update { it.copy(overviewTipStep = 0, overviewInspectTarget = null) }
  }

  fun openOverviewInspector(componentId: String) {
    _uiState.update { state ->
      val comp = state.components.find { it.id == componentId } ?: return@update state
      val target =
        when (comp.type) {
          ComponentType.SCREEN,
          ComponentType.SCREEN_8X8,
          ComponentType.LAMP -> OverviewInspectTarget.Display(comp.id)
          ComponentType.VECTOR2_DIST_DIAGONAL,
          ComponentType.VECTOR2_DIST_STRAIGHT -> OverviewInspectTarget.DistancePlane(comp.id)
          else -> null
        }
      state.copy(
        selectedComponentId = comp.id,
        overviewInspectTarget = target ?: state.overviewInspectTarget,
      )
    }
  }

  fun dismissOverviewInspector() {
    _uiState.update { it.copy(overviewInspectTarget = null) }
  }

  fun selectCategory(category: ComponentCategory) {
    _uiState.update { state ->
      val defaultType = ComponentType.entries.firstOrNull { it.category == category }
      state.copy(
        activeCategory = category,
        selectedBuildType =
          if (state.selectedBuildType.category == category) {
            state.selectedBuildType
          } else {
            defaultType ?: state.selectedBuildType
          },
        pendingPlacement = null,
      )
    }
  }

  fun selectBuildComponent(type: ComponentType) {
    _uiState.update { state ->
      state.copy(
        selectedBuildType = type,
        pendingPlacement =
          state.pendingPlacement?.let { pending ->
            val valid = isSpotAvailable(state.components, pending.gridX, pending.gridY, type.gridSpan)
            pending.copy(type = type, isValidSpot = valid)
          },
      )
    }
  }

  fun panBy(delta: Offset) {
    _uiState.update { state ->
      state.copy(cameraOffset = state.cameraOffset + delta)
    }
  }

  fun zoomBy(factor: Float, focusScreen: Offset) {
    _uiState.update { state ->
      val oldZoom = state.zoom
      val newZoom = (oldZoom * factor).coerceIn(0.45f, 2.2f)
      val scaleRatio = newZoom / oldZoom
      val newOffset = focusScreen - (focusScreen - state.cameraOffset) * scaleRatio
      state.copy(zoom = newZoom, cameraOffset = newOffset)
    }
  }

  fun onGridTap(
    gridX: Int,
    gridY: Int,
    worldX: Float = gridX + 0.5f,
    worldY: Float = gridY + 0.5f,
  ) {
    val state = _uiState.value
    when (state.activeTool) {
      ToolMode.BUILD -> {
        val type = state.selectedBuildType
        val span = type.gridSpan
        val targetX = gridX - span / 2
        val targetY = gridY - span / 2
        val valid = isSpotAvailable(state.components, targetX, targetY, span)
        _uiState.update {
          it.copy(
            pendingPlacement =
              PendingBuildPlacement(
                type = type,
                gridX = targetX,
                gridY = targetY,
                rotationSteps = it.pendingPlacement?.rotationSteps ?: 0,
                isValidSpot = valid,
              ),
            statusHint = if (valid) null else "Space occupied",
            statusHintIsError = !valid,
          )
        }
      }
      ToolMode.WIRING -> {
        if (state.selectedWireOrigin != null) {
          _uiState.update {
            it.copy(selectedWireOrigin = null, statusHint = null, statusHintIsError = false)
          }
        }
      }
      ToolMode.CONFIGURE -> {
        val hit = findComponentAt(state.components, gridX, gridY)
        _uiState.update {
          it.copy(
            selectedComponentId = hit?.id,
            statusHint = null,
            statusHintIsError = false,
          )
        }
      }
      ToolMode.OVERVIEW -> {
        val hit = findComponentAt(state.components, gridX, gridY)
        val inspectTarget =
          when (hit?.type) {
            ComponentType.SCREEN,
            ComponentType.SCREEN_8X8,
            ComponentType.LAMP -> OverviewInspectTarget.Display(hit.id)
            ComponentType.VECTOR2_DIST_DIAGONAL,
            ComponentType.VECTOR2_DIST_STRAIGHT -> OverviewInspectTarget.DistancePlane(hit.id)
            else -> null
          }
        _uiState.update {
          it.copy(
            selectedComponentId = hit?.id,
            overviewInspectTarget = inspectTarget,
            statusHint = null,
            statusHintIsError = false,
          )
        }
      }
      ToolMode.INTERACT -> {
        val now = System.currentTimeMillis()
        val hit = findComponentAt(state.components, gridX, gridY)
        val roundedX = roundMax3Decimals(worldX.toDouble())
        val roundedY = roundMax3Decimals(worldY.toDouble())
        _uiState.update { current ->
          val hasTouchUpdate =
            current.components.any { comp ->
              comp.type == ComponentType.TOUCHSCREEN ||
                (comp.type == ComponentType.TOUCHSCREEN_COMPONENT && hit?.id == comp.id)
            }
          val withTouch =
            if (hasTouchUpdate) {
              current.components.map { comp ->
                val shouldUpdate =
                  comp.type == ComponentType.TOUCHSCREEN ||
                    (comp.type == ComponentType.TOUCHSCREEN_COMPONENT && hit?.id == comp.id)
                if (shouldUpdate) {
                  comp.copy(
                    runtime =
                      comp.runtime.copy(
                        touchX = roundedX,
                        touchY = roundedY,
                      ),
                  )
                } else {
                  comp
                }
              }
            } else {
              current.components
            }
          val stepped =
            if (hasTouchUpdate) {
              CircuitSimulator.step(withTouch, current.wires, now)
            } else {
              withTouch
            }
          current.copy(
            components = stepped,
            selectedComponentId = hit?.id,
          )
        }
        if (hit != null && hit.type == ComponentType.BUTTON) {
          triggerButton(hit.id)
        } else if (hit != null && hit.type == ComponentType.DUAL_BUTTON) {
          val localX = ((worldX - hit.gridX) / hit.span.toFloat()).coerceIn(0f, 1f)
          val localY = ((worldY - hit.gridY) / hit.span.toFloat()).coerceIn(0f, 1f)
          val invRot = (4 - (hit.rotationSteps % 4)) % 4
          val (_, origY) = rotateNormCoords(localX, localY, invRot)
          triggerDualButton(hit.id, isButtonA = origY < 0.5f)
        }
      }
    }
  }

  fun confirmPendingPlacement() {
    _uiState.update { state ->
      val pending = state.pendingPlacement ?: return@update state
      if (!isSpotAvailable(state.components, pending.gridX, pending.gridY, pending.type.gridSpan)) {
        return@update state.copy(
          statusHint = "Cannot place on occupied cells",
          statusHintIsError = true,
        )
      }
      val usedTags =
        buildSet {
          state.components.forEach { if (it.connectionTag.isNotBlank()) add(it.connectionTag) }
          state.vehicleParts.forEach { if (it.tag.isNotBlank()) add(it.tag) }
        }
      val tag =
        if (pending.type == ComponentType.SOURCE_INPUT || pending.type == ComponentType.SOURCE_OUTPUT) {
          generateUniqueConnectionTag(usedTags)
        } else {
          ""
        }
      val placed =
        CircuitComponent(
          type = pending.type,
          gridX = pending.gridX,
          gridY = pending.gridY,
          rotationSteps = pending.rotationSteps,
          connectionTag = tag,
        )
      val nextComponents = CircuitSimulator.step(state.components + placed, state.wires, System.currentTimeMillis())
      state.copy(
        components = nextComponents,
        pendingPlacement = null,
        selectedComponentId = placed.id,
        statusHint = null,
        statusHintIsError = false,
      )
    }
  }

  fun cancelPendingPlacement() {
    _uiState.update {
      it.copy(pendingPlacement = null, statusHint = null, statusHintIsError = false)
    }
  }

  fun rotatePendingPlacement() {
    _uiState.update { state ->
      val pending = state.pendingPlacement ?: return@update state
      state.copy(
        pendingPlacement = pending.copy(rotationSteps = (pending.rotationSteps + 1) % 4),
      )
    }
  }

  fun rotateSelectedComponent() {
    val id = _uiState.value.selectedComponentId ?: return
    rotateComponent(id)
  }

  fun rotateComponent(componentId: String) {
    _uiState.update { state ->
      val updated =
        state.components.map { comp ->
          if (comp.id == componentId) comp.copy(rotationSteps = (comp.rotationSteps + 1) % 4) else comp
        }
      state.copy(components = updated)
    }
  }

  fun deleteSelectedComponent() {
    val id = _uiState.value.selectedComponentId ?: return
    deleteComponent(id)
  }

  fun deleteComponent(componentId: String) {
    _uiState.update { state ->
      val remainingComponents = state.components.filterNot { it.id == componentId }
      val remainingWires =
        state.wires.filterNot { it.fromComponentId == componentId || it.toComponentId == componentId }
      val remainingVehicleConns =
        state.vehicleConnections.filterNot {
          it.fromComponentId == componentId || it.toComponentId == componentId
        }
      val synced =
        syncVehicleConnectionNodeTypes(
          components = remainingComponents,
          vehicleParts = state.vehicleParts,
          vehicleConnections = remainingVehicleConns,
        )
      val stepped =
        CircuitSimulator.step(synced, remainingWires, System.currentTimeMillis())
      val inspectId =
        when (val target = state.overviewInspectTarget) {
          is OverviewInspectTarget.Display -> target.componentId
          is OverviewInspectTarget.DistancePlane -> target.componentId
          null -> null
        }
      state.copy(
        components = stepped,
        wires = remainingWires,
        vehicleConnections = remainingVehicleConns,
        selectedComponentId = if (state.selectedComponentId == componentId) null else state.selectedComponentId,
        overviewInspectTarget = if (inspectId == componentId) null else state.overviewInspectTarget,
      )
    }
  }

  fun clearWiresForSelected() {
    _uiState.update { state ->
      val id = state.selectedComponentId ?: return@update state
      val remainingWires =
        state.wires.filterNot { it.fromComponentId == id || it.toComponentId == id }
      val stepped =
        CircuitSimulator.step(state.components, remainingWires, System.currentTimeMillis())
      state.copy(components = stepped, wires = remainingWires)
    }
  }

  fun triggerButton(componentId: String) {
    val now = System.currentTimeMillis()
    _uiState.update { state ->
      val updated =
        state.components.map { comp ->
          if (comp.id != componentId || comp.type != ComponentType.BUTTON) {
            comp
          } else if (comp.config.buttonToggleable) {
            val toggled = !comp.runtime.buttonActive
            comp.copy(
              runtime = comp.runtime.copy(buttonActive = toggled, buttonPulseUntilMs = 0L),
            )
          } else {
            comp.copy(
              runtime =
                comp.runtime.copy(
                  buttonActive = true,
                  buttonPulseUntilMs = now + 400L,
                ),
            )
          }
        }
      val stepped = CircuitSimulator.step(updated, state.wires, now)
      state.copy(components = stepped)
    }
  }

  fun triggerDualButton(componentId: String, isButtonA: Boolean) {
    val now = System.currentTimeMillis()
    _uiState.update { state ->
      val updated =
        state.components.map { comp ->
          if (comp.id != componentId || comp.type != ComponentType.DUAL_BUTTON) {
            comp
          } else if (isButtonA) {
            if (comp.config.dualButtonAToggleable) {
              comp.copy(
                runtime =
                  comp.runtime.copy(
                    dualActiveA = !comp.runtime.dualActiveA,
                    dualPulseUntilAMs = 0L,
                  ),
              )
            } else {
              comp.copy(
                runtime =
                  comp.runtime.copy(
                    dualActiveA = true,
                    dualPulseUntilAMs = now + 400L,
                  ),
              )
            }
          } else {
            if (comp.config.dualButtonBToggleable) {
              comp.copy(
                runtime =
                  comp.runtime.copy(
                    dualActiveB = !comp.runtime.dualActiveB,
                    dualPulseUntilBMs = 0L,
                  ),
              )
            } else {
              comp.copy(
                runtime =
                  comp.runtime.copy(
                    dualActiveB = true,
                    dualPulseUntilBMs = now + 400L,
                  ),
              )
            }
          }
        }
      val stepped = CircuitSimulator.step(updated, state.wires, now)
      state.copy(components = stepped)
    }
  }

  fun onNodeTapped(node: NodeRef) {
    val state = _uiState.value
    val tappedComp = state.components.find { it.id == node.componentId }
    val tappedPort = tappedComp?.effectivePorts()?.find { it.id == node.portId }
    if (tappedPort?.vehicleConnectionOnly == true) {
      _uiState.update {
        it.copy(
          selectedWireOrigin = null,
          statusHint = "Vehicle node only — tap part in Build to connect",
          statusHintIsError = true,
        )
      }
      return
    }
    val origin = state.selectedWireOrigin
    if (origin == null) {
      _uiState.update {
        it.copy(
          selectedWireOrigin = node,
          statusHint = "Tap target node to connect",
          statusHintIsError = false,
        )
      }
      return
    }
    if (origin == node) {
      // If tapping an already-selected input node that has a wire, disconnect it; otherwise cancel
      val existingWire = state.wires.find { it.toComponentId == node.componentId && it.toPortId == node.portId }
      if (existingWire != null) {
        removeWire(existingWire.id)
      }
      _uiState.update { it.copy(selectedWireOrigin = null, statusHint = null, statusHintIsError = false) }
      return
    }
    connectNodes(origin, node)
  }

  fun connectNodes(first: NodeRef, second: NodeRef) {
    _uiState.update { state ->
      val compA = state.components.find { it.id == first.componentId } ?: return@update state
      val portA = compA.effectivePorts().find { it.id == first.portId } ?: return@update state
      val compB = state.components.find { it.id == second.componentId } ?: return@update state
      val portB = compB.effectivePorts().find { it.id == second.portId } ?: return@update state

      when (val result = CircuitSimulator.validateWire(compA, portA, compB, portB)) {
        is WireValidationResult.Invalid -> {
          state.copy(
            selectedWireOrigin = null,
            statusHint = result.reason,
            statusHintIsError = true,
          )
        }
        is WireValidationResult.Valid -> {
          // If the exact same wire already exists, toggle/remove it; otherwise replace any existing wire on the input port
          val duplicate =
            state.wires.find {
              it.fromComponentId == result.outputComponentId &&
                it.fromPortId == result.outputPortId &&
                it.toComponentId == result.inputComponentId &&
                it.toPortId == result.inputPortId
            }
          val nextWires =
            if (duplicate != null) {
              state.wires.filterNot { it.id == duplicate.id }
            } else {
              state.wires.filterNot {
                it.toComponentId == result.inputComponentId && it.toPortId == result.inputPortId
              } +
                Wire(
                  fromComponentId = result.outputComponentId,
                  fromPortId = result.outputPortId,
                  toComponentId = result.inputComponentId,
                  toPortId = result.inputPortId,
                )
            }
          val stepped = CircuitSimulator.step(state.components, nextWires, System.currentTimeMillis())
          state.copy(
            components = stepped,
            wires = nextWires,
            selectedWireOrigin = null,
            statusHint = if (duplicate != null) "Wire disconnected" else null,
            statusHintIsError = false,
          )
        }
      }
    }
  }

  fun removeWire(wireId: String) {
    _uiState.update { state ->
      val nextWires = state.wires.filterNot { it.id == wireId }
      val stepped = CircuitSimulator.step(state.components, nextWires, System.currentTimeMillis())
      state.copy(components = stepped, wires = nextWires)
    }
  }

  fun disconnectNodeIfInput(node: NodeRef) {
    _uiState.update { state ->
      val nextWires =
        state.wires.filterNot {
          it.toComponentId == node.componentId && it.toPortId == node.portId
        }
      if (nextWires.size == state.wires.size) return@update state
      val stepped = CircuitSimulator.step(state.components, nextWires, System.currentTimeMillis())
      state.copy(components = stepped, wires = nextWires, statusHint = "Wire removed", statusHintIsError = false)
    }
  }

  fun updateCounterStep(componentId: String, stepAmount: Double) {
    updateComponentConfig(componentId) { it.copy(counterStep = roundMax3Decimals(stepAmount)) }
  }

  fun updateCounterDefault(componentId: String, defaultValue: Double) {
    updateComponentConfig(componentId) { it.copy(counterDefault = roundMax3Decimals(defaultValue)) }
  }

  fun resetCounterValue(componentId: String) {
    _uiState.update { state ->
      val updated =
        state.components.map { comp ->
          if (comp.id == componentId && comp.type == ComponentType.COUNTER) {
            comp.copy(runtime = comp.runtime.copy(counterValue = comp.config.counterDefault))
          } else {
            comp
          }
        }
      val stepped = CircuitSimulator.step(updated, state.wires, System.currentTimeMillis())
      state.copy(components = stepped)
    }
  }

  fun resetMemoryValue(componentId: String) {
    _uiState.update { state ->
      val updated =
        state.components.map { comp ->
          if (comp.id == componentId && comp.type == ComponentType.MEMORY_1BIT) {
            comp.copy(
              runtime =
                comp.runtime.copy(
                  savedMemoryValue = comp.config.memoryDefaultSignal(),
                  releasedMemoryValue = SignalValue.Unconnected,
                ),
            )
          } else {
            comp
          }
        }
      val stepped = CircuitSimulator.step(updated, state.wires, System.currentTimeMillis())
      state.copy(components = stepped)
    }
  }

  fun updateMemoryStoredValue(componentId: String, value: SignalValue) {
    _uiState.update { state ->
      val updated =
        state.components.map { comp ->
          if (comp.id == componentId && comp.type == ComponentType.MEMORY_1BIT) {
            comp.copy(
              runtime = comp.runtime.copy(savedMemoryValue = value),
            )
          } else {
            comp
          }
        }
      val stepped = CircuitSimulator.step(updated, state.wires, System.currentTimeMillis())
      state.copy(components = stepped)
    }
  }

  fun updateMemoryDefaultConfig(
    componentId: String,
    mode: ConstantMode? = null,
    numberVal: Double? = null,
    stringVal: String? = null,
    boolVal: Boolean? = null,
    vecXVal: Double? = null,
    vecYVal: Double? = null,
    hexVal: String? = null,
    rgbVal: Triple<Int, Int, Int>? = null,
  ) {
    updateComponentConfig(componentId) { current ->
      current.copy(
        memoryDefaultMode = mode ?: current.memoryDefaultMode,
        memoryDefaultNumber =
          if (numberVal != null) roundMax3Decimals(numberVal) else current.memoryDefaultNumber,
        memoryDefaultString = stringVal ?: current.memoryDefaultString,
        memoryDefaultBool = boolVal ?: current.memoryDefaultBool,
        memoryDefaultVecX =
          if (vecXVal != null) roundMax3Decimals(vecXVal) else current.memoryDefaultVecX,
        memoryDefaultVecY =
          if (vecYVal != null) roundMax3Decimals(vecYVal) else current.memoryDefaultVecY,
        memoryDefaultHexColor =
          if (hexVal != null) normalizeHexColor(hexVal, current.memoryDefaultHexColor)
          else current.memoryDefaultHexColor,
        memoryDefaultRgbR = rgbVal?.first?.coerceIn(0, 255) ?: current.memoryDefaultRgbR,
        memoryDefaultRgbG = rgbVal?.second?.coerceIn(0, 255) ?: current.memoryDefaultRgbG,
        memoryDefaultRgbB = rgbVal?.third?.coerceIn(0, 255) ?: current.memoryDefaultRgbB,
      )
    }
  }

  fun updateMemory8Address(componentId: String, address: Int) {
    updateComponentConfig(componentId) { it.copy(memory8Address = address.coerceIn(1, 8)) }
  }

  fun updateMemory8SlotValue(componentId: String, address: Int, value: SignalValue) {
    val slot = address.coerceIn(1, 8)
    _uiState.update { state ->
      val updated =
        state.components.map { comp ->
          if (comp.id == componentId && comp.type == ComponentType.MEMORY_8BIT) {
            val nextSlots =
              if (value == SignalValue.Unconnected) {
                comp.runtime.memory8Slots - slot
              } else {
                comp.runtime.memory8Slots + (slot to value)
              }
            comp.copy(runtime = comp.runtime.copy(memory8Slots = nextSlots))
          } else {
            comp
          }
        }
      val stepped = CircuitSimulator.step(updated, state.wires, System.currentTimeMillis())
      state.copy(components = stepped)
    }
  }

  fun clearMemory8Slot(componentId: String, address: Int) {
    updateMemory8SlotValue(componentId, address, SignalValue.Unconnected)
  }

  fun resetAllMemory8Slots(componentId: String) {
    _uiState.update { state ->
      val updated =
        state.components.map { comp ->
          if (comp.id == componentId && comp.type == ComponentType.MEMORY_8BIT) {
            comp.copy(runtime = comp.runtime.copy(memory8Slots = emptyMap()))
          } else {
            comp
          }
        }
      val stepped = CircuitSimulator.step(updated, state.wires, System.currentTimeMillis())
      state.copy(components = stepped)
    }
  }

  fun updateConstantConfig(
    componentId: String,
    mode: ConstantMode? = null,
    numberVal: Double? = null,
    stringVal: String? = null,
    boolVal: Boolean? = null,
    vecXVal: Double? = null,
    vecYVal: Double? = null,
    hexVal: String? = null,
    rgbVal: Triple<Int, Int, Int>? = null,
  ) {
    updateComponentConfig(componentId) { current ->
      current.copy(
        constantMode = mode ?: current.constantMode,
        constantNumber =
          if (numberVal != null) roundMax3Decimals(numberVal) else current.constantNumber,
        constantString = stringVal ?: current.constantString,
        constantBool = boolVal ?: current.constantBool,
        constantVecX =
          if (vecXVal != null) roundMax3Decimals(vecXVal) else current.constantVecX,
        constantVecY =
          if (vecYVal != null) roundMax3Decimals(vecYVal) else current.constantVecY,
        constantHexColor =
          if (hexVal != null) normalizeHexColor(hexVal, current.constantHexColor)
          else current.constantHexColor,
        constantRgbR = rgbVal?.first?.coerceIn(0, 255) ?: current.constantRgbR,
        constantRgbG = rgbVal?.second?.coerceIn(0, 255) ?: current.constantRgbG,
        constantRgbB = rgbVal?.third?.coerceIn(0, 255) ?: current.constantRgbB,
      )
    }
  }

  fun updateRgbSourceHex(componentId: String, hex: String) {
    updateComponentConfig(componentId) { current ->
      current.copy(rgbSourceHex = normalizeHexColor(hex, current.rgbSourceHex))
    }
  }

  fun updateHexEncoderRgb(componentId: String, r: Int, g: Int, b: Int) {
    updateComponentConfig(componentId) { current ->
      current.copy(
        hexEncoderR = r.coerceIn(0, 255),
        hexEncoderG = g.coerceIn(0, 255),
        hexEncoderB = b.coerceIn(0, 255),
      )
    }
  }

  fun updateHexParserAsNumeral(componentId: String, asNumeral: Boolean) {
    updateComponentConfig(componentId) { current ->
      current.copy(hexParserAsNumeral = asNumeral)
    }
  }

  fun updateLampDefaultHex(componentId: String, hex: String) {
    updateComponentConfig(componentId) { current ->
      current.copy(lampDefaultHex = normalizeHexColor(hex, current.lampDefaultHex))
    }
  }

  fun updateButtonToggleable(componentId: String, toggleable: Boolean) {
    _uiState.update { state ->
      val updated =
        state.components.map { comp ->
          if (comp.id == componentId && comp.type == ComponentType.BUTTON) {
            comp.copy(
              config = comp.config.copy(buttonToggleable = toggleable),
              runtime =
                if (!toggleable) {
                  comp.runtime.copy(buttonActive = false, buttonPulseUntilMs = 0L)
                } else {
                  comp.runtime
                },
            )
          } else {
            comp
          }
        }
      val stepped = CircuitSimulator.step(updated, state.wires, System.currentTimeMillis())
      state.copy(components = stepped)
    }
  }

  fun updateDualButtonToggleable(componentId: String, isButtonA: Boolean, toggleable: Boolean) {
    _uiState.update { state ->
      val updated =
        state.components.map { comp ->
          if (comp.id != componentId || comp.type != ComponentType.DUAL_BUTTON) {
            comp
          } else if (isButtonA) {
            comp.copy(
              config = comp.config.copy(dualButtonAToggleable = toggleable),
              runtime =
                if (!toggleable) {
                  comp.runtime.copy(dualActiveA = false, dualPulseUntilAMs = 0L)
                } else {
                  comp.runtime
                },
            )
          } else {
            comp.copy(
              config = comp.config.copy(dualButtonBToggleable = toggleable),
              runtime =
                if (!toggleable) {
                  comp.runtime.copy(dualActiveB = false, dualPulseUntilBMs = 0L)
                } else {
                  comp.runtime
                },
            )
          }
        }
      val stepped = CircuitSimulator.step(updated, state.wires, System.currentTimeMillis())
      state.copy(components = stepped)
    }
  }

  fun updateScreenCustomText(componentId: String, customText: String) {
    updateComponentConfig(componentId) { it.copy(customDisplayText = customText) }
  }

  fun update8x8Config(
    componentId: String,
    colorArgb: Long? = null,
    keepTrail: Boolean? = null,
    resolution: Int? = null,
    useVector2Input: Boolean? = null,
  ) {
    _uiState.update { state ->
      val updated =
        state.components.map { comp ->
          if (comp.id != componentId) {
            comp
          } else {
            val current = comp.config
            val validRes =
              if (resolution != null && resolution in setOf(8, 16, 32, 64)) {
                resolution
              } else {
                current.screen8x8Resolution
              }
            comp.copy(
              config =
                current.copy(
                  screen8x8ColorArgb = colorArgb ?: current.screen8x8ColorArgb,
                  screen8x8KeepTrail = keepTrail ?: current.screen8x8KeepTrail,
                  screen8x8Resolution = validRes,
                  screen8x8UseVector2Input = useVector2Input ?: current.screen8x8UseVector2Input,
                ),
            )
          }
        }
      val targetComp = updated.find { it.id == componentId }
      val validTargetPorts = targetComp?.effectivePorts()?.map { it.id }?.toSet()
      val nextWires =
        if (useVector2Input != null && validTargetPorts != null) {
          state.wires.filterNot { it.toComponentId == componentId && it.toPortId !in validTargetPorts }
        } else {
          state.wires
        }
      val stepped = CircuitSimulator.step(updated, nextWires, System.currentTimeMillis())
      state.copy(components = stepped, wires = nextWires)
    }
  }

  fun updateRoundDecimals(componentId: String, decimals: Int) {
    updateComponentConfig(componentId) { current ->
      current.copy(roundDecimals = decimals.coerceIn(0, 3))
    }
  }

  fun updateConstA(componentId: String, value: Double) {
    updateComponentConfig(componentId) { it.copy(constA = roundMax3Decimals(value)) }
  }

  fun updateConstB(componentId: String, value: Double) {
    updateComponentConfig(componentId) { it.copy(constB = roundMax3Decimals(value)) }
  }

  fun updateConstIn(componentId: String, value: Double) {
    updateComponentConfig(componentId) { it.copy(constIn = roundMax3Decimals(value)) }
  }

  fun updateConstVecBX(componentId: String, value: Double) {
    updateComponentConfig(componentId) { it.copy(constVecBX = roundMax3Decimals(value)) }
  }

  fun updateConstVecBY(componentId: String, value: Double) {
    updateComponentConfig(componentId) { it.copy(constVecBY = roundMax3Decimals(value)) }
  }

  fun updateConstStrA(componentId: String, value: String) {
    updateComponentConfig(componentId) { it.copy(constStrA = value) }
  }

  fun updateConstStrB(componentId: String, value: String) {
    updateComponentConfig(componentId) { it.copy(constStrB = value) }
  }

  fun updateConstStrIn(componentId: String, value: String) {
    updateComponentConfig(componentId) { it.copy(constStrIn = value) }
  }

  fun clear8x8Pixels(componentId: String) {
    _uiState.update { state ->
      val updated =
        state.components.map { comp ->
          if (comp.id == componentId && comp.type == ComponentType.SCREEN_8X8) {
            comp.copy(runtime = comp.runtime.copy(litPixels = emptySet()))
          } else {
            comp
          }
        }
      state.copy(components = updated)
    }
  }

  fun updateTouchscreenCoords(componentId: String, x: Double, y: Double) {
    val now = System.currentTimeMillis()
    val rx = roundMax3Decimals(x)
    val ry = roundMax3Decimals(y)
    _uiState.update { state ->
      val updated =
        state.components.map { comp ->
          if (
            comp.id == componentId &&
              (comp.type == ComponentType.TOUCHSCREEN ||
                comp.type == ComponentType.TOUCHSCREEN_COMPONENT)
          ) {
            comp.copy(runtime = comp.runtime.copy(touchX = rx, touchY = ry))
          } else {
            comp
          }
        }
      val stepped = CircuitSimulator.step(updated, state.wires, now)
      state.copy(components = stepped)
    }
  }

  private fun updateComponentConfig(
    componentId: String,
    transform: (ComponentConfig) -> ComponentConfig,
  ) {
    _uiState.update { state ->
      val updated =
        state.components.map { comp ->
          if (comp.id == componentId) comp.copy(config = transform(comp.config)) else comp
        }
      val stepped = CircuitSimulator.step(updated, state.wires, System.currentTimeMillis())
      state.copy(components = stepped)
    }
  }

  private fun findComponentAt(
    components: List<CircuitComponent>,
    gridX: Int,
    gridY: Int,
  ): CircuitComponent? {
    return components.lastOrNull { it.occupiesCell(gridX, gridY) }
  }

  private fun isSpotAvailable(
    components: List<CircuitComponent>,
    gridX: Int,
    gridY: Int,
    span: Int,
  ): Boolean {
    return components.none { it.overlaps(gridX, gridY, span) }
  }
}
