package com.example.circuit.engine.physics

import com.example.circuit.model.EnclosedSpaceInfo
import com.example.circuit.model.GasPortRole
import com.example.circuit.model.GroundsLayer
import com.example.circuit.model.HiddenPressurePocket
import com.example.circuit.model.PipeConnection
import com.example.circuit.model.VehicleControlMode
import com.example.circuit.model.VehiclePart
import com.example.circuit.model.VehiclePartType
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/**
 * Pure Kotlin solver for V2.9 dynamic mechanics:
 * - Enclosed vehicle space flood-fill detection & pressure accumulation
 * - Pipe gas/air network routing with automatic Valve input/output direction detection
 * - Air Pump generation (5 air/sec), Air Bag (50*scale), Air Tank (500*scale), overpressure popping
 * - Pneumatic Piston air consumption (1.5x welded weight in Pre-Hardmode/Hardmode)
 * - Ocean hydrostatic pressure, depth, and abyss light attenuation
 */
object PressureEnclosedSolver {
  const val AIR_PUMP_RATE_PER_SEC = 5f
  const val PISTON_AIR_PER_WEIGHT = 1.5f
  const val AIR_OVERPRESSURE_POP_PSU = 125f
  const val ENCLOSED_AIR_LEAK_FACTOR = 0.08f
  const val BASE_PRESSURE_PSU = 0f

  // V3.07: Hidden liquidic pressure simulation (1.5x thicker than standard fluid)
  const val PRESSURE_LIQUID_THICKNESS = 1.5f
  const val PRESSURE_FORCE_PER_PSU = 0.24f
  const val GUNPOWDER_TNT_DAMAGE_RATIO = 0.5f
  const val GUNPOWDER_PRESSURE_BONUS = 1.85f
  const val MAX_PRESSURE_POCKETS = 24

  /**
   * Advances invisible liquidic pressure pockets with 1.5x viscous spread and slower decay.
   * Pressure created by Gas (bursts, venting, TNT, Gunpowder) lingers thickly and exerts force.
   */
  fun stepHiddenPressurePockets(
    pockets: List<HiddenPressurePocket>,
    dtSec: Float,
  ): MutableList<HiddenPressurePocket> {
    if (pockets.isEmpty()) return ArrayList(4)
    val result = ArrayList<HiddenPressurePocket>(min(pockets.size + 4, MAX_PRESSURE_POCKETS))
    val spreadRate = 2.6f / PRESSURE_LIQUID_THICKNESS
    val decayRate = 0.72f / PRESSURE_LIQUID_THICKNESS
    for (p in pockets) {
      val nextAge = p.ageSec + dtSec
      if (nextAge >= p.maxAgeSec || p.pressurePsu <= 1.2f) continue
      val nextPsu = p.pressurePsu * (1f - decayRate * dtSec).coerceIn(0.4f, 0.999f)
      val nextRadius = (p.radius + spreadRate * dtSec).coerceAtMost(28f)
      result.add(
        p.copy(
          pressurePsu = nextPsu,
          radius = nextRadius,
          ageSec = nextAge,
        ),
      )
    }
    return result
  }

  /** Appends a hidden pressure pocket while respecting the MAX_PRESSURE_POCKETS cap. */
  fun addHiddenPressurePocket(
    pockets: MutableList<HiddenPressurePocket>,
    pocket: HiddenPressurePocket,
  ) {
    if (pocket.pressurePsu <= 1f || pocket.radius <= 0.1f) return
    if (pockets.size >= MAX_PRESSURE_POCKETS) {
      // Replace the weakest pocket so big blasts/bursts are never dropped
      var minIdx = 0
      var minPsu = pockets[0].pressurePsu
      for (i in 1 until pockets.size) {
        if (pockets[i].pressurePsu < minPsu) {
          minPsu = pockets[i].pressurePsu
          minIdx = i
        }
      }
      if (pocket.pressurePsu >= minPsu) {
        pockets[minIdx] = pocket
      }
    } else {
      pockets.add(pocket)
    }
  }

