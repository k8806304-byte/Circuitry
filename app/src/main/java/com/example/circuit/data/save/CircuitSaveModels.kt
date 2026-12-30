package com.example.circuit.data.save

import com.example.circuit.model.CircuitComponent
import com.example.circuit.model.KeybindPlacement
import com.example.circuit.model.PipeConnection
import com.example.circuit.model.PulleyConnection
import com.example.circuit.model.VehicleConnection
import com.example.circuit.model.VehicleControlMode
import com.example.circuit.model.VehiclePart
import com.example.circuit.model.VehicleWeld
import com.example.circuit.model.Wire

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
  val appVersion: String = "3.07",
  val savedAtMs: Long = 0L,
  val cameraOffsetX: Float = 0f,
  val cameraOffsetY: Float = 0f,
  val zoom: Float = 1f,
  val components: List<CircuitComponent>,
  val wires: List<Wire>,
  val vehicleParts: List<VehiclePart> = emptyList(),
  val vehicleConnections: List<VehicleConnection> = emptyList(),
  val vehicleWelds: List<VehicleWeld> = emptyList(),
  val vehiclePulleys: List<PulleyConnection> = emptyList(),
  val vehiclePipes: List<PipeConnection> = emptyList(),
  val controlMode: VehicleControlMode = VehicleControlMode.STANDARD,
  val vehicleCameraOffsetX: Float = 0f,
  val vehicleCameraOffsetY: Float = 0f,
  val vehicleZoom: Float = 1f,
  val keybindLayouts: Map<String, KeybindPlacement> = emptyMap(),
)
