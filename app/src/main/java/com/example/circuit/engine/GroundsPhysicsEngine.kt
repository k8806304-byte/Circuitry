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

  fun resolveWheelTorqueSignal(
    wheel: VehiclePart,
    connections: List<VehicleConnection>,
    componentsById: Map<String, CircuitComponent>,
  ): Double? {
    val conn =
      connections.lastOrNull {
        it.direction == VehicleConnectionDirection.LOGICS_TO_VEHICLE &&
          it.toVehiclePartId == wheel.id &&
          it.toInputId == "torque"
      } ?: return null
    val srcComp = componentsById[conn.fromComponentId] ?: return null
    val signal = srcComp.runtime.outputs[conn.fromPortId] ?: return null
    return when (signal) {
      is SignalValue.NumberVal -> if (signal.value.isNaN() || signal.value.isInfinite()) 0.0 else abs(signal.value)
      is SignalValue.BoolVal -> if (signal.value) wheel.wheelTorque else 0.0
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

  data class MassProperties(
    val totalMass: Float,
    val totalWeight: Float,
    val centerGridX: Float,
    val maxBottomGridY: Float,
    val comLocalX: Float,
    val comLocalY: Float,
    val inertia: Float,
    val supportMinLocalX: Float,
    val supportMaxLocalX: Float,
  )

  fun computeMassProperties(parts: List<VehiclePart>): MassProperties {
    if (parts.isEmpty()) {
      return MassProperties(0f, 0f, 0f, 0f, 0f, 0f, 1f, -0.5f, 0.5f)
    }
    var minX = Float.POSITIVE_INFINITY
    var maxX = Float.NEGATIVE_INFINITY
    var maxBottomY = Float.NEGATIVE_INFINITY
    var totalMass = 0f
    var weightedX = 0f
    var weightedY = 0f

    for (part in parts) {
      val m = part.mass
      totalMass += m
      minX = minOf(minX, part.gridX)
      maxX = maxOf(maxX, part.gridX + part.width)
      maxBottomY = maxOf(maxBottomY, part.gridY + part.height)
      weightedX += m * part.centerX
      weightedY += m * part.centerY
    }

    val safeMass = totalMass.coerceAtLeast(0.2f)
    val centerGridX = (minX + maxX) * 0.5f
    val comGridX = weightedX / safeMass
    val comGridY = weightedY / safeMass
    // Local coordinates: X right relative to geometric center, Y up relative to bottom contact line
    val comLocalX = comGridX - centerGridX
    val comLocalY = (maxBottomY - comGridY).coerceAtLeast(0.25f)

    // Moment of inertia around CoM: sum(m * (r^2 + (w^2 + h^2)/12))
    var inertia = 0f
    for (part in parts) {
      val m = part.mass
      val dx = part.centerX - comGridX
      val dy = part.centerY - comGridY
      val rectI = (part.width * part.width + part.height * part.height) / 12f
      inertia += m * (dx * dx + dy * dy + rectI)
    }
    val safeInertia = inertia.coerceAtLeast(0.6f)

    // Support base spans bottom-most contact parts (prefer wheels near the bottom)
    val wheels = parts.filter { it.type == VehiclePartType.WHEEL_2X2 }
    val groundCandidates =
      if (wheels.isNotEmpty()) {
        val wheelMaxBottom = wheels.maxOf { it.gridY + it.height }
        wheels.filter { (it.gridY + it.height) >= wheelMaxBottom - 0.65f }
      } else {
        parts.filter { (it.gridY + it.height) >= maxBottomY - 0.35f }
      }
    val supMin =
      if (groundCandidates.isNotEmpty()) groundCandidates.minOf { it.centerX - centerGridX - it.width * 0.22f }
      else -0.5f
    val supMax =
      if (groundCandidates.isNotEmpty()) groundCandidates.maxOf { it.centerX - centerGridX + it.width * 0.22f }
      else 0.5f

    return MassProperties(
      totalMass = safeMass,
      totalWeight = safeMass * abs(GRAVITY),
      centerGridX = centerGridX,
      maxBottomGridY = maxBottomY,
      comLocalX = comLocalX,
      comLocalY = comLocalY,
      inertia = safeInertia,
      supportMinLocalX = minOf(supMin, supMax),
      supportMaxLocalX = maxOf(supMin, supMax),
    )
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
      return GroundsPhysicsState()
    }

    val componentsById = components.associateBy { it.id }
    val wheels = parts.filter { it.type == VehiclePartType.WHEEL_2X2 }
    val props = computeMassProperties(parts)

    // World contact & ground slope under left/right supports
    val supportHalf = ((props.supportMaxLocalX - props.supportMinLocalX) * 0.5f).coerceAtLeast(0.55f)
    val supportCenterOffset = (props.supportMinLocalX + props.supportMaxLocalX) * 0.5f
    val leftGround = terrainHeightAt(state.vehicleX + supportCenterOffset - supportHalf)
    val rightGround = terrainHeightAt(state.vehicleX + supportCenterOffset + supportHalf)
    val centerGround = terrainHeightAt(state.vehicleX)
    val supportGround = maxOf(centerGround, (leftGround + rightGround) * 0.5f)
    val groundSlopeAngle =
      atan2((rightGround - leftGround).toDouble(), (supportHalf * 2f).coerceAtLeast(0.6f).toDouble())
        .toFloat()
        .coerceIn(-0.75f, 0.75f)

    val grounded = state.vehicleY <= supportGround + 0.14f
    val groundedWheels =
      if (grounded) {
        wheels.count { (it.gridY + it.height) >= props.maxBottomGridY - 0.75f }
      } else {
        0
      }

    // 1. Driven wheel speed & torque commands -> Force & Reaction Torque
    var drivenWheelCount = 0
    var targetSpeedSum = 0f
    var totalDriveTorque = 0f
    var totalDriveForce = 0f

    val muStatic = if (wheels.isNotEmpty()) 0.88f else 0.62f
    val normalForce = if (grounded) props.totalWeight * abs(cos(groundSlopeAngle)).coerceAtLeast(0.35f) else 0f

    for (wheel in wheels) {
      val speedSig = resolveWheelSpeedSignal(wheel, connections, componentsById)
      val torqueSig = resolveWheelTorqueSignal(wheel, connections, componentsById)
      if (speedSig != null) {
        drivenWheelCount++
        val radius = (wheel.width.coerceIn(1f, 5f) * 0.5f)
        val clampedSpeed = speedSig.toFloat().coerceIn(-140f, 140f)
        val wheelLinearTarget = clampedSpeed * 0.52f * sqrt(radius)
        targetSpeedSum += wheelLinearTarget

        // Explicit Torque connection overrides strength; if unwired, apply gentle default torque so speed-only links still roll.
        val wheelTorque = (torqueSig?.toFloat() ?: wheel.wheelTorque.toFloat().coerceIn(8f, 40f)).coerceIn(0f, 300f)
        totalDriveTorque += wheelTorque
        if (grounded) {
          val speedError = wheelLinearTarget - state.vx
          val wheelDriveGain = (wheelTorque / radius) * 2.4f
          val rawForce = speedError * wheelDriveGain
          val maxTractionPerWheel = (normalForce * muStatic) / groundedWheels.coerceAtLeast(1)
          totalDriveForce += rawForce.coerceIn(-maxTractionPerWheel * 1.4f, maxTractionPerWheel * 1.4f)
        }
      }
    }

    val activeSpeedCmd = if (drivenWheelCount > 0) targetSpeedSum / drivenWheelCount else 0f
    val activeTorqueCmd = if (drivenWheelCount > 0) totalDriveTorque / drivenWheelCount else 0f

    // 2. Gravity along slope, friction & aerodynamic drag -> Net Force X
    val slopeGravityForce = if (grounded) -props.totalWeight * sin(groundSlopeAngle) else 0f
    val airDragForce = -0.14f * state.vx * abs(state.vx)
    val frictionForce =
      if (grounded) {
        val rollingCoeff =
          when {
            drivenWheelCount > 0 && abs(activeSpeedCmd) <= 0.05f -> 0.52f // powered brake friction
            wheels.isNotEmpty() -> 0.095f // smooth rolling resistance
            else -> 0.48f // bare block scraping dirt friction
          }
        val maxFriction = rollingCoeff * normalForce
        when {
          abs(state.vx) < 0.04f -> -slopeGravityForce.coerceIn(-maxFriction, maxFriction)
          state.vx > 0f -> -maxFriction
          else -> maxFriction
        }
      } else {
        0f
      }

    val netForceX = totalDriveForce + slopeGravityForce + frictionForce + airDragForce
    val ax = netForceX / props.totalMass
    var vx = state.vx + ax * dt
    if (grounded && drivenWheelCount > 0 && abs(activeSpeedCmd) <= 0.05f && abs(vx) < 0.12f) {
      vx = 0f
    } else if (grounded && drivenWheelCount == 0 && abs(vx) < 0.08f && abs(slopeGravityForce) < abs(frictionForce)) {
      vx = 0f
    }

    val nextX = (state.vehicleX + vx * dt).coerceIn(-100_000f, 100_000f)

    // 3. Vertical gravity & ground collision
    val nextLeftG = terrainHeightAt(nextX + supportCenterOffset - supportHalf)
    val nextRightG = terrainHeightAt(nextX + supportCenterOffset + supportHalf)
    val nextCenterG = terrainHeightAt(nextX)
    val nextSupportG = maxOf(nextCenterG, (nextLeftG + nextRightG) * 0.5f)
    val nextSlope =
      atan2((nextRightG - nextLeftG).toDouble(), (supportHalf * 2f).coerceAtLeast(0.6f).toDouble())
        .toFloat()
        .coerceIn(-0.75f, 0.75f)

    var vy = state.vy + GRAVITY * dt
    var nextY = state.vehicleY + vy * dt
    val isGroundedNext = nextY <= nextSupportG + 0.02f
    if (isGroundedNext) {
      nextY = nextSupportG
      vy = 0f
    }

    // 4. Rotational Physics: Weight Equalization, Balance / Tipping, Reaction Torque & Inertia
    val cosA = cos(state.angleRad)
    val sinA = sin(state.angleRad)
    // In screen-aligned world frame where +angle rotates CCW (nose up), +localY tilts LEFT (-X)
    val comWorldOffsetX = props.comLocalX * cosA - props.comLocalY * sinA

    val isBalanced =
      comWorldOffsetX in (props.supportMinLocalX - 0.15f)..(props.supportMaxLocalX + 0.15f) &&
        abs(state.angleRad - nextSlope) < 0.85f

    val angleError = state.angleRad - nextSlope
    var netTorque = 0f

    if (isGroundedNext) {
      if (isBalanced) {
        // Stable equalization spring + CoM gravity bias inside support polygon
        val restoringSpring = -angleError * props.totalWeight * maxOf(supportHalf, 0.8f) * 1.45f
        val comBias = -comWorldOffsetX * props.totalWeight * 0.35f
        netTorque += restoringSpring + comBias
      } else {
        // Unbalanced! Center of mass overhangs support base -> gravity tips the vehicle over!
        val leverArm =
          when {
            comWorldOffsetX > props.supportMaxLocalX -> -(comWorldOffsetX - props.supportMaxLocalX + 0.45f)
            comWorldOffsetX < props.supportMinLocalX -> -(comWorldOffsetX - props.supportMinLocalX - 0.45f)
            else -> if (angleError >= 0f) 0.65f else -0.65f
          }
        netTorque += leverArm * props.totalWeight * 1.15f
      }

      // Reaction pitch torque from accelerating wheel force & inertia (nose lifts under heavy forward torque)
      val reactionPitch = (totalDriveForce * props.comLocalY) * 0.10f
      netTorque += reactionPitch
    } else {
      // Airborne slight stabilizing drag
      netTorque += -state.angularVelocity * props.inertia * 0.45f
    }

    val angularDamping = if (isGroundedNext && isBalanced) 5.8f else 2.2f
    netTorque -= state.angularVelocity * props.inertia * angularDamping

    val angularAccel = netTorque / props.inertia
    var nextAngVel = state.angularVelocity + angularAccel * dt
    var nextAngle = state.angleRad + nextAngVel * dt

    // Hard stop at flipped ground contact (~110 deg) so tipped vehicle rests naturally on its side/roof
    val maxTipRad = 1.92f
    if (nextAngle > maxTipRad) {
      nextAngle = maxTipRad
      nextAngVel = if (nextAngVel > 0f) -nextAngVel * 0.15f else nextAngVel
    } else if (nextAngle < -maxTipRad) {
      nextAngle = -maxTipRad
      nextAngVel = if (nextAngVel < 0f) -nextAngVel * 0.15f else nextAngVel
    }
    if (isGroundedNext && isBalanced && abs(nextAngle - nextSlope) < 0.008f && abs(nextAngVel) < 0.03f) {
      nextAngle = nextSlope
      nextAngVel = 0f
    }

    val isTipping = !isBalanced || abs(nextAngle - nextSlope) > 0.42f

    // 5. Wheel spin
    val avgWheelRadius =
      if (wheels.isNotEmpty()) wheels.map { it.width * 0.5f }.average().toFloat().coerceAtLeast(0.45f)
      else 1f
    val twoPi = (PI * 2.0).toFloat()
    val rawSpin = state.wheelAngleRad + (vx * dt) / avgWheelRadius
    val wrappedSpin = ((rawSpin % twoPi) + twoPi) % twoPi

    return GroundsPhysicsState(
      vehicleX = if (nextX.isNaN()) 0f else nextX,
      vehicleY = if (nextY.isNaN()) nextSupportG else nextY,
      vx = if (vx.isNaN()) 0f else vx,
      vy = if (vy.isNaN()) 0f else vy,
      angleRad = if (nextAngle.isNaN()) 0f else nextAngle,
      angularVelocity = if (nextAngVel.isNaN()) 0f else nextAngVel,
      wheelAngleRad = if (wrappedSpin.isNaN()) 0f else wrappedSpin,
      activeSpeedCmd = if (activeSpeedCmd.isNaN()) 0f else activeSpeedCmd,
      activeTorqueCmd = if (activeTorqueCmd.isNaN()) 0f else activeTorqueCmd,
      totalMass = roundMax3Decimals(props.totalMass.toDouble()).toFloat(),
      totalWeight = roundMax3Decimals(props.totalWeight.toDouble()).toFloat(),
      comLocalX = roundMax3Decimals(props.comLocalX.toDouble()).toFloat(),
      comLocalY = roundMax3Decimals(props.comLocalY.toDouble()).toFloat(),
      inertia = roundMax3Decimals(props.inertia.toDouble()).toFloat(),
      netForceX = roundMax3Decimals(netForceX.toDouble()).toFloat(),
      frictionForce = roundMax3Decimals(frictionForce.toDouble()).toFloat(),
      netTorque = roundMax3Decimals(netTorque.toDouble()).toFloat(),
      isBalanced = isBalanced,
      isTipping = isTipping,
      wheelCountGrounded = groundedWheels,
    )
  }
}