  data class GasNetworkStepResult(
    val partAirStored: Map<String, Float>,
    val partPressurePsu: Map<String, Float>,
    val valveDirectionMap: Map<String, Pair<String?, String?>>,
    val poppedPartIds: Set<String>,
    val pistonHasAir: Map<String, Boolean>,
    val pistonSpeedScaleByPart: Map<String, Float> = emptyMap(),
    val gasOutputThrustByPart: Map<String, Float> = emptyMap(),
    val reliefValveOpenByPart: Map<String, Boolean> = emptyMap(),
    val flowPercentByPart: Map<String, Float> = emptyMap(),
    val enclosedSpaces: List<EnclosedSpaceInfo>,
    val depthMeters: Float,
    val ambientWaterPressurePsu: Float,
    val lightFactor: Float,
  )

  /**
   * Detects sealed interior cavities enclosed on all 4 cardinal sides by solid active vehicle parts.
   * Uses a 1-unit integer grid bounding box expanded by 1 cell around the vehicle and flood-fills
   * exterior air. Any unvisited non-solid cells are grouped into connected [EnclosedSpaceInfo] regions.
   */
  fun detectEnclosedSpaces(
    parts: List<VehiclePart>,
    brokenPartIds: Set<String> = emptySet(),
    previousSpaces: List<EnclosedSpaceInfo> = emptyList(),
  ): List<EnclosedSpaceInfo> {
    val active = parts.filter { it.id !in brokenPartIds && isSolidBoundaryPart(it.type) }
    if (active.size < 4) return emptyList()

    val solidCells = HashMap<Pair<Int, Int>, MutableList<VehiclePart>>()
    var minX = Int.MAX_VALUE
    var maxX = Int.MIN_VALUE
    var minY = Int.MAX_VALUE
    var maxY = Int.MIN_VALUE

    for (part in active) {
      val x0 = floor(part.gridX + 0.08f).toInt()
      val x1 = ceil(part.gridX + part.width - 0.08f).toInt() - 1
      val y0 = floor(part.gridY + 0.08f).toInt()
      val y1 = ceil(part.gridY + part.height - 0.08f).toInt() - 1
      val safeX1 = max(x0, x1)
      val safeY1 = max(y0, y1)
      if (x0 < minX) minX = x0
      if (safeX1 > maxX) maxX = safeX1
      if (y0 < minY) minY = y0
      if (safeY1 > maxY) maxY = safeY1
      for (gx in x0..safeX1) {
        for (gy in y0..safeY1) {
          solidCells.getOrPut(gx to gy) { mutableListOf() }.add(part)
        }
      }
    }

    // Need room for at least one interior cell
    if (maxX - minX < 2 || maxY - minY < 2) return emptyList()
    // Safety cap against huge sparse worlds
    if ((maxX - minX + 3) * (maxY - minY + 3) > 4096) return emptyList()

    val padMinX = minX - 1
    val padMaxX = maxX + 1
    val padMinY = minY - 1
    val padMaxY = maxY + 1

    val exterior = HashSet<Pair<Int, Int>>()
    val queue = ArrayDeque<Pair<Int, Int>>()
    val start = padMinX to padMinY
    exterior.add(start)
    queue.add(start)

    val dirs = arrayOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
    while (queue.isNotEmpty()) {
      val (cx, cy) = queue.removeFirst()
      for ((dx, dy) in dirs) {
        val nx = cx + dx
        val ny = cy + dy
        if (nx < padMinX || nx > padMaxX || ny < padMinY || ny > padMaxY) continue
        val key = nx to ny
        if (key in exterior || key in solidCells) continue
        exterior.add(key)
        queue.add(key)
      }
    }

    val visitedInterior = HashSet<Pair<Int, Int>>()
    val prevByCell = HashMap<Pair<Int, Int>, EnclosedSpaceInfo>()
    for (ps in previousSpaces) {
      for (c in ps.cellCoords) prevByCell[c] = ps
    }
    val byId = parts.associateBy { it.id }

    val result = mutableListOf<EnclosedSpaceInfo>()
    var idx = 1
    for (gx in minX..maxX) {
      for (gy in minY..maxY) {
        val seed = gx to gy
        if (seed in solidCells || seed in exterior || seed in visitedInterior) continue
        val region = mutableListOf<Pair<Int, Int>>()
        val enclosingIds = linkedSetOf<String>()
        val rQueue = ArrayDeque<Pair<Int, Int>>()
        visitedInterior.add(seed)
        rQueue.add(seed)
        while (rQueue.isNotEmpty()) {
          val (cx, cy) = rQueue.removeFirst()
          region.add(cx to cy)
          for ((dx, dy) in dirs) {
            val nKey = (cx + dx) to (cy + dy)
            val wallParts = solidCells[nKey]
            if (wallParts != null) {
              for (wp in wallParts) enclosingIds.add(wp.id)
            } else if (nKey !in exterior && nKey !in visitedInterior) {
              visitedInterior.add(nKey)
              rQueue.add(nKey)
            }
          }
        }
        val volume = region.size.toFloat().coerceAtLeast(1f)
        val wallDurabilities = enclosingIds.mapNotNull { byId[it]?.durability }
        val minWallDur = wallDurabilities.minOrNull() ?: 80f
        // Material strength determines how much pressure the sealed hull holds before popping
        val maxSafePsu = (minWallDur * 1.1f).coerceIn(28f, 260f)
        val prevMatch = region.firstNotNullOfOrNull { prevByCell[it] }
        val id = "ENCLOSED_$idx"
        val tag = "ENC-${idx.toString().padStart(3, '0')}"
        result.add(
          EnclosedSpaceInfo(
            id = id,
            tag = tag,
            cellCoords = region,
            volume = volume,
            airStored = prevMatch?.airStored ?: 0f,
            pressurePsu = prevMatch?.pressurePsu ?: 0f,
            maxSafePsu = maxSafePsu,
            enclosingPartIds = enclosingIds,
          ),
        )
        idx++
      }
    }
    return result
  }

