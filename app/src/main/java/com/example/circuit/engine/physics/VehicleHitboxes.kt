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
data class PartHitbox(
  val part: VehiclePart,
  val localVertices: List<Vec2f>, // In CoM-relative Y-up local physics space
  val wheelCenterLocal: Vec2f? = null, // Non-null only for WHEEL_2X2 circular tire
  val wheelRadius: Float = 0f,
  val restitution: Float,
  val friction: Float,
)

data class ServoGroupMeta(
  val servoPartId: String,
  val controlledPartIds: Set<String>,
  val pivotGridX: Float,
  val pivotGridY: Float,
  val topDirGridX: Float,
  val topDirGridY: Float,
  val invalidSplitPartIds: Set<String> = emptySet(),
)

data class BodyCluster(
  val bodyId: String,
  val parts: List<VehiclePart>,
  val massProps: BodyMassProperties,
  val hitboxes: List<PartHitbox>,
  val servoGroups: List<ServoGroupMeta> = emptyList(),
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
  /**
   * Returns the unit "top" direction vector of a part in Build-grid (Y-down) coordinates,
   * adapting cleanly across all 4 rotations:
   * 0 = Up (0, -1), 1 = Right (1, 0), 2 = Down (0, 1), 3 = Left (-1, 0).
   */
  fun partTopDirectionGrid(rotationSteps: Int): Vec2f =
    when (((rotationSteps % 4) + 4) % 4) {
      0 -> Vec2f(0f, -1f)
      1 -> Vec2f(1f, 0f)
      2 -> Vec2f(0f, 1f)
      else -> Vec2f(-1f, 0f)
    }

  /**
   * Returns normalized grid-space (Y-down) polygon vertices for a part's exact visual shape,
   * supporting all 4 rotations (0=Up, 1=Right, 2=Down, 3=Left) and upside-down wheel wedges.
   */
  fun partGridPolygon(part: VehiclePart): List<Vec2f> {
    val x0 = part.gridX
    val y0 = part.gridY
    val x1 = part.gridX + part.width
    val y1 = part.gridY + part.height
    val rot = ((part.rotationSteps % 4) + 4) % 4

    return when (part.type) {
      VehiclePartType.BLOCK_1X1,
      VehiclePartType.ANGLE_SENSOR,
      VehiclePartType.WEIGHT_SENSOR,
      VehiclePartType.SERVO,
      -> listOf(Vec2f(x0, y0), Vec2f(x1, y0), Vec2f(x1, y1), Vec2f(x0, y1))

      VehiclePartType.WEDGE_1X1 ->
        when (rot) {
          0 -> listOf(Vec2f(x0, y1), Vec2f(x1, y1), Vec2f(x0, y0))
          1 -> listOf(Vec2f(x0, y0), Vec2f(x1, y0), Vec2f(x0, y1))
          2 -> listOf(Vec2f(x1, y0), Vec2f(x1, y1), Vec2f(x0, y1))
          else -> listOf(Vec2f(x1, y0), Vec2f(x1, y1), Vec2f(x0, y0))
        }

      VehiclePartType.WHEEL_2X2 -> wheelCapGridPolygon(part)
    }
  }

  /**
   * Exact grid-space polygon for the wheel's top half-block or upside-down wedge cap.
   * When [VehiclePart.wedged] is true, the cap is an upside-down wedge (flat top edge, sloped underside)
   * flipped horizontally when [VehiclePart.flipWedge] is true, and rotated around the wheel center.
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

    val rotSteps = ((part.rotationSteps % 4) + 4) % 4
    val angleRad = rotSteps * (PI * 0.5)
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
          VehiclePartType.BLOCK_1X1,
          VehiclePartType.ANGLE_SENSOR,
          VehiclePartType.WEIGHT_SENSOR,
          VehiclePartType.SERVO,
          -> (part.width * part.width + part.height * part.height) / 12f
          VehiclePartType.WEDGE_1X1 -> (part.width * part.width + part.height * part.height) / 18f
          VehiclePartType.WHEEL_2X2 -> {
            val r = min(part.width, part.height) * 0.46f
            0.5f * r * r
          }
        }
      inertia += m * (dx * dx + dy * dy + shapeI)
    }
    val safeInertia = inertia.coerceAtLeast(0.55f)

    val wheels = parts.filter { it.type == VehiclePartType.WHEEL_2X2 }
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
   * Two-Type Welding clustering for Ingrounds vehicles:
   * - Type 1 (Welded — automatic run weld): parts NOT referenced by any [VehicleWeld] auto-weld
   *   with other touching/overlapping Type 1 parts and completely IGNORE Type 2 Weld-tool groups.
   * - Type 2 (Weld tool — [VehicleWeld]): explicit weld links define independent groups via
   *   Union-Find, ignoring Type 1 proximity welding and ignoring other separate Weld-tool groups.
   *   Inside a Type 2 group, any [VehiclePartType.SERVO] controls ONLY parts welded on its rotated
   *   "top" side (+ transitive Weld-tool children). If a welded part is attached to a Servo on a
   *   non-top side AND also welded back to the main vehicle (loop / improper side weld), it splits
   *   off into its own rigid-body cluster ("two vehicles in one").
   */
  fun clusterParts(
    parts: List<VehiclePart>,
    welds: List<VehicleWeld> = emptyList(),
  ): List<BodyCluster> {
    if (parts.isEmpty()) return emptyList()
    val partById = parts.associateBy { it.id }

    // Filter valid welds whose endpoints both exist
    val validWelds =
      welds.filter { w ->
        w.partAId != w.partBId && partById.containsKey(w.partAId) && partById.containsKey(w.partBId)
      }

    // Build adjacency map for Type 2 (Weld tool)
    val weldAdj = HashMap<String, MutableSet<String>>()
    for (w in validWelds) {
      weldAdj.getOrPut(w.partAId) { LinkedHashSet() }.add(w.partBId)
      weldAdj.getOrPut(w.partBId) { LinkedHashSet() }.add(w.partAId)
    }

    val weldToolPartIds = weldAdj.keys
    val resultClusters = mutableListOf<BodyCluster>()

    // --- Type 1: Automatic proximity welding (strictly excludes Weld-tool parts) ---
    val autoParts = parts.filter { it.id !in weldToolPartIds }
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

      val touchMargin = 0.22f
      for (i in 0 until n) {
        val a = autoParts[i]
        for (j in i + 1 until n) {
          val b = autoParts[j]
          val overlapX = a.gridX - touchMargin <= b.gridX + b.width && a.gridX + a.width + touchMargin >= b.gridX
          val overlapY = a.gridY - touchMargin <= b.gridY + b.height && a.gridY + a.height + touchMargin >= b.gridY
          if (overlapX && overlapY) {
            union(i, j)
          }
        }
      }

      val autoGroups = LinkedHashMap<Int, MutableList<VehiclePart>>()
      for (i in 0 until n) {
        autoGroups.getOrPut(find(i)) { mutableListOf() }.add(autoParts[i])
      }
      for (group in autoGroups.values) {
        resultClusters.add(buildCluster(group, emptyList(), isWeldToolGroup = false))
      }
    }

    // --- Type 2: Explicit Weld-tool groups (ignore Type 1 proximity and other weld groups) ---
    if (weldToolPartIds.isNotEmpty()) {
      val visited = HashSet<String>()
      for (seedId in weldToolPartIds) {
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
        val groupParts = compIds.mapNotNull { partById[it] }
        if (groupParts.isEmpty()) continue

        val servos = groupParts.filter { it.type == VehiclePartType.SERVO }
        if (servos.isEmpty()) {
          resultClusters.add(buildCluster(groupParts, emptyList(), isWeldToolGroup = true))
        } else {
          // Evaluate Servo on-top weld rules & drawback split
          val servoMetas = mutableListOf<ServoGroupMeta>()
          val splitOffIds = LinkedHashSet<String>()

          for (servo in servos) {
            val topDir = partTopDirectionGrid(servo.rotationSteps)
            val perpX = -topDir.y
            val perpY = topDir.x
            val directNeighbors = weldAdj[servo.id].orEmpty().filter { it in compIds }

            val topSeeds = LinkedHashSet<String>()
            val sideOrBackNeighbors = LinkedHashSet<String>()
            for (nbId in directNeighbors) {
              val nb = partById[nbId] ?: continue
              val dx = nb.centerX - servo.centerX
              val dy = nb.centerY - servo.centerY
              val topProj = dx * topDir.x + dy * topDir.y
              val perpProj = abs(dx * perpX + dy * perpY)
              // Part is strictly on top if center offset lies along the rotated top normal
              if (topProj > 0.25f && topProj >= perpProj * 0.65f) {
                topSeeds.add(nbId)
              } else {
                sideOrBackNeighbors.add(nbId)
              }
            }

            // Detect BFS reachable from non-top neighbors WITHOUT crossing through the servo itself
            val mainBodyReachable = HashSet<String>()
            val mainQueue = ArrayDeque<String>()
            for (baseId in sideOrBackNeighbors) {
              if (mainBodyReachable.add(baseId)) {
                mainQueue.add(baseId)
              }
            }
            while (mainQueue.isNotEmpty()) {
              val cur = mainQueue.removeFirst()
              for (nb in weldAdj[cur].orEmpty()) {
                if (nb == servo.id || nb !in compIds) continue
                // Note: if a side neighbor is welded directly to a top seed, record drawback below!
                if (nb in topSeeds) continue
                if (mainBodyReachable.add(nb)) {
                  mainQueue.add(nb)
                }
              }
            }

            // Traverse transitive weld children starting from valid on-top seeds
            val controlledIds = LinkedHashSet<String>()
            val invalidIds = LinkedHashSet<String>()
            val cQueue = ArrayDeque<String>()
            for (ts in topSeeds) {
              if (controlledIds.add(ts)) {
                cQueue.add(ts)
              }
            }
            while (cQueue.isNotEmpty()) {
              val cur = cQueue.removeFirst()
              for (nb in weldAdj[cur].orEmpty()) {
                if (nb == servo.id || nb !in compIds) continue
                if (nb in mainBodyReachable) {
                  // Drawback: part is welded back to the main vehicle via a non-top servo path!
                  invalidIds.add(cur)
                  invalidIds.add(nb)
                  continue
                }
                if (controlledIds.add(nb)) {
                  cQueue.add(nb)
                }
              }
            }

            // Additional drawback rule: if a Servo has NO on-top weld neighbors,
            // and a side-welded neighbor (perp) is also welded to another main-vehicle part,
            // split that side-welded part off as its own rigid-body cluster ("two vehicles in one").
            if (topSeeds.isEmpty()) {
              for (nbId in sideOrBackNeighbors) {
                val nb = partById[nbId] ?: continue
                val dx = nb.centerX - servo.centerX
                val dy = nb.centerY - servo.centerY
                val topProj = dx * topDir.x + dy * topDir.y
                val perpProj = abs(dx * perpX + dy * perpY)
                val isSideMount = abs(topProj) <= 0.35f && perpProj > 0.25f
                if (isSideMount) {
                  val otherLinks = weldAdj[nbId].orEmpty().filter { it != servo.id && it in compIds }
                  if (otherLinks.isNotEmpty()) {
                    invalidIds.add(nbId)
                  }
                }
              }
            }

            // Remove invalidly bridged parts from controlled set and queue them for body split
            controlledIds.removeAll(invalidIds)
            splitOffIds.addAll(invalidIds)

            servoMetas.add(
              ServoGroupMeta(
                servoPartId = servo.id,
                controlledPartIds = controlledIds,
                pivotGridX = servo.centerX,
                pivotGridY = servo.centerY,
                topDirGridX = topDir.x,
                topDirGridY = topDir.y,
                invalidSplitPartIds = invalidIds,
              ),
            )
          }

          if (splitOffIds.isEmpty()) {
            resultClusters.add(buildCluster(groupParts, servoMetas, isWeldToolGroup = true))
          } else {
            val remainingParts = groupParts.filter { it.id !in splitOffIds }
            val splitParts = groupParts.filter { it.id in splitOffIds }
            if (remainingParts.isNotEmpty()) {
              val remainingIds = remainingParts.map { it.id }.toSet()
              val cleanedMetas =
                servoMetas
                  .filter { it.servoPartId in remainingIds }
                  .map { meta ->
                    meta.copy(
                      controlledPartIds = meta.controlledPartIds.intersect(remainingIds),
                    )
                  }
              resultClusters.add(buildCluster(remainingParts, cleanedMetas, isWeldToolGroup = true))
            }
            if (splitParts.isNotEmpty()) {
              resultClusters.add(buildCluster(splitParts, emptyList(), isWeldToolGroup = true))
            }
          }
        }
      }
    }

    return resultClusters.sortedByDescending {
      it.parts.count { p -> p.type == VehiclePartType.WHEEL_2X2 } * 1000 + it.parts.size
    }
  }

  private fun buildCluster(
    group: List<VehiclePart>,
    servoGroups: List<ServoGroupMeta>,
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
        val isWheel = part.type == VehiclePartType.WHEEL_2X2
        PartHitbox(
          part = part,
          localVertices = vertsLocal,
          wheelCenterLocal =
            if (isWheel) Vec2f(part.centerX - props.comGridX, props.comGridY - part.centerY) else null,
          wheelRadius = if (isWheel) min(part.width, part.height) * 0.46f else 0f,
          restitution = if (isWheel) 0.14f else 0.18f,
          friction = if (isWheel) 0.88f else 0.56f,
        )
      }
    return BodyCluster(
      bodyId = sortedIds.joinToString("|"),
      parts = group,
      massProps = props,
      hitboxes = hitboxes,
      servoGroups = servoGroups,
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
