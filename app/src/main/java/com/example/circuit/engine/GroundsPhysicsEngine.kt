package com.example.circuit.engine

import com.example.circuit.model.CircuitComponent
import com.example.circuit.model.GroundsPhysicsState
import com.example.circuit.model.SignalValue
import com.example.circuit.model.VehicleConnection
import com.example.circuit.model.VehicleConnectionDirection
import com.example.circuit.model.VehiclePart
import com.example.circuit.model.VehiclePartType
import com.example.circuit.model.VehicleTelemetrySource
import com.example.circuit.model.roundMax3Decimals
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object GroundsPhysicsEngine {
  const val BASEPLATE_HALF_WIDTH = 25f // 50-unit-wide spawn Baseplate [-25f, +25f]
  const val GRASS_THICKNESS = 0.42f

  private const val GRAVITY = -22f
  private const val GROUND_DRAG = 3.2f
  private const val IDLE_DRAG = 4.6f
  private const val TRANSITION_BLEND = 5f

  fun isOnBaseplate(worldX: Float): Boolean = abs(worldX) <= BASEPLATE_HALF_WIDTH

  /**
   * Volumetric terrain height:
   * - Flat 0f across the 50-width spawn Baseplate [-25, +25].
   * - Smoothly blends outside [-25, +25] into infinite procedural rolling grass & dirt hills.
   */
  fun terrainHeightAt(worldX: Float): Float {
    val distOutside = abs(worldX) - BASEPLATE_HALF_WIDTH
    if (distOutside <= 0f) return 0f
    val blend = (distOutside / TRANSITION_BLEND).coerceIn(0f, 1f)
    val smooth = blend * blend * (3f - 2f * blend)
    val hills =
      sin(worldX * 0.16f) * 1.45f +
        cos(worldX * 0.068f) * 2.10f +
        sin(worldX * 0.41f + 0.9f) * 0.36f
    return hills * smooth
  }

  /**
   * Computes ground slope angle in radians at [worldX].
   */
  fun terrainSlopeAngleAt(worldX: Float): Float {
    val eps = 0.45f
    val hL = terrainHeightAt(worldX - eps)
    val hR = terrainHeightAt(worldX + eps)
    return atan2((hR - hL).toDouble(), (eps * 2f).toDouble()).toFloat()
  }

  fun resolveWheelSpeedSignal(
    wheel: VehiclePart,
    connections: List<VehicleConnection>,
    componentsById: Map<String, CircuitComponent>,
  ): Double? {
    val conn =
      connections.lastOrNull {
        it.direction == VehicleConnectionDirection.LOGICS_TO_VEHICLE &&
          it.toVehiclePartId == wheel.id &&
          it.toInputId == "speed"
      } ?: return null
    val srcComp = componentsById[conn.fromComponentId] ?: return null
    val signal = srcComp.runtime.outputs[conn.fromPortId] ?: return null
    return when (signal) {
      is SignalValue.NumberVal -> if (signal.value.isNaN() || signal.value.isInfinite()) 0.0 else signal.value
      is SignalValue.BoolVal -> if (signal.value) wheel.wheelSpeed else 0.0
      else -> null
    }
  }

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
  ): GroundsPhysicsState {
    val dt = dtSec.coerceIn(0.005f, 0.06f)
    if (parts.isEmpty()) {
      return state.copy(vx = 0f, vy = 0f, activeSpeedCmd = 0f)
    }

    val componentsById = components.associateBy { it.id }
    val wheels = parts.filter { it.type == VehiclePartType.WHEEL_2X2 }

    var minX = Float.POSITIVE_INFINITY
    var maxX = Float.NEGATIVE_INFINITY
    var minY = Float.POSITIVE_INFINITY
    for (part in parts) {
      minX = minOf(minX, part.gridX)
      maxX = maxOf(maxX, part.gridX + part.width)
      minY = minOf(minY, part.gridY)
    }
    val centerX = (minX + maxX) * 0.5f
    val halfSpan = ((maxX - minX) * 0.5f).coerceAtLeast(0.8f)

    // Sum wheel drive inputs: connected Logics Number output drives speed directly
    // (negative = reverse/left, positive = forward/right), scaled by wheel diameter.
    var drivenWheelCount = 0
    var targetVxSum = 0f
    var accelTorqueSum = 0f
    for (wheel in wheels) {
      val wiredSpeed = resolveWheelSpeedSignal(wheel, connections, componentsById)
      if (wiredSpeed != null) {
        drivenWheelCount++
        val scaleFactor = sqrt(wheel.width.coerceIn(1f, 5f) / 2f)
        val clampedCmd = wiredSpeed.toFloat().coerceIn(-120f, 120f)
        targetVxSum += clampedCmd * 0.55f * scaleFactor
        accelTorqueSum += wheel.wheelTorque.toFloat().coerceIn(1f, 200f) * 0.45f
      }
    }

    val activeSpeedCmd =
      if (drivenWheelCount > 0) targetVxSum / drivenWheelCount else 0f
    val effectiveAccel =
      if (drivenWheelCount > 0) accelTorqueSum / drivenWheelCount else 0f

    var vx = state.vx
    if (drivenWheelCount > 0 && abs(activeSpeedCmd) > 0.001f) {
      val diff = activeSpeedCmd - vx
      val maxDelta = (effectiveAccel + 10f) * dt
      vx += diff.coerceIn(-maxDelta, maxDelta)
    } else if (drivenWheelCount > 0) {
      // Powered brake toward 0 when wired command is 0
      val decel = (effectiveAccel + 12f) * dt
      vx = when {
        abs(vx) <= decel -> 0f
        vx > 0f -> vx - decel
        else -> vx + decel
      }
    } else {
      val drag = (if (wheels.isEmpty()) IDLE_DRAG else GROUND_DRAG) * dt
      vx = when {
        abs(vx) <= drag -> 0f
        vx > 0f -> vx - drag
        else -> vx + drag
      }
    }

    val nextX = (state.vehicleX + vx * dt).coerceIn(-100_000f, 100_000f)

    // Sample terrain height under left and right edges of the vehicle to compute support & pitch.
    val leftGround = terrainHeightAt(nextX - halfSpan * 0.65f)
    val rightGround = terrainHeightAt(nextX + halfSpan * 0.65f)
    val centerGround = terrainHeightAt(nextX)
    val supportGround = maxOf(centerGround, (leftGround + rightGround) * 0.5f)
    val targetAngle =
      atan2((rightGround - leftGround).toDouble(), (halfSpan * 1.3f).coerceAtLeast(0.6f).toDouble())
        .toFloat()
        .coerceIn(-0.65f, 0.65f)

    // Grid Y increases downward in Build canvas; highest gridY + height is the bottom of the vehicle.
    var maxBottomLocal = Float.NEGATIVE_INFINITY
    for (part in parts) {
      maxBottomLocal = maxOf(maxBottomLocal, part.gridY + part.height)
    }
    val bottomHeightOffset = if (maxBottomLocal.isFinite()) maxBottomLocal - minY else 1f
    val desiredCenterY = supportGround + bottomHeightOffset * 0.0f // vehicleY = ground clearance at bottom contact

    var vy = state.vy + GRAVITY * dt
    var nextY = state.vehicleY + vy * dt
    val grounded = nextY <= supportGround + 0.02f
    if (grounded) {
      nextY = supportGround
      vy = 0f
    }

    val angleBlend = (dt * 12f).coerceIn(0f, 1f)
    val nextAngle = state.angleRad + (targetAngle - state.angleRad) * angleBlend
    val avgWheelRadius =
      if (wheels.isNotEmpty()) wheels.map { it.width * 0.5f }.average().toFloat().coerceAtLeast(0.45f)
      else 1f
    val twoPi = (PI * 2.0).toFloat()
    val rawSpin = state.wheelAngleRad + (vx * dt) / avgWheelRadius
    val wrappedSpin = ((rawSpin % twoPi) + twoPi) % twoPi

    return GroundsPhysicsState(
      vehicleX = if (nextX.isNaN()) 0f else nextX,
      vehicleY = if (nextY.isNaN()) desiredCenterY else nextY,
      vx = if (vx.isNaN()) 0f else vx,
      vy = if (vy.isNaN()) 0f else vy,
      angleRad = if (nextAngle.isNaN()) 0f else nextAngle,
      wheelAngleRad = if (wrappedSpin.isNaN()) 0f else wrappedSpin,
      activeSpeedCmd = if (activeSpeedCmd.isNaN()) 0f else activeSpeedCmd,
    )
  }
}
