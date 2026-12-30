package com.example.circuit.data.save

import com.example.circuit.model.CircuitComponent
import com.example.circuit.model.ComponentConfig
import com.example.circuit.model.ComponentRuntime
import com.example.circuit.model.ComponentType
import com.example.circuit.model.ConstantMode
import com.example.circuit.model.KeybindPlacement
import com.example.circuit.model.PipeConnection
import com.example.circuit.model.PulleyConnection
import com.example.circuit.model.SignalValue
import com.example.circuit.model.VehicleConnection
import com.example.circuit.model.VehicleConnectionDirection
import com.example.circuit.model.VehicleControlMode
import com.example.circuit.model.VehiclePart
import com.example.circuit.model.VehiclePartType
import com.example.circuit.model.VehicleWeld
import com.example.circuit.model.Wire
import com.example.circuit.model.normalizeHexColor
import com.example.circuit.model.parseHexToRgb
import com.example.circuit.model.rgbToHex

object CircuitSaveCodecImpl {
  const val CURRENT_SCHEMA_VERSION = 1
  const val CURRENT_APP_VERSION = "3.07"

  fun encode(snapshot: SavedCircuitSnapshot, slotName: String = "Circuit"): String {
    val sb = StringBuilder(2048)
    sb.append("{\n")
    sb.append("  \"schemaVersion\": ").append(CURRENT_SCHEMA_VERSION).append(",\n")
    sb.append("  \"appVersion\": ").append(encodeJsonString(snapshot.appVersion.ifBlank { CURRENT_APP_VERSION })).append(",\n")
    sb.append("  \"slotName\": ").append(encodeJsonString(slotName)).append(",\n")
    sb.append("  \"savedAtMs\": ").append(snapshot.savedAtMs).append(",\n")
    sb.append("  \"cameraOffsetX\": ").append(safeJsonNumber(snapshot.cameraOffsetX.toDouble())).append(",\n")
    sb.append("  \"cameraOffsetY\": ").append(safeJsonNumber(snapshot.cameraOffsetY.toDouble())).append(",\n")
    sb.append("  \"zoom\": ").append(safeJsonNumber(snapshot.zoom.toDouble())).append(",\n")

    sb.append("  \"components\": [\n")
    snapshot.components.forEachIndexed { idx, comp ->
      sb.append("    {\n")
      sb.append("      \"id\": ").append(encodeJsonString(comp.id)).append(",\n")
      sb.append("      \"type\": ").append(encodeJsonString(comp.type.name)).append(",\n")
      sb.append("      \"gridX\": ").append(comp.gridX).append(",\n")
      sb.append("      \"gridY\": ").append(comp.gridY).append(",\n")
      sb.append("      \"rotationSteps\": ").append(comp.rotationSteps).append(",\n")
      sb.append("      \"connectionTag\": ").append(encodeJsonString(comp.connectionTag)).append(",\n")
      sb.append("      \"config\": ")
      appendConfig(sb, comp.config)
      sb.append(",\n")
      sb.append("      \"runtimeState\": ")
      appendRuntimeState(sb, comp)
      sb.append("\n")
      sb.append("    }")
      if (idx < snapshot.components.lastIndex) sb.append(",")
      sb.append("\n")
    }
    sb.append("  ],\n")

    sb.append("  \"wires\": [\n")
    snapshot.wires.forEachIndexed { idx, wire ->
      sb.append("    {")
      sb.append("\"id\": ").append(encodeJsonString(wire.id)).append(", ")
      sb.append("\"fromComponentId\": ").append(encodeJsonString(wire.fromComponentId)).append(", ")
      sb.append("\"fromPortId\": ").append(encodeJsonString(wire.fromPortId)).append(", ")
      sb.append("\"toComponentId\": ").append(encodeJsonString(wire.toComponentId)).append(", ")
      sb.append("\"toPortId\": ").append(encodeJsonString(wire.toPortId))
      sb.append("}")
      if (idx < snapshot.wires.lastIndex) sb.append(",")
      sb.append("\n")
    }
    sb.append("  ],\n")

    sb.append("  \"vehicleParts\": [\n")
    snapshot.vehicleParts.forEachIndexed { idx, part ->
      sb.append("    {")
      sb.append("\"id\": ").append(encodeJsonString(part.id)).append(", ")
      sb.append("\"type\": ").append(encodeJsonString(part.type.name)).append(", ")
      sb.append("\"gridX\": ").append(safeJsonNumber(part.gridX.toDouble())).append(", ")
      sb.append("\"gridY\": ").append(safeJsonNumber(part.gridY.toDouble())).append(", ")
      sb.append("\"width\": ").append(safeJsonNumber(part.width.toDouble())).append(", ")
      sb.append("\"height\": ").append(safeJsonNumber(part.height.toDouble())).append(", ")
      sb.append("\"rotationSteps\": ").append(part.rotationSteps).append(", ")
      sb.append("\"wheelSpeed\": ").append(safeJsonNumber(part.wheelSpeed)).append(", ")
      sb.append("\"wheelTorque\": ").append(safeJsonNumber(part.wheelTorque)).append(", ")
      sb.append("\"wedged\": ").append(part.wedged).append(", ")
      sb.append("\"flipWedge\": ").append(part.flipWedge).append(", ")
      sb.append("\"tag\": ").append(encodeJsonString(part.tag)).append(", ")
      sb.append("\"radarVisionDegrees\": ").append(safeJsonNumber(part.radarVisionDegrees.toDouble())).append(", ")
      sb.append("\"buildLayer\": ").append(part.buildLayer.coerceIn(1, 2)).append(", ")
      sb.append("\"separatorForce\": ").append(safeJsonNumber(part.separatorForce.toDouble())).append(", ")
      sb.append("\"suspensionStiffness\": ").append(safeJsonNumber(part.suspensionStiffness.toDouble())).append(", ")
      sb.append("\"suspensionDamping\": ").append(safeJsonNumber(part.suspensionDamping.toDouble())).append(", ")
      sb.append("\"ionexThrustPreset\": ").append(safeJsonNumber(part.ionexThrustPreset.toDouble())).append(", ")
      sb.append("\"ionexPowerPreset\": ").append(safeJsonNumber(part.ionexPowerPreset.toDouble())).append(", ")
      sb.append("\"ionexKeybind\": ").append(encodeJsonString(part.ionexKeybind)).append(", ")
      sb.append("\"wheelMaxSpeedPreset\": ").append(safeJsonNumber(part.wheelMaxSpeedPreset.toDouble())).append(", ")
      sb.append("\"wheelTorquePreset\": ").append(safeJsonNumber(part.wheelTorquePreset.toDouble())).append(", ")
      sb.append("\"wheelReverseKeybind\": ").append(encodeJsonString(part.wheelReverseKeybind)).append(", ")
      sb.append("\"wheelForwardKeybind\": ").append(encodeJsonString(part.wheelForwardKeybind)).append(", ")
      sb.append("\"separatorKeybind\": ").append(encodeJsonString(part.separatorKeybind)).append(", ")
      sb.append("\"trackReverseKeybind\": ").append(encodeJsonString(part.trackReverseKeybind)).append(", ")
      sb.append("\"trackForwardKeybind\": ").append(encodeJsonString(part.trackForwardKeybind)).append(", ")
      sb.append("\"propellerThrustPreset\": ").append(safeJsonNumber(part.propellerThrustPreset.toDouble())).append(", ")
      sb.append("\"propellerPowerPreset\": ").append(safeJsonNumber(part.propellerPowerPreset.toDouble())).append(", ")
      sb.append("\"propellerKeybindA\": ").append(encodeJsonString(part.propellerKeybindA)).append(", ")
      sb.append("\"propellerKeybindB\": ").append(encodeJsonString(part.propellerKeybindB)).append(", ")
      sb.append("\"motorForce\": ").append(safeJsonNumber(part.motorForce.toDouble())).append(", ")
      sb.append("\"motorKeybind\": ").append(encodeJsonString(part.motorKeybind)).append(", ")
      sb.append("\"motorToggle\": ").append(part.motorToggle).append(", ")
      sb.append("\"clutchEngaged\": ").append(part.clutchEngaged).append(", ")
      sb.append("\"clutchKeybind\": ").append(encodeJsonString(part.clutchKeybind)).append(", ")
      sb.append("\"clutchToggle\": ").append(part.clutchToggle).append(", ")
      sb.append("\"isControllable\": ").append(part.isControllable).append(", ")
      sb.append("\"durability\": ").append(safeJsonNumber(part.durability.toDouble())).append(", ")
      sb.append("\"pistonTargetHeight\": ").append(safeJsonNumber(part.pistonTargetHeight.toDouble())).append(", ")
      sb.append("\"pistonKeybind\": ").append(encodeJsonString(part.pistonKeybind)).append(", ")
      sb.append("\"pistonToggle\": ").append(part.pistonToggle).append(", ")
      sb.append("\"valveKeybind\": ").append(encodeJsonString(part.valveKeybind)).append(", ")
      sb.append("\"valveToggle\": ").append(part.valveToggle).append(", ")
      sb.append("\"valveOpen\": ").append(part.valveOpen).append(", ")
      sb.append("\"springKeybind\": ").append(encodeJsonString(part.springKeybind)).append(", ")
      sb.append("\"tntForce\": ").append(safeJsonNumber(part.tntForce.toDouble())).append(", ")
      sb.append("\"tntRange\": ").append(safeJsonNumber(part.tntRange.toDouble())).append(", ")
      sb.append("\"tntPower\": ").append(safeJsonNumber(part.tntPower.toDouble())).append(", ")
      sb.append("\"gunpowderCompressed\": ").append(part.gunpowderCompressed.coerceIn(1, 5)).append(", ")
      sb.append("\"pressureMeterTargetId\": ").append(encodeJsonString(part.pressureMeterTargetId)).append(", ")
      sb.append("\"reliefPsuLimit\": ").append(safeJsonNumber(part.reliefPsuLimit.toDouble())).append(", ")
      sb.append("\"flowPercent\": ").append(safeJsonNumber(part.flowPercent.toDouble())).append(", ")
      sb.append("\"flowIncreaseKeybind\": ").append(encodeJsonString(part.flowIncreaseKeybind)).append(", ")
      sb.append("\"flowDecreaseKeybind\": ").append(encodeJsonString(part.flowDecreaseKeybind)).append(", ")
      sb.append("\"gasOutputKeybind\": ").append(encodeJsonString(part.gasOutputKeybind)).append(", ")
      sb.append("\"gasOutputToggle\": ").append(part.gasOutputToggle).append(", ")
      sb.append("\"servoKeybindLeft\": ").append(encodeJsonString(part.servoKeybindLeft)).append(", ")
      sb.append("\"servoKeybindRight\": ").append(encodeJsonString(part.servoKeybindRight)).append(", ")
      sb.append("\"servoKeyAngleStep\": ").append(safeJsonNumber(part.servoKeyAngleStep.toDouble())).append(", ")
      sb.append("\"governorTargetRpm\": ").append(safeJsonNumber(part.governorTargetRpm.toDouble())).append(", ")
      sb.append("\"tachometerTargetId\": ").append(encodeJsonString(part.tachometerTargetId))
      if (part.rotationAngleDeg != null) {
        sb.append(", \"rotationAngleDeg\": ").append(safeJsonNumber(part.rotationAngleDeg.toDouble()))
      }
      sb.append("}")
      if (idx < snapshot.vehicleParts.lastIndex) sb.append(",")
      sb.append("\n")
    }
    sb.append("  ],\n")

    sb.append("  \"vehicleWelds\": [\n")
    snapshot.vehicleWelds.forEachIndexed { idx, weld ->
      sb.append("    {")
      sb.append("\"id\": ").append(encodeJsonString(weld.id)).append(", ")
      sb.append("\"partAId\": ").append(encodeJsonString(weld.partAId)).append(", ")
      sb.append("\"partBId\": ").append(encodeJsonString(weld.partBId))
      sb.append("}")
      if (idx < snapshot.vehicleWelds.lastIndex) sb.append(",")
      sb.append("\n")
    }
    sb.append("  ],\n")

    sb.append("  \"vehiclePulleys\": [\n")
    snapshot.vehiclePulleys.forEachIndexed { idx, pulley ->
      sb.append("    {")
      sb.append("\"id\": ").append(encodeJsonString(pulley.id)).append(", ")
      sb.append("\"fromPartId\": ").append(encodeJsonString(pulley.fromPartId)).append(", ")
      sb.append("\"toPartId\": ").append(encodeJsonString(pulley.toPartId))
      sb.append("}")
      if (idx < snapshot.vehiclePulleys.lastIndex) sb.append(",")
      sb.append("\n")
    }
    sb.append("  ],\n")

    sb.append("  \"vehiclePipes\": [\n")
    snapshot.vehiclePipes.forEachIndexed { idx, pipe ->
      sb.append("    {")
      sb.append("\"id\": ").append(encodeJsonString(pipe.id)).append(", ")
      sb.append("\"fromPartId\": ").append(encodeJsonString(pipe.fromPartId)).append(", ")
      sb.append("\"toPartId\": ").append(encodeJsonString(pipe.toPartId))
      sb.append("}")
      if (idx < snapshot.vehiclePipes.lastIndex) sb.append(",")
      sb.append("\n")
    }
    sb.append("  ],\n")

    sb.append("  \"controlMode\": ").append(encodeJsonString(snapshot.controlMode.name)).append(",\n")
    sb.append("  \"vehicleCameraOffsetX\": ").append(safeJsonNumber(snapshot.vehicleCameraOffsetX.toDouble())).append(",\n")
    sb.append("  \"vehicleCameraOffsetY\": ").append(safeJsonNumber(snapshot.vehicleCameraOffsetY.toDouble())).append(",\n")
    sb.append("  \"vehicleZoom\": ").append(safeJsonNumber(snapshot.vehicleZoom.toDouble())).append(",\n")

    sb.append("  \"vehicleConnections\": [\n")
    snapshot.vehicleConnections.forEachIndexed { idx, conn ->
      sb.append("    {")
      sb.append("\"id\": ").append(encodeJsonString(conn.id)).append(", ")
      sb.append("\"direction\": ").append(encodeJsonString(conn.direction.name)).append(", ")
      sb.append("\"fromComponentId\": ").append(encodeJsonString(conn.fromComponentId)).append(", ")
      sb.append("\"fromPortId\": ").append(encodeJsonString(conn.fromPortId)).append(", ")
      sb.append("\"toVehiclePartId\": ").append(encodeJsonString(conn.toVehiclePartId)).append(", ")
      sb.append("\"toInputId\": ").append(encodeJsonString(conn.toInputId)).append(", ")
      sb.append("\"fromVehiclePartId\": ").append(encodeJsonString(conn.fromVehiclePartId)).append(", ")
      sb.append("\"fromTelemetryId\": ").append(encodeJsonString(conn.fromTelemetryId)).append(", ")
      sb.append("\"toComponentId\": ").append(encodeJsonString(conn.toComponentId)).append(", ")
      sb.append("\"toPortId\": ").append(encodeJsonString(conn.toPortId))
      sb.append("}")
      if (idx < snapshot.vehicleConnections.lastIndex) sb.append(",")
      sb.append("\n")
    }
    sb.append("  ],\n")
    sb.append("  \"keybindLayouts\": [\n")
    val layoutEntries = snapshot.keybindLayouts.values.toList()
    layoutEntries.forEachIndexed { idx, kp ->
      sb.append("    {")
      sb.append("\"groupKey\": ").append(encodeJsonString(kp.groupKey)).append(", ")
      sb.append("\"normX\": ").append(safeJsonNumber(kp.normX.toDouble())).append(", ")
      sb.append("\"normY\": ").append(safeJsonNumber(kp.normY.toDouble())).append(", ")
      sb.append("\"widthDp\": ").append(safeJsonNumber(kp.widthDp.toDouble())).append(", ")
      sb.append("\"heightDp\": ").append(safeJsonNumber(kp.heightDp.toDouble()))
      sb.append("}")
      if (idx < layoutEntries.lastIndex) sb.append(",")
      sb.append("\n")
    }
    sb.append("  ]\n")
    sb.append("}\n")
    return sb.toString()
  }

