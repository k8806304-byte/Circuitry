package com.example.circuit.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.NodeBoolOrange
import com.example.ui.theme.NodeHexOrange
import com.example.ui.theme.NodeNumberGreen
import com.example.ui.theme.NodeRgbCyan
import com.example.ui.theme.NodeStringAmber
import com.example.ui.theme.NodeUniversalWhite
import com.example.ui.theme.NodeVectorPurple
import java.util.UUID

enum class AppMode {
  GROUNDS,
  BUILD,
  LOGICS,
}

enum class ToolMode {
  INTERACT,
  BUILD,
  WIRING,
  CONFIGURE,
  OVERVIEW,
}

enum class CategoryUiStyle(val displayName: String) {
  VERTICAL_BAR("Vertical Bar"),
  COMPONENT_BAR("Component Bar"),
}

enum class ComponentCategory(val displayName: String, val isUpcoming: Boolean = false) {
  DISPLAYS("Displays"),
  MATH("Math"),
  GATES("Gates"),
  CONTROL("Control"),
  STRING("String"),
  MEMORY("Memory"),
  COLOR("Color"),
  VECTOR2("Vector2(X,Y)"),
  SENSORS("Sensors"),
  UI("UI"),
}

enum class SignalType(val displayName: String, val color: Color) {
  BOOL("Bool", NodeBoolOrange),
  NUMBER("Number", NodeNumberGreen),
  STRING("Str", NodeStringAmber),
  VECTOR2("Vector2", NodeVectorPurple),
  RGB("Rgb", NodeRgbCyan),
  HEX_COLOR("Hx", NodeHexOrange),
  UNIVERSAL("Universal", NodeUniversalWhite),
}

enum class NodeDirection {
  INPUT,
  OUTPUT,
}

enum class ConstantMode(val displayName: String) {
  UNDEFINED("Undefined"),
  NUMBER("Number"),
  STRING("String"),
  BOOL("Bool"),
  VECTOR2("Vector2"),
  HEX_COLOR("Hex Color"),
  RGB("RGB"),
}

sealed interface SignalValue {
  data class BoolVal(val value: Boolean) : SignalValue

  data class NumberVal(val value: Double) : SignalValue

  data class StringVal(val value: String) : SignalValue

  data class Vector2Val(val x: Double, val y: Double) : SignalValue

  data class RgbVal(val r: Int, val g: Int, val b: Int) : SignalValue {
    fun clamped(): RgbVal = RgbVal(r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))
  }

  data class HexColorVal(val hex: String) : SignalValue

  data object Unconnected : SignalValue
}

data class PortSpec(
  val id: String,
  val label: String,
  val direction: NodeDirection,
  val signalType: SignalType,
  val normX: Float,
  val normY: Float,
  val extraAcceptedTypes: Set<SignalType> = emptySet(),
  val vehicleConnectionOnly: Boolean = false,
) {
  fun accepts(otherOutType: SignalType): Boolean =
    otherOutType == signalType ||
      otherOutType in extraAcceptedTypes ||
      otherOutType == SignalType.UNIVERSAL ||
      signalType == SignalType.UNIVERSAL
}

