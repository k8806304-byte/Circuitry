package com.example.circuit.model

import java.util.UUID
import kotlin.math.round

enum class VehicleCategory(val displayName: String) {
  STRUCTURE("Structure"),
  MOVEMENT("Movement"),
  SENSORS("Sensors"),
  CONTROL("Control"),
}

enum class GroundsLayer(val number: Int, val displayName: String, val subtitle: String) {
  INGROUNDS(1, "Ingrounds", "Baseplate & rolling terrain"),
  SEA(2, "Sea", "Ocean waves & buoyancy physics"),
}

data class ContentConnectionPortSpec(
  val id: String,
  val label: String,
  val signalType: SignalType,
  val direction: NodeDirection,
  val description: String,
)

enum class VehiclePartType(
  val displayName: String,
  val shortLabel: String,
  val category: VehicleCategory,
  val subcategory: String? = null,
  val defaultWidth: Float,
  val defaultHeight: Float,
  val uniformScale: Boolean,
  val minSize: Float,
  val maxSize: Float,
  val baseDensity: Float = 1.0f,
  val buoyancyFactor: Float = 1.0f,
  val hasWheelConfig: Boolean = false,
  val connectionPorts: List<ContentConnectionPortSpec> = emptyList(),
) {
  BLOCK_1X1(
    displayName = "1x1 Block",
    shortLabel = "BLK",
    category = VehicleCategory.STRUCTURE,
    defaultWidth = 1f,
    defaultHeight = 1f,
    uniformScale = false,
    minSize = 0.5f,
    maxSize = 8f,
    baseDensity = 1.4f,
    buoyancyFactor = 1.25f,
  ),
  WEDGE_1X1(
    displayName = "1x1 Wedge",
    shortLabel = "WDG",
    category = VehicleCategory.STRUCTURE,
    defaultWidth = 1f,
    defaultHeight = 1f,
    uniformScale = false,
    minSize = 0.5f,
    maxSize = 8f,
    baseDensity = 0.75f,
    buoyancyFactor = 1.45f,
  ),
  WHEEL_2X2(
    displayName = "2x2 Wheel",
    shortLabel = "WHL",
    category = VehicleCategory.MOVEMENT,
    defaultWidth = 2f,
    defaultHeight = 2f,
    uniformScale = true,
    minSize = 1f,
    maxSize = 5f,
    baseDensity = 1.1f,
    buoyancyFactor = 0.85f,
    hasWheelConfig = true,
    connectionPorts =
      listOf(
        ContentConnectionPortSpec(
          id = "torque",
          label = "Torque",
          signalType = SignalType.NUMBER,
          direction = NodeDirection.INPUT,
          description = "How strong the rotation is",
        ),
        ContentConnectionPortSpec(
          id = "speed",
          label = "Speed",
          signalType = SignalType.NUMBER,
          direction = NodeDirection.INPUT,
          description = "Negative backward / positive forward",
        ),
      ),
  ),
  ANGLE_SENSOR(
    displayName = "Angle Sensor",
    shortLabel = "ANG",
    category = VehicleCategory.SENSORS,
    defaultWidth = 1f,
    defaultHeight = 1f,
    uniformScale = false,
    minSize = 1f,
    maxSize = 3f,
    baseDensity = 0.6f,
    connectionPorts =
      listOf(
        ContentConnectionPortSpec(
          id = "block_angle",
          label = "Block Angle",
          signalType = SignalType.NUMBER,
          direction = NodeDirection.OUTPUT,
          description = "Live angle of this sensor block (deg)",
        ),
        ContentConnectionPortSpec(
          id = "vehicle_angle",
          label = "Vehicle Angle",
          signalType = SignalType.NUMBER,
          direction = NodeDirection.OUTPUT,
          description = "Live angle of the whole vehicle (deg)",
        ),
      ),
  ),
  WEIGHT_SENSOR(
    displayName = "Weight Sensor",
    shortLabel = "WGT",
    category = VehicleCategory.SENSORS,
    defaultWidth = 1f,
    defaultHeight = 1f,
    uniformScale = false,
    minSize = 1f,
    maxSize = 4f,
    baseDensity = 0.85f,
    connectionPorts =
      listOf(
        ContentConnectionPortSpec(
          id = "weight",
          label = "Weight",
          signalType = SignalType.NUMBER,
          direction = NodeDirection.OUTPUT,
          description = "Live weight force (N) on this sensor block",
        ),
      ),
  ),
  RADAR(
    displayName = "Radar",
    shortLabel = "RDR",
    category = VehicleCategory.SENSORS,
    defaultWidth = 1f,
    defaultHeight = 1f,
    uniformScale = false,
    minSize = 1f,
    maxSize = 3f,
    baseDensity = 0.7f,
    connectionPorts =
      listOf(
        ContentConnectionPortSpec(
          id = "radar_target",
          label = "Target Pos",
          signalType = SignalType.VECTOR2,
          direction = NodeDirection.OUTPUT,
          description = "Nearest block/vehicle position (X, Y) in hidden vision cone",
        ),
      ),
  ),
  HEAT_SEEKER_RADAR(
    displayName = "Heat Seeker Radar",
    shortLabel = "HSR",
    category = VehicleCategory.SENSORS,
    defaultWidth = 1f,
    defaultHeight = 1f,
    uniformScale = false,
    minSize = 1f,
    maxSize = 3f,
    baseDensity = 0.75f,
    connectionPorts =
      listOf(
        ContentConnectionPortSpec(
          id = "heat_target",
          label = "Heat Target",
          signalType = SignalType.VECTOR2,
          direction = NodeDirection.OUTPUT,
          description = "Nearest heated block/vehicle position (X, Y) in hidden vision cone",
        ),
      ),
  ),
  SERVO(
    displayName = "Servo",
    shortLabel = "SRV",
    category = VehicleCategory.CONTROL,
    defaultWidth = 1f,
    defaultHeight = 1f,
    uniformScale = false,
    minSize = 1f,
    maxSize = 3f,
    baseDensity = 1.25f,
    buoyancyFactor = 0.95f,
    connectionPorts =
      listOf(
        ContentConnectionPortSpec(
          id = "angle",
          label = "Angle",
          signalType = SignalType.NUMBER,
          direction = NodeDirection.INPUT,
          description = "Target angle (deg) for parts welded on top",
        ),
      ),
  ),
  IONEX(
    displayName = "Ionex",
    shortLabel = "ION",
    category = VehicleCategory.MOVEMENT,
    subcategory = "Propulsion",
    defaultWidth = 1f,
    defaultHeight = 2f,
    uniformScale = false,
    minSize = 0.5f,
    maxSize = 4f,
    baseDensity = 0.9f,
    buoyancyFactor = 0.9f,
    connectionPorts =
      listOf(
        ContentConnectionPortSpec(
          id = "thrust",
          label = "Thrust",
          signalType = SignalType.NUMBER,
          direction = NodeDirection.INPUT,
          description = "Thrust magnitude (auto-adjusts output force)",
        ),
        ContentConnectionPortSpec(
          id = "power",
          label = "Power",
          signalType = SignalType.NUMBER,
          direction = NodeDirection.INPUT,
          description = "Power percentage used (0-100%)",
        ),
      ),
  ),
  SEPARATOR(
    displayName = "Seperator",
    shortLabel = "SEP",
    category = VehicleCategory.CONTROL,
    defaultWidth = 1f,
    defaultHeight = 1f,
    uniformScale = false,
    minSize = 0.5f,
    maxSize = 4f,
    baseDensity = 1.0f,
    buoyancyFactor = 1.0f,
    connectionPorts =
      listOf(
        ContentConnectionPortSpec(
          id = "activate",
          label = "Separate",
          signalType = SignalType.BOOL,
          direction = NodeDirection.INPUT,
          description = "Separates welded parts with configured force",
        ),
      ),
  ),
  SUSPENSION(
    displayName = "Suspension",
    shortLabel = "SUS",
    category = VehicleCategory.CONTROL,
    subcategory = "Physics",
    defaultWidth = 1f,
    defaultHeight = 2f,
    uniformScale = false,
    minSize = 0.5f,
    maxSize = 4f,
    baseDensity = 0.85f,
    buoyancyFactor = 1.05f,
  ),
}

