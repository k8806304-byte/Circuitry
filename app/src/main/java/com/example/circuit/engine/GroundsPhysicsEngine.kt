package com.example.circuit.engine

import com.example.circuit.engine.physics.BodyCluster
import com.example.circuit.engine.physics.BodyMassProperties
import com.example.circuit.engine.physics.GroundsTerrain
import com.example.circuit.engine.physics.RigidBodySolver
import com.example.circuit.engine.physics.VehicleHitboxes
import com.example.circuit.model.CircuitComponent
import com.example.circuit.model.GroundsLayer
import com.example.circuit.model.GroundsPhysicsState
import com.example.circuit.model.SeaRipple
import com.example.circuit.model.SignalValue
import com.example.circuit.model.VehicleConnection
import com.example.circuit.model.VehiclePart
import com.example.circuit.model.VehicleTelemetrySource
import com.example.circuit.model.VehicleWeld
import com.example.circuit.model.roundMax3Decimals
import kotlin.math.abs

/**
 * Clean façade over the modular Ingrounds physics engine:
 * - [GroundsTerrain]: infinite volumetric grass/dirt heightfield, Sea ocean waves/floor & chunk cache
 * - [VehicleHitboxes]: exact rotated polygons, upside-down wedge caps, mass properties & Two-Type Welding clustering
 * - [RigidBodySolver]: free-will impulse-based rigid-body solver with Momentum, Speed, Force, Trajectory, Heat, Buoyancy & Servo control
 */
object GroundsPhysicsEngine {
  const val BASEPLATE_HALF_WIDTH = GroundsTerrain.BASEPLATE_HALF_WIDTH
  const val GRASS_THICKNESS = GroundsTerrain.GRASS_THICKNESS
  const val SEA_SURFACE_Y = GroundsTerrain.SEA_SURFACE_Y
  const val SEA_FLOOR_Y = GroundsTerrain.SEA_FLOOR_Y

  fun isOnBaseplate(worldX: Float): Boolean = GroundsTerrain.isOnBaseplate(worldX)

  fun terrainHeightAt(worldX: Float): Float = GroundsTerrain.terrainHeightAt(worldX)

  fun terrainSlopeAngleAt(worldX: Float): Float = GroundsTerrain.terrainSlopeAngleAt(worldX)

  fun seaWaveHeightAt(
    worldX: Float,
    timeSec: Float,
    ripples: List<SeaRipple> = emptyList(),
  ): Float = GroundsTerrain.seaWaveHeightAt(worldX, timeSec, ripples)

  fun seaFloorHeightAt(worldX: Float): Float = GroundsTerrain.seaFloorHeightAt(worldX)

  fun getTerrainChunksInView(minWorldX: Float, maxWorldX: Float): List<GroundsTerrain.TerrainChunk> =
    GroundsTerrain.getChunksInView(minWorldX, maxWorldX)

  fun clusterParts(
    parts: List<VehiclePart>,
    welds: List<VehicleWeld> = emptyList(),
    detachedSeparatorIds: Set<String> = emptySet(),
    severedWeldIds: Set<String> = emptySet(),
  ): List<BodyCluster> = VehicleHitboxes.clusterParts(parts, welds, detachedSeparatorIds, severedWeldIds)

  fun computeMassProperties(parts: List<VehiclePart>): BodyMassProperties =
    VehicleHitboxes.computeMassProperties(parts)

  fun resolveWheelSpeedSignal(
    wheel: VehiclePart,
    connections: List<VehicleConnection>,
    componentsById: Map<String, CircuitComponent>,
  ): Double? = RigidBodySolver.resolveWheelSpeedSignal(wheel, connections, componentsById)

  fun resolveWheelTorqueSignal(
    wheel: VehiclePart,
    connections: List<VehicleConnection>,
    componentsById: Map<String, CircuitComponent>,
  ): Double? = RigidBodySolver.resolveWheelTorqueSignal(wheel, connections, componentsById)

  fun resolveServoAngleSignal(
    servo: VehiclePart,
    connections: List<VehicleConnection>,
    componentsById: Map<String, CircuitComponent>,
  ): Float = RigidBodySolver.resolveServoAngleSignal(servo, connections, componentsById)