enum class ComponentType(
  val displayName: String,
  val shortLabel: String,
  val category: ComponentCategory,
  val miniCategory: String? = null,
  val gridSpan: Int = 2,
  val description: String,
  val ports: List<PortSpec>,
) {
  // --- DISPLAYS ---
  SCREEN(
    displayName = "Screen",
    shortLabel = "SCR",
    category = ComponentCategory.DISPLAYS,
    gridSpan = 2,
    description = "Displays a Universal signal (or custom text) with optional RGB or Hex color override.",
    ports =
      listOf(
        PortSpec("in", "In", NodeDirection.INPUT, SignalType.UNIVERSAL, 0f, 0.30f),
        PortSpec(
          "color",
          "Rgb/Hx",
          NodeDirection.INPUT,
          SignalType.HEX_COLOR,
          0f,
          0.70f,
          extraAcceptedTypes = setOf(SignalType.RGB),
        ),
      ),
  ),
  SCREEN_8X8(
    displayName = "8x8 Screen",
    shortLabel = "8x8",
    category = ComponentCategory.DISPLAYS,
    gridSpan = 2,
    description = "Pixel matrix driven by X, Y or Vector2 input with optional RGB/Hex pixel color.",
    ports =
      listOf(
        PortSpec("x", "X", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.22f),
        PortSpec("y", "Y", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.50f),
        PortSpec(
          "color",
          "Rgb/Hx",
          NodeDirection.INPUT,
          SignalType.HEX_COLOR,
          0f,
          0.78f,
          extraAcceptedTypes = setOf(SignalType.RGB),
        ),
      ),
  ),
  LAMP(
    displayName = "Lamp",
    shortLabel = "LAMP",
    category = ComponentCategory.DISPLAYS,
    gridSpan = 2,
    description = "Lights up when Bool is True using the RGB/Hex Color input (or default Hex).",
    ports =
      listOf(
        PortSpec("in", "Bool", NodeDirection.INPUT, SignalType.BOOL, 0f, 0.30f),
        PortSpec(
          "color",
          "Rgb/Hx",
          NodeDirection.INPUT,
          SignalType.HEX_COLOR,
          0f,
          0.70f,
          extraAcceptedTypes = setOf(SignalType.RGB),
        ),
      ),
  ),

  // --- MATH: (Operations) ---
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
  MODULO(
    displayName = "Modulo",
    shortLabel = "A%B",
    category = ComponentCategory.MATH,
    miniCategory = "Operations",
    gridSpan = 2,
    description = "Divides A ÷ B and outputs the remainder.",
    ports =
      listOf(
        PortSpec("a", "A", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.30f),
        PortSpec("b", "%B", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.70f),
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.NUMBER, 1f, 0.50f),
      ),
  ),
  POWER(
    displayName = "Power",
    shortLabel = "A^B",
    category = ComponentCategory.MATH,
    miniCategory = "Operations",
    gridSpan = 2,
    description = "Outputs A raised to the power of B.",
    ports =
      listOf(
        PortSpec("a", "A", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.30f),
        PortSpec("b", "^B", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.70f),
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.NUMBER, 1f, 0.50f),
      ),
  ),
  ABSOLUTE(
    displayName = "Absolute",
    shortLabel = "|A|",
    category = ComponentCategory.MATH,
    miniCategory = "Operations",
    gridSpan = 2,
    description = "Outputs the positive magnitude of a number.",
    ports =
      listOf(
        PortSpec("in", "In", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.50f),
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.NUMBER, 1f, 0.50f),
      ),
  ),
  NEGATE(
    displayName = "Negate",
    shortLabel = "-A",
    category = ComponentCategory.MATH,
    miniCategory = "Operations",
    gridSpan = 2,
    description = "Reverses the sign of a number.",
    ports =
      listOf(
        PortSpec("in", "In", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.50f),
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.NUMBER, 1f, 0.50f),
      ),
  ),

  // --- MATH: (State) ---
  COUNTER(
    displayName = "Counter",
    shortLabel = "CNT",
    category = ComponentCategory.MATH,
    miniCategory = "State",
    gridSpan = 2,
    description = "Increments on +1 pulse and resets to default value on Rst.",
    ports =
      listOf(
        PortSpec("inc", "+1", NodeDirection.INPUT, SignalType.BOOL, 0f, 0.30f),
        PortSpec("rst", "Rst", NodeDirection.INPUT, SignalType.BOOL, 0f, 0.70f),
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.NUMBER, 1f, 0.50f),
      ),
  ),
  ROUND(
    displayName = "Round",
    shortLabel = "RND",
    category = ComponentCategory.MATH,
    miniCategory = "State",
    gridSpan = 2,
    description = "Rounds a number to the nearest integer or decimal place.",
    ports =
      listOf(
        PortSpec("in", "In", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.50f),
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.NUMBER, 1f, 0.50f),
      ),
  ),
  FLOOR(
    displayName = "Floor",
    shortLabel = "FLR",
    category = ComponentCategory.MATH,
    miniCategory = "State",
    gridSpan = 2,
    description = "Rounds a number down to the greatest integer <= input.",
    ports =
      listOf(
        PortSpec("in", "In", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.50f),
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.NUMBER, 1f, 0.50f),
      ),
  ),
  CEILING(
    displayName = "Ceiling",
    shortLabel = "CEIL",
    category = ComponentCategory.MATH,
    miniCategory = "State",
    gridSpan = 2,
    description = "Rounds a number up to the smallest integer >= input.",
    ports =
      listOf(
        PortSpec("in", "In", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.50f),
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.NUMBER, 1f, 0.50f),
      ),
  ),
  MIN(
    displayName = "Min",
    shortLabel = "MIN",
    category = ComponentCategory.MATH,
    miniCategory = "State",
    gridSpan = 2,
    description = "Outputs the lowest of A and B.",
    ports =
      listOf(
        PortSpec("a", "A", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.30f),
        PortSpec("b", "B", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.70f),
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.NUMBER, 1f, 0.50f),
      ),
  ),
  MAX(
    displayName = "Max",
    shortLabel = "MAX",
    category = ComponentCategory.MATH,
    miniCategory = "State",
    gridSpan = 2,
    description = "Outputs the highest of A and B.",
    ports =
      listOf(
        PortSpec("a", "A", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.30f),
        PortSpec("b", "B", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.70f),
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.NUMBER, 1f, 0.50f),
      ),
  ),

  // --- GATES: Logic ---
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
  NAND(
    displayName = "NAND Gate",
    shortLabel = "NAND",
    category = ComponentCategory.GATES,
    gridSpan = 2,
    description = "Outputs False only when both A and B are True.",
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
  XOR(
    displayName = "XOR Gate",
    shortLabel = "XOR",
    category = ComponentCategory.GATES,
    gridSpan = 2,
    description = "Outputs True when A and B are unequal.",
    ports =
      listOf(
        PortSpec("a", "A", NodeDirection.INPUT, SignalType.BOOL, 0f, 0.30f),
        PortSpec("b", "B", NodeDirection.INPUT, SignalType.BOOL, 0f, 0.70f),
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
  MUX(
    displayName = "Mux",
    shortLabel = "MUX",
    category = ComponentCategory.GATES,
    gridSpan = 2,
    description = "Routes True or False Universal input to Out based on Bool Action.",
    ports =
      listOf(
        PortSpec("true_in", "True", NodeDirection.INPUT, SignalType.UNIVERSAL, 0f, 0.22f),
        PortSpec("false_in", "False", NodeDirection.INPUT, SignalType.UNIVERSAL, 0f, 0.50f),
        PortSpec("action", "Action", NodeDirection.INPUT, SignalType.BOOL, 0f, 0.78f),
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.UNIVERSAL, 1f, 0.50f),
      ),
  ),
  MUX_4(
    displayName = "Mux 4:1",
    shortLabel = "MUX4",
    category = ComponentCategory.GATES,
    gridSpan = 2,
    description = "Selects Universal input 1–4 based on Number Action (clamped to 1–4).",
    ports =
      listOf(
        PortSpec("in1", "1", NodeDirection.INPUT, SignalType.UNIVERSAL, 0f, 0.14f),
        PortSpec("in2", "2", NodeDirection.INPUT, SignalType.UNIVERSAL, 0f, 0.32f),
        PortSpec("in3", "3", NodeDirection.INPUT, SignalType.UNIVERSAL, 0f, 0.50f),
        PortSpec("in4", "4", NodeDirection.INPUT, SignalType.UNIVERSAL, 0f, 0.68f),
        PortSpec("action", "Act", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.86f),
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.UNIVERSAL, 1f, 0.50f),
      ),
  ),
  MUX_6(
    displayName = "Mux 6:1",
    shortLabel = "MUX6",
    category = ComponentCategory.GATES,
    gridSpan = 3,
    description = "Selects Universal input 1–6 based on Number Action (clamped to 1–6).",
    ports =
      listOf(
        PortSpec("in1", "1", NodeDirection.INPUT, SignalType.UNIVERSAL, 0f, 0.11f),
        PortSpec("in2", "2", NodeDirection.INPUT, SignalType.UNIVERSAL, 0f, 0.24f),
        PortSpec("in3", "3", NodeDirection.INPUT, SignalType.UNIVERSAL, 0f, 0.37f),
        PortSpec("in4", "4", NodeDirection.INPUT, SignalType.UNIVERSAL, 0f, 0.50f),
        PortSpec("in5", "5", NodeDirection.INPUT, SignalType.UNIVERSAL, 0f, 0.63f),
        PortSpec("in6", "6", NodeDirection.INPUT, SignalType.UNIVERSAL, 0f, 0.76f),
        PortSpec("action", "Act", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.89f),
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.UNIVERSAL, 1f, 0.50f),
      ),
  ),

  // --- GATES: (Numeral) ---
  EQUAL(
    displayName = "Equal",
    shortLabel = "A=B",
    category = ComponentCategory.GATES,
    miniCategory = "Numeral",
    gridSpan = 2,
    description = "Outputs True if A equals B.",
    ports =
      listOf(
        PortSpec("a", "A", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.30f),
        PortSpec("b", "B", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.70f),
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.BOOL, 1f, 0.50f),
      ),
  ),
  GREATER_THAN(
    displayName = "Greater Than",
    shortLabel = "A>B",
    category = ComponentCategory.GATES,
    miniCategory = "Numeral",
    gridSpan = 2,
    description = "Outputs True if A is greater than B.",
    ports =
      listOf(
        PortSpec("a", "A", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.30f),
        PortSpec("b", "B", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.70f),
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.BOOL, 1f, 0.50f),
      ),
  ),
  LESS_THAN(
    displayName = "Less Than",
    shortLabel = "A<B",
    category = ComponentCategory.GATES,
    miniCategory = "Numeral",
    gridSpan = 2,
    description = "Outputs True if A is less than B.",
    ports =
      listOf(
        PortSpec("a", "A", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.30f),
        PortSpec("b", "B", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.70f),
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.BOOL, 1f, 0.50f),
      ),
  ),
  GREATER_OR_EQUAL(
    displayName = "Greater or Equal",
    shortLabel = "A≥B",
    category = ComponentCategory.GATES,
    miniCategory = "Numeral",
    gridSpan = 2,
    description = "Outputs True if A is greater than or equal to B.",
    ports =
      listOf(
        PortSpec("a", "A", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.30f),
        PortSpec("b", "B", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.70f),
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.BOOL, 1f, 0.50f),
      ),
  ),
  LESS_OR_EQUAL(
    displayName = "Less or Equal",
    shortLabel = "A≤B",
    category = ComponentCategory.GATES,
    miniCategory = "Numeral",
    gridSpan = 2,
    description = "Outputs True if A is less than or equal to B.",
    ports =
      listOf(
        PortSpec("a", "A", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.30f),
        PortSpec("b", "B", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.70f),
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.BOOL, 1f, 0.50f),
      ),
  ),
  CLAMP(
    displayName = "Clamp",
    shortLabel = "CLMP",
    category = ComponentCategory.GATES,
    miniCategory = "Numeral",
    gridSpan = 2,
    description = "Clamps numeric Val between Min and Max (inclusive, max 3 decimals).",
    ports =
      listOf(
        PortSpec("val", "Val", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.22f),
        PortSpec("min", "Min", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.50f),
        PortSpec("max", "Max", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.78f),
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.NUMBER, 1f, 0.50f),
      ),
  ),

  // --- CONTROL ---
  BUTTON(
    displayName = "Button",
    shortLabel = "BTN",
    category = ComponentCategory.CONTROL,
    gridSpan = 2,
    description = "Sends a brief Bool pulse, or toggles if configured.",
    ports =
      listOf(
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.BOOL, 1f, 0.50f),
      ),
  ),
  DUAL_BUTTON(
    displayName = "Dual Button",
    shortLabel = "2BTN",
    category = ComponentCategory.CONTROL,
    gridSpan = 2,
    description = "Two independent Bool buttons (A & B) with pulse or toggle modes.",
    ports =
      listOf(
        PortSpec("a", "A", NodeDirection.OUTPUT, SignalType.BOOL, 1f, 0.30f),
        PortSpec("b", "B", NodeDirection.OUTPUT, SignalType.BOOL, 1f, 0.70f),
      ),
  ),
  SIGNAL_EDGE(
    displayName = "Signal Edge",
    shortLabel = "EDGE",
    category = ComponentCategory.CONTROL,
    miniCategory = "Boolean",
    gridSpan = 2,
    description = "Converts each new Bool signal into a single pulse.",
    ports =
      listOf(
        PortSpec("in", "In", NodeDirection.INPUT, SignalType.BOOL, 0f, 0.50f),
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.BOOL, 1f, 0.50f),
      ),
  ),
  CONSTANT(
    displayName = "Constant",
    shortLabel = "CONST",
    category = ComponentCategory.CONTROL,
    miniCategory = "Universal",
    gridSpan = 2,
    description = "Outputs a configured Number, String, Bool, Vector2, Hex Color, RGB, or Undefined Universal signal.",
    ports =
      listOf(
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.UNIVERSAL, 1f, 0.50f),
      ),
  ),
  SOURCE_INPUT(
    displayName = "Source Input",
    shortLabel = "SRCIN",
    category = ComponentCategory.CONTROL,
    miniCategory = "Universal",
    gridSpan = 2,
    description = "One input accepting only Vehicle Connections, outputting that live signal into Circuitry.",
    ports =
      listOf(
        PortSpec("in", "Veh", NodeDirection.INPUT, SignalType.UNIVERSAL, 0f, 0.50f, vehicleConnectionOnly = true),
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.UNIVERSAL, 1f, 0.50f),
      ),
  ),
  SOURCE_OUTPUT(
    displayName = "Source Output",
    shortLabel = "SRCOUT",
    category = ComponentCategory.CONTROL,
    miniCategory = "Universal",
    gridSpan = 2,
    description = "One Universal Circuitry input exposed exclusively to Vehicle Connections on output.",
    ports =
      listOf(
        PortSpec("in", "In", NodeDirection.INPUT, SignalType.UNIVERSAL, 0f, 0.50f),
        PortSpec("out", "Veh", NodeDirection.OUTPUT, SignalType.UNIVERSAL, 1f, 0.50f, vehicleConnectionOnly = true),
      ),
  ),

  // --- STRING: (Basic) ---
  STRING_CONCAT(
    displayName = "Concat",
    shortLabel = "A+B",
    category = ComponentCategory.STRING,
    miniCategory = "Basic",
    gridSpan = 2,
    description = "Combines String A and B into AB (B appended at the end).",
    ports =
      listOf(
        PortSpec("a", "A", NodeDirection.INPUT, SignalType.STRING, 0f, 0.30f),
        PortSpec("b", "+B", NodeDirection.INPUT, SignalType.STRING, 0f, 0.70f),
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.STRING, 1f, 0.50f),
      ),
  ),
  STRING_COMPARE_BOOL(
    displayName = "Compare (Bool)",
    shortLabel = "A=B?",
    category = ComponentCategory.STRING,
    miniCategory = "Basic",
    gridSpan = 2,
    description = "Compares Strings A and B and outputs True when they match.",
    ports =
      listOf(
        PortSpec("a", "A", NodeDirection.INPUT, SignalType.STRING, 0f, 0.30f),
        PortSpec("b", "B", NodeDirection.INPUT, SignalType.STRING, 0f, 0.70f),
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.BOOL, 1f, 0.50f),
      ),
  ),
  STRING_COMPARE_STR(
    displayName = "Compare (Str)",
    shortLabel = "A==B",
    category = ComponentCategory.STRING,
    miniCategory = "Basic",
    gridSpan = 2,
    description = "Compares Strings A and B and passes the matching String through.",
    ports =
      listOf(
        PortSpec("a", "A", NodeDirection.INPUT, SignalType.STRING, 0f, 0.30f),
        PortSpec("b", "B", NodeDirection.INPUT, SignalType.STRING, 0f, 0.70f),
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.STRING, 1f, 0.50f),
      ),
  ),
  STRING_LENGTH(
    displayName = "Length",
    shortLabel = "LEN",
    category = ComponentCategory.STRING,
    miniCategory = "Basic",
    gridSpan = 2,
    description = "Counts how many characters/indexes are in String A.",
    ports =
      listOf(
        PortSpec("in", "A", NodeDirection.INPUT, SignalType.STRING, 0f, 0.50f),
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.NUMBER, 1f, 0.50f),
      ),
  ),
  STRING_REVERSE(
    displayName = "Reverse",
    shortLabel = "REV",
    category = ComponentCategory.STRING,
    miniCategory = "Basic",
    gridSpan = 2,
    description = "Reverses the characters of String A (ABC -> CBA).",
    ports =
      listOf(
        PortSpec("in", "A", NodeDirection.INPUT, SignalType.STRING, 0f, 0.50f),
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.STRING, 1f, 0.50f),
      ),
  ),
  STRING_SPLIT(
    displayName = "Split",
    shortLabel = "SPL",
    category = ComponentCategory.STRING,
    miniCategory = "Basic",
    gridSpan = 2,
    description = "Outputs the single character at 1-based index Ind from String Str.",
    ports =
      listOf(
        PortSpec("ind", "Ind", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.30f),
        PortSpec("str", "Str", NodeDirection.INPUT, SignalType.STRING, 0f, 0.70f),
        PortSpec("out", "Str", NodeDirection.OUTPUT, SignalType.STRING, 1f, 0.50f),
      ),
  ),
  STRING_SUBSTRING(
    displayName = "Substring",
    shortLabel = "SUB",
    category = ComponentCategory.STRING,
    miniCategory = "Basic",
    gridSpan = 2,
    description = "Takes characters from 1-based index ind1 through ind2 of String Str.",
    ports =
      listOf(
        PortSpec("ind1", "ind1", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.22f),
        PortSpec("ind2", "ind2", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.50f),
        PortSpec("str", "Str", NodeDirection.INPUT, SignalType.STRING, 0f, 0.78f),
        PortSpec("out", "Taken", NodeDirection.OUTPUT, SignalType.STRING, 1f, 0.50f),
      ),
  ),
  STRING_LOWERCASE(
    displayName = "Lowercase",
    shortLabel = "LOW",
    category = ComponentCategory.STRING,
    miniCategory = "Basic",
    gridSpan = 2,
    description = "Converts all letters in String Str to lowercase.",
    ports =
      listOf(
        PortSpec("in", "Str", NodeDirection.INPUT, SignalType.STRING, 0f, 0.50f),
        PortSpec("out", "Str", NodeDirection.OUTPUT, SignalType.STRING, 1f, 0.50f),
      ),
  ),
  STRING_UPPERCASE(
    displayName = "Uppercase",
    shortLabel = "UPR",
    category = ComponentCategory.STRING,
    miniCategory = "Basic",
    gridSpan = 2,
    description = "Converts all letters in String Str to UPPERCASE.",
    ports =
      listOf(
        PortSpec("in", "Str", NodeDirection.INPUT, SignalType.STRING, 0f, 0.50f),
        PortSpec("out", "Str", NodeDirection.OUTPUT, SignalType.STRING, 1f, 0.50f),
      ),
  ),
  STRING_INSERT(
    displayName = "Insert",
    shortLabel = "INS",
    category = ComponentCategory.STRING,
    miniCategory = "Advanced",
    gridSpan = 2,
    description = "Adds Str into Srcstr in between 1-based indexes Ind1 and Ind2.",
    ports =
      listOf(
        PortSpec("ind1", "Ind1", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.16f),
        PortSpec("ind2", "Ind2", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.39f),
        PortSpec("str", "Str", NodeDirection.INPUT, SignalType.STRING, 0f, 0.61f),
        PortSpec("srcstr", "Srcstr", NodeDirection.INPUT, SignalType.STRING, 0f, 0.84f),
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.STRING, 1f, 0.50f),
      ),
  ),

  // --- MEMORY ---
  MEMORY_1BIT(
    displayName = "1-Bit Memory",
    shortLabel = "MEM",
    category = ComponentCategory.MEMORY,
    gridSpan = 2,
    description = "Permanent Universal memory: Save stores Val, Rel releases Out, Rst clears.",
    ports =
      listOf(
        PortSpec("val", "Val", NodeDirection.INPUT, SignalType.UNIVERSAL, 0f, 0.16f),
        PortSpec("save", "Sav", NodeDirection.INPUT, SignalType.BOOL, 0f, 0.39f),
        PortSpec("rst", "Rst", NodeDirection.INPUT, SignalType.BOOL, 0f, 0.61f),
        PortSpec("rel", "Rel", NodeDirection.INPUT, SignalType.BOOL, 0f, 0.84f),
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.UNIVERSAL, 1f, 0.50f),
      ),
  ),
  MEMORY_8BIT(
    displayName = "8-Bit Memory",
    shortLabel = "8MEM",
    category = ComponentCategory.MEMORY,
    gridSpan = 2,
    description = "Permanent 8-slot Universal memory (Addr 1–8): Set stores, Clr clears active Addr.",
    ports =
      listOf(
        PortSpec("addr", "Addr", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.22f),
        PortSpec("clr", "Clr", NodeDirection.INPUT, SignalType.BOOL, 0f, 0.50f),
        PortSpec("set", "Set", NodeDirection.INPUT, SignalType.UNIVERSAL, 0f, 0.78f),
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.UNIVERSAL, 1f, 0.50f),
      ),
  ),

  // --- COLOR ---
  RGB_SOURCE(
    displayName = "RGB Source",
    shortLabel = "RGB",
    category = ComponentCategory.COLOR,
    miniCategory = "Basic",
    gridSpan = 2,
    description = "Circular color picker that translates Hex into an RGB(R, G, B) output.",
    ports =
      listOf(
        PortSpec("out", "RGB", NodeDirection.OUTPUT, SignalType.RGB, 1f, 0.50f),
      ),
  ),
  HEX_ENCODER(
    displayName = "HEX Encoder",
    shortLabel = "HEX",
    category = ComponentCategory.COLOR,
    miniCategory = "Basic",
    gridSpan = 2,
    description = "Translates an incoming RGB(R, G, B) signal into a #RRGGBB Hex Color.",
    ports =
      listOf(
        PortSpec("in", "RGB", NodeDirection.INPUT, SignalType.RGB, 0f, 0.50f),
        PortSpec("out", "Hex", NodeDirection.OUTPUT, SignalType.HEX_COLOR, 1f, 0.50f),
      ),
  ),
  COLOR_MIXER(
    displayName = "Color Mixer",
    shortLabel = "MIX",
    category = ComponentCategory.COLOR,
    miniCategory = "Basic",
    gridSpan = 2,
    description = "Mixes two Hex or RGB colors and outputs both Hex (tag) and Color (RGB visual).",
    ports =
      listOf(
        PortSpec("a", "A", NodeDirection.INPUT, SignalType.HEX_COLOR, 0f, 0.30f, extraAcceptedTypes = setOf(SignalType.RGB)),
        PortSpec("b", "B", NodeDirection.INPUT, SignalType.HEX_COLOR, 0f, 0.70f, extraAcceptedTypes = setOf(SignalType.RGB)),
        PortSpec("hex", "Hex", NodeDirection.OUTPUT, SignalType.HEX_COLOR, 1f, 0.30f),
        PortSpec("color", "Clr", NodeDirection.OUTPUT, SignalType.RGB, 1f, 0.70f),
      ),
  ),
  HEX_PARSER(
    displayName = "Hex Parser",
    shortLabel = "HXP",
    category = ComponentCategory.COLOR,
    miniCategory = "Basic",
    gridSpan = 2,
    description = "Reads a Hex color and outputs R, G, B as separate letters (or 0–255 numerals).",
    ports =
      listOf(
        PortSpec("in", "Hex", NodeDirection.INPUT, SignalType.HEX_COLOR, 0f, 0.50f, extraAcceptedTypes = setOf(SignalType.RGB, SignalType.STRING)),
        PortSpec("r", "R", NodeDirection.OUTPUT, SignalType.UNIVERSAL, 1f, 0.22f),
        PortSpec("g", "G", NodeDirection.OUTPUT, SignalType.UNIVERSAL, 1f, 0.50f),
        PortSpec("b", "B", NodeDirection.OUTPUT, SignalType.UNIVERSAL, 1f, 0.78f),
      ),
  ),

  // --- VECTOR2: (Basic) ---
  VECTOR2_COMBINER(
    displayName = "Vector2 Combiner",
    shortLabel = "V2CMB",
    category = ComponentCategory.VECTOR2,
    miniCategory = "Basic",
    gridSpan = 2,
    description = "Combines X and Y Number inputs into a single (X, Y) Vector2 output.",
    ports =
      listOf(
        PortSpec("x", "X", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.30f),
        PortSpec("y", "Y", NodeDirection.INPUT, SignalType.NUMBER, 0f, 0.70f),
        PortSpec("out", "Vec", NodeDirection.OUTPUT, SignalType.VECTOR2, 1f, 0.50f),
      ),
  ),
  VECTOR2_SPLIT(
    displayName = "Vector2 Split",
    shortLabel = "V2SPL",
    category = ComponentCategory.VECTOR2,
    miniCategory = "Basic",
    gridSpan = 2,
    description = "Splits one Vector2 input into separate X and Y Number outputs.",
    ports =
      listOf(
        PortSpec("in", "Vec", NodeDirection.INPUT, SignalType.VECTOR2, 0f, 0.50f),
        PortSpec("x", "X", NodeDirection.OUTPUT, SignalType.NUMBER, 1f, 0.30f),
        PortSpec("y", "Y", NodeDirection.OUTPUT, SignalType.NUMBER, 1f, 0.70f),
      ),
  ),
  VECTOR2_DIST_DIAGONAL(
    displayName = "Distance (Diagonal)",
    shortLabel = "DST↗",
    category = ComponentCategory.VECTOR2,
    miniCategory = "Basic",
    gridSpan = 2,
    description = "Calculates Euclidean diagonal distance √((Bx-Ax)² + (By-Ay)²) between two Vector2 positions.",
    ports =
      listOf(
        PortSpec("a", "Pos A", NodeDirection.INPUT, SignalType.VECTOR2, 0f, 0.30f),
        PortSpec("b", "Pos B", NodeDirection.INPUT, SignalType.VECTOR2, 0f, 0.70f),
        PortSpec("out", "Dist", NodeDirection.OUTPUT, SignalType.NUMBER, 1f, 0.50f),
      ),
  ),
  VECTOR2_DIST_STRAIGHT(
    displayName = "Distance (Straight)",
    shortLabel = "DST┼",
    category = ComponentCategory.VECTOR2,
    miniCategory = "Basic",
    gridSpan = 2,
    description = "Calculates straight grid pathfinding distance |Bx-Ax| + |By-Ay| between two Vector2 positions.",
    ports =
      listOf(
        PortSpec("a", "Pos A", NodeDirection.INPUT, SignalType.VECTOR2, 0f, 0.30f),
        PortSpec("b", "Pos B", NodeDirection.INPUT, SignalType.VECTOR2, 0f, 0.70f),
        PortSpec("out", "Dist", NodeDirection.OUTPUT, SignalType.NUMBER, 1f, 0.50f),
      ),
  ),
  VECTOR2_NORMALIZE(
    displayName = "Normalize",
    shortLabel = "NORM",
    category = ComponentCategory.VECTOR2,
    miniCategory = "Basic",
    gridSpan = 2,
    description = "Outputs unit length (1 if non-zero Vector2, else 0) as a Number.",
    ports =
      listOf(
        PortSpec("in", "Vec", NodeDirection.INPUT, SignalType.VECTOR2, 0f, 0.50f),
        PortSpec("out", "Len", NodeDirection.OUTPUT, SignalType.NUMBER, 1f, 0.50f),
      ),
  ),
  VECTOR2_MAGNITUDE(
    displayName = "Magnitude",
    shortLabel = "MAG",
    category = ComponentCategory.VECTOR2,
    miniCategory = "Basic",
    gridSpan = 2,
    description = "Outputs the Number magnitude of the Vector2 input (max 3 decimals).",
    ports =
      listOf(
        PortSpec("in", "Vec", NodeDirection.INPUT, SignalType.VECTOR2, 0f, 0.50f),
        PortSpec("out", "Mag", NodeDirection.OUTPUT, SignalType.NUMBER, 1f, 0.50f),
      ),
  ),

  // --- SENSORS: (Sensory) ---
  TOUCHSCREEN(
    displayName = "Touchscreen (Screen)",
    shortLabel = "TSCR",
    category = ComponentCategory.SENSORS,
    miniCategory = "Sensory",
    gridSpan = 2,
    description = "Outputs tapped canvas coordinates (X, Y) anywhere on the screen as Vector2.",
    ports =
      listOf(
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.VECTOR2, 1f, 0.50f),
      ),
  ),
  TOUCHSCREEN_COMPONENT(
    displayName = "Touchscreen (Component)",
    shortLabel = "TPAD",
    category = ComponentCategory.SENSORS,
    miniCategory = "Sensory",
    gridSpan = 2,
    description = "Outputs tapped coordinates (X, Y) only when tapped directly inside this component.",
    ports =
      listOf(
        PortSpec("out", "Out", NodeDirection.OUTPUT, SignalType.VECTOR2, 1f, 0.50f),
      ),
  ),

  // --- UI ---
  UI_PLACER(
    displayName = "UI Placer",
    shortLabel = "UI",
    category = ComponentCategory.UI,
    gridSpan = 2,
    description = "Places an interactive HUD button on Grounds (with Holdable, Size, and Placement config) that outputs a Bool signal.",
    ports =
      listOf(
        PortSpec("out", "Rel", NodeDirection.OUTPUT, SignalType.BOOL, 1f, 0.50f),
      ),
  ),
  SCREEN_UI(
    displayName = "Screen UI",
    shortLabel = "SUI",
    category = ComponentCategory.UI,
    gridSpan = 2,
    description = "Places a live Grounds HUD readout displaying any Universal value with optional HEX/RGB color tint.",
    ports =
      listOf(
        PortSpec("value", "Val", NodeDirection.INPUT, SignalType.UNIVERSAL, 0f, 0.30f),
        PortSpec(
          "color",
          "Rgb/Hx",
          NodeDirection.INPUT,
          SignalType.HEX_COLOR,
          0f,
          0.70f,
          extraAcceptedTypes = setOf(SignalType.RGB),
        ),
      ),
  ),
}

