package com.example.circuit.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cable
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Monitor
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.circuit.model.CircuitComponent
import com.example.circuit.model.ComponentCategory
import com.example.circuit.model.ComponentType
import com.example.circuit.model.NodeDirection
import com.example.circuit.model.PendingBuildPlacement
import com.example.circuit.model.SignalValue
import com.example.circuit.model.ToolMode
import com.example.circuit.model.Wire
import com.example.circuit.model.formatNumberClean
import com.example.circuit.model.formatShort
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.ActionCancelGray
import com.example.ui.theme.ActionConfirmGreen
import com.example.ui.theme.ActionRotateBlue
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.BorderActive
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NodeBoolOrange
import com.example.ui.theme.NodeNumberGreen
import com.example.ui.theme.NodeUniversalWhite
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfacePanel
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun RightBuildControls(
  pendingPlacement: PendingBuildPlacement?,
  onConfirm: () -> Unit,
  onCancel: () -> Unit,
  onRotate: () -> Unit,
  modifier: Modifier = Modifier,
) {
  AnimatedVisibility(
    visible = pendingPlacement != null,
    enter = fadeIn() + slideInHorizontally { it },
    exit = fadeOut() + slideOutHorizontally { it },
    modifier = modifier,
  ) {
    val isValid = pendingPlacement?.isValidSpot ?: false
    Column(
      modifier = Modifier.padding(end = 14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Confirm (Green Check button)
      Box(
        modifier =
          Modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(if (isValid) ActionConfirmGreen else ActionConfirmGreen.copy(alpha = 0.35f))
            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
            .clickable(onClick = onConfirm)
            .testTag("build_confirm_button"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.Check,
          contentDescription = stringResource(R.string.action_confirm),
          tint = AmoledBlack,
          modifier = Modifier.size(26.dp),
        )
      }

      // Cancel (Gray X button)
      Box(
        modifier =
          Modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(ActionCancelGray)
            .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
            .clickable(onClick = onCancel)
            .testTag("build_cancel_button"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.Close,
          contentDescription = stringResource(R.string.action_cancel),
          tint = TextPrimary,
          modifier = Modifier.size(24.dp),
        )
      }

      // Rotate (Rotation button)
      Box(
        modifier =
          Modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(SurfaceElevated)
            .border(1.dp, ActionRotateBlue.copy(alpha = 0.65f), CircleShape)
            .clickable(onClick = onRotate)
            .testTag("build_rotate_button"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.RotateRight,
          contentDescription = stringResource(R.string.action_rotate),
          tint = ActionRotateBlue,
          modifier = Modifier.size(24.dp),
        )
      }
    }
  }
}

@Composable
fun BottomCircuitDock(
  activeTool: ToolMode,
  activeCategory: ComponentCategory,
  selectedBuildType: ComponentType,
  selectedComponent: CircuitComponent?,
  wires: List<Wire>,
  statusHint: String?,
  statusHintIsError: Boolean,
  onSelectTool: (ToolMode) -> Unit,
  onSelectCategory: (ComponentCategory) -> Unit,
  onSelectBuildType: (ComponentType) -> Unit,
  onRotateSelected: () -> Unit,
  onDeleteSelected: () -> Unit,
  onClearWiresSelected: () -> Unit,
  onUpdateCounterStep: (String, Double) -> Unit,
  onResetCounter: (String) -> Unit,
  onUpdateButtonToggleable: (String, Boolean) -> Unit,
  onUpdateScreenCustomText: (String, String) -> Unit,
  onUpdate8x8Config: (String, Long?, Boolean?) -> Unit,
  onUpdateRoundDecimals: (String, Int) -> Unit,
  onClear8x8Pixels: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.fillMaxWidth().navigationBarsPadding(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // Transient wiring/placement hint just above bottom dock (never at the top!)
    AnimatedVisibility(
      visible = !statusHint.isNullOrBlank(),
      enter = fadeIn() + slideInVertically { it / 2 },
      exit = fadeOut() + slideOutVertically { it / 2 },
    ) {
      if (!statusHint.isNullOrBlank()) {
        Box(
          modifier =
            Modifier
              .padding(bottom = 8.dp, start = 16.dp, end = 16.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(if (statusHintIsError) ErrorRed.copy(alpha = 0.2f) else SurfacePanel)
              .border(
                1.dp,
                if (statusHintIsError) ErrorRed else BorderSubtle,
                RoundedCornerShape(10.dp),
              )
              .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
          Text(
            text = statusHint,
            style = MaterialTheme.typography.labelMedium,
            color = if (statusHintIsError) ErrorRed else TextPrimary,
          )
        }
      }
    }

    // Build Panel with connected Category Logos on top
    AnimatedVisibility(
      visible = activeTool == ToolMode.BUILD,
      enter = fadeIn() + slideInVertically { it / 2 },
      exit = fadeOut() + slideOutVertically { it / 2 },
    ) {
      BuildPanelWithConnectedCategories(
        activeCategory = activeCategory,
        selectedBuildType = selectedBuildType,
        onSelectCategory = onSelectCategory,
        onSelectBuildType = onSelectBuildType,
      )
    }

    // Partial Configuration Panel
    AnimatedVisibility(
      visible = activeTool == ToolMode.CONFIGURE,
      enter = fadeIn() + slideInVertically { it / 2 },
      exit = fadeOut() + slideOutVertically { it / 2 },
    ) {
      ConfigurationPartialPanel(
        selectedComponent = selectedComponent,
        wires = wires,
        onRotateSelected = onRotateSelected,
        onDeleteSelected = onDeleteSelected,
        onClearWiresSelected = onClearWiresSelected,
        onUpdateCounterStep = onUpdateCounterStep,
        onResetCounter = onResetCounter,
        onUpdateButtonToggleable = onUpdateButtonToggleable,
        onUpdateScreenCustomText = onUpdateScreenCustomText,
        onUpdate8x8Config = onUpdate8x8Config,
        onUpdateRoundDecimals = onUpdateRoundDecimals,
        onClear8x8Pixels = onClear8x8Pixels,
      )
    }

    // Main Tool Switcher Dock (Build, Wiring, Configuration)
    Row(
      modifier =
        Modifier
          .padding(horizontal = 16.dp, vertical = 8.dp)
          .clip(RoundedCornerShape(18.dp))
          .background(SurfacePanel)
          .border(1.dp, BorderSubtle, RoundedCornerShape(18.dp))
          .padding(horizontal = 8.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      ToolChipButton(
        label = stringResource(R.string.tool_build),
        icon = Icons.Rounded.GridView,
        selected = activeTool == ToolMode.BUILD,
        accentColor = ActionConfirmGreen,
        testTag = "tool_build_button",
        onClick = { onSelectTool(ToolMode.BUILD) },
      )
      ToolChipButton(
        label = stringResource(R.string.tool_wire),
        icon = Icons.Rounded.Cable,
        selected = activeTool == ToolMode.WIRING,
        accentColor = NodeBoolOrange,
        testTag = "tool_wire_button",
        onClick = { onSelectTool(ToolMode.WIRING) },
      )
      ToolChipButton(
        label = stringResource(R.string.tool_config),
        icon = Icons.Rounded.Tune,
        selected = activeTool == ToolMode.CONFIGURE,
        accentColor = AccentCyan,
        testTag = "tool_config_button",
        onClick = { onSelectTool(ToolMode.CONFIGURE) },
      )
    }
  }
}

@Composable
private fun ToolChipButton(
  label: String,
  icon: ImageVector,
  selected: Boolean,
  accentColor: Color,
  testTag: String,
  onClick: () -> Unit,
) {
  Row(
    modifier =
      Modifier
        .heightIn(min = 48.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(if (selected) accentColor.copy(alpha = 0.16f) else Color.Transparent)
        .border(
          width = if (selected) 1.dp else 0.dp,
          color = if (selected) accentColor.copy(alpha = 0.7f) else Color.Transparent,
          shape = RoundedCornerShape(12.dp),
        )
        .clickable(onClick = onClick)
        .padding(horizontal = 14.dp, vertical = 10.dp)
        .testTag(testTag),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = if (selected) accentColor else TextSecondary,
      modifier = Modifier.size(19.dp),
    )
    Text(
      text = label,
      style = MaterialTheme.typography.titleSmall,
      color = if (selected) accentColor else TextSecondary,
      fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
    )
  }
}

@Composable
private fun BuildPanelWithConnectedCategories(
  activeCategory: ComponentCategory,
  selectedBuildType: ComponentType,
  onSelectCategory: (ComponentCategory) -> Unit,
  onSelectBuildType: (ComponentType) -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // Connected Category Logos sitting flush on top of the Build Panel
    Row(
      modifier = Modifier.padding(horizontal = 6.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      verticalAlignment = Alignment.Bottom,
    ) {
      for (category in ComponentCategory.entries) {
        val isSelected = category == activeCategory
        val icon =
          when (category) {
            ComponentCategory.DISPLAYS -> Icons.Rounded.Monitor
            ComponentCategory.MATH -> Icons.Rounded.Calculate
            ComponentCategory.GATES -> Icons.Rounded.Memory
            ComponentCategory.CONTROL -> Icons.Rounded.TouchApp
          }
        val accent =
          when (category) {
            ComponentCategory.DISPLAYS -> NodeUniversalWhite
            ComponentCategory.MATH -> NodeNumberGreen
            ComponentCategory.GATES -> NodeBoolOrange
            ComponentCategory.CONTROL -> AccentCyan
          }

        Row(
          modifier =
            Modifier
              .heightIn(min = 48.dp)
              .animateContentSize(
                animationSpec =
                  spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                  ),
              )
              .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
              .background(if (isSelected) SurfacePanel else SurfaceCard.copy(alpha = 0.85f))
              .border(
                width = 1.dp,
                color = if (isSelected) accent.copy(alpha = 0.65f) else BorderSubtle,
                shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
              )
              .clickable { onSelectCategory(category) }
              .padding(horizontal = 14.dp, vertical = 10.dp)
              .testTag("category_${category.name.lowercase()}"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = icon,
            contentDescription = category.displayName,
            tint = if (isSelected) accent else TextSecondary,
            modifier = Modifier.size(20.dp),
          )
          AnimatedVisibility(
            visible = isSelected,
            enter = expandHorizontally() + fadeIn(),
            exit = shrinkHorizontally() + fadeOut(),
          ) {
            Text(
              text = category.displayName,
              style = MaterialTheme.typography.titleSmall,
              color = accent,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
            )
          }
        }
      }
    }

    // Build Panel body connected directly underneath
    Box(
      modifier =
        Modifier
          .widthIn(max = 600.dp)
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .background(SurfacePanel)
          .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp))
          .padding(horizontal = 10.dp, vertical = 10.dp),
    ) {
      val items = remember(activeCategory) {
        ComponentType.entries.filter { it.category == activeCategory }
      }
      val hasMiniCategories = remember(items) { items.any { it.miniCategory != null } }

      if (hasMiniCategories) {
        val grouped =
          remember(items, activeCategory) {
            val defaultLabel =
              when (activeCategory) {
                ComponentCategory.GATES -> "Logic"
                ComponentCategory.CONTROL -> "Input"
                else -> "General"
              }
            val ungrouped = items.filter { it.miniCategory == null }
            val byMini = items.filter { it.miniCategory != null }.groupBy { it.miniCategory!! }
            buildList {
              if (ungrouped.isNotEmpty()) {
                add(defaultLabel to ungrouped)
              }
              byMini.forEach { (miniName, groupItems) ->
                add("($miniName)" to groupItems)
              }
            }
          }

        val categoryAccent =
          when (activeCategory) {
            ComponentCategory.DISPLAYS -> NodeUniversalWhite
            ComponentCategory.MATH -> NodeNumberGreen
            ComponentCategory.GATES -> NodeBoolOrange
            ComponentCategory.CONTROL -> AccentCyan
          }

        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.Bottom,
        ) {
          grouped.forEachIndexed { index, (groupTitle, groupItems) ->
            if (index > 0) {
              Box(
                modifier =
                  Modifier
                    .padding(horizontal = 2.dp, vertical = 6.dp)
                    .width(1.dp)
                    .height(64.dp)
                    .background(BorderSubtle),
              )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = groupTitle,
                style = MaterialTheme.typography.labelSmall,
                color = if (groupTitle.startsWith("(")) categoryAccent else TextMuted,
                modifier = Modifier.padding(start = 4.dp),
              )
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                groupItems.forEach { type ->
                  BuildComponentTile(
                    type = type,
                    selected = type == selectedBuildType,
                    onClick = { onSelectBuildType(type) },
                  )
                }
              }
            }
          }
        }
      } else {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items.forEach { type ->
            BuildComponentTile(
              type = type,
              selected = type == selectedBuildType,
              onClick = { onSelectBuildType(type) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun BuildComponentTile(
  type: ComponentType,
  selected: Boolean,
  onClick: () -> Unit,
) {
  val accent =
    when (type.category) {
      ComponentCategory.DISPLAYS -> NodeUniversalWhite
      ComponentCategory.MATH -> NodeNumberGreen
      ComponentCategory.GATES -> NodeBoolOrange
      ComponentCategory.CONTROL -> AccentCyan
    }

  Column(
    modifier =
      Modifier
        .width(86.dp)
        .heightIn(min = 74.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(if (selected) accent.copy(alpha = 0.14f) else SurfaceCard)
        .border(
          width = if (selected) 1.5.dp else 1.dp,
          color = if (selected) accent else BorderSubtle,
          shape = RoundedCornerShape(12.dp),
        )
        .clickable(onClick = onClick)
        .padding(horizontal = 8.dp, vertical = 8.dp)
        .testTag("build_item_${type.name.lowercase()}"),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = type.shortLabel,
      style = MaterialTheme.typography.titleMedium,
      fontFamily = JetBrainsMonoFontFamily,
      color = if (selected) accent else TextPrimary,
      fontWeight = FontWeight.Bold,
    )
    Text(
      text = type.displayName,
      style = MaterialTheme.typography.labelSmall,
      color = TextSecondary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
      type.ports.forEach { port ->
        val isInput = port.direction == NodeDirection.INPUT
        Box(
          modifier =
            Modifier
              .size(7.dp)
              .clip(CircleShape)
              .background(if (isInput) port.signalType.color else AmoledBlack)
              .border(1.2.dp, port.signalType.color, CircleShape),
        )
      }
    }
  }
}

@Composable
private fun ConfigurationPartialPanel(
  selectedComponent: CircuitComponent?,
  wires: List<Wire>,
  onRotateSelected: () -> Unit,
  onDeleteSelected: () -> Unit,
  onClearWiresSelected: () -> Unit,
  onUpdateCounterStep: (String, Double) -> Unit,
  onResetCounter: (String) -> Unit,
  onUpdateButtonToggleable: (String, Boolean) -> Unit,
  onUpdateScreenCustomText: (String, String) -> Unit,
  onUpdate8x8Config: (String, Long?, Boolean?) -> Unit,
  onUpdateRoundDecimals: (String, Int) -> Unit,
  onClear8x8Pixels: (String) -> Unit,
) {
  Box(
    modifier =
      Modifier
        .widthIn(max = 600.dp)
        .fillMaxWidth()
        .padding(horizontal = 10.dp)
        .clip(RoundedCornerShape(18.dp))
        .background(SurfacePanel)
        .border(1.dp, AccentCyan.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
        .padding(14.dp)
        .testTag("configuration_panel"),
  ) {
    if (selectedComponent == null) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Tap a component on the grid to configure it",
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
        )
      }
    } else {
      val comp = selectedComponent
      Column(
        modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        // Common Header: Name + Rotate / Unwire / Delete actions
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = comp.type.displayName,
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
            )
            Text(
              text = "Grid (${comp.gridX}, ${comp.gridY}) • ${(comp.rotationSteps % 4) * 90}°",
              style = MaterialTheme.typography.labelSmall,
              color = TextMuted,
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            IconButton(
              onClick = onRotateSelected,
              modifier = Modifier.size(48.dp).testTag("config_rotate_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.RotateRight,
                contentDescription = stringResource(R.string.action_rotate),
                tint = ActionRotateBlue,
              )
            }
            IconButton(
              onClick = onClearWiresSelected,
              modifier = Modifier.size(48.dp).testTag("config_unwire_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.LinkOff,
                contentDescription = "Disconnect wires",
                tint = TextSecondary,
              )
            }
            IconButton(
              onClick = onDeleteSelected,
              modifier = Modifier.size(48.dp).testTag("config_delete_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = stringResource(R.string.action_delete),
                tint = ErrorRed,
              )
            }
          }
        }

        // Specific component configuration controls
        when (comp.type) {
          ComponentType.COUNTER -> {
            CounterConfigSection(
              comp = comp,
              onUpdateStep = { onUpdateCounterStep(comp.id, it) },
              onReset = { onResetCounter(comp.id) },
            )
          }
          ComponentType.BUTTON -> {
            ButtonConfigSection(
              comp = comp,
              onToggleableChanged = { onUpdateButtonToggleable(comp.id, it) },
            )
          }
          ComponentType.SCREEN -> {
            val isWired = wires.any { it.toComponentId == comp.id && it.toPortId == "in" }
            ScreenConfigSection(
              comp = comp,
              isWired = isWired,
              onCustomTextChanged = { onUpdateScreenCustomText(comp.id, it) },
            )
          }
          ComponentType.SCREEN_8X8 -> {
            Screen8x8ConfigSection(
              comp = comp,
              onUpdateConfig = { color, trail -> onUpdate8x8Config(comp.id, color, trail) },
              onClearPixels = { onClear8x8Pixels(comp.id) },
            )
          }
          ComponentType.ROUND -> {
            RoundConfigSection(
              comp = comp,
              onUpdateDecimals = { onUpdateRoundDecimals(comp.id, it) },
            )
          }
          else -> {
            val outText = (comp.runtime.outputs["out"] ?: SignalValue.Unconnected).formatShort()
            Row(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .background(SurfaceCard)
                  .padding(horizontal = 12.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Current Output",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
              )
              Text(
                text = outText,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = JetBrainsMonoFontFamily,
                color = AccentCyan,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CounterConfigSection(
  comp: CircuitComponent,
  onUpdateStep: (Double) -> Unit,
  onReset: () -> Unit,
) {
  var stepInput by remember(comp.id, comp.config.counterStep) {
    mutableStateOf(formatNumberClean(comp.config.counterStep))
  }

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Increment Amount (+1 Input)",
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
      )
      Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = { onUpdateStep(comp.config.counterStep - 1.0) },
          modifier =
            Modifier
              .size(48.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(SurfaceCard)
              .testTag("counter_step_minus"),
        ) {
          Icon(Icons.Rounded.Remove, contentDescription = "Decrease step", tint = TextPrimary)
        }

        OutlinedTextField(
          value = stepInput,
          onValueChange = { raw ->
            stepInput = raw
            raw.toDoubleOrNull()?.let { parsed -> onUpdateStep(parsed) }
          },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          textStyle =
            MaterialTheme.typography.titleMedium.copy(
              fontFamily = JetBrainsMonoFontFamily,
              color = NodeNumberGreen,
            ),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedBorderColor = NodeNumberGreen,
              unfocusedBorderColor = BorderSubtle,
              focusedContainerColor = AmoledBlack,
              unfocusedContainerColor = AmoledBlack,
            ),
          modifier = Modifier.width(86.dp).testTag("counter_step_input"),
        )

        IconButton(
          onClick = { onUpdateStep(comp.config.counterStep + 1.0) },
          modifier =
            Modifier
              .size(48.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(SurfaceCard)
              .testTag("counter_step_plus"),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = "Increase step", tint = TextPrimary)
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(1.0, 2.0, 5.0, 10.0).forEach { preset ->
          val active = kotlin.math.abs(comp.config.counterStep - preset) < 1e-6
          Box(
            modifier =
              Modifier
                .heightIn(min = 36.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (active) NodeNumberGreen.copy(alpha = 0.2f) else SurfaceCard)
                .border(1.dp, if (active) NodeNumberGreen else BorderSubtle, RoundedCornerShape(8.dp))
                .clickable { onUpdateStep(preset) }
                .padding(horizontal = 10.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "+${preset.toInt()}",
              style = MaterialTheme.typography.labelMedium,
              color = if (active) NodeNumberGreen else TextSecondary,
            )
          }
        }
      }

      Button(
        onClick = onReset,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = SurfaceElevated,
            contentColor = NodeBoolOrange,
          ),
        modifier = Modifier.heightIn(min = 40.dp).testTag("counter_reset_button"),
      ) {
        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(stringResource(R.string.action_reset), fontSize = 12.sp)
      }
    }
  }
}

@Composable
private fun ButtonConfigSection(
  comp: CircuitComponent,
  onToggleableChanged: (Boolean) -> Unit,
) {
  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .background(SurfaceCard)
        .padding(horizontal = 12.dp, vertical = 10.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = "Toggleable Mode",
        style = MaterialTheme.typography.titleSmall,
        color = TextPrimary,
      )
      Text(
        text =
          if (comp.config.buttonToggleable) {
            "Stays ON/OFF each tap"
          } else {
            "Sends brief Bool pulse on tap"
          },
        style = MaterialTheme.typography.labelSmall,
        color = TextSecondary,
      )
    }
    Switch(
      checked = comp.config.buttonToggleable,
      onCheckedChange = onToggleableChanged,
      colors =
        SwitchDefaults.colors(
          checkedThumbColor = AmoledBlack,
          checkedTrackColor = NodeBoolOrange,
          uncheckedThumbColor = TextSecondary,
          uncheckedTrackColor = SurfaceElevated,
        ),
      modifier = Modifier.testTag("button_toggleable_switch"),
    )
  }
}

@Composable
private fun ScreenConfigSection(
  comp: CircuitComponent,
  isWired: Boolean,
  onCustomTextChanged: (String) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    OutlinedTextField(
      value = comp.config.customDisplayText,
      onValueChange = { onCustomTextChanged(it.take(10)) },
      label = { Text("Custom Display (when unwired)") },
      placeholder = { Text("e.g. READY or 42") },
      singleLine = true,
      textStyle =
        MaterialTheme.typography.bodyLarge.copy(
          fontFamily = JetBrainsMonoFontFamily,
          color = TextPrimary,
        ),
      colors =
        OutlinedTextFieldDefaults.colors(
          focusedBorderColor = AccentCyan,
          unfocusedBorderColor = BorderSubtle,
          focusedContainerColor = AmoledBlack,
          unfocusedContainerColor = AmoledBlack,
          focusedLabelColor = AccentCyan,
          unfocusedLabelColor = TextSecondary,
        ),
      modifier = Modifier.fillMaxWidth().testTag("screen_custom_text_input"),
    )
    if (isWired) {
      Text(
        text = "Input wired — showing live signal instead of custom display",
        style = MaterialTheme.typography.labelSmall,
        color = NodeBoolOrange,
      )
    }
  }
}