  private fun isSolidBoundaryPart(type: VehiclePartType): Boolean =
    type != VehiclePartType.CASTER &&
      type != VehiclePartType.PROPELLER &&
      type != VehiclePartType.RADAR &&
      type != VehiclePartType.HEAT_SEEKER_RADAR &&
      type != VehiclePartType.PRESSURE_METER &&
      type != VehiclePartType.TACHOMETER &&
      type != VehiclePartType.ANGLE_SENSOR &&
      type != VehiclePartType.WEIGHT_SENSOR

  /**
   * Computes which connected neighbor of each [VehiclePartType.VALVE] is its input source
   * and which is its output destination using BFS from [GasPortRole.SOURCE] (Air Pumps)
   * and [GasPortRole.STORAGE] (Air Bags/Tanks) toward [GasPortRole.CONSUMER] (Pistons).
   */
  fun detectValveDirections(
    parts: List<VehiclePart>,
    pipes: List<PipeConnection>,
    brokenPartIds: Set<String> = emptySet(),
  ): Map<String, Pair<String?, String?>> {
    val activeById = parts.filter { it.id !in brokenPartIds }.associateBy { it.id }
    val adj = HashMap<String, MutableList<String>>()
    for (p in pipes) {
      if (p.fromPartId !in activeById || p.toPartId !in activeById) continue
      adj.getOrPut(p.fromPartId) { mutableListOf() }.add(p.toPartId)
      adj.getOrPut(p.toPartId) { mutableListOf() }.add(p.fromPartId)
    }

    // Distance from air sources/storage
    val dist = HashMap<String, Int>()
    val q = ArrayDeque<String>()
    for (part in activeById.values) {
      if (part.type.gasRole == GasPortRole.SOURCE) {
        dist[part.id] = 0
        q.add(part.id)
      }
    }
    if (q.isEmpty()) {
      for (part in activeById.values) {
        if (part.type.gasRole == GasPortRole.STORAGE) {
          dist[part.id] = 0
          q.add(part.id)
        }
      }
    }
    while (q.isNotEmpty()) {
      val cur = q.removeFirst()
      val nextD = (dist[cur] ?: 0) + 1
      for (nb in adj[cur].orEmpty()) {
        if (nb !in dist) {
          dist[nb] = nextD
          q.add(nb)
        }
      }
    }

    val result = HashMap<String, Pair<String?, String?>>()
    for (part in activeById.values) {
      if (part.type != VehiclePartType.VALVE) continue
      val neighbors = adj[part.id].orEmpty()
      if (neighbors.isEmpty()) {
        result[part.id] = null to null
        continue
      }
      if (neighbors.size == 1) {
        val only = neighbors.first()
        val onlyRole = activeById[only]?.type?.gasRole
        if (onlyRole == GasPortRole.CONSUMER) {
          result[part.id] = null to only
        } else {
          result[part.id] = only to null
        }
        continue
      }
      val sorted =
        neighbors.sortedBy { nb ->
          val d = dist[nb] ?: 999
          val roleBias =
            when (activeById[nb]?.type?.gasRole) {
              GasPortRole.SOURCE -> -20
              GasPortRole.STORAGE -> -10
              GasPortRole.CONSUMER -> 20
              GasPortRole.SENSOR -> 10
              else -> 0
            }
          d * 5 + roleBias
        }
      result[part.id] = sorted.first() to sorted.last()
    }
    return result
  }