data class VehiclePart(
  val id: String = UUID.randomUUID().toString(),
  val type: VehiclePartType,
  val gridX: Float,
  val gridY: Float,
  val width: Float = type.defaultWidth,
  val height: Float = type.defaultHeight,
  val rotationSteps: Int = 0, // 0, 1, 2, 3
  val wheelSpeed: Double = 10.0,
  val wheelTorque: Double = 20.0,
  val wedged: Boolean = false,
  val flipWedge: Boolean = false,
  val tag: String = "",
  val radarVisionDegrees: Float = 60f,
  val buildLayer: Int = 1, // 1 = Collidements (vehicles), 2 = Background (Structure only)
  val rotationAngleDeg: Float? = null, // Custom rotation degrees when using non-90° rotation step
  val separatorForce: Float = 320f, // Force impulse (N) applied when Seperator activates
  val suspensionStiffness: Float = 65f, // Spring stiffness for Suspension strut
  val suspensionDamping: Float = 12f, // Damping coefficient for Suspension strut
  val ionexThrustPreset: Float = 100f, // Easy Mode preloaded thrust force
  val ionexPowerPreset: Float = 100f, // Easy Mode preloaded power percentage (0..100)
  val ionexKeybind: String = "THRUST", // Easy Mode customizable keybind label/letter
  val wheelMaxSpeedPreset: Float = 40f, // Easy Mode preloaded wheel max speed
  val wheelTorquePreset: Float = 40f, // Easy Mode preloaded wheel torque
  val wheelReverseKeybind: String = "A", // Easy Mode preloaded reverse keybind
  val wheelForwardKeybind: String = "D", // Easy Mode preloaded forward keybind
) {
  val effectiveRotationDeg: Float
    get() = rotationAngleDeg ?: (rotationSteps * 90f)

  val centerX: Float
    get() = gridX + width * 0.5f

  val centerY: Float
    get() = gridY + height * 0.5f

  val hasConnections: Boolean
    get() = type.connectionPorts.isNotEmpty()

  val mass: Float
    get() {
      val area = (width * height).coerceAtLeast(0.1f)
      val wedgeFactor = if (type == VehiclePartType.WHEEL_2X2 && wedged) 0.9f else 1.0f
      return area * type.baseDensity * wedgeFactor
    }

  val buoyancyWeightForce: Float
    get() = mass * 22f * type.buoyancyFactor

  fun containsPoint(worldX: Float, worldY: Float, padding: Float = 0.12f): Boolean =
    worldX >= gridX - padding &&
      worldX <= gridX + width + padding &&
      worldY >= gridY - padding &&
      worldY <= gridY + height + padding

  fun scaledHorizontally(newWidth: Float, anchorRight: Boolean, gridSnap: Float = 0.5f): VehiclePart {
    return if (type.uniformScale) {
      val snapped = snapUniformWheel(newWidth, gridSnap)
      val nextX = if (anchorRight) gridX + width - snapped else gridX
      val dy = (snapped - height) * 0.5f
      copy(gridX = nextX, gridY = gridY - dy, width = snapped, height = snapped)
    } else {
      val clampedW = clampDim(newWidth, gridSnap)
      val nextX = if (anchorRight) gridX + width - clampedW else gridX
      copy(gridX = nextX, width = clampedW)
    }
  }

  fun scaledVertically(newHeight: Float, anchorBottom: Boolean, gridSnap: Float = 0.5f): VehiclePart {
    return if (type.uniformScale) {
      val snapped = snapUniformWheel(newHeight, gridSnap)
      val nextY = if (anchorBottom) gridY + height - snapped else gridY
      val dx = (snapped - width) * 0.5f
      copy(gridX = gridX - dx, gridY = nextY, width = snapped, height = snapped)
    } else {
      val clampedH = clampDim(newHeight, gridSnap)
      val nextY = if (anchorBottom) gridY + height - clampedH else gridY
      copy(gridY = nextY, height = clampedH)
    }
  }

  private fun clampDim(value: Float, gridSnap: Float): Float {
    val step = gridSnap.coerceIn(0.125f, 4f)
    val snapped = round(value / step) * step
    return snapped.coerceIn(type.minSize, type.maxSize)
  }

  private fun snapUniformWheel(value: Float, gridSnap: Float): Float {
    val step = gridSnap.coerceIn(0.5f, 4f).let { if (it < 1f) 1f else it }
    return (round(value / step) * step).coerceIn(type.minSize, type.maxSize)
  }
}

