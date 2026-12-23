package com.example.circuit.engine

import com.example.circuit.engine.physics.BodyCluster
import com.example.circuit.engine.physics.BodyMassProperties
import com.example.circuit.engine.physics.GroundsTerrain
import com.example.circuit.engine.physics.RigidBodySolver
import com.example.circuit.engine.physics.VehicleHitboxes
import com.example.circuit.model.CircuitComponent
import com.example.circuit.model.GroundsPhysicsState
import com.example.circuit.model.SignalValue
import com.example.circuit.model.VehicleConnection
import com.example.circuit.model.VehiclePart
import com.example.circuit.model.VehicleTelemetrySource
import com.example.circuit.model.roundMax3Decimals

/**
 * Clean façade over the modular Ingrounds physics engine:
 * - [GroundsTerrain]: infinite volumetric grass/dirt heightfield & normals
 * - [VehicleHitboxes]: exact rotated polygons, upside-down wedge caps, mass properties & contact clustering
 * - [RigidBodySolver]: free-will impulse-based rigid-body solver
 */
object GroundsPhysicsEngine {
  const val BASEPLATE_HALF_WIDTH = GroundsTerrain.BASEPLATE_HALF_WIDTH
  const val GRASS_THICKNESS = GroundsTerrain.GRASS_THICKNESS

  fun isOnBaseplate(worldX: Float): Boolean = GroundsTerrain.isOnBaseplate(worldX)

  fun terrainHeightAt(worldX: Float): Float = GroundsTerrain.terrainHeightAt(worldX)

  fun terrainSlopeAngleAt(worldX: Float): Float = GroundsTerrain.terrainSlopeAngleAt(worldX)

  fun clusterParts(parts: List<VehiclePart>): List<BodyCluster> = VehicleHitboxes.clusterParts(parts)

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
    }
  }

  fun stepVehicle(
    state: GroundsPhysicsState,
    parts: List<VehiclePart>,
    connections: List<VehicleConnection>,
    components: List<CircuitComponent>,
    dtSec: Float,
    cachedClusters: List<BodyCluster>? = null,
  ): GroundsPhysicsState {
    if (parts.isEmpty()) return GroundsPhysicsState()
    val clusters = cachedClusters ?: VehicleHitboxes.clusterParts(parts)
    return RigidBodySolver.step(state, clusters, connections, components, dtSec)
  }
}
