package com.example.circuit.engine.physics

import com.example.circuit.model.CircuitComponent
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
 * - Zero scripted angle clamps or slope-snap locks: bodies bounce, tumble, flip 360°, and rest naturally.
 * - Applies true wheel traction impulses at tire contact points, producing real reaction pitch torque.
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
  ): GroundsPhysicsState {
    if (clusters.isEmpty()) return GroundsPhysicsState()
    val totalDt = dtSec.coerceIn(0.004f, 0.055f)
    val subDt = totalDt / SUBSTEPS
    val componentsById = components.associateBy { it.id }

    val existingById = state.bodies.associateBy { it.bodyId }
    val primaryCluster = clusters.first()
    val baselineBottomGridY = primaryCluster.massProps.maxBottomGridY
    val primaryComGridX = primaryCluster.massProps.comGridX

    // Pre-resolve wheel commands once per tick (avoid repeated map lookups per substep)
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
          if (prev != null) {
            MutableBody(
              cluster = cluster,
              comX = sanitize(prev.comX),
              comY = sanitize(prev.comY, GroundsTerrain.terrainHeightAt(prev.comX) + props.comLocalY),
              vx = sanitize(prev.vx),
              vy = sanitize(prev.vy),
              angleRad = sanitize(prev.angleRad),
              angularVelocity = sanitize(prev.angularVelocity),
              wheelAngleRad = sanitize(prev.wheelAngleRad),
              servoStates = initialServos,
            )
          } else {
            val initComX =
              if (idx == 0 && state.bodies.isEmpty() && abs(state.vehicleX) > 0.001f) state.vehicleX
              else if (idx == 0) 0f
              else (props.comGridX - primaryComGridX)
            val groundY = GroundsTerrain.terrainHeightAt(initComX)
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

      // Substepped rigid-body integration and contact resolution
      val contacts = ArrayList<ContactPoint>(32)
      repeat(SUBSTEPS) {
        for (body in bodies) {
          stepBodySubstep(body, wheelCommands, subDt, contacts)
        }
      }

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
              partAngles[cid] = wrapAngleRad(body.angleRad + sState.currentAngleRad)
            }
          }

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
          )
        }

      val primary = nextBodyStates.first()
      val primaryProps = primaryCluster.massProps
      val vehicleBottomY = primary.comY - primaryProps.comLocalY
      return GroundsPhysicsState(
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
        servoAnglesRad = allServoAngles,
        bodies = nextBodyStates,
      )
    }

  private fun stepBodySubstep(
    body: MutableBody,
    wheelCommands: Map<String, Pair<Float, Float>>,
    dt: Float,
    contacts: MutableList<ContactPoint>,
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

    // 3. Collect exact shape contacts against procedural volumetric terrain
    contacts.clear()
    val cosA = cos(body.angleRad)
    val sinA = sin(body.angleRad)
    var groundedWheels = 0

    for (hb in body.cluster.hitboxes) {
      // Polygon vertices (block corners, wedge triangle corners, wheel half-block/upside-down-wedge cap)
      for (localV in hb.localVertices) {
        val wx = body.comX + localV.x * cosA - localV.y * sinA
        val wy = body.comY + localV.x * sinA + localV.y * cosA
        val groundY = GroundsTerrain.terrainHeightAt(wx)
        if (wy <= groundY + 0.015f) {
          val n = GroundsTerrain.terrainNormalAt(wx)
          val pen = (groundY - wy) * n.y
          if (pen >= -0.015f) {
            contacts.add(
              ContactPoint(
                wx = wx,
                wy = wy,
                rx = wx - body.comX,
                ry = wy - body.comY,
                nx = n.x,
                ny = n.y,
                tx = n.y,
                ty = -n.x,
                penetration = pen.coerceAtLeast(0f),
                restitution = hb.restitution,
                friction = hb.friction,
                isWheel = false,
              ),
            )
          }
        }
      }

      // Circular wheel tire contact
      val wcLocal = hb.wheelCenterLocal
      if (wcLocal != null && hb.wheelRadius > 0f) {
        val wcx = body.comX + wcLocal.x * cosA - wcLocal.y * sinA
        val wcy = body.comY + wcLocal.x * sinA + wcLocal.y * cosA
        val n = GroundsTerrain.terrainNormalAt(wcx)
        val groundCenter = GroundsTerrain.terrainHeightAt(wcx)
        val distToPlane = (wcy - groundCenter) * n.y
        val pen = hb.wheelRadius - distToPlane
        if (pen >= -0.02f) {
          val cpx = wcx - n.x * hb.wheelRadius
          val cpy = wcy - n.y * hb.wheelRadius
          val gAtContact = GroundsTerrain.terrainHeightAt(cpx)
          val refinedPen = max(pen, (gAtContact - cpy) * n.y)
          groundedWheels++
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
              restitution = hb.restitution,
              friction = hb.friction,
              isWheel = true,
              wheelPart = hb.part,
              wheelRadius = hb.wheelRadius,
            ),
          )
        }
      }
    }

    body.groundedContacts = contacts.size
    body.wheelCountGrounded = groundedWheels

    var tickForceX = 0f
    var tickForceY = props.totalMass * GroundsTerrain.GRAVITY
    var tickFriction = 0f
    var tickTorque = 0f
    var speedSum = 0f
    var torqueSum = 0f
    var drivenCount = 0

    // 4. Sequential Impulse Solver (Normal + Coulomb Friction + Wheel Traction)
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
              desiredJt.coerceIn(-maxDrive, maxDrive)
            } else {
              // Passive friction (smooth rolling for unpowered wheels, real scraping friction for blocks/wedges)
              val coeff = if (c.isWheel) 0.11f else c.friction
              val maxF = coeff * c.normalImpulseSum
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

      // Accumulate wheel command telemetry once per substep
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

      // 5. Positional correction (prevents sinking without injecting fake bounce)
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

      // Tiny micro-sleep clamp when almost motionless so settled blocks don't jitter
      if (drivenCount == 0 && abs(body.vx) < 0.03f && abs(body.vy) < 0.04f && abs(body.angularVelocity) < 0.04f) {
        val slope = abs(GroundsTerrain.terrainSlopeAngleAt(body.comX))
        if (slope < 0.14f || contacts.size >= 2) {
          body.vx *= 0.65f
          body.angularVelocity *= 0.65f
        }
      }
    }

    // 6. Safety velocity limits to keep numerics finite during extreme collisions
    body.vx = body.vx.coerceIn(-120f, 120f)
    body.vy = body.vy.coerceIn(-120f, 120f)
    body.angularVelocity = body.angularVelocity.coerceIn(-18f, 18f)

    // 7. Wheel spin visual angle derived from tangential ground speed or commanded wheel speed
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

  fun wrapAngleRad(angle: Float): Float {
    var a = angle % TWO_PI
    if (a > PI) a -= TWO_PI
    if (a <= -PI) a += TWO_PI
    return a
  }

  private fun sanitize(value: Float, fallback: Float = 0f): Float =
    if (value.isNaN() || value.isInfinite()) fallback else value
}
