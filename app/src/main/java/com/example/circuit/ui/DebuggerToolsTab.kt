package com.example.circuit.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.circuit.engine.CircuitSimulator
import com.example.circuit.engine.WireValidationResult
import com.example.circuit.model.CircuitComponent
import com.example.circuit.model.ComponentCategory
import com.example.circuit.model.ComponentType
import com.example.circuit.model.ConstantMode
import com.example.circuit.model.NodeDirection
import com.example.circuit.model.NodeRef
import com.example.circuit.model.SignalValue
import com.example.circuit.model.Wire
import com.example.circuit.model.formatNumberClean
import com.example.circuit.model.formatShort
import com.example.circuit.model.normalizeHexColor
import com.example.circuit.model.parseHexToRgb
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentMemoryTeal
import com.example.ui.theme.ActionConfirmGreen
import com.example.ui.theme.ActionRotateBlue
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
import com.example.ui.theme.NodeVectorPurple
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun DebuggerPropertiesToolTab(
  components: List<CircuitComponent>,
  wires: List<Wire>,
  onStepTick: () -> Unit,
  onTriggerButton: (String) -> Unit,
  onTriggerDualButton: (String, Boolean) -> Unit,
  onRotateComponent: (String) -> Unit,
  onDeleteComponent: (String) -> Unit,
  onUpdateCounterStep: (String, Double) -> Unit,
  onUpdateCounterDefault: (String, Double) -> Unit,
  onResetCounter: (String) -> Unit,
  onResetMemory: (String) -> Unit,
  onUpdateMemoryDefaultConfig: (String, ConstantMode?, Double?, String?, Boolean?, Double?, Double?, String?, Triple<Int, Int, Int>?) -> Unit,
  onUpdateMemory8Address: (String, Int) -> Unit,
  onClearMemory8Slot: (String, Int) -> Unit,
  onResetAllMemory8Slots: (String) -> Unit,
  onUpdateConstantConfig: (String, ConstantMode?, Double?, String?, Boolean?, Double?, Double?, String?, Triple<Int, Int, Int>?) -> Unit,
  onUpdateRgbSourceHex: (String, String) -> Unit,
  onUpdateHexEncoderRgb: (String, Int, Int, Int) -> Unit,
  onUpdateLampDefaultHex: (String, String) -> Unit,
  onUpdateButtonToggleable: (String, Boolean) -> Unit,
  onUpdateScreenCustomText: (String, String) -> Unit,
  onUpdate8x8Config: (String, Long?, Boolean?, Int?, Boolean?) -> Unit,
  onClear8x8Pixels: (String) -> Unit,
  onUpdateRoundDecimals: (String, Int) -> Unit,
  onUpdateConstA: (String, Double) -> Unit,
  onUpdateConstB: (String, Double) -> Unit,
  onUpdateConstIn: (String, Double) -> Unit,
  onUpdateConstVecBX: (String, Double) -> Unit,
  onUpdateConstVecBY: (String, Double) -> Unit,
  onUpdateConstStrA: (String, String) -> Unit,
  onUpdateConstStrB: (String, String) -> Unit,
  onUpdateConstStrIn: (String, String) -> Unit,
  onUpdateTouchscreenCoords: (String, Double, Double) -> Unit,
  modifier: Modifier = Modifier,
) {
  var expandedId by remember { mutableStateOf<String?>(components.firstOrNull()?.id) }

  Column(
    modifier = modifier.testTag("debugger_tools_properties"),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    // Top telemetry + Step Tick bar
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(10.dp))
          .background(SurfaceCard)
          .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
          .padding(horizontal = 10.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column {
        Text(
          text = "Live Property Inspector",
          style = MaterialTheme.typography.labelLarge,
          color = TextPrimary,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "${components.size} component(s) on canvas",
          style = MaterialTheme.typography.labelSmall,
          fontFamily = JetBrainsMonoFontFamily,
          color = TextMuted,
        )
      }
      SmallDebuggerPillButton(
        label = "Step +1 Tick",
        icon = Icons.Rounded.PlayArrow,
        accent = ActionConfirmGreen,
        testTag = "dbg_step_tick_props",
        onClick = onStepTick,
      )
    }

    if (components.isEmpty()) {
      EmptyBoardToolHint(
        title = "No Placed Components",
        body = "Place components with the Build tool on the canvas to inspect and live-edit their properties, constants, and registers here.",
      )
    } else {
      LazyColumn(
        modifier = Modifier.weight(1f).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(components, key = { it.id }) { comp ->
          val isExpanded = expandedId == comp.id
          LiveComponentPropertyCard(
            comp = comp,
            wires = wires,
            expanded = isExpanded,
            onToggleExpand = { expandedId = if (isExpanded) null else comp.id },
            onStepTick = onStepTick,
            onTriggerButton = { onTriggerButton(comp.id) },
            onTriggerDualButton = { isA -> onTriggerDualButton(comp.id, isA) },
            onRotateComponent = { onRotateComponent(comp.id) },
            onDeleteComponent = { onDeleteComponent(comp.id) },
            onUpdateCounterStep = { onUpdateCounterStep(comp.id, it) },
            onUpdateCounterDefault = { onUpdateCounterDefault(comp.id, it) },
            onResetCounter = { onResetCounter(comp.id) },
            onResetMemory = { onResetMemory(comp.id) },
            onUpdateMemoryDefaultConfig = { m, n, s, b, vx, vy, hx, rgb ->
              onUpdateMemoryDefaultConfig(comp.id, m, n, s, b, vx, vy, hx, rgb)
            },
            onUpdateMemory8Address = { onUpdateMemory8Address(comp.id, it) },
            onClearMemory8Slot = { onClearMemory8Slot(comp.id, it) },
            onResetAllMemory8Slots = { onResetAllMemory8Slots(comp.id) },
            onUpdateConstantConfig = { m, n, s, b, vx, vy, hx, rgb ->
              onUpdateConstantConfig(comp.id, m, n, s, b, vx, vy, hx, rgb)
            },
            onUpdateRgbSourceHex = { onUpdateRgbSourceHex(comp.id, it) },
            onUpdateHexEncoderRgb = { r, g, b -> onUpdateHexEncoderRgb(comp.id, r, g, b) },
            onUpdateLampDefaultHex = { onUpdateLampDefaultHex(comp.id, it) },
            onUpdateButtonToggleable = { onUpdateButtonToggleable(comp.id, it) },
            onUpdateScreenCustomText = { onUpdateScreenCustomText(comp.id, it) },
            onUpdate8x8Config = { c, t, r, v -> onUpdate8x8Config(comp.id, c, t, r, v) },
            onClear8x8Pixels = { onClear8x8Pixels(comp.id) },
            onUpdateRoundDecimals = { onUpdateRoundDecimals(comp.id, it) },
            onUpdateConstA = { onUpdateConstA(comp.id, it) },
            onUpdateConstB = { onUpdateConstB(comp.id, it) },
            onUpdateConstIn = { onUpdateConstIn(comp.id, it) },
            onUpdateConstVecBX = { onUpdateConstVecBX(comp.id, it) },
            onUpdateConstVecBY = { onUpdateConstVecBY(comp.id, it) },
            onUpdateConstStrA = { onUpdateConstStrA(comp.id, it) },
            onUpdateConstStrB = { onUpdateConstStrB(comp.id, it) },
            onUpdateConstStrIn = { onUpdateConstStrIn(comp.id, it) },
            onUpdateTouchscreenCoords = { x, y -> onUpdateTouchscreenCoords(comp.id, x, y) },
          )
        }
      }
    }
  }
}

