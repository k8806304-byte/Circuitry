package com.example.circuit.engine.physics

import com.example.circuit.model.VehiclePart
import com.example.circuit.model.VehiclePartType
import com.example.circuit.model.VehicleWeld
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

data class Vec2f(val x: Float, val y: Float)

/**
 * Exact shape hitbox for any VehiclePart in build-grid coordinates:
 * - Grid X goes right (+X), Grid Y goes down (+Y).
 * - Physics world uses Y-up (+Y up), so conversion around body CoM flips Y.
 */
data class ServoGroupMeta(
  val servoPartId: String,
  val controlledPartIds: Set<String>,
  val pivotGridX: Float,
  val pivotGridY: Float,
  val topDirGridX: Float,
  val topDirGridY: Float,
  val invalidSplitPartIds: Set<String> = emptySet(),
)

data class PrismaticGroupMeta(
  val jointPartId: String,
  val controlledPartIds: Set<String>,
  val slideAxisGridX: Float,
  val slideAxisGridY: Float,
  val maxStroke: Float,
)

data class PistonGroupMeta(
  val pistonPartId: String,
  val controlledPartIds: Set<String>,
  val topDirGridX: Float,
  val topDirGridY: Float,
)

data class PartHitbox(
  val part: VehiclePart,
  val localVertices: List<Vec2f>, // In CoM-relative Y-up local physics space
  val centerLocal: Vec2f = Vec2f(0f, 0f), // Exact CoM-relative Y-up center
  val wheelCenterLocal: Vec2f? = null, // Primary circular wheel/caster center
  val wheelRadius: Float = 0f,
  val extraWheelCentersLocal: List<Vec2f> = emptyList(), // Dual end rollers for Tracks
  val extraWheelRadius: Float = 0f,
  val restitution: Float,
  val friction: Float,
)

data class BodyCluster(
  val bodyId: String,
  val parts: List<VehiclePart>,
  val massProps: BodyMassProperties,
  val hitboxes: List<PartHitbox>,
  val servoGroups: List<ServoGroupMeta> = emptyList(),
  val revoluteGroups: List<ServoGroupMeta> = emptyList(),
  val prismaticGroups: List<PrismaticGroupMeta> = emptyList(),
  val pistonGroups: List<PistonGroupMeta> = emptyList(),
  val isWeldToolGroup: Boolean = false,
)

data class BodyMassProperties(
  val totalMass: Float,
  val totalWeight: Float,
  val centerGridX: Float,
  val maxBottomGridY: Float,
  val comGridX: Float,
  val comGridY: Float,
  val comLocalX: Float,
  val comLocalY: Float,
  val inertia: Float,
  val supportMinLocalX: Float,
  val supportMaxLocalX: Float,
)

object VehicleHitboxes {
  fun partTopDirectionGrid(rotationSteps: Int): Vec2f =
    when (((rotationSteps % 4) + 4) % 4) {
      0 -> Vec2f(0f, -1f)
      1 -> Vec2f(1f, 0f)
      2 -> Vec2f(0f, 1f)
      else -> Vec2f(-1f, 0f)
    }

  /** Continuous unit "top" direction vector in Build-grid (Y-down) coordinates honoring [VehiclePart.effectiveRotationDeg]. */
  fun partTopDirectionGridDeg(angleDeg: Float): Vec2f {
    val rad = Math.toRadians(angleDeg.toDouble())
    return Vec2f(sin(rad).toFloat(), -cos(rad).toFloat())
  }

  private fun isTopActuatedPart(type: VehiclePartType): Boolean =
    type == VehiclePartType.SERVO ||
      type == VehiclePartType.SEPARATOR ||
      type == VehiclePartType.PNEUMATIC_PISTON ||
      type == VehiclePartType.REVOLUTE_JOINT ||
      type == VehiclePartType.PRISMATIC_JOINT