enum class VehicleConnectionDirection {
  LOGICS_TO_VEHICLE,
  VEHICLE_TO_LOGICS,
}

enum class VehicleTelemetrySource(
  val id: String,
  val displayName: String,
  val shortLabel: String,
  val signalType: SignalType = SignalType.NUMBER,
) {
  VEHICLE_VX("veh_vx", "Vehicle Speed (vx)", "Vel X", SignalType.NUMBER),
  VEHICLE_X("veh_x", "Vehicle Position X (m)", "Pos X", SignalType.NUMBER),
  VEHICLE_Y("veh_y", "Vehicle Altitude Y (m)", "Alt Y", SignalType.NUMBER),
  VEHICLE_POS("veh_pos", "Vehicle Pos (X, Y)", "Pos Vec2", SignalType.VECTOR2),
  WHEEL_SPEED("wheel_speed", "Wheel Driven Speed", "Whl Spd", SignalType.NUMBER),
  BLOCK_ANGLE("block_angle", "Block Angle (deg)", "Blk Ang", SignalType.NUMBER),
  VEHICLE_ANGLE("vehicle_angle", "Vehicle Angle (deg)", "Veh Ang", SignalType.NUMBER),
  SENSOR_WEIGHT("weight", "Weight (N)", "Weight", SignalType.NUMBER),
  RADAR_TARGET("radar_target", "Radar Target (X, Y)", "Tgt Vec2", SignalType.VECTOR2),
  HEAT_TARGET("heat_target", "Heat Target (X, Y)", "Heat Vec2", SignalType.VECTOR2),
}

