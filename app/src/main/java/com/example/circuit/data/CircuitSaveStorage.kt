package com.example.circuit.data

import com.example.circuit.model.CircuitComponent
import com.example.circuit.model.ComponentConfig
import com.example.circuit.model.ComponentRuntime
import com.example.circuit.model.ComponentType
import com.example.circuit.model.ConstantMode
import com.example.circuit.model.SignalValue
import com.example.circuit.model.VehicleConnection
import com.example.circuit.model.VehicleConnectionDirection
import com.example.circuit.model.VehiclePart
import com.example.circuit.model.VehiclePartType
import com.example.circuit.model.Wire
import com.example.circuit.model.normalizeHexColor
import com.example.circuit.model.parseHexToRgb
import com.example.circuit.model.rgbToHex
import java.io.File

data class SaveSlotInfo(
  val slotIndex: Int,
  val isEmpty: Boolean,
  val slotName: String,
  val savedAtMs: Long = 0L,
  val componentCount: Int = 0,
  val wireCount: Int = 0,
  val appVersion: String = "",
)

data class SavedCircuitSnapshot(
  val appVersion: String = "2.2",
  val savedAtMs: Long = 0L,
  val cameraOffsetX: Float = 0f,
  val cameraOffsetY: Float = 0f,
  val zoom: Float = 1f,
  val components: List<CircuitComponent>,
  val wires: List<Wire>,
  val vehicleParts: List<VehiclePart> = emptyList(),
  val vehicleConnections: List<VehicleConnection> = emptyList(),
  val vehicleCameraOffsetX: Float = 0f,
  val vehicleCameraOffsetY: Float = 0f,
  val vehicleZoom: Float = 1f,
)

object CircuitSaveCodec {
  const val CURRENT_SCHEMA_VERSION = 1
  const val CURRENT_APP_VERSION = "2.2"