  fun partsSpatiallyTouch(a: VehiclePart, b: VehiclePart, margin: Float = 0.22f): Boolean {
    val ax1 = a.gridX + a.width
    val ay1 = a.gridY + a.height
    val bx1 = b.gridX + b.width
    val by1 = b.gridY + b.height
    val overlapX = a.gridX - margin <= bx1 && ax1 + margin >= b.gridX
    val overlapY = a.gridY - margin <= by1 && ay1 + margin >= b.gridY
    if (!overlapX || !overlapY) return false
    val strictOverlapX = min(ax1, bx1) - max(a.gridX, b.gridX)
    val strictOverlapY = min(ay1, by1) - max(a.gridY, b.gridY)
    return strictOverlapX > 0.04f || strictOverlapY > 0.04f
  }

  /**
   * Returns normalized grid-space (Y-down) polygon vertices for a part's exact visual shape,
   * supporting all rotations via [VehiclePart.effectiveRotationDeg].
   */
  fun partGridPolygon(part: VehiclePart): List<Vec2f> {
    val x0 = part.gridX
    val y0 = part.gridY
    val x1 = part.gridX + part.width
    val y1 = part.gridY + part.height
    val rot = ((part.rotationSteps % 4) + 4) % 4

    if (part.type == VehiclePartType.WHEEL_2X2) {
      return wheelCapGridPolygon(part)
    }

    val baseVerts =
      when (part.type) {
        VehiclePartType.WEDGE_1X1 ->
          when (rot) {
            0 -> listOf(Vec2f(x0, y1), Vec2f(x1, y1), Vec2f(x0, y0))
            1 -> listOf(Vec2f(x0, y0), Vec2f(x1, y0), Vec2f(x0, y1))
            2 -> listOf(Vec2f(x1, y0), Vec2f(x1, y1), Vec2f(x0, y1))
            else -> listOf(Vec2f(x1, y0), Vec2f(x1, y1), Vec2f(x0, y0))
          }

        else -> listOf(Vec2f(x0, y0), Vec2f(x1, y0), Vec2f(x1, y1), Vec2f(x0, y1))
      }

    val effDeg = part.effectiveRotationDeg
    val extraDeg = if (part.type == VehiclePartType.WEDGE_1X1) effDeg - rot * 90f else effDeg
    val normExtra = ((extraDeg % 360f) + 360f) % 360f
    if (normExtra > 0.05f && normExtra < 359.95f) {
      val rad = Math.toRadians(extraDeg.toDouble())
      val c = cos(rad).toFloat()
      val s = sin(rad).toFloat()
      val cx = part.centerX
      val cy = part.centerY
      return baseVerts.map { pt ->
        val dx = pt.x - cx
        val dy = pt.y - cy
        Vec2f(cx + dx * c - dy * s, cy + dx * s + dy * c)
      }
    }
    return baseVerts
  }

  /**
   * Exact grid-space polygon for the wheel's top half-block or upside-down wedge cap.
   */
  fun wheelCapGridPolygon(part: VehiclePart): List<Vec2f> {
    val cx = part.centerX
    val cy = part.centerY
    val hw = part.width * 0.5f
    val hh = part.height * 0.5f
    val capH = part.height * 0.52f
    val top = -hh
    val bot = -hh + capH

    val rawLocal: List<Vec2f> =
      if (part.wedged) {
        if (!part.flipWedge) {
          listOf(Vec2f(-hw, top), Vec2f(hw, top), Vec2f(-hw, bot))
        } else {
          listOf(Vec2f(-hw, top), Vec2f(hw, top), Vec2f(hw, bot))
        }
      } else {
        listOf(Vec2f(-hw, top), Vec2f(hw, top), Vec2f(hw, bot), Vec2f(-hw, bot))
      }

    val angleRad = Math.toRadians(part.effectiveRotationDeg.toDouble())
    val c = cos(angleRad).toFloat()
    val s = sin(angleRad).toFloat()
    return rawLocal.map { pt ->
      Vec2f(
        x = cx + pt.x * c - pt.y * s,
        y = cy + pt.x * s + pt.y * c,
      )
    }
  }