@Composable
private fun Screen8x8ConfigSection(
  comp: CircuitComponent,
  onUpdateConfig: (Long?, Boolean?) -> Unit,
  onClearPixels: () -> Unit,
) {
  val colors =
    listOf(
      "White" to 0xFFFFFFFFL,
      "Green" to 0xFF00E676L,
      "Orange" to 0xFFFF9100L,
      "Cyan" to 0xFF38BDF8L,
    )
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Pixel Color",
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        colors.forEach { (name, argb) ->
          val selected = comp.config.screen8x8ColorArgb == argb
          Box(
            modifier =
              Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(Color(argb))
                .border(
                  width = if (selected) 2.5.dp else 1.dp,
                  color = if (selected) AccentCyan else BorderActive,
                  shape = CircleShape,
                )
                .clickable { onUpdateConfig(argb, null) }
                .testTag("pixel_color_${name.lowercase()}"),
          )
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = "Keep Pixel Trail",
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
        )
        Switch(
          checked = comp.config.screen8x8KeepTrail,
          onCheckedChange = { onUpdateConfig(null, it) },
          colors =
            SwitchDefaults.colors(
              checkedThumbColor = AmoledBlack,
              checkedTrackColor = AccentCyan,
            ),
        )
      }

      if (comp.config.screen8x8KeepTrail || comp.runtime.litPixels.isNotEmpty()) {
        Button(
          onClick = onClearPixels,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = SurfaceElevated,
              contentColor = TextPrimary,
            ),
        ) {
          Text("Clear", fontSize = 12.sp)
        }
      }
    }
  }
}

@Composable
private fun RoundConfigSection(
  comp: CircuitComponent,
  onUpdateDecimals: (Int) -> Unit,
) {
  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .background(SurfaceCard)
        .padding(horizontal = 12.dp, vertical = 10.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = "Decimal Places",
      style = MaterialTheme.typography.bodyMedium,
      color = TextSecondary,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      listOf(0, 1, 2, 3).forEach { dec ->
        val active = comp.config.roundDecimals == dec
        Box(
          modifier =
            Modifier
              .size(36.dp)
              .clip(RoundedCornerShape(8.dp))
              .background(if (active) NodeNumberGreen.copy(alpha = 0.2f) else AmoledBlack)
              .border(1.dp, if (active) NodeNumberGreen else BorderSubtle, RoundedCornerShape(8.dp))
              .clickable { onUpdateDecimals(dec) }
              .testTag("round_decimals_$dec"),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = dec.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = if (active) NodeNumberGreen else TextSecondary,
          )
        }
      }
    }
  }
}