data class VehicleConnection(
  val id: String = UUID.randomUUID().toString(),
  val fromComponentId: String = "",
  val fromPortId: String = "",
  val toVehiclePartId: String = "",
  val toInputId: String = "speed",
  val direction: VehicleConnectionDirection = VehicleConnectionDirection.LOGICS_TO_VEHICLE,
  val fromVehiclePartId: String = "",
  val fromTelemetryId: String = "",
  val toComponentId: String = "",
  val toPortId: String = "in",
)

enum class BuildToolMode {
  MOVE,
  WELD,
}

data class VehicleWeld(
  val id: String = UUID.randomUUID().toString(),
  val partAId: String,
  val partBId: String,
) {
  fun connects(a: String, b: String): Boolean =
    (partAId == a && partBId == b) || (partAId == b && partBId == a)

  fun references(partId: String): Boolean = partAId == partId || partBId == partId
}

data class ServoGroupState(
  val servoPartId: String,
  val controlledPartIds: Set<String> = emptySet(),
  val currentAngleRad: Float = 0f,
  val targetAngleRad: Float = 0f,
  val invalidSplitPartIds: Set<String> = emptySet(),
)

data class SeaRipple(
  val x: Float,
  val birthTimeSec: Float,
  val amplitude: Float,
  val speed: Float = 5.4f,
  val maxRadius: Float = 14f,
)

enum class GroundsParticleKind {
  ION_TRAIL,
  STEAM,
  BUBBLE,
}

data class GroundsVfxParticle(
  val kind: GroundsParticleKind,
  val x: Float,
  val y: Float,
  val vx: Float,
  val vy: Float,
  val ageSec: Float,
  val maxAgeSec: Float,
  val radius: Float,
)

