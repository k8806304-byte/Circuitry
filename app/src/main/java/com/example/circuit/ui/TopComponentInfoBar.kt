package com.example.circuit.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.circuit.model.CircuitComponent
import com.example.circuit.model.ComponentCategory
import com.example.circuit.model.ComponentType
import com.example.circuit.model.ConstantMode
import com.example.circuit.model.NodeDirection
import com.example.circuit.model.PendingBuildPlacement
import com.example.circuit.model.SignalType
import com.example.circuit.model.SignalValue
import com.example.circuit.model.ToolMode
import com.example.circuit.model.Wire
import com.example.circuit.model.formatNumberClean
import com.example.circuit.model.formatShort
import com.example.circuit.model.normalizeHexColor
import androidx.compose.ui.graphics.Brush
import com.example.circuit.model.rgbToHex
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentMemoryTeal
import com.example.ui.theme.ActionCancelGray
import com.example.ui.theme.ActionConfirmGreen
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NodeBoolOrange
import com.example.ui.theme.NodeHexOrange
import com.example.ui.theme.NodeNumberGreen
import com.example.ui.theme.NodeStringAmber
import com.example.ui.theme.NodeVectorPurple
import com.example.ui.theme.RainbowColors
import com.example.ui.theme.SurfacePanel
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.round