  fun encode(snapshot: SavedCircuitSnapshot, slotName: String = "Circuit"): String {
    val sb = StringBuilder(2048)
    sb.append("{\n")
    sb.append("  \"schemaVersion\": ").append(CURRENT_SCHEMA_VERSION).append(",\n")
    sb.append("  \"appVersion\": ").append(jsonString(snapshot.appVersion.ifBlank { CURRENT_APP_VERSION })).append(",\n")
    sb.append("  \"slotName\": ").append(jsonString(slotName)).append(",\n")
    sb.append("  \"savedAtMs\": ").append(snapshot.savedAtMs).append(",\n")
    sb.append("  \"cameraOffsetX\": ").append(safeNumber(snapshot.cameraOffsetX.toDouble())).append(",\n")
    sb.append("  \"cameraOffsetY\": ").append(safeNumber(snapshot.cameraOffsetY.toDouble())).append(",\n")
    sb.append("  \"zoom\": ").append(safeNumber(snapshot.zoom.toDouble())).append(",\n")

    sb.append("  \"components\": [\n")
    snapshot.components.forEachIndexed { idx, comp ->
      sb.append("    {\n")
      sb.append("      \"id\": ").append(jsonString(comp.id)).append(",\n")
      sb.append("      \"type\": ").append(jsonString(comp.type.name)).append(",\n")
      sb.append("      \"gridX\": ").append(comp.gridX).append(",\n")
      sb.append("      \"gridY\": ").append(comp.gridY).append(",\n")
      sb.append("      \"rotationSteps\": ").append(comp.rotationSteps).append(",\n")
      sb.append("      \"connectionTag\": ").append(jsonString(comp.connectionTag)).append(",\n")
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
      sb.append("\"id\": ").append(jsonString(wire.id)).append(", ")
      sb.append("\"fromComponentId\": ").append(jsonString(wire.fromComponentId)).append(", ")
      sb.append("\"fromPortId\": ").append(jsonString(wire.fromPortId)).append(", ")
      sb.append("\"toComponentId\": ").append(jsonString(wire.toComponentId)).append(", ")
      sb.append("\"toPortId\": ").append(jsonString(wire.toPortId))
      sb.append("}")
      if (idx < snapshot.wires.lastIndex) sb.append(",")
      sb.append("\n")
    }
    sb.append("  ],\n")

    sb.append("  \"vehicleParts\": [\n")
    snapshot.vehicleParts.forEachIndexed { idx, part ->
      sb.append("    {")
      sb.append("\"id\": ").append(jsonString(part.id)).append(", ")
      sb.append("\"type\": ").append(jsonString(part.type.name)).append(", ")
      sb.append("\"gridX\": ").append(safeNumber(part.gridX.toDouble())).append(", ")
      sb.append("\"gridY\": ").append(safeNumber(part.gridY.toDouble())).append(", ")
      sb.append("\"width\": ").append(safeNumber(part.width.toDouble())).append(", ")
      sb.append("\"height\": ").append(safeNumber(part.height.toDouble())).append(", ")
      sb.append("\"rotationSteps\": ").append(part.rotationSteps).append(", ")
      sb.append("\"wheelSpeed\": ").append(safeNumber(part.wheelSpeed)).append(", ")
      sb.append("\"wheelTorque\": ").append(safeNumber(part.wheelTorque)).append(", ")
      sb.append("\"wedged\": ").append(part.wedged).append(", ")
      sb.append("\"tag\": ").append(jsonString(part.tag))
      sb.append("}")
      if (idx < snapshot.vehicleParts.lastIndex) sb.append(",")
      sb.append("\n")
    }
    sb.append("  ],\n")
    sb.append("  \"vehicleCameraOffsetX\": ").append(safeNumber(snapshot.vehicleCameraOffsetX.toDouble())).append(",\n")
    sb.append("  \"vehicleCameraOffsetY\": ").append(safeNumber(snapshot.vehicleCameraOffsetY.toDouble())).append(",\n")
    sb.append("  \"vehicleZoom\": ").append(safeNumber(snapshot.vehicleZoom.toDouble())).append(",\n")

    sb.append("  \"vehicleConnections\": [\n")
    snapshot.vehicleConnections.forEachIndexed { idx, conn ->
      sb.append("    {")
      sb.append("\"id\": ").append(jsonString(conn.id)).append(", ")
      sb.append("\"direction\": ").append(jsonString(conn.direction.name)).append(", ")
      sb.append("\"fromComponentId\": ").append(jsonString(conn.fromComponentId)).append(", ")
      sb.append("\"fromPortId\": ").append(jsonString(conn.fromPortId)).append(", ")
      sb.append("\"toVehiclePartId\": ").append(jsonString(conn.toVehiclePartId)).append(", ")
      sb.append("\"toInputId\": ").append(jsonString(conn.toInputId)).append(", ")
      sb.append("\"fromVehiclePartId\": ").append(jsonString(conn.fromVehiclePartId)).append(", ")
      sb.append("\"fromTelemetryId\": ").append(jsonString(conn.fromTelemetryId)).append(", ")
      sb.append("\"toComponentId\": ").append(jsonString(conn.toComponentId)).append(", ")
      sb.append("\"toPortId\": ").append(jsonString(conn.toPortId))
      sb.append("}")
      if (idx < snapshot.vehicleConnections.lastIndex) sb.append(",")
      sb.append("\n")
    }
    sb.append("  ]\n")
    sb.append("}\n")
    return sb.toString()
  }

