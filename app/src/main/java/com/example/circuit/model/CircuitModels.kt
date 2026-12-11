package com.example.circuit.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.NodeBoolOrange
import com.example.ui.theme.NodeNumberGreen
import com.example.ui.theme.NodeUniversalWhite
import java.util.UUID

enum class ToolMode {
  INTERACT,
  BUILD,
  WIRING,
  CONFIGURE,
}

enum class ComponentCategory(val displayName: String) {
  DISPLAYS("Displays"),
  MATH("Math"),
  GATES("Gates"),
  INTERACTIVE("Interactive"),
}

enum class SignalType(val displayName: String, val color: Color) {
  BOOL("Bool", NodeBoolOrange),
  NUMBER("Number", NodeNumberGreen),
  UNIVERSAL("Universal", NodeUniversalWhite),
}

enum class NodeDirection {
  INPUT,
  OUTPUT,
}

sealed interface SignalValue {
  data class BoolVal(val value: Boolean) : SignalValue

  data class NumberVal(val value: Double) : SignalValue

  data object Unconnected : SignalValue
}

data class PortSpec(
  val id: String,
  val label: String,
  val direction: NodeDirection,
  val signalType: SignalType,
  val normX: Float,
  val normY: Float,
)

enum class ComponentType(
  val displayName: String,
  val shortLabel: String,
  val category: ComponentCategory,
  val miniCategory: String? = null,
  val gridSpan: Int = 2,
  val description: String,
  val ports: List<PortSpec>,
) {
  SCREEN(
    displayName = "Screen",
    shortLabel = "SCR",
    category = ComponentCategory.DISPLAYS,
    gridSpan = 2,
    description = "Displays a Number or True/False signal, or custom text when unwired.",
    ports =
      listOf(
        PortSpec("in", "In", NodeDirection.INPUT, SignalType.UNIVERSAL, 0f, 0.5f),
      ),
  ),
  SCREEN_8X8(
    displayName = "8x8 Screen",
    shortLabel = "8x8",
    category = ComponentCategory.DISPLAYS,
    gridSpan = 3,
    description = "8x8 pixel matrix driven by X and Y Number coordinates (0-7).",
    ports =
      listOf(
        PortSpec("x", "X", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.33f),
        PortSpec("y", "Y", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.67f),
      ),
  ),
  ADD(
    displayName = "Add",
    shortLabel = "A+B",
    category = ComponentCategory.MATH,
    miniCategory = "Operations",
    gridSpan = 2,
    description = "Outputs A + B.",
    ports =
      listOf(
        PortSpec("a", "A", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.30f),
        PortSpec("b", "B", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.70f),
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.NUMBER, 1f, 0.50f),
      ),
  ),
  SUBTRACT(
    displayName = "Subtraction",
    shortLabel = "A-B",
    category = ComponentCategory.MATH,
    miniCategory = "Operations",
    gridSpan = 2,
    description = "Outputs A - B (negative B as subtrahend).",
    ports =
      listOf(
        PortSpec("a", "A", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.30f),
        PortSpec("b", "-B", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.70f),
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.NUMBER, 1f, 0.50f),
      ),
  ),
  DIVIDE(
    displayName = "Division",
    shortLabel = "A÷B",
    category = ComponentCategory.MATH,
    miniCategory = "Operations",
    gridSpan = 2,
    description = "Outputs A ÷ B (B as divider).",
    ports =
      listOf(
        PortSpec("a", "A", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.30f),
        PortSpec("b", "÷B", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.70f),
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.NUMBER, 1f, 0.50f),
      ),
  ),
  MULTIPLY(
    displayName = "Multiplication",
    shortLabel = "A×B",
    category = ComponentCategory.MATH,
    miniCategory = "Operations",
    gridSpan = 2,
    description = "Outputs A × B (B as multiplicator).",
    ports =
      listOf(
        PortSpec("a", "A", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.30f),
        PortSpec("b", "×B", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.70f),
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.NUMBER, 1f, 0.50f),
      ),
  ),
  COUNTER(
    displayName = "Counter",
    shortLabel = "CNT",
    category = ComponentCategory.MATH,
    gridSpan = 2,
    description = "Increments on +1 pulse and resets to 0 on Rst.",
    ports =
      listOf(
        PortSpec("inc", "+1", NodeDirection.INPUT, SignalType.BOOL, 0f, 0.30f),
        PortSpec("rst", "Rst", NodeDirection.INPUT, SignalType.BOOL, 0f, 0.70f),
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.NUMBER, 1f, 0.50f),
      ),
  ),
  AND(
    displayName = "AND Gate",
    shortLabel = "AND",
    category = ComponentCategory.GATES,
    gridSpan = 2,
    description = "Outputs True only when both A and B are True.",
    ports =
      listOf(
        PortSpec("a", "A", NodeDirection.INPUT, SignalType.BOOL, 0f, 0.30f),
        PortSpec("b", "B", NodeDirection.INPUT, SignalType.BOOL, 0f, 0.70f),
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.BOOL, 1f, 0.50f),
      ),
  ),
  OR(
    displayName = "OR Gate",
    shortLabel = "OR",
    category = ComponentCategory.GATES,
    gridSpan = 2,
    description = "Outputs True when A or B is True.",
    ports =
      listOf(
        PortSpec("a", "A", NodeDirection.INPUT, SignalType.BOOL, 0f, 0.30f),
        PortSpec("b", "B", NodeDirection.INPUT, SignalType.BOOL, 0f, 0.70f),
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.BOOL, 1f, 0.50f),
      ),
  ),
  NOR(
    displayName = "NOR Gate",
    shortLabel = "NOR",
    category = ComponentCategory.GATES,
    gridSpan = 2,
    description = "Outputs True only when both A and B are False.",
    ports =
      listOf(
        PortSpec("a", "A", NodeDirection.INPUT, SignalType.BOOL, 0f, 0.30f),
        PortSpec("b", "B", NodeDirection.INPUT, SignalType.BOOL, 0f, 0.70f),
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.BOOL, 1f, 0.50f),
      ),
  ),
  NOT(
    displayName = "NOT Gate",
    shortLabel = "NOT",
    category = ComponentCategory.GATES,
    gridSpan = 2,
    description = "Inverts True to False and False to True.",
    ports =
      listOf(
        PortSpec("in", "In", NodeDirection.INPUT, SignalType.BOOL, 0f, 0.50f),
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.BOOL, 1f, 0.50f),
      ),
  ),
  XNOR(
    displayName = "XNOR Gate",
    shortLabel = "XNOR",
    category = ComponentCategory.GATES,
    gridSpan = 2,
    description = "Outputs True when A and B match.",
    ports =
      listOf(
        PortSpec("a", "A", NodeDirection.INPUT, SignalType.BOOL, 0f, 0.30f),
        PortSpec("b", "B", NodeDirection.INPUT, SignalType.BOOL, 0f, 0.70f),
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.BOOL, 1f, 0.50f),
      ),
  ),
  BUTTON(
    displayName = "Button",
    shortLabel = "BTN",
    category = ComponentCategory.INTERACTIVE,
    gridSpan = 2,
    description = "Sends a brief Bool pulse, or toggles if configured.",
    ports =
      listOf(
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.BOOL, 1f, 0.50f),
      ),
  ),
}