@Composable
private fun LiveComponentPropertyCard(
  comp: CircuitComponent,
  wires: List<Wire>,
  expanded: Boolean,
  onToggleExpand: () -> Unit,
  onStepTick: () -> Unit,
  onTriggerButton: () -> Unit,
  onTriggerDualButton: (Boolean) -> Unit,
  onRotateComponent: () -> Unit,
  onDeleteComponent: () -> Unit,
  onUpdateCounterStep: (Double) -> Unit,
  onUpdateCounterDefault: (Double) -> Unit,
  onResetCounter: () -> Unit,
  onResetMemory: () -> Unit,
  onUpdateMemoryDefaultConfig: (ConstantMode?, Double?, String?, Boolean?, Double?, Double?, String?, Triple<Int, Int, Int>?) -> Unit,
  onUpdateMemory8Address: (Int) -> Unit,
  onClearMemory8Slot: (Int) -> Unit,
  onResetAllMemory8Slots: () -> Unit,
  onUpdateConstantConfig: (ConstantMode?, Double?, String?, Boolean?, Double?, Double?, String?, Triple<Int, Int, Int>?) -> Unit,
  onUpdateRgbSourceHex: (String) -> Unit,
  onUpdateHexEncoderRgb: (Int, Int, Int) -> Unit,
  onUpdateLampDefaultHex: (String) -> Unit,
  onUpdateButtonToggleable: (Boolean) -> Unit,
  onUpdateScreenCustomText: (String) -> Unit,
  onUpdate8x8Config: (Long?, Boolean?, Int?, Boolean?) -> Unit,
  onClear8x8Pixels: () -> Unit,
  onUpdateRoundDecimals: (Int) -> Unit,
  onUpdateConstA: (Double) -> Unit,
  onUpdateConstB: (Double) -> Unit,
  onUpdateConstIn: (Double) -> Unit,
  onUpdateConstVecBX: (Double) -> Unit,
  onUpdateConstVecBY: (Double) -> Unit,
  onUpdateConstStrA: (String) -> Unit,
  onUpdateConstStrB: (String) -> Unit,
  onUpdateConstStrIn: (String) -> Unit,
  onUpdateTouchscreenCoords: (Double, Double) -> Unit,
) {
  val effective = comp.effectivePorts()
  val isPortWired = remember(comp.id, wires) {
    wires.filter { it.toComponentId == comp.id }.map { it.toPortId }.toSet()
  }
  val primaryOut =
    effective.firstOrNull { it.direction == NodeDirection.OUTPUT }?.let { p ->
      "${p.label}=${(comp.runtime.outputs[p.id] ?: SignalValue.Unconnected).formatShort()}"
    } ?: "IN=${(comp.runtime.inputs[if (comp.type == ComponentType.SCREEN_8X8 && comp.config.screen8x8UseVector2Input) "vec" else "in"] ?: SignalValue.Unconnected).formatShort()}"

  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .background(SurfaceCard)
        .border(1.dp, if (expanded) AccentCyan.copy(alpha = 0.6f) else BorderSubtle, RoundedCornerShape(12.dp))
        .clickable(onClick = onToggleExpand)
        .padding(11.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "${comp.type.displayName} (${comp.type.shortLabel})",
          style = MaterialTheme.typography.titleSmall,
          color = TextPrimary,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = "@(${comp.gridX},${comp.gridY}) • ${(comp.rotationSteps % 4) * 90}° • $primaryOut",
          style = MaterialTheme.typography.labelSmall,
          fontFamily = JetBrainsMonoFontFamily,
          color = AccentCyan,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Icon(
        imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
        contentDescription = "Expand properties",
        tint = TextSecondary,
      )
    }

    AnimatedVisibility(visible = expanded) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Live Port Dump
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(8.dp))
              .background(AmoledBlack)
              .border(1.dp, BorderSubtle, RoundedCornerShape(8.dp))
              .padding(8.dp),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            val ins =
              effective
                .filter { it.direction == NodeDirection.INPUT }
                .joinToString(", ") { p ->
                  "${p.label}=${(comp.runtime.inputs[p.id] ?: SignalValue.Unconnected).formatShort()}"
                }
                .ifBlank { "(none)" }
            val outs =
              effective
                .filter { it.direction == NodeDirection.OUTPUT }
                .joinToString(", ") { p ->
                  "${p.label}=${(comp.runtime.outputs[p.id] ?: SignalValue.Unconnected).formatShort()}"
                }
                .ifBlank { "(display)" }
            Text("IN : $ins", style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFontFamily, color = TextSecondary)
            Text("OUT: $outs", style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFontFamily, color = AccentCyan)
          }
        }

        // Quick Actions Row
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          SmallDebuggerPillButton(
            label = "Rotate +90°",
            icon = Icons.Rounded.RotateRight,
            accent = ActionRotateBlue,
            onClick = onRotateComponent,
          )
          if (comp.type == ComponentType.BUTTON) {
            SmallDebuggerPillButton(
              label = if (comp.runtime.buttonActive) "Trigger (ON)" else "Trigger Pulse",
              icon = Icons.Rounded.TouchApp,
              accent = NodeBoolOrange,
              onClick = onTriggerButton,
            )
          } else if (comp.type == ComponentType.DUAL_BUTTON) {
            SmallDebuggerPillButton(
              label = "Fire A",
              icon = Icons.Rounded.TouchApp,
              accent = NodeBoolOrange,
              onClick = { onTriggerDualButton(true) },
            )
            SmallDebuggerPillButton(
              label = "Fire B",
              icon = Icons.Rounded.TouchApp,
              accent = NodeBoolOrange,
              onClick = { onTriggerDualButton(false) },
            )
          } else if (comp.type == ComponentType.COUNTER) {
            SmallDebuggerPillButton(
              label = "Reset (${formatNumberClean(comp.config.counterDefault)})",
              icon = Icons.Rounded.Refresh,
              accent = NodeBoolOrange,
              onClick = onResetCounter,
            )
          } else if (comp.type == ComponentType.MEMORY_1BIT) {
            SmallDebuggerPillButton(
              label = "Reset Mem",
              icon = Icons.Rounded.Refresh,
              accent = NodeBoolOrange,
              onClick = onResetMemory,
            )
          } else if (comp.type == ComponentType.MEMORY_8BIT) {
            SmallDebuggerPillButton(
              label = "Reset All 8",
              icon = Icons.Rounded.Refresh,
              accent = NodeBoolOrange,
              onClick = onResetAllMemory8Slots,
            )
          } else if (comp.type == ComponentType.SCREEN_8X8) {
            SmallDebuggerPillButton(
              label = "Clear Pixels",
              icon = Icons.Rounded.Refresh,
              accent = NodeBoolOrange,
              onClick = onClear8x8Pixels,
            )
          } else if (comp.type == ComponentType.TOUCHSCREEN || comp.type == ComponentType.TOUCHSCREEN_COMPONENT) {
            SmallDebuggerPillButton(
              label = "Reset (0,0)",
              icon = Icons.Rounded.Refresh,
              accent = NodeVectorPurple,
              onClick = { onUpdateTouchscreenCoords(0.0, 0.0) },
            )
          }
          SmallDebuggerPillButton(
            label = "Delete",
            icon = Icons.Rounded.Delete,
            accent = ErrorRed,
            onClick = onDeleteComponent,
          )
        }

        // Type-Specific Live Editors
        when (comp.type) {
          ComponentType.SCREEN -> {
            DbgTextField(
              label = "Custom Fallback Text",
              value = comp.config.customDisplayText,
              onApply = onUpdateScreenCustomText,
            )
          }

          ComponentType.SCREEN_8X8 -> {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              listOf(8, 16, 32, 64).forEach { res ->
                SmallChoiceChip(
                  label = "${res}x",
                  selected = comp.config.screen8x8Resolution == res,
                  accent = AccentCyan,
                  onClick = { onUpdate8x8Config(null, null, res, null) },
                )
              }
            }
            Row(
              modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { onUpdate8x8Config(null, !comp.config.screen8x8KeepTrail, null, null) },
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("Keep Pixel Trail", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
              Checkbox(
                checked = comp.config.screen8x8KeepTrail,
                onCheckedChange = { onUpdate8x8Config(null, it, null, null) },
                colors = CheckboxDefaults.colors(checkedColor = AccentCyan, checkmarkColor = AmoledBlack),
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { onUpdate8x8Config(null, null, null, !comp.config.screen8x8UseVector2Input) },
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("Vector2 Input (Vec)", style = MaterialTheme.typography.labelMedium, color = NodeVectorPurple)
              Checkbox(
                checked = comp.config.screen8x8UseVector2Input,
                onCheckedChange = { onUpdate8x8Config(null, null, null, it) },
                colors = CheckboxDefaults.colors(checkedColor = NodeVectorPurple, checkmarkColor = AmoledBlack),
              )
            }
          }

          ComponentType.COUNTER -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              DbgNumberField(
                label = "Step",
                value = comp.config.counterStep,
                onApply = onUpdateCounterStep,
                modifier = Modifier.weight(1f),
              )
              DbgNumberField(
                label = "Default",
                value = comp.config.counterDefault,
                onApply = onUpdateCounterDefault,
                modifier = Modifier.weight(1f),
              )
            }
          }

          ComponentType.ROUND -> {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
              Text("Decimals:", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
              (0..3).forEach { d ->
                SmallChoiceChip(
                  label = "$d",
                  selected = comp.config.roundDecimals == d,
                  accent = NodeNumberGreen,
                  onClick = { onUpdateRoundDecimals(d) },
                )
              }
            }
            DbgNumberField(
              label = if (isPortWired.contains("in")) "In (WIRED)" else "Const In",
              value = comp.config.constIn,
              enabled = !isPortWired.contains("in"),
              onApply = onUpdateConstIn,
            )
          }

          ComponentType.BUTTON -> {
            Row(
              modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { onUpdateButtonToggleable(!comp.config.buttonToggleable) },
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("Toggle Latch Mode", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
              Checkbox(
                checked = comp.config.buttonToggleable,
                onCheckedChange = onUpdateButtonToggleable,
                colors = CheckboxDefaults.colors(checkedColor = NodeBoolOrange, checkmarkColor = AmoledBlack),
              )
            }
          }

          ComponentType.LAMP -> {
            DbgTextField(
              label = if (isPortWired.contains("color")) "Default Hex (Color Wired)" else "Default Lamp Hex",
              value = comp.config.lampDefaultHex,
              enabled = !isPortWired.contains("color"),
              onApply = { raw ->
                if (raw.trim().removePrefix("#").length in listOf(3, 6)) {
                  onUpdateLampDefaultHex(normalizeHexColor(raw, comp.config.lampDefaultHex))
                }
              },
            )
          }

          ComponentType.RGB_SOURCE -> {
            val rgb = parseHexToRgb(comp.config.rgbSourceHex) ?: Triple(56, 189, 248)
            Text(
              text = "Hex: ${normalizeHexColor(comp.config.rgbSourceHex)} -> RGB(${rgb.first}, ${rgb.second}, ${rgb.third})",
              style = MaterialTheme.typography.labelSmall,
              fontFamily = JetBrainsMonoFontFamily,
              color = NodeRgbCyan,
            )
            DbgTextField(
              label = "Wheel Hex (#RRGGBB)",
              value = comp.config.rgbSourceHex,
              onApply = { raw ->
                if (raw.trim().removePrefix("#").length in listOf(3, 6)) {
                  onUpdateRgbSourceHex(normalizeHexColor(raw, comp.config.rgbSourceHex))
                }
              },
            )
          }

          ComponentType.HEX_ENCODER -> {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              DbgNumberField(
                label = if (isPortWired.contains("in")) "R (Wired)" else "Const R",
                value = comp.config.hexEncoderR.toDouble(),
                enabled = !isPortWired.contains("in"),
                onApply = { r -> onUpdateHexEncoderRgb(r.toInt(), comp.config.hexEncoderG, comp.config.hexEncoderB) },
                modifier = Modifier.weight(1f),
              )
              DbgNumberField(
                label = if (isPortWired.contains("in")) "G (Wired)" else "Const G",
                value = comp.config.hexEncoderG.toDouble(),
                enabled = !isPortWired.contains("in"),
                onApply = { g -> onUpdateHexEncoderRgb(comp.config.hexEncoderR, g.toInt(), comp.config.hexEncoderB) },
                modifier = Modifier.weight(1f),
              )
              DbgNumberField(
                label = if (isPortWired.contains("in")) "B (Wired)" else "Const B",
                value = comp.config.hexEncoderB.toDouble(),
                enabled = !isPortWired.contains("in"),
                onApply = { b -> onUpdateHexEncoderRgb(comp.config.hexEncoderR, comp.config.hexEncoderG, b.toInt()) },
                modifier = Modifier.weight(1f),
              )
            }
          }

          ComponentType.CONSTANT -> {
            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              ConstantMode.entries.forEach { mode ->
                SmallChoiceChip(
                  label = mode.displayName,
                  selected = comp.config.constantMode == mode,
                  accent = AccentCyan,
                  onClick = { onUpdateConstantConfig(mode, null, null, null, null, null, null, null) },
                )
              }
            }
            when (comp.config.constantMode) {
              ConstantMode.NUMBER ->
                DbgNumberField("Number Output", comp.config.constantNumber, {
                  onUpdateConstantConfig(null, it, null, null, null, null, null, null)
                })
              ConstantMode.STRING ->
                DbgTextField("String Output", comp.config.constantString, {
                  onUpdateConstantConfig(null, null, it, null, null, null, null, null)
                })
              ConstantMode.BOOL ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  SmallChoiceChip("TRUE", comp.config.constantBool, NodeBoolOrange) {
                    onUpdateConstantConfig(null, null, null, true, null, null, null, null)
                  }
                  SmallChoiceChip("FALSE", !comp.config.constantBool, NodeBoolOrange) {
                    onUpdateConstantConfig(null, null, null, false, null, null, null, null)
                  }
                }
              ConstantMode.VECTOR2 ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  DbgNumberField("Vec X", comp.config.constantVecX, {
                    onUpdateConstantConfig(null, null, null, null, it, null, null, null)
                  }, modifier = Modifier.weight(1f))
                  DbgNumberField("Vec Y", comp.config.constantVecY, {
                    onUpdateConstantConfig(null, null, null, null, null, it, null, null)
                  }, modifier = Modifier.weight(1f))
                }
              ConstantMode.HEX_COLOR ->
                DbgTextField("Hex Output", comp.config.constantHexColor, { raw ->
                  if (raw.trim().removePrefix("#").length in listOf(3, 6)) {
                    onUpdateConstantConfig(null, null, null, null, null, null, normalizeHexColor(raw, comp.config.constantHexColor), null)
                  }
                })
              ConstantMode.RGB ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  DbgNumberField("R", comp.config.constantRgbR.toDouble(), { r ->
                    onUpdateConstantConfig(null, null, null, null, null, null, null, Triple(r.toInt().coerceIn(0, 255), comp.config.constantRgbG, comp.config.constantRgbB))
                  }, modifier = Modifier.weight(1f))
                  DbgNumberField("G", comp.config.constantRgbG.toDouble(), { g ->
                    onUpdateConstantConfig(null, null, null, null, null, null, null, Triple(comp.config.constantRgbR, g.toInt().coerceIn(0, 255), comp.config.constantRgbB))
                  }, modifier = Modifier.weight(1f))
                  DbgNumberField("B", comp.config.constantRgbB.toDouble(), { b ->
                    onUpdateConstantConfig(null, null, null, null, null, null, null, Triple(comp.config.constantRgbR, comp.config.constantRgbG, b.toInt().coerceIn(0, 255)))
                  }, modifier = Modifier.weight(1f))
                }
              ConstantMode.UNDEFINED -> Unit
            }
          }

          ComponentType.MEMORY_1BIT -> {
            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              ConstantMode.entries.forEach { mode ->
                SmallChoiceChip(
                  label = "Def:${mode.displayName}",
                  selected = comp.config.memoryDefaultMode == mode,
                  accent = AccentCyan,
                  onClick = { onUpdateMemoryDefaultConfig(mode, null, null, null, null, null, null, null) },
                )
              }
            }
            when (comp.config.memoryDefaultMode) {
              ConstantMode.NUMBER ->
                DbgNumberField("Default Number", comp.config.memoryDefaultNumber, {
                  onUpdateMemoryDefaultConfig(null, it, null, null, null, null, null, null)
                })
              ConstantMode.STRING ->
                DbgTextField("Default String", comp.config.memoryDefaultString, {
                  onUpdateMemoryDefaultConfig(null, null, it, null, null, null, null, null)
                })
              ConstantMode.BOOL ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  SmallChoiceChip("TRUE", comp.config.memoryDefaultBool, NodeBoolOrange) {
                    onUpdateMemoryDefaultConfig(null, null, null, true, null, null, null, null)
                  }
                  SmallChoiceChip("FALSE", !comp.config.memoryDefaultBool, NodeBoolOrange) {
                    onUpdateMemoryDefaultConfig(null, null, null, false, null, null, null, null)
                  }
                }
              ConstantMode.VECTOR2 ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  DbgNumberField("Default X", comp.config.memoryDefaultVecX, {
                    onUpdateMemoryDefaultConfig(null, null, null, null, it, null, null, null)
                  }, modifier = Modifier.weight(1f))
                  DbgNumberField("Default Y", comp.config.memoryDefaultVecY, {
                    onUpdateMemoryDefaultConfig(null, null, null, null, null, it, null, null)
                  }, modifier = Modifier.weight(1f))
                }
              ConstantMode.HEX_COLOR ->
                DbgTextField("Default Hex", comp.config.memoryDefaultHexColor, { raw ->
                  if (raw.trim().removePrefix("#").length in listOf(3, 6)) {
                    onUpdateMemoryDefaultConfig(null, null, null, null, null, null, normalizeHexColor(raw, comp.config.memoryDefaultHexColor), null)
                  }
                })
              ConstantMode.RGB ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  DbgNumberField("Def R", comp.config.memoryDefaultRgbR.toDouble(), { r ->
                    onUpdateMemoryDefaultConfig(null, null, null, null, null, null, null, Triple(r.toInt().coerceIn(0, 255), comp.config.memoryDefaultRgbG, comp.config.memoryDefaultRgbB))
                  }, modifier = Modifier.weight(1f))
                  DbgNumberField("Def G", comp.config.memoryDefaultRgbG.toDouble(), { g ->
                    onUpdateMemoryDefaultConfig(null, null, null, null, null, null, null, Triple(comp.config.memoryDefaultRgbR, g.toInt().coerceIn(0, 255), comp.config.memoryDefaultRgbB))
                  }, modifier = Modifier.weight(1f))
                  DbgNumberField("Def B", comp.config.memoryDefaultRgbB.toDouble(), { b ->
                    onUpdateMemoryDefaultConfig(null, null, null, null, null, null, null, Triple(comp.config.memoryDefaultRgbR, comp.config.memoryDefaultRgbG, b.toInt().coerceIn(0, 255)))
                  }, modifier = Modifier.weight(1f))
                }
              ConstantMode.UNDEFINED -> Unit
            }
          }

          ComponentType.MEMORY_8BIT -> {
            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              (1..8).forEach { slot ->
                val active = comp.config.memory8Address == slot
                val hasData = comp.runtime.memory8Slots.containsKey(slot)
                SmallChoiceChip(
                  label = if (hasData) "#$slot*" else "#$slot",
                  selected = active,
                  accent = AccentMemoryTeal,
                  onClick = { onUpdateMemory8Address(slot) },
                )
              }
            }
            val activeSlot = comp.config.memory8Address.coerceIn(1, 8)
            val slotVal = comp.runtime.memory8Slots[activeSlot] ?: SignalValue.Unconnected
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Slot #$activeSlot = ${slotVal.formatShort()}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFontFamily,
                color = AccentMemoryTeal,
              )
              SmallDebuggerPillButton(
                label = "Clear #$activeSlot",
                icon = Icons.Rounded.Delete,
                accent = NodeHexOrange,
                onClick = { onClearMemory8Slot(activeSlot) },
              )
            }
          }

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
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              DbgNumberField(
                label = if (isPortWired.contains("a")) "A (Wired)" else "Const A",
                value = comp.config.constA,
                enabled = !isPortWired.contains("a"),
                onApply = onUpdateConstA,
                modifier = Modifier.weight(1f),
              )
              DbgNumberField(
                label = if (isPortWired.contains("b")) "B (Wired)" else "Const B",
                value = comp.config.constB,
                enabled = !isPortWired.contains("b"),
                onApply = onUpdateConstB,
                modifier = Modifier.weight(1f),
              )
            }
          }

          ComponentType.CLAMP -> {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              DbgNumberField(
                label = if (isPortWired.contains("val")) "Val (Wired)" else "Val",
                value = comp.config.constIn,
                enabled = !isPortWired.contains("val"),
                onApply = onUpdateConstIn,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DbgNumberField(
                  label = if (isPortWired.contains("min")) "Min (Wired)" else "Min",
                  value = comp.config.constA,
                  enabled = !isPortWired.contains("min"),
                  onApply = onUpdateConstA,
                  modifier = Modifier.weight(1f),
                )
                DbgNumberField(
                  label = if (isPortWired.contains("max")) "Max (Wired)" else "Max",
                  value = comp.config.constB,
                  enabled = !isPortWired.contains("max"),
                  onApply = onUpdateConstB,
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }

          ComponentType.ABSOLUTE,
          ComponentType.NEGATE,
          ComponentType.FLOOR,
          ComponentType.CEILING -> {
            DbgNumberField(
              label = if (isPortWired.contains("in")) "In (Wired)" else "Const In",
              value = comp.config.constIn,
              enabled = !isPortWired.contains("in"),
              onApply = onUpdateConstIn,
            )
          }

          ComponentType.STRING_CONCAT,
          ComponentType.STRING_COMPARE_BOOL,
          ComponentType.STRING_COMPARE_STR -> {
            DbgTextField(
              label = if (isPortWired.contains("a")) "A (Wired)" else "Const String A",
              value = comp.config.constStrA,
              enabled = !isPortWired.contains("a"),
              onApply = onUpdateConstStrA,
            )
            DbgTextField(
              label = if (isPortWired.contains("b")) "B (Wired)" else "Const String B",
              value = comp.config.constStrB,
              enabled = !isPortWired.contains("b"),
              onApply = onUpdateConstStrB,
            )
          }

          ComponentType.STRING_LENGTH,
          ComponentType.STRING_REVERSE,
          ComponentType.STRING_LOWERCASE,
          ComponentType.STRING_UPPERCASE -> {
            DbgTextField(
              label =
                if (isPortWired.contains("in")) "Str (Wired)"
                else if (comp.type == ComponentType.STRING_LOWERCASE ||
                  comp.type == ComponentType.STRING_UPPERCASE
                ) {
                  "Const Str"
                } else {
                  "Const String A"
                },
              value = comp.config.constStrIn,
              enabled = !isPortWired.contains("in"),
              onApply = onUpdateConstStrIn,
            )
          }

          ComponentType.STRING_SPLIT -> {
            DbgNumberField(
              label = if (isPortWired.contains("ind")) "Ind (Wired)" else "Const Ind",
              value = comp.config.constA,
              enabled = !isPortWired.contains("ind"),
              onApply = onUpdateConstA,
            )
            DbgTextField(
              label = if (isPortWired.contains("str")) "Str (Wired)" else "Const Str",
              value = comp.config.constStrIn,
              enabled = !isPortWired.contains("str"),
              onApply = onUpdateConstStrIn,
            )
          }

          ComponentType.STRING_SUBSTRING -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              DbgNumberField(
                label = if (isPortWired.contains("ind1")) "ind1 (Wired)" else "Const ind1",
                value = comp.config.constA,
                enabled = !isPortWired.contains("ind1"),
                onApply = onUpdateConstA,
                modifier = Modifier.weight(1f),
              )
              DbgNumberField(
                label = if (isPortWired.contains("ind2")) "ind2 (Wired)" else "Const ind2",
                value = comp.config.constB,
                enabled = !isPortWired.contains("ind2"),
                onApply = onUpdateConstB,
                modifier = Modifier.weight(1f),
              )
            }
            DbgTextField(
              label = if (isPortWired.contains("str")) "Str (Wired)" else "Const Str",
              value = comp.config.constStrIn,
              enabled = !isPortWired.contains("str"),
              onApply = onUpdateConstStrIn,
            )
          }

          ComponentType.STRING_INSERT -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              DbgNumberField(
                label = if (isPortWired.contains("ind1")) "Ind1 (Wired)" else "Const Ind1",
                value = comp.config.constA,
                enabled = !isPortWired.contains("ind1"),
                onApply = onUpdateConstA,
                modifier = Modifier.weight(1f),
              )
              DbgNumberField(
                label = if (isPortWired.contains("ind2")) "Ind2 (Wired)" else "Const Ind2",
                value = comp.config.constB,
                enabled = !isPortWired.contains("ind2"),
                onApply = onUpdateConstB,
                modifier = Modifier.weight(1f),
              )
            }
            DbgTextField(
              label = if (isPortWired.contains("str")) "Str (Wired)" else "Const Str (Insert)",
              value = comp.config.constStrA,
              enabled = !isPortWired.contains("str"),
              onApply = onUpdateConstStrA,
            )
            DbgTextField(
              label = if (isPortWired.contains("srcstr")) "Srcstr (Wired)" else "Const Srcstr",
              value = comp.config.constStrIn,
              enabled = !isPortWired.contains("srcstr"),
              onApply = onUpdateConstStrIn,
            )
          }

          ComponentType.MUX_4,
          ComponentType.MUX_6 -> {
            DbgNumberField(
              label = if (isPortWired.contains("action")) "Action (Wired)" else "Const Action",
              value = comp.config.constIn,
              enabled = !isPortWired.contains("action"),
              onApply = onUpdateConstIn,
            )
          }

          ComponentType.VECTOR2_COMBINER -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              DbgNumberField(
                label = if (isPortWired.contains("x")) "X (Wired)" else "Const X",
                value = comp.config.constA,
                enabled = !isPortWired.contains("x"),
                onApply = onUpdateConstA,
                modifier = Modifier.weight(1f),
              )
              DbgNumberField(
                label = if (isPortWired.contains("y")) "Y (Wired)" else "Const Y",
                value = comp.config.constB,
                enabled = !isPortWired.contains("y"),
                onApply = onUpdateConstB,
                modifier = Modifier.weight(1f),
              )
            }
          }

          ComponentType.VECTOR2_DIST_DIAGONAL,
          ComponentType.VECTOR2_DIST_STRAIGHT -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              DbgNumberField(
                label = if (isPortWired.contains("a")) "Pos A X (Wired)" else "Pos A X",
                value = comp.config.constA,
                enabled = !isPortWired.contains("a"),
                onApply = onUpdateConstA,
                modifier = Modifier.weight(1f),
              )
              DbgNumberField(
                label = if (isPortWired.contains("a")) "Pos A Y (Wired)" else "Pos A Y",
                value = comp.config.constB,
                enabled = !isPortWired.contains("a"),
                onApply = onUpdateConstB,
                modifier = Modifier.weight(1f),
              )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              DbgNumberField(
                label = if (isPortWired.contains("b")) "Pos B X (Wired)" else "Pos B X",
                value = comp.config.constVecBX,
                enabled = !isPortWired.contains("b"),
                onApply = onUpdateConstVecBX,
                modifier = Modifier.weight(1f),
              )
              DbgNumberField(
                label = if (isPortWired.contains("b")) "Pos B Y (Wired)" else "Pos B Y",
                value = comp.config.constVecBY,
                enabled = !isPortWired.contains("b"),
                onApply = onUpdateConstVecBY,
                modifier = Modifier.weight(1f),
              )
            }
          }

          ComponentType.VECTOR2_SPLIT,
          ComponentType.VECTOR2_NORMALIZE,
          ComponentType.VECTOR2_MAGNITUDE -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              DbgNumberField(
                label = if (isPortWired.contains("in")) "X (Vec Wired)" else "Const X",
                value = comp.config.constA,
                enabled = !isPortWired.contains("in"),
                onApply = onUpdateConstA,
                modifier = Modifier.weight(1f),
              )
              DbgNumberField(
                label = if (isPortWired.contains("in")) "Y (Vec Wired)" else "Const Y",
                value = comp.config.constB,
                enabled = !isPortWired.contains("in"),
                onApply = onUpdateConstB,
                modifier = Modifier.weight(1f),
              )
            }
          }

          ComponentType.TOUCHSCREEN,
          ComponentType.TOUCHSCREEN_COMPONENT -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              DbgNumberField(
                label = "Tap X",
                value = comp.runtime.touchX,
                onApply = { newX -> onUpdateTouchscreenCoords(newX, comp.runtime.touchY) },
                modifier = Modifier.weight(1f),
              )
              DbgNumberField(
                label = "Tap Y",
                value = comp.runtime.touchY,
                onApply = { newY -> onUpdateTouchscreenCoords(comp.runtime.touchX, newY) },
                modifier = Modifier.weight(1f),
              )
            }
          }

          else -> Unit
        }
      }
    }
  }
}