  /** Computes accurate area/density mass properties around the true Center of Mass. */
  fun computeMassProperties(parts: List<VehiclePart>): BodyMassProperties {
    if (parts.isEmpty()) {
      return BodyMassProperties(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 1f, -0.5f, 0.5f)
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
      minX = min(minX, part.gridX)
      maxX = max(maxX, part.gridX + part.width)
      maxBottomY = max(maxBottomY, part.gridY + part.height)
      weightedX += m * part.centerX
      weightedY += m * part.centerY
    }

    val safeMass = totalMass.coerceAtLeast(0.25f)
    val centerGridX = (minX + maxX) * 0.5f
    val comGridX = weightedX / safeMass
    val comGridY = weightedY / safeMass
    val comLocalX = comGridX - centerGridX
    val comLocalY = (maxBottomY - comGridY).coerceAtLeast(0.25f)

    var inertia = 0f
    for (part in parts) {
      val m = part.mass
      val dx = part.centerX - comGridX
      val dy = part.centerY - comGridY
      val shapeI =
        when (part.type) {
          VehiclePartType.WEDGE_1X1 -> (part.width * part.width + part.height * part.height) / 18f
          VehiclePartType.WHEEL_2X2, VehiclePartType.CASTER, VehiclePartType.FLYWHEEL -> {
            val r = min(part.width, part.height) * 0.46f
            0.5f * r * r
          }
          else -> (part.width * part.width + part.height * part.height) / 12f
        }
      inertia += m * (dx * dx + dy * dy + shapeI)
    }
    val safeInertia = inertia.coerceAtLeast(0.55f)

    val wheels =
      parts.filter {
        it.type == VehiclePartType.WHEEL_2X2 ||
          it.type == VehiclePartType.TRACKS ||
          it.type == VehiclePartType.CASTER
      }
    val groundCandidates =
      if (wheels.isNotEmpty()) {
        val wheelBottom = wheels.maxOf { it.gridY + it.height }
        wheels.filter { (it.gridY + it.height) >= wheelBottom - 0.65f }
      } else {
        parts.filter { (it.gridY + it.height) >= maxBottomY - 0.35f }
      }
    val supMin =
      if (groundCandidates.isNotEmpty()) groundCandidates.minOf { it.centerX - centerGridX - it.width * 0.25f }
      else -0.5f
    val supMax =
      if (groundCandidates.isNotEmpty()) groundCandidates.maxOf { it.centerX - centerGridX + it.width * 0.25f }
      else 0.5f

    return BodyMassProperties(
      totalMass = safeMass,
      totalWeight = safeMass * abs(GroundsTerrain.GRAVITY),
      centerGridX = centerGridX,
      maxBottomGridY = maxBottomY,
      comGridX = comGridX,
      comGridY = comGridY,
      comLocalX = comLocalX,
      comLocalY = comLocalY,
      inertia = safeInertia,
      supportMinLocalX = min(supMin, supMax),
      supportMaxLocalX = max(supMin, supMax),
    )
  }

  /**
   * Number of inner road wheels inside a Tracks assembly based on its aspect ratio.
   * Resizing a Track longer adds extra evenly-spaced road wheels between the small end wheels.
   */
  fun trackIntermediateWheelCount(width: Float, height: Float): Int {
    val minDim = min(width, height).coerceAtLeast(0.5f)
    val maxDim = max(width, height).coerceAtLeast(minDim)
    val endWheelR = minDim * 0.22f
    val midWheelR = minDim * 0.29f
    val endSpan = (maxDim * 0.5f - minDim * 0.32f).coerceAtLeast(0f)
    val clearSpan = (endSpan * 2f - endWheelR * 2.2f).coerceAtLeast(0f)
    if (clearSpan < midWheelR * 1.6f) return 0
    val wheelStep = midWheelR * 2.35f
    return (clearSpan / wheelStep).toInt().coerceAtLeast(1)
  }