data class RigidBodyState(
  val bodyId: String,
  val partIds: List<String>,
  val comX: Float,
  val comY: Float,
  val vx: Float = 0f,
  val vy: Float = 0f,
  val angleRad: Float = 0f,
  val angularVelocity: Float = 0f,
  val wheelAngleRad: Float = 0f,
  val totalMass: Float = 1f,
  val totalWeight: Float = 22f,
  val inertia: Float = 1f,
  val comGridX: Float = 0f,
  val comGridY: Float = 0f,
  val netForceX: Float = 0f,
  val netForceY: Float = 0f,
  val frictionForce: Float = 0f,
  val netTorque: Float = 0f,
  val momentumX: Float = 0f,
  val momentumY: Float = 0f,
  val momentumMag: Float = 0f,
  val speed: Float = 0f,
  val trajectoryPoints: List<Pair<Float, Float>> = emptyList(),
  val groundedContacts: Int = 0,
  val wheelCountGrounded: Int = 0,
  val isBalanced: Boolean = true,
  val isTipping: Boolean = false,
  val activeSpeedCmd: Float = 0f,
  val activeTorqueCmd: Float = 0f,
  val servoStates: Map<String, ServoGroupState> = emptyMap(),
  val servoAngularVelocity: Map<String, Float> = emptyMap(),
  val partBodyAnglesRad: Map<String, Float> = emptyMap(),
  val partHeat: Map<String, Float> = emptyMap(),
  val maxHeat: Float = 0f,
  val buoyancyForce: Float = 0f,
  val submergedRatio: Float = 0f,
  val suspensionCompressions: Map<String, Float> = emptyMap(),
  val partWorldCenters: Map<String, Pair<Float, Float>> = emptyMap(),
)

data class GroundsPhysicsState(
  val layer: GroundsLayer = GroundsLayer.INGROUNDS,
  val vehicleX: Float = 0f,
  val vehicleY: Float = 0f,
  val vx: Float = 0f,
  val vy: Float = 0f,
  val angleRad: Float = 0f,
  val angularVelocity: Float = 0f,
  val wheelAngleRad: Float = 0f,
  val activeSpeedCmd: Float = 0f,
  val activeTorqueCmd: Float = 0f,
  val totalMass: Float = 0f,
  val totalWeight: Float = 0f,
  val comLocalX: Float = 0f,
  val comLocalY: Float = 0f,
  val inertia: Float = 1f,
  val netForceX: Float = 0f,
  val netForceY: Float = 0f,
  val frictionForce: Float = 0f,
  val netTorque: Float = 0f,
  val momentumX: Float = 0f,
  val momentumY: Float = 0f,
  val momentumMag: Float = 0f,
  val speed: Float = 0f,
  val trajectoryPoints: List<Pair<Float, Float>> = emptyList(),
  val isBalanced: Boolean = true,
  val isTipping: Boolean = false,
  val wheelCountGrounded: Int = 0,
  val maxHeat: Float = 0f,
  val buoyancyForce: Float = 0f,
  val submergedRatio: Float = 0f,
  val seaTimeSec: Float = 0f,
  val partHeat: Map<String, Float> = emptyMap(),
  val partWorldCenters: Map<String, Pair<Float, Float>> = emptyMap(),
  val radarTargets: Map<String, Pair<Float, Float>> = emptyMap(),
  val servoAnglesRad: Map<String, Float> = emptyMap(),
  val servoAngularVelocity: Map<String, Float> = emptyMap(),
  val activeIonexThrust: Map<String, Float> = emptyMap(),
  val triggeredSeparatorIds: Set<String> = emptySet(),
  val suspensionCompressions: Map<String, Float> = emptyMap(),
  val seaRipples: List<SeaRipple> = emptyList(),
  val vfxParticles: List<GroundsVfxParticle> = emptyList(),
  val lastBubbleEmitTime: Map<String, Float> = emptyMap(),
  val bodies: List<RigidBodyState> = emptyList(),
)

/** Role of a preloaded Easy Mode keybind action for a part. */
enum class KeybindActionRole {
  WHEEL_REVERSE,
  WHEEL_FORWARD,
  IONEX_THRUST,
}

/** Persisted normalized position and dp size for a grouped Easy Mode keybind HUD button. */
data class KeybindPlacement(
  val groupKey: String,
  val normX: Float,
  val normY: Float,
  val widthDp: Float = 72f,
  val heightDp: Float = 56f,
)

/**
 * Grouped Easy Mode keybind button definition.
 * Grouping rule:
 * - Same normalized key AND same [VehiclePartType] -> combined into one shared button.
 * - Same normalized key AND different [VehiclePartType] -> kept as separate buttons.
 */