data class ComponentConfig(
  val counterStep: Double = 1.0,
  val counterDefault: Double = 0.0,
  val buttonToggleable: Boolean = false,
  val dualButtonAToggleable: Boolean = false,
  val dualButtonBToggleable: Boolean = false,
  val customDisplayText: String = "",
  val screen8x8ColorArgb: Long = 0xFFFFFFFFL,
  val screen8x8KeepTrail: Boolean = true,
  val screen8x8Resolution: Int = 8,
  val screen8x8UseVector2Input: Boolean = false,
  val roundDecimals: Int = 0,
  val constA: Double = 0.0,
  val constB: Double = 0.0,
  val constIn: Double = 0.0,
  val constVecBX: Double = 0.0,
  val constVecBY: Double = 0.0,
  val constStrA: String = "",
  val constStrB: String = "",
  val constStrIn: String = "",
  val constantMode: ConstantMode = ConstantMode.UNDEFINED,
  val constantNumber: Double = 0.0,
  val constantString: String = "",
  val constantBool: Boolean = false,
  val constantVecX: Double = 0.0,
  val constantVecY: Double = 0.0,
  val constantHexColor: String = "#FF9100",
  val constantRgbR: Int = 56,
  val constantRgbG: Int = 189,
  val constantRgbB: Int = 248,
  val memoryDefaultMode: ConstantMode = ConstantMode.UNDEFINED,
  val memoryDefaultNumber: Double = 0.0,
  val memoryDefaultString: String = "",
  val memoryDefaultBool: Boolean = false,
  val memoryDefaultVecX: Double = 0.0,
  val memoryDefaultVecY: Double = 0.0,
  val memoryDefaultHexColor: String = "#FF9100",
  val memoryDefaultRgbR: Int = 56,
  val memoryDefaultRgbG: Int = 189,
  val memoryDefaultRgbB: Int = 248,
  val memory8Address: Int = 1,
  val rgbSourceHex: String = "#38BDF8",
  val hexEncoderR: Int = 255,
  val hexEncoderG: Int = 145,
  val hexEncoderB: Int = 0,
  val hexParserAsNumeral: Boolean = false,
  val lampDefaultHex: String = "#FF9100",
  val uiPlacerToggleable: Boolean = false,
  val uiPlacerHoldable: Boolean = true,
  val uiPlacerSize: Double = 64.0,
  val uiPlacerX: Float = 0.80f,
  val uiPlacerY: Float = 0.65f,
  val uiPlacerWidthDp: Float = 76f,
  val uiPlacerHeightDp: Float = 56f,
  val uiPlacerLabel: String = "ACT",
  val screenUiDefaultHex: String = "#38BDF8",
) {
  fun memoryDefaultSignal(): SignalValue =
    when (memoryDefaultMode) {
      ConstantMode.UNDEFINED -> SignalValue.Unconnected
      ConstantMode.NUMBER -> SignalValue.NumberVal(memoryDefaultNumber)
      ConstantMode.STRING -> SignalValue.StringVal(memoryDefaultString)
      ConstantMode.BOOL -> SignalValue.BoolVal(memoryDefaultBool)
      ConstantMode.VECTOR2 ->
        SignalValue.Vector2Val(roundMax3Decimals(memoryDefaultVecX), roundMax3Decimals(memoryDefaultVecY))
      ConstantMode.HEX_COLOR -> SignalValue.HexColorVal(normalizeHexColor(memoryDefaultHexColor))
      ConstantMode.RGB ->
        SignalValue.RgbVal(
          memoryDefaultRgbR.coerceIn(0, 255),
          memoryDefaultRgbG.coerceIn(0, 255),
          memoryDefaultRgbB.coerceIn(0, 255),
        )
    }

  fun constNumberForPort(portId: String): Double =
    when (portId) {
      "a", "ind", "ind1", "x", "min" -> constA
      "b", "ind2", "y", "max" -> constB
      "in", "action", "val" -> constIn
      "addr" -> memory8Address.coerceIn(1, 8).toDouble()
      else -> 0.0
    }

  fun constStringForPort(type: ComponentType, portId: String): String =
    when {
      portId == "a" -> constStrA
      portId == "b" -> constStrB
      portId == "srcstr" -> constStrIn
      type == ComponentType.STRING_INSERT && portId == "str" -> constStrA
      portId == "in" || portId == "str" -> constStrIn
      else -> ""
    }
}