  /**
   * V3.06 Unified Welding clustering:
   * - Layer 1 builds all collidable vehicle parts automatically (legacy layer 2 parts are included cleanly).
   * - Type 1 (Automatic proximity): touching/overlapping parts auto-weld.
   * - Type 2 (Weld tool): explicit [VehicleWeld] links form controlled assemblies.
   * - Servo / Separator / Pneumatic Piston / Revolute / Prismatic rules:
   *   - Their assigned TOP face MUST be explicitly welded to moving objects (non-welded bystanders
   *     touching the top face or a top-controlled child are strictly excluded).
   *   - Their SIDES and BOTTOM (and non-top-controlled vehicle body members) weld to touching
   *     functional/structural parts during run so side-mounted parts never fall off.
   */
  fun clusterParts(
    parts: List<VehiclePart>,
    welds: List<VehicleWeld> = emptyList(),
    detachedSeparatorIds: Set<String> = emptySet(),
    severedWeldIds: Set<String> = emptySet(),
  ): List<BodyCluster> {
    if (parts.isEmpty()) return emptyList()
    val partById = parts.associateBy { it.id }

    fun isOnPartTopSide(host: VehiclePart, other: VehiclePart): Boolean {
      val topDir = partTopDirectionGridDeg(host.effectiveRotationDeg)
      val perpX = -topDir.y
      val perpY = topDir.x
      val dx = other.centerX - host.centerX
      val dy = other.centerY - host.centerY
      val topProj = dx * topDir.x + dy * topDir.y
      val perpProj = abs(dx * perpX + dy * perpY)
      return topProj > 0.15f && topProj >= perpProj * 0.55f
    }

    fun shouldSeverForSeparator(a: VehiclePart, b: VehiclePart): Boolean {
      if (detachedSeparatorIds.isEmpty()) return false
      if (a.type == VehiclePartType.SEPARATOR && a.id in detachedSeparatorIds && isOnPartTopSide(a, b)) return true
      if (b.type == VehiclePartType.SEPARATOR && b.id in detachedSeparatorIds && isOnPartTopSide(b, a)) return true
      return false
    }

    val severedPairs =
      if (severedWeldIds.isEmpty()) emptySet()
      else {
        welds.asSequence()
          .filter { it.id in severedWeldIds }
          .map { if (it.partAId <= it.partBId) it.partAId to it.partBId else it.partBId to it.partAId }
          .toSet()
      }

    fun isSeveredPair(aId: String, bId: String): Boolean {
      if (severedPairs.isEmpty()) return false
      val key = if (aId <= bId) aId to bId else bId to aId
      return key in severedPairs
    }

    val validWelds =
      welds.filter { w ->
        val pa = partById[w.partAId]
        val pb = partById[w.partBId]
        w.id !in severedWeldIds &&
          w.partAId != w.partBId &&
          pa != null &&
          pb != null &&
          !shouldSeverForSeparator(pa, pb)
      }

    // Build adjacency map for Type 2 (Weld tool) — explicit welds only for top-actuated chains
    val weldAdj = HashMap<String, MutableSet<String>>()
    for (w in validWelds) {
      weldAdj.getOrPut(w.partAId) { LinkedHashSet() }.add(w.partBId)
      weldAdj.getOrPut(w.partBId) { LinkedHashSet() }.add(w.partAId)
    }

    val weldGroupMemberIds = weldAdj.keys
    val resultClusters = mutableListOf<BodyCluster>()

    fun extractJointMeta(
      host: VehiclePart,
      groupIds: Set<String>,
      adjMap: Map<String, Set<String>>,
    ): ServoGroupMeta {
      val topDir = partTopDirectionGridDeg(host.effectiveRotationDeg)
      val perpX = -topDir.y
      val perpY = topDir.x
      val directNeighbors = adjMap[host.id].orEmpty().filter { it in groupIds }

      val topSeeds = LinkedHashSet<String>()
      val sideOrBottomWelded = LinkedHashSet<String>()
      val adjacencyPad = 0.65f
      for (nbId in directNeighbors) {
        val nb = partById[nbId] ?: continue
        val dx = nb.centerX - host.centerX
        val dy = nb.centerY - host.centerY
        val topProj = dx * topDir.x + dy * topDir.y
        val perpProj = abs(dx * perpX + dy * perpY)
        val isAdjacent =
          host.gridX - adjacencyPad <= nb.gridX + nb.width &&
            host.gridX + host.width + adjacencyPad >= nb.gridX &&
            host.gridY - adjacencyPad <= nb.gridY + nb.height &&
            host.gridY + host.height + adjacencyPad >= nb.gridY
        if (topProj > 0.25f && topProj >= perpProj * 0.65f && isAdjacent) {
          topSeeds.add(nbId)
        } else {
          sideOrBottomWelded.add(nbId)
        }
      }

      val mainBodyReachable = HashSet<String>()
      val mainQueue = ArrayDeque<String>()
      for (baseId in sideOrBottomWelded) {
        if (mainBodyReachable.add(baseId)) mainQueue.add(baseId)
      }
      while (mainQueue.isNotEmpty()) {
        val cur = mainQueue.removeFirst()
        for (nb in adjMap[cur].orEmpty()) {
          if (nb == host.id || nb !in groupIds || nb in topSeeds) continue
          if (mainBodyReachable.add(nb)) mainQueue.add(nb)
        }
      }

      val controlledIds = LinkedHashSet<String>()
      val bridgedIds = LinkedHashSet<String>()
      val cQueue = ArrayDeque<String>()
      for (ts in topSeeds) {
        if (controlledIds.add(ts)) cQueue.add(ts)
      }
      while (cQueue.isNotEmpty()) {
        val cur = cQueue.removeFirst()
        for (nb in adjMap[cur].orEmpty()) {
          if (nb == host.id || nb !in groupIds) continue
          if (nb in mainBodyReachable) {
            bridgedIds.add(cur)
            continue
          }
          if (controlledIds.add(nb)) cQueue.add(nb)
        }
      }
      controlledIds.removeAll(bridgedIds)
      controlledIds.removeAll(mainBodyReachable)

      return ServoGroupMeta(
        servoPartId = host.id,
        controlledPartIds = controlledIds,
        pivotGridX = host.centerX,
        pivotGridY = host.centerY,
        topDirGridX = topDir.x,
        topDirGridY = topDir.y,
        invalidSplitPartIds = emptySet(),
      )
    }

    // --- Type 2: Build explicit Weld-tool groups first so we can auto-attach un-welded side/bottom body parts ---
    val claimedByWeldGroup = HashSet<String>()
    val pendingWeldClusters = mutableListOf<Pair<LinkedHashSet<String>, MutableList<VehiclePart>>>()
    if (weldGroupMemberIds.isNotEmpty()) {
      val visited = HashSet<String>()
      for (seedId in weldGroupMemberIds) {
        if (!visited.add(seedId)) continue
        val compIds = LinkedHashSet<String>()
        val queue = ArrayDeque<String>()
        queue.add(seedId)
        compIds.add(seedId)
        while (queue.isNotEmpty()) {
          val cur = queue.removeFirst()
          for (nb in weldAdj[cur].orEmpty()) {
            if (visited.add(nb)) {
              compIds.add(nb)
              queue.add(nb)
            }
          }
        }
        val groupParts = compIds.mapNotNull { partById[it] }.toMutableList()
        if (groupParts.isEmpty()) continue
        claimedByWeldGroup.addAll(compIds)
        pendingWeldClusters.add(compIds to groupParts)
      }
    }

    // V3.06: Auto-weld non-explicitly-welded parts touching the SIDES or BOTTOM of a weld group's
    // host vehicle body (never its must-be-welded top face or any top-controlled child part).
    val ungroupedAutoParts = parts.filter { it.id !in claimedByWeldGroup }
    if (pendingWeldClusters.isNotEmpty() && ungroupedAutoParts.isNotEmpty()) {
      val allTopControlled = HashSet<String>()
      val clusterJointMetas =
        pendingWeldClusters.map { (compIds, groupParts) ->
          val sMetas =
            groupParts.filter { it.type == VehiclePartType.SERVO }
              .map { extractJointMeta(it, compIds, weldAdj) }
          val rMetas =
            groupParts.filter { it.type == VehiclePartType.REVOLUTE_JOINT }
              .map { extractJointMeta(it, compIds, weldAdj) }
          val pMetas =
            groupParts.filter { it.type == VehiclePartType.PRISMATIC_JOINT }.map { joint ->
              val m = extractJointMeta(joint, compIds, weldAdj)
              val slideX = -m.topDirGridY
              val slideY = m.topDirGridX
              val ownTrackSize = (abs(slideX) * joint.width + abs(slideY) * joint.height).coerceAtLeast(0.5f)
              PrismaticGroupMeta(
                jointPartId = joint.id,
                controlledPartIds = m.controlledPartIds,
                slideAxisGridX = slideX,
                slideAxisGridY = slideY,
                maxStroke = ownTrackSize * 0.5f,
              )
            }
          val pisMetas =
            groupParts.filter { it.type == VehiclePartType.PNEUMATIC_PISTON }.map { piston ->
              val m = extractJointMeta(piston, compIds, weldAdj)
              PistonGroupMeta(
                pistonPartId = piston.id,
                controlledPartIds = m.controlledPartIds,
                topDirGridX = m.topDirGridX,
                topDirGridY = m.topDirGridY,
              )
            }
          for (m in sMetas) allTopControlled.addAll(m.controlledPartIds)
          for (m in rMetas) allTopControlled.addAll(m.controlledPartIds)
          for (m in pMetas) allTopControlled.addAll(m.controlledPartIds)
          for (m in pisMetas) allTopControlled.addAll(m.controlledPartIds)
          Triple(sMetas, rMetas, pMetas to pisMetas)
        }

      fun touchesAnyTopControlledOrTopFace(candidate: VehiclePart, groupParts: List<VehiclePart>): Boolean {
        for (gp in groupParts) {
          if (gp.id in allTopControlled && partsSpatiallyTouch(candidate, gp)) return true
          if (isTopActuatedPart(gp.type) && isOnPartTopSide(gp, candidate) && partsSpatiallyTouch(candidate, gp)) {
            return true
          }
          if (shouldSeverForSeparator(gp, candidate)) return true
        }
        return false
      }

      val attachedAutoIds = HashSet<String>()
      val remainingAuto = ungroupedAutoParts.toMutableList()
      for ((idx, clusterEntry) in pendingWeldClusters.withIndex()) {
        val (compIds, groupParts) = clusterEntry
        // Only weld-tool groups hosting a must-be-welded top-actuated part auto-attach side/bottom body parts;
        // pure plain-block Weld-tool groups remain isolated from Type 1 auto-weld groups (V2.4 rule).
        if (groupParts.none { isTopActuatedPart(it.type) }) continue
        val localAttachQueue = ArrayDeque<VehiclePart>()
        // Seed with ungrouped parts touching non-top faces of the host vehicle body
        val bodyAnchors = groupParts.filter { it.id !in allTopControlled }
        for (cand in remainingAuto) {
          if (cand.id in attachedAutoIds) continue
          if (touchesAnyTopControlledOrTopFace(cand, groupParts)) continue
          val touchesBodySideOrBottom =
            bodyAnchors.any { anchor ->
              partsSpatiallyTouch(anchor, cand) &&
                (!isTopActuatedPart(anchor.type) || !isOnPartTopSide(anchor, cand)) &&
                !shouldSeverForSeparator(anchor, cand) &&
                !isSeveredPair(anchor.id, cand.id)
            }
          if (touchesBodySideOrBottom) {
            attachedAutoIds.add(cand.id)
            localAttachQueue.add(cand)
          }
        }
        // Propagate to touching ungrouped parts that also stay clear of top-controlled parts & top faces
        while (localAttachQueue.isNotEmpty()) {
          val cur = localAttachQueue.removeFirst()
          compIds.add(cur.id)
          groupParts.add(cur)
          claimedByWeldGroup.add(cur.id)
          for (cand in remainingAuto) {
            if (cand.id in attachedAutoIds) continue
            if (touchesAnyTopControlledOrTopFace(cand, groupParts)) continue
            if (partsSpatiallyTouch(cur, cand) &&
              !shouldSeverForSeparator(cur, cand) &&
              !isSeveredPair(cur.id, cand.id)
            ) {
              attachedAutoIds.add(cand.id)
              localAttachQueue.add(cand)
            }
          }
        }
      }

      // Emit finalized Type 2 clusters using the original explicit weld adjacency for joint metadata
      for ((idx, clusterEntry) in pendingWeldClusters.withIndex()) {
        val (_, groupParts) = clusterEntry
        val (sMetas, rMetas, pPair) = clusterJointMetas[idx]
        resultClusters.add(
          buildCluster(
            group = groupParts,
            servoGroups = sMetas,
            revoluteGroups = rMetas,
            prismaticGroups = pPair.first,
            pistonGroups = pPair.second,
            isWeldToolGroup = true,
          ),
        )
      }
    } else {
      for ((compIds, groupParts) in pendingWeldClusters) {
        val servoMetas =
          groupParts.filter { it.type == VehiclePartType.SERVO }
            .map { extractJointMeta(it, compIds, weldAdj) }
        val revMetas =
          groupParts.filter { it.type == VehiclePartType.REVOLUTE_JOINT }
            .map { extractJointMeta(it, compIds, weldAdj) }
        val prisMetas =
          groupParts.filter { it.type == VehiclePartType.PRISMATIC_JOINT }.map { joint ->
            val m = extractJointMeta(joint, compIds, weldAdj)
            val slideX = -m.topDirGridY
            val slideY = m.topDirGridX
            val ownTrackSize = (abs(slideX) * joint.width + abs(slideY) * joint.height).coerceAtLeast(0.5f)
            PrismaticGroupMeta(
              jointPartId = joint.id,
              controlledPartIds = m.controlledPartIds,
              slideAxisGridX = slideX,
              slideAxisGridY = slideY,
              maxStroke = ownTrackSize * 0.5f,
            )
          }
        val pistonMetas =
          groupParts.filter { it.type == VehiclePartType.PNEUMATIC_PISTON }.map { piston ->
            val m = extractJointMeta(piston, compIds, weldAdj)
            PistonGroupMeta(
              pistonPartId = piston.id,
              controlledPartIds = m.controlledPartIds,
              topDirGridX = m.topDirGridX,
              topDirGridY = m.topDirGridY,
            )
          }
        resultClusters.add(
          buildCluster(
            group = groupParts,
            servoGroups = servoMetas,
            revoluteGroups = revMetas,
            prismaticGroups = prisMetas,
            pistonGroups = pistonMetas,
            isWeldToolGroup = true,
          ),
        )
      }
    }

    // --- Type 1: Automatic proximity welding (for remaining standalone parts) ---
    val autoParts = parts.filter { it.id !in claimedByWeldGroup }
    if (autoParts.isNotEmpty()) {
      val n = autoParts.size
      val parent = IntArray(n) { it }
      fun find(x: Int): Int {
        var r = x
        while (parent[r] != r) r = parent[r]
        var c = x
        while (parent[c] != r) {
          val next = parent[c]
          parent[c] = r
          c = next
        }
        return r
      }
      fun union(a: Int, b: Int) {
        val ra = find(a)
        val rb = find(b)
        if (ra != rb) parent[rb] = ra
      }

      val autoAdj = HashMap<String, MutableSet<String>>()
      for (i in 0 until n) {
        val a = autoParts[i]
        for (j in i + 1 until n) {
          val b = autoParts[j]
          if (shouldSeverForSeparator(a, b) || isSeveredPair(a.id, b.id)) continue
          if (partsSpatiallyTouch(a, b)) {
            union(i, j)
            autoAdj.getOrPut(a.id) { LinkedHashSet() }.add(b.id)
            autoAdj.getOrPut(b.id) { LinkedHashSet() }.add(a.id)
          }
        }
      }

      val autoGroups = LinkedHashMap<Int, MutableList<VehiclePart>>()
      for (i in 0 until n) {
        autoGroups.getOrPut(find(i)) { mutableListOf() }.add(autoParts[i])
      }
      for (group in autoGroups.values) {
        val gIds = group.map { it.id }.toSet()
        val revMetas =
          group.filter { it.type == VehiclePartType.REVOLUTE_JOINT }
            .map { extractJointMeta(it, gIds, autoAdj) }
        val prisMetas =
          group.filter { it.type == VehiclePartType.PRISMATIC_JOINT }.map { joint ->
            val m = extractJointMeta(joint, gIds, autoAdj)
            val slideX = -m.topDirGridY
            val slideY = m.topDirGridX
            val ownTrackSize = (abs(slideX) * joint.width + abs(slideY) * joint.height).coerceAtLeast(0.5f)
            PrismaticGroupMeta(
              jointPartId = joint.id,
              controlledPartIds = m.controlledPartIds,
              slideAxisGridX = slideX,
              slideAxisGridY = slideY,
              maxStroke = ownTrackSize * 0.5f,
            )
          }
        resultClusters.add(
          buildCluster(
            group = group,
            servoGroups = emptyList(),
            revoluteGroups = revMetas,
            prismaticGroups = prisMetas,
            isWeldToolGroup = false,
          ),
        )
      }
    }

    return resultClusters.sortedByDescending {
      it.parts.count { p ->
        p.type == VehiclePartType.WHEEL_2X2 || p.type == VehiclePartType.TRACKS
      } * 1000 + it.parts.size
    }
  }