  fun resolveVehicleTelemetrySignal(
    conn: VehicleConnection,
    state: GroundsPhysicsState,
    parts: List<VehiclePart>,
    connections: List<VehicleConnection>,
    componentsById: Map<String, CircuitComponent>,
  ): SignalValue {
    val source = VehicleTelemetrySource.entries.find { it.id == conn.fromTelemetryId }
      ?: return SignalValue.Unconnected
    return when (source) {
      VehicleTelemetrySource.VEHICLE_VX ->
        SignalValue.NumberVal(roundMax3Decimals(state.vx.toDouble()))
      VehicleTelemetrySource.VEHICLE_X ->
        SignalValue.NumberVal(roundMax3Decimals(state.vehicleX.toDouble()))
      VehicleTelemetrySource.VEHICLE_Y ->
        SignalValue.NumberVal(roundMax3Decimals(state.vehicleY.toDouble()))
      VehicleTelemetrySource.VEHICLE_POS ->
        SignalValue.Vector2Val(
          roundMax3Decimals(state.vehicleX.toDouble()),
          roundMax3Decimals(state.vehicleY.toDouble()),
        )
      VehicleTelemetrySource.WHEEL_SPEED -> {
        val part = parts.find { it.id == conn.fromVehiclePartId }
        val spd =
          if (part != null) {
            resolveWheelSpeedSignal(part, connections, componentsById) ?: 0.0
          } else {
            state.activeSpeedCmd.toDouble()
          }
        SignalValue.NumberVal(roundMax3Decimals(spd))
      }
      VehicleTelemetrySource.BLOCK_ANGLE -> {
        val part = parts.find { it.id == conn.fromVehiclePartId }
        val bodyAngle =
          if (part != null) {
            val owning = state.bodies.find { part.id in it.partIds }
            owning?.partBodyAnglesRad?.get(part.id) ?: owning?.angleRad ?: state.angleRad
          } else {
            state.angleRad
          }
        val rawDeg = Math.toDegrees(bodyAngle.toDouble()) + ((part?.rotationSteps ?: 0) * 90.0)
        val stableDeg = if (abs(rawDeg) < 0.05) 0.0 else rawDeg
        SignalValue.NumberVal(roundMax3Decimals(stableDeg))
      }
      VehicleTelemetrySource.VEHICLE_ANGLE -> {
        val rawDeg = Math.toDegrees(state.angleRad.toDouble())
        val stableDeg = if (abs(rawDeg) < 0.05) 0.0 else rawDeg
        SignalValue.NumberVal(roundMax3Decimals(stableDeg))
      }
      VehicleTelemetrySource.SENSOR_WEIGHT -> {
        val part = parts.find { it.id == conn.fromVehiclePartId }
        val weightN =
          if (part != null) {
            part.mass * abs(GroundsTerrain.GRAVITY)
          } else {
            state.totalWeight
          }
        SignalValue.NumberVal(roundMax3Decimals(weightN.toDouble()))
      }
      VehicleTelemetrySource.RADAR_TARGET,
      VehicleTelemetrySource.HEAT_TARGET,
      -> {
        val target = state.radarTargets[conn.fromVehiclePartId]
        if (target != null) {
          SignalValue.Vector2Val(
            roundMax3Decimals(target.first.toDouble()),
            roundMax3Decimals(target.second.toDouble()),
          )
        } else {
          SignalValue.Unconnected
        }
      }
      VehicleTelemetrySource.PRESSURE_PSU -> {
        val psu = state.partPressurePsu[conn.fromVehiclePartId] ?: 0f
        SignalValue.NumberVal(roundMax3Decimals(psu.toDouble()))
      }
      VehicleTelemetrySource.TACHOMETER_RPM -> {
        val meter = parts.find { it.id == conn.fromVehiclePartId }
        val targetId = meter?.tachometerTargetId.orEmpty()
        val rpm =
          if (targetId.isNotBlank()) state.rotationalRpmByPart[targetId] ?: 0f
          else state.rotationalRpmByPart.values.maxOrNull() ?: 0f
        SignalValue.NumberVal(roundMax3Decimals(rpm.toDouble()))
      }
    }
  }

  fun stepVehicle(
    state: GroundsPhysicsState,
    parts: List<VehiclePart>,
    connections: List<VehicleConnection>,
    components: List<CircuitComponent>,
    dtSec: Float,
    cachedClusters: List<BodyCluster>? = null,
    welds: List<VehicleWeld> = emptyList(),
    layer: GroundsLayer = state.layer,
    simTimeSec: Float = state.seaTimeSec,
    allParts: List<VehiclePart> = parts,
    weldsRef: List<VehicleWeld> = welds,
    easyModeEnabled: Boolean = false,
    activeKeybindGroupKeys: Set<String> = emptySet(),
    pulleyConnections: List<com.example.circuit.model.PulleyConnection> = emptyList(),
    controlMode: com.example.circuit.model.VehicleControlMode = com.example.circuit.model.VehicleControlMode.STANDARD,
    pipeConnections: List<com.example.circuit.model.PipeConnection> = emptyList(),
  ): GroundsPhysicsState {
    if (parts.isEmpty()) return GroundsPhysicsState(layer = layer, seaTimeSec = simTimeSec + dtSec)
    val effectiveMode =
      if (easyModeEnabled && controlMode == com.example.circuit.model.VehicleControlMode.STANDARD) {
        com.example.circuit.model.VehicleControlMode.EASY
      } else {
        controlMode
      }
    val activeParts = parts.filter { it.id !in state.brokenPartIds }
    if (activeParts.isEmpty()) return state.copy(layer = layer, seaTimeSec = simTimeSec + dtSec)
    val clusters =
      if (state.brokenPartIds.isEmpty() && cachedClusters != null) {
        cachedClusters
      } else {
        VehicleHitboxes.clusterParts(activeParts, welds, state.triggeredSeparatorIds)
      }
    return RigidBodySolver.step(
      state = state,
      clusters = clusters,
      connections = connections,
      components = components,
      dtSec = dtSec,
      layer = layer,
      simTimeSec = simTimeSec,
      allParts = allParts,
      welds = weldsRef,
      easyModeEnabled = easyModeEnabled,
      activeKeybindGroupKeys = activeKeybindGroupKeys,
      pulleyConnections = pulleyConnections,
      controlMode = effectiveMode,
      pipeConnections = pipeConnections,
    )
  }
}
