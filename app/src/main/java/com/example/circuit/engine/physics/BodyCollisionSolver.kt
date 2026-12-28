package com.example.circuit.engine.physics

import com.example.circuit.model.ServoGroupState
import com.example.circuit.model.VehiclePart
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

data class WorldPartShape(
  val part: VehiclePart,
  val bodyIndex: Int,
  val vertices: List<Vec2f>,
  val center: Vec2f,
  val effectiveAngleRad: Float,
  val wheelCenter: Vec2f?,
  val wheelRadius: Float,
  val extraWheelCenters: List<Vec2f> = emptyList(),
  val extraWheelRadius: Float = 0f,
  val restitution: Float,
  val friction: Float,
  val minX: Float,
  val maxX: Float,
  val minY: Float,
  val maxY: Float,
)

/**
 * Contact between bodyA and bodyB with unit normal (nx, ny) pointing strictly from A -> B.
 */
data class BodyContact(
  val bodyAIdx: Int,
  val bodyBIdx: Int,
  val wx: Float,
  val wy: Float,
  val nx: Float,
  val ny: Float,
  val penetration: Float,
  val restitution: Float,
  val friction: Float,
  var normalImpulseSum: Float = 0f,
  var restitutionBias: Float = 0f,
)

/**
 * Exact narrowphase collision helpers:
 * - Transforms Servo, Revolute Joint, and Prismatic Joint controlled parts before body rotation.
 * - Resolves Circle-Circle, Circle-Polygon, and SAT Polygon-Polygon contacts between welded / weld-tool bodies.
 */
object BodyCollisionSolver {
  private const val MAX_PENETRATION_CLAMP = 2.0f

  fun computeWorldShape(
    hb: PartHitbox,
    bodyIndex: Int,
    comX: Float,
    comY: Float,
    bodyAngleRad: Float,
    cosB: Float,
    sinB: Float,
    props: BodyMassProperties,
    servoGroups: List<ServoGroupMeta>,
    servoStates: Map<String, ServoGroupState>,
    revoluteGroups: List<ServoGroupMeta> = emptyList(),
    revoluteAnglesRad: Map<String, Float> = emptyMap(),
    prismaticGroups: List<PrismaticGroupMeta> = emptyList(),
    prismaticOffsets: Map<String, Float> = emptyMap(),
    pistonGroups: List<PistonGroupMeta> = emptyList(),
    pistonExtensions: Map<String, Float> = emptyMap(),
  ): WorldPartShape {
    // 1. Check rotational joint owner (Servo or free-will Revolute Joint)
    var owningPivot: ServoGroupMeta? = null
    var rotCwRad = 0f
    for (meta in servoGroups) {
      if (hb.part.id in meta.controlledPartIds) {
        val st = servoStates[meta.servoPartId]
        if (st != null && abs(st.currentAngleRad) > 1e-4f) {
          owningPivot = meta
          rotCwRad = st.currentAngleRad
        }
        break
      }
    }
    if (owningPivot == null) {
      for (meta in revoluteGroups) {
        if (hb.part.id in meta.controlledPartIds) {
          val ang = revoluteAnglesRad[meta.servoPartId] ?: 0f
          if (abs(ang) > 1e-4f) {
            owningPivot = meta
            rotCwRad = ang
          }
          break
        }
      }
    }

    // 2. Check Prismatic Joint & Pneumatic Piston linear slide offsets
    var linearShiftX = 0f
    var linearShiftY = 0f
    for (pMeta in prismaticGroups) {
      if (hb.part.id in pMeta.controlledPartIds) {
        val offset = prismaticOffsets[pMeta.jointPartId] ?: 0f
        if (abs(offset) > 1e-4f) {
          linearShiftX += pMeta.slideAxisGridX * offset
          linearShiftY += -pMeta.slideAxisGridY * offset
        }
      }
    }
    for (pstMeta in pistonGroups) {
      if (hb.part.id in pstMeta.controlledPartIds) {
        val ext = pistonExtensions[pstMeta.pistonPartId] ?: 0f
        if (abs(ext) > 1e-4f) {
          linearShiftX += pstMeta.topDirGridX * ext
          linearShiftY += -pstMeta.topDirGridY * ext
        }
      }
    }

    val localDeltaRad = -rotCwRad
    val pivotLocal =
      owningPivot?.let { Vec2f(it.pivotGridX - props.comGridX, props.comGridY - it.pivotGridY) }
    val cosS = if (owningPivot != null) cos(localDeltaRad) else 1f
    val sinS = if (owningPivot != null) sin(localDeltaRad) else 0f

    fun transformLocal(pt: Vec2f): Vec2f {
      var localX = pt.x + linearShiftX
      var localY = pt.y + linearShiftY
      if (pivotLocal != null) {
        val dx = localX - pivotLocal.x
        val dy = localY - pivotLocal.y
        localX = pivotLocal.x + dx * cosS - dy * sinS
        localY = pivotLocal.y + dx * sinS + dy * cosS
      }
      return Vec2f(
        x = comX + localX * cosB - localY * sinB,
        y = comY + localX * sinB + localY * cosB,
      )
    }

    val worldVerts = hb.localVertices.map(::transformLocal)
    val worldCenter = transformLocal(hb.centerLocal)
    val worldWheelCenter = hb.wheelCenterLocal?.let(::transformLocal)
    val worldExtraRollers =
      if (hb.extraWheelCentersLocal.isEmpty()) emptyList()
      else hb.extraWheelCentersLocal.map(::transformLocal)

    var minX = worldCenter.x
    var maxX = worldCenter.x
    var minY = worldCenter.y
    var maxY = worldCenter.y
    for (v in worldVerts) {
      if (v.x < minX) minX = v.x
      if (v.x > maxX) maxX = v.x
      if (v.y < minY) minY = v.y
      if (v.y > maxY) maxY = v.y
    }
    if (worldWheelCenter != null && hb.wheelRadius > 0f) {
      minX = min(minX, worldWheelCenter.x - hb.wheelRadius)
      maxX = max(maxX, worldWheelCenter.x + hb.wheelRadius)
      minY = min(minY, worldWheelCenter.y - hb.wheelRadius)
      maxY = max(maxY, worldWheelCenter.y + hb.wheelRadius)
    }
    if (worldExtraRollers.isNotEmpty() && hb.extraWheelRadius > 0f) {
      for (rc in worldExtraRollers) {
        minX = min(minX, rc.x - hb.extraWheelRadius)
        maxX = max(maxX, rc.x + hb.extraWheelRadius)
        minY = min(minY, rc.y - hb.extraWheelRadius)
        maxY = max(maxY, rc.y + hb.extraWheelRadius)
      }
    }

    return WorldPartShape(
      part = hb.part,
      bodyIndex = bodyIndex,
      vertices = worldVerts,
      center = worldCenter,
      effectiveAngleRad = bodyAngleRad + localDeltaRad,
      wheelCenter = worldWheelCenter,
      wheelRadius = hb.wheelRadius,
      extraWheelCenters = worldExtraRollers,
      extraWheelRadius = hb.extraWheelRadius,
      restitution = hb.restitution,
      friction = hb.friction,
      minX = minX,
      maxX = maxX,
      minY = minY,
      maxY = maxY,
    )
  }