@Composable
fun DebuggerWiringToolTab(
  components: List<CircuitComponent>,
  wires: List<Wire>,
  onConnectNodes: (NodeRef, NodeRef) -> Unit,
  onRemoveWire: (String) -> Unit,
  onStepTick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val outputPorts =
    remember(components) {
      components.flatMap { c ->
        c.effectivePorts().filter { it.direction == NodeDirection.OUTPUT }.map { p -> c to p }
      }
    }
  val inputPorts =
    remember(components) {
      components.flatMap { c ->
        c.effectivePorts().filter { it.direction == NodeDirection.INPUT }.map { p -> c to p }
      }
    }

  var srcIdx by remember(outputPorts.size) { mutableStateOf(0) }
  var dstIdx by remember(inputPorts.size) { mutableStateOf(0) }
  var srcMenuOpen by remember { mutableStateOf(false) }
  var dstMenuOpen by remember { mutableStateOf(false) }

  val selectedSrc = outputPorts.getOrNull(srcIdx.coerceIn(0, (outputPorts.size - 1).coerceAtLeast(0)))
  val selectedDst = inputPorts.getOrNull(dstIdx.coerceIn(0, (inputPorts.size - 1).coerceAtLeast(0)))
  val validation =
    remember(selectedSrc, selectedDst) {
      if (selectedSrc != null && selectedDst != null) {
        CircuitSimulator.validateWire(selectedSrc.first, selectedSrc.second, selectedDst.first, selectedDst.second)
      } else {
        null
      }
    }

  Column(
    modifier = modifier.testTag("debugger_tools_wiring"),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(10.dp))
          .background(SurfaceCard)
          .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
          .padding(horizontal = 10.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column {
        Text("Wiring Tool & Bus Inspector", style = MaterialTheme.typography.labelLarge, color = TextPrimary, fontWeight = FontWeight.Bold)
        Text("${wires.size} active wire(s) • ${outputPorts.size} Out / ${inputPorts.size} In", style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFontFamily, color = TextMuted)
      }
      SmallDebuggerPillButton(
        label = "Step +1 Tick",
        icon = Icons.Rounded.PlayArrow,
        accent = ActionConfirmGreen,
        testTag = "dbg_step_tick_wiring",
        onClick = onStepTick,
      )
    }

    if (components.isEmpty()) {
      EmptyBoardToolHint(
        title = "Canvas Has No Nodes",
        body = "Place at least two components on the canvas to probe wiring rules, inspect live bus signals, or connect/disconnect wires directly.",
      )
    } else {
      // Interactive Wire Probe / Connect Box
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceCard)
            .border(1.dp, BorderActive, RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text("Probe & Connect Wire", style = MaterialTheme.typography.labelMedium, color = AccentCyan, fontWeight = FontWeight.Bold)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
          Box(modifier = Modifier.weight(1f)) {
            PortPickerButton(
              title = "From Output",
              value = selectedSrc?.let { "${it.first.type.shortLabel}.${it.second.label}" } ?: "None",
              accent = selectedSrc?.second?.signalType?.color ?: TextMuted,
              onClick = { if (outputPorts.isNotEmpty()) srcMenuOpen = true },
            )
            DropdownMenu(expanded = srcMenuOpen, onDismissRequest = { srcMenuOpen = false }) {
              outputPorts.forEachIndexed { idx, (c, p) ->
                DropdownMenuItem(
                  text = { Text("${c.type.shortLabel}(${c.gridX},${c.gridY}).${p.label} [${p.signalType.displayName}]") },
                  onClick = { srcIdx = idx; srcMenuOpen = false },
                )
              }
            }
          }

          Box(modifier = Modifier.weight(1f)) {
            PortPickerButton(
              title = "To Input",
              value = selectedDst?.let { "${it.first.type.shortLabel}.${it.second.label}" } ?: "None",
              accent = selectedDst?.second?.signalType?.color ?: TextMuted,
              onClick = { if (inputPorts.isNotEmpty()) dstMenuOpen = true },
            )
            DropdownMenu(expanded = dstMenuOpen, onDismissRequest = { dstMenuOpen = false }) {
              inputPorts.forEachIndexed { idx, (c, p) ->
                DropdownMenuItem(
                  text = { Text("${c.type.shortLabel}(${c.gridX},${c.gridY}).${p.label} [${p.signalType.displayName}]") },
                  onClick = { dstIdx = idx; dstMenuOpen = false },
                )
              }
            }
          }
        }

        if (validation != null && selectedSrc != null && selectedDst != null) {
          val isValid = validation is WireValidationResult.Valid
          val statusText =
            when (validation) {
              is WireValidationResult.Valid -> "Valid (${selectedSrc.second.signalType.displayName} -> ${selectedDst.second.signalType.displayName})"
              is WireValidationResult.Invalid -> validation.reason
            }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = statusText,
              style = MaterialTheme.typography.labelSmall,
              color = if (isValid) ActionConfirmGreen else ErrorRed,
              modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            SmallDebuggerPillButton(
              label = "Connect",
              icon = Icons.Rounded.AddLink,
              accent = if (isValid) ActionConfirmGreen else TextMuted,
              onClick = {
                if (isValid) {
                  onConnectNodes(
                    NodeRef(selectedSrc.first.id, selectedSrc.second.id),
                    NodeRef(selectedDst.first.id, selectedDst.second.id),
                  )
                }
              },
            )
          }
        }
      }

      // Live Wire Table
      LazyColumn(
        modifier = Modifier.weight(1f).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        if (wires.isEmpty()) {
          item {
            Box(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .background(SurfaceCard)
                  .padding(14.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text("No wires on canvas yet. Use Probe & Connect above.", style = MaterialTheme.typography.labelMedium, color = TextMuted)
            }
          }
        } else {
          items(wires, key = { it.id }) { wire ->
            val fromComp = components.find { it.id == wire.fromComponentId }
            val toComp = components.find { it.id == wire.toComponentId }
            val fromPort = fromComp?.effectivePorts()?.find { it.id == wire.fromPortId }
            val toPort = toComp?.effectivePorts()?.find { it.id == wire.toPortId }
            val signal = fromComp?.runtime?.outputs?.get(wire.fromPortId) ?: SignalValue.Unconnected
            val portColor = fromPort?.signalType?.color ?: AccentCyan

            Row(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .background(SurfaceCard)
                  .border(1.dp, portColor.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                  .padding(horizontal = 10.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "${fromComp?.type?.shortLabel ?: "?"}.${fromPort?.label ?: wire.fromPortId}  ->  ${toComp?.type?.shortLabel ?: "?"}.${toPort?.label ?: wire.toPortId}",
                  style = MaterialTheme.typography.labelMedium,
                  color = TextPrimary,
                  fontWeight = FontWeight.SemiBold,
                )
                Text(
                  text = "Signal: ${signal.formatShort()} (${fromPort?.signalType?.displayName ?: "?"})",
                  style = MaterialTheme.typography.labelSmall,
                  fontFamily = JetBrainsMonoFontFamily,
                  color = portColor,
                )
              }
              IconButton(onClick = { onRemoveWire(wire.id) }) {
                Icon(Icons.Rounded.LinkOff, contentDescription = "Disconnect wire", tint = ErrorRed, modifier = Modifier.size(18.dp))
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PortPickerButton(
  title: String,
  value: String,
  accent: Color,
  onClick: () -> Unit,
) {
  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .heightIn(min = 48.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(AmoledBlack)
        .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
        .clickable(onClick = onClick)
        .padding(horizontal = 10.dp, vertical = 6.dp),
  ) {
    Text(title, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = TextMuted)
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(value, style = MaterialTheme.typography.labelMedium, fontFamily = JetBrainsMonoFontFamily, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
      Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
    }
  }
}

@Composable
private fun EmptyBoardToolHint(title: String, body: String) {
  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .background(SurfaceCard)
        .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
        .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
    Text(body, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
  }
}

@Composable
private fun SmallDebuggerPillButton(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  accent: Color,
  testTag: String? = null,
  onClick: () -> Unit,
) {
  Row(
    modifier =
      Modifier
        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
        .heightIn(min = 38.dp)
        .clip(RoundedCornerShape(9.dp))
        .background(accent.copy(alpha = 0.14f))
        .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(9.dp))
        .clickable(onClick = onClick)
        .padding(horizontal = 10.dp, vertical = 6.dp),
    horizontalArrangement = Arrangement.spacedBy(4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(15.dp))
    Text(label, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.SemiBold)
  }
}

@Composable
private fun SmallChoiceChip(
  label: String,
  selected: Boolean,
  accent: Color,
  onClick: () -> Unit,
) {
  Box(
    modifier =
      Modifier
        .heightIn(min = 34.dp)
        .clip(RoundedCornerShape(8.dp))
        .background(if (selected) accent.copy(alpha = 0.2f) else SurfaceElevated)
        .border(1.dp, if (selected) accent else BorderSubtle, RoundedCornerShape(8.dp))
        .clickable(onClick = onClick)
        .padding(horizontal = 10.dp, vertical = 6.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(label, style = MaterialTheme.typography.labelSmall, color = if (selected) accent else TextSecondary, fontWeight = FontWeight.SemiBold)
  }
}

@Composable
private fun DbgNumberField(
  label: String,
  value: Double,
  onApply: (Double) -> Unit,
  enabled: Boolean = true,
  modifier: Modifier = Modifier,
) {
  var text by remember(value) { mutableStateOf(formatNumberClean(value)) }
  LaunchedEffect(value) { text = formatNumberClean(value) }
  OutlinedTextField(
    value = text,
    onValueChange = { raw ->
      text = raw
      raw.toDoubleOrNull()?.let(onApply)
    },
    enabled = enabled,
    singleLine = true,
    label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    colors =
      OutlinedTextFieldDefaults.colors(
        focusedBorderColor = NodeNumberGreen,
        unfocusedBorderColor = BorderSubtle,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        disabledTextColor = TextMuted,
        disabledBorderColor = BorderSubtle.copy(alpha = 0.5f),
      ),
    modifier = modifier.fillMaxWidth(),
  )
}

@Composable
private fun DbgTextField(
  label: String,
  value: String,
  onApply: (String) -> Unit,
  enabled: Boolean = true,
  modifier: Modifier = Modifier,
) {
  var text by remember(value) { mutableStateOf(value) }
  LaunchedEffect(value) { if (text != value) text = value }
  OutlinedTextField(
    value = text,
    onValueChange = { raw ->
      text = raw
      onApply(raw)
    },
    enabled = enabled,
    singleLine = true,
    label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
    colors =
      OutlinedTextFieldDefaults.colors(
        focusedBorderColor = NodeStringAmber,
        unfocusedBorderColor = BorderSubtle,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        disabledTextColor = TextMuted,
        disabledBorderColor = BorderSubtle.copy(alpha = 0.5f),
      ),
    modifier = modifier.fillMaxWidth(),
  )
}