data class ComponentRuntime(
  val outputs: Map<String, SignalValue> = emptyMap(),
  val inputs: Map<String, SignalValue> = emptyMap(),
  val counterValue: Double = 0.0,
  val prevIncSignal: Boolean = false,
  val prevEdgeInput: Boolean = false,
  val edgePulseActive: Boolean = false,
  val edgePulseUntilMs: Long = 0L,
  val edgeFlashUntilMs: Long = 0L,
  val buttonActive: Boolean = false,
  val buttonPulseUntilMs: Long = 0L,
  val dualActiveA: Boolean = false,
  val dualPulseUntilAMs: Long = 0L,
  val dualActiveB: Boolean = false,
  val dualPulseUntilBMs: Long = 0L,
  val litPixels: Set<Pair<Int, Int>> = emptySet(),
  val savedMemoryValue: SignalValue = SignalValue.Unconnected,
  val releasedMemoryValue: SignalValue = SignalValue.Unconnected,
  val memory8Slots: Map<Int, SignalValue> = emptyMap(),
  val touchX: Double = 0.0,
  val touchY: Double = 0.0,
  val divideByZero: Boolean = false,
  val uiButtonActive: Boolean = false,
  val vehicleInputSignal: SignalValue = SignalValue.Unconnected,
  val vehicleBoundSignalType: SignalType? = null,
)

