package com.example.circuit.engine.physics

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

object GroundsTerrain {
  const val BASEPLATE_HALF_WIDTH = 25f // 50-unit-wide spawn Baseplate [-25f, +25f]
  const val GRASS_THICKNESS = 0.42f
  const val GRAVITY = -22f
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

  /** Computes terrain slope angle in radians at [worldX]. */
  fun terrainSlopeAngleAt(worldX: Float): Float {
    val eps = 0.35f
    val hL = terrainHeightAt(worldX - eps)
    val hR = terrainHeightAt(worldX + eps)
    return atan2((hR - hL).toDouble(), (eps * 2f).toDouble()).toFloat()
  }

  /** Outward unit normal pointing upward out of the ground surface at [worldX]. */
  fun terrainNormalAt(worldX: Float): Vec2f {
    val eps = 0.30f
    val dhdx = (terrainHeightAt(worldX + eps) - terrainHeightAt(worldX - eps)) / (eps * 2f)
    val nx = -dhdx
    val ny = 1f
    val len = hypot(nx, ny).coerceAtLeast(1e-5f)
    return Vec2f(nx / len, ny / len)
  }

  /** Unit tangent pointing rightward (+X) along the ground surface at [worldX]. */
  fun terrainTangentAt(worldX: Float): Vec2f {
    val n = terrainNormalAt(worldX)
    return Vec2f(n.y, -n.x)
  }
}