  private fun buildCluster(
    group: List<VehiclePart>,
    servoGroups: List<ServoGroupMeta>,
    revoluteGroups: List<ServoGroupMeta>,
    prismaticGroups: List<PrismaticGroupMeta>,
    pistonGroups: List<PistonGroupMeta> = emptyList(),
    isWeldToolGroup: Boolean,
  ): BodyCluster {
    val sortedIds = group.map { it.id }.sorted()
    val props = computeMassProperties(group)
    val hitboxes =
      group.map { part ->
        val vertsLocal =
          partGridPolygon(part).map { gv ->
            Vec2f(gv.x - props.comGridX, props.comGridY - gv.y)
          }
        val centerLocal = Vec2f(part.centerX - props.comGridX, props.comGridY - part.centerY)
        val isWheel = part.type == VehiclePartType.WHEEL_2X2
        val isCaster = part.type == VehiclePartType.CASTER
        val isTracks = part.type == VehiclePartType.TRACKS

        val extraRollers =
          if (isTracks) {
            val topGrid = partTopDirectionGridDeg(part.effectiveRotationDeg)
            val axisGridX = -topGrid.y
            val axisGridY = topGrid.x
            val rollerR = min(part.width, part.height) * 0.505f
            val halfSpan = (max(part.width, part.height) * 0.5f - rollerR * 0.85f).coerceAtLeast(0.15f)
            val rollerCount = (2 + trackIntermediateWheelCount(part.width, part.height)).coerceIn(2, 16)
            List(rollerCount) { idx ->
              val frac = if (rollerCount <= 1) 0f else (idx.toFloat() / (rollerCount - 1)) * 2f - 1f
              val offset = frac * halfSpan
              val gx = part.centerX + axisGridX * offset
              val gy = part.centerY + axisGridY * offset
              Vec2f(gx - props.comGridX, props.comGridY - gy)
            }
          } else {
            emptyList()
          }

        PartHitbox(
          part = part,
          localVertices = vertsLocal,
          centerLocal = centerLocal,
          wheelCenterLocal = if (isWheel || isCaster) centerLocal else null,
          wheelRadius =
            when {
              isWheel -> min(part.width, part.height) * 0.46f
              isCaster -> min(part.width, part.height) * 0.44f
              else -> 0f
            },
          extraWheelCentersLocal = extraRollers,
          extraWheelRadius = if (isTracks) min(part.width, part.height) * 0.505f else 0f,
          restitution =
            when {
              isWheel || isCaster -> 0.14f
              isTracks -> 0.08f
              else -> 0.18f
            },
          friction =
            when {
              isTracks -> 1.15f
              isCaster -> 0.06f
              isWheel -> 0.88f
              else -> 0.56f
            },
        )
      }
    return BodyCluster(
      bodyId = sortedIds.joinToString("|"),
      parts = group,
      massProps = props,
      hitboxes = hitboxes,
      servoGroups = servoGroups,
      revoluteGroups = revoluteGroups,
      prismaticGroups = prismaticGroups,
      pistonGroups = pistonGroups,
      isWeldToolGroup = isWeldToolGroup,
    )
  }

  /** Transform CoM-relative local Y-up vector into world coordinates. */
  fun localToWorld(local: Vec2f, comX: Float, comY: Float, cosA: Float, sinA: Float): Vec2f =
    Vec2f(
      x = comX + local.x * cosA - local.y * sinA,
      y = comY + local.x * sinA + local.y * cosA,
    )

  /** Rotate a local vector without translation. */
  fun rotateLocal(local: Vec2f, cosA: Float, sinA: Float): Vec2f =
    Vec2f(
      x = local.x * cosA - local.y * sinA,
      y = local.x * sinA + local.y * cosA,
    )
}