data class CircuitComponent(
  val id: String = UUID.randomUUID().toString(),
  val type: ComponentType,
  val gridX: Int,
  val gridY: Int,
  val rotationSteps: Int = 0, // 0, 1 (90°), 2 (180°), 3 (270°)
  val config: ComponentConfig = ComponentConfig(),
  val runtime: ComponentRuntime = ComponentRuntime(),
  val connectionTag: String = "",
) {
  val span: Int
    get() = type.gridSpan

  val isSourceBridge: Boolean
    get() = type == ComponentType.SOURCE_INPUT || type == ComponentType.SOURCE_OUTPUT

  fun effectivePorts(): List<PortSpec> =
    when {
      type == ComponentType.SCREEN_8X8 && config.screen8x8UseVector2Input ->
        listOf(
          PortSpec("vec", "Vec", NodeDirection.INPUT, SignalType.VECTOR2, 0f, 0.30f),
          PortSpec(
            "color",
            "Rgb/Hx",
            NodeDirection.INPUT,
            SignalType.HEX_COLOR,
            0f,
            0.70f,
            extraAcceptedTypes = setOf(SignalType.RGB),
          ),
        )
      (type == ComponentType.SOURCE_INPUT || type == ComponentType.SOURCE_OUTPUT) &&
        runtime.vehicleBoundSignalType != null -> {
        val boundType = runtime.vehicleBoundSignalType
        type.ports.map { port ->
          port.copy(signalType = boundType)
        }
      }
      else -> type.ports
    }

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

fun roundMax3Decimals(value: Double): Double {
  if (value.isNaN() || value.isInfinite()) return value
  if (kotlin.math.abs(value) >= 1e11) return value
  val rounded = kotlin.math.round(value * 1000.0) / 1000.0
  return if (kotlin.math.abs(rounded) < 1e-9) 0.0 else rounded
}

fun formatNumberClean(value: Double): String {
  if (value.isNaN() || value.isInfinite()) return "ERR"
  val normalized = roundMax3Decimals(value)
  val roundedLong = normalized.toLong()
  return if (kotlin.math.abs(normalized - roundedLong.toDouble()) < 1e-6) {
    roundedLong.toString()
  } else {
    String.format(java.util.Locale.US, "%.3f", normalized).trimEnd('0').trimEnd('.')
  }
}

fun SignalValue.formatShort(): String =
  when (this) {
    is SignalValue.BoolVal -> if (value) "TRUE" else "FALSE"
    is SignalValue.NumberVal -> formatNumberClean(value)
    is SignalValue.StringVal -> "\"$value\""
    is SignalValue.Vector2Val -> "(${formatNumberClean(x)}, ${formatNumberClean(y)})"
    is SignalValue.RgbVal -> "RGB(${r.coerceIn(0, 255)},${g.coerceIn(0, 255)},${b.coerceIn(0, 255)})"
    is SignalValue.HexColorVal -> normalizeHexColor(hex)
    SignalValue.Unconnected -> "--"
  }

fun isValidHexColor(raw: String): Boolean {
  val cleaned = raw.trim().removePrefix("#")
  if (cleaned.length != 6 && cleaned.length != 3) return false
  return cleaned.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }
}

