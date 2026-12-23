package com.example.circuit.engine.physics

import com.example.circuit.model.VehiclePart
import com.example.circuit.model.VehiclePartType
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

data class BodyCluster(
  val bodyId: String,
  val parts: List<VehiclePart>,
  val massProps: BodyMassProperties,
  val hitboxes: List<PartHitbox>,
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
      VehiclePartType.BLOCK_1X1 ->
        listOf(Vec2f(x0, y0), Vec2f(x1, y0), Vec2f(x1, y1), Vec2f(x0, y1))

      VehiclePartType.WEDGE_1X1 ->
        when (rot) {
          0 -> listOf(Vec2f(x0, y1), Vec2f(x1, y1), Vec2f(x0, y0)) // Slope top-left -> bottom-right
          1 -> listOf(Vec2f(x0, y0), Vec2f(x1, y0), Vec2f(x0, y1)) // Slope top-right -> bottom-left
          2 -> listOf(Vec2f(x1, y0), Vec2f(x1, y1), Vec2f(x0, y1)) // Slope top-right -> bottom-left (bottom)
          else -> listOf(Vec2f(x1, y0), Vec2f(x1, y1), Vec2f(x0, y0)) // Slope top-left -> bottom-right (top)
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
        // Upside-down wedge half: flat top edge across full width, diagonal sloping downward
        if (!part.flipWedge) {
          // Tall on left, tapered to top-right
          listOf(Vec2f(-hw, top), Vec2f(hw, top), Vec2f(-hw, bot))
        } else {
          // Flipped: tall on right, tapered to top-left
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
      // Rotate in Y-down grid space clockwise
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

    // True rigid-body moment of inertia using parallel-axis theorem per shape type
    var inertia = 0f
    for (part in parts) {
      val m = part.mass
      val dx = part.centerX - comGridX
      val dy = part.centerY - comGridY
      val shapeI =
        when (part.type) {
          VehiclePartType.BLOCK_1X1 -> (part.width * part.width + part.height * part.height) / 12f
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
   * Clusters touching or overlapping parts into independent free-will rigid bodies.
   * Detached parts fall, bounce, and tumble separately!
   */
  fun clusterParts(parts: List<VehiclePart>): List<BodyCluster> {
    if (parts.isEmpty()) return emptyList()
    val n = parts.size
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
      val a = parts[i]
      for (j in i + 1 until n) {
        val b = parts[j]
        val overlapX = a.gridX - touchMargin <= b.gridX + b.width && a.gridX + a.width + touchMargin >= b.gridX
        val overlapY = a.gridY - touchMargin <= b.gridY + b.height && a.gridY + a.height + touchMargin >= b.gridY
        if (overlapX && overlapY) {
          union(i, j)
        }
      }
    }

    val groups = LinkedHashMap<Int, MutableList<VehiclePart>>()
    for (i in 0 until n) {
      groups.getOrPut(find(i)) { mutableListOf() }.add(parts[i])
    }

    return groups.values.map { group ->
      val sortedIds = group.map { it.id }.sorted()
      val props = computeMassProperties(group)
      val hitboxes =
        group.map { part ->
          val vertsLocal =
            partGridPolygon(part).map { gv ->
              // Grid Y-down -> Physics local Y-up around CoM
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
      BodyCluster(
        bodyId = sortedIds.joinToString("|"),
        parts = group,
        massProps = props,
        hitboxes = hitboxes,
      )
    }.sortedByDescending { it.parts.count { p -> p.type == VehiclePartType.WHEEL_2X2 } * 1000 + it.parts.size }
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