  fun decode(rawJson: String): Result<SavedCircuitSnapshot> =
    runCatching {
      val root = JsonReader(rawJson).parseValue() as? Map<*, *>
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
          val w = if (type.uniformScale) rawW else rawW
          val h = if (type.uniformScale) w else rawH
          val rot = ((map["rotationSteps"] as? Number)?.toInt() ?: 0) % 4
          val spd = (map["wheelSpeed"] as? Number)?.toDouble() ?: 10.0
          val trq = (map["wheelTorque"] as? Number)?.toDouble() ?: 20.0
          val wedged = (map["wedged"] as? Boolean) ?: false
          val tag = (map["tag"] as? String).orEmpty()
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
            tag = tag,
          )
        }
      val partIds = vehicleParts.map { it.id }.toSet()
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
        vehicleCameraOffsetX = vehicleCamX,
        vehicleCameraOffsetY = vehicleCamY,
        vehicleZoom = vehicleZoom,
      )
    }

  private fun appendConfig(sb: StringBuilder, cfg: ComponentConfig) {
    sb.append("{")
    sb.append("\"counterStep\": ").append(safeNumber(cfg.counterStep)).append(", ")
    sb.append("\"counterDefault\": ").append(safeNumber(cfg.counterDefault)).append(", ")
    sb.append("\"buttonToggleable\": ").append(cfg.buttonToggleable).append(", ")
    sb.append("\"dualButtonAToggleable\": ").append(cfg.dualButtonAToggleable).append(", ")
    sb.append("\"dualButtonBToggleable\": ").append(cfg.dualButtonBToggleable).append(", ")
    sb.append("\"customDisplayText\": ").append(jsonString(cfg.customDisplayText)).append(", ")
    sb.append("\"screen8x8ColorArgb\": ").append(cfg.screen8x8ColorArgb).append(", ")
    sb.append("\"screen8x8KeepTrail\": ").append(cfg.screen8x8KeepTrail).append(", ")
    sb.append("\"screen8x8Resolution\": ").append(cfg.screen8x8Resolution).append(", ")
    sb.append("\"screen8x8UseVector2Input\": ").append(cfg.screen8x8UseVector2Input).append(", ")
    sb.append("\"roundDecimals\": ").append(cfg.roundDecimals).append(", ")
    sb.append("\"constA\": ").append(safeNumber(cfg.constA)).append(", ")
    sb.append("\"constB\": ").append(safeNumber(cfg.constB)).append(", ")
    sb.append("\"constIn\": ").append(safeNumber(cfg.constIn)).append(", ")
    sb.append("\"constVecBX\": ").append(safeNumber(cfg.constVecBX)).append(", ")
    sb.append("\"constVecBY\": ").append(safeNumber(cfg.constVecBY)).append(", ")
    sb.append("\"constStrA\": ").append(jsonString(cfg.constStrA)).append(", ")
    sb.append("\"constStrB\": ").append(jsonString(cfg.constStrB)).append(", ")
    sb.append("\"constStrIn\": ").append(jsonString(cfg.constStrIn)).append(", ")
    sb.append("\"constantMode\": ").append(jsonString(cfg.constantMode.name)).append(", ")
    sb.append("\"constantNumber\": ").append(safeNumber(cfg.constantNumber)).append(", ")
    sb.append("\"constantString\": ").append(jsonString(cfg.constantString)).append(", ")
    sb.append("\"constantBool\": ").append(cfg.constantBool).append(", ")
    sb.append("\"constantVecX\": ").append(safeNumber(cfg.constantVecX)).append(", ")
    sb.append("\"constantVecY\": ").append(safeNumber(cfg.constantVecY)).append(", ")
    sb.append("\"constantHexColor\": ").append(jsonString(normalizeHexColor(cfg.constantHexColor))).append(", ")
    sb.append("\"constantRgbR\": ").append(cfg.constantRgbR.coerceIn(0, 255)).append(", ")
    sb.append("\"constantRgbG\": ").append(cfg.constantRgbG.coerceIn(0, 255)).append(", ")
    sb.append("\"constantRgbB\": ").append(cfg.constantRgbB.coerceIn(0, 255)).append(", ")
    sb.append("\"memoryDefaultMode\": ").append(jsonString(cfg.memoryDefaultMode.name)).append(", ")
    sb.append("\"memoryDefaultNumber\": ").append(safeNumber(cfg.memoryDefaultNumber)).append(", ")
    sb.append("\"memoryDefaultString\": ").append(jsonString(cfg.memoryDefaultString)).append(", ")
    sb.append("\"memoryDefaultBool\": ").append(cfg.memoryDefaultBool).append(", ")
    sb.append("\"memoryDefaultVecX\": ").append(safeNumber(cfg.memoryDefaultVecX)).append(", ")
    sb.append("\"memoryDefaultVecY\": ").append(safeNumber(cfg.memoryDefaultVecY)).append(", ")
    sb.append("\"memoryDefaultHexColor\": ").append(jsonString(normalizeHexColor(cfg.memoryDefaultHexColor))).append(", ")
    sb.append("\"memoryDefaultRgbR\": ").append(cfg.memoryDefaultRgbR.coerceIn(0, 255)).append(", ")
    sb.append("\"memoryDefaultRgbG\": ").append(cfg.memoryDefaultRgbG.coerceIn(0, 255)).append(", ")
    sb.append("\"memoryDefaultRgbB\": ").append(cfg.memoryDefaultRgbB.coerceIn(0, 255)).append(", ")
    sb.append("\"memory8Address\": ").append(cfg.memory8Address.coerceIn(1, 8)).append(", ")
    sb.append("\"rgbSourceHex\": ").append(jsonString(normalizeHexColor(cfg.rgbSourceHex, "#38BDF8"))).append(", ")
    sb.append("\"hexEncoderR\": ").append(cfg.hexEncoderR.coerceIn(0, 255)).append(", ")
    sb.append("\"hexEncoderG\": ").append(cfg.hexEncoderG.coerceIn(0, 255)).append(", ")
    sb.append("\"hexEncoderB\": ").append(cfg.hexEncoderB.coerceIn(0, 255)).append(", ")
    sb.append("\"lampDefaultHex\": ").append(jsonString(normalizeHexColor(cfg.lampDefaultHex))).append(", ")
    sb.append("\"uiPlacerToggleable\": ").append(cfg.uiPlacerToggleable).append(", ")
    sb.append("\"uiPlacerSize\": ").append(safeNumber(cfg.uiPlacerSize)).append(", ")
    sb.append("\"uiPlacerX\": ").append(safeNumber(cfg.uiPlacerX.toDouble())).append(", ")
    sb.append("\"uiPlacerY\": ").append(safeNumber(cfg.uiPlacerY.toDouble())).append(", ")
    sb.append("\"uiPlacerWidthDp\": ").append(safeNumber(cfg.uiPlacerWidthDp.toDouble())).append(", ")
    sb.append("\"uiPlacerHeightDp\": ").append(safeNumber(cfg.uiPlacerHeightDp.toDouble())).append(", ")
    sb.append("\"uiPlacerLabel\": ").append(jsonString(cfg.uiPlacerLabel))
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
      lampDefaultHex = normalizeHexColor(map["lampDefaultHex"] as? String ?: "#FF9100"),
      uiPlacerToggleable = map["uiPlacerToggleable"] as? Boolean ?: false,
      uiPlacerSize = ((map["uiPlacerSize"] as? Number)?.toDouble() ?: 64.0).coerceIn(36.0, 220.0),
      uiPlacerX = ((map["uiPlacerX"] as? Number)?.toFloat() ?: 0.80f).coerceIn(0.05f, 0.95f),
      uiPlacerY = ((map["uiPlacerY"] as? Number)?.toFloat() ?: 0.65f).coerceIn(0.08f, 0.92f),
      uiPlacerWidthDp = ((map["uiPlacerWidthDp"] as? Number)?.toFloat() ?: 76f).coerceIn(48f, 240f),
      uiPlacerHeightDp = ((map["uiPlacerHeightDp"] as? Number)?.toFloat() ?: 56f).coerceIn(48f, 200f),
      uiPlacerLabel = map["uiPlacerLabel"] as? String ?: "ACT",
    )
  }

  private fun appendRuntimeState(sb: StringBuilder, comp: CircuitComponent) {
    val rt = comp.runtime
    sb.append("{")
    sb.append("\"counterValue\": ").append(safeNumber(rt.counterValue)).append(", ")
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
      sb.append(jsonString(slot.toString())).append(":")
      appendSignalValue(sb, sig)
      if (idx < mem8Entries.lastIndex) sb.append(",")
    }
    sb.append("}")
    sb.append(", \"touchX\": ").append(safeNumber(rt.touchX))
    sb.append(", \"touchY\": ").append(safeNumber(rt.touchY))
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
      is SignalValue.NumberVal -> sb.append("{\"kind\":\"NUMBER\",\"v\":").append(safeNumber(signal.value)).append("}")
      is SignalValue.StringVal -> sb.append("{\"kind\":\"STRING\",\"v\":").append(jsonString(signal.value)).append("}")
      is SignalValue.Vector2Val ->
        sb.append("{\"kind\":\"VECTOR2\",\"x\":")
          .append(safeNumber(signal.x))
          .append(",\"y\":")
          .append(safeNumber(signal.y))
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
          .append(jsonString(normalizeHexColor(signal.hex)))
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

  private fun safeNumber(v: Double): Double = if (v.isNaN() || v.isInfinite()) 0.0 else v

  private fun jsonString(value: String): String {
    val sb = StringBuilder(value.length + 4)
    sb.append('"')
    for (ch in value) {
      when (ch) {
        '"' -> sb.append("\\\"")
        '\\' -> sb.append("\\\\")
        '\b' -> sb.append("\\b")
        '\u000C' -> sb.append("\\f")
        '\n' -> sb.append("\\n")
        '\r' -> sb.append("\\r")
        '\t' -> sb.append("\\t")
        else -> {
          if (ch.code < 0x20) {
            sb.append(String.format("\\u%04x", ch.code))
          } else {
            sb.append(ch)
          }
        }
      }
    }
    sb.append('"')
    return sb.toString()
  }
}

