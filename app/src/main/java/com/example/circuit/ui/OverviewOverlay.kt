package com.example.circuit.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Monitor
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.circuit.model.CircuitComponent
import com.example.circuit.model.ComponentType
import com.example.circuit.model.ConstantMode
import com.example.circuit.model.NodeDirection
import com.example.circuit.model.SignalType
import com.example.circuit.model.SignalValue
import com.example.circuit.model.Wire
import com.example.circuit.model.formatNumberClean
import com.example.circuit.model.formatShort
import com.example.circuit.model.hexToComposeColor
import com.example.circuit.model.normalizeHexColor
import com.example.circuit.model.resolveHexSignalColor
import com.example.circuit.model.rgbToHex
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.ActionConfirmGreen
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.BorderActive
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NodeBoolOrange
import com.example.ui.theme.NodeHexOrange
import com.example.ui.theme.NodeNumberGreen
import com.example.ui.theme.NodeRgbCyan
import com.example.ui.theme.NodeStringAmber
import com.example.ui.theme.NodeUniversalWhite
import com.example.ui.theme.NodeVectorPurple
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfacePanel
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.round
import kotlin.math.sin

data class OverviewPortStat(
  val portLabel: String,
  val valueText: String,
  val isWired: Boolean = false,
  val literalColor: Color? = null,
  val literalHex: String? = null,
)

data class ComponentBackendOverview(
  val functionSummary: String,
  val inputsSummary: String,
  val outputsSummary: String,
  val fallbacksSummary: String,
  val stateSummary: String,
  val inputStats: List<OverviewPortStat> = emptyList(),
  val outputStats: List<OverviewPortStat> = emptyList(),
)

private fun signalLiteralColor(sig: SignalValue): Color? =
  when (sig) {
    is SignalValue.HexColorVal -> hexToComposeColor(sig.hex, NodeHexOrange)
    is SignalValue.RgbVal -> sig.clamped().let { Color(it.r / 255f, it.g / 255f, it.b / 255f, 1f) }
    else -> null
  }

private fun signalLiteralHex(sig: SignalValue): String? =
  when (sig) {
    is SignalValue.HexColorVal -> normalizeHexColor(sig.hex)
    else -> null
  }