fun normalizeHexColor(raw: String, fallback: String = "#FF9100"): String {
  val cleaned = raw.trim().removePrefix("#").uppercase(java.util.Locale.US)
  val expanded =
    when {
      cleaned.length == 6 && cleaned.all { it in '0'..'9' || it in 'A'..'F' } -> cleaned
      cleaned.length == 3 && cleaned.all { it in '0'..'9' || it in 'A'..'F' } ->
        buildString {
          for (ch in cleaned) {
            append(ch)
            append(ch)
          }
        }
      else -> return fallback
    }
  return "#$expanded"
}

fun parseHexToRgb(hex: String): Triple<Int, Int, Int>? {
  val norm = normalizeHexColor(hex, fallback = "")
  if (norm.length != 7) return null
  val r = norm.substring(1, 3).toIntOrNull(16) ?: return null
  val g = norm.substring(3, 5).toIntOrNull(16) ?: return null
  val b = norm.substring(5, 7).toIntOrNull(16) ?: return null
  return Triple(r, g, b)
}

fun rgbToHex(r: Int, g: Int, b: Int): String =
  String.format(
    java.util.Locale.US,
    "#%02X%02X%02X",
    r.coerceIn(0, 255),
    g.coerceIn(0, 255),
    b.coerceIn(0, 255),
  )