  /** Returns true if a world point lies inside any detected enclosed interior cell (in vehicle local grid space). */
  fun isLocalPointEnclosed(
    localGridX: Float,
    localGridY: Float,
    enclosedSpaces: List<EnclosedSpaceInfo>,
  ): Boolean {
    if (enclosedSpaces.isEmpty()) return false
    val cell = floor(localGridX).toInt() to floor(localGridY).toInt()
    return enclosedSpaces.any { space -> cell in space.cellCoords }
  }

  /**
   * Advances the gas/air network, hydrostatic ocean depth/pressure, valve routing,
   * piston air supply checks, overpressure popping, and enclosed space pressure.
   */
  fun stepGasAndDepth(
    parts: List<VehiclePart>,
    pipes: List<PipeConnection>,
    layer: GroundsLayer,
    controlMode: VehicleControlMode,
    vehicleWorldY: Float,
    dtSec: Float,
    currentAir: Map<String, Float>,
    brokenPartIds: Set<String>,
    valveOpenByPart: Map<String, Boolean>,
    pistonRequestedIds: Set<String>,
    pistonAttachedWeights: Map<String, Float>,
    previousEnclosedSpaces: List<EnclosedSpaceInfo>,
    rotationalSupplyByPart: Map<String, Float>,
    flowPercentInput: Map<String, Float> = emptyMap(),
    gasOutputRequestedIds: Set<String> = emptySet(),
  ): GasNetworkStepResult {
    val activeById = parts.filter { it.id !in brokenPartIds }.associateBy { it.id }
    val nextAir = HashMap<String, Float>(currentAir)
    val nextPressure = HashMap<String, Float>()
    val popped = HashSet<String>()
    val pistonHasAir = HashMap<String, Boolean>()
    val pistonSpeedScale = HashMap<String, Float>()
    val gasOutputThrust = HashMap<String, Float>()
    val reliefOpenMap = HashMap<String, Boolean>()
    val nextFlowPercent = HashMap<String, Float>()
    for (p in activeById.values) {
      if (p.type == VehiclePartType.FLOW_RESTRICTOR) {
        nextFlowPercent[p.id] = (flowPercentInput[p.id] ?: p.flowPercent).coerceIn(0f, 100f)
      }
    }

    // Depth, ambient water pressure, and sunlight attenuation
    val depthMeters =
      if (layer == GroundsLayer.SEA) GroundsTerrain.depthMetersAt(vehicleWorldY) else 0f
    val ambientWaterPsu =
      if (layer == GroundsLayer.SEA) GroundsTerrain.waterPressurePsuAt(vehicleWorldY) else 0f
    val lightFactor =
      if (layer == GroundsLayer.SEA) GroundsTerrain.waterLightFactorAt(vehicleWorldY) else 1f

    // Build adjacency respecting closed valves
    val adj = HashMap<String, MutableList<String>>()
    for (p in pipes) {
      if (p.fromPartId !in activeById || p.toPartId !in activeById) continue
      adj.getOrPut(p.fromPartId) { mutableListOf() }.add(p.toPartId)
      adj.getOrPut(p.toPartId) { mutableListOf() }.add(p.fromPartId)
    }

    val valveDirs = detectValveDirections(parts, pipes, brokenPartIds)

    fun isValvePassable(partId: String): Boolean {
      val part = activeById[partId] ?: return false
      return when (part.type) {
        VehiclePartType.VALVE -> valveOpenByPart[partId] ?: part.valveOpen
        VehiclePartType.FLOW_RESTRICTOR -> (nextFlowPercent[partId] ?: part.flowPercent) > 1f
        else -> true
      }
    }

    // Group connected pipe components crossing only open valves & non-zero restrictors
    fun reachableFrom(startId: String): Set<String> {
      val visited = linkedSetOf<String>()
      val q = ArrayDeque<String>()
      visited.add(startId)
      q.add(startId)
      while (q.isNotEmpty()) {
        val cur = q.removeFirst()
        for (nb in adj[cur].orEmpty()) {
          if (nb in visited) continue
          val nbType = activeById[nb]?.type
          if ((nbType == VehiclePartType.VALVE || nbType == VehiclePartType.FLOW_RESTRICTOR) && !isValvePassable(nb)) continue
          visited.add(nb)
          q.add(nb)
        }
      }
      return visited
    }

    // Minimum flow factor (0..1) across any Flow Restrictor in a reachable network
    fun effectiveFlowFactor(reach: Set<String>): Float {
      var factor = 1f
      for (id in reach) {
        val p = activeById[id] ?: continue
        if (p.type == VehiclePartType.FLOW_RESTRICTOR) {
          val f = ((nextFlowPercent[id] ?: p.flowPercent) / 100f).coerceIn(0f, 1f)
          if (f < factor) factor = f
        }
      }
      return factor
    }

    // 1. Air Pumps generate 5 air/sec (in Pre-Hardmode/Hardmode) and push to connected storage
    for (part in activeById.values) {
      if (part.type != VehiclePartType.AIR_PUMP) continue
      val canPump =
        if (controlMode.requiresRotationalForce) {
          val supply = rotationalSupplyByPart[part.id] ?: 0f
          // Allow connected pump with rotation OR standalone pump if user has no rotation wired yet
          val hasAnyPumpSupply = supply > 0.05f || rotationalSupplyByPart.isEmpty()
          hasAnyPumpSupply
        } else {
          true
        }
      if (!canPump) continue
      val produced = AIR_PUMP_RATE_PER_SEC * dtSec
      val reach = reachableFrom(part.id)
      val storages =
        reach.mapNotNull { id ->
          val cand = activeById[id]
          if (cand != null && cand.type.gasRole == GasPortRole.STORAGE) cand else null
        }
      if (storages.isNotEmpty()) {
        val share = produced / storages.size
        for (st in storages) {
          nextAir[st.id] = (nextAir[st.id] ?: 0f) + share
        }
      } else {
        // Store locally on pump temporarily so enclosed spaces or pressure meter still see output
        nextAir[part.id] = (nextAir[part.id] ?: 0f) + produced
      }
    }

    // 2. Pneumatic Pistons consume air = 1.5x attached weight in Pre-Hardmode/Hardmode
    for (part in activeById.values) {
      if (part.type != VehiclePartType.PNEUMATIC_PISTON) continue
      val requested = part.id in pistonRequestedIds
      if (!requested) {
        pistonHasAir[part.id] = false
        continue
      }
      if (!controlMode.requiresRotationalForce) {
        pistonHasAir[part.id] = true
        pistonSpeedScale[part.id] = 1f
        continue
      }
      val weight = (pistonAttachedWeights[part.id] ?: part.mass * 22f).coerceAtLeast(10f)
      val reach = reachableFrom(part.id)
      val flowFactor = effectiveFlowFactor(reach).coerceAtLeast(0.05f)
      val storages =
        reach.mapNotNull { id ->
          val cand = activeById[id]
          if (cand != null && cand.type.gasRole == GasPortRole.STORAGE && (nextAir[id] ?: 0f) > 0f) {
            cand
          } else {
            null
          }
        }
      val totalAvailable = storages.sumOf { (nextAir[it.id] ?: 0f).toDouble() }.toFloat()
      val peakPsu =
        storages.maxOfOrNull { st ->
          val cap = st.airCapacity.coerceAtLeast(1f)
          ((nextAir[st.id] ?: 0f) / cap) * 100f
        } ?: 0f
      // V3.05: Big pressure = faster actuation speed; gas releases instantaneously as used
      val cost = (weight * PISTON_AIR_PER_WEIGHT * 0.08f) * flowFactor * dtSec
      if (totalAvailable >= cost && cost > 0f) {
        var rem = cost
        for (st in storages) {
          val cur = nextAir[st.id] ?: 0f
          val take = min(cur, rem)
          nextAir[st.id] = (cur - take).coerceAtLeast(0f)
          rem -= take
          if (rem <= 1e-5f) break
        }
        pistonHasAir[part.id] = true
        pistonSpeedScale[part.id] = ((0.35f + peakPsu / 55f) * (0.4f + flowFactor * 0.8f)).coerceIn(0.30f, 3.2f)
      } else {
        pistonHasAir[part.id] = false
        pistonSpeedScale[part.id] = 0f
      }
    }

    // 2b. V3.05 Gas Output: vents gas instantaneously to drop pressure & produce propulsion thrust
    for (part in activeById.values) {
      if (part.type != VehiclePartType.GAS_OUTPUT) continue
      if (part.id !in gasOutputRequestedIds) continue
      val reach = reachableFrom(part.id)
      val flowFactor = effectiveFlowFactor(reach)
      if (flowFactor <= 0.01f) continue
      val storages =
        reach.mapNotNull { id ->
          val cand = activeById[id]
          if (cand != null && cand.type.gasRole == GasPortRole.STORAGE && (nextAir[id] ?: 0f) > 0f) {
            cand
          } else {
            null
          }
        }
      if (storages.isEmpty()) continue
      val totalAvailable = storages.sumOf { (nextAir[it.id] ?: 0f).toDouble() }.toFloat()
      val maxPsu =
        storages.maxOfOrNull { st ->
          val cap = st.airCapacity.coerceAtLeast(1f)
          ((nextAir[st.id] ?: 0f) / cap) * 100f
        } ?: 0f
      // Instant pressure-proportional release
      val releaseRate = (18f + maxPsu * 0.55f) * flowFactor
      val releaseAmount = min(totalAvailable, releaseRate * dtSec)
      if (releaseAmount > 0.001f) {
        var rem = releaseAmount
        for (st in storages) {
          val cur = nextAir[st.id] ?: 0f
          val take = min(cur, rem)
          nextAir[st.id] = (cur - take).coerceAtLeast(0f)
          rem -= take
          if (rem <= 1e-5f) break
        }
        val thrust = (releaseRate * (1.8f + maxPsu * 0.08f)).coerceIn(0f, 900f)
        gasOutputThrust[part.id] = thrust
      }
    }

    // 2c. V3.05 Relief Valve: auto-opens when PSU exceeds reliefPsuLimit and vents excess pressure
    for (part in activeById.values) {
      if (part.type != VehiclePartType.RELIEF_VALVE) continue
      val reach = reachableFrom(part.id)
      val storages =
        reach.mapNotNull { id ->
          val cand = activeById[id]
          if (cand != null && cand.type.gasRole == GasPortRole.STORAGE) cand else null
        }
      var opened = false
      for (st in storages) {
        val cap = st.airCapacity.coerceAtLeast(1f)
        val air = (nextAir[st.id] ?: 0f).coerceAtLeast(0f)
        val internalPsu = (air / cap) * 100f
        if (internalPsu > part.reliefPsuLimit) {
          opened = true
          // Instantly release excess above limit (rapid bleed)
          val targetAir = (part.reliefPsuLimit / 100f) * cap
          val excess = (air - targetAir).coerceAtLeast(0f)
          nextAir[st.id] = (air - excess * (8.5f * dtSec).coerceIn(0.25f, 1f)).coerceAtLeast(targetAir * 0.99f)
        }
      }
      reliefOpenMap[part.id] = opened
    }

    // 3. Compute pressure PSU for Air Bags, Air Tanks, and Pumps + detect overpressure pop
    for (part in activeById.values) {
      when (part.type) {
        VehiclePartType.AIR_BAG, VehiclePartType.AIR_TANK -> {
          val cap = part.airCapacity.coerceAtLeast(1f)
          val air = (nextAir[part.id] ?: 0f).coerceAtLeast(0f)
          val internalPsu = (air / cap) * 100f
          // Ambient water pressure compresses air storage from outside
          val effectivePsu = internalPsu + ambientWaterPsu * 0.55f
          nextPressure[part.id] = effectivePsu
          // Air Bag (plastic) pops sooner than metal Air Tank above capacity
          val popThreshold =
            if (part.type == VehiclePartType.AIR_BAG) 108f else AIR_OVERPRESSURE_POP_PSU
          if (effectivePsu >= popThreshold && air > 0f) {
            popped.add(part.id)
          } else if (part.type == VehiclePartType.AIR_BAG && ambientWaterPsu >= part.durability * 2.1f) {
            popped.add(part.id)
          }
        }
        VehiclePartType.AIR_PUMP -> {
          val reach = reachableFrom(part.id)
          val avg =
            reach
              .mapNotNull { nextPressure[it] }
              .takeIf { it.isNotEmpty() }
              ?.average()
              ?.toFloat() ?: (ambientWaterPsu * 0.25f)
          nextPressure[part.id] = avg
        }
        VehiclePartType.VALVE -> {
          val (inId, outId) = valveDirs[part.id] ?: (null to null)
          val pIn = inId?.let { nextPressure[it] } ?: 0f
          val pOut = outId?.let { nextPressure[it] } ?: 0f
          nextPressure[part.id] = max(pIn, pOut)
        }
        VehiclePartType.FLOW_RESTRICTOR,
        VehiclePartType.RELIEF_VALVE,
        VehiclePartType.GAS_OUTPUT,
        VehiclePartType.PNEUMATIC_PISTON,
        -> {
          val reach = reachableFrom(part.id)
          val maxP = reach.mapNotNull { nextPressure[it] }.maxOrNull() ?: ambientWaterPsu
          nextPressure[part.id] = maxP
        }
        else -> Unit
      }
    }

    // 4. Enclosed space detection & internal pressure buildup
    val detected = detectEnclosedSpaces(parts, brokenPartIds + popped, previousEnclosedSpaces)
    val updatedSpaces =
      detected.map { space ->
        var air = space.airStored
        // Any active Air Pump adjacent to or touching enclosing wall contributes trapped air
        for (part in activeById.values) {
          if (part.type == VehiclePartType.AIR_PUMP && part.id in space.enclosingPartIds) {
            air += AIR_PUMP_RATE_PER_SEC * ENCLOSED_AIR_LEAK_FACTOR * 4f * dtSec
          }
          // Popped air bag/tank inside/touching enclosed space vents all its air into the room
          if (part.id in popped && part.id in space.enclosingPartIds) {
            air += (nextAir[part.id] ?: 0f)
          }
        }
        val cap = (space.volume * 35f).coerceAtLeast(35f)
        val internalPsu = (air / cap) * 100f
        // Deep water crushes unpressurized hull walls slightly; internal air counters it
        val netPsu = max(internalPsu, ambientWaterPsu * 0.35f)
        space.copy(
          airStored = air,
          pressurePsu = netPsu,
        )
      }

    // 5. Compute live Pressure Meter readings (exclusively targets gas storage blocks when selected)
    for (part in activeById.values) {
      if (part.type != VehiclePartType.PRESSURE_METER) continue
      val targetId = part.pressureMeterTargetId
      val targetPart = if (targetId.isNotBlank()) activeById[targetId] else null
      val reading =
        when {
          targetPart != null && targetPart.type.gasRole == GasPortRole.STORAGE ->
            nextPressure[targetId] ?: 0f
          else -> {
            val reach = reachableFrom(part.id)
            reach
              .filter { activeById[it]?.type?.gasRole == GasPortRole.STORAGE }
              .mapNotNull { nextPressure[it] }
              .maxOrNull()
              ?: 0f
          }
        }
      nextPressure[part.id] = reading
    }

    return GasNetworkStepResult(
      partAirStored = nextAir,
      partPressurePsu = nextPressure,
      valveDirectionMap = valveDirs,
      poppedPartIds = popped,
      pistonHasAir = pistonHasAir,
      pistonSpeedScaleByPart = pistonSpeedScale,
      gasOutputThrustByPart = gasOutputThrust,
      reliefValveOpenByPart = reliefOpenMap,
      flowPercentByPart = nextFlowPercent,
      enclosedSpaces = updatedSpaces,
      depthMeters = depthMeters,
      ambientWaterPressurePsu = ambientWaterPsu,
      lightFactor = lightFactor,
    )
  }
}