@Composable
fun TopComponentInfoBar(
  activeTool: ToolMode,
  selectedBuildType: ComponentType,
  pendingPlacement: PendingBuildPlacement?,
  selectedComponent: CircuitComponent?,
  wires: List<Wire>,
  modifier: Modifier = Modifier,
) {
  val isBuildInfo = activeTool == ToolMode.BUILD
  val shouldShow = isBuildInfo || selectedComponent != null

  Box(
    modifier = modifier.fillMaxWidth().statusBarsPadding().padding(start = 240.dp, top = 8.dp, end = 12.dp, bottom = 8.dp),
    contentAlignment = Alignment.TopCenter,
  ) {
    AnimatedVisibility(
      visible = shouldShow,
      enter = fadeIn() + slideInVertically { -it / 2 },
      exit = fadeOut() + slideOutVertically { -it / 2 },
    ) {
      if (isBuildInfo) {
        val buildType = pendingPlacement?.type ?: selectedBuildType
        val mini = buildType.miniCategory?.let { " • $it" } ?: ""
        val rotInfo =
          pendingPlacement?.let { " • ${(it.rotationSteps % 4) * 90}° (${it.gridX},${it.gridY})" } ?: ""

        Column(
          modifier =
            Modifier
              .widthIn(max = 520.dp)
              .fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .background(SurfacePanel.copy(alpha = 0.94f))
              .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
              .padding(horizontal = 14.dp, vertical = 10.dp)
              .testTag("top_component_info"),
          verticalArrangement = Arrangement.spacedBy(4.dp),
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
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(ActionConfirmGreen),
              )
              Text(
                text = buildType.displayName,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "${buildType.category.displayName}$mini$rotInfo",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
              )
            }

            Text(
              text = "${buildType.gridSpan}x${buildType.gridSpan}",
              style = MaterialTheme.typography.labelMedium,
              fontFamily = JetBrainsMonoFontFamily,
              color = ActionConfirmGreen,
            )
          }

          Text(
            text = buildType.description,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )

          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            for (port in buildType.ports) {
              val dirTag = if (port.direction == NodeDirection.INPUT) "IN" else "OUT"
              val typeTag =
                if (port.extraAcceptedTypes.isEmpty()) {
                  port.signalType.displayName
                } else {
                  (listOf(port.signalType) + port.extraAcceptedTypes).joinToString("/") { it.displayName }
                }
              Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  modifier =
                    Modifier
                      .size(6.dp)
                      .clip(CircleShape)
                      .let { base ->
                        when {
                          port.signalType == SignalType.RGB ->
                            base.background(Brush.sweepGradient(RainbowColors))
                          port.extraAcceptedTypes.contains(SignalType.RGB) ->
                            base.background(Brush.sweepGradient(listOf(NodeHexOrange, NodeHexOrange) + RainbowColors))
                          else -> base.background(port.signalType.color)
                        }
                      },
                )
                Text(
                  text = "${port.label} ($dirTag:$typeTag)",
                  style = MaterialTheme.typography.labelSmall,
                  color = TextSecondary,
                  maxLines = 1,
                  softWrap = false,
                )
              }
            }
          }
        }
      } else if (selectedComponent != null) {
        val comp = selectedComponent
        val hasPrimaryInputWire =
          if (comp.type == ComponentType.SCREEN) {
            wires.any { it.toComponentId == comp.id && it.toPortId == "in" }
          } else {
            wires.any { it.toComponentId == comp.id }
          }
        val statusSummary = buildStatusSummary(comp, hasPrimaryInputWire)
        val rotationDeg = (comp.rotationSteps % 4) * 90

        Column(
          modifier =
            Modifier
              .widthIn(max = 520.dp)
              .fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .background(SurfacePanel.copy(alpha = 0.94f))
              .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
              .padding(horizontal = 14.dp, vertical = 10.dp)
              .testTag("top_component_info"),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              modifier = Modifier.weight(1f).padding(end = 8.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier =
                  Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(AccentCyan),
              )
              Text(
                text = comp.type.displayName,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "${comp.type.category.displayName} • ${rotationDeg}°",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }

            if (statusSummary.isNotEmpty()) {
              Text(
                text = statusSummary,
                style = MaterialTheme.typography.labelMedium,
                fontFamily = JetBrainsMonoFontFamily,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 180.dp),
                color =
                  when {
                    statusSummary.contains("TRUE") || statusSummary.contains("ON") -> NodeBoolOrange
                    comp.type.category == ComponentCategory.MATH -> NodeNumberGreen
                    comp.type.category == ComponentCategory.STRING -> NodeStringAmber
                    comp.type.category == ComponentCategory.MEMORY -> AccentMemoryTeal
                    comp.type.category == ComponentCategory.COLOR -> NodeHexOrange
                    comp.type.category == ComponentCategory.VECTOR2 ||
                      comp.type.category == ComponentCategory.SENSORS -> NodeVectorPurple
                    else -> AccentCyan
                  },
              )
            }
          }

          Text(
            text = comp.type.description,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )

          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            for (port in comp.effectivePorts()) {
              val valueText =
                if (port.direction == NodeDirection.INPUT) {
                  val wired = wires.any { it.toComponentId == comp.id && it.toPortId == port.id }
                  if (port.vehicleConnectionOnly) {
                    comp.runtime.vehicleInputSignal.formatShort()
                  } else if (wired) {
                    (comp.runtime.inputs[port.id] ?: SignalValue.Unconnected).formatShort()
                  } else if (port.signalType == SignalType.NUMBER &&
                    comp.type != ComponentType.SCREEN_8X8
                  ) {
                    val cVal = comp.config.constNumberForPort(port.id)
                    formatNumberClean(cVal)
                  } else if (port.signalType == SignalType.STRING) {
                    val sVal = comp.config.constStringForPort(comp.type, port.id)
                    if (sVal.isNotEmpty()) "\"$sVal\"" else "--"
                  } else if (port.signalType == SignalType.VECTOR2) {
                    val (fx, fy) =
                      if (port.id == "b") comp.config.constVecBX to comp.config.constVecBY
                      else comp.config.constA to comp.config.constB
                    if (fx != 0.0 || fy != 0.0) "(${formatNumberClean(fx)}, ${formatNumberClean(fy)})" else "--"
                  } else if (port.signalType == SignalType.HEX_COLOR && comp.type == ComponentType.LAMP) {
                    normalizeHexColor(comp.config.lampDefaultHex)
                  } else if (port.signalType == SignalType.RGB && comp.type == ComponentType.HEX_ENCODER) {
                    "RGB(${comp.config.hexEncoderR},${comp.config.hexEncoderG},${comp.config.hexEncoderB})"
                  } else {
                    "--"
                  }
                } else {
                  (comp.runtime.outputs[port.id] ?: SignalValue.Unconnected).formatShort()
                }
              Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  modifier =
                    Modifier
                      .size(6.dp)
                      .clip(CircleShape)
                      .let { base ->
                        when {
                          port.vehicleConnectionOnly ->
                            base.background(ActionCancelGray)
                          port.signalType == SignalType.RGB ->
                            base.background(Brush.sweepGradient(RainbowColors))
                          port.extraAcceptedTypes.contains(SignalType.RGB) ->
                            base.background(Brush.sweepGradient(listOf(NodeHexOrange, NodeHexOrange) + RainbowColors))
                          else -> base.background(port.signalType.color)
                        }
                      },
                )
                Text(
                  text = "${port.label}:$valueText",
                  style = MaterialTheme.typography.labelSmall,
                  color = TextSecondary,
                  maxLines = 1,
                  softWrap = false,
                )
              }
            }
          }
        }
      }
    }
  }
}

