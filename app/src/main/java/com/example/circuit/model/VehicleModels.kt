package com.example.circuit.model

import java.util.UUID
import kotlin.math.round

enum class VehicleCategory(val displayName: String) {
  STRUCTURE("Structure"),
  MOVEMENT("Movement"),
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
  val defaultWidth: Float,
  val defaultHeight: Float,
  val uniformScale: Boolean,
  val minSize: Float,
  val maxSize: Float,
  val baseDensity: Float = 1.0f,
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
) {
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

  fun containsPoint(worldX: Float, worldY: Float, padding: Float = 0.12f): Boolean =
    worldX >= gridX - padding &&
      worldX <= gridX + width + padding &&
      worldY >= gridY - padding &&
      worldY <= gridY + height + padding

  fun scaledHorizontally(newWidth: Float, anchorRight: Boolean): VehiclePart {
    return if (type.uniformScale) {
      val snapped = snapUniformWheel(newWidth)
      val nextX = if (anchorRight) gridX + width - snapped else gridX
      val dy = (snapped - height) * 0.5f
      copy(gridX = nextX, gridY = gridY - dy, width = snapped, height = snapped)
    } else {
      val clampedW = clampDim(newWidth)
      val nextX = if (anchorRight) gridX + width - clampedW else gridX
      copy(gridX = nextX, width = clampedW)
    }
  }

  fun scaledVertically(newHeight: Float, anchorBottom: Boolean): VehiclePart {
    return if (type.uniformScale) {
      val snapped = snapUniformWheel(newHeight)
      val nextY = if (anchorBottom) gridY + height - snapped else gridY
      val dx = (snapped - width) * 0.5f
      copy(gridX = gridX - dx, gridY = nextY, width = snapped, height = snapped)
    } else {
      val clampedH = clampDim(newHeight)
      val nextY = if (anchorBottom) gridY + height - clampedH else gridY
      copy(gridY = nextY, height = clampedH)
    }
  }

  private fun clampDim(value: Float): Float {
    val clamped = value.coerceIn(type.minSize, type.maxSize)
    return (round(clamped * 2f) / 2f).coerceIn(type.minSize, type.maxSize)
  }

  private fun snapUniformWheel(value: Float): Float =
    round(value).coerceIn(type.minSize, type.maxSize)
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
  val frictionForce: Float = 0f,
  val netTorque: Float = 0f,
  val groundedContacts: Int = 0,
  val wheelCountGrounded: Int = 0,
  val isBalanced: Boolean = true,
  val isTipping: Boolean = false,
  val activeSpeedCmd: Float = 0f,
  val activeTorqueCmd: Float = 0f,
)

data class GroundsPhysicsState(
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
  val frictionForce: Float = 0f,
  val netTorque: Float = 0f,
  val isBalanced: Boolean = true,
  val isTipping: Boolean = false,
  val wheelCountGrounded: Int = 0,
  val bodies: List<RigidBodyState> = emptyList(),
)