data class KeybindGroup(
  val groupKey: String,
  val keyLabel: String,
  val partType: VehiclePartType,
  val role: KeybindActionRole,
  val partIds: List<String>,
  val tags: List<String>,
) {
  val hoverSummary: String
    get() {
      val tagPart =
        if (tags.isEmpty()) "No tag"
        else tags.joinToString(", ") { "#$it" }
      return "${partType.displayName} • $tagPart"
    }
}

fun makeKeybindGroupKey(partType: VehiclePartType, rawKey: String): String {
  val normalized = rawKey.trim().uppercase().ifBlank {
    when (partType) {
      VehiclePartType.IONEX -> "THRUST"
      else -> "KEY"
    }
  }
  return "${partType.name}::$normalized"
}

/**
 * Builds grouped Easy Mode keybinds strictly combining parts that share BOTH
 * the same normalized key string AND the same [VehiclePartType].
 */
fun buildKeybindGroups(parts: List<VehiclePart>): List<KeybindGroup> {
  if (parts.isEmpty()) return emptyList()

  data class Acc(
    val keyLabel: String,
    val partType: VehiclePartType,
    val role: KeybindActionRole,
    val partIds: MutableList<String>,
    val tags: MutableSet<String>,
  )

  val grouped = LinkedHashMap<String, Acc>()
  fun addPart(part: VehiclePart, rawKey: String, role: KeybindActionRole) {
    val label = rawKey.trim().ifBlank {
      when (role) {
        KeybindActionRole.WHEEL_REVERSE -> "A"
        KeybindActionRole.WHEEL_FORWARD -> "D"
        KeybindActionRole.IONEX_THRUST -> "THRUST"
      }
    }
    val groupKey = makeKeybindGroupKey(part.type, label)
    val acc =
      grouped.getOrPut(groupKey) {
        Acc(
          keyLabel = label.uppercase(),
          partType = part.type,
          role = role,
          partIds = mutableListOf(),
          tags = linkedSetOf(),
        )
      }
    if (part.id !in acc.partIds) acc.partIds.add(part.id)
    if (part.tag.isNotBlank()) acc.tags.add(part.tag)
  }

  for (part in parts) {
    if (part.buildLayer == 2) continue
    when (part.type) {
      VehiclePartType.WHEEL_2X2 -> {
        addPart(part, part.wheelReverseKeybind, KeybindActionRole.WHEEL_REVERSE)
        addPart(part, part.wheelForwardKeybind, KeybindActionRole.WHEEL_FORWARD)
      }
      VehiclePartType.IONEX -> {
        addPart(part, part.ionexKeybind, KeybindActionRole.IONEX_THRUST)
      }
      else -> Unit
    }
  }

  return grouped.entries.map { (groupKey, acc) ->
    KeybindGroup(
      groupKey = groupKey,
      keyLabel = acc.keyLabel,
      partType = acc.partType,
      role = acc.role,
      partIds = acc.partIds,
      tags = acc.tags.toList().sorted(),
    )
  }
}

fun defaultKeybindPlacement(group: KeybindGroup, indexInRole: Int = 0): KeybindPlacement =
  when (group.role) {
    KeybindActionRole.WHEEL_REVERSE ->
      KeybindPlacement(
        groupKey = group.groupKey,
        normX = (0.12f + indexInRole * 0.12f).coerceIn(0.08f, 0.92f),
        normY = 0.80f,
        widthDp = 68f,
        heightDp = 58f,
      )
    KeybindActionRole.WHEEL_FORWARD ->
      KeybindPlacement(
        groupKey = group.groupKey,
        normX = (0.24f + indexInRole * 0.12f).coerceIn(0.08f, 0.92f),
        normY = 0.80f,
        widthDp = 68f,
        heightDp = 58f,
      )
    KeybindActionRole.IONEX_THRUST ->
      KeybindPlacement(
        groupKey = group.groupKey,
        normX = (0.86f - indexInRole * 0.14f).coerceIn(0.08f, 0.92f),
        normY = (0.78f - (indexInRole / 3) * 0.16f).coerceIn(0.18f, 0.90f),
        widthDp = 88f,
        heightDp = 62f,
      )
  }