private fun buildStatusSummary(comp: CircuitComponent, hasInputWire: Boolean): String {
  return when (comp.type) {
    ComponentType.SCREEN -> {
      if (hasInputWire) {
        (comp.runtime.inputs["in"] ?: SignalValue.Unconnected).formatShort()
      } else if (comp.config.customDisplayText.isNotBlank()) {
        "\"${comp.config.customDisplayText}\""
      } else {
        "IDLE"
      }
    }
    ComponentType.SCREEN_UI -> {
      val vText = (comp.runtime.inputs["value"] ?: comp.runtime.inputs["in"] ?: SignalValue.Unconnected).formatShort()
      val hex =
        when (val cSig = comp.runtime.inputs["color"]) {
          is SignalValue.HexColorVal -> normalizeHexColor(cSig.hex)
          is SignalValue.RgbVal -> cSig.clamped().let { rgbToHex(it.r, it.g, it.b) }
          else -> normalizeHexColor(comp.config.screenUiDefaultHex)
        }
      "HUD $vText • $hex"
    }
    ComponentType.SCREEN_8X8 -> {
      val modeTag = if (comp.config.screen8x8UseVector2Input) "Vec2" else "XY"
      "${comp.config.screen8x8Resolution}x • $modeTag • ${comp.runtime.litPixels.size} PX"
    }
    ComponentType.LAMP -> {
      val on = (comp.runtime.inputs["in"] as? SignalValue.BoolVal)?.value == true
      val hex =
        when (val cSig = comp.runtime.inputs["color"]) {
          is SignalValue.HexColorVal -> normalizeHexColor(cSig.hex)
          is SignalValue.RgbVal -> cSig.clamped().let { rgbToHex(it.r, it.g, it.b) }
          else -> normalizeHexColor(comp.config.lampDefaultHex)
        }
      if (on) "ON • $hex" else "OFF • $hex"
    }
    ComponentType.COUNTER ->
      "VAL ${formatNumberClean(comp.runtime.counterValue)} (+${formatNumberClean(comp.config.counterStep)})"
    ComponentType.BUTTON ->
      if (comp.config.buttonToggleable) {
        if (comp.runtime.buttonActive) "TOGGLE ON" else "TOGGLE OFF"
      } else {
        if (comp.runtime.buttonActive) "PULSE ON" else "PULSE"
      }
    ComponentType.DUAL_BUTTON -> {
      val a = if (comp.runtime.dualActiveA) "1" else "0"
      val b = if (comp.runtime.dualActiveB) "1" else "0"
      "A:$a B:$b"
    }
    ComponentType.ADD,
    ComponentType.SUBTRACT,
    ComponentType.DIVIDE,
    ComponentType.MULTIPLY,
    ComponentType.MODULO,
    ComponentType.POWER,
    ComponentType.ABSOLUTE,
    ComponentType.NEGATE,
    ComponentType.ROUND,
    ComponentType.FLOOR,
    ComponentType.CEILING,
    ComponentType.MIN,
    ComponentType.MAX,
    ComponentType.CLAMP ->
      if (comp.runtime.divideByZero) "ERR"
      else "= ${(comp.runtime.outputs["out"] ?: SignalValue.NumberVal(0.0)).formatShort()}"
    ComponentType.AND,
    ComponentType.OR,
    ComponentType.NAND,
    ComponentType.NOR,
    ComponentType.NOT,
    ComponentType.XOR,
    ComponentType.XNOR,
    ComponentType.EQUAL,
    ComponentType.GREATER_THAN,
    ComponentType.LESS_THAN,
    ComponentType.GREATER_OR_EQUAL,
    ComponentType.LESS_OR_EQUAL,
    ComponentType.SIGNAL_EDGE,
    ComponentType.STRING_COMPARE_BOOL ->
      (comp.runtime.outputs["out"] ?: SignalValue.BoolVal(false)).formatShort()
    ComponentType.CONSTANT ->
      when (comp.config.constantMode) {
        ConstantMode.UNDEFINED -> "UNDEF"
        ConstantMode.NUMBER -> formatNumberClean(comp.config.constantNumber)
        ConstantMode.STRING -> "\"${comp.config.constantString}\""
        ConstantMode.BOOL -> if (comp.config.constantBool) "TRUE" else "FALSE"
        ConstantMode.VECTOR2 ->
          "(${formatNumberClean(comp.config.constantVecX)}, ${formatNumberClean(comp.config.constantVecY)})"
        ConstantMode.HEX_COLOR -> normalizeHexColor(comp.config.constantHexColor)
        ConstantMode.RGB ->
          "RGB(${comp.config.constantRgbR},${comp.config.constantRgbG},${comp.config.constantRgbB})"
      }
    ComponentType.STRING_CONCAT,
    ComponentType.STRING_COMPARE_STR,
    ComponentType.STRING_REVERSE,
    ComponentType.STRING_SPLIT,
    ComponentType.STRING_SUBSTRING,
    ComponentType.STRING_LOWERCASE,
    ComponentType.STRING_UPPERCASE,
    ComponentType.STRING_INSERT ->
      (comp.runtime.outputs["out"] ?: SignalValue.Unconnected).formatShort()
    ComponentType.STRING_LENGTH ->
      "LEN ${(comp.runtime.outputs["out"] ?: SignalValue.NumberVal(0.0)).formatShort()}"
    ComponentType.MEMORY_1BIT ->
      "SAVED: ${comp.runtime.savedMemoryValue.formatShort()} • OUT: ${comp.runtime.releasedMemoryValue.formatShort()}"
    ComponentType.MEMORY_8BIT -> {
      val rawAddr =
        (comp.runtime.inputs["addr"] as? SignalValue.NumberVal)?.value
          ?: comp.config.memory8Address.toDouble()
      val slot = round(rawAddr).toInt().coerceIn(1, 8)
      val outSig = comp.runtime.outputs["out"] ?: SignalValue.Unconnected
      "ADDR #$slot (${comp.runtime.memory8Slots.size}/8) -> ${outSig.formatShort()}"
    }
    ComponentType.RGB_SOURCE ->
      (comp.runtime.outputs["out"] ?: SignalValue.Unconnected).formatShort()
    ComponentType.HEX_ENCODER ->
      (comp.runtime.outputs["out"] ?: SignalValue.Unconnected).formatShort()
    ComponentType.COLOR_MIXER -> {
      val hexOut = (comp.runtime.outputs["hex"] ?: SignalValue.Unconnected).formatShort()
      val rgbOut = (comp.runtime.outputs["color"] ?: SignalValue.Unconnected).formatShort()
      "$hexOut | $rgbOut"
    }
    ComponentType.HEX_PARSER -> {
      val r = (comp.runtime.outputs["r"] ?: SignalValue.Unconnected).formatShort()
      val g = (comp.runtime.outputs["g"] ?: SignalValue.Unconnected).formatShort()
      val b = (comp.runtime.outputs["b"] ?: SignalValue.Unconnected).formatShort()
      "R:$r G:$g B:$b"
    }
    ComponentType.MUX -> {
      val act = (comp.runtime.inputs["action"] as? SignalValue.BoolVal)?.value == true
      val branch = if (act) "T" else "F"
      "$branch -> ${(comp.runtime.outputs["out"] ?: SignalValue.Unconnected).formatShort()}"
    }
    ComponentType.MUX_4,
    ComponentType.MUX_6 -> {
      val maxCh = if (comp.type == ComponentType.MUX_4) 4 else 6
      val rawAct = (comp.runtime.inputs["action"] as? SignalValue.NumberVal)?.value ?: comp.config.constIn
      val ch = round(rawAct).toInt().coerceIn(1, maxCh)
      "CH$ch -> ${(comp.runtime.outputs["out"] ?: SignalValue.Unconnected).formatShort()}"
    }
    ComponentType.VECTOR2_COMBINER ->
      (comp.runtime.outputs["out"] ?: SignalValue.Vector2Val(comp.config.constA, comp.config.constB)).formatShort()
    ComponentType.VECTOR2_SPLIT -> {
      val xOut = (comp.runtime.outputs["x"] ?: SignalValue.NumberVal(0.0)).formatShort()
      val yOut = (comp.runtime.outputs["y"] ?: SignalValue.NumberVal(0.0)).formatShort()
      "X:$xOut Y:$yOut"
    }
    ComponentType.VECTOR2_DIST_DIAGONAL,
    ComponentType.VECTOR2_DIST_STRAIGHT,
    ComponentType.VECTOR2_NORMALIZE,
    ComponentType.VECTOR2_MAGNITUDE ->
      "= ${(comp.runtime.outputs["out"] ?: SignalValue.NumberVal(0.0)).formatShort()}"
    ComponentType.TOUCHSCREEN,
    ComponentType.TOUCHSCREEN_COMPONENT ->
      "(${formatNumberClean(comp.runtime.touchX)}, ${formatNumberClean(comp.runtime.touchY)})"
    ComponentType.UI_PLACER -> {
      val mode = if (comp.config.uiPlacerToggleable) "TOG" else "HOLD"
      val act = if (comp.runtime.uiButtonActive) "TRUE" else "FALSE"
      "$mode • $act • ${formatNumberClean(comp.config.uiPlacerSize)}dp"
    }
    ComponentType.SOURCE_INPUT -> {
      val tag = if (comp.connectionTag.isNotBlank()) "#${comp.connectionTag} " else ""
      "${tag}VEH -> ${(comp.runtime.outputs["out"] ?: SignalValue.Unconnected).formatShort()}"
    }
    ComponentType.SOURCE_OUTPUT -> {
      val tag = if (comp.connectionTag.isNotBlank()) "#${comp.connectionTag} " else ""
      "$tag${(comp.runtime.outputs["out"] ?: SignalValue.Unconnected).formatShort()} -> VEH"
    }
  }
}
