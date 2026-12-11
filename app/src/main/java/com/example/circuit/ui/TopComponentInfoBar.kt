package com.example.circuit.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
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
import com.example.circuit.model.ComponentType
import com.example.circuit.model.NodeDirection
import com.example.circuit.model.SignalValue
import com.example.circuit.model.Wire
import com.example.circuit.model.formatNumberClean
import com.example.circuit.model.formatShort
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NodeBoolOrange
import com.example.ui.theme.NodeNumberGreen
import com.example.ui.theme.SurfacePanel
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun TopComponentInfoBar(
  selectedComponent: CircuitComponent?,
  wires: List<Wire>,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
    contentAlignment = Alignment.TopCenter,
  ) {
    AnimatedVisibility(
      visible = selectedComponent != null,
      enter = fadeIn() + slideInVertically { -it / 2 },
      exit = fadeOut() + slideOutVertically { -it / 2 },
    ) {
      if (selectedComponent != null) {
        val comp = selectedComponent
        val hasInputWire = wires.any { it.toComponentId == comp.id }
        val statusSummary = buildStatusSummary(comp, hasInputWire)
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
              )
            }

            if (statusSummary.isNotEmpty()) {
              Text(
                text = statusSummary,
                style = MaterialTheme.typography.labelMedium,
                fontFamily = JetBrainsMonoFontFamily,
                color =
                  when {
                    statusSummary.contains("TRUE") || statusSummary.contains("ON") -> NodeBoolOrange
                    comp.type.category == com.example.circuit.model.ComponentCategory.MATH ->
                      NodeNumberGreen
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
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            for (port in comp.type.ports) {
              val valueText =
                if (port.direction == NodeDirection.INPUT) {
                  (comp.runtime.inputs[port.id] ?: SignalValue.Unconnected).formatShort()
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
                      .background(port.signalType.color),
                )
                Text(
                  text = "${port.label}:$valueText",
                  style = MaterialTheme.typography.labelSmall,
                  color = TextSecondary,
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
    ComponentType.SCREEN_8X8 -> "${comp.runtime.litPixels.size} PX"
    ComponentType.COUNTER ->
      "VAL ${formatNumberClean(comp.runtime.counterValue)} (+${formatNumberClean(comp.config.counterStep)})"
    ComponentType.BUTTON ->
      if (comp.config.buttonToggleable) {
        if (comp.runtime.buttonActive) "TOGGLE ON" else "TOGGLE OFF"
      } else {
        if (comp.runtime.buttonActive) "PULSE ON" else "PULSE"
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
    ComponentType.MAX ->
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
    ComponentType.SIGNAL_EDGE ->
      (comp.runtime.outputs["out"] ?: SignalValue.BoolVal(false)).formatShort()
  }
}