class CircuitSaveStorage(private val savesDir: File) {

  companion object {
    const val MAX_SLOTS = 3
  }

  private fun slotFile(slotIndex: Int): File {
    require(slotIndex in 1..MAX_SLOTS) { "Slot index must be 1..$MAX_SLOTS" }
    if (!savesDir.exists()) savesDir.mkdirs()
    return File(savesDir, "slot_$slotIndex.circuitry.json")
  }

  fun listSlots(): List<SaveSlotInfo> {
    return (1..MAX_SLOTS).map { slot ->
      val file = slotFile(slot)
      if (!file.exists()) {
        SaveSlotInfo(
          slotIndex = slot,
          isEmpty = true,
          slotName = "Slot $slot",
        )
      } else {
        val decoded = runCatching { CircuitSaveCodec.decode(file.readText()) }.getOrNull()?.getOrNull()
        if (decoded == null) {
          SaveSlotInfo(slotIndex = slot, isEmpty = true, slotName = "Slot $slot")
        } else {
          SaveSlotInfo(
            slotIndex = slot,
            isEmpty = false,
            slotName = "Slot $slot",
            savedAtMs = decoded.savedAtMs,
            componentCount = decoded.components.size,
            wireCount = decoded.wires.size,
            appVersion = decoded.appVersion,
          )
        }
      }
    }
  }