  fun detectPairContacts(
    shapesA: List<WorldPartShape>,
    shapesB: List<WorldPartShape>,
    bodyAIdx: Int,
    bodyBIdx: Int,
    out: MutableList<BodyContact>,
  ) {
    // Broadphase bounding box across each body's shapes
    if (shapesA.isEmpty() || shapesB.isEmpty()) return
    var aMinX = Float.POSITIVE_INFINITY
    var aMaxX = Float.NEGATIVE_INFINITY
    var aMinY = Float.POSITIVE_INFINITY
    var aMaxY = Float.NEGATIVE_INFINITY
    for (s in shapesA) {
      if (s.minX < aMinX) aMinX = s.minX
      if (s.maxX > aMaxX) aMaxX = s.maxX
      if (s.minY < aMinY) aMinY = s.minY
      if (s.maxY > aMaxY) aMaxY = s.maxY
    }
    var bMinX = Float.POSITIVE_INFINITY
    var bMaxX = Float.NEGATIVE_INFINITY
    var bMinY = Float.POSITIVE_INFINITY
    var bMaxY = Float.NEGATIVE_INFINITY
    for (s in shapesB) {
      if (s.minX < bMinX) bMinX = s.minX
      if (s.maxX > bMaxX) bMaxX = s.maxX
      if (s.minY < bMinY) bMinY = s.minY
      if (s.maxY > bMaxY) bMaxY = s.maxY
    }
    if (aMaxX < bMinX || bMaxX < aMinX || aMaxY < bMinY || bMaxY < aMinY) return

    for (sa in shapesA) {
      for (sb in shapesB) {
        if (sa.maxX < sb.minX || sb.maxX < sa.minX || sa.maxY < sb.minY || sb.maxY < sa.minY) continue
        val rest = max(sa.restitution, sb.restitution)
        val fric = (sa.friction + sb.friction) * 0.5f

        // 1. Circle vs Circle (Wheel vs Wheel)
        if (sa.wheelCenter != null && sb.wheelCenter != null) {
          circleVsCircle(
            sa.wheelCenter,
            sa.wheelRadius,
            sb.wheelCenter,
            sb.wheelRadius,
            bodyAIdx,
            bodyBIdx,
            rest,
            fric,
            out,
          )
        }

        // 2. Circle A vs Polygon B
        if (sa.wheelCenter != null && sb.vertices.size >= 3) {
          circleVsPolygon(
            circleCenter = sa.wheelCenter,
            radius = sa.wheelRadius,
            poly = sb.vertices,
            circleIsA = true,
            bodyAIdx = bodyAIdx,
            bodyBIdx = bodyBIdx,
            restitution = rest,
            friction = fric,
            out = out,
          )
        }

        // 3. Polygon A vs Circle B
        if (sb.wheelCenter != null && sa.vertices.size >= 3) {
          circleVsPolygon(
            circleCenter = sb.wheelCenter,
            radius = sb.wheelRadius,
            poly = sa.vertices,
            circleIsA = false,
            bodyAIdx = bodyAIdx,
            bodyBIdx = bodyBIdx,
            restitution = rest,
            friction = fric,
            out = out,
          )
        }

        // 4. Polygon A vs Polygon B (SAT)
        if (sa.vertices.size >= 3 && sb.vertices.size >= 3) {
          polygonVsPolygon(
            polyA = sa.vertices,
            centerA = sa.center,
            polyB = sb.vertices,
            centerB = sb.center,
            bodyAIdx = bodyAIdx,
            bodyBIdx = bodyBIdx,
            restitution = rest,
            friction = fric,
            out = out,
          )
        }
      }
    }
  }

