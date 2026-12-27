package com.example.circuit.engine.physics

import com.example.circuit.model.SeaRipple
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sin

object GroundsTerrain {
  const val BASEPLATE_HALF_WIDTH = 25f // 50-unit-wide spawn Baseplate [-25f, +25f]
  const val GRASS_THICKNESS = 0.42f
  const val GRAVITY = -22f
  const val SEA_SURFACE_Y = 0f
  const val SEA_FLOOR_Y = -72f
  const val ABYSS_LIGHT_ZERO_DEPTH = 48f
  const val WATER_PRESSURE_PSU_PER_METER = 2.2f
  const val WATER_COOL_RATE = 1.35f
  private const val TRANSITION_BLEND = 5f

  fun depthMetersAt(worldY: Float): Float = (-worldY).coerceAtLeast(0f)

  fun waterPressurePsuAt(worldY: Float): Float =
    depthMetersAt(worldY) * WATER_PRESSURE_PSU_PER_METER

  fun waterLightFactorAt(worldY: Float): Float =
    (1f - depthMetersAt(worldY) / ABYSS_LIGHT_ZERO_DEPTH).coerceIn(0f, 1f)

  fun isOnBaseplate(worldX: Float): Boolean = abs(worldX) <= BASEPLATE_HALF_WIDTH

  /**
   * Calm ocean surface height for Layer 2 (Sea).
   * Flat at [SEA_SURFACE_Y] unless disturbed by dynamic [ripples].
   */
  fun seaWaveHeightAt(
    worldX: Float,
    timeSec: Float,
    ripples: List<SeaRipple> = emptyList(),
  ): Float {
    if (ripples.isEmpty()) return SEA_SURFACE_Y
    var h = SEA_SURFACE_Y
    for (r in ripples) {
      val age = timeSec - r.birthTimeSec
      if (age < 0f) continue
      val front = age * r.speed
      if (front > r.maxRadius + 3f) continue
      val dist = abs(worldX - r.x)
      val delta = dist - front
      if (abs(delta) > 4.0f) continue
      val lifeFade = (1f - front / (r.maxRadius + 3f)).coerceIn(0f, 1f)
      val envelope = exp(-((delta / 1.15f) * (delta / 1.15f)))
      h += r.amplitude * lifeFade * lifeFade * envelope * sin(-delta * 3.6f)
    }
    return h
  }

  /** Procedural deep sea floor heightfield for Layer 2 (Sea). */
  fun seaFloorHeightAt(worldX: Float): Float =
    SEA_FLOOR_Y +
      sin(worldX * 0.09f) * 1.8f +
      cos(worldX * 0.21f + 0.7f) * 0.85f

  /** Outward unit normal pointing upward out of the sea floor at [worldX]. */
  fun seaFloorNormalAt(worldX: Float): Vec2f {
    val eps = 0.40f
    val dhdx = (seaFloorHeightAt(worldX + eps) - seaFloorHeightAt(worldX - eps)) / (eps * 2f)
    val nx = -dhdx
    val ny = 1f
    val len = hypot(nx, ny).coerceAtLeast(1e-5f)
    return Vec2f(nx / len, ny / len)
  }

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

  /**
   * Lightweight in-view chunk cache for Grounds rendering:
   * stores sampled terrain heights per integer chunk (e.g. 16 world units wide)
   * and evicts chunks outside the visible camera range.
   */
  const val CHUNK_WORLD_WIDTH = 16f
  const val CHUNK_SAMPLES = 32 // 0.5 world unit resolution

  data class TerrainChunk(
    val chunkIndex: Int,
    val startX: Float,
    val stepX: Float,
    val heights: FloatArray,
  ) {
    val endX: Float get() = startX + CHUNK_WORLD_WIDTH
  }

  private val chunkCache = LinkedHashMap<Int, TerrainChunk>(32, 0.75f, true)
  private const val MAX_CACHED_CHUNKS = 48

  fun getChunksInView(minWorldX: Float, maxWorldX: Float): List<TerrainChunk> {
    val firstIdx = kotlin.math.floor(minWorldX / CHUNK_WORLD_WIDTH).toInt()
    val lastIdx = kotlin.math.ceil(maxWorldX / CHUNK_WORLD_WIDTH).toInt()
    val visible = ArrayList<TerrainChunk>((lastIdx - firstIdx + 1).coerceAtLeast(1))
    val stepX = CHUNK_WORLD_WIDTH / CHUNK_SAMPLES
    synchronized(chunkCache) {
      for (idx in firstIdx..lastIdx) {
        val cached = chunkCache[idx]
        if (cached != null) {
          visible.add(cached)
        } else {
          val startX = idx * CHUNK_WORLD_WIDTH
          val heights = FloatArray(CHUNK_SAMPLES + 1) { i ->
            terrainHeightAt(startX + i * stepX)
          }
          val chunk = TerrainChunk(idx, startX, stepX, heights)
          chunkCache[idx] = chunk
          visible.add(chunk)
        }
      }
      while (chunkCache.size > MAX_CACHED_CHUNKS) {
        val iter = chunkCache.entries.iterator()
        if (iter.hasNext()) {
          iter.next()
          iter.remove()
        } else {
          break
        }
      }
    }
    return visible
  }
}
