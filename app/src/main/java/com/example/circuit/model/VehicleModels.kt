package com.example.circuit.model

import java.util.UUID
import kotlin.math.round

enum class VehicleCategory(val displayName: String) {
  STRUCTURE("Structure"),
  MOVEMENT("Movement"),
  SENSORS("Sensors"),
  CONTROL("Control"),
  ARMAMENT("Armament"),
}

enum class VehicleControlMode(
  val displayName: String,
  val subtitle: String,
  val keybindsEnabled: Boolean,
  val requiresRotationalForce: Boolean,
  val hideLogicsUi: Boolean,
) {
  STANDARD(
    displayName = "Standard Mode",
    subtitle = "Full Logics wiring and direct sensor control",
    keybindsEnabled = false,
    requiresRotationalForce = false,
    hideLogicsUi = false,
  ),
  EASY(
    displayName = "Easy Mode",
    subtitle = "Unlocks Keybinds HUD and hides UI category in Logics",
    keybindsEnabled = true,
    requiresRotationalForce = false,
    hideLogicsUi = true,
  ),
  PRE_HARDMODE(
    displayName = "Pre-Hardmode",
    subtitle = "Movement parts require Rotational force, keeps keybinds",
    keybindsEnabled = true,
    requiresRotationalForce = true,
    hideLogicsUi = false,
  ),
  HARDMODE(
    displayName = "Hardmode",
    subtitle = "Movement parts require Rotational force, no keybinds",
    keybindsEnabled = false,
    requiresRotationalForce = true,
    hideLogicsUi = false,
  ),
}

enum class RotationPortRole {
  NONE,
  OUTPUT,
  RELAY,
  INPUT,
}