  fun decode(rawJson: String): Result<SavedCircuitSnapshot> =
    runCatching {
      val root = JsonMiniReader(rawJson).parseValue() as? Map<*, *>
        ?: error("Invalid circuit save format")

      val appVersion = root["appVersion"] as? String ?: "1.0"
      val savedAtMs = (root["savedAtMs"] as? Number)?.toLong() ?: 0L
      val cameraOffsetX = (root["cameraOffsetX"] as? Number)?.toFloat() ?: 0f
      val cameraOffsetY = (root["cameraOffsetY"] as? Number)?.toFloat() ?: 0f
      val zoom = ((root["zoom"] as? Number)?.toFloat() ?: 1f).coerceIn(0.45f, 2.2f)

      val rawComponents = root["components"] as? List<*> ?: emptyList<Any>()
      val components =
        rawComponents.mapNotNull { item ->
          val map = item as? Map<*, *> ?: return@mapNotNull null
          val typeName = map["type"] as? String ?: return@mapNotNull null
          val type = ComponentType.entries.find { it.name == typeName } ?: return@mapNotNull null
          val id = (map["id"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
          val gridX = (map["gridX"] as? Number)?.toInt() ?: 0
          val gridY = (map["gridY"] as? Number)?.toInt() ?: 0
          val rotationSteps = ((map["rotationSteps"] as? Number)?.toInt() ?: 0) % 4
          val connectionTag = (map["connectionTag"] as? String).orEmpty()

          val cfgMap = map["config"] as? Map<*, *>
          val config = parseConfig(cfgMap)

          val rtMap = map["runtimeState"] as? Map<*, *>
          val runtime = parseRuntimeState(rtMap, type, config)

          CircuitComponent(
            id = id,
            type = type,
            gridX = gridX,
            gridY = gridY,
            rotationSteps = rotationSteps,
            config = config,
            runtime = runtime,
            connectionTag = connectionTag,
          )
        }

      val compTypesById = components.associate { it.id to it.type }
      val rawWires = root["wires"] as? List<*> ?: emptyList<Any>()
      val wires =
        rawWires.mapNotNull { item ->
          val map = item as? Map<*, *> ?: return@mapNotNull null
          val id = (map["id"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
          val fromComp = map["fromComponentId"] as? String ?: return@mapNotNull null
          val fromPort = map["fromPortId"] as? String ?: return@mapNotNull null
          val toComp = map["toComponentId"] as? String ?: return@mapNotNull null
          val rawToPort = map["toPortId"] as? String ?: return@mapNotNull null
          val targetType = compTypesById[toComp] ?: return@mapNotNull null
          if (!compTypesById.containsKey(fromComp)) return@mapNotNull null
          val toPort =
            if ((targetType == ComponentType.VECTOR2_DIST_DIAGONAL ||
                targetType == ComponentType.VECTOR2_DIST_STRAIGHT) &&
              rawToPort == "in"
            ) {
              "a"
            } else {
              rawToPort
            }
          Wire(
            id = id,
            fromComponentId = fromComp,
            fromPortId = fromPort,
            toComponentId = toComp,
            toPortId = toPort,
          )
        }

      val compIds = components.map { it.id }.toSet()
      val rawVehicleParts = root["vehicleParts"] as? List<*> ?: emptyList<Any>()
      val vehicleParts =
        rawVehicleParts.mapNotNull { item ->
          val map = item as? Map<*, *> ?: return@mapNotNull null
          val id = (map["id"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
          val typeName = map["type"] as? String ?: return@mapNotNull null
          val type = VehiclePartType.entries.find { it.name == typeName } ?: return@mapNotNull null
          val gx = (map["gridX"] as? Number)?.toFloat() ?: 0f
          val gy = (map["gridY"] as? Number)?.toFloat() ?: 0f
          val rawW = ((map["width"] as? Number)?.toFloat() ?: type.defaultWidth).coerceIn(type.minSize, type.maxSize)
          val rawH = ((map["height"] as? Number)?.toFloat() ?: type.defaultHeight).coerceIn(type.minSize, type.maxSize)
          val w = rawW
          val h = if (type.uniformScale) w else rawH
          val rot = (((map["rotationSteps"] as? Number)?.toInt() ?: 0) % 4 + 4) % 4
          val spd = (map["wheelSpeed"] as? Number)?.toDouble() ?: 10.0
          val trq = (map["wheelTorque"] as? Number)?.toDouble() ?: 20.0
          val wedged = (map["wedged"] as? Boolean) ?: false
          val flipWedge = (map["flipWedge"] as? Boolean) ?: false
          val tag = (map["tag"] as? String).orEmpty()
          val radarVision = ((map["radarVisionDegrees"] as? Number)?.toFloat() ?: 60f).coerceIn(5f, 360f)
          val buildLayer = ((map["buildLayer"] as? Number)?.toInt() ?: 1).coerceIn(1, 2)
          val rotationAngleDeg = (map["rotationAngleDeg"] as? Number)?.toFloat()
          val separatorForce = ((map["separatorForce"] as? Number)?.toFloat() ?: 320f).coerceIn(50f, 1500f)
          val suspensionStiffness = ((map["suspensionStiffness"] as? Number)?.toFloat() ?: 65f).coerceIn(10f, 200f)
          val suspensionDamping = ((map["suspensionDamping"] as? Number)?.toFloat() ?: 12f).coerceIn(1f, 40f)
          val ionexThrustPreset = ((map["ionexThrustPreset"] as? Number)?.toFloat() ?: 100f).coerceIn(0f, 500f)
          val ionexPowerPreset = ((map["ionexPowerPreset"] as? Number)?.toFloat() ?: 100f).coerceIn(0f, 100f)
          val ionexKeybind = (map["ionexKeybind"] as? String)?.takeIf { it.isNotBlank() } ?: "THRUST"
          val wheelMaxSpeedPreset = ((map["wheelMaxSpeedPreset"] as? Number)?.toFloat() ?: 40f).coerceIn(5f, 140f)
          val wheelTorquePreset = ((map["wheelTorquePreset"] as? Number)?.toFloat() ?: 40f).coerceIn(5f, 200f)
          val wheelReverseKeybind = (map["wheelReverseKeybind"] as? String)?.takeIf { it.isNotBlank() } ?: "A"
          val wheelForwardKeybind = (map["wheelForwardKeybind"] as? String)?.takeIf { it.isNotBlank() } ?: "D"
          val separatorKeybind = (map["separatorKeybind"] as? String)?.takeIf { it.isNotBlank() } ?: "SEPARATE"
          val trackReverseKeybind = (map["trackReverseKeybind"] as? String)?.takeIf { it.isNotBlank() } ?: "A"
          val trackForwardKeybind = (map["trackForwardKeybind"] as? String)?.takeIf { it.isNotBlank() } ?: "D"
          val propellerThrustPreset = ((map["propellerThrustPreset"] as? Number)?.toFloat() ?: 90f).coerceIn(0f, 400f)
          val propellerPowerPreset = ((map["propellerPowerPreset"] as? Number)?.toFloat() ?: 100f).coerceIn(0f, 100f)
          val propellerKeybindA = (map["propellerKeybindA"] as? String)?.takeIf { it.isNotBlank() } ?: "A"
          val propellerKeybindB = (map["propellerKeybindB"] as? String)?.takeIf { it.isNotBlank() } ?: "B"
          val motorForce = ((map["motorForce"] as? Number)?.toFloat() ?: 60f).coerceIn(5f, 250f)
          val motorKeybind = (map["motorKeybind"] as? String)?.takeIf { it.isNotBlank() } ?: "RUN"
          val motorToggle = (map["motorToggle"] as? Boolean) ?: false
          val clutchEngaged = (map["clutchEngaged"] as? Boolean) ?: true
          val clutchKeybind = (map["clutchKeybind"] as? String)?.takeIf { it.isNotBlank() } ?: "CLUTCH"
          val clutchToggle = (map["clutchToggle"] as? Boolean) ?: false
          val isControllable = (map["isControllable"] as? Boolean) ?: true
          val durability = ((map["durability"] as? Number)?.toFloat() ?: type.defaultDurability).coerceIn(5f, 1000f)
          val pistonTargetHeight = ((map["pistonTargetHeight"] as? Number)?.toFloat() ?: 2f).coerceIn(0.5f, 6f)
          val pistonKeybind = (map["pistonKeybind"] as? String)?.takeIf { it.isNotBlank() } ?: "PUSH"
          val pistonToggle = (map["pistonToggle"] as? Boolean) ?: false
          val valveKeybind = (map["valveKeybind"] as? String)?.takeIf { it.isNotBlank() } ?: "VALVE"
          val valveToggle = (map["valveToggle"] as? Boolean) ?: false
          val valveOpen = (map["valveOpen"] as? Boolean) ?: false
          val springKeybind = (map["springKeybind"] as? String)?.takeIf { it.isNotBlank() } ?: "UNLOAD"
          val tntForce = ((map["tntForce"] as? Number)?.toFloat() ?: 180f).coerceIn(10f, 3000f)
          val tntRange = ((map["tntRange"] as? Number)?.toFloat() ?: 6f).coerceIn(1f, 24f)
          val tntPower = ((map["tntPower"] as? Number)?.toFloat() ?: 120f).coerceIn(10f, 1000f)
          val gunpowderCompressed = ((map["gunpowderCompressed"] as? Number)?.toInt() ?: 1).coerceIn(1, 5)
          val pressureMeterTargetId = (map["pressureMeterTargetId"] as? String).orEmpty()
          val reliefPsuLimit = (map["reliefPsuLimit"] as? Number)?.toFloat() ?: 60f
          val flowPercent = (map["flowPercent"] as? Number)?.toFloat() ?: 50f
          val flowIncreaseKeybind = (map["flowIncreaseKeybind"] as? String)?.ifBlank { "FLOW+" } ?: "FLOW+"
          val flowDecreaseKeybind = (map["flowDecreaseKeybind"] as? String)?.ifBlank { "FLOW-" } ?: "FLOW-"
          val gasOutputKeybind = (map["gasOutputKeybind"] as? String)?.ifBlank { "VENT" } ?: "VENT"
          val gasOutputToggle = (map["gasOutputToggle"] as? Boolean) ?: false
          val servoKeybindLeft = (map["servoKeybindLeft"] as? String)?.ifBlank { "Q" } ?: "Q"
          val servoKeybindRight = (map["servoKeybindRight"] as? String)?.ifBlank { "E" } ?: "E"
          val servoKeyAngleStep = (map["servoKeyAngleStep"] as? Number)?.toFloat() ?: 90f
          val governorTargetRpm = (map["governorTargetRpm"] as? Number)?.toFloat() ?: 50f
          val tachometerTargetId = (map["tachometerTargetId"] as? String).orEmpty()
          VehiclePart(
            id = id,
            type = type,
            gridX = gx,
            gridY = gy,
            width = w,
            height = h,
            rotationSteps = rot,
            wheelSpeed = spd,
            wheelTorque = trq,
            wedged = wedged,
            flipWedge = flipWedge,
            tag = tag,
            radarVisionDegrees = radarVision,
            buildLayer = 1,
            rotationAngleDeg = rotationAngleDeg,
            separatorForce = separatorForce,
            separatorKeybind = separatorKeybind,
            suspensionStiffness = suspensionStiffness,
            suspensionDamping = suspensionDamping,
            ionexThrustPreset = ionexThrustPreset,
            ionexPowerPreset = ionexPowerPreset,
            ionexKeybind = ionexKeybind,
            wheelMaxSpeedPreset = wheelMaxSpeedPreset,
            wheelTorquePreset = wheelTorquePreset,
            wheelReverseKeybind = wheelReverseKeybind,
            wheelForwardKeybind = wheelForwardKeybind,
            trackReverseKeybind = trackReverseKeybind,
            trackForwardKeybind = trackForwardKeybind,
            propellerThrustPreset = propellerThrustPreset,
            propellerPowerPreset = propellerPowerPreset,
            propellerKeybindA = propellerKeybindA,
            propellerKeybindB = propellerKeybindB,
            motorForce = motorForce,
            motorKeybind = motorKeybind,
            motorToggle = motorToggle,
            clutchEngaged = clutchEngaged,
            clutchKeybind = clutchKeybind,
            clutchToggle = clutchToggle,
            isControllable = isControllable,
            durability = durability,
            pistonTargetHeight = pistonTargetHeight,
            pistonKeybind = pistonKeybind,
            pistonToggle = pistonToggle,
            valveKeybind = valveKeybind,
            valveToggle = valveToggle,
            valveOpen = valveOpen,
            springKeybind = springKeybind,
            tntForce = tntForce,
            tntRange = tntRange,
            tntPower = tntPower,
            gunpowderCompressed = gunpowderCompressed,
            pressureMeterTargetId = pressureMeterTargetId,
            reliefPsuLimit = reliefPsuLimit,
            flowPercent = flowPercent,
            flowIncreaseKeybind = flowIncreaseKeybind,
            flowDecreaseKeybind = flowDecreaseKeybind,
            gasOutputKeybind = gasOutputKeybind,
            gasOutputToggle = gasOutputToggle,
            servoKeybindLeft = servoKeybindLeft,
            servoKeybindRight = servoKeybindRight,
            servoKeyAngleStep = servoKeyAngleStep,
            governorTargetRpm = governorTargetRpm,
            tachometerTargetId = tachometerTargetId,
          )
        }
      val partIds = vehicleParts.map { it.id }.toSet()

      val rawWelds = root["vehicleWelds"] as? List<*> ?: emptyList<Any>()
      val vehicleWelds =
        rawWelds.mapNotNull { item ->
          val map = item as? Map<*, *> ?: return@mapNotNull null
          val id = (map["id"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
          val a = map["partAId"] as? String ?: return@mapNotNull null
          val b = map["partBId"] as? String ?: return@mapNotNull null
          if (a == b || !partIds.contains(a) || !partIds.contains(b)) return@mapNotNull null
          VehicleWeld(id = id, partAId = a, partBId = b)
        }

      val rawPulleys = root["vehiclePulleys"] as? List<*> ?: emptyList<Any>()
      val vehiclePulleys =
        rawPulleys.mapNotNull { item ->
          val map = item as? Map<*, *> ?: return@mapNotNull null
          val id = (map["id"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
          val fromId = map["fromPartId"] as? String ?: return@mapNotNull null
          val toId = map["toPartId"] as? String ?: return@mapNotNull null
          if (fromId == toId || !partIds.contains(fromId) || !partIds.contains(toId)) return@mapNotNull null
          PulleyConnection(id = id, fromPartId = fromId, toPartId = toId)
        }

      val rawPipes = root["vehiclePipes"] as? List<*> ?: emptyList<Any>()
      val vehiclePipes =
        rawPipes.mapNotNull { item ->
          val map = item as? Map<*, *> ?: return@mapNotNull null
          val id = (map["id"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
          val fromId = map["fromPartId"] as? String ?: return@mapNotNull null
          val toId = map["toPartId"] as? String ?: return@mapNotNull null
          if (fromId == toId || !partIds.contains(fromId) || !partIds.contains(toId)) return@mapNotNull null
          PipeConnection(id = id, fromPartId = fromId, toPartId = toId)
        }

      val controlModeName = root["controlMode"] as? String
      val controlMode =
        VehicleControlMode.entries.find { it.name == controlModeName } ?: VehicleControlMode.STANDARD

      val rawVehicleConns = root["vehicleConnections"] as? List<*> ?: emptyList<Any>()
      val vehicleConnections =
        rawVehicleConns.mapNotNull { item ->
          val map = item as? Map<*, *> ?: return@mapNotNull null
          val id = (map["id"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
          val dirName = map["direction"] as? String
          val direction =
            VehicleConnectionDirection.entries.find { it.name == dirName }
              ?: VehicleConnectionDirection.LOGICS_TO_VEHICLE
          val fromComp = map["fromComponentId"] as? String ?: ""
          val fromPort = map["fromPortId"] as? String ?: ""
          val toPart = map["toVehiclePartId"] as? String ?: ""
          val toInput = map["toInputId"] as? String ?: "speed"
          val fromPart = map["fromVehiclePartId"] as? String ?: ""
          val fromTelemetry = map["fromTelemetryId"] as? String ?: ""
          val toComp = map["toComponentId"] as? String ?: ""
          val toPort = map["toPortId"] as? String ?: "in"
          if (direction == VehicleConnectionDirection.LOGICS_TO_VEHICLE) {
            if (!compIds.contains(fromComp) || !partIds.contains(toPart)) return@mapNotNull null
          } else {
            if (!compIds.contains(toComp)) return@mapNotNull null
            if (fromPart.isNotBlank() && !partIds.contains(fromPart)) return@mapNotNull null
          }
          VehicleConnection(
            id = id,
            fromComponentId = fromComp,
            fromPortId = fromPort,
            toVehiclePartId = toPart,
            toInputId = toInput,
            direction = direction,
            fromVehiclePartId = fromPart,
            fromTelemetryId = fromTelemetry,
            toComponentId = toComp,
            toPortId = toPort,
          )
        }

      val vehicleCamX = (root["vehicleCameraOffsetX"] as? Number)?.toFloat() ?: 0f
      val vehicleCamY = (root["vehicleCameraOffsetY"] as? Number)?.toFloat() ?: 0f
      val vehicleZoom = ((root["vehicleZoom"] as? Number)?.toFloat() ?: 1f).coerceIn(0.45f, 2.2f)

      val rawKeybindLayouts = root["keybindLayouts"] as? List<*> ?: emptyList<Any>()
      val keybindLayouts =
        buildMap<String, KeybindPlacement> {
          rawKeybindLayouts.forEach { item ->
            val map = item as? Map<*, *> ?: return@forEach
            val groupKey = (map["groupKey"] as? String)?.takeIf { it.isNotBlank() } ?: return@forEach
            val nx = ((map["normX"] as? Number)?.toFloat() ?: 0.5f).coerceIn(0.04f, 0.96f)
            val ny = ((map["normY"] as? Number)?.toFloat() ?: 0.8f).coerceIn(0.06f, 0.94f)
            val w = ((map["widthDp"] as? Number)?.toFloat() ?: 72f).coerceIn(48f, 240f)
            val h = ((map["heightDp"] as? Number)?.toFloat() ?: 56f).coerceIn(48f, 200f)
            put(groupKey, KeybindPlacement(groupKey = groupKey, normX = nx, normY = ny, widthDp = w, heightDp = h))
          }
        }

      SavedCircuitSnapshot(
        appVersion = appVersion,
        savedAtMs = savedAtMs,
        cameraOffsetX = cameraOffsetX,
        cameraOffsetY = cameraOffsetY,
        zoom = zoom,
        components = components,
        wires = wires,
        vehicleParts = vehicleParts,
        vehicleConnections = vehicleConnections,
        vehicleWelds = vehicleWelds,
        vehiclePulleys = vehiclePulleys,
        vehiclePipes = vehiclePipes,
        controlMode = controlMode,
        vehicleCameraOffsetX = vehicleCamX,
        vehicleCameraOffsetY = vehicleCamY,
        vehicleZoom = vehicleZoom,
        keybindLayouts = keybindLayouts,
      )
    }

  private fun appendConfig(sb: StringBuilder, cfg: ComponentConfig) {
    sb.append("{")
    sb.append("\"counterStep\": ").append(safeJsonNumber(cfg.counterStep)).append(", ")
    sb.append("\"counterDefault\": ").append(safeJsonNumber(cfg.counterDefault)).append(", ")
    sb.append("\"buttonToggleable\": ").append(cfg.buttonToggleable).append(", ")
    sb.append("\"dualButtonAToggleable\": ").append(cfg.dualButtonAToggleable).append(", ")
    sb.append("\"dualButtonBToggleable\": ").append(cfg.dualButtonBToggleable).append(", ")
    sb.append("\"customDisplayText\": ").append(encodeJsonString(cfg.customDisplayText)).append(", ")
    sb.append("\"screen8x8ColorArgb\": ").append(cfg.screen8x8ColorArgb).append(", ")
    sb.append("\"screen8x8KeepTrail\": ").append(cfg.screen8x8KeepTrail).append(", ")
    sb.append("\"screen8x8Resolution\": ").append(cfg.screen8x8Resolution).append(", ")
    sb.append("\"screen8x8UseVector2Input\": ").append(cfg.screen8x8UseVector2Input).append(", ")
    sb.append("\"roundDecimals\": ").append(cfg.roundDecimals).append(", ")
    sb.append("\"constA\": ").append(safeJsonNumber(cfg.constA)).append(", ")
    sb.append("\"constB\": ").append(safeJsonNumber(cfg.constB)).append(", ")
    sb.append("\"constIn\": ").append(safeJsonNumber(cfg.constIn)).append(", ")
    sb.append("\"constVecBX\": ").append(safeJsonNumber(cfg.constVecBX)).append(", ")
    sb.append("\"constVecBY\": ").append(safeJsonNumber(cfg.constVecBY)).append(", ")
    sb.append("\"constStrA\": ").append(encodeJsonString(cfg.constStrA)).append(", ")
    sb.append("\"constStrB\": ").append(encodeJsonString(cfg.constStrB)).append(", ")
    sb.append("\"constStrIn\": ").append(encodeJsonString(cfg.constStrIn)).append(", ")
    sb.append("\"constantMode\": ").append(encodeJsonString(cfg.constantMode.name)).append(", ")
    sb.append("\"constantNumber\": ").append(safeJsonNumber(cfg.constantNumber)).append(", ")
    sb.append("\"constantString\": ").append(encodeJsonString(cfg.constantString)).append(", ")
    sb.append("\"constantBool\": ").append(cfg.constantBool).append(", ")
    sb.append("\"constantVecX\": ").append(safeJsonNumber(cfg.constantVecX)).append(", ")
    sb.append("\"constantVecY\": ").append(safeJsonNumber(cfg.constantVecY)).append(", ")
    sb.append("\"constantHexColor\": ").append(encodeJsonString(normalizeHexColor(cfg.constantHexColor))).append(", ")
    sb.append("\"constantRgbR\": ").append(cfg.constantRgbR.coerceIn(0, 255)).append(", ")
    sb.append("\"constantRgbG\": ").append(cfg.constantRgbG.coerceIn(0, 255)).append(", ")
    sb.append("\"constantRgbB\": ").append(cfg.constantRgbB.coerceIn(0, 255)).append(", ")
    sb.append("\"memoryDefaultMode\": ").append(encodeJsonString(cfg.memoryDefaultMode.name)).append(", ")
    sb.append("\"memoryDefaultNumber\": ").append(safeJsonNumber(cfg.memoryDefaultNumber)).append(", ")
    sb.append("\"memoryDefaultString\": ").append(encodeJsonString(cfg.memoryDefaultString)).append(", ")
    sb.append("\"memoryDefaultBool\": ").append(cfg.memoryDefaultBool).append(", ")
    sb.append("\"memoryDefaultVecX\": ").append(safeJsonNumber(cfg.memoryDefaultVecX)).append(", ")
    sb.append("\"memoryDefaultVecY\": ").append(safeJsonNumber(cfg.memoryDefaultVecY)).append(", ")
    sb.append("\"memoryDefaultHexColor\": ").append(encodeJsonString(normalizeHexColor(cfg.memoryDefaultHexColor))).append(", ")
    sb.append("\"memoryDefaultRgbR\": ").append(cfg.memoryDefaultRgbR.coerceIn(0, 255)).append(", ")
    sb.append("\"memoryDefaultRgbG\": ").append(cfg.memoryDefaultRgbG.coerceIn(0, 255)).append(", ")
    sb.append("\"memoryDefaultRgbB\": ").append(cfg.memoryDefaultRgbB.coerceIn(0, 255)).append(", ")
    sb.append("\"memory8Address\": ").append(cfg.memory8Address.coerceIn(1, 8)).append(", ")
    sb.append("\"rgbSourceHex\": ").append(encodeJsonString(normalizeHexColor(cfg.rgbSourceHex, "#38BDF8"))).append(", ")
    sb.append("\"hexEncoderR\": ").append(cfg.hexEncoderR.coerceIn(0, 255)).append(", ")
    sb.append("\"hexEncoderG\": ").append(cfg.hexEncoderG.coerceIn(0, 255)).append(", ")
    sb.append("\"hexEncoderB\": ").append(cfg.hexEncoderB.coerceIn(0, 255)).append(", ")
    sb.append("\"hexParserAsNumeral\": ").append(cfg.hexParserAsNumeral).append(", ")
    sb.append("\"lampDefaultHex\": ").append(encodeJsonString(normalizeHexColor(cfg.lampDefaultHex))).append(", ")
    sb.append("\"uiPlacerToggleable\": ").append(cfg.uiPlacerToggleable).append(", ")
    sb.append("\"uiPlacerHoldable\": ").append(cfg.uiPlacerHoldable).append(", ")
    sb.append("\"uiPlacerSize\": ").append(safeJsonNumber(cfg.uiPlacerSize)).append(", ")
    sb.append("\"uiPlacerX\": ").append(safeJsonNumber(cfg.uiPlacerX.toDouble())).append(", ")
    sb.append("\"uiPlacerY\": ").append(safeJsonNumber(cfg.uiPlacerY.toDouble())).append(", ")
    sb.append("\"uiPlacerWidthDp\": ").append(safeJsonNumber(cfg.uiPlacerWidthDp.toDouble())).append(", ")
    sb.append("\"uiPlacerHeightDp\": ").append(safeJsonNumber(cfg.uiPlacerHeightDp.toDouble())).append(", ")
    sb.append("\"uiPlacerLabel\": ").append(encodeJsonString(cfg.uiPlacerLabel)).append(", ")
    sb.append("\"screenUiDefaultHex\": ").append(encodeJsonString(normalizeHexColor(cfg.screenUiDefaultHex, "#38BDF8")))
    sb.append("}")
  }

  private fun parseConfig(map: Map<*, *>?): ComponentConfig {
    if (map == null) return ComponentConfig()
    val modeName = map["constantMode"] as? String
    val mode = ConstantMode.entries.find { it.name == modeName } ?: ConstantMode.UNDEFINED
    val memModeName = map["memoryDefaultMode"] as? String
    val memMode = ConstantMode.entries.find { it.name == memModeName } ?: ConstantMode.UNDEFINED
    val rawRes = (map["screen8x8Resolution"] as? Number)?.toInt() ?: 8
    val validRes = if (rawRes in setOf(8, 16, 32, 64)) rawRes else 8
    return ComponentConfig(
      counterStep = (map["counterStep"] as? Number)?.toDouble() ?: 1.0,
      counterDefault = (map["counterDefault"] as? Number)?.toDouble() ?: 0.0,
      buttonToggleable = map["buttonToggleable"] as? Boolean ?: false,
      dualButtonAToggleable = map["dualButtonAToggleable"] as? Boolean ?: false,
      dualButtonBToggleable = map["dualButtonBToggleable"] as? Boolean ?: false,
      customDisplayText = map["customDisplayText"] as? String ?: "",
      screen8x8ColorArgb = (map["screen8x8ColorArgb"] as? Number)?.toLong() ?: 0xFFFFFFFFL,
      screen8x8KeepTrail = map["screen8x8KeepTrail"] as? Boolean ?: true,
      screen8x8Resolution = validRes,
      screen8x8UseVector2Input = map["screen8x8UseVector2Input"] as? Boolean ?: false,
      roundDecimals = ((map["roundDecimals"] as? Number)?.toInt() ?: 0).coerceIn(0, 3),
      constA = (map["constA"] as? Number)?.toDouble() ?: 0.0,
      constB = (map["constB"] as? Number)?.toDouble() ?: 0.0,
      constIn = (map["constIn"] as? Number)?.toDouble() ?: 0.0,
      constVecBX = (map["constVecBX"] as? Number)?.toDouble() ?: 0.0,
      constVecBY = (map["constVecBY"] as? Number)?.toDouble() ?: 0.0,
      constStrA = map["constStrA"] as? String ?: "",
      constStrB = map["constStrB"] as? String ?: "",
      constStrIn = map["constStrIn"] as? String ?: "",
      constantMode = mode,
      constantNumber = (map["constantNumber"] as? Number)?.toDouble() ?: 0.0,
      constantString = map["constantString"] as? String ?: "",
      constantBool = map["constantBool"] as? Boolean ?: false,
      constantVecX = (map["constantVecX"] as? Number)?.toDouble() ?: 0.0,
      constantVecY = (map["constantVecY"] as? Number)?.toDouble() ?: 0.0,
      constantHexColor = normalizeHexColor(map["constantHexColor"] as? String ?: "#FF9100"),
      constantRgbR = ((map["constantRgbR"] as? Number)?.toInt() ?: 56).coerceIn(0, 255),
      constantRgbG = ((map["constantRgbG"] as? Number)?.toInt() ?: 189).coerceIn(0, 255),
      constantRgbB = ((map["constantRgbB"] as? Number)?.toInt() ?: 248).coerceIn(0, 255),
      memoryDefaultMode = memMode,
      memoryDefaultNumber = (map["memoryDefaultNumber"] as? Number)?.toDouble() ?: 0.0,
      memoryDefaultString = map["memoryDefaultString"] as? String ?: "",
      memoryDefaultBool = map["memoryDefaultBool"] as? Boolean ?: false,
      memoryDefaultVecX = (map["memoryDefaultVecX"] as? Number)?.toDouble() ?: 0.0,
      memoryDefaultVecY = (map["memoryDefaultVecY"] as? Number)?.toDouble() ?: 0.0,
      memoryDefaultHexColor = normalizeHexColor(map["memoryDefaultHexColor"] as? String ?: "#FF9100"),
      memoryDefaultRgbR = ((map["memoryDefaultRgbR"] as? Number)?.toInt() ?: 56).coerceIn(0, 255),
      memoryDefaultRgbG = ((map["memoryDefaultRgbG"] as? Number)?.toInt() ?: 189).coerceIn(0, 255),
      memoryDefaultRgbB = ((map["memoryDefaultRgbB"] as? Number)?.toInt() ?: 248).coerceIn(0, 255),
      memory8Address = ((map["memory8Address"] as? Number)?.toInt() ?: 1).coerceIn(1, 8),
      rgbSourceHex = normalizeHexColor(map["rgbSourceHex"] as? String ?: "#38BDF8", "#38BDF8"),
      hexEncoderR = ((map["hexEncoderR"] as? Number)?.toInt() ?: 255).coerceIn(0, 255),
      hexEncoderG = ((map["hexEncoderG"] as? Number)?.toInt() ?: 145).coerceIn(0, 255),
      hexEncoderB = ((map["hexEncoderB"] as? Number)?.toInt() ?: 0).coerceIn(0, 255),
      hexParserAsNumeral = (map["hexParserAsNumeral"] as? Boolean) ?: false,
      lampDefaultHex = normalizeHexColor(map["lampDefaultHex"] as? String ?: "#FF9100"),
      uiPlacerToggleable = map["uiPlacerToggleable"] as? Boolean ?: false,
      uiPlacerHoldable =
        (map["uiPlacerHoldable"] as? Boolean)
          ?: !(map["uiPlacerToggleable"] as? Boolean ?: false),
      uiPlacerSize = ((map["uiPlacerSize"] as? Number)?.toDouble() ?: 64.0).coerceIn(36.0, 220.0),
      uiPlacerX = ((map["uiPlacerX"] as? Number)?.toFloat() ?: 0.80f).coerceIn(0.05f, 0.95f),
      uiPlacerY = ((map["uiPlacerY"] as? Number)?.toFloat() ?: 0.65f).coerceIn(0.08f, 0.92f),
      uiPlacerWidthDp = ((map["uiPlacerWidthDp"] as? Number)?.toFloat() ?: 76f).coerceIn(48f, 240f),
      uiPlacerHeightDp = ((map["uiPlacerHeightDp"] as? Number)?.toFloat() ?: 56f).coerceIn(48f, 200f),
      uiPlacerLabel = map["uiPlacerLabel"] as? String ?: "ACT",
      screenUiDefaultHex = normalizeHexColor(map["screenUiDefaultHex"] as? String ?: "#38BDF8", "#38BDF8"),
    )
  }

  private fun appendRuntimeState(sb: StringBuilder, comp: CircuitComponent) {
    val rt = comp.runtime
    sb.append("{")
    sb.append("\"counterValue\": ").append(safeJsonNumber(rt.counterValue)).append(", ")
    sb.append("\"buttonActive\": ").append(comp.config.buttonToggleable && rt.buttonActive).append(", ")
    sb.append("\"dualActiveA\": ").append(comp.config.dualButtonAToggleable && rt.dualActiveA).append(", ")
    sb.append("\"dualActiveB\": ").append(comp.config.dualButtonBToggleable && rt.dualActiveB).append(", ")
    sb.append("\"litPixels\": [")
    val pixelsList = rt.litPixels.toList()
    pixelsList.forEachIndexed { idx, (px, py) ->
      sb.append("[").append(px).append(",").append(py).append("]")
      if (idx < pixelsList.lastIndex) sb.append(",")
    }
    sb.append("], ")
    sb.append("\"savedMemoryValue\": ")
    appendSignalValue(sb, rt.savedMemoryValue)
    sb.append(", \"releasedMemoryValue\": ")
    appendSignalValue(sb, rt.releasedMemoryValue)
    sb.append(", \"memory8Slots\": {")
    val mem8Entries = rt.memory8Slots.entries.sortedBy { it.key }
    mem8Entries.forEachIndexed { idx, (slot, sig) ->
      sb.append(encodeJsonString(slot.toString())).append(":")
      appendSignalValue(sb, sig)
      if (idx < mem8Entries.lastIndex) sb.append(",")
    }
    sb.append("}")
    sb.append(", \"touchX\": ").append(safeJsonNumber(rt.touchX))
    sb.append(", \"touchY\": ").append(safeJsonNumber(rt.touchY))
    sb.append(", \"uiButtonActive\": ").append(comp.config.uiPlacerToggleable && rt.uiButtonActive)
    sb.append("}")
  }

  private fun parseRuntimeState(
    map: Map<*, *>?,
    type: ComponentType,
    config: ComponentConfig,
  ): ComponentRuntime {
    if (map == null) {
      return if (type == ComponentType.COUNTER) {
        ComponentRuntime(counterValue = config.counterDefault)
      } else {
        ComponentRuntime()
      }
    }
    val counterVal = (map["counterValue"] as? Number)?.toDouble() ?: config.counterDefault
    val buttonActive = config.buttonToggleable && (map["buttonActive"] as? Boolean ?: false)
    val dualActiveA = config.dualButtonAToggleable && (map["dualActiveA"] as? Boolean ?: false)
    val dualActiveB = config.dualButtonBToggleable && (map["dualActiveB"] as? Boolean ?: false)
    val rawPixels = map["litPixels"] as? List<*> ?: emptyList<Any>()
    val litPixels =
      rawPixels.mapNotNull { entry ->
        val pair = entry as? List<*> ?: return@mapNotNull null
        if (pair.size < 2) return@mapNotNull null
        val x = (pair[0] as? Number)?.toInt() ?: return@mapNotNull null
        val y = (pair[1] as? Number)?.toInt() ?: return@mapNotNull null
        x to y
      }.toSet()
    val savedMem = parseSignalValue(map["savedMemoryValue"] as? Map<*, *>)
    val releasedMem = parseSignalValue(map["releasedMemoryValue"] as? Map<*, *>)
    val rawMem8 = map["memory8Slots"] as? Map<*, *>
    val mem8Slots =
      buildMap<Int, SignalValue> {
        rawMem8?.forEach { (k, v) ->
          val slot = (k as? String)?.toIntOrNull()
          val sig = parseSignalValue(v as? Map<*, *>)
          if (slot != null && slot in 1..8 && sig != SignalValue.Unconnected) {
            put(slot, sig)
          }
        }
      }
    val touchX = (map["touchX"] as? Number)?.toDouble() ?: 0.0
    val touchY = (map["touchY"] as? Number)?.toDouble() ?: 0.0
    val uiButtonActive = config.uiPlacerToggleable && (map["uiButtonActive"] as? Boolean ?: false)
    return ComponentRuntime(
      counterValue = counterVal,
      buttonActive = buttonActive,
      dualActiveA = dualActiveA,
      dualActiveB = dualActiveB,
      litPixels = litPixels,
      savedMemoryValue = savedMem,
      releasedMemoryValue = releasedMem,
      memory8Slots = mem8Slots,
      touchX = touchX,
      touchY = touchY,
      uiButtonActive = uiButtonActive,
      outputs =
        when {
          type == ComponentType.MEMORY_1BIT && releasedMem != SignalValue.Unconnected ->
            mapOf("out" to releasedMem)
          type == ComponentType.MEMORY_8BIT -> {
            val out8 = mem8Slots[config.memory8Address.coerceIn(1, 8)] ?: SignalValue.Unconnected
            if (out8 != SignalValue.Unconnected) mapOf("out" to out8) else emptyMap()
          }
          type == ComponentType.RGB_SOURCE -> {
            val (r, g, b) = parseHexToRgb(config.rgbSourceHex) ?: Triple(56, 189, 248)
            mapOf("out" to SignalValue.RgbVal(r, g, b))
          }
          type == ComponentType.HEX_ENCODER ->
            mapOf("out" to SignalValue.HexColorVal(rgbToHex(config.hexEncoderR, config.hexEncoderG, config.hexEncoderB)))
          type == ComponentType.COLOR_MIXER ->
            mapOf("hex" to SignalValue.HexColorVal("#9C9C9C"), "color" to SignalValue.RgbVal(156, 156, 156))
          type == ComponentType.HEX_PARSER ->
            if (config.hexParserAsNumeral) {
              mapOf("r" to SignalValue.NumberVal(0.0), "g" to SignalValue.NumberVal(0.0), "b" to SignalValue.NumberVal(0.0))
            } else {
              mapOf("r" to SignalValue.StringVal("00"), "g" to SignalValue.StringVal("00"), "b" to SignalValue.StringVal("00"))
            }
          type == ComponentType.TOUCHSCREEN || type == ComponentType.TOUCHSCREEN_COMPONENT ->
            mapOf("out" to SignalValue.Vector2Val(touchX, touchY))
          type == ComponentType.UI_PLACER ->
            mapOf("out" to SignalValue.BoolVal(uiButtonActive))
          else -> emptyMap()
        },
    )
  }

  private fun appendSignalValue(sb: StringBuilder, signal: SignalValue) {
    when (signal) {
      is SignalValue.BoolVal -> sb.append("{\"kind\":\"BOOL\",\"v\":").append(signal.value).append("}")
      is SignalValue.NumberVal -> sb.append("{\"kind\":\"NUMBER\",\"v\":").append(safeJsonNumber(signal.value)).append("}")
      is SignalValue.StringVal -> sb.append("{\"kind\":\"STRING\",\"v\":").append(encodeJsonString(signal.value)).append("}")
      is SignalValue.Vector2Val ->
        sb.append("{\"kind\":\"VECTOR2\",\"x\":")
          .append(safeJsonNumber(signal.x))
          .append(",\"y\":")
          .append(safeJsonNumber(signal.y))
          .append("}")
      is SignalValue.RgbVal ->
        sb.append("{\"kind\":\"RGB\",\"r\":")
          .append(signal.r.coerceIn(0, 255))
          .append(",\"g\":")
          .append(signal.g.coerceIn(0, 255))
          .append(",\"b\":")
          .append(signal.b.coerceIn(0, 255))
          .append("}")
      is SignalValue.HexColorVal ->
        sb.append("{\"kind\":\"HEX_COLOR\",\"hex\":")
          .append(encodeJsonString(normalizeHexColor(signal.hex)))
          .append("}")
      SignalValue.Unconnected -> sb.append("{\"kind\":\"UNCONNECTED\"}")
    }
  }

  private fun parseSignalValue(map: Map<*, *>?): SignalValue {
    if (map == null) return SignalValue.Unconnected
    return when (map["kind"] as? String) {
      "BOOL" -> SignalValue.BoolVal(map["v"] as? Boolean ?: false)
      "NUMBER" -> SignalValue.NumberVal((map["v"] as? Number)?.toDouble() ?: 0.0)
      "STRING" -> SignalValue.StringVal(map["v"] as? String ?: "")
      "VECTOR2" ->
        SignalValue.Vector2Val(
          x = (map["x"] as? Number)?.toDouble() ?: 0.0,
          y = (map["y"] as? Number)?.toDouble() ?: 0.0,
        )
      "RGB" ->
        SignalValue.RgbVal(
          r = ((map["r"] as? Number)?.toInt() ?: 0).coerceIn(0, 255),
          g = ((map["g"] as? Number)?.toInt() ?: 0).coerceIn(0, 255),
          b = ((map["b"] as? Number)?.toInt() ?: 0).coerceIn(0, 255),
        )
      "HEX_COLOR" ->
        SignalValue.HexColorVal(normalizeHexColor(map["hex"] as? String ?: "#FF9100"))
      else -> SignalValue.Unconnected
    }
  }
}