fun hexToComposeColor(hex: String, fallback: Color = NodeBoolOrange): Color {
  val rgb = parseHexToRgb(hex) ?: return fallback
  return Color(red = rgb.first / 255f, green = rgb.second / 255f, blue = rgb.third / 255f, alpha = 1f)
}

fun hexToHsv(hex: String): Triple<Float, Float, Float> {
  val (ri, gi, bi) = parseHexToRgb(hex) ?: return Triple(0f, 1f, 1f)
  val r = ri / 255f
  val g = gi / 255f
  val b = bi / 255f
  val max = maxOf(r, g, b)
  val min = minOf(r, g, b)
  val delta = max - min
  val h =
    when {
      delta < 1e-5f -> 0f
      max == r -> 60f * (((g - b) / delta) % 6f)
      max == g -> 60f * (((b - r) / delta) + 2f)
      else -> 60f * (((r - g) / delta) + 4f)
    }.let { if (it < 0f) it + 360f else it }
  val s = if (max < 1e-5f) 0f else delta / max
  return Triple(h, s.coerceIn(0f, 1f), max.coerceIn(0f, 1f))
}

fun hsvToHex(hueDeg: Float, sat: Float, value: Float): String {
  val h = ((hueDeg % 360f) + 360f) % 360f
  val s = sat.coerceIn(0f, 1f)
  val v = value.coerceIn(0f, 1f)
  val c = v * s
  val x = c * (1f - kotlin.math.abs((h / 60f) % 2f - 1f))
  val m = v - c
  val (rp, gp, bp) =
    when {
      h < 60f -> Triple(c, x, 0f)
      h < 120f -> Triple(x, c, 0f)
      h < 180f -> Triple(0f, c, x)
      h < 240f -> Triple(0f, x, c)
      h < 300f -> Triple(x, 0f, c)
      else -> Triple(c, 0f, x)
    }
  val r = kotlin.math.round((rp + m) * 255f).toInt().coerceIn(0, 255)
  val g = kotlin.math.round((gp + m) * 255f).toInt().coerceIn(0, 255)
  val b = kotlin.math.round((bp + m) * 255f).toInt().coerceIn(0, 255)
  return rgbToHex(r, g, b)
}

