package com.example.circuit.engine.physics

import com.example.circuit.model.CircuitComponent
import com.example.circuit.model.GroundsLayer
import com.example.circuit.model.GroundsParticleKind
import com.example.circuit.model.GroundsPhysicsState
import com.example.circuit.model.GroundsVfxParticle
import com.example.circuit.model.RigidBodyState
import com.example.circuit.model.SeaRipple
import com.example.circuit.model.ServoGroupState
import com.example.circuit.model.VehicleConnection
import com.example.circuit.model.VehicleConnectionDirection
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
  private const val VELOCITY_ITERATIONS = 4
  private const val PENETRATION_SLOP = 0.012f
  private const val POS_CORRECTION_PERCENT = 0.52f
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
  )

  private data class MutableBody(
    val cluster: BodyCluster,
    var comX: Float,
    var comY: Float,
    var vx: Float,
    var vy: Float,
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

  /** Resolves whether a Separator's `activate` BOOL input is currently triggered. */
  fun resolveSeparatorTriggered(
    separator: VehiclePart,
    connections: List<VehicleConnection>,
    componentsById: Map<String, CircuitComponent>,
  ): Boolean {
    val conn =
      connections.lastOrNull {
        it.direction == VehicleConnectionDirection.LOGICS_TO_VEHICLE &&
          it.toVehiclePartId == separator.id &&
          it.toInputId == "activate"
      } ?: return false
    val src = componentsById[conn.fromComponentId]?.runtime?.outputs?.get(conn.fromPortId) ?: return false
    return when (src) {
      is com.example.circuit.model.SignalValue.BoolVal -> src.value
      is com.example.circuit.model.SignalValue.NumberVal -> !src.value.isNaN() && src.value > 0.5
      else -> false
    }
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
  ): GroundsPhysicsState {
    if (clusters.isEmpty()) return GroundsPhysicsState(layer = layer, seaTimeSec = simTimeSec + dtSec)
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

    // Check newly triggered Separator parts (rising edge only)
    val allInputParts = allParts.ifEmpty { clusters.flatMap { it.parts } }
    val newlyTriggeredSeparators =
      allInputParts.filter { part ->
        part.type == VehiclePartType.SEPARATOR &&
          part.id !in state.triggeredSeparatorIds &&
          resolveSeparatorTriggered(part, connections, componentsById)
      }
    val nextTriggeredSeparators =
      if (newlyTriggeredSeparators.isNotEmpty()) {
        state.triggeredSeparatorIds + newlyTriggeredSeparators.map { it.id }
      } else {
        state.triggeredSeparatorIds
      }
    val effectiveClusters =
      if (newlyTriggeredSeparators.isNotEmpty()) {
        VehicleHitboxes.clusterParts(allInputParts, welds, nextTriggeredSeparators)
      } else {
        clusters
      }
    val didSplitFromSeparator = newlyTriggeredSeparators.isNotEmpty()

    val existingById = state.bodies.associateBy { it.bodyId }
    val primaryCluster = effectiveClusters.first()
    val baselineBottomGridY = primaryCluster.massProps.maxBottomGridY
    val primaryComGridX = primaryCluster.massProps.comGridX

    // Pre-resolve wheel, Ionex, and Servo commands once per tick (including Easy Mode direct keybinds)
    val wheelCommands = HashMap<String, Pair<Float, Float>>() // partId -> (targetLinearSpeed, torque)
    val ionexCommands = HashMap<String, Pair<Float, Float>>() // partId -> (rawThrust, powerPct)
    val activeIonexThrust = LinkedHashMap<String, Float>()
    val servoTargets = HashMap<String, Float>()
    var hasAnyActiveIonex = false
    var hasAnyRadar = false
    val checkKeybinds = easyModeEnabled && activeKeybindGroupKeys.isNotEmpty()
    for (cluster in effectiveClusters) {
      for (part in cluster.parts) {
        when (part.type) {
          VehiclePartType.WHEEL_2X2 -> {
            val radius = (part.width.coerceIn(1f, 5f) * 0.5f)
            if (checkKeybinds) {
              val revActive =
                makeKeybindGroupKey(part.type, part.wheelReverseKeybind) in activeKeybindGroupKeys
              val fwdActive =
                makeKeybindGroupKey(part.type, part.wheelForwardKeybind) in activeKeybindGroupKeys
              if (revActive || fwdActive) {
                val dir = (if (fwdActive) 1f else 0f) + (if (revActive) -1f else 0f)
                val linearTarget =
                  dir * part.wheelMaxSpeedPreset.coerceIn(5f, 140f) * 0.52f * sqrt(radius)
                val torque = part.wheelTorquePreset.coerceIn(5f, 200f)
                wheelCommands[part.id] = linearTarget to torque
                continue
              }
            }
            if (connections.isNotEmpty()) {
              val spd = resolveWheelSpeedSignal(part, connections, componentsById)
              if (spd != null) {
                val linearTarget = spd.toFloat().coerceIn(-140f, 140f) * 0.52f * sqrt(radius)
                val trqSig = resolveWheelTorqueSignal(part, connections, componentsById)
                val torque =
                  (trqSig?.toFloat() ?: part.wheelTorquePreset.coerceIn(5f, 200f)).coerceIn(0f, 320f)
                wheelCommands[part.id] = linearTarget to torque
              }
            }
          }
          VehiclePartType.IONEX -> {
            if (checkKeybinds && makeKeybindGroupKey(part.type, part.ionexKeybind) in activeKeybindGroupKeys) {
              val rawT = part.ionexThrustPreset.coerceIn(0f, 500f)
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
              ionexCommands[part.id] = tp
              val eff = max(0f, tp.first) * (tp.second.coerceIn(0f, 100f) / 100f)
              if (eff > 0.01f) {
                activeIonexThrust[part.id] = round3(eff)
                hasAnyActiveIonex = true
              }
            }
          }
          VehiclePartType.RADAR,
          VehiclePartType.HEAT_SEEKER_RADAR,
          -> hasAnyRadar = true
          else -> Unit
        }
      }
      if (connections.isNotEmpty()) {
        for (meta in cluster.servoGroups) {
          val servoPart = cluster.parts.find { it.id == meta.servoPartId } ?: continue
          servoTargets[meta.servoPartId] = resolveServoAngleSignal(servoPart, connections, componentsById)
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
        val initialHeat = HashMap<String, Float>(cluster.parts.size)
        for (part in cluster.parts) {
          val prevH = prev?.partHeat?.get(part.id) ?: state.partHeat[part.id] ?: 0f
          initialHeat[part.id] = sanitize(prevH).coerceIn(0f, MAX_PART_HEAT)
        }

        var wheelCount = 0
        var wheelWidthSum = 0f
        var bodyHasSuspension = false
        var bodyHasIonex = false
        for (p in cluster.parts) {
          when (p.type) {
            VehiclePartType.WHEEL_2X2 -> {
              wheelCount++
              wheelWidthSum += p.width
            }
            VehiclePartType.SUSPENSION -> bodyHasSuspension = true
            VehiclePartType.IONEX -> bodyHasIonex = true
            else -> Unit
          }
        }
        val bodyAvgWheelR =
          if (wheelCount > 0) ((wheelWidthSum / wheelCount).coerceAtLeast(0.9f) * 0.5f) else 0.5f

        if (prev != null && prevExact != null) {
          MutableBody(
            cluster = cluster,
            comX = sanitize(prev.comX),
            comY =
              sanitize(
                prev.comY,
                (if (layer == GroundsLayer.SEA) GroundsTerrain.SEA_SURFACE_Y else GroundsTerrain.terrainHeightAt(prev.comX)) + props.comLocalY,
              ),
            vx = sanitize(prev.vx),
            vy = sanitize(prev.vy),
            angleRad = sanitize(prev.angleRad),
            angularVelocity = sanitize(prev.angularVelocity),
            wheelAngleRad = sanitize(prev.wheelAngleRad),
            servoStates = initialServos,
            servoAngularVelocity = initialServoOmegas,
            partHeat = initialHeat,
            hasWheels = wheelCount > 0,
            avgWheelRadius = bodyAvgWheelR,
            hasSuspension = bodyHasSuspension,
            hasIonex = bodyHasIonex,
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
          MutableBody(
            cluster = cluster,
            comX = sanitize(prev.comX) + rx,
            comY = sanitize(prev.comY) + ry,
            vx = sanitize(prev.vx) - pOmega * ry,
            vy = sanitize(prev.vy) + pOmega * rx,
            angleRad = sanitize(prev.angleRad),
            angularVelocity = pOmega,
            wheelAngleRad = sanitize(prev.wheelAngleRad),
            servoStates = initialServos,
            servoAngularVelocity = initialServoOmegas,
            partHeat = initialHeat,
            hasWheels = wheelCount > 0,
            avgWheelRadius = bodyAvgWheelR,
            hasSuspension = bodyHasSuspension,
            hasIonex = bodyHasIonex,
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
          MutableBody(
            cluster = cluster,
            comX = initComX,
            comY = initComY,
            vx = if (idx == 0 && state.bodies.isEmpty()) sanitize(state.vx) else 0f,
            vy = if (idx == 0 && state.bodies.isEmpty()) sanitize(state.vy) else 0f,
            angleRad = if (idx == 0 && state.bodies.isEmpty()) sanitize(state.angleRad) else 0f,
            angularVelocity = if (idx == 0 && state.bodies.isEmpty()) sanitize(state.angularVelocity) else 0f,
            wheelAngleRad = if (idx == 0 && state.bodies.isEmpty()) sanitize(state.wheelAngleRad) else 0f,
            servoStates = initialServos,
            servoAngularVelocity = initialServoOmegas,
            partHeat = initialHeat,
            hasWheels = wheelCount > 0,
            avgWheelRadius = bodyAvgWheelR,
            hasSuspension = bodyHasSuspension,
            hasIonex = bodyHasIonex,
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
        }
      val nextVy =
        when (p.kind) {
          GroundsParticleKind.ION_TRAIL -> p.vy * (1f - 1.4f * totalDt).coerceIn(0f, 1f)
          GroundsParticleKind.STEAM -> p.vy + 1.8f * totalDt
          GroundsParticleKind.BUBBLE -> min(p.vy + 3.2f * totalDt, 4.8f)
        }
      val nextY = p.y + nextVy * totalDt
      if (p.kind == GroundsParticleKind.BUBBLE && layer == GroundsLayer.SEA) {
        val surfaceAt = GroundsTerrain.seaWaveHeightAt(p.x + nextVx * totalDt, nextTimeSec, activeRipples)
        if (nextY >= surfaceAt) continue
      }
      val nextRadius =
        when (p.kind) {
          GroundsParticleKind.ION_TRAIL -> (p.radius * (1f - 0.65f * totalDt)).coerceAtLeast(0.06f)
          GroundsParticleKind.STEAM -> p.radius + 0.55f * totalDt
          GroundsParticleKind.BUBBLE -> p.radius
        }
      nextParticles.add(
        p.copy(
          x = p.x + nextVx * totalDt,
          y = nextY,
          vx = nextVx,
          vy = nextVy,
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
        stepBodyTerrainSubstep(
          body = body,
          bodyIdx = i,
          wheelCommands = wheelCommands,
          ionexCommands = ionexCommands,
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

    // Update Heat physics for all parts (Wheels heat up from motor effort & friction/slip; Sea water cools rapidly)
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
        if (part.type == VehiclePartType.WHEEL_2X2) {
          val cmd = wheelCommands[part.id]
          if (cmd != null) {
            val (targetLinear, torque) = cmd
            h += (abs(torque) * 0.25f + abs(targetLinear) * 1.1f) * totalDt
          }
          if (part.id in body.groundedWheelIds) {
            val avgSlip = (body.wheelSlipAccum[part.id] ?: 0f) / SUBSTEPS
            h += (abs(avgSlip) * WHEEL_SLIP_HEAT_RATE + abs(body.vx) * 0.65f) * totalDt
          }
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
          partBodyAnglesRad = partAngles,
          partHeat = body.partHeat.toMap(),
          maxHeat = round3(bodyMaxHeat),
          buoyancyForce = round3(body.buoyancyForce),
          submergedRatio = round3(body.submergedRatio),
          suspensionCompressions = if (body.suspensionCompressions.isEmpty()) emptyMap() else body.suspensionCompressions.toMap(),
          partWorldCenters = bodyWorldCenters,
        )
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
      activeIonexThrust = activeIonexThrust,
      triggeredSeparatorIds = nextTriggeredSeparators,
      suspensionCompressions = allSuspensionCompressions,
      seaRipples = activeRipples,
      vfxParticles = nextParticles,
      lastBubbleEmitTime = nextLastBubbleEmit,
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

        // Ocean interaction: evaporated steam + evenly spaced bubbles + ripple
        if (layer == GroundsLayer.SEA) {
          val waterY = GroundsTerrain.seaWaveHeightAt(nozzleX, timeSec, activeRipples)
          if (nozzleY <= waterY + 0.5f) {
            // Surface disturbance ripple
            addRippleThrottled(nozzleX, (0.14f + 0.12f * thrustScale), minAgeGap = 0.16f, minDist = 0.9f)

            // Evaporated steam puff rising above surface
            particles.add(
              GroundsVfxParticle(
                kind = GroundsParticleKind.STEAM,
                x = nozzleX + ((timeSec * 31.7f) % 0.4f - 0.2f),
                y = waterY + 0.18f,
                vx = -fwdX * 0.9f,
                vy = 1.6f + 0.7f * thrustScale,
                ageSec = 0f,
                maxAgeSec = 0.75f,
                radius = 0.22f + 0.1f * thrustScale,
              ),
            )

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
    dt: Float,
    contacts: MutableList<ContactPoint>,
    layer: GroundsLayer,
    timeSec: Float,
    activeRipples: List<SeaRipple>,
  ) {
    val props = body.cluster.massProps
    val invMass = body.invMass
    val invInertia = body.invInertia

    // 1. Gravity + light aerodynamic damping
    body.vy += GroundsTerrain.GRAVITY * dt
    val linDrag = (1f - AIR_LINEAR_DRAG * dt).coerceIn(0f, 1f)
    val angDrag = (1f - AIR_ANGULAR_DRAG * dt).coerceIn(0f, 1f)
    body.vx *= linDrag
    body.angularVelocity *= angDrag

    // 2. Integrate position & orientation (free 360°)
    body.comX = (body.comX + body.vx * dt).coerceIn(-100_000f, 100_000f)
    body.comY += body.vy * dt
    body.angleRad = wrapAngleRad(body.angleRad + body.angularVelocity * dt)

    // 3. Transform exact hitboxes INCLUDING Servo child rotations around their Servo pivots
    refreshWorldShapes(body, bodyIdx)

    // 3a. Ionex propulsion thrust applied at each thruster's world center along its rotated axis
    var ionForceX = 0f
    var ionForceY = 0f
    var ionTorque = 0f
    if (body.hasIonex && ionexCommands.isNotEmpty()) {
      for (ws in body.worldShapes) {
        if (ws.part.type != VehiclePartType.IONEX) continue
        val tp = ionexCommands[ws.part.id] ?: continue
        val effThrust = max(0f, tp.first) * (tp.second.coerceIn(0f, 100f) / 100f)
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
          // Gentle ripple slope push when partially submerged
          val slope = (GroundsTerrain.seaWaveHeightAt(ws.center.x + 0.5f, timeSec, activeRipples) -
            GroundsTerrain.seaWaveHeightAt(ws.center.x - 0.5f, timeSec, activeRipples))
          body.vx -= slope * submergedFrac * 1.4f * dt
          // Keep water damping proportional to submerged volume fraction
          val partFrac = (partWeight / props.totalWeight.coerceAtLeast(1f)) * submergedFrac
          val waterLinDamp = (1f - 2.35f * partFrac * dt).coerceIn(0.4f, 1f)
          val waterAngDamp = (1f - 2.85f * partFrac * dt).coerceIn(0.4f, 1f)
          body.vx *= waterLinDamp
          body.vy *= waterLinDamp
          body.angularVelocity *= waterAngDamp
          if (abs(ry) > 0.05f && ws.part.type == VehiclePartType.WHEEL_2X2) {
            val cmd = wheelCommands[ws.part.id]
            if (cmd != null) {
              // Mild paddle propulsion when submerged wheels spin in water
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

    for (ws in body.worldShapes) {
      val verts = ws.vertices
      val vCount = verts.size
      for (i in 0 until vCount) {
        val v = verts[i]
        addTerrainVertexContact(v, body, ws, contacts, layer)
        // Add midpoint sample on longer edges so scaled wide blocks collide cleanly over hills
        val next = verts[(i + 1) % vCount]
        if (hypot(next.x - v.x, next.y - v.y) > 1.25f) {
          val mid = Vec2f((v.x + next.x) * 0.5f, (v.y + next.y) * 0.5f)
          addTerrainVertexContact(mid, body, ws, contacts, layer)
        }
      }

      // Circular wheel tire contact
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

    // 5. Sequential Impulse Solver (Normal + Coulomb Friction + Wheel Traction)
    if (contacts.isNotEmpty()) {
      repeat(VELOCITY_ITERATIONS) { iter ->
        for (c in contacts) {
          val vpx = body.vx - body.angularVelocity * c.ry
          val vpy = body.vy + body.angularVelocity * c.rx
          val vn = vpx * c.nx + vpy * c.ny

          val rCrossN = c.rx * c.ny - c.ry * c.nx
          val effMassN = invMass + rCrossN * rCrossN * invInertia
          if (effMassN <= 1e-6f) continue

          val e = if (vn < -RESTING_BOUNCE_THRESHOLD && iter == 0) c.restitution else 0f
          val rawJn = -(1f + e) * vn / effMassN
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
              val tractionLimit = c.normalImpulseSum * 0.92f
              val motorLimit = (wheelTorque / radius) * dt * 1.85f
              val maxDrive = min(tractionLimit, motorLimit)
              val desiredJt = (targetLinear - vt) / effMassT * 0.48f
              if (iter == VELOCITY_ITERATIONS - 1) {
                val slip = abs(targetLinear - vt)
                body.wheelSlipAccum[c.wheelPart!!.id] = (body.wheelSlipAccum[c.wheelPart.id] ?: 0f) + slip
              }
              desiredJt.coerceIn(-maxDrive, maxDrive)
            } else {
              val coeff = if (c.isWheel) 0.11f else c.friction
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

      // Micro-sleep damp when settled motionless on terrain
      if (drivenCount == 0 && abs(body.vx) < 0.03f && abs(body.vy) < 0.04f && abs(body.angularVelocity) < 0.04f) {
        val slope = abs(GroundsTerrain.terrainSlopeAngleAt(body.comX))
        if (slope < 0.14f || contacts.size >= 2) {
          body.vx *= 0.65f
          body.angularVelocity *= 0.65f
        }
      }
    }

    // 7. Safety velocity clamps
    body.vx = body.vx.coerceIn(-120f, 120f)
    body.vy = body.vy.coerceIn(-120f, 120f)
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
    if (v.y <= groundY + 0.015f) {
      val n =
        if (layer == GroundsLayer.SEA) GroundsTerrain.seaFloorNormalAt(v.x)
        else GroundsTerrain.terrainNormalAt(v.x)
      val pen = (groundY - v.y) * n.y
      if (pen >= -0.015f) {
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

    repeat(VELOCITY_ITERATIONS) {
      for (c in bodyContacts) {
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
      b.vx = b.vx.coerceIn(-120f, 120f)
      b.vy = b.vy.coerceIn(-120f, 120f)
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