  fun saveToSlot(slotIndex: Int, snapshot: SavedCircuitSnapshot): Result<SaveSlotInfo> =
    runCatching {
      val stamped = snapshot.copy(
        appVersion = CircuitSaveCodec.CURRENT_APP_VERSION,
        savedAtMs = System.currentTimeMillis(),
      )
      val json = CircuitSaveCodec.encode(stamped, slotName = "Slot $slotIndex")
      slotFile(slotIndex).writeText(json)
      SaveSlotInfo(
        slotIndex = slotIndex,
        isEmpty = false,
        slotName = "Slot $slotIndex",
        savedAtMs = stamped.savedAtMs,
        componentCount = stamped.components.size,
        wireCount = stamped.wires.size,
        appVersion = stamped.appVersion,
      )
    }

  fun loadFromSlot(slotIndex: Int): Result<SavedCircuitSnapshot> =
    runCatching {
      val file = slotFile(slotIndex)
      if (!file.exists()) error("Slot $slotIndex is empty")
      CircuitSaveCodec.decode(file.readText()).getOrThrow()
    }

  fun deleteSlot(slotIndex: Int): Result<Unit> =
    runCatching {
      val file = slotFile(slotIndex)
      if (file.exists()) file.delete()
    }

  fun encodeSlotForDownload(slotIndex: Int): Result<String> =
    runCatching {
      val file = slotFile(slotIndex)
      if (!file.exists()) error("Slot $slotIndex is empty")
      file.readText()
    }

  private fun autoSaveFile(): File {
    if (!savesDir.exists()) savesDir.mkdirs()
    return File(savesDir, "autosave.json")
  }

  fun saveAutoSave(snapshot: SavedCircuitSnapshot): Result<Unit> =
    runCatching {
      val stamped =
        snapshot.copy(
          appVersion = CircuitSaveCodec.CURRENT_APP_VERSION,
          savedAtMs = System.currentTimeMillis(),
        )
      val json = CircuitSaveCodec.encode(stamped, slotName = "AutoSave")
      autoSaveFile().writeText(json)
    }