fun parseClipboardToHex(clip: String): String? {
  val trimmed = clip.trim()
  if (trimmed.isEmpty()) return null
  if (isValidHexColor(trimmed)) {
    return normalizeHexColor(trimmed)
  }
  val nums =
    Regex("-?\\d+")
      .findAll(trimmed)
      .mapNotNull { it.value.toIntOrNull() }
      .toList()
  if (nums.size >= 3) {
    return rgbToHex(nums[0], nums[1], nums[2])
  }
  return null
}

fun resolveHexSignalColor(signal: SignalValue?): Color? =
  when (signal) {
    is SignalValue.HexColorVal -> hexToComposeColor(signal.hex)
    is SignalValue.StringVal -> if (isValidHexColor(signal.value)) hexToComposeColor(signal.value) else null
    is SignalValue.RgbVal -> {
      val c = signal.clamped()
      Color(red = c.r / 255f, green = c.g / 255f, blue = c.b / 255f, alpha = 1f)
    }
    else -> null
  }

fun generateUniqueConnectionTag(
  existingTags: Set<String>,
  @Suppress("UNUSED_PARAMETER")
  random: kotlin.random.Random = kotlin.random.Random,
): String {
  for (n in 1..999) {
    val candidate = String.format(java.util.Locale.US, "%03d", n)
    if (candidate !in existingTags) return candidate
  }
  var overflow = 1000
  while (true) {
    val candidate = overflow.toString()
    if (candidate !in existingTags) return candidate
    overflow++
  }
}
