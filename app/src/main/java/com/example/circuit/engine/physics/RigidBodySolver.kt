package com.example.circuit.engine.physics

import com.example.circuit.model.CircuitComponent
import com.example.circuit.model.EnclosedSpaceInfo
import com.example.circuit.model.GroundsLayer
import com.example.circuit.model.GroundsParticleKind
import com.example.circuit.model.GroundsPhysicsState
import com.example.circuit.model.GroundsVfxParticle
import com.example.circuit.model.HiddenPressurePocket
import com.example.circuit.model.PipeConnection
import com.example.circuit.model.PulleyConnection
import com.example.circuit.model.RigidBodyState
import com.example.circuit.model.RotationPortRole
import com.example.circuit.model.SeaRipple
import com.example.circuit.model.ServoGroupState
import com.example.circuit.model.TntBlastEvent
import com.example.circuit.model.VehicleConnection
import com.example.circuit.model.VehicleConnectionDirection
import com.example.circuit.model.VehicleControlMode
import com.example.circuit.model.VehiclePart
import com.example.circuit.model.VehiclePartType
import com.example.circuit.model.VehicleWeld
import com.example.circuit.model.makeKeybindGroupKey
import kotlin.math.PI
import kotlin.math.round
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Free-will 2D impulse-based rigid-body solver for Ingrounds vehicles & detached parts.
 * - Uses exact shape hitboxes (4-corner blocks, 3-corner rotated wedges, circular tires + upside-down wedge caps).
 * - Transforms Servo-controlled sub-groups accurately during both terrain and body-vs-body collision detection.
 * - Resolves real rigid-body collisions between welded & weld-tool bodies and against the ground.
 * - Simulates Heat physics on heated parts (Wheels) with friction/motor heating and ambient cooling.
 * - Evaluates hidden-vision Radar and Heat Seeker Radar detections outputting live Vector2 world positions.
 */
object RigidBodySolver {
  private const val SUBSTEPS = 2
  private const val VELOCITY_ITERATIONS = 10
  private const val PENETRATION_SLOP = 0.008f
  private const val POS_CORRECTION_PERCENT = 0.62f
  private const val AIR_LINEAR_DRAG = 0.09f
  private const val AIR_ANGULAR_DRAG = 0.14f
  private const val RESTING_BOUNCE_THRESHOLD = 1.65f
  private const val TWO_PI = (PI * 2.0).toFloat()

  // V2.5 Heat physics & Radar constants
  const val AMBIENT_COOL_RATE = 0.16f
  const val WHEEL_SLIP_HEAT_RATE = 1.65f
  const val MAX_PART_HEAT = 250f
  const val HEAT_DETECT_THRESHOLD = 4.0f
  const val RADAR_MAX_RANGE = 60f
  private const val RADAR_MAX_RANGE_SQ = RADAR_MAX_RANGE * RADAR_MAX_RANGE

  // V2.6 Dynamic Servo actuation constants
  private const val SERVO_KP = 28f
  private const val SERVO_KD = 7.5f
  private const val SERVO_MAX_ACCEL = 45f
  private const val SERVO_MAX_OMEGA = 6.5f

  // Performance Update caps for smooth low-end device rendering
  private const val MAX_SEA_RIPPLES = 10
  private const val MAX_VFX_PARTICLES = 72

  // Reusable scratch lists to eliminate per-substep GC churn during Servo checks
  private val servoControlledScratch = ArrayList<WorldPartShape>(16)
  private val servoBaseScratch = ArrayList<WorldPartShape>(2)
  private val servoObstacleScratch = ArrayList<WorldPartShape>(32)

  private fun round3(value: Float): Float =
    if (value.isNaN() || value.isInfinite()) 0f else round(value * 1000f) * 0.001f

  private data class ContactPoint(
    val wx: Float,
    val wy: Float,
    val rx: Float,
    val ry: Float,
    val nx: Float,
    val ny: Float,
    val tx: Float,
    val ty: Float,
    val penetration: Float,
    val restitution: Float,
    val friction: Float,
    val isWheel: Boolean,
    val wheelPart: VehiclePart? = null,
    val wheelRadius: Float = 0f,
    val suspensionPart: VehiclePart? = null,
    var normalImpulseSum: Float = 0f,
    var restitutionBias: Float = 0f,
  )