fun describeComponentBackend(
  comp: CircuitComponent,
  wires: List<Wire>,
): ComponentBackendOverview {
  val effective = comp.effectivePorts()
  val inPorts = effective.filter { it.direction == NodeDirection.INPUT }
  val outPorts = effective.filter { it.direction == NodeDirection.OUTPUT }
  val wiredInputs = wires.filter { it.toComponentId == comp.id }.associateBy { it.toPortId }

  val inputStats =
    inPorts.map { p ->
      val isWired = wiredInputs.containsKey(p.id)
      val sig = comp.runtime.inputs[p.id] ?: SignalValue.Unconnected
      if (isWired) {
        OverviewPortStat(
          portLabel = p.label,
          valueText = sig.formatShort(),
          isWired = true,
          literalColor = signalLiteralColor(sig),
          literalHex = signalLiteralHex(sig),
        )
      } else {
        var litColor: Color? = null
        var litHex: String? = null
        val fallbackVal =
          when {
            p.signalType == SignalType.NUMBER && comp.type != ComponentType.SCREEN_8X8 ->
              formatNumberClean(comp.config.constNumberForPort(p.id))
            p.signalType == SignalType.STRING -> {
              val s = comp.config.constStringForPort(comp.type, p.id)
              if (s.isNotEmpty()) "\"$s\"" else "--"
            }
            p.signalType == SignalType.VECTOR2 -> {
              val (vx, vy) =
                if (p.id == "b" &&
                  (comp.type == ComponentType.VECTOR2_DIST_DIAGONAL ||
                    comp.type == ComponentType.VECTOR2_DIST_STRAIGHT)
                ) {
                  comp.config.constVecBX to comp.config.constVecBY
                } else {
                  comp.config.constA to comp.config.constB
                }
              if (vx != 0.0 || vy != 0.0) {
                "(${formatNumberClean(vx)},${formatNumberClean(vy)})"
              } else {
                "--"
              }
            }
            p.signalType == SignalType.HEX_COLOR && comp.type == ComponentType.LAMP -> {
              val hx = normalizeHexColor(comp.config.lampDefaultHex)
              litHex = hx
              litColor = hexToComposeColor(hx, NodeHexOrange)
              hx
            }
            p.signalType == SignalType.HEX_COLOR && comp.type == ComponentType.SCREEN_8X8 -> {
              val argb = comp.config.screen8x8ColorArgb
              val hx =
                rgbToHex(
                  ((argb shr 16) and 0xFF).toInt(),
                  ((argb shr 8) and 0xFF).toInt(),
                  (argb and 0xFF).toInt(),
                )
              litHex = hx
              litColor = Color(argb)
              hx
            }
            p.signalType == SignalType.RGB && comp.type == ComponentType.HEX_ENCODER -> {
              val r = comp.config.hexEncoderR.coerceIn(0, 255)
              val g = comp.config.hexEncoderG.coerceIn(0, 255)
              val b = comp.config.hexEncoderB.coerceIn(0, 255)
              litColor = Color(r / 255f, g / 255f, b / 255f, 1f)
              "RGB($r,$g,$b)"
            }
            else -> "--"
          }
        OverviewPortStat(
          portLabel = p.label,
          valueText = fallbackVal,
          isWired = false,
          literalColor = litColor,
          literalHex = litHex,
        )
      }
    }

  val inputsSummary =
    if (inPorts.isEmpty()) {
      "None"
    } else {
      inPorts.zip(inputStats).joinToString(" | ") { (p, stat) ->
        val tag = if (stat.isWired) "wired" else "fb"
        val typeTag =
          if (p.extraAcceptedTypes.contains(SignalType.RGB)) {
            "Rgb/Hx"
          } else {
            p.signalType.displayName
          }
        "${p.label}($typeTag)[$tag]:${stat.valueText}"
      }
    }

  val outputStats =
    if (outPorts.isNotEmpty()) {
      outPorts.map { p ->
        val sig = comp.runtime.outputs[p.id] ?: SignalValue.Unconnected
        val litColor = signalLiteralColor(sig)
        val litHex = signalLiteralHex(sig)
        OverviewPortStat(
          portLabel = p.label,
          valueText = sig.formatShort(),
          isWired = true,
          literalColor = litColor,
          literalHex = litHex,
        )
      }
    } else {
      when (comp.type) {
        ComponentType.SCREEN -> {
          val wiredIn = wiredInputs.containsKey("in")
          val sig = comp.runtime.inputs["in"] ?: SignalValue.Unconnected
          val colorSig = comp.runtime.inputs["color"] ?: SignalValue.Unconnected
          val text =
            if (wiredIn) sig.formatShort()
            else if (comp.config.customDisplayText.isNotEmpty()) "\"${comp.config.customDisplayText}\""
            else "IDLE"
          listOf(
            OverviewPortStat(
              portLabel = "Display",
              valueText = text,
              isWired = wiredIn,
              literalColor = signalLiteralColor(colorSig) ?: signalLiteralColor(sig),
              literalHex = signalLiteralHex(colorSig) ?: signalLiteralHex(sig),
            ),
          )
        }
        ComponentType.SCREEN_8X8 -> {
          val colorSig = comp.runtime.inputs["color"] ?: SignalValue.Unconnected
          val argb = comp.config.screen8x8ColorArgb
          val fallbackColor = Color(argb)
          val fallbackHex =
            rgbToHex(
              ((argb shr 16) and 0xFF).toInt(),
              ((argb shr 8) and 0xFF).toInt(),
              (argb and 0xFF).toInt(),
            )
          listOf(
            OverviewPortStat(
              portLabel = "Matrix",
              valueText = "${comp.config.screen8x8Resolution}x (${comp.runtime.litPixels.size}px)",
              isWired = wiredInputs.isNotEmpty(),
              literalColor = signalLiteralColor(colorSig) ?: fallbackColor,
              literalHex =
                if (colorSig is SignalValue.RgbVal) null
                else signalLiteralHex(colorSig) ?: fallbackHex,
            ),
          )
        }
        ComponentType.LAMP -> {
          val on = (comp.runtime.inputs["in"] as? SignalValue.BoolVal)?.value == true
          val colorSig = comp.runtime.inputs["color"] ?: SignalValue.Unconnected
          val fallbackHex = normalizeHexColor(comp.config.lampDefaultHex)
          val litHex =
            if (colorSig is SignalValue.RgbVal) null
            else signalLiteralHex(colorSig) ?: fallbackHex
          val litColor = signalLiteralColor(colorSig) ?: hexToComposeColor(fallbackHex, NodeHexOrange)
          listOf(
            OverviewPortStat(
              portLabel = "Lamp",
              valueText = if (on) "ON" else "OFF",
              isWired = wiredInputs.isNotEmpty(),
              literalColor = litColor,
              literalHex = litHex,
            ),
          )
        }
        else -> emptyList()
      }
    }

  val outputsSummary =
    if (outPorts.isEmpty()) {
      "Visual Display"
    } else {
      outPorts.joinToString(" | ") { p ->
        val outVal = (comp.runtime.outputs[p.id] ?: SignalValue.Unconnected).formatShort()
        "${p.label}(${p.signalType.displayName}):$outVal"
      }
    }

  val functionSummary =
    when (comp.type) {
      ComponentType.SCREEN -> "Render live Uni signal or custom text tinted by Rgb/Hx"
      ComponentType.SCREEN_UI -> "Grounds HUD card displaying Uni value tinted by Rgb/Hx"
      ComponentType.SCREEN_8X8 ->
        if (comp.config.screen8x8UseVector2Input) {
          "Plot pixel(floor(Vec.x), floor(Vec.y)) on ${comp.config.screen8x8Resolution}x grid with Rgb/Hx tint"
        } else {
          "Plot pixel(floor(X), floor(Y)) on ${comp.config.screen8x8Resolution}x grid with Rgb/Hx tint"
        }
      ComponentType.LAMP -> "Glows on Bool=TRUE using Rgb/Hx Color (or default Hex)"
      ComponentType.ADD -> "Out = A + B"
      ComponentType.SUBTRACT -> "Out = A - B"
      ComponentType.DIVIDE -> "Out = A ÷ B (ERR on B=0)"
      ComponentType.MULTIPLY -> "Out = A × B"
      ComponentType.MODULO -> "Out = A % B (ERR on B=0)"
      ComponentType.POWER -> "Out = A ^ B"
      ComponentType.ABSOLUTE -> "Out = |In|"
      ComponentType.NEGATE -> "Out = -In"
      ComponentType.COUNTER -> "+1 rising edge -> Out+=Step; Rst -> Default"
      ComponentType.ROUND -> "Out = round(In, ${comp.config.roundDecimals} dec)"
      ComponentType.FLOOR -> "Out = floor(In)"
      ComponentType.CEILING -> "Out = ceil(In)"
      ComponentType.MIN -> "Out = min(A, B)"
      ComponentType.MAX -> "Out = max(A, B)"
      ComponentType.AND -> "Out = A && B"
      ComponentType.OR -> "Out = A || B"
      ComponentType.NAND -> "Out = !(A && B)"
      ComponentType.NOR -> "Out = !(A || B)"
      ComponentType.NOT -> "Out = !In"
      ComponentType.XOR -> "Out = (A != B)"
      ComponentType.XNOR -> "Out = (A == B)"
      ComponentType.MUX -> "Out = Action ? True : False"
      ComponentType.MUX_4 -> "Out = In[clamp(round(Act),1..4)]"
      ComponentType.MUX_6 -> "Out = In[clamp(round(Act),1..6)]"
      ComponentType.EQUAL -> "Out = (A == B)"
      ComponentType.GREATER_THAN -> "Out = (A > B)"
      ComponentType.LESS_THAN -> "Out = (A < B)"
      ComponentType.GREATER_OR_EQUAL -> "Out = (A >= B)"
      ComponentType.LESS_OR_EQUAL -> "Out = (A <= B)"
      ComponentType.CLAMP -> "Out = clamp(Val, min(Min,Max), max(Min,Max))"
      ComponentType.BUTTON -> if (comp.config.buttonToggleable) "Toggle Bool ON/OFF" else "400ms Bool Pulse"
      ComponentType.DUAL_BUTTON -> "Dual independent Bool outputs A & B"
      ComponentType.SIGNAL_EDGE -> "Rising Bool edge -> 220ms pulse"
      ComponentType.CONSTANT -> "Constant Uni source (${comp.config.constantMode.displayName})"
      ComponentType.STRING_CONCAT -> "Out = A + B"
      ComponentType.STRING_COMPARE_BOOL -> "Out = (A == B) -> Bool"
      ComponentType.STRING_COMPARE_STR -> "Pass A if A == B else --"
      ComponentType.STRING_LENGTH -> "Out = length(A)"
      ComponentType.STRING_REVERSE -> "Out = reverse(A)"
      ComponentType.STRING_SPLIT -> "Out = Str[Ind] (1-based)"
      ComponentType.STRING_SUBSTRING -> "Out = Str[ind1..ind2] (1-based)"
      ComponentType.STRING_LOWERCASE -> "Out = lowercase(Str)"
      ComponentType.STRING_UPPERCASE -> "Out = UPPERCASE(Str)"
      ComponentType.STRING_INSERT -> "Insert Str into Srcstr between Ind1..Ind2"
      ComponentType.MEMORY_1BIT -> "Sav->Store | Rel->Latch Out | Rst->Default"
      ComponentType.MEMORY_8BIT -> "Addr(1..8) | Set->Store | Clr->Clear Slot"
      ComponentType.RGB_SOURCE -> "Wheel Hex -> RGB(R, G, B) output"
      ComponentType.HEX_ENCODER -> "RGB(R, G, B) -> #RRGGBB Hex Color"
      ComponentType.COLOR_MIXER -> "Mix A & B -> Hex + RGB blended color"
      ComponentType.HEX_PARSER -> "Hex -> R, G, B (${if (comp.config.hexParserAsNumeral) "0–255 Num" else "2-char Hex"})"
      ComponentType.VECTOR2_COMBINER -> "Out = Vector2(X, Y)"
      ComponentType.VECTOR2_SPLIT -> "X = Vec.x, Y = Vec.y"
      ComponentType.VECTOR2_DIST_DIAGONAL -> "Out = hypot(Bx - Ax, By - Ay) = √(ΔX²+ΔY²)"
      ComponentType.VECTOR2_DIST_STRAIGHT -> "Out = |Bx - Ax| + |By - Ay| (grid path)"
      ComponentType.VECTOR2_NORMALIZE -> "Out = 1 if |Vec|>0 else 0"
      ComponentType.VECTOR2_MAGNITUDE -> "Out = √(X²+Y²) magnitude"
      ComponentType.TOUCHSCREEN -> "Screen tap (wx, wy) -> Vector2"
      ComponentType.TOUCHSCREEN_COMPONENT -> "Component-only tap (wx, wy) -> Vector2"
      ComponentType.UI_PLACER -> "On-screen Grounds HUD button (${comp.config.uiPlacerLabel}) -> Bool"
      ComponentType.SOURCE_INPUT -> "Vehicle telemetry (#${comp.connectionTag.ifBlank { "---" }}) -> Out (${comp.runtime.vehicleBoundSignalType?.displayName ?: "Uni"})"
      ComponentType.SOURCE_OUTPUT -> "Logics In -> Vehicle Content (#${comp.connectionTag.ifBlank { "---" }}, ${comp.runtime.vehicleBoundSignalType?.displayName ?: "Uni"})"
    }

  val fallbacksList = buildList {
    when (comp.type) {
      ComponentType.UI_PLACER -> {
        add("Mode=${if (comp.config.uiPlacerToggleable) "Toggle" else "Hold"}")
        add("HUD=(${comp.config.uiPlacerWidthDp.toInt()}x${comp.config.uiPlacerHeightDp.toInt()})")
      }
      ComponentType.SCREEN ->
        if (comp.config.customDisplayText.isNotEmpty()) add("Text=\"${comp.config.customDisplayText}\"")
      ComponentType.SCREEN_8X8 -> {
        add("Res=${comp.config.screen8x8Resolution}x")
        add("Trail=${if (comp.config.screen8x8KeepTrail) "ON" else "OFF"}")
        add("Vec2In=${if (comp.config.screen8x8UseVector2Input) "TRUE" else "FALSE"}")
      }
      ComponentType.LAMP -> add("Hex=${normalizeHexColor(comp.config.lampDefaultHex)}")
      ComponentType.COUNTER -> {
        add("Step=${formatNumberClean(comp.config.counterStep)}")
        add("Def=${formatNumberClean(comp.config.counterDefault)}")
      }
      ComponentType.ROUND -> {
        add("Dec=${comp.config.roundDecimals}")
        add("In=${formatNumberClean(comp.config.constIn)}")
      }
      ComponentType.ABSOLUTE,
      ComponentType.NEGATE,
      ComponentType.FLOOR,
      ComponentType.CEILING -> add("In=${formatNumberClean(comp.config.constIn)}")
      ComponentType.MUX_4,
      ComponentType.MUX_6 -> add("Act=${formatNumberClean(comp.config.constIn)}")
      ComponentType.ADD,
      ComponentType.SUBTRACT,
      ComponentType.DIVIDE,
      ComponentType.MULTIPLY,
      ComponentType.MODULO,
      ComponentType.POWER,
      ComponentType.MIN,
      ComponentType.MAX,
      ComponentType.EQUAL,
      ComponentType.GREATER_THAN,
      ComponentType.LESS_THAN,
      ComponentType.GREATER_OR_EQUAL,
      ComponentType.LESS_OR_EQUAL -> {
        add("A=${formatNumberClean(comp.config.constA)}")
        add("B=${formatNumberClean(comp.config.constB)}")
      }
      ComponentType.CLAMP -> {
        add("Val=${formatNumberClean(comp.config.constIn)}")
        add("Min=${formatNumberClean(comp.config.constA)}")
        add("Max=${formatNumberClean(comp.config.constB)}")
      }
      ComponentType.CONSTANT ->
        when (comp.config.constantMode) {
          ConstantMode.UNDEFINED -> add("Mode=UNDEF")
          ConstantMode.NUMBER -> add("Val=${formatNumberClean(comp.config.constantNumber)}")
          ConstantMode.STRING -> add("Str=\"${comp.config.constantString}\"")
          ConstantMode.BOOL -> add("Bool=${comp.config.constantBool}")
          ConstantMode.VECTOR2 -> add("Vec2=(${formatNumberClean(comp.config.constantVecX)},${formatNumberClean(comp.config.constantVecY)})")
          ConstantMode.RGB ->
            add("RGB=(${comp.config.constantRgbR},${comp.config.constantRgbG},${comp.config.constantRgbB})")
          ConstantMode.HEX_COLOR -> add("Hex=${normalizeHexColor(comp.config.constantHexColor)}")
        }
      ComponentType.MEMORY_1BIT -> add("Def=${comp.config.memoryDefaultSignal().formatShort()}")
      ComponentType.MEMORY_8BIT -> add("Addr=${comp.config.memory8Address.coerceIn(1, 8)}")
      ComponentType.RGB_SOURCE -> add("Hex=${normalizeHexColor(comp.config.rgbSourceHex, "#38BDF8")}")
      ComponentType.HEX_ENCODER ->
        add("RGB=(${comp.config.hexEncoderR},${comp.config.hexEncoderG},${comp.config.hexEncoderB})")
      ComponentType.HEX_PARSER ->
        add("Numeral=${if (comp.config.hexParserAsNumeral) "TRUE" else "FALSE"}")
      ComponentType.STRING_CONCAT,
      ComponentType.STRING_COMPARE_BOOL,
      ComponentType.STRING_COMPARE_STR -> {
        add("A=\"${comp.config.constStrA}\"")
        add("B=\"${comp.config.constStrB}\"")
      }
      ComponentType.STRING_LENGTH,
      ComponentType.STRING_REVERSE,
      ComponentType.STRING_LOWERCASE,
      ComponentType.STRING_UPPERCASE -> add("Str=\"${comp.config.constStrIn}\"")
      ComponentType.STRING_SPLIT -> {
        add("Ind=${formatNumberClean(comp.config.constA)}")
        add("Str=\"${comp.config.constStrIn}\"")
      }
      ComponentType.STRING_SUBSTRING -> {
        add("i1=${formatNumberClean(comp.config.constA)}")
        add("i2=${formatNumberClean(comp.config.constB)}")
        add("Str=\"${comp.config.constStrIn}\"")
      }
      ComponentType.STRING_INSERT -> {
        add("i1=${formatNumberClean(comp.config.constA)}")
        add("i2=${formatNumberClean(comp.config.constB)}")
        add("Str=\"${comp.config.constStrA}\"")
        add("Src=\"${comp.config.constStrIn}\"")
      }
      ComponentType.VECTOR2_COMBINER,
      ComponentType.VECTOR2_SPLIT,
      ComponentType.VECTOR2_NORMALIZE,
      ComponentType.VECTOR2_MAGNITUDE -> {
        add("X=${formatNumberClean(comp.config.constA)}")
        add("Y=${formatNumberClean(comp.config.constB)}")
      }
      ComponentType.VECTOR2_DIST_DIAGONAL,
      ComponentType.VECTOR2_DIST_STRAIGHT -> {
        add("A=(${formatNumberClean(comp.config.constA)},${formatNumberClean(comp.config.constB)})")
        add("B=(${formatNumberClean(comp.config.constVecBX)},${formatNumberClean(comp.config.constVecBY)})")
      }
      ComponentType.BUTTON -> add("Toggle=${comp.config.buttonToggleable}")
      ComponentType.DUAL_BUTTON ->
        add("Tgl(A=${comp.config.dualButtonAToggleable},B=${comp.config.dualButtonBToggleable})")
      else -> Unit
    }
  }

  val stateSummary =
    when (comp.type) {
      ComponentType.SCREEN_8X8 ->
        "Res=${comp.config.screen8x8Resolution}x | Lit=${comp.runtime.litPixels.size}px"
      ComponentType.LAMP -> {
        val on = (comp.runtime.inputs["in"] as? SignalValue.BoolVal)?.value == true
        val hex =
          when (val colorIn = comp.runtime.inputs["color"]) {
            is SignalValue.HexColorVal -> normalizeHexColor(colorIn.hex)
            is SignalValue.RgbVal -> {
              val c = colorIn.clamped()
              rgbToHex(c.r, c.g, c.b)
            }
            else -> normalizeHexColor(comp.config.lampDefaultHex)
          }
        "${if (on) "LIT" else "OFF"} | $hex"
      }
      ComponentType.MEMORY_1BIT ->
        "Saved=${comp.runtime.savedMemoryValue.formatShort()} | Rel=${comp.runtime.releasedMemoryValue.formatShort()}"
      ComponentType.MEMORY_8BIT -> {
        val curAddr =
          round((comp.runtime.inputs["addr"] as? SignalValue.NumberVal)?.value ?: comp.config.memory8Address.toDouble())
            .toInt()
            .coerceIn(1, 8)
        "Slot#$curAddr | Used=${comp.runtime.memory8Slots.size}/8 | Out=${(comp.runtime.outputs["out"] ?: SignalValue.Unconnected).formatShort()}"
      }
      ComponentType.COUNTER ->
        "Count=${formatNumberClean(comp.runtime.counterValue)}"
      ComponentType.TOUCHSCREEN,
      ComponentType.TOUCHSCREEN_COMPONENT ->
        "Tap=(${formatNumberClean(comp.runtime.touchX)},${formatNumberClean(comp.runtime.touchY)})"
      ComponentType.SOURCE_INPUT ->
        "#${comp.connectionTag.ifBlank { "---" }} | VehIn=${comp.runtime.vehicleInputSignal.formatShort()}"
      ComponentType.SOURCE_OUTPUT ->
        "#${comp.connectionTag.ifBlank { "---" }} | Out=${(comp.runtime.inputs["in"] ?: SignalValue.Unconnected).formatShort()}"
      else ->
        if (comp.runtime.divideByZero) {
          "Fault: divByZero=TRUE"
        } else {
          "Rot=${(comp.rotationSteps % 4) * 90}°"
        }
    }

  return ComponentBackendOverview(
    functionSummary = functionSummary,
    inputsSummary = inputsSummary,
    outputsSummary = outputsSummary,
    fallbacksSummary = fallbacksList.joinToString(", ").ifBlank { "None" },
    stateSummary = stateSummary,
    inputStats = inputStats,
    outputStats = outputStats,
  )
}

@Composable
fun OverviewTipsModal(
  step: Int,
  onBack: () -> Unit,
  onNext: () -> Unit,
  onSkip: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val clamped = step.coerceIn(0, 3)
  val (title, body, accent) =
    when (clamped) {
      0 ->
        Triple(
          "Display Pixel Inspector",
          "Clicking on a Display makes it appear in the middle of your phone screen with small squares representing its pixels. Clicking any pixel draws vertical and horizontal intersection lines and calculates the exact X and Y needed to achieve it.",
          AccentCyan,
        )
      1 ->
        Triple(
          "Distance Vector2 Plane",
          "Clicking on a Distance Vector2 component shows a Cartesian plane displaying the position you gave (or an empty plane if none is given) with horizontal & vertical or diagonal pathfinding lines.",
          NodeVectorPurple,
        )
      2 ->
        Triple(
          "Manual Book Guide",
          "Manual book contains all stuff you need to ask.",
          NodeNumberGreen,
        )
      else ->
        Triple(
          "Overview Unlocked",
          "Goodluck!",
          NodeBoolOrange,
        )
    }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(AmoledBlack.copy(alpha = 0.78f))
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = {},
        )
        .padding(20.dp)
        .testTag("overview_tips_modal"),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier
          .widthIn(max = 420.dp)
          .fillMaxWidth()
          .clip(RoundedCornerShape(20.dp))
          .background(SurfacePanel)
          .border(1.5.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
          .padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier =
              Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(accent.copy(alpha = 0.18f))
                .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp),
          ) {
            Text(
              text = "Tip $clamped/3",
              style = MaterialTheme.typography.labelMedium,
              fontFamily = JetBrainsMonoFontFamily,
              color = accent,
              fontWeight = FontWeight.Bold,
            )
          }
          Icon(
            imageVector = Icons.Rounded.Lightbulb,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(18.dp),
          )
        }
        IconButton(
          onClick = onSkip,
          modifier = Modifier.size(48.dp).testTag("overview_tips_close"),
        ) {
          Icon(Icons.Rounded.Close, contentDescription = "Close tips", tint = TextSecondary)
        }
      }

      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = TextPrimary,
        fontWeight = FontWeight.Bold,
      )

      Text(
        text = body,
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
      )

      // Progress dots 0..3
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        (0..3).forEach { idx ->
          Box(
            modifier =
              Modifier
                .padding(horizontal = 4.dp)
                .size(if (idx == clamped) 10.dp else 7.dp)
                .clip(CircleShape)
                .background(if (idx == clamped) accent else BorderSubtle),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (clamped > 0) {
          TextButton(
            onClick = onBack,
            modifier = Modifier.heightIn(min = 48.dp).testTag("overview_tips_back"),
          ) {
            Icon(
              Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
              tint = TextSecondary,
            )
            Spacer(Modifier.width(4.dp))
            Text("Back", color = TextSecondary)
          }
        } else {
          TextButton(
            onClick = onSkip,
            modifier = Modifier.heightIn(min = 48.dp).testTag("overview_tips_skip"),
          ) {
            Text("Skip", color = TextMuted)
          }
        }

        Button(
          onClick = onNext,
          colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = AmoledBlack),
          modifier = Modifier.heightIn(min = 48.dp).testTag("overview_tips_next"),
        ) {
          Text(
            text = if (clamped < 3) "Next" else "Done",
            fontWeight = FontWeight.Bold,
          )
          if (clamped < 3) {
            Spacer(Modifier.width(4.dp))
            Icon(
              Icons.AutoMirrored.Rounded.ArrowForward,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
fun OverviewDisplayInspectorModal(
  comp: CircuitComponent,
  wires: List<Wire>,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isPixelScreen = comp.type == ComponentType.SCREEN_8X8
  val isVecInputMode = comp.config.screen8x8UseVector2Input
  val res =
    when (comp.config.screen8x8Resolution) {
      8, 16, 32, 64 -> comp.config.screen8x8Resolution
      else -> 8
    }
  val wiredX = wires.any { it.toComponentId == comp.id && it.toPortId == "x" }
  val wiredY = wires.any { it.toComponentId == comp.id && it.toPortId == "y" }
  val wiredVec = wires.any { it.toComponentId == comp.id && it.toPortId == "vec" }
  val liveVec = comp.runtime.inputs["vec"] as? SignalValue.Vector2Val
  val liveX =
    if (isVecInputMode) liveVec?.x else (comp.runtime.inputs["x"] as? SignalValue.NumberVal)?.value
  val liveY =
    if (isVecInputMode) liveVec?.y else (comp.runtime.inputs["y"] as? SignalValue.NumberVal)?.value

  var selectedPixel by remember(comp.id, res) {
    val initX = liveX?.let { floor(it).toInt() }?.takeIf { it in 0 until res } ?: (res / 2)
    val initY = liveY?.let { floor(it).toInt() }?.takeIf { it in 0 until res } ?: (res / 2)
    mutableStateOf(initX to initY)
  }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(AmoledBlack.copy(alpha = 0.8f))
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onDismiss,
        )
        .padding(18.dp)
        .testTag("overview_display_inspector"),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier
          .widthIn(max = 420.dp)
          .fillMaxWidth()
          .clip(RoundedCornerShape(20.dp))
          .background(SurfacePanel)
          .border(1.5.dp, AccentCyan.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {},
          )
          .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = if (isPixelScreen) Icons.Rounded.GridOn else Icons.Rounded.Monitor,
            contentDescription = null,
            tint = AccentCyan,
            modifier = Modifier.size(22.dp),
          )
          Column {
            Text(
              text = if (isPixelScreen) "${comp.type.displayName} (${res}x${res})" else comp.type.displayName,
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = if (isPixelScreen) "Tap any pixel square to intersect X & Y" else "Live Display Backend Signal",
              style = MaterialTheme.typography.labelSmall,
              color = TextSecondary,
            )
          }
        }
        IconButton(
          onClick = onDismiss,
          modifier =
            Modifier
              .size(48.dp)
              .clip(CircleShape)
              .background(SurfaceCard)
              .testTag("overview_display_close"),
        ) {
          Icon(Icons.Rounded.Close, contentDescription = "Close Display Inspector", tint = TextPrimary)
        }
      }

      if (isPixelScreen) {
        val litColor =
          resolveHexSignalColor(comp.runtime.inputs["color"]) ?: Color(comp.config.screen8x8ColorArgb)
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .aspectRatio(1f)
              .clip(RoundedCornerShape(12.dp))
              .background(AmoledBlack)
              .border(1.dp, BorderActive, RoundedCornerShape(12.dp))
              .pointerInput(comp.id, res) {
                detectTapGestures { offset ->
                  val px = ((offset.x / size.width.toFloat()) * res).toInt().coerceIn(0, res - 1)
                  val py = ((offset.y / size.height.toFloat()) * res).toInt().coerceIn(0, res - 1)
                  selectedPixel = px to py
                }
              }
              .pointerInput(comp.id, res) {
                detectDragGestures { change, _ ->
                  change.consume()
                  val px = ((change.position.x / size.width.toFloat()) * res).toInt().coerceIn(0, res - 1)
                  val py = ((change.position.y / size.height.toFloat()) * res).toInt().coerceIn(0, res - 1)
                  selectedPixel = px to py
                }
              }
              .testTag("overview_pixel_grid"),
        ) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            val pad = 6f
            val gridW = (size.width - pad * 2f).coerceAtLeast(16f)
            val gridH = (size.height - pad * 2f).coerceAtLeast(16f)
            val cellW = gridW / res.toFloat()
            val cellH = gridH / res.toFloat()

            // Lit live pixels
            for ((lx, ly) in comp.runtime.litPixels) {
              if (lx in 0 until res && ly in 0 until res) {
                drawRect(
                  color = litColor.copy(alpha = 0.85f),
                  topLeft = Offset(pad + lx * cellW, pad + ly * cellH),
                  size = Size(cellW, cellH),
                )
              }
            }

            // Small square outlines representing pixels
            val lineStep =
              when (res) {
                8, 16 -> 1
                32 -> 2
                else -> 4
              }
            for (i in 0..res step lineStep) {
              val x = pad + i * cellW
              val y = pad + i * cellH
              drawLine(
                color = Color(0xFF1A2230),
                start = Offset(x, pad),
                end = Offset(x, pad + gridH),
                strokeWidth = if (i % 8 == 0) 1.2f else 0.7f,
              )
              drawLine(
                color = Color(0xFF1A2230),
                start = Offset(pad, y),
                end = Offset(pad + gridW, y),
                strokeWidth = if (i % 8 == 0) 1.2f else 0.7f,
              )
            }

            // Vertical and Horizontal intersection lines for clicked pixel
            val (sx, sy) = selectedPixel
            val centerX = pad + (sx + 0.5f) * cellW
            val centerY = pad + (sy + 0.5f) * cellH

            drawRect(
              color = AccentCyan.copy(alpha = 0.14f),
              topLeft = Offset(pad + sx * cellW, pad),
              size = Size(cellW, gridH),
            )
            drawRect(
              color = NodeVectorPurple.copy(alpha = 0.14f),
              topLeft = Offset(pad, pad + sy * cellH),
              size = Size(gridW, cellH),
            )

            // Vertical intersection line
            drawLine(
              color = AccentCyan,
              start = Offset(centerX, pad),
              end = Offset(centerX, pad + gridH),
              strokeWidth = 2.4f,
            )
            // Horizontal intersection line
            drawLine(
              color = NodeVectorPurple,
              start = Offset(pad, centerY),
              end = Offset(pad + gridW, centerY),
              strokeWidth = 2.4f,
            )

            // Selected pixel square highlight
            drawRect(
              color = NodeUniversalWhite,
              topLeft = Offset(pad + sx * cellW, pad + sy * cellH),
              size = Size(cellW.coerceAtLeast(3f), cellH.coerceAtLeast(3f)),
              style = Stroke(width = 2.2f),
            )
            drawCircle(
              color = ActionConfirmGreen,
              radius = (cellW * 0.28f).coerceIn(3f, 7f),
              center = Offset(centerX, centerY),
            )
          }
        }

        // Calculated X & Y card
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(SurfaceCard)
              .border(1.dp, AccentCyan.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
              .padding(horizontal = 12.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Target Pixel Coordinate",
              style = MaterialTheme.typography.labelSmall,
              color = TextSecondary,
            )
            Text(
              text =
                if (isVecInputMode) {
                  "Wire Vector2 (${selectedPixel.first}, ${selectedPixel.second}) to hit this pixel square"
                } else {
                  "Wire Number X & Y to hit this pixel square"
                },
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
              color = TextMuted,
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "X=${selectedPixel.first}",
              style = MaterialTheme.typography.titleSmall,
              fontFamily = JetBrainsMonoFontFamily,
              color = AccentCyan,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.testTag("overview_pixel_x_value"),
            )
            Text(
              text = "Y=${selectedPixel.second}",
              style = MaterialTheme.typography.titleSmall,
              fontFamily = JetBrainsMonoFontFamily,
              color = NodeVectorPurple,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.testTag("overview_pixel_y_value"),
            )
          }
        }

        val liveDesc =
          if (isVecInputMode) {
            val vecStr =
              if (wiredVec && liveVec != null) {
                "(${formatNumberClean(liveVec.x)}, ${formatNumberClean(liveVec.y)})"
              } else {
                "Unwired"
              }
            "Live Input: Vec=$vecStr"
          } else {
            val curXStr = if (wiredX && liveX != null) formatNumberClean(liveX) else "Unwired"
            val curYStr = if (wiredY && liveY != null) formatNumberClean(liveY) else "Unwired"
            "Live Inputs: X=$curXStr | Y=$curYStr"
          }
        Text(
          text = "$liveDesc | Lit=${comp.runtime.litPixels.size}px | Trail=${if (comp.config.screen8x8KeepTrail) "ON" else "OFF"}",
          style = MaterialTheme.typography.labelSmall,
          fontFamily = JetBrainsMonoFontFamily,
          color = TextMuted,
        )
      } else if (comp.type == ComponentType.LAMP) {
        val isLit = (comp.runtime.inputs["in"] as? SignalValue.BoolVal)?.value == true
        val resolvedColor =
          resolveHexSignalColor(comp.runtime.inputs["color"])
            ?: hexToComposeColor(comp.config.lampDefaultHex)
        val hexLabel =
          when (val colorIn = comp.runtime.inputs["color"]) {
            is SignalValue.HexColorVal -> normalizeHexColor(colorIn.hex)
            is SignalValue.RgbVal -> {
              val c = colorIn.clamped()
              rgbToHex(c.r, c.g, c.b)
            }
            else -> normalizeHexColor(comp.config.lampDefaultHex)
          }
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .height(140.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(if (isLit) resolvedColor.copy(alpha = 0.22f) else AmoledBlack)
              .border(1.5.dp, if (isLit) resolvedColor else BorderActive, RoundedCornerShape(14.dp)),
          contentAlignment = Alignment.Center,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
              modifier =
                Modifier
                  .size(44.dp)
                  .clip(CircleShape)
                  .background(if (isLit) resolvedColor else resolvedColor.copy(alpha = 0.18f))
                  .border(2.dp, resolvedColor, CircleShape),
            )
            Text(
              text = "${if (isLit) "LAMP ON" else "LAMP OFF"} • $hexLabel",
              style = MaterialTheme.typography.titleSmall,
              fontFamily = JetBrainsMonoFontFamily,
              color = if (isLit) resolvedColor else TextMuted,
              fontWeight = FontWeight.Bold,
            )
          }
        }
        val overview = remember(comp, wires) { describeComponentBackend(comp, wires) }
        Column(
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(SurfaceCard)
              .padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = "Function: ${overview.functionSummary}",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = JetBrainsMonoFontFamily,
            color = TextPrimary,
          )
          Text(
            text = "In: ${overview.inputsSummary}",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = JetBrainsMonoFontFamily,
            color = TextSecondary,
          )
          Text(
            text = "Fallback: ${overview.fallbacksSummary}",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = JetBrainsMonoFontFamily,
            color = TextMuted,
          )
        }
      } else {
        val isWired = wires.any { it.toComponentId == comp.id && it.toPortId == "in" }
        val inSig = comp.runtime.inputs["in"] ?: SignalValue.Unconnected
        val hexOverride = resolveHexSignalColor(comp.runtime.inputs["color"])
        val displayVal =
          if (isWired) inSig.formatShort()
          else comp.config.customDisplayText.ifBlank { "--" }
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .height(140.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(AmoledBlack)
              .border(1.5.dp, hexOverride?.copy(alpha = 0.7f) ?: BorderActive, RoundedCornerShape(14.dp)),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = displayVal,
            style = MaterialTheme.typography.headlineSmall,
            fontFamily = JetBrainsMonoFontFamily,
            color = hexOverride ?: if (isWired) AccentCyan else NodeUniversalWhite,
            fontWeight = FontWeight.Bold,
          )
        }
        val overview = remember(comp, wires) { describeComponentBackend(comp, wires) }
        Column(
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(SurfaceCard)
              .padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = "Function: ${overview.functionSummary}",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = JetBrainsMonoFontFamily,
            color = TextPrimary,
          )
          Text(
            text = "In: ${overview.inputsSummary}",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = JetBrainsMonoFontFamily,
            color = TextSecondary,
          )
          Text(
            text = "Fallback: ${overview.fallbacksSummary}",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = JetBrainsMonoFontFamily,
            color = TextMuted,
          )
        }
      }
    }
  }
}