  private fun circleVsCircle(
    ca: Vec2f,
    ra: Float,
    cb: Vec2f,
    rb: Float,
    bodyAIdx: Int,
    bodyBIdx: Int,
    restitution: Float,
    friction: Float,
    out: MutableList<BodyContact>,
  ) {
    val dx = cb.x - ca.x
    val dy = cb.y - ca.y
    val dist = hypot(dx, dy)
    val rSum = ra + rb
    if (dist >= rSum) return
    val nx = if (dist > 1e-4f) dx / dist else 0f
    val ny = if (dist > 1e-4f) dy / dist else 1f
    val pen = (rSum - dist).coerceAtMost(MAX_PENETRATION_CLAMP)
    val wx = ca.x + nx * (ra - pen * 0.5f)
    val wy = ca.y + ny * (ra - pen * 0.5f)
    out.add(BodyContact(bodyAIdx, bodyBIdx, wx, wy, nx, ny, pen, restitution, friction))
  }

  private fun circleVsPolygon(
    circleCenter: Vec2f,
    radius: Float,
    poly: List<Vec2f>,
    circleIsA: Boolean,
    bodyAIdx: Int,
    bodyBIdx: Int,
    restitution: Float,
    friction: Float,
    out: MutableList<BodyContact>,
  ) {
    val ccw = ensureCcw(poly)
    val n = ccw.size
    var bestDistSq = Float.POSITIVE_INFINITY
    var closestX = circleCenter.x
    var closestY = circleCenter.y
    var bestEdgeNx = 0f
    var bestEdgeNy = 1f
    var allInside = true

    for (i in 0 until n) {
      val a = ccw[i]
      val b = ccw[(i + 1) % n]
      val ex = b.x - a.x
      val ey = b.y - a.y
      val edgeLenSq = ex * ex + ey * ey
      if (edgeLenSq <= 1e-7f) continue

      // Outward normal for CCW polygon edge is (ey, -ex)
      val edgeLen = kotlin.math.sqrt(edgeLenSq)
      val enx = ey / edgeLen
      val eny = -ex / edgeLen
      val side = (circleCenter.x - a.x) * enx + (circleCenter.y - a.y) * eny
      if (side > 0f) allInside = false

      val t = (((circleCenter.x - a.x) * ex + (circleCenter.y - a.y) * ey) / edgeLenSq).coerceIn(0f, 1f)
      val px = a.x + ex * t
      val py = a.y + ey * t
      val dx = circleCenter.x - px
      val dy = circleCenter.y - py
      val dSq = dx * dx + dy * dy
      if (dSq < bestDistSq) {
        bestDistSq = dSq
        closestX = px
        closestY = py
        bestEdgeNx = enx
        bestEdgeNy = eny
      }
    }

    val dist = kotlin.math.sqrt(bestDistSq)
    if (!allInside && dist >= radius) return

    // Normal from polygon -> circle
    var polyToCircleNx: Float
    var polyToCircleNy: Float
    val pen: Float
    if (allInside) {
      polyToCircleNx = bestEdgeNx
      polyToCircleNy = bestEdgeNy
      pen = (radius + dist).coerceAtMost(MAX_PENETRATION_CLAMP)
    } else if (dist > 1e-4f) {
      polyToCircleNx = (circleCenter.x - closestX) / dist
      polyToCircleNy = (circleCenter.y - closestY) / dist
      pen = (radius - dist).coerceAtMost(MAX_PENETRATION_CLAMP)
    } else {
      polyToCircleNx = bestEdgeNx
      polyToCircleNy = bestEdgeNy
      pen = radius.coerceAtMost(MAX_PENETRATION_CLAMP)
    }

    // Contact normal must point from A -> B
    val nx = if (circleIsA) -polyToCircleNx else polyToCircleNx
    val ny = if (circleIsA) -polyToCircleNy else polyToCircleNy
    out.add(BodyContact(bodyAIdx, bodyBIdx, closestX, closestY, nx, ny, pen, restitution, friction))
  }