data class ComponentConfig(
  val counterStep: Double = 1.0,
  val buttonToggleable: Boolean = false,
  val customDisplayText: String = "",
  val screen8x8ColorArgb: Long = 0xFFFFFFFFL,
  val screen8x8KeepTrail: Boolean = false,
)

data class ComponentRuntime(
  val outputs: Map<String, SignalValue> = emptyMap(),
  val inputs: Map<String, SignalValue> = emptyMap(),
  val counterValue: Double = 0.0,
  val prevIncSignal: Boolean = false,
  val buttonActive: Boolean = false,
  val buttonPulseUntilMs: Long = 0L,
  val litPixels: Set<Pair<Int, Int>> = emptySet(),
  val divideByZero: Boolean = false,
)

data class CircuitComponent(
  val id: String = UUID.randomUUID().toString(),
  val type: ComponentType,
  val gridX: Int,
  val gridY: Int,
  val rotationSteps: Int = 0, // 0, 1 (90°), 2 (180°), 3 (270°)
  val config: ComponentConfig = ComponentConfig(),
  val runtime: ComponentRuntime = ComponentRuntime(),
) {
  val span: Int
    get() = type.gridSpan

  fun occupiesCell(cx: Int, cy: Int): Boolean {
    return cx >= gridX && cx < gridX + span && cy >= gridY && cy < gridY + span
  }

  fun overlaps(otherGridX: Int, otherGridY: Int, otherSpan: Int): Boolean {
    val xOverlap = gridX < otherGridX + otherSpan && gridX + span > otherGridX
    val yOverlap = gridY < otherGridY + otherSpan && gridY + span > otherGridY
    return xOverlap && yOverlap
  }
}

data class Wire(
  val id: String = UUID.randomUUID().toString(),
  val fromComponentId: String,
  val fromPortId: String,
  val toComponentId: String,
  val toPortId: String,
)

data class PendingBuildPlacement(
  val type: ComponentType,
  val gridX: Int,
  val gridY: Int,
  val rotationSteps: Int = 0,
  val isValidSpot: Boolean = true,
)

data class NodeRef(
  val componentId: String,
  val portId: String,
)

fun rotateNormCoords(normX: Float, normY: Float, rotationSteps: Int): Pair<Float, Float> {
  return when (((rotationSteps % 4) + 4) % 4) {
    0 -> normX to normY
    1 -> (1f - normY) to normX
    2 -> (1f - normX) to (1f - normY)
    3 -> normY to (1f - normX)
    else -> normX to normY
  }
}

fun formatNumberClean(value: Double): String {
  if (value.isNaN() || value.isInfinite()) return "ERR"
  val roundedLong = value.toLong()
  return if (kotlin.math.abs(value - roundedLong.toDouble()) < 1e-6) {
    roundedLong.toString()
  } else {
    String.format(java.util.Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
  }
}

fun SignalValue.formatShort(): String =
  when (this) {
    is SignalValue.BoolVal -> if (value) "TRUE" else "FALSE"
    is SignalValue.NumberVal -> formatNumberClean(value)
    SignalValue.Unconnected -> "--"
  }