  fun loadAutoSave(): Result<SavedCircuitSnapshot>? {
    val file = autoSaveFile()
    if (!file.exists()) return null
    return runCatching { CircuitSaveCodec.decode(file.readText()).getOrThrow() }
  }
}

private class JsonReader(private val input: String) {
  private var pos = 0

  fun parseValue(): Any? {
    skipWhitespace()
    if (pos >= input.length) error("Unexpected end of JSON")
    return when (val ch = input[pos]) {
      '{' -> parseObject()
      '[' -> parseArray()
      '"' -> parseString()
      't', 'f' -> parseBoolean()
      'n' -> parseNull()
      '-', in '0'..'9' -> parseNumber()
      else -> error("Unexpected character '$ch' at $pos")
    }
  }

  private fun parseObject(): Map<String, Any?> {
    expect('{')
    val map = LinkedHashMap<String, Any?>()
    skipWhitespace()
    if (peek('}')) {
      pos++
      return map
    }
    while (true) {
      skipWhitespace()
      val key = parseString()
      skipWhitespace()
      expect(':')
      val value = parseValue()
      map[key] = value
      skipWhitespace()
      if (peek(',')) {
        pos++
      } else if (peek('}')) {
        pos++
        break
      } else {
        error("Expected ',' or '}' at $pos")
      }
    }
    return map
  }

  private fun parseArray(): List<Any?> {
    expect('[')
    val list = ArrayList<Any?>()
    skipWhitespace()
    if (peek(']')) {
      pos++
      return list
    }
    while (true) {
      val value = parseValue()
      list.add(value)
      skipWhitespace()
      if (peek(',')) {
        pos++
      } else if (peek(']')) {
        pos++
        break
      } else {
        error("Expected ',' or ']' at $pos")
      }
    }
    return list
  }

  private fun parseString(): String {
    expect('"')
    val sb = StringBuilder()
    while (pos < input.length) {
      val ch = input[pos++]
      if (ch == '"') return sb.toString()
      if (ch == '\\') {
        if (pos >= input.length) error("Unterminated escape")
        when (val esc = input[pos++]) {
          '"' -> sb.append('"')
          '\\' -> sb.append('\\')
          '/' -> sb.append('/')
          'b' -> sb.append('\b')
          'f' -> sb.append('\u000C')
          'n' -> sb.append('\n')
          'r' -> sb.append('\r')
          't' -> sb.append('\t')
          'u' -> {
            if (pos + 4 > input.length) error("Invalid unicode escape")
            val hex = input.substring(pos, pos + 4)
            pos += 4
            sb.append(hex.toInt(16).toChar())
          }
          else -> sb.append(esc)
        }
      } else {
        sb.append(ch)
      }
    }
    error("Unterminated JSON string")
  }

  private fun parseNumber(): Number {
    val start = pos
    if (peek('-')) pos++
    while (pos < input.length && input[pos].isDigit()) pos++
    var isDouble = false
    if (pos < input.length && input[pos] == '.') {
      isDouble = true
      pos++
      while (pos < input.length && input[pos].isDigit()) pos++
    }
    if (pos < input.length && (input[pos] == 'e' || input[pos] == 'E')) {
      isDouble = true
      pos++
      if (pos < input.length && (input[pos] == '+' || input[pos] == '-')) pos++
      while (pos < input.length && input[pos].isDigit()) pos++
    }
    val raw = input.substring(start, pos)
    return if (isDouble) {
      raw.toDouble()
    } else {
      val l = raw.toLongOrNull()
      if (l != null) l else raw.toDouble()
    }
  }

  private fun parseBoolean(): Boolean {
    return if (input.startsWith("true", pos)) {
      pos += 4
      true
    } else if (input.startsWith("false", pos)) {
      pos += 5
      false
    } else {
      error("Invalid boolean at $pos")
    }
  }

  private fun parseNull(): Any? {
    if (input.startsWith("null", pos)) {
      pos += 4
      return null
    }
    error("Invalid null at $pos")
  }

  private fun skipWhitespace() {
    while (pos < input.length && input[pos].isWhitespace()) pos++
  }

  private fun peek(c: Char): Boolean = pos < input.length && input[pos] == c

  private fun expect(c: Char) {
    if (pos >= input.length || input[pos] != c) {
      error("Expected '$c' at $pos")
    }
    pos++
  }
}
