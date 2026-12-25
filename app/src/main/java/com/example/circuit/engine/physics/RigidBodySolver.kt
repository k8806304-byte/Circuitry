package com.example.circuit.engine.physics

import com.example.circuit.model.CircuitComponent
import com.example.circuit.model.GroundsLayer
import com.example.circuit.model.GroundsPhysicsState
import com.example.circuit.model.RigidBodyState
import com.example.circuit.model.ServoGroupState
import com.example.circuit.model.VehicleConnection
import com.example.circuit.model.VehicleConnectionDirection
import com.example.circuit.model.VehiclePart
import com.example.circuit.model.VehiclePartType
import com.example.circuit.model.roundMax3Decimals
import kotlin.math.PI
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
  private const val SUBSTEPS = 3
  private const val VELOCITY_ITERATIONS = 6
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
    var partHeat: MutableMap<String, Float> = HashMap(),
    var wheelSlipAccum: MutableMap<String, Float> = HashMap(),
    var groundedWheelIds: MutableSet<String> = HashSet(),
    var buoyancyForce: Float = 0f,
    var submergedRatio: Float = 0f,
    var worldShapes: List<WorldPartShape> = emptyList(),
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

  fun predictTrajectory(
    startX: Float,
    startY: Float,
    vx: Float,
    vy: Float,
    steps: Int = 10,
    stepSec: Float = 0.14f,
  ): List<Pair<Float, Float>> {
    val speed = hypot(vx, vy)
    if (speed < 0.35f) return emptyList()
    val pts = ArrayList<Pair<Float, Float>>(steps)
    for (i in 1..steps) {
      val t = i * stepSec
      val px = startX + vx * t
      val py = startY + vy * t + 0.5f * GroundsTerrain.GRAVITY * t * t
      val gy = GroundsTerrain.terrainHeightAt(px)
      if (py <= gy) {
        pts.add(roundMax3Decimals(px.toDouble()).toFloat() to roundMax3Decimals(gy.toDouble()).toFloat())
        break
      }
      pts.add(roundMax3Decimals(px.toDouble()).toFloat() to roundMax3Decimals(py.toDouble()).toFloat())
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
        totalMass = roundMax3Decimals(props.totalMass.toDouble()).toFloat(),
        totalWeight = roundMax3Decimals(props.totalWeight.toDouble()).toFloat(),
        inertia = roundMax3Decimals(props.inertia.toDouble()).toFloat(),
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
  ): GroundsPhysicsState {
    if (clusters.isEmpty()) return GroundsPhysicsState(layer = layer, seaTimeSec = simTimeSec + dtSec)
    val totalDt = dtSec.coerceIn(0.004f, 0.055f)
    val nextTimeSec = simTimeSec + totalDt
    val subDt = totalDt / SUBSTEPS
    val componentsById = components.associateBy { it.id }

    val existingById = state.bodies.associateBy { it.bodyId }
    val primaryCluster = clusters.first()
    val baselineBottomGridY = primaryCluster.massProps.maxBottomGridY
    val primaryComGridX = primaryCluster.massProps.comGridX

    // Pre-resolve wheel commands once per tick
    val wheelCommands = HashMap<String, Pair<Float, Float>>() // partId -> (targetLinearSpeed, torque)
    for (cluster in clusters) {
      for (part in cluster.parts) {
        if (part.type == VehiclePartType.WHEEL_2X2) {
          val spd = resolveWheelSpeedSignal(part, connections, componentsById)
          if (spd != null) {
            val radius = (part.width.coerceIn(1f, 5f) * 0.5f)
            val linearTarget = spd.toFloat().coerceIn(-140f, 140f) * 0.52f * sqrt(radius)
            val trqSig = resolveWheelTorqueSignal(part, connections, componentsById)
            val torque = (trqSig?.toFloat() ?: part.wheelTorque.toFloat().coerceIn(8f, 40f)).coerceIn(0f, 320f)
            wheelCommands[part.id] = linearTarget to torque
          }
        }
      }
    }

    val servoTargets = HashMap<String, Float>()
    for (cluster in clusters) {
      for (meta in cluster.servoGroups) {
        val servoPart = cluster.parts.find { it.id == meta.servoPartId } ?: continue
        servoTargets[meta.servoPartId] = resolveServoAngleSignal(servoPart, connections, componentsById)
      }
    }

    val bodies =
      clusters.mapIndexed { idx, cluster ->
        val prev = existingById[cluster.bodyId]
        val props = cluster.massProps
        val initialServos = HashMap<String, ServoGroupState>()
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
        }
        val initialHeat = HashMap<String, Float>(cluster.parts.size)
        for (part in cluster.parts) {
          val prevH = prev?.partHeat?.get(part.id) ?: state.partHeat[part.id] ?: 0f
          initialHeat[part.id] = sanitize(prevH).coerceIn(0f, MAX_PART_HEAT)
        }

        if (prev != null) {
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
            partHeat = initialHeat,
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
            partHeat = initialHeat,
          )
        }
      }

    // Smoothly step Servo sub-group rotations toward target angles
    val maxServoStep = 4.2f * totalDt
    for (body in bodies) {
      for (meta in body.cluster.servoGroups) {
        val cur = body.servoStates[meta.servoPartId] ?: continue
        val diff = wrapAngleRad(cur.targetAngleRad - cur.currentAngleRad)
        val step = diff.coerceIn(-maxServoStep, maxServoStep)
        body.servoStates[meta.servoPartId] = cur.copy(currentAngleRad = wrapAngleRad(cur.currentAngleRad + step))
      }
    }

    // Substepped rigid-body integration, terrain contacts, AND body-vs-body collision resolution
    val contacts = ArrayList<ContactPoint>(32)
    val bodyContacts = ArrayList<BodyContact>(24)
    repeat(SUBSTEPS) {
      for (i in bodies.indices) {
        val body = bodies[i]
        stepBodyTerrainSubstep(body, i, wheelCommands, subDt, contacts, layer, nextTimeSec)
      }
      if (bodies.size >= 2) {
        resolveBodyVsBodyCollisions(bodies, bodyContacts)
      }
    }

    // Refresh final world shapes once per tick for accurate Radar / Heat Seeker Radar scanning & telemetry
    for (i in bodies.indices) {
      val b = bodies[i]
      refreshWorldShapes(b, i)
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
        val roundedH = roundMax3Decimals(h.toDouble()).toFloat()
        body.partHeat[part.id] = roundedH
        allPartHeat[part.id] = roundedH
        if (roundedH > globalMaxHeat) globalMaxHeat = roundedH
      }
      for (ws in body.worldShapes) {
        allPartWorldCenters[ws.part.id] =
          roundMax3Decimals(ws.center.x.toDouble()).toFloat() to
            roundMax3Decimals(ws.center.y.toDouble()).toFloat()
      }
    }

    // Evaluate hidden-vision Radar and Heat Seeker Radar detections across all bodies
    val radarTargets = computeRadarTargets(bodies)

    val allServoAngles = LinkedHashMap<String, Float>()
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
        for (p in body.cluster.parts) {
          partAngles[p.id] = wrapAngleRad(body.angleRad)
        }
        for ((servoId, sState) in body.servoStates) {
          allServoAngles[servoId] = sState.currentAngleRad
          for (cid in sState.controlledPartIds) {
            partAngles[cid] = wrapAngleRad(body.angleRad - sState.currentAngleRad)
          }
        }
        val bodyWorldCenters = LinkedHashMap<String, Pair<Float, Float>>(body.worldShapes.size)
        for (ws in body.worldShapes) {
          bodyWorldCenters[ws.part.id] =
            roundMax3Decimals(ws.center.x.toDouble()).toFloat() to
              roundMax3Decimals(ws.center.y.toDouble()).toFloat()
        }
        val bodyMaxHeat = body.partHeat.values.maxOrNull() ?: 0f

        RigidBodyState(
          bodyId = body.cluster.bodyId,
          partIds = body.cluster.parts.map { it.id },
          comX = roundMax3Decimals(body.comX.toDouble()).toFloat(),
          comY = roundMax3Decimals(body.comY.toDouble()).toFloat(),
          vx = roundMax3Decimals(body.vx.toDouble()).toFloat(),
          vy = roundMax3Decimals(body.vy.toDouble()).toFloat(),
          angleRad = wrapAngleRad(body.angleRad),
          angularVelocity = roundMax3Decimals(body.angularVelocity.toDouble()).toFloat(),
          wheelAngleRad = body.wheelAngleRad,
          totalMass = roundMax3Decimals(props.totalMass.toDouble()).toFloat(),
          totalWeight = roundMax3Decimals(props.totalWeight.toDouble()).toFloat(),
          inertia = roundMax3Decimals(props.inertia.toDouble()).toFloat(),
          comGridX = props.comGridX,
          comGridY = props.comGridY,
          netForceX = roundMax3Decimals(body.netForceX.toDouble()).toFloat(),
          netForceY = roundMax3Decimals(body.netForceY.toDouble()).toFloat(),
          frictionForce = roundMax3Decimals(body.frictionForce.toDouble()).toFloat(),
          netTorque = roundMax3Decimals(body.netTorque.toDouble()).toFloat(),
          momentumX = roundMax3Decimals(momX.toDouble()).toFloat(),
          momentumY = roundMax3Decimals(momY.toDouble()).toFloat(),
          momentumMag = roundMax3Decimals(momMag.toDouble()).toFloat(),
          speed = roundMax3Decimals(speed.toDouble()).toFloat(),
          trajectoryPoints = trajectory,
          groundedContacts = body.groundedContacts,
          wheelCountGrounded = body.wheelCountGrounded,
          isBalanced = isBalanced,
          isTipping = isTipping,
          activeSpeedCmd = roundMax3Decimals(body.activeSpeedCmd.toDouble()).toFloat(),
          activeTorqueCmd = roundMax3Decimals(body.activeTorqueCmd.toDouble()).toFloat(),
          servoStates = body.servoStates.toMap(),
          partBodyAnglesRad = partAngles,
          partHeat = body.partHeat.toMap(),
          maxHeat = roundMax3Decimals(bodyMaxHeat.toDouble()).toFloat(),
          buoyancyForce = roundMax3Decimals(body.buoyancyForce.toDouble()).toFloat(),
          submergedRatio = roundMax3Decimals(body.submergedRatio.toDouble()).toFloat(),
          partWorldCenters = bodyWorldCenters,
        )
      }

    val primary = nextBodyStates.first()
    val primaryProps = primaryCluster.massProps
    val vehicleBottomY = primary.comY - primaryProps.comLocalY
    return GroundsPhysicsState(
      layer = layer,
      vehicleX = primary.comX,
      vehicleY = roundMax3Decimals(vehicleBottomY.toDouble()).toFloat(),
      vx = primary.vx,
      vy = primary.vy,
      angleRad = primary.angleRad,
      angularVelocity = primary.angularVelocity,
      wheelAngleRad = primary.wheelAngleRad,
      activeSpeedCmd = primary.activeSpeedCmd,
      activeTorqueCmd = primary.activeTorqueCmd,
      totalMass = primary.totalMass,
      totalWeight = primary.totalWeight,
      comLocalX = roundMax3Decimals(primaryProps.comLocalX.toDouble()).toFloat(),
      comLocalY = roundMax3Decimals(primaryProps.comLocalY.toDouble()).toFloat(),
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
      maxHeat = roundMax3Decimals(globalMaxHeat.toDouble()).toFloat(),
      buoyancyForce = primary.buoyancyForce,
      submergedRatio = primary.submergedRatio,
      seaTimeSec = nextTimeSec,
      partHeat = allPartHeat,
      partWorldCenters = allPartWorldCenters,
      radarTargets = radarTargets,
      servoAnglesRad = allServoAngles,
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

  private fun stepBodyTerrainSubstep(
    body: MutableBody,
    bodyIdx: Int,
    wheelCommands: Map<String, Pair<Float, Float>>,
    dt: Float,
    contacts: MutableList<ContactPoint>,
    layer: GroundsLayer,
    timeSec: Float,
  ) {
    val props = body.cluster.massProps
    val invMass = 1f / props.totalMass
    val invInertia = 1f / props.inertia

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

    // 3b. V2.6 Buoyancy physics (Buoyancy x weight) when in Layer 2 (Sea)
    var totalBuoyancy = 0f
    var totalSubWeight = 0f
    var totalPartWeight = 0f
    var buoyTorque = 0f
    if (layer == GroundsLayer.SEA) {
      for (ws in body.worldShapes) {
        val partWeight = ws.part.mass * abs(GroundsTerrain.GRAVITY)
        totalPartWeight += partWeight
        val partH = (ws.maxY - ws.minY).coerceAtLeast(0.25f)
        val waterY = GroundsTerrain.seaWaveHeightAt(ws.center.x, timeSec)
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
          // Small wave horizontal drift push when partially submerged
          val slope = (GroundsTerrain.seaWaveHeightAt(ws.center.x + 0.5f, timeSec) -
            GroundsTerrain.seaWaveHeightAt(ws.center.x - 0.5f, timeSec))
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

    var tickForceX = 0f
    var tickForceY = props.totalMass * GroundsTerrain.GRAVITY + totalBuoyancy
    var tickFriction = 0f
    var tickTorque = buoyTorque
    var speedSum = 0f
    var torqueSum = 0f
    var drivenCount = 0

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

    // 8. Wheel spin visual angle
    val wheels = body.cluster.parts.filter { it.type == VehiclePartType.WHEEL_2X2 }
    if (wheels.isNotEmpty()) {
      val avgR = (wheels.sumOf { it.width.toDouble() } / wheels.size).toFloat().coerceAtLeast(0.9f) * 0.5f
      val spinLinear = if (drivenCount > 0 && body.wheelCountGrounded == 0) speedSum / drivenCount else body.vx
      body.wheelAngleRad = (((body.wheelAngleRad + (spinLinear * dt) / avgR) % TWO_PI) + TWO_PI) % TWO_PI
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
            val dist = hypot(dx, dy)
            if (dist < 0.05f || dist > RADAR_MAX_RANGE) continue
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
          result[part.id] =
            roundMax3Decimals(bestX.toDouble()).toFloat() to
              roundMax3Decimals(bestY.toDouble()).toFloat()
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