enum class GasPortRole {
  NONE,
  SOURCE,
  STORAGE,
  VALVE,
  CONSUMER,
  SENSOR,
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
  val defaultDurability: Float = 100f,
  val hasWheelConfig: Boolean = false,
  val defaultRotationSteps: Int = 0,
  val rotationRole: RotationPortRole = RotationPortRole.NONE,
  val gasRole: GasPortRole = GasPortRole.NONE,
  val isKeybindable: Boolean = false,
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
    defaultDurability = 150f,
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
    defaultDurability = 110f,
  ),
  REVOLUTE_JOINT(
    displayName = "Revolute Joint",
    shortLabel = "REV",
    category = VehicleCategory.STRUCTURE,
    defaultWidth = 1f,
    defaultHeight = 1f,
    uniformScale = false,
    minSize = 0.5f,
    maxSize = 3f,
    baseDensity = 1.0f,
    buoyancyFactor = 1.0f,
    defaultDurability = 120f,
  ),
  PRISMATIC_JOINT(
    displayName = "Prismatic Joint",
    shortLabel = "PRS",
    category = VehicleCategory.STRUCTURE,
    defaultWidth = 1f,
    defaultHeight = 1f,
    uniformScale = false,
    minSize = 0.5f,
    maxSize = 4f,
    baseDensity = 1.05f,
    buoyancyFactor = 1.0f,
    defaultDurability = 125f,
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
    defaultDurability = 130f,
    hasWheelConfig = true,
    rotationRole = RotationPortRole.INPUT,
    isKeybindable = true,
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
  CASTER(
    displayName = "Caster",
    shortLabel = "CST",
    category = VehicleCategory.MOVEMENT,
    defaultWidth = 1f,
    defaultHeight = 1f,
    uniformScale = true,
    minSize = 0.5f,
    maxSize = 3f,
    baseDensity = 0.8f,
    buoyancyFactor = 0.9f,
    defaultDurability = 95f,
    rotationRole = RotationPortRole.NONE,
  ),
  TRACKS(
    displayName = "Tracks",
    shortLabel = "TRK",
    category = VehicleCategory.MOVEMENT,
    defaultWidth = 3f,
    defaultHeight = 1f,
    uniformScale = false,
    minSize = 1f,
    maxSize = 6f,
    baseDensity = 1.45f,
    buoyancyFactor = 0.75f,
    defaultDurability = 210f,
    hasWheelConfig = true,
    rotationRole = RotationPortRole.INPUT,
    isKeybindable = true,
    connectionPorts =
      listOf(
        ContentConnectionPortSpec(
          id = "torque",
          label = "Torque",
          signalType = SignalType.NUMBER,
          direction = NodeDirection.INPUT,
          description = "How strong the track drive is",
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
    defaultDurability = 55f,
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
    defaultDurability = 75f,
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
    defaultDurability = 50f,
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
    defaultDurability = 50f,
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
  PRESSURE_METER(
    displayName = "Pressure Meter",
    shortLabel = "PSU",
    category = VehicleCategory.SENSORS,
    defaultWidth = 1f,
    defaultHeight = 1f,
    uniformScale = false,
    minSize = 0.5f,
    maxSize = 3f,
    baseDensity = 0.65f,
    defaultDurability = 65f,
    gasRole = GasPortRole.SENSOR,
    connectionPorts =
      listOf(
        ContentConnectionPortSpec(
          id = "pressure_psu",
          label = "Pressure",
          signalType = SignalType.NUMBER,
          direction = NodeDirection.OUTPUT,
          description = "Live PSU reading from assigned tank, bag, or enclosed space",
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
    defaultDurability = 110f,
    isKeybindable = true,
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
  TACHOMETER(
    displayName = "Tachometer",
    shortLabel = "RPM",
    category = VehicleCategory.SENSORS,
    defaultWidth = 1f,
    defaultHeight = 1f,
    uniformScale = false,
    minSize = 0.5f,
    maxSize = 3f,
    baseDensity = 0.6f,
    defaultDurability = 65f,
    connectionPorts =
      listOf(
        ContentConnectionPortSpec(
          id = "rpm",
          label = "RPM",
          signalType = SignalType.NUMBER,
          direction = NodeDirection.OUTPUT,
          description = "Live numeral RPM of the selected rotating part",
        ),
      ),
  ),
  IONEX(
    displayName = "Ionex",
    shortLabel = "ION",
    category = VehicleCategory.MOVEMENT,
    subcategory = "Propulsion",
    defaultWidth = 1f,
    defaultHeight = 1f,
    uniformScale = false,
    minSize = 0.5f,
    maxSize = 4f,
    baseDensity = 0.9f,
    buoyancyFactor = 0.9f,
    defaultDurability = 95f,
    rotationRole = RotationPortRole.INPUT,
    isKeybindable = true,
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
  PROPELLER(
    displayName = "Propeller",
    shortLabel = "PRP",
    category = VehicleCategory.MOVEMENT,
    subcategory = "Propulsion",
    defaultWidth = 1f,
    defaultHeight = 1f,
    uniformScale = false,
    minSize = 0.5f,
    maxSize = 4f,
    baseDensity = 0.85f,
    buoyancyFactor = 0.95f,
    defaultDurability = 80f,
    defaultRotationSteps = 1,
    rotationRole = RotationPortRole.INPUT,
    isKeybindable = true,
    connectionPorts =
      listOf(
        ContentConnectionPortSpec(
          id = "thrust",
          label = "Thrust",
          signalType = SignalType.NUMBER,
          direction = NodeDirection.INPUT,
          description = "Propeller thrust speed (signed for direction)",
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
  SPRING_LOADED(
    displayName = "Spring Loaded",
    shortLabel = "SPR",
    category = VehicleCategory.MOVEMENT,
    subcategory = "Propulsion",
    defaultWidth = 1f,
    defaultHeight = 1f,
    uniformScale = false,
    minSize = 0.5f,
    maxSize = 4f,
    baseDensity = 1.0f,
    buoyancyFactor = 1.0f,
    defaultDurability = 115f,
    isKeybindable = true,
    connectionPorts =
      listOf(
        ContentConnectionPortSpec(
          id = "unload",
          label = "Unload",
          signalType = SignalType.BOOL,
          direction = NodeDirection.INPUT,
          description = "Extends to 2 blocks and flings nearby contents",
        ),
      ),
  ),
  PNEUMATIC_PISTON(
    displayName = "Pneumatic Piston",
    shortLabel = "PST",
    category = VehicleCategory.MOVEMENT,
    subcategory = "Pressure",
    defaultWidth = 1f,
    defaultHeight = 1f,
    uniformScale = false,
    minSize = 0.5f,
    maxSize = 4f,
    baseDensity = 1.25f,
    buoyancyFactor = 0.95f,
    defaultDurability = 135f,
    gasRole = GasPortRole.CONSUMER,
    isKeybindable = true,
    connectionPorts =
      listOf(
        ContentConnectionPortSpec(
          id = "push",
          label = "Push",
          signalType = SignalType.BOOL,
          direction = NodeDirection.INPUT,
          description = "Pushes welded content up to designated height",
        ),
      ),
  ),
  AIR_PUMP(
    displayName = "Air Pump",
    shortLabel = "PMP",
    category = VehicleCategory.MOVEMENT,
    subcategory = "Pressure",
    defaultWidth = 1f,
    defaultHeight = 1f,
    uniformScale = false,
    minSize = 0.5f,
    maxSize = 3f,
    baseDensity = 1.2f,
    buoyancyFactor = 0.9f,
    defaultDurability = 120f,
    rotationRole = RotationPortRole.INPUT,
    gasRole = GasPortRole.SOURCE,
  ),
  AIR_BAG(
    displayName = "Air Bag",
    shortLabel = "BAG",
    category = VehicleCategory.MOVEMENT,
    subcategory = "Pressure",
    defaultWidth = 1f,
    defaultHeight = 1f,
    uniformScale = false,
    minSize = 0.5f,
    maxSize = 4f,
    baseDensity = 0.35f,
    buoyancyFactor = 2.6f,
    defaultDurability = 32f,
    gasRole = GasPortRole.STORAGE,
  ),
  AIR_TANK(
    displayName = "Air Tank",
    shortLabel = "TNK",
    category = VehicleCategory.MOVEMENT,
    subcategory = "Pressure",
    defaultWidth = 1f,
    defaultHeight = 1f,
    uniformScale = false,
    minSize = 0.5f,
    maxSize = 4f,
    baseDensity = 1.45f,
    buoyancyFactor = 1.15f,
    defaultDurability = 185f,
    gasRole = GasPortRole.STORAGE,
  ),
  VALVE(
    displayName = "Shutoff Valve",
    shortLabel = "VLV",
    category = VehicleCategory.MOVEMENT,
    subcategory = "Pressure",
    defaultWidth = 1f,
    defaultHeight = 1f,
    uniformScale = false,
    minSize = 0.5f,
    maxSize = 3f,
    baseDensity = 1.0f,
    buoyancyFactor = 0.95f,
    defaultDurability = 115f,
    gasRole = GasPortRole.VALVE,
    isKeybindable = true,
    connectionPorts =
      listOf(
        ContentConnectionPortSpec(
          id = "open",
          label = "Gas Open",
          signalType = SignalType.BOOL,
          direction = NodeDirection.INPUT,
          description = "Opens or closes gas flow (on/off shutoff valve)",
        ),
      ),
  ),
  RELIEF_VALVE(
    displayName = "Relief Valve",
    shortLabel = "RLF",
    category = VehicleCategory.MOVEMENT,
    subcategory = "Pressure",
    defaultWidth = 1f,
    defaultHeight = 1f,
    uniformScale = false,
    minSize = 0.5f,
    maxSize = 3f,
    baseDensity = 1.05f,
    buoyancyFactor = 0.95f,
    defaultDurability = 125f,
    gasRole = GasPortRole.VALVE,
  ),
  FLOW_RESTRICTOR(
    displayName = "Flow Restrictor",
    shortLabel = "FLW",
    category = VehicleCategory.MOVEMENT,
    subcategory = "Pressure",
    defaultWidth = 1f,
    defaultHeight = 1f,
    uniformScale = false,
    minSize = 0.5f,
    maxSize = 3f,
    baseDensity = 1.0f,
    buoyancyFactor = 0.95f,
    defaultDurability = 115f,
    gasRole = GasPortRole.VALVE,
    isKeybindable = true,
    connectionPorts =
      listOf(
        ContentConnectionPortSpec(
          id = "flow",
          label = "Flow %",
          signalType = SignalType.NUMBER,
          direction = NodeDirection.INPUT,
          description = "Controls gas/pressure flow percentage (0-100%)",
        ),
      ),
  ),
  GAS_OUTPUT(
    displayName = "Gas Output",
    shortLabel = "GAS",
    category = VehicleCategory.MOVEMENT,
    subcategory = "Pressure",
    defaultWidth = 1f,
    defaultHeight = 1f,
    uniformScale = false,
    minSize = 0.5f,
    maxSize = 4f,
    baseDensity = 0.95f,
    buoyancyFactor = 0.9f,
    defaultDurability = 110f,
    gasRole = GasPortRole.CONSUMER,
    isKeybindable = false,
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
    defaultDurability = 90f,
    isKeybindable = true,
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
    defaultHeight = 1f,
    uniformScale = false,
    minSize = 0.5f,
    maxSize = 4f,
    baseDensity = 0.85f,
    buoyancyFactor = 1.05f,
    defaultDurability = 130f,
  ),
  ELECTRICAL_MOTOR(
    displayName = "Electrical Motor",
    shortLabel = "MTR",
    category = VehicleCategory.MOVEMENT,
    subcategory = "Rotation",
    defaultWidth = 1f,
    defaultHeight = 1f,
    uniformScale = false,
    minSize = 0.5f,
    maxSize = 4f,
    baseDensity = 1.35f,
    buoyancyFactor = 0.85f,
    defaultDurability = 125f,
    rotationRole = RotationPortRole.OUTPUT,
    isKeybindable = true,
    connectionPorts =
      listOf(
        ContentConnectionPortSpec(
          id = "run",
          label = "Run",
          signalType = SignalType.BOOL,
          direction = NodeDirection.INPUT,
          description = "Activates constant rotational output",
        ),
      ),
  ),
  COMBUSTION_ENGINE(
    displayName = "Combustion Engine",
    shortLabel = "ENG",
    category = VehicleCategory.MOVEMENT,
    subcategory = "Rotation",
    defaultWidth = 1f,
    defaultHeight = 1f,
    uniformScale = false,
    minSize = 0.5f,
    maxSize = 4f,
    baseDensity = 1.65f,
    buoyancyFactor = 0.8f,
    defaultDurability = 155f,
    rotationRole = RotationPortRole.OUTPUT,
  ),
  CLUTCH(
    displayName = "Clutch",
    shortLabel = "CLT",
    category = VehicleCategory.MOVEMENT,
    subcategory = "Rotation",
    defaultWidth = 1f,
    defaultHeight = 1f,
    uniformScale = false,
    minSize = 0.5f,
    maxSize = 3f,
    baseDensity = 1.1f,
    buoyancyFactor = 0.9f,
    defaultDurability = 120f,
    rotationRole = RotationPortRole.RELAY,
    isKeybindable = true,
    connectionPorts =
      listOf(
        ContentConnectionPortSpec(
          id = "engage",
          label = "Engage",
          signalType = SignalType.BOOL,
          direction = NodeDirection.INPUT,
          description = "Engages or disengages rotational transmission",
        ),
      ),
  ),
  FLYWHEEL(
    displayName = "Flywheel",
    shortLabel = "FLY",
    category = VehicleCategory.MOVEMENT,
    subcategory = "Rotation",
    defaultWidth = 2f,
    defaultHeight = 2f,
    uniformScale = true,
    minSize = 1f,
    maxSize = 5f,
    baseDensity = 1.8f,
    buoyancyFactor = 0.75f,
    defaultDurability = 220f,
    rotationRole = RotationPortRole.RELAY,
  ),
  RPM_GOVERNOR(
    displayName = "RPM Governor",
    shortLabel = "GOV",
    category = VehicleCategory.MOVEMENT,
    subcategory = "Rotation",
    defaultWidth = 1f,
    defaultHeight = 1f,
    uniformScale = false,
    minSize = 0.5f,
    maxSize = 3f,
    baseDensity = 1.2f,
    buoyancyFactor = 0.85f,
    defaultDurability = 140f,
    rotationRole = RotationPortRole.RELAY,
    connectionPorts =
      listOf(
        ContentConnectionPortSpec(
          id = "target_rpm",
          label = "Target RPM",
          signalType = SignalType.NUMBER,
          direction = NodeDirection.INPUT,
          description = "Sets maximum governed rotational speed (RPM)",
        ),
      ),
  ),
  TNT(
    displayName = "TNT",
    shortLabel = "TNT",
    category = VehicleCategory.ARMAMENT,
    defaultWidth = 1f,
    defaultHeight = 1f,
    uniformScale = false,
    minSize = 0.5f,
    maxSize = 4f,
    baseDensity = 0.95f,
    buoyancyFactor = 0.9f,
    defaultDurability = 24f,
    isKeybindable = false,
    connectionPorts =
      listOf(
        ContentConnectionPortSpec(
          id = "detonate",
          label = "Detonate",
          signalType = SignalType.BOOL,
          direction = NodeDirection.INPUT,
          description = "Detonates TNT and unleashes massive invisible pressure",
        ),
      ),
  ),
  GUNPOWDER(
    displayName = "Gunpowder",
    shortLabel = "GNP",
    category = VehicleCategory.ARMAMENT,
    subcategory = "Force",
    defaultWidth = 1f,
    defaultHeight = 1f,
    uniformScale = false,
    minSize = 0.5f,
    maxSize = 3f,
    baseDensity = 0.72f,
    buoyancyFactor = 1.05f,
    defaultDurability = 16f,
    isKeybindable = false,
    connectionPorts =
      listOf(
        ContentConnectionPortSpec(
          id = "ignite",
          label = "Ignite",
          signalType = SignalType.BOOL,
          direction = NodeDirection.INPUT,
          description = "Ignites Gunpowder (0.5x TNT damage, high pressure x Compressed)",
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
  val rotationSteps: Int = type.defaultRotationSteps, // 0, 1, 2, 3
  val wheelSpeed: Double = 10.0,
  val wheelTorque: Double = 20.0,
  val wedged: Boolean = false,
  val flipWedge: Boolean = false,
  val tag: String = "",
  val radarVisionDegrees: Float = 60f,
  val buildLayer: Int = 1, // Layer 1 unified build (automatically backs Layer 2)
  val rotationAngleDeg: Float? = null, // Custom rotation degrees when using non-90° rotation step
  val separatorForce: Float = 320f, // Force impulse (N) applied when Seperator activates
  val separatorKeybind: String = "SEPARATE", // Keybind label to fire Seperator
  val suspensionStiffness: Float = 65f, // Spring stiffness for Suspension strut
  val suspensionDamping: Float = 12f, // Damping coefficient for Suspension strut
  val ionexThrustPreset: Float = 100f, // Preloaded thrust force
  val ionexPowerPreset: Float = 100f, // Preloaded power percentage (0..100)
  val ionexKeybind: String = "THRUST", // Customizable keybind label/letter
  val wheelMaxSpeedPreset: Float = 40f, // Preloaded wheel max speed
  val wheelTorquePreset: Float = 40f, // Preloaded wheel torque
  val wheelReverseKeybind: String = "A", // Preloaded reverse keybind
  val wheelForwardKeybind: String = "D", // Preloaded forward keybind
  val trackReverseKeybind: String = "A", // Preloaded Tracks reverse keybind
  val trackForwardKeybind: String = "D", // Preloaded Tracks forward keybind
  val propellerThrustPreset: Float = 90f, // Preloaded Propeller thrust
  val propellerPowerPreset: Float = 100f, // Preloaded Propeller power %
  val propellerKeybindA: String = "A", // Propeller directional key A
  val propellerKeybindB: String = "B", // Propeller directional key B
  val motorForce: Float = 60f, // Constant rotational force of Electrical Motor
  val motorKeybind: String = "RUN", // Preloaded Electrical Motor keybind
  val motorToggle: Boolean = false, // Toggle mode for Electrical Motor
  val clutchEngaged: Boolean = true, // Default engaged state of Clutch
  val clutchKeybind: String = "CLUTCH", // Preloaded Clutch toggle/hold keybind
  val clutchToggle: Boolean = false, // Toggle mode for Clutch
  val isControllable: Boolean = true, // V2.9 controllable checkbox for keybinded parts
  val durability: Float = type.defaultDurability, // V2.9 max/initial durability
  val pistonTargetHeight: Float = 2f, // Pneumatic Piston push height (blocks)
  val pistonKeybind: String = "PUSH", // Preloaded Pneumatic Piston keybind
  val pistonToggle: Boolean = false, // Toggle mode for Pneumatic Piston
  val valveKeybind: String = "GAS", // Preloaded Shutoff Valve keybind
  val valveToggle: Boolean = false, // Toggle mode for Shutoff Valve
  val valveOpen: Boolean = false, // Default open state of Shutoff Valve
  val reliefPsuLimit: Float = 60f, // Relief Valve opens above this PSU limit
  val flowPercent: Float = 50f, // Flow Restrictor percentage (0..100%)
  val flowIncreaseKeybind: String = "FLOW+", // Increase gas flow keybind
  val flowDecreaseKeybind: String = "FLOW-", // Decrease gas flow keybind
  val gasOutputKeybind: String = "VENT", // Gas Output vent/thrust keybind
  val gasOutputToggle: Boolean = false, // Toggle mode for Gas Output
  val servoKeybindLeft: String = "Q", // Servo rotate left keybind
  val servoKeybindRight: String = "E", // Servo rotate right keybind
  val servoKeyAngleStep: Float = 90f, // Servo step angle (deg) for left/right keybinds
  val governorTargetRpm: Float = 50f, // RPM Governor maximum target speed
  val tachometerTargetId: String = "", // Selected rotating part id for Tachometer
  val springKeybind: String = "UNLOAD", // Preloaded Spring Loaded keybind
  val tntForce: Float = 180f, // TNT fling force impulse
  val tntRange: Float = 6f, // TNT blast radius (world units)
  val tntPower: Float = 120f, // TNT durability damage
  val gunpowderCompressed: Int = 1, // V3.07 Gunpowder compression multiplier (1..5)
  val pressureMeterTargetId: String = "", // Target gas storage block id (Air Tank / Air Bag)
) {
  val effectiveRotationDeg: Float
    get() = rotationAngleDeg ?: (rotationSteps * 90f)

  val centerX: Float
    get() = gridX + width * 0.5f

  val centerY: Float
    get() = gridY + height * 0.5f

  val hasConnections: Boolean
    get() = type.connectionPorts.isNotEmpty()

  /**
   * V3.06: Resizing stacks weight additively unit-for-unit (e.g., W, W+W, W+W+W, ...):
   * - Default size weighs `baseUnitMass = defaultWidth * defaultHeight * baseDensity`.
   * - Growing by 1 grid step along either axis (or 1 uniform scale step) adds +1x `baseUnitMass` identically.
   * - Shrinking below default size scales down proportionally.
   */
  val mass: Float
    get() {
      val defaultArea = (type.defaultWidth * type.defaultHeight).coerceAtLeast(0.25f)
      val baseUnitMass = defaultArea * type.baseDensity
      val rawArea = (width * height).coerceAtLeast(0.1f)
      val wedgeFactor = if (type == VehiclePartType.WHEEL_2X2 && wedged) 0.9f else 1.0f
      val stackedMass =
        if (type.uniformScale) {
          val delta = width - type.defaultWidth
          if (delta >= 0f) baseUnitMass * (1f + delta)
          else (rawArea / defaultArea) * baseUnitMass
        } else {
          val dw = width - type.defaultWidth
          val dh = height - type.defaultHeight
          if (dw >= 0f && dh >= 0f) {
            baseUnitMass * (1f + dw + dh)
          } else {
            (rawArea / defaultArea) * baseUnitMass
          }
        }
      return (stackedMass * wedgeFactor).coerceAtLeast(0.1f)
    }

  val buoyancyWeightForce: Float
    get() = mass * 22f * type.buoyancyFactor

  val pulleyRadius: Float
    get() = minOf(width, height).coerceAtLeast(0.5f) * 0.5f

  val airCapacity: Float
    get() {
      val scaleArea = (width * height).coerceAtLeast(0.25f)
      return when (type) {
        VehiclePartType.AIR_BAG -> 50f * scaleArea
        VehiclePartType.AIR_TANK -> 500f * scaleArea
        else -> 0f
      }
    }

  val hasKeybindSupport: Boolean
    get() = type.isKeybindable && type != VehiclePartType.TNT && type != VehiclePartType.GUNPOWDER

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
  PRESSURE_PSU("pressure_psu", "Pressure (PSU)", "PSU", SignalType.NUMBER),
  TACHOMETER_RPM("tach_rpm", "RPM (Numeral)", "RPM", SignalType.NUMBER),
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
  CONNECT,
  PIPE,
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

data class PulleyConnection(
  val id: String = UUID.randomUUID().toString(),
  val fromPartId: String,
  val toPartId: String,
) {
  fun connects(a: String, b: String): Boolean =
    (fromPartId == a && toPartId == b) || (fromPartId == b && toPartId == a)

  fun references(partId: String): Boolean = fromPartId == partId || toPartId == partId
}

sealed interface PulleyPairResult {
  data class Valid(val fromPartId: String, val toPartId: String) : PulleyPairResult
  data class RemoveExisting(val existingId: String) : PulleyPairResult
  data class Invalid(val reason: String) : PulleyPairResult
}

fun validatePulleyConnection(
  a: VehiclePart,
  b: VehiclePart,
  existing: List<PulleyConnection>,
): PulleyPairResult {
  if (a.id == b.id) {
    return PulleyPairResult.Invalid("Cannot connect a part to itself")
  }
  val existingMatch = existing.find { it.connects(a.id, b.id) }
  if (existingMatch != null) {
    return PulleyPairResult.RemoveExisting(existingMatch.id)
  }
  val roleA = a.type.rotationRole
  val roleB = b.type.rotationRole
  if (roleA == RotationPortRole.NONE || roleB == RotationPortRole.NONE) {
    return PulleyPairResult.Invalid("Connect only supports Rotation & Movement parts")
  }
  return when {
    roleA == RotationPortRole.OUTPUT && roleB == RotationPortRole.OUTPUT ->
      PulleyPairResult.Invalid("Cannot connect Output to Output")
    roleA == RotationPortRole.INPUT && roleB == RotationPortRole.INPUT ->
      PulleyPairResult.Invalid("Cannot connect Input to Input")
    roleA == RotationPortRole.OUTPUT && (roleB == RotationPortRole.RELAY || roleB == RotationPortRole.INPUT) ->
      PulleyPairResult.Valid(fromPartId = a.id, toPartId = b.id)
    roleB == RotationPortRole.OUTPUT && (roleA == RotationPortRole.RELAY || roleA == RotationPortRole.INPUT) ->
      PulleyPairResult.Valid(fromPartId = b.id, toPartId = a.id)
    roleA == RotationPortRole.RELAY && roleB == RotationPortRole.INPUT ->
      PulleyPairResult.Valid(fromPartId = a.id, toPartId = b.id)
    roleB == RotationPortRole.RELAY && roleA == RotationPortRole.INPUT ->
      PulleyPairResult.Valid(fromPartId = b.id, toPartId = a.id)
    roleA == RotationPortRole.RELAY && roleB == RotationPortRole.RELAY ->
      PulleyPairResult.Valid(fromPartId = a.id, toPartId = b.id)
    else ->
      PulleyPairResult.Invalid("Invalid rotational pulley pair")
  }
}

data class PipeConnection(
  val id: String = UUID.randomUUID().toString(),
  val fromPartId: String,
  val toPartId: String,
) {
  fun connects(a: String, b: String): Boolean =
    (fromPartId == a && toPartId == b) || (fromPartId == b && toPartId == a)

  fun references(partId: String): Boolean = fromPartId == partId || toPartId == partId
}

sealed interface PipePairResult {
  data class Valid(val fromPartId: String, val toPartId: String) : PipePairResult
  data class RemoveExisting(val existingId: String) : PipePairResult
  data class Invalid(val reason: String) : PipePairResult
}

fun validatePipeConnection(
  a: VehiclePart,
  b: VehiclePart,
  existing: List<PipeConnection>,
): PipePairResult {
  if (a.id == b.id) {
    return PipePairResult.Invalid("Cannot pipe a part to itself")
  }
  val existingMatch = existing.find { it.connects(a.id, b.id) }
  if (existingMatch != null) {
    return PipePairResult.RemoveExisting(existingMatch.id)
  }
  val roleA = a.type.gasRole
  val roleB = b.type.gasRole
  if (roleA == GasPortRole.NONE) {
    return PipePairResult.Invalid("${a.type.displayName} does not accept Pressure/Gas")
  }
  if (roleB == GasPortRole.NONE) {
    return PipePairResult.Invalid("${b.type.displayName} does not accept Pressure/Gas")
  }
  return when {
    roleA == GasPortRole.SOURCE && roleB != GasPortRole.SOURCE ->
      PipePairResult.Valid(fromPartId = a.id, toPartId = b.id)
    roleB == GasPortRole.SOURCE && roleA != GasPortRole.SOURCE ->
      PipePairResult.Valid(fromPartId = b.id, toPartId = a.id)
    roleA == GasPortRole.STORAGE && roleB == GasPortRole.CONSUMER ->
      PipePairResult.Valid(fromPartId = a.id, toPartId = b.id)
    roleB == GasPortRole.STORAGE && roleA == GasPortRole.CONSUMER ->
      PipePairResult.Valid(fromPartId = b.id, toPartId = a.id)
    roleA == GasPortRole.STORAGE && roleB == GasPortRole.VALVE ->
      PipePairResult.Valid(fromPartId = a.id, toPartId = b.id)
    roleB == GasPortRole.STORAGE && roleA == GasPortRole.VALVE ->
      PipePairResult.Valid(fromPartId = b.id, toPartId = a.id)
    roleA == GasPortRole.VALVE && roleB == GasPortRole.CONSUMER ->
      PipePairResult.Valid(fromPartId = a.id, toPartId = b.id)
    roleB == GasPortRole.VALVE && roleA == GasPortRole.CONSUMER ->
      PipePairResult.Valid(fromPartId = b.id, toPartId = a.id)
    else -> PipePairResult.Valid(fromPartId = a.id, toPartId = b.id)
  }
}

data class EnclosedSpaceInfo(
  val id: String,
  val tag: String,
  val cellCoords: List<Pair<Int, Int>>,
  val volume: Float,
  val airStored: Float = 0f,
  val pressurePsu: Float = 0f,
  val maxSafePsu: Float = 80f,
  val enclosingPartIds: Set<String> = emptySet(),
)

data class TntBlastEvent(
  val x: Float,
  val y: Float,
  val range: Float,
  val force: Float,
  val power: Float,
  val birthTimeSec: Float,
)

/**
 * V3.07 invisible liquidic pressure pocket (1.5x thicker than standard fluid).
 * Gas creates Pressure; Pressure applies outward Force on unanchored parts and
 * pops weaker welded joints when crammed.
 */
data class HiddenPressurePocket(
  val x: Float,
  val y: Float,
  val pressurePsu: Float,
  val radius: Float,
  val gasSourceQty: Float = 0f,
  val ageSec: Float = 0f,
  val maxAgeSec: Float = 2.6f,
)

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
  EXPLOSION,
  DEBRIS,
  SPRING_BURST,
  AIR_POP,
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
  val revoluteAnglesRad: Map<String, Float> = emptyMap(),
  val revoluteAngularVel: Map<String, Float> = emptyMap(),
  val prismaticOffsets: Map<String, Float> = emptyMap(),
  val prismaticVelocities: Map<String, Float> = emptyMap(),
  val casterFlipDir: Map<String, Float> = emptyMap(),
  val flywheelEnergy: Map<String, Float> = emptyMap(),
  val flywheelAnglesRad: Map<String, Float> = emptyMap(),
  val propellerAnglesRad: Map<String, Float> = emptyMap(),
  val propellerAngularVel: Map<String, Float> = emptyMap(),
  val rotationalSupplyByPart: Map<String, Float> = emptyMap(),
  val rotationalRpmByPart: Map<String, Float> = emptyMap(),
  val partBodyAnglesRad: Map<String, Float> = emptyMap(),
  val partHeat: Map<String, Float> = emptyMap(),
  val maxHeat: Float = 0f,
  val buoyancyForce: Float = 0f,
  val submergedRatio: Float = 0f,
  val suspensionCompressions: Map<String, Float> = emptyMap(),
  val partWorldCenters: Map<String, Pair<Float, Float>> = emptyMap(),
  val partDurability: Map<String, Float> = emptyMap(),
  val brokenPartIds: Set<String> = emptySet(),
  val partAirStored: Map<String, Float> = emptyMap(),
  val partPressurePsu: Map<String, Float> = emptyMap(),
  val pistonExtensions: Map<String, Float> = emptyMap(),
  val springUnloadedIds: Set<String> = emptySet(),
  val springExtensions: Map<String, Float> = emptyMap(),
  val explodedTntIds: Set<String> = emptySet(),
  val valveOpenByPart: Map<String, Boolean> = emptyMap(),
  val enclosedSpaces: List<EnclosedSpaceInfo> = emptyList(),
  val depthMeters: Float = 0f,
  val ambientWaterPressurePsu: Float = 0f,
  val lightFactor: Float = 1f,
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
  val revoluteAnglesRad: Map<String, Float> = emptyMap(),
  val prismaticOffsets: Map<String, Float> = emptyMap(),
  val casterFlipDir: Map<String, Float> = emptyMap(),
  val flywheelEnergy: Map<String, Float> = emptyMap(),
  val flywheelAnglesRad: Map<String, Float> = emptyMap(),
  val propellerAnglesRad: Map<String, Float> = emptyMap(),
  val rotationalSupplyByPart: Map<String, Float> = emptyMap(),
  val rotationalRpmByPart: Map<String, Float> = emptyMap(),
  val clutchEngagedByPart: Map<String, Boolean> = emptyMap(),
  val activeIonexThrust: Map<String, Float> = emptyMap(),
  val gasOutputActiveThrust: Map<String, Float> = emptyMap(),
  val triggeredSeparatorIds: Set<String> = emptySet(),
  val suspensionCompressions: Map<String, Float> = emptyMap(),
  val seaRipples: List<SeaRipple> = emptyList(),
  val vfxParticles: List<GroundsVfxParticle> = emptyList(),
  val lastBubbleEmitTime: Map<String, Float> = emptyMap(),
  val partDurability: Map<String, Float> = emptyMap(),
  val brokenPartIds: Set<String> = emptySet(),
  val partAirStored: Map<String, Float> = emptyMap(),
  val partPressurePsu: Map<String, Float> = emptyMap(),
  val pistonExtensions: Map<String, Float> = emptyMap(),
  val springUnloadedIds: Set<String> = emptySet(),
  val springExtensions: Map<String, Float> = emptyMap(),
  val explodedTntIds: Set<String> = emptySet(),
  val valveOpenByPart: Map<String, Boolean> = emptyMap(),
  val reliefValveOpenByPart: Map<String, Boolean> = emptyMap(),
  val flowPercentByPart: Map<String, Float> = emptyMap(),
  val servoKeyTargetAnglesRad: Map<String, Float> = emptyMap(),
  val valveDirectionMap: Map<String, Pair<String?, String?>> = emptyMap(),
  val enclosedSpaces: List<EnclosedSpaceInfo> = emptyList(),
  val depthMeters: Float = 0f,
  val ambientWaterPressurePsu: Float = 0f,
  val lightFactor: Float = 1f,
  val blastEvents: List<TntBlastEvent> = emptyList(),
  val hiddenPressurePockets: List<HiddenPressurePocket> = emptyList(),
  val severedWeldIds: Set<String> = emptySet(),
  val bodies: List<RigidBodyState> = emptyList(),
)

/** Role of a preloaded keybind action for a part. */
enum class KeybindActionRole {
  WHEEL_REVERSE,
  WHEEL_FORWARD,
  TRACK_REVERSE,
  TRACK_FORWARD,
  IONEX_THRUST,
  PROPELLER_A,
  PROPELLER_B,
  SEPARATOR_TRIGGER,
  MOTOR_RUN,
  CLUTCH_TOGGLE,
  PISTON_PUSH,
  VALVE_TOGGLE,
  SPRING_UNLOAD,
  SERVO_LEFT,
  SERVO_RIGHT,
  FLOW_INCREASE,
  FLOW_DECREASE,
}

/** Persisted normalized position and dp size for a grouped keybind HUD button. */
data class KeybindPlacement(
  val groupKey: String,
  val normX: Float,
  val normY: Float,
  val widthDp: Float = 72f,
  val heightDp: Float = 56f,
)

/**
 * Grouped keybind button definition.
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
      VehiclePartType.SEPARATOR -> "SEPARATE"
      VehiclePartType.ELECTRICAL_MOTOR -> "RUN"
      VehiclePartType.CLUTCH -> "CLUTCH"
      VehiclePartType.PNEUMATIC_PISTON -> "PUSH"
      VehiclePartType.VALVE -> "GAS"
      VehiclePartType.SPRING_LOADED -> "UNLOAD"
      VehiclePartType.SERVO -> "Q"
      VehiclePartType.FLOW_RESTRICTOR -> "FLOW+"
      else -> "KEY"
    }
  }
  return "${partType.name}::$normalized"
}

/**
 * Builds grouped keybinds strictly combining parts that share BOTH
 * the same normalized key string AND the same [VehiclePartType].
 */
fun buildKeybindGroups(
  parts: List<VehiclePart>,
  controlMode: VehicleControlMode = VehicleControlMode.EASY,
): List<KeybindGroup> {
  if (parts.isEmpty() || !controlMode.keybindsEnabled) return emptyList()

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
        KeybindActionRole.WHEEL_REVERSE, KeybindActionRole.TRACK_REVERSE, KeybindActionRole.PROPELLER_A -> "A"
        KeybindActionRole.WHEEL_FORWARD, KeybindActionRole.TRACK_FORWARD -> "D"
        KeybindActionRole.PROPELLER_B -> "B"
        KeybindActionRole.IONEX_THRUST -> "THRUST"
        KeybindActionRole.SEPARATOR_TRIGGER -> "SEPARATE"
        KeybindActionRole.MOTOR_RUN -> "RUN"
        KeybindActionRole.CLUTCH_TOGGLE -> "CLUTCH"
        KeybindActionRole.PISTON_PUSH -> "PUSH"
        KeybindActionRole.VALVE_TOGGLE -> "GAS"
        KeybindActionRole.SPRING_UNLOAD -> "UNLOAD"
        KeybindActionRole.SERVO_LEFT -> "Q"
        KeybindActionRole.SERVO_RIGHT -> "E"
        KeybindActionRole.FLOW_INCREASE -> "FLOW+"
        KeybindActionRole.FLOW_DECREASE -> "FLOW-"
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
    if (!part.isControllable) continue
    when (part.type) {
      VehiclePartType.WHEEL_2X2 -> {
        addPart(part, part.wheelReverseKeybind, KeybindActionRole.WHEEL_REVERSE)
        addPart(part, part.wheelForwardKeybind, KeybindActionRole.WHEEL_FORWARD)
      }
      VehiclePartType.TRACKS -> {
        addPart(part, part.trackReverseKeybind, KeybindActionRole.TRACK_REVERSE)
        addPart(part, part.trackForwardKeybind, KeybindActionRole.TRACK_FORWARD)
      }
      VehiclePartType.IONEX -> {
        addPart(part, part.ionexKeybind, KeybindActionRole.IONEX_THRUST)
      }
      VehiclePartType.PROPELLER -> {
        addPart(part, part.propellerKeybindA, KeybindActionRole.PROPELLER_A)
        addPart(part, part.propellerKeybindB, KeybindActionRole.PROPELLER_B)
      }
      VehiclePartType.SEPARATOR -> {
        addPart(part, part.separatorKeybind, KeybindActionRole.SEPARATOR_TRIGGER)
      }
      VehiclePartType.ELECTRICAL_MOTOR -> {
        addPart(part, part.motorKeybind, KeybindActionRole.MOTOR_RUN)
      }
      VehiclePartType.CLUTCH -> {
        addPart(part, part.clutchKeybind, KeybindActionRole.CLUTCH_TOGGLE)
      }
      VehiclePartType.PNEUMATIC_PISTON -> {
        addPart(part, part.pistonKeybind, KeybindActionRole.PISTON_PUSH)
      }
      VehiclePartType.VALVE -> {
        addPart(part, part.valveKeybind, KeybindActionRole.VALVE_TOGGLE)
      }
      VehiclePartType.SPRING_LOADED -> {
        addPart(part, part.springKeybind, KeybindActionRole.SPRING_UNLOAD)
      }
      VehiclePartType.SERVO -> {
        addPart(part, part.servoKeybindLeft, KeybindActionRole.SERVO_LEFT)
        addPart(part, part.servoKeybindRight, KeybindActionRole.SERVO_RIGHT)
      }
      VehiclePartType.FLOW_RESTRICTOR -> {
        addPart(part, part.flowIncreaseKeybind, KeybindActionRole.FLOW_INCREASE)
        addPart(part, part.flowDecreaseKeybind, KeybindActionRole.FLOW_DECREASE)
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
    KeybindActionRole.WHEEL_REVERSE, KeybindActionRole.TRACK_REVERSE, KeybindActionRole.PROPELLER_A ->
      KeybindPlacement(
        groupKey = group.groupKey,
        normX = (0.12f + indexInRole * 0.12f).coerceIn(0.08f, 0.92f),
        normY = if (group.role == KeybindActionRole.PROPELLER_A) 0.64f else 0.80f,
        widthDp = 68f,
        heightDp = 58f,
      )
    KeybindActionRole.WHEEL_FORWARD, KeybindActionRole.TRACK_FORWARD, KeybindActionRole.PROPELLER_B ->
      KeybindPlacement(
        groupKey = group.groupKey,
        normX = (0.24f + indexInRole * 0.12f).coerceIn(0.08f, 0.92f),
        normY = if (group.role == KeybindActionRole.PROPELLER_B) 0.64f else 0.80f,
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
    KeybindActionRole.SEPARATOR_TRIGGER ->
      KeybindPlacement(
        groupKey = group.groupKey,
        normX = (0.86f - indexInRole * 0.14f).coerceIn(0.08f, 0.92f),
        normY = 0.50f,
        widthDp = 96f,
        heightDp = 56f,
      )
    KeybindActionRole.MOTOR_RUN ->
      KeybindPlacement(
        groupKey = group.groupKey,
        normX = (0.70f - indexInRole * 0.12f).coerceIn(0.08f, 0.92f),
        normY = 0.78f,
        widthDp = 76f,
        heightDp = 56f,
      )
    KeybindActionRole.CLUTCH_TOGGLE ->
      KeybindPlacement(
        groupKey = group.groupKey,
        normX = (0.56f - indexInRole * 0.12f).coerceIn(0.08f, 0.92f),
        normY = 0.78f,
        widthDp = 84f,
        heightDp = 56f,
      )
    KeybindActionRole.PISTON_PUSH ->
      KeybindPlacement(
        groupKey = group.groupKey,
        normX = (0.86f - indexInRole * 0.12f).coerceIn(0.08f, 0.92f),
        normY = 0.36f,
        widthDp = 84f,
        heightDp = 56f,
      )
    KeybindActionRole.VALVE_TOGGLE ->
      KeybindPlacement(
        groupKey = group.groupKey,
        normX = (0.42f + indexInRole * 0.12f).coerceIn(0.08f, 0.92f),
        normY = 0.80f,
        widthDp = 84f,
        heightDp = 56f,
      )
    KeybindActionRole.SPRING_UNLOAD ->
      KeybindPlacement(
        groupKey = group.groupKey,
        normX = (0.72f - indexInRole * 0.12f).coerceIn(0.08f, 0.92f),
        normY = 0.50f,
        widthDp = 92f,
        heightDp = 56f,
      )
    KeybindActionRole.SERVO_LEFT ->
      KeybindPlacement(
        groupKey = group.groupKey,
        normX = (0.12f + indexInRole * 0.12f).coerceIn(0.08f, 0.92f),
        normY = 0.48f,
        widthDp = 68f,
        heightDp = 56f,
      )
    KeybindActionRole.SERVO_RIGHT ->
      KeybindPlacement(
        groupKey = group.groupKey,
        normX = (0.24f + indexInRole * 0.12f).coerceIn(0.08f, 0.92f),
        normY = 0.48f,
        widthDp = 68f,
        heightDp = 56f,
      )
    KeybindActionRole.FLOW_INCREASE ->
      KeybindPlacement(
        groupKey = group.groupKey,
        normX = (0.56f + indexInRole * 0.12f).coerceIn(0.08f, 0.92f),
        normY = 0.36f,
        widthDp = 84f,
        heightDp = 54f,
      )
    KeybindActionRole.FLOW_DECREASE ->
      KeybindPlacement(
        groupKey = group.groupKey,
        normX = (0.42f + indexInRole * 0.12f).coerceIn(0.08f, 0.92f),
        normY = 0.36f,
        widthDp = 84f,
        heightDp = 54f,
      )
  }