  private fun polygonVsPolygon(
    polyA: List<Vec2f>,
    centerA: Vec2f,
    polyB: List<Vec2f>,
    centerB: Vec2f,
    bodyAIdx: Int,
    bodyBIdx: Int,
    restitution: Float,
    friction: Float,
    out: MutableList<BodyContact>,
  ) {
    val aCcw = ensureCcw(polyA)
    val bCcw = ensureCcw(polyB)

    var minOverlap = Float.POSITIVE_INFINITY
    var bestAxisX = 0f
    var bestAxisY = 1f

    fun testAxes(poly: List<Vec2f>): Boolean {
      val sz = poly.size
      for (i in 0 until sz) {
        val p1 = poly[i]
        val p2 = poly[(i + 1) % sz]
        val ex = p2.x - p1.x
        val ey = p2.y - p1.y
        val len = hypot(ex, ey)
        if (len <= 1e-5f) continue
        val ax = ey / len
        val ay = -ex / len

        var minA = Float.POSITIVE_INFINITY
        var maxA = Float.NEGATIVE_INFINITY
        for (v in aCcw) {
          val proj = v.x * ax + v.y * ay
          if (proj < minA) minA = proj
          if (proj > maxA) maxA = proj
        }

        var minB = Float.POSITIVE_INFINITY
        var maxB = Float.NEGATIVE_INFINITY
        for (v in bCcw) {
          val proj = v.x * ax + v.y * ay
          if (proj < minB) minB = proj
          if (proj > maxB) maxB = proj
        }

        val overlap = min(maxA, maxB) - max(minA, minB)
        if (overlap <= 0f) return false
        if (overlap < minOverlap) {
          minOverlap = overlap
          bestAxisX = ax
          bestAxisY = ay
        }
      }
      return true
    }

    if (!testAxes(aCcw) || !testAxes(bCcw)) return

    // Orient normal strictly from A -> B
    val abX = centerB.x - centerA.x
    val abY = centerB.y - centerA.y
    if (abX * bestAxisX + abY * bestAxisY < 0f) {
      bestAxisX = -bestAxisX
      bestAxisY = -bestAxisY
    }

    // Approximate contact point as average of deepest support vertices along MTV axis
    var maxProjA = Float.NEGATIVE_INFINITY
    for (v in aCcw) {
      val p = v.x * bestAxisX + v.y * bestAxisY
      if (p > maxProjA) maxProjA = p
    }
    var minProjB = Float.POSITIVE_INFINITY
    for (v in bCcw) {
      val p = v.x * bestAxisX + v.y * bestAxisY
      if (p < minProjB) minProjB = p
    }
    var sumX = 0f
    var sumY = 0f
    var cnt = 0
    val tol = 0.08f
    for (v in aCcw) {
      if (v.x * bestAxisX + v.y * bestAxisY >= maxProjA - tol) {
        sumX += v.x
        sumY += v.y
        cnt++
      }
    }
    for (v in bCcw) {
      if (v.x * bestAxisX + v.y * bestAxisY <= minProjB + tol) {
        sumX += v.x
        sumY += v.y
        cnt++
      }
    }
    val wx = if (cnt > 0) sumX / cnt else (centerA.x + centerB.x) * 0.5f
    val wy = if (cnt > 0) sumY / cnt else (centerA.y + centerB.y) * 0.5f
    val pen = minOverlap.coerceAtMost(MAX_PENETRATION_CLAMP)

    out.add(BodyContact(bodyAIdx, bodyBIdx, wx, wy, bestAxisX, bestAxisY, pen, restitution, friction))
  }

  private fun ensureCcw(poly: List<Vec2f>): List<Vec2f> {
    var area2 = 0f
    val sz = poly.size
    for (i in 0 until sz) {
      val p1 = poly[i]
      val p2 = poly[(i + 1) % sz]
      area2 += p1.x * p2.y - p2.x * p1.y
    }
    return if (area2 < 0f) poly.asReversed() else poly
  }
}