@Composable
fun OverviewDistancePlaneModal(
  comp: CircuitComponent,
  wires: List<Wire>,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isDiagonal = comp.type == ComponentType.VECTOR2_DIST_DIAGONAL
  val wiredA = wires.any { it.toComponentId == comp.id && it.toPortId == "a" }
  val wiredB = wires.any { it.toComponentId == comp.id && it.toPortId == "b" }
  val vecA = comp.runtime.inputs["a"] as? SignalValue.Vector2Val
  val vecB = comp.runtime.inputs["b"] as? SignalValue.Vector2Val
  val hasPosA =
    if (wiredA) vecA != null else (comp.config.constA != 0.0 || comp.config.constB != 0.0)
  val hasPosB =
    if (wiredB) vecB != null else (comp.config.constVecBX != 0.0 || comp.config.constVecBY != 0.0)
  val hasPosition = hasPosA || hasPosB

  val ax = vecA?.x ?: comp.config.constA
  val ay = vecA?.y ?: comp.config.constB
  val bx = vecB?.x ?: comp.config.constVecBX
  val by = vecB?.y ?: comp.config.constVecBY
  val dx = bx - ax
  val dy = by - ay
  val diagonalDist = hypot(dx, dy)
  val straightDist = abs(dx) + abs(dy)
  val activeDist = if (isDiagonal) diagonalDist else straightDist
  val textMeasurer = rememberTextMeasurer()

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(AmoledBlack.copy(alpha = 0.8f))
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onDismiss,
        )
        .padding(18.dp)
        .testTag("overview_distance_plane"),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier
          .widthIn(max = 420.dp)
          .fillMaxWidth()
          .clip(RoundedCornerShape(20.dp))
          .background(SurfacePanel)
          .border(1.5.dp, NodeVectorPurple.copy(alpha = 0.75f), RoundedCornerShape(20.dp))
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {},
          )
          .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = Icons.Rounded.Explore,
            contentDescription = null,
            tint = NodeVectorPurple,
            modifier = Modifier.size(22.dp),
          )
          Column {
            Text(
              text = comp.type.displayName,
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text =
                if (isDiagonal) {
                  "Cartesian Plane • Pos A → Pos B Diagonal Interjection Arrows"
                } else {
                  "Cartesian Plane • Pos A → Pos B Straight Interjection Arrows"
                },
              style = MaterialTheme.typography.labelSmall,
              color = TextSecondary,
            )
          }
        }
        IconButton(
          onClick = onDismiss,
          modifier =
            Modifier
              .size(48.dp)
              .clip(CircleShape)
              .background(SurfaceCard)
              .testTag("overview_plane_close"),
        ) {
          Icon(Icons.Rounded.Close, contentDescription = "Close Distance Plane", tint = TextPrimary)
        }
      }

      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(14.dp))
            .background(AmoledBlack)
            .border(1.dp, BorderActive, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val w = size.width
          val h = size.height
          val origin = Offset(w / 2f, h / 2f)
          val maxCoord =
            if (hasPosition) {
              maxOf(5.0, ceil(maxOf(abs(ax), abs(ay), abs(bx), abs(by)) * 1.25)).coerceAtMost(10000.0)
            } else {
              5.0
            }
          val scale = (minOf(w, h) * 0.42f) / maxCoord.toFloat()

          // Subtle background grid
          val gridDivs = 5
          for (i in -gridDivs..gridDivs) {
            val frac = i / gridDivs.toFloat()
            val gx = origin.x + frac * (minOf(w, h) * 0.42f)
            val gy = origin.y - frac * (minOf(w, h) * 0.42f)
            drawLine(
              color = if (i == 0) BorderActive else Color(0xFF141B26),
              start = Offset(gx, 12f),
              end = Offset(gx, h - 12f),
              strokeWidth = if (i == 0) 2.0f else 1.0f,
            )
            drawLine(
              color = if (i == 0) BorderActive else Color(0xFF141B26),
              start = Offset(12f, gy),
              end = Offset(w - 12f, gy),
              strokeWidth = if (i == 0) 2.0f else 1.0f,
            )
          }

          // Axis labels
          val axisStyle =
            TextStyle(
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 10.sp,
              color = TextMuted,
            )
          val maxStr = formatNumberClean(round(maxCoord * 100.0) / 100.0)
          drawText(textMeasurer, "+X ($maxStr)", Offset(w - 64f, origin.y + 6f), axisStyle)
          drawText(textMeasurer, "-X", Offset(14f, origin.y + 6f), axisStyle)
          drawText(textMeasurer, "+Y ($maxStr)", Offset(origin.x + 6f, 12f), axisStyle)
          drawText(textMeasurer, "-Y", Offset(origin.x + 6f, h - 24f), axisStyle)

          if (hasPosition) {
            val ptA = Offset(origin.x + ax.toFloat() * scale, origin.y - ay.toFloat() * scale)
            val ptB = Offset(origin.x + bx.toFloat() * scale, origin.y - by.toFloat() * scale)
            val elbowPt = Offset(ptB.x, ptA.y)

            // Faint dashed axis projection lines for both Pos A and Pos B
            drawLine(
              color = BorderSubtle.copy(alpha = 0.55f),
              start = ptA,
              end = Offset(ptA.x, origin.y),
              strokeWidth = 1.2f,
              pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f)),
            )
            drawLine(
              color = BorderSubtle.copy(alpha = 0.55f),
              start = ptB,
              end = Offset(ptB.x, origin.y),
              strokeWidth = 1.2f,
              pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f)),
            )

            if (isDiagonal) {
              // Dashed X and Y interjection legs (ΔX and ΔY)
              drawLine(
                color = NodeNumberGreen.copy(alpha = 0.65f),
                start = ptA,
                end = elbowPt,
                strokeWidth = 1.8f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)),
              )
              drawLine(
                color = AccentCyan.copy(alpha = 0.65f),
                start = elbowPt,
                end = ptB,
                strokeWidth = 1.8f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)),
              )
              // Diagonal vector arrow Pos A -> Pos B
              drawInterjectArrow(
                start = ptA,
                end = ptB,
                color = NodeVectorPurple,
                strokeWidth = 3.8f,
              )
            } else {
              // Straight Horizontal + Vertical interjecting arrows
              drawInterjectArrow(
                start = ptA,
                end = elbowPt,
                color = NodeNumberGreen,
                strokeWidth = 3.8f,
              )
              drawInterjectArrow(
                start = elbowPt,
                end = ptB,
                color = AccentCyan,
                strokeWidth = 3.8f,
              )
              drawCircle(
                color = ActionConfirmGreen,
                radius = 4.5f,
                center = elbowPt,
              )
            }

            // Origin & Pos A / Pos B markers
            drawCircle(color = TextMuted, radius = 3.5f, center = origin)
            drawCircle(color = ActionConfirmGreen.copy(alpha = 0.28f), radius = 12f, center = ptA)
            drawCircle(color = ActionConfirmGreen, radius = 6.5f, center = ptA)

            drawCircle(color = NodeVectorPurple.copy(alpha = 0.28f), radius = 14f, center = ptB)
            drawCircle(color = NodeVectorPurple, radius = 7f, center = ptB)

            val labelA = "A(${formatNumberClean(ax)},${formatNumberClean(ay)})"
            val measuredA =
              textMeasurer.measure(
                labelA,
                TextStyle(
                  fontFamily = JetBrainsMonoFontFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 10.sp,
                  color = ActionConfirmGreen,
                ),
              )
            val axX = (ptA.x + 8f).coerceIn(10f, (w - measuredA.size.width - 10f).coerceAtLeast(10f))
            val axY = (ptA.y + 8f).coerceIn(10f, (h - measuredA.size.height - 10f).coerceAtLeast(10f))
            drawText(measuredA, topLeft = Offset(axX, axY))

            val labelB = "B(${formatNumberClean(bx)},${formatNumberClean(by)})"
            val measuredB =
              textMeasurer.measure(
                labelB,
                TextStyle(
                  fontFamily = JetBrainsMonoFontFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 10.sp,
                  color = NodeUniversalWhite,
                ),
              )
            val bxX = (ptB.x + 8f).coerceIn(10f, (w - measuredB.size.width - 10f).coerceAtLeast(10f))
            val bxY =
              (ptB.y - measuredB.size.height - 8f).coerceIn(
                10f,
                (h - measuredB.size.height - 10f).coerceAtLeast(10f),
              )
            drawText(measuredB, topLeft = Offset(bxX, bxY))
          }
        }

        if (!hasPosition) {
          Box(
            modifier =
              Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(SurfacePanel.copy(alpha = 0.92f))
                .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .testTag("overview_empty_plane_badge"),
          ) {
            Text(
              text = "EMPTY PLANE — No Pos A / Pos B given",
              style = MaterialTheme.typography.labelMedium,
              fontFamily = JetBrainsMonoFontFamily,
              color = TextMuted,
            )
          }
        }
      }

      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceCard)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Pos A -> Pos B",
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
          )
          Text(
            text =
              if (hasPosition) {
                "(${formatNumberClean(ax)},${formatNumberClean(ay)}) -> (${formatNumberClean(bx)},${formatNumberClean(by)})"
              } else {
                "None (Empty)"
              },
            style = MaterialTheme.typography.labelSmall,
            fontFamily = JetBrainsMonoFontFamily,
            color = if (hasPosition) NodeVectorPurple else TextMuted,
            fontWeight = FontWeight.Bold,
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = if (isDiagonal) "Diagonal √(ΔX²+ΔY²)" else "Straight |ΔX|+|ΔY|",
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
          )
          Text(
            text = if (hasPosition) formatNumberClean(activeDist) else "0",
            style = MaterialTheme.typography.titleSmall,
            fontFamily = JetBrainsMonoFontFamily,
            color = NodeNumberGreen,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.testTag("overview_plane_distance_value"),
          )
        }
        Text(
          text =
            "ΔX=${formatNumberClean(dx)}, ΔY=${formatNumberClean(dy)} • A[${if (wiredA) "wired" else "fb"}] B[${if (wiredB) "wired" else "fb"}]",
          style = MaterialTheme.typography.labelSmall,
          fontFamily = JetBrainsMonoFontFamily,
          color = TextMuted,
        )
      }
    }
  }
}

private fun DrawScope.drawInterjectArrow(
  start: Offset,
  end: Offset,
  color: Color,
  strokeWidth: Float = 3.6f,
) {
  val d = hypot(end.x - start.x, end.y - start.y)
  if (d < 2f) return
  drawLine(
    color = color,
    start = start,
    end = end,
    strokeWidth = strokeWidth,
    cap = StrokeCap.Round,
  )
  val angle = atan2((end.y - start.y).toDouble(), (end.x - start.x).toDouble())
  val headLen = (d * 0.25f).coerceIn(8f, 15f)
  val wingAngle = 0.48
  val x1 = end.x - headLen * cos(angle - wingAngle).toFloat()
  val y1 = end.y - headLen * sin(angle - wingAngle).toFloat()
  val x2 = end.x - headLen * cos(angle + wingAngle).toFloat()
  val y2 = end.y - headLen * sin(angle + wingAngle).toFloat()
  val headPath =
    Path().apply {
      moveTo(end.x, end.y)
      lineTo(x1, y1)
      lineTo(x2, y2)
      close()
    }
  drawPath(path = headPath, color = color)
}