  private data class MutableBody(
    val cluster: BodyCluster,
    var comX: Float,
    var comY: Float,
    var vx: Float,
    var vy: Float,
    var prevVx: Float = vx,
    var prevVy: Float = vy,
    var angleRad: Float,
    var angularVelocity: Float,
    var wheelAngleRad: Float,
    var netForceX: Float = 0f,
    var netForceY: Float = 0f,
    var frictionForce: Float = 0f,
    var netTorque: Float = 0f,
    var groundedContacts: Int = 0,
    var wheelCountGrounded: Int = 0,
    var activeSpeedCmd: Float = 0f,
    var activeTorqueCmd: Float = 0f,
    var servoStates: MutableMap<String, ServoGroupState> = HashMap(),
    var servoAngularVelocity: MutableMap<String, Float> = HashMap(),
    var revoluteAnglesRad: MutableMap<String, Float> = HashMap(),
    var revoluteAngularVel: MutableMap<String, Float> = HashMap(),
    var prismaticOffsets: MutableMap<String, Float> = HashMap(),
    var prismaticVelocities: MutableMap<String, Float> = HashMap(),
    var pistonExtensions: MutableMap<String, Float> = HashMap(),
    var casterFlipDir: MutableMap<String, Float> = HashMap(),
    var flywheelEnergy: MutableMap<String, Float> = HashMap(),
    var flywheelAnglesRad: MutableMap<String, Float> = HashMap(),
    var propellerAnglesRad: MutableMap<String, Float> = HashMap(),
    var propellerAngularVel: MutableMap<String, Float> = HashMap(),
    var rotationalSupplyByPart: MutableMap<String, Float> = HashMap(),
    var partHeat: MutableMap<String, Float> = HashMap(),
    var wheelSlipAccum: MutableMap<String, Float> = HashMap(),
    var groundedWheelIds: MutableSet<String> = HashSet(),
    var suspensionCompressions: MutableMap<String, Float> = HashMap(),
    var buoyancyForce: Float = 0f,
    var submergedRatio: Float = 0f,
    var worldShapes: List<WorldPartShape> = emptyList(),
    val invMass: Float = 1f / cluster.massProps.totalMass.coerceAtLeast(0.05f),
    val invInertia: Float = 1f / cluster.massProps.inertia.coerceAtLeast(0.05f),
    val hasWheels: Boolean = false,
    val avgWheelRadius: Float = 0.5f,
    val hasSuspension: Boolean = false,
    val hasIonex: Boolean = false,
    val hasPropeller: Boolean = false,
  )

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
      is com.example.circuit.model.SignalValue.NumberVal ->
        if (signal.value.isNaN() || signal.value.isInfinite()) 0.0 else signal.value
      is com.example.circuit.model.SignalValue.BoolVal ->
        if (signal.value) wheel.wheelSpeed else 0.0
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
      is com.example.circuit.model.SignalValue.NumberVal ->
        if (signal.value.isNaN() || signal.value.isInfinite()) 0.0 else abs(signal.value)
      is com.example.circuit.model.SignalValue.BoolVal ->
        if (signal.value) wheel.wheelTorque else 0.0
      else -> null
    }
  }

  fun resolveServoAngleSignal(
    servo: VehiclePart,
    connections: List<VehicleConnection>,
    componentsById: Map<String, CircuitComponent>,
  ): Float {
    val conn =
      connections.lastOrNull {
        it.direction == VehicleConnectionDirection.LOGICS_TO_VEHICLE &&
          it.toVehiclePartId == servo.id &&
          it.toInputId == "angle"
      } ?: return 0f
    val srcComp = componentsById[conn.fromComponentId] ?: return 0f
    val signal = srcComp.runtime.outputs[conn.fromPortId] ?: return 0f
    val deg =
      when (signal) {
        is com.example.circuit.model.SignalValue.NumberVal ->
          if (signal.value.isNaN() || signal.value.isInfinite()) 0f else signal.value.toFloat()
        is com.example.circuit.model.SignalValue.BoolVal -> if (signal.value) 45f else 0f
        else -> 0f
      }
    return wrapAngleRad(Math.toRadians(deg.coerceIn(-180f, 180f).toDouble()).toFloat())
  }

  /**
   * Resolves Ionex inputs:
   * - `thrust` (NUMBER): unscaled thrust force magnitude (not percentage).
   * - `power` (NUMBER): percentage of thrust used (0..100%). Defaults to 100% if unconnected when thrust is wired.
   */
  fun resolveIonexThrustPower(
    ionex: VehiclePart,
    connections: List<VehicleConnection>,
    componentsById: Map<String, CircuitComponent>,
  ): Pair<Float, Float> {
    val thrustConn =
      connections.lastOrNull {
        it.direction == VehicleConnectionDirection.LOGICS_TO_VEHICLE &&
          it.toVehiclePartId == ionex.id &&
          it.toInputId == "thrust"
      }
    val powerConn =
      connections.lastOrNull {
        it.direction == VehicleConnectionDirection.LOGICS_TO_VEHICLE &&
          it.toVehiclePartId == ionex.id &&
          it.toInputId == "power"
      }
    val rawThrust =
      thrustConn?.let { conn ->
        val src = componentsById[conn.fromComponentId]?.runtime?.outputs?.get(conn.fromPortId)
        when (src) {
          is com.example.circuit.model.SignalValue.NumberVal ->
            if (src.value.isNaN() || src.value.isInfinite()) 0f else max(0f, src.value.toFloat())
          is com.example.circuit.model.SignalValue.BoolVal -> if (src.value) 60f else 0f
          else -> 0f
        }
      } ?: 0f
    val rawPowerPct =
      powerConn?.let { conn ->
        val src = componentsById[conn.fromComponentId]?.runtime?.outputs?.get(conn.fromPortId)
        when (src) {
          is com.example.circuit.model.SignalValue.NumberVal ->
            if (src.value.isNaN() || src.value.isInfinite()) 0f else src.value.toFloat().coerceIn(0f, 100f)
          is com.example.circuit.model.SignalValue.BoolVal -> if (src.value) 100f else 0f
          else -> 0f
        }
      } ?: if (thrustConn != null) 100f else 0f
    return rawThrust.coerceIn(0f, 5000f) to rawPowerPct
  }

  /** Resolves a BOOL port signal on a vehicle part (true/false/null if unwired). */
  fun resolvePartBoolSignal(
    part: VehiclePart,
    inputId: String,
    connections: List<VehicleConnection>,
    componentsById: Map<String, CircuitComponent>,
  ): Boolean? {
    val conn =
      connections.lastOrNull {
        it.direction == VehicleConnectionDirection.LOGICS_TO_VEHICLE &&
          it.toVehiclePartId == part.id &&
          it.toInputId == inputId
      } ?: return null
    val src = componentsById[conn.fromComponentId]?.runtime?.outputs?.get(conn.fromPortId) ?: return null
    return when (src) {
      is com.example.circuit.model.SignalValue.BoolVal -> src.value
      is com.example.circuit.model.SignalValue.NumberVal -> !src.value.isNaN() && src.value > 0.5
      else -> false
    }
  }

  /** Resolves a NUMBER port signal on a vehicle part (null if unwired or non-finite). */
  fun resolvePartNumberSignal(
    part: VehiclePart,
    inputId: String,
    connections: List<VehicleConnection>,
    componentsById: Map<String, CircuitComponent>,
  ): Float? {
    val conn =
      connections.lastOrNull {
        it.direction == VehicleConnectionDirection.LOGICS_TO_VEHICLE &&
          it.toVehiclePartId == part.id &&
          it.toInputId == inputId
      } ?: return null
    val src = componentsById[conn.fromComponentId]?.runtime?.outputs?.get(conn.fromPortId) ?: return null
    return when (src) {
      is com.example.circuit.model.SignalValue.NumberVal ->
        if (src.value.isNaN() || src.value.isInfinite()) null else src.value.toFloat()
      is com.example.circuit.model.SignalValue.BoolVal -> if (src.value) 1f else 0f
      else -> null
    }
  }

  /** Resolves whether a Separator's `activate` BOOL input is currently triggered. */
  fun resolveSeparatorTriggered(
    separator: VehiclePart,
    connections: List<VehicleConnection>,
    componentsById: Map<String, CircuitComponent>,
  ): Boolean = resolvePartBoolSignal(separator, "activate", connections, componentsById) == true

  private data class RotationalNetworkState(
    val supplyByPart: Map<String, Float>,
    val rpmByPart: Map<String, Float>,
    val speedRatioByPart: Map<String, Float>,
    val torqueRatioByPart: Map<String, Float>,
    val clutchEngagedByPart: Map<String, Boolean>,
    val flywheelEnergy: Map<String, Float>,
    val flywheelAnglesRad: Map<String, Float>,
    val activeSourceIds: Set<String>,
  )

  private fun solveRotationalNetwork(
    parts: List<VehiclePart>,
    pulleys: List<PulleyConnection>,
    connections: List<VehicleConnection>,
    componentsById: Map<String, CircuitComponent>,
    controlMode: VehicleControlMode,
    activeKeybindGroupKeys: Set<String>,
    prevHeat: Map<String, Float>,
    prevFlywheelEnergy: Map<String, Float>,
    prevFlywheelAngles: Map<String, Float>,
    dt: Float,
  ): RotationalNetworkState {
    if (parts.isEmpty()) {
      return RotationalNetworkState(emptyMap(), emptyMap(), emptyMap(), emptyMap(), emptyMap(), emptyMap(), emptyMap(), emptySet())
    }
    val partById = parts.associateBy { it.id }
    val supply = HashMap<String, Float>(parts.size)
    val rpmMap = HashMap<String, Float>(parts.size)
    val speedRatio = HashMap<String, Float>(parts.size)
    val torqueRatio = HashMap<String, Float>(parts.size)
    val clutchEngaged = HashMap<String, Boolean>()
    val flywheelEnergy = HashMap<String, Float>()
    val flywheelAngles = HashMap<String, Float>()
    val activeSources = HashSet<String>()
    val checkKeybinds = controlMode.keybindsEnabled && activeKeybindGroupKeys.isNotEmpty()

    fun hiddenMeltFactor(heat: Float, threshold: Float): Float {
      if (heat <= threshold) return 1f
      val over = ((heat - threshold) / (threshold * 0.65f)).coerceIn(0f, 1f)
      return (1f - 0.70f * over).coerceIn(0.30f, 1f)
    }

    for (p in parts) {
      speedRatio[p.id] = 1f
      torqueRatio[p.id] = 1f
      rpmMap[p.id] = 0f
      when (p.type) {
        VehiclePartType.ELECTRICAL_MOTOR -> {
          val wireSig = resolvePartBoolSignal(p, "run", connections, componentsById)
          val keyActive =
            p.isControllable &&
              controlMode.keybindsEnabled &&
              makeKeybindGroupKey(p.type, p.motorKeybind) in activeKeybindGroupKeys
          val isRunning =
            when {
              wireSig != null -> wireSig
              p.isControllable && controlMode.keybindsEnabled -> keyActive
              else -> true
            }
          if (isRunning) {
            val melt = hiddenMeltFactor(prevHeat[p.id] ?: 0f, 150f)
            val spd = p.motorForce.coerceIn(5f, 200f) * melt
            supply[p.id] = spd
            rpmMap[p.id] = spd
            activeSources.add(p.id)
          }
        }
        VehiclePartType.COMBUSTION_ENGINE -> {
          // 2x constant rotational force with no configuration options
          val melt = hiddenMeltFactor(prevHeat[p.id] ?: 0f, 165f)
          val spd = 120f * melt
          supply[p.id] = spd
          rpmMap[p.id] = spd
          activeSources.add(p.id)
        }
        VehiclePartType.CLUTCH -> {
          val wireSig = resolvePartBoolSignal(p, "engage", connections, componentsById)
          val keyActive =
            p.isControllable &&
              checkKeybinds &&
              makeKeybindGroupKey(p.type, p.clutchKeybind) in activeKeybindGroupKeys
          clutchEngaged[p.id] =
            when {
              wireSig != null -> wireSig
              keyActive -> !p.clutchEngaged
              else -> p.clutchEngaged
            }
        }
        VehiclePartType.FLYWHEEL -> {
          val prevE = (prevFlywheelEnergy[p.id] ?: 0f).coerceIn(0f, 320f)
          flywheelEnergy[p.id] = prevE
          flywheelAngles[p.id] = prevFlywheelAngles[p.id] ?: 0f
          if (prevE > 0.25f) {
            // V3.05: Flywheel transfers its exact stored speed directly to consuming parts
            supply[p.id] = prevE
            rpmMap[p.id] = prevE
            activeSources.add(p.id)
          }
        }
        else -> Unit
      }
    }

    // Propagate synchronized rotational speed (RPM) along pulley connections (respecting Clutch, RPM Governor & Flywheel)
    val incomingUpstreamForce = HashMap<String, Float>()
    val loadedFlywheelIds = HashSet<String>()
    if (pulleys.isNotEmpty()) {
      repeat(5) {
        for (edge in pulleys) {
          val fromP = partById[edge.fromPartId] ?: continue
          val toP = partById[edge.toPartId] ?: continue
          if (fromP.id == toP.id) continue
          if (fromP.type == VehiclePartType.CLUTCH && clutchEngaged[fromP.id] != true) continue
          val rawSrcSupply =
            if (fromP.type == VehiclePartType.FLYWHEEL) {
              max(supply[fromP.id] ?: 0f, flywheelEnergy[fromP.id] ?: 0f)
            } else {
              supply[fromP.id] ?: 0f
            }
          val rawSrcRpm =
            if (fromP.type == VehiclePartType.FLYWHEEL) {
              max(rpmMap[fromP.id] ?: 0f, flywheelEnergy[fromP.id] ?: 0f)
            } else {
              rpmMap[fromP.id] ?: rawSrcSupply
            }
          if (rawSrcSupply <= 0.1f) continue

          val pulleyGear = (fromP.pulleyRadius / toP.pulleyRadius).coerceIn(0.35f, 2.8f)
          val fromGovTarget =
            if (fromP.type == VehiclePartType.RPM_GOVERNOR) {
              (resolvePartNumberSignal(fromP, "target_rpm", connections, componentsById) ?: fromP.governorTargetRpm)
                .coerceIn(5f, 300f)
            } else 0f
          val effectiveOutRpm =
            if (fromP.type == VehiclePartType.RPM_GOVERNOR) {
              min(rawSrcRpm, fromGovTarget)
            } else {
              rawSrcRpm * pulleyGear
            }
          val effectiveOutSupply =
            if (fromP.type == VehiclePartType.RPM_GOVERNOR) {
              min(rawSrcSupply, fromGovTarget)
            } else {
              rawSrcSupply * pulleyGear
            }

          if (fromP.type == VehiclePartType.FLYWHEEL &&
            (toP.type != VehiclePartType.CLUTCH || clutchEngaged[toP.id] == true)
          ) {
            loadedFlywheelIds.add(fromP.id)
          }

          val srcSpd = speedRatio[fromP.id] ?: 1f
          val srcTrq = torqueRatio[fromP.id] ?: 1f

          if (toP.type == VehiclePartType.FLYWHEEL) {
            incomingUpstreamForce[toP.id] = max(incomingUpstreamForce[toP.id] ?: 0f, effectiveOutRpm)
          }
          val toGovTarget =
            if (toP.type == VehiclePartType.RPM_GOVERNOR) {
              (resolvePartNumberSignal(toP, "target_rpm", connections, componentsById) ?: toP.governorTargetRpm)
                .coerceIn(5f, 300f)
            } else 0f
          val clampedRpm =
            if (toP.type == VehiclePartType.RPM_GOVERNOR) {
              min(effectiveOutRpm, toGovTarget)
            } else {
              effectiveOutRpm
            }
          val clampedSupply =
            if (toP.type == VehiclePartType.RPM_GOVERNOR) {
              min(effectiveOutSupply, toGovTarget)
            } else {
              effectiveOutSupply
            }
          val existingRpm = rpmMap[toP.id] ?: 0f
          if (clampedRpm > existingRpm || clampedSupply > (supply[toP.id] ?: 0f)) {
            supply[toP.id] = clampedSupply
            rpmMap[toP.id] = clampedRpm
            speedRatio[toP.id] = (srcSpd * pulleyGear).coerceIn(0.35f, 2.8f)
            torqueRatio[toP.id] = (srcTrq / pulleyGear).coerceIn(0.35f, 2.8f)
          }
        }
      }
    }

    // Update Flywheel stored kinetic speed & synchronized slow drain matching consumers
    for (p in parts) {
      if (p.type != VehiclePartType.FLYWHEEL) continue
      val upstream = incomingUpstreamForce[p.id] ?: 0f
      val sizeCap = (160f * (p.width * 0.5f).coerceIn(0.5f, 2.5f)).coerceAtMost(320f)
      val curE = flywheelEnergy[p.id] ?: 0f
      val hasActiveLoad = p.id in loadedFlywheelIds
      val nextE =
        if (upstream > 0.5f) {
          // Match incoming speed smoothly up to flywheel capacity
          val target = upstream.coerceAtMost(sizeCap)
          when {
            curE < target -> (curE + 62f * dt).coerceAtMost(target)
            curE > target -> (curE - 1.2f * dt).coerceAtLeast(target)
            else -> curE
          }
        } else {
          // V3.05: Drains slowly proportional to load so both stored speed and consumer speed drop in lockstep
          val decayRate = if (hasActiveLoad) 4.2f else 1.4f
          val cooled = (curE - decayRate * dt).coerceAtLeast(0f)
          if (cooled <= 0.05f) 0f else cooled
        }
      flywheelEnergy[p.id] = nextE
      val prevAng = prevFlywheelAngles[p.id] ?: 0f
      if (nextE > 0.05f) {
        val spinOmega = (2.4f + nextE * 0.22f).coerceIn(1.2f, 36f)
        flywheelAngles[p.id] = wrapAngleRad(prevAng + spinOmega * dt)
        // Synchronize flywheel output directly to its live stored speed
        supply[p.id] = nextE
        rpmMap[p.id] = nextE
        activeSources.add(p.id)
      } else {
        flywheelAngles[p.id] = prevAng
        if (upstream <= 0.5f) {
          supply[p.id] = 0f
          rpmMap[p.id] = 0f
        }
      }
    }

    return RotationalNetworkState(
      supplyByPart = supply,
      rpmByPart = rpmMap,
      speedRatioByPart = speedRatio,
      torqueRatioByPart = torqueRatio,
      clutchEngagedByPart = clutchEngaged,
      flywheelEnergy = flywheelEnergy,
      flywheelAnglesRad = flywheelAngles,
      activeSourceIds = activeSources,
    )
  }

  fun predictTrajectory(
    startX: Float,
    startY: Float,
    vx: Float,
    vy: Float,
    steps: Int = 8,
    stepSec: Float = 0.15f,
  ): List<Pair<Float, Float>> {
    val speedSq = vx * vx + vy * vy
    if (speedSq < 0.64f) return emptyList()
    val pts = ArrayList<Pair<Float, Float>>(steps)
    for (i in 1..steps) {
      val t = i * stepSec
      val px = startX + vx * t
      val py = startY + vy * t + 0.5f * GroundsTerrain.GRAVITY * t * t
      val gy = GroundsTerrain.terrainHeightAt(px)
      if (py <= gy) {
        pts.add(round3(px) to round3(gy))
        break
      }
      pts.add(round3(px) to round3(py))
    }
    return pts
  }

  fun createInitialBodies(clusters: List<BodyCluster>): List<RigidBodyState> {
    if (clusters.isEmpty()) return emptyList()
    val primary = clusters.first()
    val baselineBottomGridY = primary.massProps.maxBottomGridY
    val primaryCenterX = primary.massProps.comGridX

    return clusters.mapIndexed { idx, cluster ->
      val props = cluster.massProps
      val initComX = if (idx == 0) 0f else (props.comGridX - primaryCenterX)
      val groundAtX = GroundsTerrain.terrainHeightAt(initComX)
      val gridHeightAboveBaseline = (baselineBottomGridY - props.comGridY).coerceAtLeast(props.comLocalY)
      val initComY = groundAtX + gridHeightAboveBaseline
      RigidBodyState(
        bodyId = cluster.bodyId,
        partIds = cluster.parts.map { it.id },
        comX = initComX,
        comY = initComY,
        totalMass = round3(props.totalMass),
        totalWeight = round3(props.totalWeight),
        inertia = round3(props.inertia),
        comGridX = props.comGridX,
        comGridY = props.comGridY,
        isBalanced = true,
      )
    }
  }

  fun step(
    state: GroundsPhysicsState,
    clusters: List<BodyCluster>,
    connections: List<VehicleConnection>,
    components: List<CircuitComponent>,
    dtSec: Float,
    layer: GroundsLayer = state.layer,
    simTimeSec: Float = state.seaTimeSec,
    allParts: List<VehiclePart> = emptyList(),
    welds: List<VehicleWeld> = emptyList(),
    easyModeEnabled: Boolean = false,
    activeKeybindGroupKeys: Set<String> = emptySet(),
    pulleyConnections: List<PulleyConnection> = emptyList(),
    controlMode: VehicleControlMode = VehicleControlMode.STANDARD,
    pipeConnections: List<PipeConnection> = emptyList(),
  ): GroundsPhysicsState {
    if (clusters.isEmpty()) return GroundsPhysicsState(layer = layer, seaTimeSec = simTimeSec + dtSec)
    val effectiveMode =
      if (easyModeEnabled && controlMode == VehicleControlMode.STANDARD) VehicleControlMode.EASY
      else controlMode
    val totalDt = dtSec.coerceIn(0.004f, 0.055f)
    val nextTimeSec = simTimeSec + totalDt
    val subDt = totalDt / SUBSTEPS
    val componentsById =
      if (components.isEmpty()) emptyMap()
      else components.associateBy { it.id }

    // Prune expired calm-ocean ripples without extra list pass when empty
    val activeRipples =
      if (state.seaRipples.isEmpty()) {
        ArrayList(4)
      } else {
        val list = ArrayList<SeaRipple>(state.seaRipples.size)
        for (ripple in state.seaRipples) {
          val age = nextTimeSec - ripple.birthTimeSec
          if (age >= 0f && age * ripple.speed <= ripple.maxRadius + 3f) {
            list.add(ripple)
          }
        }
        list
      }

    // Check newly triggered Separator parts (rising edge from Logics wire OR V2.8 Seperator keybind)
    val allInputParts = allParts.ifEmpty { clusters.flatMap { it.parts } }
    val checkKeybinds = effectiveMode.keybindsEnabled && activeKeybindGroupKeys.isNotEmpty()
    val newlyTriggeredSeparators =
      allInputParts.filter { part ->
        part.type == VehiclePartType.SEPARATOR &&
          part.id !in state.triggeredSeparatorIds &&
          part.id !in state.brokenPartIds &&
          (
            resolveSeparatorTriggered(part, connections, componentsById) ||
              (part.isControllable && checkKeybinds && makeKeybindGroupKey(part.type, part.separatorKeybind) in activeKeybindGroupKeys)
          )
      }
    val nextTriggeredSeparators =
      if (newlyTriggeredSeparators.isNotEmpty()) {
        state.triggeredSeparatorIds + newlyTriggeredSeparators.map { it.id }
      } else {
        state.triggeredSeparatorIds
      }
    val nextSeveredWeldIds = HashSet<String>(state.severedWeldIds)
    val severedPairs =
      if (nextSeveredWeldIds.isEmpty()) emptySet()
      else {
        welds.asSequence()
          .filter { it.id in nextSeveredWeldIds }
          .map { if (it.partAId <= it.partBId) it.partAId to it.partBId else it.partBId to it.partAId }
          .toSet()
      }
    fun isSeveredPair(aId: String, bId: String): Boolean {
      if (severedPairs.isEmpty()) return false
      val key = if (aId <= bId) aId to bId else bId to aId
      return key in severedPairs
    }
    val activeWelds =
      if (nextSeveredWeldIds.isEmpty()) welds else welds.filterNot { it.id in nextSeveredWeldIds }
    val activePulleys =
      if (severedPairs.isEmpty()) pulleyConnections
      else pulleyConnections.filterNot { isSeveredPair(it.fromPartId, it.toPartId) }
    val activePipes =
      if (severedPairs.isEmpty()) pipeConnections
      else pipeConnections.filterNot { isSeveredPair(it.fromPartId, it.toPartId) }

    val effectiveClusters =
      if (newlyTriggeredSeparators.isNotEmpty()) {
        VehicleHitboxes.clusterParts(allInputParts, welds, nextTriggeredSeparators, nextSeveredWeldIds)
      } else {
        clusters
      }
    val didSplitFromSeparator = newlyTriggeredSeparators.isNotEmpty()

    val existingById = state.bodies.associateBy { it.bodyId }
    val primaryCluster = effectiveClusters.first()
    val baselineBottomGridY = primaryCluster.massProps.maxBottomGridY
    val primaryComGridX = primaryCluster.massProps.comGridX

    // Solve Rotational Power Network (Motors, Combustion Engines 2x, Clutches, Flywheels, Pulley ratios)
    val rotNet =
      solveRotationalNetwork(
        parts = allInputParts,
        pulleys = activePulleys,
        connections = connections,
        componentsById = componentsById,
        controlMode = effectiveMode,
        activeKeybindGroupKeys = activeKeybindGroupKeys,
        prevHeat = state.partHeat,
        prevFlywheelEnergy = state.flywheelEnergy,
        prevFlywheelAngles = state.flywheelAnglesRad,
        dt = totalDt,
      )

    fun secretMeltScale(partId: String, threshold: Float = 145f): Float {
      val h = state.partHeat[partId] ?: 0f
      if (h <= threshold) return 1f
      val over = ((h - threshold) / (threshold * 0.65f)).coerceIn(0f, 1f)
      return (1f - 0.72f * over).coerceIn(0.28f, 1f)
    }

    // V2.9 / V3.05: Resolve Valve, Flow Restrictor, Gas Output, Pneumatic Piston, Spring Loaded, and Servo Keybinds
    val nextValveOpen = HashMap<String, Boolean>(state.valveOpenByPart)
    val nextFlowPercent = HashMap<String, Float>(state.flowPercentByPart)
    val nextServoKeyTargets = HashMap<String, Float>(state.servoKeyTargetAnglesRad)
    val pistonRequestedIds = HashSet<String>()
    val pistonAttachedWeights = HashMap<String, Float>()
    val gasOutputRequestedIds = HashSet<String>()
    val springRequestedIds = HashSet<String>()

    for (cluster in effectiveClusters) {
      for (part in cluster.parts) {
        if (part.id in state.brokenPartIds) continue
        when (part.type) {
          VehiclePartType.VALVE -> {
            val wireSig = resolvePartBoolSignal(part, "open", connections, componentsById)
            val keyActive =
              part.isControllable &&
                checkKeybinds &&
                makeKeybindGroupKey(part.type, part.valveKeybind) in activeKeybindGroupKeys
            nextValveOpen[part.id] =
              when {
                wireSig != null -> wireSig
                keyActive -> !part.valveOpen
                else -> part.valveOpen
              }
          }
          VehiclePartType.FLOW_RESTRICTOR -> {
            val wireFlow = resolvePartNumberSignal(part, "flow", connections, componentsById)
            var curFlow = (wireFlow ?: nextFlowPercent[part.id] ?: part.flowPercent).coerceIn(0f, 100f)
            if (wireFlow == null && part.isControllable && checkKeybinds) {
              val inc = makeKeybindGroupKey(part.type, part.flowIncreaseKeybind) in activeKeybindGroupKeys
              val dec = makeKeybindGroupKey(part.type, part.flowDecreaseKeybind) in activeKeybindGroupKeys
              if (inc) curFlow = (curFlow + 60f * totalDt).coerceIn(0f, 100f)
              if (dec) curFlow = (curFlow - 60f * totalDt).coerceIn(0f, 100f)
            }
            nextFlowPercent[part.id] = round3(curFlow)
          }
          VehiclePartType.GAS_OUTPUT -> {
            // V3.06: Gas Output constantly vents whatever gas/pressure enters it (no control key)
            gasOutputRequestedIds.add(part.id)
          }
          VehiclePartType.PNEUMATIC_PISTON -> {
            val wireSig = resolvePartBoolSignal(part, "push", connections, componentsById)
            val keyActive =
              part.isControllable &&
                checkKeybinds &&
                makeKeybindGroupKey(part.type, part.pistonKeybind) in activeKeybindGroupKeys
            if (keyActive || wireSig == true) {
              pistonRequestedIds.add(part.id)
              val pMeta = cluster.pistonGroups.find { it.pistonPartId == part.id }
              val topGroupWeight =
                if (pMeta != null && pMeta.controlledPartIds.isNotEmpty()) {
                  cluster.parts
                    .filter { it.id in pMeta.controlledPartIds }
                    .sumOf { (it.mass * 22f).toDouble() }
                    .toFloat()
                } else {
                  cluster.parts
                    .filter { it.id != part.id && it.centerY <= part.centerY }
                    .sumOf { (it.mass * 22f).toDouble() }
                    .toFloat()
                }
              pistonAttachedWeights[part.id] = max(part.mass * 22f, topGroupWeight)
            }
          }
          VehiclePartType.SPRING_LOADED -> {
            val wireSig = resolvePartBoolSignal(part, "unload", connections, componentsById)
            val keyActive =
              part.isControllable &&
                checkKeybinds &&
                makeKeybindGroupKey(part.type, part.springKeybind) in activeKeybindGroupKeys
            if (keyActive || wireSig == true) {
              springRequestedIds.add(part.id)
            }
          }
          VehiclePartType.SERVO -> {
            if (part.isControllable && checkKeybinds) {
              val left = makeKeybindGroupKey(part.type, part.servoKeybindLeft) in activeKeybindGroupKeys
              val right = makeKeybindGroupKey(part.type, part.servoKeybindRight) in activeKeybindGroupKeys
              if (left || right) {
                val curTarget = nextServoKeyTargets[part.id] ?: state.servoAnglesRad[part.id] ?: 0f
                val stepRad = Math.toRadians((part.servoKeyAngleStep.coerceIn(15f, 180f) * 1.4f * totalDt).toDouble()).toFloat()
                val dir = (if (right) 1f else 0f) + (if (left) -1f else 0f)
                nextServoKeyTargets[part.id] = wrapAngleRad(curTarget + dir * stepRad)
              }
            }
          }
          else -> Unit
        }
      }
    }

    val primaryApproxY =
      state.bodies.firstOrNull()?.comY ?: state.vehicleY
    val gasRes =
      PressureEnclosedSolver.stepGasAndDepth(
        parts = allInputParts,
        pipes = activePipes,
        layer = layer,
        controlMode = effectiveMode,
        vehicleWorldY = primaryApproxY,
        dtSec = totalDt,
        currentAir = state.partAirStored,
        brokenPartIds = state.brokenPartIds,
        valveOpenByPart = nextValveOpen,
        pistonRequestedIds = pistonRequestedIds,
        pistonAttachedWeights = pistonAttachedWeights,
        previousEnclosedSpaces = state.enclosedSpaces,
        rotationalSupplyByPart = rotNet.supplyByPart,
        flowPercentInput = nextFlowPercent,
        gasOutputRequestedIds = gasOutputRequestedIds,
      )

    // Pre-resolve wheel, Tracks, Ionex, Propeller, and Servo commands once per tick
    val requiresRotation = effectiveMode.requiresRotationalForce
    val wheelCommands = HashMap<String, Pair<Float, Float>>() // partId -> (targetLinearSpeed, torque)
    val ionexCommands = HashMap<String, Pair<Float, Float>>() // partId -> (rawThrust, powerPct)
    val propellerCommands = HashMap<String, Float>() // partId -> signed effective thrust force
    val activeIonexThrust = LinkedHashMap<String, Float>()
    val servoTargets = HashMap<String, Float>()
    var hasAnyActiveIonex = false
    var hasAnyRadar = false

    for (cluster in effectiveClusters) {
      for (part in cluster.parts) {
        if (part.id in state.brokenPartIds) continue
        when (part.type) {
          VehiclePartType.WHEEL_2X2, VehiclePartType.TRACKS -> {
            val radius = (min(part.width, part.height).coerceIn(0.5f, 5f) * 0.5f)
            val rotSupply = rotNet.supplyByPart[part.id] ?: 0f
            val rotRpm = rotNet.rpmByPart[part.id] ?: rotSupply
            val hasRotInput = rotRpm > 0.5f || rotSupply > 0.5f
            if (requiresRotation && !hasRotInput) continue
            // V3.06: Speed directly tracks live rotational speed (RPM) 1:1 (60 RPM = 1.0x nominal speed)
            val rpmSpeedScale = if (hasRotInput) (rotRpm / 60f).coerceIn(0.05f, 4.0f) else 1f
            val trqMult =
              if (hasRotInput) {
                (rotNet.torqueRatioByPart[part.id] ?: 1f) * (rotRpm / 60f).coerceIn(0.35f, 3.0f)
              } else {
                1f
              }
            val meltMult = secretMeltScale(part.id, 145f)
            val revKey = if (part.type == VehiclePartType.TRACKS) part.trackReverseKeybind else part.wheelReverseKeybind
            val fwdKey = if (part.type == VehiclePartType.TRACKS) part.trackForwardKeybind else part.wheelForwardKeybind

            if (part.isControllable && checkKeybinds) {
              val revActive = makeKeybindGroupKey(part.type, revKey) in activeKeybindGroupKeys
              val fwdActive = makeKeybindGroupKey(part.type, fwdKey) in activeKeybindGroupKeys
              if (revActive || fwdActive) {
                val dir = (if (fwdActive) 1f else 0f) + (if (revActive) -1f else 0f)
                val baseFactor = if (part.type == VehiclePartType.TRACKS) 0.46f else 0.52f
                val linearTarget =
                  dir * part.wheelMaxSpeedPreset.coerceIn(5f, 140f) * baseFactor * sqrt(radius) * rpmSpeedScale * meltMult
                val torque = part.wheelTorquePreset.coerceIn(5f, 200f) * trqMult * meltMult
                wheelCommands[part.id] = linearTarget to torque
                continue
              }
            }
            if (connections.isNotEmpty()) {
              val spd = resolveWheelSpeedSignal(part, connections, componentsById)
              if (spd != null) {
                val baseFactor = if (part.type == VehiclePartType.TRACKS) 0.46f else 0.52f
                val linearTarget = spd.toFloat().coerceIn(-140f, 140f) * baseFactor * sqrt(radius) * rpmSpeedScale * meltMult
                val trqSig = resolveWheelTorqueSignal(part, connections, componentsById)
                val torque =
                  (trqSig?.toFloat() ?: part.wheelTorquePreset.coerceIn(5f, 200f)).coerceIn(0f, 320f) * trqMult * meltMult
                wheelCommands[part.id] = linearTarget to torque
              }
            }
          }
          VehiclePartType.IONEX -> {
            val rotSupply = rotNet.supplyByPart[part.id] ?: 0f
            val rotRpm = rotNet.rpmByPart[part.id] ?: rotSupply
            val hasRotInput = rotRpm > 0.5f || rotSupply > 0.5f
            if (requiresRotation && !hasRotInput) continue
            val rotScale = if (hasRotInput) (rotRpm / 60f).coerceIn(0.05f, 4.0f) else 1f
            if (part.isControllable && checkKeybinds && makeKeybindGroupKey(part.type, part.ionexKeybind) in activeKeybindGroupKeys) {
              val rawT = part.ionexThrustPreset.coerceIn(0f, 500f) * rotScale
              val pct = part.ionexPowerPreset.coerceIn(0f, 100f)
              ionexCommands[part.id] = rawT to pct
              val eff = rawT * (pct / 100f)
              if (eff > 0.01f) {
                activeIonexThrust[part.id] = round3(eff)
                hasAnyActiveIonex = true
              }
              continue
            }
            if (connections.isNotEmpty()) {
              val tp = resolveIonexThrustPower(part, connections, componentsById)
              val scaled = (tp.first * rotScale) to tp.second
              ionexCommands[part.id] = scaled
              val eff = max(0f, scaled.first) * (scaled.second.coerceIn(0f, 100f) / 100f)
              if (eff > 0.01f) {
                activeIonexThrust[part.id] = round3(eff)
                hasAnyActiveIonex = true
              }
            }
          }
          VehiclePartType.PROPELLER -> {
            val rotSupply = rotNet.supplyByPart[part.id] ?: 0f
            val rotRpm = rotNet.rpmByPart[part.id] ?: rotSupply
            val hasRotInput = rotRpm > 0.5f || rotSupply > 0.5f
            if (requiresRotation && !hasRotInput) continue
            val rotScale = if (hasRotInput) (rotRpm / 60f).coerceIn(0.05f, 4.0f) else 1f
            if (part.isControllable && checkKeybinds) {
              val aActive = makeKeybindGroupKey(part.type, part.propellerKeybindA) in activeKeybindGroupKeys
              val bActive = makeKeybindGroupKey(part.type, part.propellerKeybindB) in activeKeybindGroupKeys
              if (aActive || bActive) {
                val dir = (if (aActive) 1f else 0f) + (if (bActive) -1f else 0f)
                val eff = dir * part.propellerThrustPreset.coerceIn(0f, 500f) *
                  (part.propellerPowerPreset.coerceIn(0f, 100f) / 100f) * rotScale * 4.35f
                if (abs(eff) > 0.01f) {
                  propellerCommands[part.id] = eff
                }
                continue
              }
            }
            if (connections.isNotEmpty()) {
              val thrustConn =
                connections.lastOrNull {
                  it.direction == VehicleConnectionDirection.LOGICS_TO_VEHICLE &&
                    it.toVehiclePartId == part.id &&
                    it.toInputId == "thrust"
                }
              val powerConn =
                connections.lastOrNull {
                  it.direction == VehicleConnectionDirection.LOGICS_TO_VEHICLE &&
                    it.toVehiclePartId == part.id &&
                    it.toInputId == "power"
                }
              val rawT =
                thrustConn?.let { conn ->
                  val src = componentsById[conn.fromComponentId]?.runtime?.outputs?.get(conn.fromPortId)
                  when (src) {
                    is com.example.circuit.model.SignalValue.NumberVal ->
                      if (src.value.isNaN() || src.value.isInfinite()) 0f else src.value.toFloat().coerceIn(-1000f, 1000f)
                    is com.example.circuit.model.SignalValue.BoolVal -> if (src.value) part.propellerThrustPreset else 0f
                    else -> 0f
                  }
                } ?: 0f
              val pct =
                powerConn?.let { conn ->
                  val src = componentsById[conn.fromComponentId]?.runtime?.outputs?.get(conn.fromPortId)
                  when (src) {
                    is com.example.circuit.model.SignalValue.NumberVal ->
                      if (src.value.isNaN() || src.value.isInfinite()) 0f else src.value.toFloat().coerceIn(0f, 100f)
                    is com.example.circuit.model.SignalValue.BoolVal -> if (src.value) 100f else 0f
                    else -> 0f
                  }
                } ?: if (thrustConn != null) 100f else 0f
              val eff = rawT * (pct / 100f) * rotScale * 4.35f
              if (abs(eff) > 0.01f) {
                propellerCommands[part.id] = eff
              }
            }
          }
          VehiclePartType.RADAR,
          VehiclePartType.HEAT_SEEKER_RADAR,
          -> hasAnyRadar = true
          else -> Unit
        }
      }
      for (meta in cluster.servoGroups) {
        val servoPart = cluster.parts.find { it.id == meta.servoPartId } ?: continue
        val hasAngleWire =
          connections.any {
            it.direction == VehicleConnectionDirection.LOGICS_TO_VEHICLE &&
              it.toVehiclePartId == meta.servoPartId &&
              it.toInputId == "angle"
          }
        if (hasAngleWire) {
          servoTargets[meta.servoPartId] = resolveServoAngleSignal(servoPart, connections, componentsById)
        } else {
          nextServoKeyTargets[meta.servoPartId]?.let { servoTargets[meta.servoPartId] = it }
        }
      }
    }

    val bodies =
      effectiveClusters.mapIndexed { idx, cluster ->
        val prevExact = existingById[cluster.bodyId]
        val prev =
          prevExact
            ?: if (didSplitFromSeparator) {
              val cIds = cluster.parts.map { it.id }.toSet()
              state.bodies.maxByOrNull { ob -> ob.partIds.count { it in cIds } }
                ?.takeIf { ob -> ob.partIds.any { it in cIds } }
            } else {
              null
            }
        val props = cluster.massProps
        val initialServos = HashMap<String, ServoGroupState>()
        val initialServoOmegas = HashMap<String, Float>()
        for (meta in cluster.servoGroups) {
          val prevServo = prev?.servoStates?.get(meta.servoPartId)
          val target = servoTargets[meta.servoPartId] ?: 0f
          initialServos[meta.servoPartId] =
            ServoGroupState(
              servoPartId = meta.servoPartId,
              controlledPartIds = meta.controlledPartIds,
              currentAngleRad = sanitize(prevServo?.currentAngleRad ?: state.servoAnglesRad[meta.servoPartId] ?: 0f),
              targetAngleRad = target,
              invalidSplitPartIds = meta.invalidSplitPartIds,
            )
          initialServoOmegas[meta.servoPartId] =
            sanitize(prev?.servoAngularVelocity?.get(meta.servoPartId) ?: state.servoAngularVelocity[meta.servoPartId] ?: 0f)
        }
        val initialRevoluteAng = HashMap<String, Float>()
        val initialRevoluteVel = HashMap<String, Float>()
        for (rm in cluster.revoluteGroups) {
          initialRevoluteAng[rm.servoPartId] =
            sanitize(prev?.revoluteAnglesRad?.get(rm.servoPartId) ?: state.revoluteAnglesRad[rm.servoPartId] ?: 0f)
          initialRevoluteVel[rm.servoPartId] =
            sanitize(prev?.revoluteAngularVel?.get(rm.servoPartId) ?: 0f)
        }
        val initialPrismaticOff = HashMap<String, Float>()
        val initialPrismaticVel = HashMap<String, Float>()
        for (pm in cluster.prismaticGroups) {
          initialPrismaticOff[pm.jointPartId] =
            sanitize(prev?.prismaticOffsets?.get(pm.jointPartId) ?: state.prismaticOffsets[pm.jointPartId] ?: 0f)
              .coerceIn(-pm.maxStroke, pm.maxStroke)
          initialPrismaticVel[pm.jointPartId] =
            sanitize(prev?.prismaticVelocities?.get(pm.jointPartId) ?: 0f)
        }
        val initialPistonExt = HashMap<String, Float>()
        for (pst in cluster.pistonGroups) {
          initialPistonExt[pst.pistonPartId] =
            sanitize(state.pistonExtensions[pst.pistonPartId] ?: 0f).coerceIn(0f, 6f)
        }
        val initialCasterFlip = HashMap<String, Float>()
        val bodyFlywheel = HashMap<String, Float>()
        val bodyFlywheelAngles = HashMap<String, Float>()
        val bodyPropAngles = HashMap<String, Float>()
        val bodyPropVel = HashMap<String, Float>()
        val bodyRotSupply = HashMap<String, Float>()

        val initialHeat = HashMap<String, Float>(cluster.parts.size)
        for (part in cluster.parts) {
          val prevH = prev?.partHeat?.get(part.id) ?: state.partHeat[part.id] ?: 0f
          initialHeat[part.id] = sanitize(prevH).coerceIn(0f, MAX_PART_HEAT)
          if (part.type == VehiclePartType.CASTER) {
            initialCasterFlip[part.id] = prev?.casterFlipDir?.get(part.id) ?: state.casterFlipDir[part.id] ?: 1f
          }
          rotNet.flywheelEnergy[part.id]?.let { bodyFlywheel[part.id] = it }
          rotNet.flywheelAnglesRad[part.id]?.let { bodyFlywheelAngles[part.id] = sanitize(it) }
          if (part.type == VehiclePartType.PROPELLER) {
            bodyPropAngles[part.id] =
              sanitize(prev?.propellerAnglesRad?.get(part.id) ?: state.propellerAnglesRad[part.id] ?: 0f)
            bodyPropVel[part.id] = sanitize(prev?.propellerAngularVel?.get(part.id) ?: 0f)
          }
          rotNet.supplyByPart[part.id]?.let { bodyRotSupply[part.id] = it }
        }

        var wheelCount = 0
        var wheelWidthSum = 0f
        var bodyHasSuspension = false
        var bodyHasIonex = false
        var bodyHasPropeller = false
        for (p in cluster.parts) {
          when (p.type) {
            VehiclePartType.WHEEL_2X2, VehiclePartType.TRACKS, VehiclePartType.CASTER -> {
              wheelCount++
              wheelWidthSum += min(p.width, p.height)
            }
            VehiclePartType.SUSPENSION -> bodyHasSuspension = true
            VehiclePartType.IONEX -> bodyHasIonex = true
            VehiclePartType.PROPELLER -> bodyHasPropeller = true
            else -> Unit
          }
        }
        val bodyAvgWheelR =
          if (wheelCount > 0) ((wheelWidthSum / wheelCount).coerceAtLeast(0.6f) * 0.5f) else 0.5f

        if (prev != null && prevExact != null) {
          val pVx = sanitize(prev.vx)
          val pVy = sanitize(prev.vy)
          MutableBody(
            cluster = cluster,
            comX = sanitize(prev.comX),
            comY =
              sanitize(
                prev.comY,
                (if (layer == GroundsLayer.SEA) GroundsTerrain.SEA_SURFACE_Y else GroundsTerrain.terrainHeightAt(prev.comX)) + props.comLocalY,
              ),
            vx = pVx,
            vy = pVy,
            prevVx = pVx,
            prevVy = pVy,
            angleRad = sanitize(prev.angleRad),
            angularVelocity = sanitize(prev.angularVelocity),
            wheelAngleRad = sanitize(prev.wheelAngleRad),
            servoStates = initialServos,
            servoAngularVelocity = initialServoOmegas,
            revoluteAnglesRad = initialRevoluteAng,
            revoluteAngularVel = initialRevoluteVel,
            prismaticOffsets = initialPrismaticOff,
            prismaticVelocities = initialPrismaticVel,
            pistonExtensions = initialPistonExt,
            casterFlipDir = initialCasterFlip,
            flywheelEnergy = bodyFlywheel,
            flywheelAnglesRad = bodyFlywheelAngles,
            propellerAnglesRad = bodyPropAngles,
            propellerAngularVel = bodyPropVel,
            rotationalSupplyByPart = bodyRotSupply,
            partHeat = initialHeat,
            hasWheels = wheelCount > 0,
            avgWheelRadius = bodyAvgWheelR,
            hasSuspension = bodyHasSuspension,
            hasIonex = bodyHasIonex,
            hasPropeller = bodyHasPropeller,
          )
        } else if (prev != null) {
          // Inherit world pose & velocities when splitting off from a parent body via Separator
          val dLocalX = props.comGridX - prev.comGridX
          val dLocalY = prev.comGridY - props.comGridY
          val cosP = cos(prev.angleRad)
          val sinP = sin(prev.angleRad)
          val rx = dLocalX * cosP - dLocalY * sinP
          val ry = dLocalX * sinP + dLocalY * cosP
          val pOmega = sanitize(prev.angularVelocity)
          val sVx = sanitize(prev.vx) - pOmega * ry
          val sVy = sanitize(prev.vy) + pOmega * rx
          MutableBody(
            cluster = cluster,
            comX = sanitize(prev.comX) + rx,
            comY = sanitize(prev.comY) + ry,
            vx = sVx,
            vy = sVy,
            prevVx = sVx,
            prevVy = sVy,
            angleRad = sanitize(prev.angleRad),
            angularVelocity = pOmega,
            wheelAngleRad = sanitize(prev.wheelAngleRad),
            servoStates = initialServos,
            servoAngularVelocity = initialServoOmegas,
            revoluteAnglesRad = initialRevoluteAng,
            revoluteAngularVel = initialRevoluteVel,
            prismaticOffsets = initialPrismaticOff,
            prismaticVelocities = initialPrismaticVel,
            pistonExtensions = initialPistonExt,
            casterFlipDir = initialCasterFlip,
            flywheelEnergy = bodyFlywheel,
            flywheelAnglesRad = bodyFlywheelAngles,
            propellerAnglesRad = bodyPropAngles,
            propellerAngularVel = bodyPropVel,
            rotationalSupplyByPart = bodyRotSupply,
            partHeat = initialHeat,
            hasWheels = wheelCount > 0,
            avgWheelRadius = bodyAvgWheelR,
            hasSuspension = bodyHasSuspension,
            hasIonex = bodyHasIonex,
            hasPropeller = bodyHasPropeller,
          )
        } else {
          val initComX =
            if (idx == 0 && state.bodies.isEmpty() && abs(state.vehicleX) > 0.001f) state.vehicleX
            else if (idx == 0) 0f
            else (props.comGridX - primaryComGridX)
          val groundY =
            if (layer == GroundsLayer.SEA) GroundsTerrain.SEA_SURFACE_Y + 0.5f
            else GroundsTerrain.terrainHeightAt(initComX)
          val heightAboveBase = (baselineBottomGridY - props.comGridY).coerceAtLeast(props.comLocalY)
          val initComY =
            if (idx == 0 && state.bodies.isEmpty() && abs(state.vehicleY) > 0.001f)
              state.vehicleY + props.comLocalY
            else groundY + heightAboveBase
          val initVx = if (idx == 0 && state.bodies.isEmpty()) sanitize(state.vx) else 0f
          val initVy = if (idx == 0 && state.bodies.isEmpty()) sanitize(state.vy) else 0f
          MutableBody(
            cluster = cluster,
            comX = initComX,
            comY = initComY,
            vx = initVx,
            vy = initVy,
            prevVx = initVx,
            prevVy = initVy,
            angleRad = if (idx == 0 && state.bodies.isEmpty()) sanitize(state.angleRad) else 0f,
            angularVelocity = if (idx == 0 && state.bodies.isEmpty()) sanitize(state.angularVelocity) else 0f,
            wheelAngleRad = if (idx == 0 && state.bodies.isEmpty()) sanitize(state.wheelAngleRad) else 0f,
            servoStates = initialServos,
            servoAngularVelocity = initialServoOmegas,
            revoluteAnglesRad = initialRevoluteAng,
            revoluteAngularVel = initialRevoluteVel,
            prismaticOffsets = initialPrismaticOff,
            prismaticVelocities = initialPrismaticVel,
            pistonExtensions = initialPistonExt,
            casterFlipDir = initialCasterFlip,
            flywheelEnergy = bodyFlywheel,
            flywheelAnglesRad = bodyFlywheelAngles,
            propellerAnglesRad = bodyPropAngles,
            propellerAngularVel = bodyPropVel,
            rotationalSupplyByPart = bodyRotSupply,
            partHeat = initialHeat,
            hasWheels = wheelCount > 0,
            avgWheelRadius = bodyAvgWheelR,
            hasSuspension = bodyHasSuspension,
            hasIonex = bodyHasIonex,
            hasPropeller = bodyHasPropeller,
          )
        }
      }

    // Apply equal-and-opposite separation impulses for newly triggered Separators
    if (newlyTriggeredSeparators.isNotEmpty()) {
      applySeparatorImpulses(bodies, newlyTriggeredSeparators)
    }

    // Age & prune existing VFX particles
    val nextParticles = ArrayList<GroundsVfxParticle>(min(state.vfxParticles.size + 16, MAX_VFX_PARTICLES + 16))
    for (p in state.vfxParticles) {
      val nextAge = p.ageSec + totalDt
      if (nextAge >= p.maxAgeSec) continue
      val nextVx =
        when (p.kind) {
          GroundsParticleKind.ION_TRAIL -> p.vx * (1f - 1.4f * totalDt).coerceIn(0f, 1f)
          GroundsParticleKind.STEAM -> p.vx * (1f - 0.8f * totalDt).coerceIn(0f, 1f)
          GroundsParticleKind.BUBBLE -> p.vx * (1f - 1.8f * totalDt).coerceIn(0f, 1f)
          GroundsParticleKind.EXPLOSION -> p.vx * (1f - 2.4f * totalDt).coerceIn(0f, 1f)
          GroundsParticleKind.DEBRIS -> p.vx * (1f - 0.45f * totalDt).coerceIn(0f, 1f)
          GroundsParticleKind.SPRING_BURST -> p.vx * (1f - 2.0f * totalDt).coerceIn(0f, 1f)
          GroundsParticleKind.AIR_POP -> p.vx * (1f - 2.2f * totalDt).coerceIn(0f, 1f)
        }
      val nextVy =
        when (p.kind) {
          GroundsParticleKind.ION_TRAIL -> p.vy * (1f - 1.4f * totalDt).coerceIn(0f, 1f)
          GroundsParticleKind.STEAM -> p.vy + 1.8f * totalDt
          GroundsParticleKind.BUBBLE -> min(p.vy + 3.2f * totalDt, 4.8f)
          GroundsParticleKind.EXPLOSION -> p.vy + 1.2f * totalDt
          GroundsParticleKind.DEBRIS -> p.vy + GroundsTerrain.GRAVITY * 0.65f * totalDt
          GroundsParticleKind.SPRING_BURST -> p.vy * (1f - 2.0f * totalDt).coerceIn(0f, 1f)
          GroundsParticleKind.AIR_POP -> p.vy + 2.4f * totalDt
        }
      var nextX = p.x + nextVx * totalDt
      var nextY = p.y + nextVy * totalDt
      var finalVx = nextVx
      var finalVy = nextVy
      // V3.07: Ionex thrust smoke collides, bounces, and deflects horizontally off the ground
      if (p.kind == GroundsParticleKind.ION_TRAIL && layer == GroundsLayer.INGROUNDS) {
        val groundY = GroundsTerrain.terrainHeightAt(nextX)
        val halfR = p.radius * 0.5f
        if (nextY - halfR <= groundY) {
          nextY = groundY + halfR
          finalVy = abs(nextVy) * 0.38f + 0.35f
          finalVx = nextVx * 1.18f
        }
      }
      if (p.kind == GroundsParticleKind.BUBBLE && layer == GroundsLayer.SEA) {
        val surfaceAt = GroundsTerrain.seaWaveHeightAt(nextX, nextTimeSec, activeRipples)
        if (nextY >= surfaceAt) continue
      }
      val nextRadius =
        when (p.kind) {
          GroundsParticleKind.ION_TRAIL -> (p.radius * (1f - 0.65f * totalDt)).coerceAtLeast(0.06f)
          GroundsParticleKind.STEAM -> p.radius + 0.55f * totalDt
          GroundsParticleKind.BUBBLE -> p.radius
          GroundsParticleKind.EXPLOSION -> p.radius + 4.8f * totalDt
          GroundsParticleKind.DEBRIS -> (p.radius * (1f - 0.25f * totalDt)).coerceAtLeast(0.08f)
          GroundsParticleKind.SPRING_BURST -> (p.radius * (1f - 0.7f * totalDt)).coerceAtLeast(0.08f)
          GroundsParticleKind.AIR_POP -> p.radius + 1.8f * totalDt
        }
      nextParticles.add(
        p.copy(
          x = nextX,
          y = nextY,
          vx = finalVx,
          vy = finalVy,
          ageSec = nextAge,
          radius = nextRadius,
        ),
      )
    }
    val nextLastBubbleEmit = HashMap<String, Float>(state.lastBubbleEmitTime)

    // Track previous submerged fraction for splash ripple detection
    val prevSubmergedByBody = HashMap<String, Float>(state.bodies.size)
    for (ob in state.bodies) prevSubmergedByBody[ob.bodyId] = ob.submergedRatio

    // Substepped rigid-body integration, dynamic Servo actuation (hidden anti-noclip), terrain contacts & body-vs-body collisions
    val contacts = ArrayList<ContactPoint>(32)
    val bodyContacts = ArrayList<BodyContact>(24)
    val internalContacts = ArrayList<BodyContact>(12)
    repeat(SUBSTEPS) {
      for (i in bodies.indices) {
        val body = bodies[i]
        stepDynamicServosSubstep(body, i, subDt, internalContacts)
        stepDynamicRevoluteSubstep(body, i, subDt, internalContacts)
        stepDynamicPrismaticSubstep(body, subDt)
        stepBodyTerrainSubstep(
          body = body,
          bodyIdx = i,
          wheelCommands = wheelCommands,
          ionexCommands = ionexCommands,
          propellerCommands = propellerCommands,
          gasOutputThrusts = gasRes.gasOutputThrustByPart,
          enclosedSpaces = gasRes.enclosedSpaces,
          dt = subDt,
          contacts = contacts,
          layer = layer,
          timeSec = nextTimeSec,
          activeRipples = activeRipples,
        )
      }
      if (bodies.size >= 2) {
        resolveBodyVsBodyCollisions(bodies, bodyContacts)
      }
    }

    // Refresh final world shapes once per tick for accurate Radar / Heat Seeker Radar scanning, Ionex VFX & telemetry
    for (i in bodies.indices) {
      val b = bodies[i]
      refreshWorldShapes(b, i)
      // V2.85: Update Propeller spin kinematics (extends/retracts blade simulation in UI)
      if (b.hasPropeller) {
        for (part in b.cluster.parts) {
          if (part.type != VehiclePartType.PROPELLER) continue
          val cmd = propellerCommands[part.id]
          val rotSupply = rotNet.supplyByPart[part.id] ?: 0f
          val prevOmega = b.propellerAngularVel[part.id] ?: 0f
          val nextOmega =
            when {
              cmd != null && abs(cmd) > 0.01f -> {
                val dir = if (cmd >= 0f) 1f else -1f
                val targetOmega = dir * (12f + abs(cmd) * 0.14f).coerceIn(12f, 38f)
                prevOmega + (targetOmega - prevOmega) * (6.5f * totalDt).coerceIn(0f, 1f)
              }
              rotSupply > 0.5f -> {
                val targetOmega = (rotSupply * 0.14f).coerceIn(3f, 15f)
                prevOmega + (targetOmega - prevOmega) * (4.0f * totalDt).coerceIn(0f, 1f)
              }
              else -> prevOmega * (1f - 2.6f * totalDt).coerceIn(0f, 1f)
            }.let { if (abs(it) < 0.03f) 0f else it }
          val prevAng = b.propellerAnglesRad[part.id] ?: 0f
          b.propellerAngularVel[part.id] = nextOmega
          b.propellerAnglesRad[part.id] = wrapAngleRad(prevAng + nextOmega * totalDt)
        }
      }
    }

    // Emit calm-ocean splash/wake ripples & Ionex blue trail / underwater steam & evenly spaced bubble VFX
    if (layer == GroundsLayer.SEA || hasAnyActiveIonex) {
      emitOceanRipplesAndIonexVfx(
        bodies = bodies,
        ionexCommands = ionexCommands,
        layer = layer,
        timeSec = nextTimeSec,
        activeRipples = activeRipples,
        prevSubmergedByBody = prevSubmergedByBody,
        particles = nextParticles,
        lastBubbleEmitTime = nextLastBubbleEmit,
      )
    }
    while (activeRipples.size > MAX_SEA_RIPPLES) {
      activeRipples.removeAt(0)
    }
    if (nextParticles.size > MAX_VFX_PARTICLES) {
      val dropCount = nextParticles.size - MAX_VFX_PARTICLES
      nextParticles.subList(0, dropCount).clear()
    }

    // V2.9: Pneumatic Piston extension, Spring Loaded 1->2 block unload impulse & fling,
    // Durability wear (impact + hydrostatic depth pressure), Overpressure pops, & TNT detonation
    val nextPistonExtensions = HashMap<String, Float>(state.pistonExtensions)
    val nextSpringUnloaded = HashSet<String>(state.springUnloadedIds)
    val nextSpringExtensions = HashMap<String, Float>(state.springExtensions)
    val nextDurability = HashMap<String, Float>(state.partDurability)
    val nextBroken = HashSet<String>(state.brokenPartIds)
    val nextExplodedTnt = HashSet<String>(state.explodedTntIds)
    val nextBlastEvents =
      state.blastEvents.filter { (nextTimeSec - it.birthTimeSec) < 1.25f }.toMutableList()

    val nextPressurePockets =
      PressureEnclosedSolver.stepHiddenPressurePockets(state.hiddenPressurePockets, totalDt)

    // Initialize durability for any newly seen parts
    for (p in allInputParts) {
      if (p.id !in nextDurability) nextDurability[p.id] = p.durability
    }
    // Overpressure pops from Air Bag / Air Tank -> Gas released creates invisible liquidic Pressure
    for (popId in gasRes.poppedPartIds) {
      if (popId !in nextBroken) {
        nextBroken.add(popId)
        nextDurability[popId] = 0f
        val poppedPart = allInputParts.find { it.id == popId }
        val pos =
          bodies.firstNotNullOfOrNull { b -> b.worldShapes.find { it.part.id == popId }?.center }
        if (pos != null) {
          val gasQty =
            (state.partAirStored[popId] ?: gasRes.partAirStored[popId] ?: (poppedPart?.airCapacity ?: 25f) * 0.5f)
              .coerceAtLeast(10f)
          val popScale = if (poppedPart?.type == VehiclePartType.AIR_BAG) 1.45f else 1.25f
          PressureEnclosedSolver.addHiddenPressurePocket(
            nextPressurePockets,
            HiddenPressurePocket(
              x = pos.x,
              y = pos.y,
              pressurePsu = gasQty * popScale * PressureEnclosedSolver.PRESSURE_LIQUID_THICKNESS,
              radius = (3.5f + sqrt(gasQty) * 0.25f).coerceIn(3.5f, 18f),
              gasSourceQty = gasQty,
              ageSec = 0f,
              maxAgeSec = 2.8f,
            ),
          )
          for (k in 0 until 6) {
            val ang = (k / 6f) * TWO_PI
            nextParticles.add(
              GroundsVfxParticle(
                kind = GroundsParticleKind.AIR_POP,
                x = pos.x,
                y = pos.y,
                vx = cos(ang) * 4.5f,
                vy = sin(ang) * 4.5f + 1.5f,
                ageSec = 0f,
                maxAgeSec = 0.55f,
                radius = 0.35f,
              ),
            )
          }
        }
      }
    }

    // Active Gas Output vents create localized invisible Pressure pockets behind nozzles
    for ((outId, gThrust) in gasRes.gasOutputThrustByPart) {
      if (gThrust <= 1f) continue
      val found =
        bodies.firstNotNullOfOrNull { b -> b.worldShapes.find { it.part.id == outId } } ?: continue
      val topGrid = VehicleHitboxes.partTopDirectionGridDeg(found.part.effectiveRotationDeg)
      val cosE = cos(found.effectiveAngleRad)
      val sinE = sin(found.effectiveAngleRad)
      val fwdX = topGrid.x * cosE - (-topGrid.y) * sinE
      val fwdY = topGrid.x * sinE + (-topGrid.y) * cosE
      PressureEnclosedSolver.addHiddenPressurePocket(
        nextPressurePockets,
        HiddenPressurePocket(
          x = found.center.x - fwdX * (found.part.height * 0.85f),
          y = found.center.y - fwdY * (found.part.height * 0.85f),
          pressurePsu = (gThrust * 0.22f * PressureEnclosedSolver.PRESSURE_LIQUID_THICKNESS).coerceIn(6f, 220f),
          radius = 2.6f,
          gasSourceQty = gThrust * totalDt,
          ageSec = 0f,
          maxAgeSec = 0.45f,
        ),
      )
    }

    // Pneumatic Piston smooth extension (pushes welded parts to designated height)
    for (body in bodies) {
      for (ws in body.worldShapes) {
        val part = ws.part
        if (part.id in nextBroken) continue
        if (part.type == VehiclePartType.PNEUMATIC_PISTON) {
          val curExt = nextPistonExtensions[part.id] ?: 0f
          val target =
            if (part.id in pistonRequestedIds && gasRes.pistonHasAir[part.id] == true) {
              part.pistonTargetHeight.coerceIn(0.5f, 6f)
            } else {
              0f
            }
          val speedScale = gasRes.pistonSpeedScaleByPart[part.id] ?: 1f
          val speed = 6.5f * speedScale * totalDt
          val nextExt =
            when {
              curExt < target -> min(target, curExt + speed)
              curExt > target -> max(target, curExt - speed)
              else -> curExt
            }
          nextPistonExtensions[part.id] = round3(nextExt)
          body.pistonExtensions[part.id] = round3(nextExt)
        } else if (part.type == VehiclePartType.SPRING_LOADED) {
          if (part.id in springRequestedIds && part.id !in nextSpringUnloaded) {
            nextSpringUnloaded.add(part.id)
            nextSpringExtensions[part.id] = 1f
            // Arrow points in the part's rotated top direction (grid Y-down -> world Y-up)
            val topGrid = VehicleHitboxes.partTopDirectionGridDeg(part.effectiveRotationDeg)
            val cosE = cos(ws.effectiveAngleRad)
            val sinE = sin(ws.effectiveAngleRad)
            val dirX = topGrid.x * cosE - (-topGrid.y) * sinE
            val dirY = topGrid.x * sinE + (-topGrid.y) * cosE
            val flingImpulse = 26f
            // Recoil on owning body and fling any other body in front of the spring arrow
            body.vx -= dirX * (flingImpulse * 0.45f) * body.invMass
            body.vy -= dirY * (flingImpulse * 0.45f) * body.invMass
            for (other in bodies) {
              if (other === body) continue
              val dx = other.comX - ws.center.x
              val dy = other.comY - ws.center.y
              val dist = hypot(dx, dy)
              if (dist < 4.5f) {
                val dot = (dx * dirX + dy * dirY) / dist.coerceAtLeast(0.05f)
                if (dot > -0.2f) {
                  val mult = (1f - dist / 4.5f).coerceIn(0.3f, 1f)
                  other.vx += dirX * flingImpulse * 1.4f * mult * other.invMass
                  other.vy += dirY * flingImpulse * 1.4f * mult * other.invMass
                }
              }
            }
            for (k in 0 until 5) {
              nextParticles.add(
                GroundsVfxParticle(
                  kind = GroundsParticleKind.SPRING_BURST,
                  x = ws.center.x + dirX * 0.8f,
                  y = ws.center.y + dirY * 0.8f,
                  vx = dirX * (5f + k * 1.2f) + (k - 2) * 0.9f,
                  vy = dirY * (5f + k * 1.2f) + 0.6f,
                  ageSec = 0f,
                  maxAgeSec = 0.42f,
                  radius = 0.24f,
                ),
              )
            }
          }
        }
      }
    }

    fun localHiddenPressureAt(x: Float, y: Float): Float {
      if (nextPressurePockets.isEmpty()) return 0f
      var sum = 0f
      for (pocket in nextPressurePockets) {
        val d = hypot(x - pocket.x, y - pocket.y)
        if (d < pocket.radius) {
          val falloff = (1f - d / pocket.radius).coerceIn(0f, 1f)
          sum += pocket.pressurePsu * falloff
        }
      }
      return sum
    }

    // Impact durability wear, hydrostatic crush damage, & TNT / Gunpowder detonation check
    val tntToDetonate = mutableListOf<Triple<VehiclePart, Vec2f, MutableBody>>()
    for (body in bodies) {
      val dv = hypot(body.vx - body.prevVx, body.vy - body.prevVy)
      for (ws in body.worldShapes) {
        val part = ws.part
        if (part.id in nextBroken) continue
        var dur = nextDurability[part.id] ?: part.durability
        // High impact damage
        if (dv > 14f) {
          val dmg = (dv - 14f) * 1.15f
          dur = (dur - dmg).coerceAtLeast(0f)
        }
        // Ocean hydrostatic pressure depth damage
        if (layer == GroundsLayer.SEA) {
          val partWaterPsu = GroundsTerrain.waterPressurePsuAt(ws.center.y)
          if (partWaterPsu > part.durability * 1.35f) {
            val excess = partWaterPsu - part.durability * 1.35f
            dur = (dur - excess * 0.12f * totalDt).coerceAtLeast(0f)
          }
        }
        nextDurability[part.id] = round3(dur)
        val localPsu =
          localHiddenPressureAt(ws.center.x, ws.center.y) +
            if (layer == GroundsLayer.SEA) GroundsTerrain.waterPressurePsuAt(ws.center.y) else 0f
        if (part.type == VehiclePartType.TNT && part.id !in nextExplodedTnt) {
          val wireTrigger = resolvePartBoolSignal(part, "detonate", connections, componentsById) == true
          val pressureTrigger = localPsu >= part.durability * 1.15f
          val forceTrigger = dv >= 14f
          if (wireTrigger || forceTrigger || pressureTrigger || dur <= 0f) {
            tntToDetonate.add(Triple(part, ws.center, body))
          }
        } else if (part.type == VehiclePartType.GUNPOWDER && part.id !in nextExplodedTnt) {
          val wireTrigger = resolvePartBoolSignal(part, "ignite", connections, componentsById) == true
          val pressureTrigger = localPsu >= part.durability * 0.9f
          val forceTrigger = dv >= 11f
          if (wireTrigger || forceTrigger || pressureTrigger || dur <= 0f) {
            tntToDetonate.add(Triple(part, ws.center, body))
          }
        } else if (dur <= 0f) {
          nextBroken.add(part.id)
        }
      }
    }

    // Execute TNT & Gunpowder blasts (Gunpowder: 0.5x TNT damage, MORE pressure * Compressed 1..5)
    for ((explosive, center, _) in tntToDetonate) {
      if (explosive.id in nextExplodedTnt) continue
      nextExplodedTnt.add(explosive.id)
      nextBroken.add(explosive.id)
      nextDurability[explosive.id] = 0f
      val isGunpowder = explosive.type == VehiclePartType.GUNPOWDER
      val compressed = if (isGunpowder) explosive.gunpowderCompressed.coerceIn(1, 5) else 1
      val rawRange = explosive.tntRange.coerceIn(1f, 24f)
      val rawForce = explosive.tntForce.coerceIn(10f, 3000f)
      val rawPower = explosive.tntPower.coerceIn(10f, 1000f)
      val blastRange =
        if (isGunpowder) (rawRange * (0.85f + compressed * 0.14f)).coerceIn(2f, 24f)
        else rawRange
      val blastForce =
        if (isGunpowder) rawForce * PressureEnclosedSolver.GUNPOWDER_TNT_DAMAGE_RATIO * compressed
        else rawForce
      val blastPower =
        if (isGunpowder) rawPower * PressureEnclosedSolver.GUNPOWDER_TNT_DAMAGE_RATIO * compressed
        else rawPower
      val createdPressurePsu =
        if (isGunpowder) {
          (rawForce * 0.55f + rawPower * 0.85f) *
            PressureEnclosedSolver.GUNPOWDER_PRESSURE_BONUS *
            compressed *
            PressureEnclosedSolver.PRESSURE_LIQUID_THICKNESS
        } else {
          (rawForce * 0.55f + rawPower * 0.85f) * PressureEnclosedSolver.PRESSURE_LIQUID_THICKNESS
        }

      PressureEnclosedSolver.addHiddenPressurePocket(
        nextPressurePockets,
        HiddenPressurePocket(
          x = center.x,
          y = center.y,
          pressurePsu = createdPressurePsu,
          radius = (blastRange * 1.15f).coerceIn(3f, 26f),
          gasSourceQty = createdPressurePsu * 0.5f,
          ageSec = 0f,
          maxAgeSec = if (isGunpowder) 3.4f else 2.8f,
        ),
      )

      nextBlastEvents.add(
        TntBlastEvent(
          x = center.x,
          y = center.y,
          range = blastRange,
          force = blastForce.coerceAtMost(3000f),
          power = blastPower.coerceAtMost(1000f),
          birthTimeSec = nextTimeSec,
        ),
      )
      for (other in bodies) {
        val dx = other.comX - center.x
        val dy = other.comY - center.y
        val dist = hypot(dx, dy)
        if (dist <= blastRange) {
          val falloff = (1f - dist / blastRange).coerceIn(0.15f, 1f)
          val nx = if (dist > 0.05f) dx / dist else 0f
          val ny = if (dist > 0.05f) dy / dist else 1f
          val impulse = blastForce.coerceAtMost(1500f) * 0.35f * falloff
          other.vx += nx * impulse * other.invMass
          other.vy += ny * impulse * other.invMass
        }
        for (ows in other.worldShapes) {
          if (ows.part.id in nextBroken) continue
          val pDist = hypot(ows.center.x - center.x, ows.center.y - center.y)
          if (pDist <= blastRange) {
            val falloff = (1f - pDist / blastRange).coerceIn(0.15f, 1f)
            val newDur = ((nextDurability[ows.part.id] ?: ows.part.durability) - blastPower * falloff).coerceAtLeast(0f)
            nextDurability[ows.part.id] = round3(newDur)
            if (newDur <= 0f) nextBroken.add(ows.part.id)
          }
        }
      }
      for (k in 0 until 10) {
        val ang = (k / 10f) * TWO_PI
        val spd = 4f + (k % 3) * 3.2f
        nextParticles.add(
          GroundsVfxParticle(
            kind = if (k % 2 == 0) GroundsParticleKind.EXPLOSION else GroundsParticleKind.DEBRIS,
            x = center.x,
            y = center.y,
            vx = cos(ang) * spd,
            vy = sin(ang) * spd + 2f,
            ageSec = 0f,
            maxAgeSec = if (k % 2 == 0) 0.65f else 1.0f,
            radius = if (k % 2 == 0) 0.7f else 0.24f,
          ),
        )
      }
    }

    // V3.07: Pressure creates outward Force on unanchored contents & pops weakest welded joint when crammed
    if (nextPressurePockets.isNotEmpty()) {
      for (pocket in nextPressurePockets) {
        val reachRadius = pocket.radius * 1.35f
        for (body in bodies) {
          val dx = body.comX - pocket.x
          val dy = body.comY - pocket.y
          val dist = hypot(dx, dy)
          if (dist <= reachRadius) {
            val falloff = (1f - dist / reachRadius).coerceIn(0.12f, 1f)
            val nx = if (dist > 0.08f) dx / dist else 0f
            val ny = if (dist > 0.08f) dy / dist else 1f
            val forceMag =
              pocket.pressurePsu *
                PressureEnclosedSolver.PRESSURE_FORCE_PER_PSU *
                PressureEnclosedSolver.PRESSURE_LIQUID_THICKNESS *
                falloff
            body.vx += nx * forceMag * totalDt * body.invMass
            body.vy += ny * forceMag * totalDt * body.invMass
          }
        }
      }
    }

    // Crammed pressure pops the weakest welded joint (plus disconnects its links on next re-cluster)
    if (activeWelds.isNotEmpty() && (nextPressurePockets.isNotEmpty() || gasRes.enclosedSpaces.isNotEmpty())) {
      val shapeCenterById = HashMap<String, Vec2f>(allInputParts.size)
      for (b in bodies) {
        for (ws in b.worldShapes) shapeCenterById[ws.part.id] = ws.center
      }
      var weakestWeld: VehicleWeld? = null
      var weakestStrength = Float.MAX_VALUE
      for (w in activeWelds) {
        val pa = allInputParts.find { it.id == w.partAId } ?: continue
        val pb = allInputParts.find { it.id == w.partBId } ?: continue
        if (pa.id in nextBroken || pb.id in nextBroken) continue
        val ca = shapeCenterById[pa.id] ?: continue
        val cb = shapeCenterById[pb.id] ?: continue
        val midX = (ca.x + cb.x) * 0.5f
        val midY = (ca.y + cb.y) * 0.5f
        val enclosedPsu =
          gasRes.enclosedSpaces
            .filter { pa.id in it.enclosingPartIds || pb.id in it.enclosingPartIds }
            .maxOfOrNull { it.pressurePsu } ?: 0f
        val crammedPsu = localHiddenPressureAt(midX, midY) + enclosedPsu
        val jointStrength = min(pa.durability, pb.durability) * 1.1f
        if (crammedPsu > jointStrength && jointStrength < weakestStrength) {
          weakestStrength = jointStrength
          weakestWeld = w
        }
      }
      if (weakestWeld != null) {
        nextSeveredWeldIds.add(weakestWeld.id)
      }
    }

    // Update Heat physics for all parts (Wheels, Tracks, Motors, Engines)
    val allPartHeat = LinkedHashMap<String, Float>()
    val allPartWorldCenters = LinkedHashMap<String, Pair<Float, Float>>()
    var globalMaxHeat = 0f

    for (body in bodies) {
      val effectiveCoolRate =
        if (layer == GroundsLayer.SEA && body.submergedRatio > 0.05f) {
          AMBIENT_COOL_RATE + GroundsTerrain.WATER_COOL_RATE * body.submergedRatio
        } else {
          AMBIENT_COOL_RATE
        }
      val coolFactor = (1f - effectiveCoolRate * totalDt).coerceIn(0f, 1f)
      for (part in body.cluster.parts) {
        var h = (body.partHeat[part.id] ?: 0f) * coolFactor
        if (part.type == VehiclePartType.WHEEL_2X2 || part.type == VehiclePartType.TRACKS) {
          val cmd = wheelCommands[part.id]
          if (cmd != null) {
            val (targetLinear, torque) = cmd
            h += (abs(torque) * 0.25f + abs(targetLinear) * 1.1f) * totalDt
          }
          if (part.id in body.groundedWheelIds) {
            val avgSlip = (body.wheelSlipAccum[part.id] ?: 0f) / SUBSTEPS
            h += (abs(avgSlip) * WHEEL_SLIP_HEAT_RATE + abs(body.vx) * 0.65f) * totalDt
          }
        } else if (
          (part.type == VehiclePartType.ELECTRICAL_MOTOR || part.type == VehiclePartType.COMBUSTION_ENGINE) &&
            part.id in rotNet.activeSourceIds
        ) {
          h += 2.2f * totalDt
        }
        h = if (h < 0.05f) 0f else h.coerceIn(0f, MAX_PART_HEAT)
        val roundedH = round3(h)
        body.partHeat[part.id] = roundedH
        allPartHeat[part.id] = roundedH
        if (roundedH > globalMaxHeat) globalMaxHeat = roundedH
      }
      for (ws in body.worldShapes) {
        allPartWorldCenters[ws.part.id] = round3(ws.center.x) to round3(ws.center.y)
      }
    }

    // Evaluate hidden-vision Radar and Heat Seeker Radar detections across all bodies (skip if no radars)
    val radarTargets = if (hasAnyRadar) computeRadarTargets(bodies) else emptyMap()

    val allServoAngles = LinkedHashMap<String, Float>()
    val allServoOmegas = LinkedHashMap<String, Float>()
    val allRevoluteAngles = LinkedHashMap<String, Float>()
    val allPrismaticOffsets = LinkedHashMap<String, Float>()
    val allCasterFlips = LinkedHashMap<String, Float>()
    val allSuspensionCompressions = LinkedHashMap<String, Float>()
    val nextBodyStates =
      bodies.map { body ->
        val props = body.cluster.massProps
        val slopeAtBody = GroundsTerrain.terrainSlopeAngleAt(body.comX)
        val relAngle = abs(wrapAngleRad(body.angleRad - slopeAtBody))
        val isBalanced =
          if (body.groundedContacts >= 2) {
            relAngle < 0.58f && abs(body.angularVelocity) < 0.95f
          } else {
            body.groundedContacts == 0 && relAngle < 0.65f
          }
        val isTipping =
          body.groundedContacts > 0 && (!isBalanced || relAngle > 0.35f || abs(body.angularVelocity) > 0.55f)
        val speed = hypot(body.vx, body.vy)
        val momX = props.totalMass * body.vx
        val momY = props.totalMass * body.vy
        val momMag = hypot(momX, momY)
        val trajectory = predictTrajectory(body.comX, body.comY, body.vx, body.vy)

        val partAngles = LinkedHashMap<String, Float>(body.cluster.parts.size)
        val wrappedBodyAngle = wrapAngleRad(body.angleRad)
        for (p in body.cluster.parts) {
          partAngles[p.id] = wrappedBodyAngle
        }
        for ((servoId, sState) in body.servoStates) {
          allServoAngles[servoId] = sState.currentAngleRad
          allServoOmegas[servoId] = round3(body.servoAngularVelocity[servoId] ?: 0f)
          val childAngle = wrapAngleRad(body.angleRad - sState.currentAngleRad)
          for (cid in sState.controlledPartIds) {
            partAngles[cid] = childAngle
          }
        }
        for (rm in body.cluster.revoluteGroups) {
          val ang = body.revoluteAnglesRad[rm.servoPartId] ?: 0f
          allRevoluteAngles[rm.servoPartId] = ang
          val childAngle = wrapAngleRad(body.angleRad - ang)
          for (cid in rm.controlledPartIds) {
            partAngles[cid] = childAngle
          }
        }
        for (pm in body.cluster.prismaticGroups) {
          allPrismaticOffsets[pm.jointPartId] = round3(body.prismaticOffsets[pm.jointPartId] ?: 0f)
        }
        for ((cid, flip) in body.casterFlipDir) {
          allCasterFlips[cid] = flip
        }
        for ((partId, comp) in body.suspensionCompressions) {
          allSuspensionCompressions[partId] = round3(comp)
        }
        val bodyWorldCenters = LinkedHashMap<String, Pair<Float, Float>>(body.worldShapes.size)
        for (ws in body.worldShapes) {
          bodyWorldCenters[ws.part.id] = round3(ws.center.x) to round3(ws.center.y)
        }
        var bodyMaxHeat = 0f
        for (hv in body.partHeat.values) {
          if (hv > bodyMaxHeat) bodyMaxHeat = hv
        }

        RigidBodyState(
          bodyId = body.cluster.bodyId,
          partIds = body.cluster.parts.map { it.id },
          comX = round3(body.comX),
          comY = round3(body.comY),
          vx = round3(body.vx),
          vy = round3(body.vy),
          angleRad = wrappedBodyAngle,
          angularVelocity = round3(body.angularVelocity),
          wheelAngleRad = body.wheelAngleRad,
          totalMass = round3(props.totalMass),
          totalWeight = round3(props.totalWeight),
          inertia = round3(props.inertia),
          comGridX = props.comGridX,
          comGridY = props.comGridY,
          netForceX = round3(body.netForceX),
          netForceY = round3(body.netForceY),
          frictionForce = round3(body.frictionForce),
          netTorque = round3(body.netTorque),
          momentumX = round3(momX),
          momentumY = round3(momY),
          momentumMag = round3(momMag),
          speed = round3(speed),
          trajectoryPoints = trajectory,
          groundedContacts = body.groundedContacts,
          wheelCountGrounded = body.wheelCountGrounded,
          isBalanced = isBalanced,
          isTipping = isTipping,
          activeSpeedCmd = round3(body.activeSpeedCmd),
          activeTorqueCmd = round3(body.activeTorqueCmd),
          servoStates = if (body.servoStates.isEmpty()) emptyMap() else body.servoStates.toMap(),
          servoAngularVelocity = if (body.servoAngularVelocity.isEmpty()) emptyMap() else body.servoAngularVelocity.toMap(),
          revoluteAnglesRad = if (body.revoluteAnglesRad.isEmpty()) emptyMap() else body.revoluteAnglesRad.toMap(),
          revoluteAngularVel = if (body.revoluteAngularVel.isEmpty()) emptyMap() else body.revoluteAngularVel.toMap(),
          prismaticOffsets = if (body.prismaticOffsets.isEmpty()) emptyMap() else body.prismaticOffsets.toMap(),
          prismaticVelocities = if (body.prismaticVelocities.isEmpty()) emptyMap() else body.prismaticVelocities.toMap(),
          casterFlipDir = if (body.casterFlipDir.isEmpty()) emptyMap() else body.casterFlipDir.toMap(),
          flywheelEnergy = if (body.flywheelEnergy.isEmpty()) emptyMap() else body.flywheelEnergy.toMap(),
          flywheelAnglesRad = if (body.flywheelAnglesRad.isEmpty()) emptyMap() else body.flywheelAnglesRad.toMap(),
          propellerAnglesRad = if (body.propellerAnglesRad.isEmpty()) emptyMap() else body.propellerAnglesRad.toMap(),
          propellerAngularVel = if (body.propellerAngularVel.isEmpty()) emptyMap() else body.propellerAngularVel.toMap(),
          rotationalSupplyByPart = if (body.rotationalSupplyByPart.isEmpty()) emptyMap() else body.rotationalSupplyByPart.toMap(),
          rotationalRpmByPart = body.cluster.parts.associate { it.id to round3(rotNet.rpmByPart[it.id] ?: 0f) },
          partBodyAnglesRad = partAngles,
          partHeat = body.partHeat.toMap(),
          maxHeat = round3(bodyMaxHeat),
          buoyancyForce = round3(body.buoyancyForce),
          submergedRatio = round3(body.submergedRatio),
          suspensionCompressions = if (body.suspensionCompressions.isEmpty()) emptyMap() else body.suspensionCompressions.toMap(),
          partWorldCenters = bodyWorldCenters,
          partDurability = nextDurability,
          brokenPartIds = nextBroken,
          partAirStored = gasRes.partAirStored,
          partPressurePsu = gasRes.partPressurePsu,
          pistonExtensions = nextPistonExtensions,
          springUnloadedIds = nextSpringUnloaded,
          springExtensions = nextSpringExtensions,
          explodedTntIds = nextExplodedTnt,
          valveOpenByPart = nextValveOpen,
          enclosedSpaces = gasRes.enclosedSpaces,
          depthMeters = gasRes.depthMeters,
          ambientWaterPressurePsu = gasRes.ambientWaterPressurePsu,
          lightFactor = gasRes.lightFactor,
        )
      }

    val allPropellerAngles = LinkedHashMap<String, Float>()
    for (bState in nextBodyStates) {
      allPropellerAngles.putAll(bState.propellerAnglesRad)
    }
    val primary = nextBodyStates.first()
    val primaryProps = primaryCluster.massProps
    val vehicleBottomY = primary.comY - primaryProps.comLocalY
    return GroundsPhysicsState(
      layer = layer,
      vehicleX = primary.comX,
      vehicleY = round3(vehicleBottomY),
      vx = primary.vx,
      vy = primary.vy,
      angleRad = primary.angleRad,
      angularVelocity = primary.angularVelocity,
      wheelAngleRad = primary.wheelAngleRad,
      activeSpeedCmd = primary.activeSpeedCmd,
      activeTorqueCmd = primary.activeTorqueCmd,
      totalMass = primary.totalMass,
      totalWeight = primary.totalWeight,
      comLocalX = round3(primaryProps.comLocalX),
      comLocalY = round3(primaryProps.comLocalY),
      inertia = primary.inertia,
      netForceX = primary.netForceX,
      netForceY = primary.netForceY,
      frictionForce = primary.frictionForce,
      netTorque = primary.netTorque,
      momentumX = primary.momentumX,
      momentumY = primary.momentumY,
      momentumMag = primary.momentumMag,
      speed = primary.speed,
      trajectoryPoints = primary.trajectoryPoints,
      isBalanced = primary.isBalanced,
      isTipping = primary.isTipping,
      wheelCountGrounded = primary.wheelCountGrounded,
      maxHeat = round3(globalMaxHeat),
      buoyancyForce = primary.buoyancyForce,
      submergedRatio = primary.submergedRatio,
      seaTimeSec = nextTimeSec,
      partHeat = allPartHeat,
      partWorldCenters = allPartWorldCenters,
      radarTargets = radarTargets,
      servoAnglesRad = allServoAngles,
      servoAngularVelocity = allServoOmegas,
      revoluteAnglesRad = allRevoluteAngles,
      prismaticOffsets = allPrismaticOffsets,
      casterFlipDir = allCasterFlips,
      flywheelEnergy = rotNet.flywheelEnergy,
      flywheelAnglesRad = rotNet.flywheelAnglesRad,
      propellerAnglesRad = allPropellerAngles,
      rotationalSupplyByPart = rotNet.supplyByPart,
      rotationalRpmByPart = rotNet.rpmByPart.mapValues { round3(it.value) },
      clutchEngagedByPart = rotNet.clutchEngagedByPart,
      activeIonexThrust = activeIonexThrust,
      gasOutputActiveThrust = gasRes.gasOutputThrustByPart.mapValues { round3(it.value) },
      triggeredSeparatorIds = nextTriggeredSeparators,
      suspensionCompressions = allSuspensionCompressions,
      seaRipples = activeRipples,
      vfxParticles = nextParticles,
      lastBubbleEmitTime = nextLastBubbleEmit,
      partDurability = nextDurability,
      brokenPartIds = nextBroken,
      partAirStored = gasRes.partAirStored,
      partPressurePsu = gasRes.partPressurePsu,
      pistonExtensions = nextPistonExtensions,
      springUnloadedIds = nextSpringUnloaded,
      springExtensions = nextSpringExtensions,
      explodedTntIds = nextExplodedTnt,
      valveOpenByPart = nextValveOpen,
      reliefValveOpenByPart = gasRes.reliefValveOpenByPart,
      flowPercentByPart = gasRes.flowPercentByPart,
      servoKeyTargetAnglesRad = nextServoKeyTargets,
      valveDirectionMap = gasRes.valveDirectionMap,
      enclosedSpaces = gasRes.enclosedSpaces,
      depthMeters = gasRes.depthMeters,
      ambientWaterPressurePsu = gasRes.ambientWaterPressurePsu,
      lightFactor = gasRes.lightFactor,
      blastEvents = nextBlastEvents,
      hiddenPressurePockets = nextPressurePockets,
      severedWeldIds = nextSeveredWeldIds,
      bodies = nextBodyStates,
    )
  }

  private fun refreshWorldShapes(body: MutableBody, bodyIdx: Int) {
    val cosB = cos(body.angleRad)
    val sinB = sin(body.angleRad)
    body.worldShapes =
      body.cluster.hitboxes.map { hb ->
        BodyCollisionSolver.computeWorldShape(
          hb = hb,
          bodyIndex = bodyIdx,
          comX = body.comX,
          comY = body.comY,
          bodyAngleRad = body.angleRad,
          cosB = cosB,
          sinB = sinB,
          props = body.cluster.massProps,
          servoGroups = body.cluster.servoGroups,
          servoStates = body.servoStates,
          revoluteGroups = body.cluster.revoluteGroups,
          revoluteAnglesRad = body.revoluteAnglesRad,
          prismaticGroups = body.cluster.prismaticGroups,
          prismaticOffsets = body.prismaticOffsets,
          pistonGroups = body.cluster.pistonGroups,
          pistonExtensions = body.pistonExtensions,
        )
      }
  }

  /**
   * Dynamically actuates each Servo using PD spring-damper angular velocity dynamics with gentle
   * reaction torque onto the parent body, while silently preventing controlled arms from clipping
   * through stationary body/base shapes.
   */
  private fun stepDynamicServosSubstep(
    body: MutableBody,
    bodyIdx: Int,
    dt: Float,
    internalContacts: MutableList<BodyContact>,
  ) {
    if (body.cluster.servoGroups.isEmpty()) return
    val props = body.cluster.massProps
    for (meta in body.cluster.servoGroups) {
      val cur = body.servoStates[meta.servoPartId] ?: continue
      if (meta.controlledPartIds.isEmpty()) {
        body.servoStates[meta.servoPartId] = cur.copy(currentAngleRad = cur.targetAngleRad)
        body.servoAngularVelocity[meta.servoPartId] = 0f
        continue
      }

      val prevAngle = cur.currentAngleRad
      val omega = body.servoAngularVelocity[meta.servoPartId] ?: 0f
      val diff = wrapAngleRad(cur.targetAngleRad - prevAngle)
      if (abs(diff) < 0.004f && abs(omega) < 0.05f) {
        body.servoStates[meta.servoPartId] = cur.copy(currentAngleRad = cur.targetAngleRad)
        body.servoAngularVelocity[meta.servoPartId] = 0f
        continue
      }

      val accel = (diff * SERVO_KP - omega * SERVO_KD).coerceIn(-SERVO_MAX_ACCEL, SERVO_MAX_ACCEL)
      val nextOmega = (omega + accel * dt).coerceIn(-SERVO_MAX_OMEGA, SERVO_MAX_OMEGA)
      val nextAngle = wrapAngleRad(prevAngle + nextOmega * dt)

      // Measure penetration at current vs candidate angle separately for Servo base vs other stationary obstacles
      refreshWorldShapes(body, bodyIdx)
      val (baseServoPen, baseObstaclePen) =
        measureServoInternalPenetration(body, bodyIdx, meta.servoPartId, meta.controlledPartIds, internalContacts)

      // Test candidate angle against stationary shapes of the same body (hidden anti-noclip)
      body.servoStates[meta.servoPartId] = cur.copy(currentAngleRad = nextAngle)
      refreshWorldShapes(body, bodyIdx)
      val (candServoPen, candObstaclePen) =
        measureServoInternalPenetration(body, bodyIdx, meta.servoPartId, meta.controlledPartIds, internalContacts)

      val blockedByObstacle =
        candObstaclePen > 0.04f && candObstaclePen >= baseObstaclePen - 1e-4f
      val blockedByServoBase =
        candServoPen > 0.28f && candServoPen > baseServoPen + 0.01f
      if (blockedByObstacle || blockedByServoBase) {
        body.servoStates[meta.servoPartId] = cur.copy(currentAngleRad = prevAngle)
        body.servoAngularVelocity[meta.servoPartId] = -nextOmega * 0.25f
        refreshWorldShapes(body, bodyIdx)
      } else {
        body.servoAngularVelocity[meta.servoPartId] = nextOmega
        // Gentle reaction torque onto parent body (opposite sense of Servo arm slew)
        var armMass = 0f
        for (p in body.cluster.parts) {
          if (p.id in meta.controlledPartIds) armMass += p.mass
        }
        val reactionFactor = (armMass / props.totalMass.coerceAtLeast(0.5f)).coerceIn(0f, 0.35f) * 0.42f
        body.angularVelocity = (body.angularVelocity + (nextOmega - omega) * reactionFactor).coerceIn(-18f, 18f)
      }
    }
  }

  /** Free-will gravitational & inertial hinge dynamics for Revolute Joint top assemblies. */
  private fun stepDynamicRevoluteSubstep(
    body: MutableBody,
    bodyIdx: Int,
    dt: Float,
    internalContacts: MutableList<BodyContact>,
  ) {
    if (body.cluster.revoluteGroups.isEmpty()) return
    val props = body.cluster.massProps
    val cosB = cos(body.angleRad)
    val sinB = sin(body.angleRad)
    for (meta in body.cluster.revoluteGroups) {
      if (meta.controlledPartIds.isEmpty()) continue
      val prevAngle = body.revoluteAnglesRad[meta.servoPartId] ?: 0f
      var omega = body.revoluteAngularVel[meta.servoPartId] ?: 0f

      val pivotLocalX = meta.pivotGridX - props.comGridX
      val pivotLocalY = props.comGridY - meta.pivotGridY
      var armMass = 0f
      var armInertia = 0f
      var gravTorque = 0f
      val cosR = cos(-prevAngle)
      val sinR = sin(-prevAngle)

      for (p in body.cluster.parts) {
        if (p.id !in meta.controlledPartIds) continue
        val m = p.mass
        val lx = (p.centerX - props.comGridX) - pivotLocalX
        val ly = (props.comGridY - p.centerY) - pivotLocalY
        val rxLocal = lx * cosR - ly * sinR
        val ryLocal = lx * sinR + ly * cosR
        val rxWorld = rxLocal * cosB - ryLocal * sinB
        armMass += m
        armInertia += m * (lx * lx + ly * ly + (p.width * p.width + p.height * p.height) / 12f)
        gravTorque += rxWorld * (m * GroundsTerrain.GRAVITY)
      }
      val safeI = armInertia.coerceAtLeast(0.4f)
      // Opposite torque sign for CW servo/revolute angle convention + inertial coupling from body spin
      val angAccel = (-gravTorque / safeI) - body.angularVelocity * 2.2f
      omega = ((omega + angAccel * dt) * (1f - 0.85f * dt).coerceIn(0f, 1f)).coerceIn(-12f, 12f)
      val nextAngle = wrapAngleRad(prevAngle + omega * dt)

      refreshWorldShapes(body, bodyIdx)
      val (_, baseObsPen) =
        measureServoInternalPenetration(body, bodyIdx, meta.servoPartId, meta.controlledPartIds, internalContacts)
      body.revoluteAnglesRad[meta.servoPartId] = nextAngle
      refreshWorldShapes(body, bodyIdx)
      val (_, candObsPen) =
        measureServoInternalPenetration(body, bodyIdx, meta.servoPartId, meta.controlledPartIds, internalContacts)

      if (candObsPen > 0.05f && candObsPen >= baseObsPen - 1e-4f) {
        body.revoluteAnglesRad[meta.servoPartId] = prevAngle
        body.revoluteAngularVel[meta.servoPartId] = -omega * 0.35f
        refreshWorldShapes(body, bodyIdx)
      } else {
        body.revoluteAngularVel[meta.servoPartId] = omega
        val reaction = (armMass / props.totalMass.coerceAtLeast(0.5f)).coerceIn(0f, 0.25f) * 0.3f
        body.angularVelocity = (body.angularVelocity + omega * reaction * dt).coerceIn(-18f, 18f)
      }
    }
  }

  /** Free-will linear slide dynamics along horizontal/rotated axis using real acceleration (d'Alembert) & own size bounds. */
  private fun stepDynamicPrismaticSubstep(
    body: MutableBody,
    dt: Float,
  ) {
    if (body.cluster.prismaticGroups.isEmpty()) {
      body.prevVx = body.vx
      body.prevVy = body.vy
      return
    }
    val cosB = cos(body.angleRad)
    val sinB = sin(body.angleRad)
    val ax = ((body.vx - body.prevVx) / dt).coerceIn(-55f, 55f)
    val ay = ((body.vy - body.prevVy) / dt).coerceIn(-55f, 55f)
    for (meta in body.cluster.prismaticGroups) {
      if (meta.controlledPartIds.isEmpty()) continue
      val prevOff = (body.prismaticOffsets[meta.jointPartId] ?: 0f).coerceIn(-meta.maxStroke, meta.maxStroke)
      var vel = body.prismaticVelocities[meta.jointPartId] ?: 0f

      val localSlideX = meta.slideAxisGridX
      val localSlideY = -meta.slideAxisGridY
      val worldSlideX = localSlideX * cosB - localSlideY * sinB
      val worldSlideY = localSlideX * sinB + localSlideY * cosB

      // Gravity component along tilted slide track + inertial lag against body linear acceleration
      val linAccel = GroundsTerrain.GRAVITY * worldSlideY - (ax * worldSlideX + ay * worldSlideY) * 0.85f
      vel = (vel + linAccel * dt) * (1f - 0.55f * dt).coerceIn(0f, 1f)
      var nextOff = prevOff + vel * dt
      if (nextOff > meta.maxStroke) {
        nextOff = meta.maxStroke
        vel = -abs(vel) * 0.35f
      } else if (nextOff < -meta.maxStroke) {
        nextOff = -meta.maxStroke
        vel = abs(vel) * 0.35f
      }
      body.prismaticOffsets[meta.jointPartId] = nextOff
      body.prismaticVelocities[meta.jointPartId] = vel
    }
    body.prevVx = body.vx
    body.prevVy = body.vy
  }

  private fun measureServoInternalPenetration(
    body: MutableBody,
    bodyIdx: Int,
    servoPartId: String,
    controlledPartIds: Set<String>,
    outContacts: MutableList<BodyContact>,
  ): Pair<Float, Float> {
    servoControlledScratch.clear()
    servoBaseScratch.clear()
    servoObstacleScratch.clear()
    for (ws in body.worldShapes) {
      when {
        ws.part.id in controlledPartIds -> servoControlledScratch.add(ws)
        ws.part.id == servoPartId -> servoBaseScratch.add(ws)
        else -> servoObstacleScratch.add(ws)
      }
    }
    if (servoControlledScratch.isEmpty()) return 0f to 0f

    var maxServoPen = 0f
    if (servoBaseScratch.isNotEmpty()) {
      outContacts.clear()
      BodyCollisionSolver.detectPairContacts(
        shapesA = servoControlledScratch,
        shapesB = servoBaseScratch,
        bodyAIdx = bodyIdx,
        bodyBIdx = bodyIdx,
        out = outContacts,
      )
      for (c in outContacts) {
        if (c.penetration > maxServoPen) maxServoPen = c.penetration
      }
    }

    var maxObstaclePen = 0f
    if (servoObstacleScratch.isNotEmpty()) {
      outContacts.clear()
      BodyCollisionSolver.detectPairContacts(
        shapesA = servoControlledScratch,
        shapesB = servoObstacleScratch,
        bodyAIdx = bodyIdx,
        bodyBIdx = bodyIdx,
        out = outContacts,
      )
      for (c in outContacts) {
        if (c.penetration > maxObstaclePen) maxObstaclePen = c.penetration
      }
    }

    return maxServoPen to maxObstaclePen
  }

  private fun applySeparatorImpulses(
    bodies: List<MutableBody>,
    triggeredSeparators: List<VehiclePart>,
  ) {
    for (sep in triggeredSeparators) {
      val topGrid = VehicleHitboxes.partTopDirectionGridDeg(sep.effectiveRotationDeg)
      val sepBody = bodies.find { b -> b.cluster.parts.any { it.id == sep.id } } ?: continue
      val cosB = cos(sepBody.angleRad)
      val sinB = sin(sepBody.angleRad)
      val localFwdX = topGrid.x
      val localFwdY = -topGrid.y
      val worldDirX = localFwdX * cosB - localFwdY * sinB
      val worldDirY = localFwdX * sinB + localFwdY * cosB

      val sepTopCenterX = sep.centerX + topGrid.x * (sep.height * 0.5f + 0.5f)
      val sepTopCenterY = sep.centerY + topGrid.y * (sep.height * 0.5f + 0.5f)

      val impulseMag = sep.separatorForce.coerceIn(50f, 1500f) * 0.055f
      var appliedAny = false
      for (other in bodies) {
        if (other === sepBody) continue
        val touchesTop =
          other.cluster.parts.any { p ->
            hypot(p.centerX - sepTopCenterX, p.centerY - sepTopCenterY) <=
              max(p.width, p.height) * 0.65f + max(sep.width, sep.height) * 0.65f
          }
        if (!touchesTop) continue
        val invOther = 1f / other.cluster.massProps.totalMass.coerceAtLeast(0.5f)
        val invSelf = 1f / sepBody.cluster.massProps.totalMass.coerceAtLeast(0.5f)
        other.vx = (other.vx + worldDirX * impulseMag * invOther).coerceIn(-120f, 120f)
        other.vy = (other.vy + worldDirY * impulseMag * invOther).coerceIn(-120f, 120f)
        sepBody.vx = (sepBody.vx - worldDirX * impulseMag * invSelf).coerceIn(-120f, 120f)
        sepBody.vy = (sepBody.vy - worldDirY * impulseMag * invSelf).coerceIn(-120f, 120f)
        appliedAny = true
      }
      if (!appliedAny) {
        // Fallback reaction pop if nothing rested directly on the top face
        val invSelf = 1f / sepBody.cluster.massProps.totalMass.coerceAtLeast(0.5f)
        sepBody.vx = (sepBody.vx - worldDirX * impulseMag * 0.35f * invSelf).coerceIn(-120f, 120f)
        sepBody.vy = (sepBody.vy - worldDirY * impulseMag * 0.35f * invSelf).coerceIn(-120f, 120f)
      }
    }
  }

  private fun emitOceanRipplesAndIonexVfx(
    bodies: List<MutableBody>,
    ionexCommands: Map<String, Pair<Float, Float>>,
    layer: GroundsLayer,
    timeSec: Float,
    activeRipples: MutableList<SeaRipple>,
    prevSubmergedByBody: Map<String, Float>,
    particles: MutableList<GroundsVfxParticle>,
    lastBubbleEmitTime: MutableMap<String, Float>,
  ) {
    fun addRippleThrottled(wx: Float, amplitude: Float, minAgeGap: Float = 0.22f, minDist: Float = 1.4f) {
      val nearby =
        activeRipples.any {
          abs(it.x - wx) < minDist && (timeSec - it.birthTimeSec) < minAgeGap
        }
      if (!nearby) {
        activeRipples.add(
          SeaRipple(
            x = wx,
            birthTimeSec = timeSec,
            amplitude = amplitude.coerceIn(0.08f, 0.85f),
          ),
        )
      }
    }

    for (body in bodies) {
      // Splash & wake ripples on calm ocean
      if (layer == GroundsLayer.SEA) {
        val prevSub = prevSubmergedByBody[body.cluster.bodyId] ?: 0f
        if (prevSub < 0.04f && body.submergedRatio >= 0.04f && abs(body.vy) > 0.6f) {
          addRippleThrottled(body.comX, abs(body.vy) * 0.085f + 0.16f, minAgeGap = 0.14f, minDist = 1.0f)
        } else if (body.submergedRatio in 0.05f..0.95f && hypot(body.vx, body.vy) > 1.35f) {
          addRippleThrottled(body.comX, hypot(body.vx, body.vy) * 0.032f, minAgeGap = 0.28f, minDist = 1.8f)
        }
      }

      // Ionex blue trail + underwater steam & evenly spaced bubble VFX
      for (ws in body.worldShapes) {
        val part = ws.part
        if (part.type != VehiclePartType.IONEX) continue
        val tp = ionexCommands[part.id] ?: continue
        val effThrust = max(0f, tp.first) * (tp.second.coerceIn(0f, 100f) / 100f)
        if (effThrust <= 0.01f) continue

        val topGrid = VehicleHitboxes.partTopDirectionGridDeg(part.effectiveRotationDeg)
        val localFwdX = topGrid.x
        val localFwdY = -topGrid.y
        val cosE = cos(ws.effectiveAngleRad)
        val sinE = sin(ws.effectiveAngleRad)
        val fwdX = localFwdX * cosE - localFwdY * sinE
        val fwdY = localFwdX * sinE + localFwdY * cosE

        val halfLen = part.height * 0.5f
        val nozzleX = ws.center.x - fwdX * halfLen
        val nozzleY = ws.center.y - fwdY * halfLen
        val exhaustSpeed = (3.4f + effThrust * 0.065f).coerceIn(3.4f, 14f)
        val thrustScale = (effThrust / 80f).coerceIn(0.35f, 1.8f)

        // Glowing blue Ion trail particle exiting nozzle
        particles.add(
          GroundsVfxParticle(
            kind = GroundsParticleKind.ION_TRAIL,
            x = nozzleX,
            y = nozzleY,
            vx = -fwdX * exhaustSpeed + body.vx * 0.25f,
            vy = -fwdY * exhaustSpeed + body.vy * 0.25f,
            ageSec = 0f,
            maxAgeSec = (0.28f + 0.14f * thrustScale).coerceAtMost(0.55f),
            radius = (0.24f + 0.14f * thrustScale).coerceAtMost(0.52f),
          ),
        )

        // Ocean interaction: evenly spaced bubbles + ripple (V3.07: steam removed underwater)
        if (layer == GroundsLayer.SEA) {
          val waterY = GroundsTerrain.seaWaveHeightAt(nozzleX, timeSec, activeRipples)
          if (nozzleY <= waterY + 0.5f) {
            // Surface disturbance ripple
            addRippleThrottled(nozzleX, (0.14f + 0.12f * thrustScale), minAgeGap = 0.16f, minDist = 0.9f)

            // Evenly spaced water bubbles along the submerged trail
            val intervalSec = (0.11f / thrustScale.coerceIn(0.55f, 1.6f)).coerceIn(0.065f, 0.16f)
            val prevBubbleT = lastBubbleEmitTime[part.id] ?: (timeSec - intervalSec)
            if (timeSec - prevBubbleT >= intervalSec) {
              lastBubbleEmitTime[part.id] = timeSec
              particles.add(
                GroundsVfxParticle(
                  kind = GroundsParticleKind.BUBBLE,
                  x = nozzleX - fwdX * 0.45f,
                  y = min(nozzleY - fwdY * 0.3f, waterY - 0.12f),
                  vx = -fwdX * 0.7f,
                  vy = 0.65f,
                  ageSec = 0f,
                  maxAgeSec = 1.15f,
                  radius = (0.13f + 0.05f * thrustScale).coerceAtMost(0.24f),
                ),
              )
            }
          }
        }
      }
    }
  }

  private fun stepBodyTerrainSubstep(
    body: MutableBody,
    bodyIdx: Int,
    wheelCommands: Map<String, Pair<Float, Float>>,
    ionexCommands: Map<String, Pair<Float, Float>>,
    propellerCommands: Map<String, Float>,
    gasOutputThrusts: Map<String, Float>,
    enclosedSpaces: List<EnclosedSpaceInfo>,
    dt: Float,
    contacts: MutableList<ContactPoint>,
    layer: GroundsLayer,
    timeSec: Float,
    activeRipples: List<SeaRipple>,
  ) {
    val props = body.cluster.massProps
    val invMass = body.invMass
    val invInertia = body.invInertia

    // 1. Gravity + aerodynamic drag + hidden 750+ sps dense-wind barrier
    body.vy += GroundsTerrain.GRAVITY * dt
    val linDrag = (1f - AIR_LINEAR_DRAG * dt).coerceIn(0f, 1f)
    val angDrag = (1f - AIR_ANGULAR_DRAG * dt).coerceIn(0f, 1f)
    body.vx *= linDrag
    body.angularVelocity *= angDrag

    val curSpeed = hypot(body.vx, body.vy)
    if (curSpeed > 25f) {
      val aeroDrag = (0.00038f * curSpeed * curSpeed * dt * invMass).coerceAtMost(curSpeed * 0.45f)
      val aeroScale = ((curSpeed - aeroDrag) / curSpeed).coerceIn(0.4f, 1f)
      body.vx *= aeroScale
      body.vy *= aeroScale
      if (body.hasPropeller || body.hasIonex) {
        // Gentle aerodynamic directional alignment at speed
        val velAngle = kotlin.math.atan2(body.vy, body.vx)
        val bodyFwd = body.angleRad
        val alignErr = wrapAngleRad(velAngle - bodyFwd)
        body.angularVelocity = (body.angularVelocity + alignErr * 0.35f * dt).coerceIn(-18f, 18f)
      }
    }
    if (curSpeed >= 750f) {
      // Hidden solid-matter air resistance wall at 750+ sps
      val excess = curSpeed - 750f
      val wallDecel = (excess * 14f + excess * excess * 0.42f) * dt
      val wallScale = ((curSpeed - wallDecel.coerceAtMost(excess * 0.92f + 12f)) / curSpeed).coerceIn(0.15f, 1f)
      body.vx *= wallScale
      body.vy *= wallScale
    }

    // 2. Integrate position & orientation (free 360°)
    body.comX = (body.comX + body.vx * dt).coerceIn(-100_000f, 100_000f)
    body.comY += body.vy * dt
    body.angleRad = wrapAngleRad(body.angleRad + body.angularVelocity * dt)

    // 3. Transform exact hitboxes INCLUDING Servo, Revolute & Prismatic sub-assemblies
    refreshWorldShapes(body, bodyIdx)

    // 3a. Ionex (hidden 3x power) + Propeller directional aerodynamics thrust
    var ionForceX = 0f
    var ionForceY = 0f
    var ionTorque = 0f
    if ((body.hasIonex && ionexCommands.isNotEmpty()) ||
      (body.hasPropeller && propellerCommands.isNotEmpty()) ||
      gasOutputThrusts.isNotEmpty()
    ) {
      for (ws in body.worldShapes) {
        if (ws.part.type == VehiclePartType.GAS_OUTPUT) {
          val gThrust = gasOutputThrusts[ws.part.id] ?: continue
          if (gThrust <= 0.01f) continue
          val topGrid = VehicleHitboxes.partTopDirectionGridDeg(ws.part.effectiveRotationDeg)
          val localFwdX = topGrid.x
          val localFwdY = -topGrid.y
          val cosE = cos(ws.effectiveAngleRad)
          val sinE = sin(ws.effectiveAngleRad)
          val fwdX = localFwdX * cosE - localFwdY * sinE
          val fwdY = localFwdX * sinE + localFwdY * cosE
          val fx = fwdX * gThrust
          val fy = fwdY * gThrust
          val rx = ws.center.x - body.comX
          val ry = ws.center.y - body.comY
          val tq = rx * fy - ry * fx
          body.vx += (fx * dt) * invMass
          body.vy += (fy * dt) * invMass
          body.angularVelocity += (tq * dt) * invInertia
          ionForceX += fx
          ionForceY += fy
          ionTorque += tq
        } else if (ws.part.type == VehiclePartType.IONEX) {
          val tp = ionexCommands[ws.part.id] ?: continue
          val effThrust = max(0f, tp.first) * (tp.second.coerceIn(0f, 100f) / 100f) * 7.5f
          if (effThrust <= 0.01f) continue
          val topGrid = VehicleHitboxes.partTopDirectionGridDeg(ws.part.effectiveRotationDeg)
          val localFwdX = topGrid.x
          val localFwdY = -topGrid.y
          val cosE = cos(ws.effectiveAngleRad)
          val sinE = sin(ws.effectiveAngleRad)
          val fwdX = localFwdX * cosE - localFwdY * sinE
          val fwdY = localFwdX * sinE + localFwdY * cosE
          val fx = fwdX * effThrust
          val fy = fwdY * effThrust
          val rx = ws.center.x - body.comX
          val ry = ws.center.y - body.comY
          val tq = rx * fy - ry * fx
          body.vx += (fx * dt) * invMass
          body.vy += (fy * dt) * invMass
          body.angularVelocity += (tq * dt) * invInertia
          ionForceX += fx
          ionForceY += fy
          ionTorque += tq
        } else if (ws.part.type == VehiclePartType.PROPELLER) {
          val propThrust = propellerCommands[ws.part.id] ?: continue
          if (abs(propThrust) <= 0.01f) continue
          val topGrid = VehicleHitboxes.partTopDirectionGridDeg(ws.part.effectiveRotationDeg)
          val localFwdX = topGrid.x
          val localFwdY = -topGrid.y
          val cosE = cos(ws.effectiveAngleRad)
          val sinE = sin(ws.effectiveAngleRad)
          val fwdX = localFwdX * cosE - localFwdY * sinE
          val fwdY = localFwdX * sinE + localFwdY * cosE
          val waterMult = if (layer == GroundsLayer.SEA && body.submergedRatio > 0.1f) 1.25f else 1f
          val fx = fwdX * propThrust * waterMult
          val fy = fwdY * propThrust * waterMult
          val rx = ws.center.x - body.comX
          val ry = ws.center.y - body.comY
          val tq = rx * fy - ry * fx
          body.vx += (fx * dt) * invMass
          body.vy += (fy * dt) * invMass
          body.angularVelocity += (tq * dt) * invInertia
          ionForceX += fx
          ionForceY += fy
          ionTorque += tq
        }
      }
    }

    // 3b. V2.6 Calm ripple-reactive Buoyancy physics (Buoyancy x weight) when in Layer 2 (Sea)
    var totalBuoyancy = 0f
    var totalSubWeight = 0f
    var totalPartWeight = 0f
    var buoyTorque = 0f
    if (layer == GroundsLayer.SEA) {
      for (ws in body.worldShapes) {
        val partWeight = ws.part.mass * abs(GroundsTerrain.GRAVITY)
        totalPartWeight += partWeight
        val partH = (ws.maxY - ws.minY).coerceAtLeast(0.25f)
        val waterY = GroundsTerrain.seaWaveHeightAt(ws.center.x, timeSec, activeRipples)
        val submergedFrac = ((waterY - ws.minY) / partH).coerceIn(0f, 1f)
        if (submergedFrac > 0f) {
          val buoyF = (ws.part.type.buoyancyFactor * partWeight) * submergedFrac
          totalBuoyancy += buoyF
          totalSubWeight += partWeight * submergedFrac
          val rx = ws.center.x - body.comX
          val ry = ws.center.y - body.comY
          body.vy += (buoyF * dt) * invMass
          val tq = rx * buoyF
          buoyTorque += tq
          body.angularVelocity += (tq * dt) * invInertia
          val slope = (GroundsTerrain.seaWaveHeightAt(ws.center.x + 0.5f, timeSec, activeRipples) -
            GroundsTerrain.seaWaveHeightAt(ws.center.x - 0.5f, timeSec, activeRipples))
          body.vx -= slope * submergedFrac * 1.4f * dt
          val partFrac = (partWeight / props.totalWeight.coerceAtLeast(1f)) * submergedFrac
          val waterLinDamp = (1f - 2.35f * partFrac * dt).coerceIn(0.4f, 1f)
          val waterAngDamp = (1f - 2.85f * partFrac * dt).coerceIn(0.4f, 1f)
          body.vx *= waterLinDamp
          body.vy *= waterLinDamp
          body.angularVelocity *= waterAngDamp
          if (abs(ry) > 0.05f && (ws.part.type == VehiclePartType.WHEEL_2X2 || ws.part.type == VehiclePartType.TRACKS)) {
            val cmd = wheelCommands[ws.part.id]
            if (cmd != null) {
              body.vx += cmd.first * 0.28f * submergedFrac * dt
            }
          }
        }
      }
      body.buoyancyForce = totalBuoyancy
      body.submergedRatio = if (totalPartWeight > 0f) (totalSubWeight / totalPartWeight).coerceIn(0f, 1f) else 0f
    } else {
      body.buoyancyForce = 0f
      body.submergedRatio = 0f
    }

    // 4. Collect exact shape contacts against terrain (Layer 1) or sea floor (Layer 2)
    contacts.clear()
    var groundedWheels = 0
    val cosB = cos(body.angleRad)
    val sinB = sin(body.angleRad)
    val bodyLocalVx = body.vx * cosB + body.vy * sinB

    for (ws in body.worldShapes) {
      if (ws.part.type == VehiclePartType.CASTER && abs(bodyLocalVx) > 0.08f) {
        body.casterFlipDir[ws.part.id] = if (bodyLocalVx > 0f) 1f else -1f
      }

      // Skip static polygon bottom friction for Tracks so the flush driven rollers carry & propel the vehicle
      val skipStaticVertices =
        ws.part.type == VehiclePartType.TRACKS && ws.extraWheelCenters.isNotEmpty()
      if (!skipStaticVertices) {
        val verts = ws.vertices
        val vCount = verts.size
        for (i in 0 until vCount) {
          val v = verts[i]
          addTerrainVertexContact(v, body, ws, contacts, layer)
          val next = verts[(i + 1) % vCount]
          if (hypot(next.x - v.x, next.y - v.y) > 1.25f) {
            val mid = Vec2f((v.x + next.x) * 0.5f, (v.y + next.y) * 0.5f)
            addTerrainVertexContact(mid, body, ws, contacts, layer)
          }
        }
      }

      // Primary circular tire / caster contact
      val wc = ws.wheelCenter
      if (wc != null && ws.wheelRadius > 0f) {
        val n =
          if (layer == GroundsLayer.SEA) GroundsTerrain.seaFloorNormalAt(wc.x)
          else GroundsTerrain.terrainNormalAt(wc.x)
        val groundCenter =
          if (layer == GroundsLayer.SEA) GroundsTerrain.seaFloorHeightAt(wc.x)
          else GroundsTerrain.terrainHeightAt(wc.x)
        val distToPlane = (wc.y - groundCenter) * n.y
        val pen = ws.wheelRadius - distToPlane
        if (pen >= -0.02f) {
          val cpx = wc.x - n.x * ws.wheelRadius
          val cpy = wc.y - n.y * ws.wheelRadius
          val gAtContact =
            if (layer == GroundsLayer.SEA) GroundsTerrain.seaFloorHeightAt(cpx)
            else GroundsTerrain.terrainHeightAt(cpx)
          val refinedPen = max(pen, (gAtContact - cpy) * n.y)
          groundedWheels++
          body.groundedWheelIds.add(ws.part.id)
          contacts.add(
            ContactPoint(
              wx = cpx,
              wy = cpy,
              rx = cpx - body.comX,
              ry = cpy - body.comY,
              nx = n.x,
              ny = n.y,
              tx = n.y,
              ty = -n.x,
              penetration = refinedPen.coerceAtLeast(0f),
              restitution = ws.restitution,
              friction = ws.friction,
              isWheel = true,
              wheelPart = ws.part,
              wheelRadius = ws.wheelRadius,
            ),
          )
        }
      }

      // Dual/triple end rollers for Tracks
      if (ws.extraWheelCenters.isNotEmpty() && ws.extraWheelRadius > 0f) {
        var anyRollerGrounded = false
        for (rc in ws.extraWheelCenters) {
          val n =
            if (layer == GroundsLayer.SEA) GroundsTerrain.seaFloorNormalAt(rc.x)
            else GroundsTerrain.terrainNormalAt(rc.x)
          val groundCenter =
            if (layer == GroundsLayer.SEA) GroundsTerrain.seaFloorHeightAt(rc.x)
            else GroundsTerrain.terrainHeightAt(rc.x)
          val distToPlane = (rc.y - groundCenter) * n.y
          val pen = ws.extraWheelRadius - distToPlane
          if (pen >= -0.02f) {
            val cpx = rc.x - n.x * ws.extraWheelRadius
            val cpy = rc.y - n.y * ws.extraWheelRadius
            val gAtContact =
              if (layer == GroundsLayer.SEA) GroundsTerrain.seaFloorHeightAt(cpx)
              else GroundsTerrain.terrainHeightAt(cpx)
            val refinedPen = max(pen, (gAtContact - cpy) * n.y)
            anyRollerGrounded = true
            contacts.add(
              ContactPoint(
                wx = cpx,
                wy = cpy,
                rx = cpx - body.comX,
                ry = cpy - body.comY,
                nx = n.x,
                ny = n.y,
                tx = n.y,
                ty = -n.x,
                penetration = refinedPen.coerceAtLeast(0f),
                restitution = ws.restitution,
                friction = ws.friction,
                isWheel = true,
                wheelPart = ws.part,
                wheelRadius = ws.extraWheelRadius,
              ),
            )
          }
        }
        if (anyRollerGrounded) {
          groundedWheels++
          body.groundedWheelIds.add(ws.part.id)
        }
      }
    }

    body.groundedContacts = contacts.size
    body.wheelCountGrounded = groundedWheels

    var tickForceX = ionForceX
    var tickForceY = props.totalMass * GroundsTerrain.GRAVITY + totalBuoyancy + ionForceY
    var tickFriction = 0f
    var tickTorque = buoyTorque + ionTorque
    var speedSum = 0f
    var torqueSum = 0f
    var drivenCount = 0

    // 4b. Suspension spring-damper restoring force & live compression visual ratio (skip allocation if none)
    if (body.hasSuspension) {
      val nextCompressions = HashMap<String, Float>()
      for (c in contacts) {
        val susPart = c.suspensionPart ?: continue
        val maxStroke = (susPart.height * 0.48f).coerceAtLeast(0.25f)
        val compression = c.penetration.coerceIn(0f, maxStroke)
        val ratio = (compression / maxStroke).coerceIn(0f, 1f) * 0.48f
        val prevRatio = nextCompressions[susPart.id] ?: 0f
        if (ratio > prevRatio) nextCompressions[susPart.id] = ratio

        if (compression > 0.005f) {
          val vpx = body.vx - body.angularVelocity * c.ry
          val vpy = body.vy + body.angularVelocity * c.rx
          val vn = vpx * c.nx + vpy * c.ny
          val k = susPart.suspensionStiffness.coerceIn(10f, 200f) * 1.45f
          val d = susPart.suspensionDamping.coerceIn(1f, 40f) * 1.15f
          val springForce = (k * compression - d * vn).coerceIn(0f, 800f)
          val fx = c.nx * springForce
          val fy = c.ny * springForce
          body.vx += (fx * dt) * invMass
          body.vy += (fy * dt) * invMass
          val tq = c.rx * fy - c.ry * fx
          body.angularVelocity += (tq * dt) * invInertia
          tickForceX += fx
          tickForceY += fy
          tickTorque += tq
        }
      }
      body.suspensionCompressions = nextCompressions
    }

    // 5. Symmetric Sequential Impulse Solver with V3.05 flat-landing manifold stabilization:
    // prevents falling flat bodies from kicking into sudden rotation ("almost alive") on ground touch,
    // and locks resting bodies cleanly so angle degrees never jitter on flat ground.
    if (contacts.isNotEmpty()) {
      for (c in contacts) {
        val vpx0 = body.vx - body.angularVelocity * c.ry
        val vpy0 = body.vy + body.angularVelocity * c.rx
        val vn0 = vpx0 * c.nx + vpy0 * c.ny
        c.restitutionBias = if (vn0 < -RESTING_BOUNCE_THRESHOLD) -c.restitution * vn0 else 0f
      }
      val cCount = contacts.size

      // Pre-stabilize simultaneous flat impact straight through COM so left/right corners decelerate together
      if (cCount >= 2 && abs(body.angularVelocity) < 0.35f) {
        var minWy = Float.POSITIVE_INFINITY
        var maxWy = Float.NEGATIVE_INFINITY
        var minRx = Float.POSITIVE_INFINITY
        var maxRx = Float.NEGATIVE_INFINITY
        var sumNy = 0f
        var sumVn = 0f
        var sumBias = 0f
        var flatCount = 0
        for (c in contacts) {
          if (c.ny > 0.90f) {
            flatCount++
            sumNy += c.ny
            val vpx = body.vx - body.angularVelocity * c.ry
            val vpy = body.vy + body.angularVelocity * c.rx
            sumVn += vpx * c.nx + vpy * c.ny
            sumBias += c.restitutionBias
            if (c.wy < minWy) minWy = c.wy
            if (c.wy > maxWy) maxWy = c.wy
            if (c.rx < minRx) minRx = c.rx
            if (c.rx > maxRx) maxRx = c.rx
          }
        }
        val anyDriven = contacts.any { it.isWheel && it.wheelPart != null && wheelCommands[it.wheelPart.id] != null }
        val spansCom = minRx < -0.05f && maxRx > 0.05f
        val levelManifold = flatCount >= 2 && (maxWy - minWy) < 0.09f
        if (spansCom && levelManifold && !anyDriven) {
          val avgVn = sumVn / flatCount
          val avgBias = sumBias / flatCount
          if (avgVn < -0.2f) {
            val dvN = -(avgVn - avgBias)
            body.vy += dvN
            // Zero any tiny asymmetric impact spin on a dead-flat landing
            body.angularVelocity *= 0.1f
            // Seed normal impulse share and damp residual restitution bias
            val shareJn = if (invMass > 1e-6f) (dvN / invMass) / flatCount else 0f
            for (c in contacts) {
              if (c.ny > 0.90f) {
                c.restitutionBias = 0f
                c.normalImpulseSum = max(c.normalImpulseSum, shareJn)
              }
            }
          }
        }
      }

      repeat(VELOCITY_ITERATIONS) { iter ->
        val forward = iter % 2 == 0
        for (stepIdx in 0 until cCount) {
          val c = contacts[if (forward) stepIdx else cCount - 1 - stepIdx]
          val vpx = body.vx - body.angularVelocity * c.ry
          val vpy = body.vy + body.angularVelocity * c.rx
          val vn = vpx * c.nx + vpy * c.ny

          val rCrossN = c.rx * c.ny - c.ry * c.nx
          val effMassN = invMass + rCrossN * rCrossN * invInertia
          if (effMassN <= 1e-6f) continue

          val rawJn = -(vn - c.restitutionBias) / effMassN
          val oldSum = c.normalImpulseSum
          val newSum = max(oldSum + rawJn, 0f)
          val jn = newSum - oldSum
          c.normalImpulseSum = newSum

          val impNx = jn * c.nx
          val impNy = jn * c.ny
          body.vx += impNx * invMass
          body.vy += impNy * invMass
          body.angularVelocity += (c.rx * impNy - c.ry * impNx) * invInertia

          // Tangential impulse (wheel drive motor or passive friction)
          val vpx2 = body.vx - body.angularVelocity * c.ry
          val vpy2 = body.vy + body.angularVelocity * c.rx
          val vt = vpx2 * c.tx + vpy2 * c.ty

          val rCrossT = c.rx * c.ty - c.ry * c.tx
          val effMassT = invMass + rCrossT * rCrossT * invInertia
          if (effMassT <= 1e-6f) continue

          val wheelCmd = if (c.isWheel && c.wheelPart != null) wheelCommands[c.wheelPart.id] else null
          val jt: Float =
            if (wheelCmd != null) {
              val (targetLinear, wheelTorque) = wheelCmd
              val radius = max(c.wheelRadius, 0.45f)
              val gripCoef = if (c.wheelPart!!.type == VehiclePartType.TRACKS) 1.32f else 0.92f
              val tractionLimit = c.normalImpulseSum * gripCoef
              val motorLimit = (wheelTorque / radius) * dt * 1.95f
              val maxDrive = min(tractionLimit, motorLimit)
              val desiredJt = (targetLinear - vt) / effMassT * 0.50f
              if (iter == VELOCITY_ITERATIONS - 1) {
                val slip = abs(targetLinear - vt)
                body.wheelSlipAccum[c.wheelPart.id] = (body.wheelSlipAccum[c.wheelPart.id] ?: 0f) + slip
              }
              desiredJt.coerceIn(-maxDrive, maxDrive)
            } else {
              val coeff =
                when {
                  c.wheelPart?.type == VehiclePartType.CASTER -> 0.03f
                  c.wheelPart?.type == VehiclePartType.TRACKS -> 0.08f
                  c.isWheel -> 0.11f
                  else -> c.friction
                }
              val maxF = coeff * c.normalImpulseSum
              if (c.isWheel && c.wheelPart != null && iter == VELOCITY_ITERATIONS - 1) {
                body.wheelSlipAccum[c.wheelPart.id] = (body.wheelSlipAccum[c.wheelPart.id] ?: 0f) + abs(vt) * 0.2f
              }
              (-vt / effMassT).coerceIn(-maxF, maxF)
            }

          val impTx = jt * c.tx
          val impTy = jt * c.ty
          body.vx += impTx * invMass
          body.vy += impTy * invMass
          val dOmega = (c.rx * impTy - c.ry * impTx) * invInertia
          body.angularVelocity += dOmega

          if (iter == VELOCITY_ITERATIONS - 1) {
            tickForceX += (impNx + impTx) / dt
            tickForceY += (impNy + impTy) / dt
            tickFriction += if (wheelCmd == null) impTx / dt else 0f
            tickTorque += (c.rx * (impNy + impTy) - c.ry * (impNx + impTx)) / dt
          }
        }
      }

      for (c in contacts) {
        if (c.isWheel && c.wheelPart != null) {
          val cmd = wheelCommands[c.wheelPart.id]
          if (cmd != null) {
            drivenCount++
            speedSum += cmd.first
            torqueSum += cmd.second
          }
        }
      }

      // 6. Positional correction against terrain
      var maxPen = 0f
      var pushNx = 0f
      var pushNy = 1f
      for (c in contacts) {
        if (c.penetration > maxPen) {
          maxPen = c.penetration
          pushNx = c.nx
          pushNy = c.ny
        }
      }
      val corr = max(maxPen - PENETRATION_SLOP, 0f) * POS_CORRECTION_PERCENT
      if (corr > 0f) {
        body.comX += pushNx * corr
        body.comY += pushNy * corr
      }

      // V3.05: Stronger resting sleep & flat slope angle settle so degrees never jitter on ground
      if (drivenCount == 0 && abs(body.vx) < 0.08f && abs(body.vy) < 0.14f && abs(body.angularVelocity) < 0.12f) {
        val slope = GroundsTerrain.terrainSlopeAngleAt(body.comX)
        if (abs(slope) < 0.14f || contacts.size >= 2) {
          body.vx = if (abs(body.vx) < 0.03f) 0f else body.vx * 0.15f
          body.vy = if (abs(body.vy) < 0.04f) 0f else body.vy * 0.15f
          body.angularVelocity = if (abs(body.angularVelocity) < 0.035f) 0f else body.angularVelocity * 0.15f
          if (body.angularVelocity == 0f && contacts.size >= 2) {
            val angleErr = wrapAngleRad(body.angleRad - slope)
            if (abs(angleErr) < 0.035f) {
              body.angleRad = slope
            }
          }
        }
      }
    }

    // 7. Safety velocity clamps (high cap so 750+ sps dense-wind barrier triggers naturally)
    body.vx = body.vx.coerceIn(-1200f, 1200f)
    body.vy = body.vy.coerceIn(-1200f, 1200f)
    body.angularVelocity = body.angularVelocity.coerceIn(-18f, 18f)

    // 8. Wheel spin visual angle (uses precomputed avgWheelRadius — zero allocation)
    if (body.hasWheels) {
      val spinLinear = if (drivenCount > 0 && body.wheelCountGrounded == 0) speedSum / drivenCount else body.vx
      body.wheelAngleRad = (((body.wheelAngleRad + (spinLinear * dt) / body.avgWheelRadius) % TWO_PI) + TWO_PI) % TWO_PI
    }

    body.netForceX = tickForceX
    body.netForceY = tickForceY
    body.frictionForce = tickFriction
    body.netTorque = tickTorque
    body.activeSpeedCmd = if (drivenCount > 0) speedSum / drivenCount else 0f
    body.activeTorqueCmd = if (drivenCount > 0) torqueSum / drivenCount else 0f
  }

  private fun addTerrainVertexContact(
    v: Vec2f,
    body: MutableBody,
    ws: WorldPartShape,
    contacts: MutableList<ContactPoint>,
    layer: GroundsLayer,
  ) {
    val groundY =
      if (layer == GroundsLayer.SEA) GroundsTerrain.seaFloorHeightAt(v.x)
      else GroundsTerrain.terrainHeightAt(v.x)
    if (v.y <= groundY + 0.03f) {
      val n =
        if (layer == GroundsLayer.SEA) GroundsTerrain.seaFloorNormalAt(v.x)
        else GroundsTerrain.terrainNormalAt(v.x)
      val pen = (groundY - v.y) * n.y
      if (pen >= -0.03f) {
        contacts.add(
          ContactPoint(
            wx = v.x,
            wy = v.y,
            rx = v.x - body.comX,
            ry = v.y - body.comY,
            nx = n.x,
            ny = n.y,
            tx = n.y,
            ty = -n.x,
            penetration = pen.coerceAtLeast(0f),
            restitution = ws.restitution,
            friction = ws.friction,
            isWheel = false,
            suspensionPart = if (ws.part.type == VehiclePartType.SUSPENSION) ws.part else null,
          ),
        )
      }
    }
  }

  /**
   * Resolves true impulse + friction + positional separation between every pair of distinct
   * welded / weld-tool rigid bodies so they collide, bounce, stack, and never pass through each other.
   */
  private fun resolveBodyVsBodyCollisions(
    bodies: List<MutableBody>,
    bodyContacts: MutableList<BodyContact>,
  ) {
    bodyContacts.clear()
    for (i in 0 until bodies.size) {
      for (j in i + 1 until bodies.size) {
        BodyCollisionSolver.detectPairContacts(
          shapesA = bodies[i].worldShapes,
          shapesB = bodies[j].worldShapes,
          bodyAIdx = i,
          bodyBIdx = j,
          out = bodyContacts,
        )
      }
    }
    if (bodyContacts.isEmpty()) return

    // Precompute restitution target separating velocity once per contact (Erin Catto sequential impulse)
    for (c in bodyContacts) {
      val a = bodies[c.bodyAIdx]
      val b = bodies[c.bodyBIdx]
      val rAx = c.wx - a.comX
      val rAy = c.wy - a.comY
      val rBx = c.wx - b.comX
      val rBy = c.wy - b.comY
      val vn0 =
        ((b.vx - b.angularVelocity * rBy) - (a.vx - a.angularVelocity * rAy)) * c.nx +
          ((b.vy + b.angularVelocity * rBx) - (a.vy + a.angularVelocity * rAx)) * c.ny
      c.restitutionBias = if (vn0 < -RESTING_BOUNCE_THRESHOLD) -c.restitution * vn0 else 0f
    }

    val bcCount = bodyContacts.size
    repeat(VELOCITY_ITERATIONS) { iter ->
      val forward = iter % 2 == 0
      for (stepIdx in 0 until bcCount) {
        val c = bodyContacts[if (forward) stepIdx else bcCount - 1 - stepIdx]
        val a = bodies[c.bodyAIdx]
        val b = bodies[c.bodyBIdx]
        val invMassA = 1f / a.cluster.massProps.totalMass
        val invMassB = 1f / b.cluster.massProps.totalMass
        val invInertiaA = 1f / a.cluster.massProps.inertia
        val invInertiaB = 1f / b.cluster.massProps.inertia

        val rAx = c.wx - a.comX
        val rAy = c.wy - a.comY
        val rBx = c.wx - b.comX
        val rBy = c.wy - b.comY

        val vAx = a.vx - a.angularVelocity * rAy
        val vAy = a.vy + a.angularVelocity * rAx
        val vBx = b.vx - b.angularVelocity * rBy
        val vBy = b.vy + b.angularVelocity * rBx

        val rvx = vBx - vAx
        val rvy = vBy - vAy
        val vn = rvx * c.nx + rvy * c.ny

        val rACrossN = rAx * c.ny - rAy * c.nx
        val rBCrossN = rBx * c.ny - rBy * c.nx
        val effMassN =
          invMassA + invMassB +
            rACrossN * rACrossN * invInertiaA +
            rBCrossN * rBCrossN * invInertiaB
        if (effMassN <= 1e-6f) continue

        val rawJn = -(vn - c.restitutionBias) / effMassN
        val oldSum = c.normalImpulseSum
        val newSum = max(oldSum + rawJn, 0f)
        val jn = newSum - oldSum
        c.normalImpulseSum = newSum

        val impNx = jn * c.nx
        val impNy = jn * c.ny
        a.vx -= impNx * invMassA
        a.vy -= impNy * invMassA
        a.angularVelocity -= (rAx * impNy - rAy * impNx) * invInertiaA
        b.vx += impNx * invMassB
        b.vy += impNy * invMassB
        b.angularVelocity += (rBx * impNy - rBy * impNx) * invInertiaB

        // Tangential friction impulse
        val vAx2 = a.vx - a.angularVelocity * rAy
        val vAy2 = a.vy + a.angularVelocity * rAx
        val vBx2 = b.vx - b.angularVelocity * rBy
        val vBy2 = b.vy + b.angularVelocity * rBx
        val rvx2 = vBx2 - vAx2
        val rvy2 = vBy2 - vAy2
        val tx = -c.ny
        val ty = c.nx
        val vt = rvx2 * tx + rvy2 * ty

        val rACrossT = rAx * ty - rAy * tx
        val rBCrossT = rBx * ty - rBy * tx
        val effMassT =
          invMassA + invMassB +
            rACrossT * rACrossT * invInertiaA +
            rBCrossT * rBCrossT * invInertiaB
        if (effMassT <= 1e-6f) continue

        val maxF = c.friction * c.normalImpulseSum
        val jt = (-vt / effMassT).coerceIn(-maxF, maxF)
        val impTx = jt * tx
        val impTy = jt * ty

        a.vx -= impTx * invMassA
        a.vy -= impTy * invMassA
        a.angularVelocity -= (rAx * impTy - rAy * impTx) * invInertiaA
        b.vx += impTx * invMassB
        b.vy += impTy * invMassB
        b.angularVelocity += (rBx * impTy - rBy * impTx) * invInertiaB
      }
    }

    // Positional separation (weighted by inverse mass) + keep bodies above terrain
    for (c in bodyContacts) {
      val corr = max(c.penetration - PENETRATION_SLOP, 0f) * POS_CORRECTION_PERCENT
      if (corr <= 0f) continue
      val a = bodies[c.bodyAIdx]
      val b = bodies[c.bodyBIdx]
      val invMassA = 1f / a.cluster.massProps.totalMass
      val invMassB = 1f / b.cluster.massProps.totalMass
      val invSum = invMassA + invMassB
      if (invSum <= 1e-6f) continue
      val shareA = corr * (invMassA / invSum)
      val shareB = corr * (invMassB / invSum)
      a.comX -= c.nx * shareA
      a.comY -= c.ny * shareA
      b.comX += c.nx * shareB
      b.comY += c.ny * shareB
    }

    // Safety clamps after body-body collision impulses
    for (b in bodies) {
      b.vx = b.vx.coerceIn(-1200f, 1200f)
      b.vy = b.vy.coerceIn(-1200f, 1200f)
      b.angularVelocity = b.angularVelocity.coerceIn(-18f, 18f)
    }
  }

  /**
   * Computes live hidden-vision cone detections for every [VehiclePartType.RADAR]
   * and [VehiclePartType.HEAT_SEEKER_RADAR] across all bodies.
   */
  private fun computeRadarTargets(bodies: List<MutableBody>): Map<String, Pair<Float, Float>> {
    val result = LinkedHashMap<String, Pair<Float, Float>>()
    for (ownerBodyIdx in bodies.indices) {
      val owner = bodies[ownerBodyIdx]
      for (ws in owner.worldShapes) {
        val part = ws.part
        val isHeatSeeker = part.type == VehiclePartType.HEAT_SEEKER_RADAR
        if (part.type != VehiclePartType.RADAR && !isHeatSeeker) continue

        // Forward direction in physics world space (Y-up) rotated by part rotation + body + servo angle
        val topGrid = VehicleHitboxes.partTopDirectionGrid(part.rotationSteps)
        val localFwdX = topGrid.x
        val localFwdY = -topGrid.y
        val cosE = cos(ws.effectiveAngleRad)
        val sinE = sin(ws.effectiveAngleRad)
        val fwdX = localFwdX * cosE - localFwdY * sinE
        val fwdY = localFwdX * sinE + localFwdY * cosE

        val visionDeg = part.radarVisionDegrees.coerceIn(5f, 360f)
        val cosHalfFov =
          if (visionDeg >= 359.5f) -1.0f
          else cos(Math.toRadians((visionDeg * 0.5f).toDouble())).toFloat()

        var bestDist = Float.POSITIVE_INFINITY
        var bestX = 0f
        var bestY = 0f
        var found = false

        for (targetBodyIdx in bodies.indices) {
          // Skip parts belonging to the radar's own welded body so it never self-locks
          if (targetBodyIdx == ownerBodyIdx) continue
          val targetBody = bodies[targetBodyIdx]
          for (tws in targetBody.worldShapes) {
            if (isHeatSeeker) {
              val heat = targetBody.partHeat[tws.part.id] ?: 0f
              if (heat < HEAT_DETECT_THRESHOLD) continue
            }
            val dx = tws.center.x - ws.center.x
            val dy = tws.center.y - ws.center.y
            val distSq = dx * dx + dy * dy
            if (distSq < 0.0025f || distSq > RADAR_MAX_RANGE_SQ) continue
            val dist = sqrt(distSq)
            val dot = (dx * fwdX + dy * fwdY) / dist
            if (dot + 1e-4f >= cosHalfFov && dist < bestDist) {
              bestDist = dist
              bestX = tws.center.x
              bestY = tws.center.y
              found = true
            }
          }
        }

        if (found) {
          result[part.id] = round3(bestX) to round3(bestY)
        }
      }
    }
    return result
  }

  fun wrapAngleRad(angle: Float): Float {
    var a = angle % TWO_PI
    if (a > PI) a -= TWO_PI
    if (a <= -PI) a += TWO_PI
    return a
  }

  private fun sanitize(value: Float, fallback: Float = 0f): Float =
    if (value.isNaN() || value.isInfinite()) fallback else value
}
