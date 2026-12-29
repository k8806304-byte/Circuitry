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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Cable
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Monitor
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SdCard
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.circuit.engine.BugTestProgress
import com.example.circuit.model.CategoryUiStyle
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
import kotlinx.coroutines.delay
import com.example.circuit.model.formatNumberClean
import com.example.circuit.model.formatShort
import com.example.circuit.model.hexToComposeColor
import com.example.circuit.model.hexToHsv
import com.example.circuit.model.hsvToHex
import com.example.circuit.model.isValidHexColor
import com.example.circuit.model.normalizeHexColor
import com.example.circuit.model.parseClipboardToHex
import com.example.circuit.model.parseHexToRgb
import com.example.circuit.model.resolveHexSignalColor
import com.example.circuit.model.rgbToHex
import com.example.circuit.model.roundMax3Decimals
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentMemoryTeal
import com.example.ui.theme.ActionCancelGray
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
import com.example.ui.theme.NodeUniversalWhite
import com.example.ui.theme.NodeVectorPurple
import com.example.ui.theme.RainbowColors
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfacePanel
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.round
import kotlin.math.sin

@Composable
fun RightBuildControls(
  pendingPlacement: PendingBuildPlacement?,
  onConfirm: () -> Unit,
  onCancel: () -> Unit,
  onRotate: () -> Unit,
  extraEndPadding: Dp = 14.dp,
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
      modifier = Modifier.padding(end = extraEndPadding),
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
fun LeftVerticalToolsRail(
  activeTool: ToolMode,
  onSelectTool: (ToolMode) -> Unit,
  modifier: Modifier = Modifier,
) {
  var expandedTool by remember { mutableStateOf<ToolMode?>(null) }
  var revealCounter by remember { mutableIntStateOf(0) }

  LaunchedEffect(expandedTool, revealCounter) {
    if (expandedTool != null) {
      delay(1400L)
      expandedTool = null
    }
  }

  val toolItems =
    listOf(
      Triple(ToolMode.BUILD, Icons.Rounded.GridView, stringResource(R.string.tool_build) to ActionConfirmGreen),
      Triple(ToolMode.WIRING, Icons.Rounded.Cable, stringResource(R.string.tool_wire) to NodeBoolOrange),
      Triple(ToolMode.CONFIGURE, Icons.Rounded.Tune, stringResource(R.string.tool_config) to AccentCyan),
      Triple(ToolMode.OVERVIEW, Icons.Rounded.Visibility, stringResource(R.string.tool_overview) to NodeVectorPurple),
    )

  Column(
    modifier =
      modifier
        .padding(start = 10.dp)
        .clip(RoundedCornerShape(18.dp))
        .background(SurfacePanel.copy(alpha = 0.94f))
        .border(1.dp, BorderSubtle, RoundedCornerShape(18.dp))
        .padding(horizontal = 5.dp, vertical = 6.dp),
    verticalArrangement = Arrangement.spacedBy(5.dp),
    horizontalAlignment = Alignment.Start,
  ) {
    toolItems.forEach { (tool, icon, labelAccent) ->
      val (label, accent) = labelAccent
      val isSelected = activeTool == tool
      val isExpanded = expandedTool == tool
      val tag =
        when (tool) {
          ToolMode.BUILD -> "tool_build_button"
          ToolMode.WIRING -> "tool_wire_button"
          ToolMode.CONFIGURE -> "tool_config_button"
          ToolMode.OVERVIEW -> "tool_overview_button"
          ToolMode.INTERACT -> "tool_interact_button"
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
            .clip(RoundedCornerShape(13.dp))
            .background(if (isSelected) accent.copy(alpha = 0.18f) else Color.Transparent)
            .border(
              width = if (isSelected) 1.2.dp else 0.dp,
              color = if (isSelected) accent.copy(alpha = 0.78f) else Color.Transparent,
              shape = RoundedCornerShape(13.dp),
            )
            .clickable {
              val becomingActive = activeTool != tool
              onSelectTool(tool)
              if (becomingActive) {
                expandedTool = tool
                revealCounter++
              } else {
                expandedTool = null
              }
            }
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = label,
          tint = if (isSelected) accent else TextSecondary,
          modifier = Modifier.size(21.dp),
        )
        AnimatedVisibility(
          visible = isExpanded,
          enter = expandHorizontally() + fadeIn(),
          exit = shrinkHorizontally() + fadeOut(),
        ) {
          Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.sp),
            color = if (isSelected) accent else TextPrimary,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
          )
        }
      }
    }
  }
}

@Composable
fun RightVerticalCategoriesRail(
  activeCategory: ComponentCategory,
  easyModeEnabled: Boolean = false,
  hideLogicsUi: Boolean = easyModeEnabled,
  onSelectCategory: (ComponentCategory) -> Unit,
  modifier: Modifier = Modifier,
) {
  var expandedCategory by remember { mutableStateOf<ComponentCategory?>(null) }
  var revealCounter by remember { mutableIntStateOf(0) }

  LaunchedEffect(expandedCategory, revealCounter) {
    if (expandedCategory != null) {
      delay(1400L)
      expandedCategory = null
    }
  }

  val visibleCategories =
    remember(hideLogicsUi) {
      if (hideLogicsUi) ComponentCategory.entries.filter { it != ComponentCategory.UI }
      else ComponentCategory.entries
    }

  Column(
    modifier =
      modifier
        .padding(end = 10.dp)
        .heightIn(max = 260.dp)
        .clip(RoundedCornerShape(18.dp))
        .background(SurfacePanel.copy(alpha = 0.94f))
        .border(1.dp, BorderSubtle, RoundedCornerShape(18.dp))
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 5.dp, vertical = 6.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
    horizontalAlignment = Alignment.End,
  ) {
    visibleCategories.forEach { category ->
      val isSelected = category == activeCategory
      val isExpanded = expandedCategory == category
      val accent = categoryAccentColor(category)
      val icon = categoryIconForPanel(category)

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
            .clip(RoundedCornerShape(13.dp))
            .background(if (isSelected) accent.copy(alpha = 0.18f) else Color.Transparent)
            .border(
              width = if (isSelected) 1.2.dp else 0.dp,
              color = if (isSelected) accent.copy(alpha = 0.78f) else Color.Transparent,
              shape = RoundedCornerShape(13.dp),
            )
            .clickable {
              onSelectCategory(category)
              expandedCategory = category
              revealCounter++
            }
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("category_${category.name.lowercase()}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
      ) {
        AnimatedVisibility(
          visible = isExpanded,
          enter = expandHorizontally(expandFrom = Alignment.End) + fadeIn(),
          exit = shrinkHorizontally(shrinkTowards = Alignment.End) + fadeOut(),
        ) {
          Text(
            text = category.displayName,
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.sp),
            color = accent,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
          )
        }
        Icon(
          imageVector = icon,
          contentDescription = category.displayName,
          tint = if (isSelected) accent else TextSecondary,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}

@Composable
fun BottomRightUtilitiesCorner(
  onOpenManual: () -> Unit,
  onOpenSaves: () -> Unit,
  onOpenSettings: () -> Unit,
  isBugTesterRunning: Boolean = false,
  bugTestProgress: BugTestProgress? = null,
  hasUnreadBugReport: Boolean = false,
  bugTestReportPassed: Boolean? = null,
  modifier: Modifier = Modifier,
) {
  val settingsAccent =
    when {
      isBugTesterRunning -> AccentCyan
      hasUnreadBugReport && bugTestReportPassed == true -> ActionConfirmGreen
      hasUnreadBugReport && bugTestReportPassed == false -> ErrorRed
      else -> AccentCyan
    }

  Row(
    modifier = modifier.navigationBarsPadding().padding(end = 10.dp, bottom = 8.dp),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    // Manual Book
    Box(
      modifier =
        Modifier
          .size(48.dp)
          .clip(RoundedCornerShape(15.dp))
          .background(SurfacePanel.copy(alpha = 0.95f))
          .border(1.dp, BorderActive, RoundedCornerShape(15.dp))
          .clickable(onClick = onOpenManual)
          .testTag("tool_manual_button"),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
        contentDescription = stringResource(R.string.tool_manual),
        tint = TextPrimary,
        modifier = Modifier.size(21.dp),
      )
    }

    // Saves
    Box(
      modifier =
        Modifier
          .size(48.dp)
          .clip(RoundedCornerShape(15.dp))
          .background(SurfacePanel.copy(alpha = 0.95f))
          .border(1.dp, ActionConfirmGreen.copy(alpha = 0.65f), RoundedCornerShape(15.dp))
          .clickable(onClick = onOpenSaves)
          .testTag("tool_saves_button"),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Rounded.Save,
        contentDescription = stringResource(R.string.tool_saves),
        tint = ActionConfirmGreen,
        modifier = Modifier.size(21.dp),
      )
    }

    // Two-in-One Settings (Debugger + Update Logs + Category UI)
    Box(
      modifier =
        Modifier
          .size(48.dp)
          .clip(RoundedCornerShape(15.dp))
          .background(
            if (isBugTesterRunning || hasUnreadBugReport) {
              settingsAccent.copy(alpha = 0.16f)
            } else {
              SurfacePanel.copy(alpha = 0.95f)
            },
          )
          .border(
            width = if (isBugTesterRunning || hasUnreadBugReport) 1.5.dp else 1.dp,
            color = settingsAccent.copy(alpha = if (isBugTesterRunning || hasUnreadBugReport) 0.95f else 0.7f),
            shape = RoundedCornerShape(15.dp),
          )
          .clickable(onClick = onOpenSettings)
          .testTag("tool_settings_button"),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Rounded.Settings,
        contentDescription = stringResource(R.string.tool_settings),
        tint = settingsAccent,
        modifier = Modifier.size(21.dp),
      )
      if (isBugTesterRunning && bugTestProgress != null) {
        val pct = (bugTestProgress.fraction * 100f).toInt().coerceIn(0, 99)
        Text(
          text = "$pct%",
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, lineHeight = 8.sp),
          fontFamily = JetBrainsMonoFontFamily,
          fontWeight = FontWeight.Bold,
          color = AccentCyan,
          modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp),
        )
      } else if (hasUnreadBugReport) {
        Box(
          modifier =
            Modifier
              .align(Alignment.TopEnd)
              .padding(5.dp)
              .size(8.dp)
              .clip(CircleShape)
              .background(settingsAccent),
        )
      }
    }
  }
}

@Composable
fun BottomCircuitDock(
  activeTool: ToolMode,
  activeCategory: ComponentCategory,
  categoryUiStyle: CategoryUiStyle = CategoryUiStyle.VERTICAL_BAR,
  easyModeEnabled: Boolean = false,
  hideLogicsUi: Boolean = easyModeEnabled,
  selectedBuildType: ComponentType,
  selectedComponent: CircuitComponent?,
  components: List<CircuitComponent>,
  wires: List<Wire>,
  statusHint: String?,
  statusHintIsError: Boolean,
  onSelectCategory: (ComponentCategory) -> Unit,
  onSelectBuildType: (ComponentType) -> Unit,
  onRotateSelected: () -> Unit,
  onDeleteSelected: () -> Unit,
  onClearWiresSelected: () -> Unit,
  onUpdateCounterStep: (String, Double) -> Unit,
  onUpdateCounterDefault: (String, Double) -> Unit,
  onResetCounter: (String) -> Unit,
  onResetMemory: (String) -> Unit,
  onUpdateMemoryStoredValue: (String, SignalValue) -> Unit,
  onUpdateMemoryDefaultConfig: (String, ConstantMode?, Double?, String?, Boolean?, Double?, Double?, String?, Triple<Int, Int, Int>?) -> Unit,
  onUpdateMemory8Address: (String, Int) -> Unit,
  onUpdateMemory8SlotValue: (String, Int, SignalValue) -> Unit,
  onClearMemory8Slot: (String, Int) -> Unit,
  onResetAllMemory8Slots: (String) -> Unit,
  onUpdateConstantConfig: (String, ConstantMode?, Double?, String?, Boolean?, Double?, Double?, String?, Triple<Int, Int, Int>?) -> Unit,
  onUpdateRgbSourceHex: (String, String) -> Unit,
  onUpdateHexEncoderRgb: (String, Int, Int, Int) -> Unit,
  onUpdateHexParserAsNumeral: (String, Boolean) -> Unit = { _, _ -> },
  onUpdateLampDefaultHex: (String, String) -> Unit,
  onUpdateButtonToggleable: (String, Boolean) -> Unit,
  onUpdateDualButtonToggleable: (String, Boolean, Boolean) -> Unit,
  onUpdateScreenCustomText: (String, String) -> Unit,
  onUpdate8x8Config: (String, Long?, Boolean?, Int?, Boolean?) -> Unit,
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
  onUpdateUiPlacerConfig: (String, Boolean?, Double?, String?) -> Unit = { _, _, _, _ -> },
  onUpdateScreenUiConfig: (String, String?, String?) -> Unit = { _, _, _ -> },
  onStartUiPlacement: (String) -> Unit = {},
  onClear8x8Pixels: (String) -> Unit,
  onOpenOverviewInspector: (String) -> Unit,
  onReplayOverviewTips: () -> Unit,
  onOpenBugTester: () -> Unit,
  isBugTesterOpen: Boolean = false,
  isBugTesterRunning: Boolean = false,
  bugTestProgress: BugTestProgress? = null,
  hasUnreadBugReport: Boolean = false,
  bugTestReportPassed: Boolean? = null,
  onStopBugTester: () -> Unit = {},
  onDismissUnreadBugReport: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(start = 66.dp, end = 172.dp, bottom = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // Background Playtest Live Pill when Debugger is minimized or just finished in background
    AnimatedVisibility(
      visible = !isBugTesterOpen && (isBugTesterRunning || hasUnreadBugReport),
      enter = fadeIn() + slideInVertically { it / 2 },
      exit = fadeOut() + slideOutVertically { it / 2 },
    ) {
      BackgroundPlaytestBanner(
        isRunning = isBugTesterRunning,
        progress = bugTestProgress,
        hasUnreadReport = hasUnreadBugReport,
        reportPassed = bugTestReportPassed,
        onOpen = onOpenBugTester,
        onStop = onStopBugTester,
        onDismiss = onDismissUnreadBugReport,
      )
    }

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

    // Build Panel at the bottom (Category UI controlled by Settings: Vertical Bar vs Component Bar)
    AnimatedVisibility(
      visible = activeTool == ToolMode.BUILD,
      enter = fadeIn() + slideInVertically { it / 2 },
      exit = fadeOut() + slideOutVertically { it / 2 },
    ) {
      BuildPanelWithConnectedCategories(
        activeCategory = activeCategory,
        categoryUiStyle = categoryUiStyle,
        hideLogicsUi = hideLogicsUi,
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
        onUpdateCounterDefault = onUpdateCounterDefault,
        onResetCounter = onResetCounter,
        onResetMemory = onResetMemory,
        onUpdateMemoryStoredValue = onUpdateMemoryStoredValue,
        onUpdateMemoryDefaultConfig = onUpdateMemoryDefaultConfig,
        onUpdateMemory8Address = onUpdateMemory8Address,
        onUpdateMemory8SlotValue = onUpdateMemory8SlotValue,
        onClearMemory8Slot = onClearMemory8Slot,
        onResetAllMemory8Slots = onResetAllMemory8Slots,
        onUpdateConstantConfig = onUpdateConstantConfig,
        onUpdateRgbSourceHex = onUpdateRgbSourceHex,
        onUpdateHexEncoderRgb = onUpdateHexEncoderRgb,
        onUpdateHexParserAsNumeral = onUpdateHexParserAsNumeral,
        onUpdateLampDefaultHex = onUpdateLampDefaultHex,
        onUpdateButtonToggleable = onUpdateButtonToggleable,
        onUpdateDualButtonToggleable = onUpdateDualButtonToggleable,
        onUpdateScreenCustomText = onUpdateScreenCustomText,
        onUpdate8x8Config = onUpdate8x8Config,
        onUpdateRoundDecimals = onUpdateRoundDecimals,
        onUpdateConstA = onUpdateConstA,
        onUpdateConstB = onUpdateConstB,
        onUpdateConstIn = onUpdateConstIn,
        onUpdateConstVecBX = onUpdateConstVecBX,
        onUpdateConstVecBY = onUpdateConstVecBY,
        onUpdateConstStrA = onUpdateConstStrA,
        onUpdateConstStrB = onUpdateConstStrB,
        onUpdateConstStrIn = onUpdateConstStrIn,
        onUpdateTouchscreenCoords = onUpdateTouchscreenCoords,
        onUpdateUiPlacerConfig = onUpdateUiPlacerConfig,
        onUpdateScreenUiConfig = onUpdateScreenUiConfig,
        onStartUiPlacement = onStartUiPlacement,
        onClear8x8Pixels = onClear8x8Pixels,
        onShowHint = { /* optional inline feedback */ },
      )
    }

    // Overview Backend Panel
    AnimatedVisibility(
      visible = activeTool == ToolMode.OVERVIEW,
      enter = fadeIn() + slideInVertically { it / 2 },
      exit = fadeOut() + slideOutVertically { it / 2 },
    ) {
      OverviewBackendPanel(
        components = components,
        selectedComponent = selectedComponent,
        wires = wires,
        onInspectComponent = onOpenOverviewInspector,
        onReplayTips = onReplayOverviewTips,
      )
    }
  }
}

@Composable
private fun BackgroundPlaytestBanner(
  isRunning: Boolean,
  progress: BugTestProgress?,
  hasUnreadReport: Boolean,
  reportPassed: Boolean?,
  onOpen: () -> Unit,
  onStop: () -> Unit,
  onDismiss: () -> Unit,
) {
  val accent =
    when {
      isRunning -> AccentCyan
      reportPassed == false -> ErrorRed
      else -> ActionConfirmGreen
    }
  val pct = ((progress?.fraction ?: 0f) * 100f).toInt().coerceIn(0, 100)

  Row(
    modifier =
      Modifier
        .padding(horizontal = 14.dp, vertical = 4.dp)
        .widthIn(max = 460.dp)
        .fillMaxWidth()
        .heightIn(min = 48.dp)
        .clip(RoundedCornerShape(14.dp))
        .background(SurfacePanel)
        .border(1.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
        .clickable(onClick = onOpen)
        .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
        .testTag("bg_playtest_banner"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Icon(
      imageVector =
        when {
          isRunning -> Icons.Rounded.BugReport
          reportPassed == false -> Icons.Rounded.Error
          else -> Icons.Rounded.CheckCircle
        },
      contentDescription = null,
      tint = accent,
      modifier = Modifier.size(20.dp),
    )

    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
      if (isRunning && progress != null) {
        Text(
          text = "BG Scan $pct% • ${progress.combosTestedSoFar}/${progress.totalConnectionCombos} combos • ${progress.currentTarget}",
          style = MaterialTheme.typography.labelSmall,
          fontFamily = JetBrainsMonoFontFamily,
          color = TextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        LinearProgressIndicator(
          progress = { progress.fraction },
          color = accent,
          trackColor = SurfaceCard,
          strokeCap = StrokeCap.Round,
          modifier = Modifier.fillMaxWidth().height(4.dp),
        )
      } else if (hasUnreadReport) {
        Text(
          text =
            if (reportPassed == false) {
              "BG Playtest Done • Issues found (Tap to inspect)"
            } else {
              "BG Playtest Complete • All suites passed (Tap to view)"
            },
          style = MaterialTheme.typography.labelSmall,
          fontFamily = JetBrainsMonoFontFamily,
          color = accent,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    IconButton(
      onClick = if (isRunning) onStop else onDismiss,
      modifier =
        Modifier
          .size(48.dp)
          .testTag(if (isRunning) "bg_playtest_stop_button" else "bg_playtest_dismiss_button"),
    ) {
      Icon(
        imageVector = Icons.Rounded.Close,
        contentDescription = if (isRunning) "Stop background debugger" else "Dismiss notification",
        tint = TextSecondary,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

@Composable
private fun BuildPanelWithConnectedCategories(
  activeCategory: ComponentCategory,
  categoryUiStyle: CategoryUiStyle,
  hideLogicsUi: Boolean,
  selectedBuildType: ComponentType,
  onSelectCategory: (ComponentCategory) -> Unit,
  onSelectBuildType: (ComponentType) -> Unit,
) {
  // Constant-height Build Panel body at bottom
  val items = remember(activeCategory) {
    ComponentType.entries.filter { it.category == activeCategory }
  }
  val sections =
    remember(items, activeCategory) {
      val defaultLabel =
        when (activeCategory) {
          ComponentCategory.GATES -> "Logic"
          ComponentCategory.CONTROL -> "Input"
          ComponentCategory.DISPLAYS -> "Display"
          ComponentCategory.MEMORY -> "Memory"
          ComponentCategory.COLOR -> "Color"
          ComponentCategory.VECTOR2 -> "Vector2"
          ComponentCategory.SENSORS -> "Sensors"
          ComponentCategory.UI -> "HUD Controls"
          else -> "General"
        }
      val ungrouped = items.filter { it.miniCategory == null }
      val byMini = items.filter { it.miniCategory != null }.groupBy { it.miniCategory!! }
      buildList {
        if (ungrouped.isNotEmpty()) {
          add(defaultLabel to ungrouped)
        }
        byMini.forEach { (miniName, groupItems) ->
          add(miniName to groupItems)
        }
      }
    }
  val subcategories =
    remember(sections) {
      if (sections.size > 1) listOf("All") + sections.map { it.first } else listOf("All")
    }
  var selectedSubcategory by remember(activeCategory) { mutableStateOf("All") }
  if (selectedSubcategory !in subcategories) selectedSubcategory = "All"

  val categoryAccent = categoryAccentColor(activeCategory)

  Row(
    modifier =
      Modifier
        .widthIn(max = 600.dp)
        .fillMaxWidth()
        .height(148.dp)
        .clip(RoundedCornerShape(16.dp))
        .background(SurfacePanel)
        .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp))
        .padding(horizontal = 10.dp, vertical = 8.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
      if (activeCategory.isUpcoming || items.isEmpty()) {
        val previewDesc =
          when (activeCategory) {
            ComponentCategory.VECTOR2 ->
              "Upcoming Cartesian coordinate (X, Y) vector packing & plane math nodes."
            ComponentCategory.SENSORS ->
              "Upcoming environmental, proximity, and telemetry sensor components."
            else -> "Upcoming category in development."
          }
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .fillMaxHeight()
              .clip(RoundedCornerShape(12.dp))
              .background(SurfaceCard)
              .border(1.dp, categoryAccent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
              .padding(horizontal = 12.dp, vertical = 12.dp)
              .testTag("upcoming_category_banner_${activeCategory.name.lowercase()}"),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = activeCategory.displayName,
                style = MaterialTheme.typography.titleSmall,
                color = categoryAccent,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "UPCOMING",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                fontFamily = JetBrainsMonoFontFamily,
                color = AmoledBlack,
                fontWeight = FontWeight.Bold,
                modifier =
                  Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(categoryAccent)
                    .padding(horizontal = 5.dp, vertical = 1.dp),
              )
            }
            Text(
              text = previewDesc,
              style = MaterialTheme.typography.bodySmall,
              color = TextSecondary,
            )
          }
        }
      } else {
        Column(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
          // Small Subcategory buttons inside on top of component contents, separated cleanly with smoothed outer tops
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Bottom,
          ) {
            subcategories.forEach { sub ->
              val isSubSelected = sub == selectedSubcategory
              Box(
                modifier =
                  Modifier
                    .minimumInteractiveComponentSize()
                    .clickable { selectedSubcategory = sub }
                    .testTag("subcategory_${activeCategory.name.lowercase()}_${sub.lowercase()}"),
                contentAlignment = Alignment.BottomCenter,
              ) {
                Row(
                  modifier =
                    Modifier
                      .height(24.dp)
                      .clip(RoundedCornerShape(topStart = 9.dp, topEnd = 9.dp))
                      .background(if (isSubSelected) SurfaceCard else SurfaceElevated.copy(alpha = 0.72f))
                      .border(
                        width = 1.dp,
                        color = if (isSubSelected) categoryAccent.copy(alpha = 0.75f) else BorderSubtle,
                        shape = RoundedCornerShape(topStart = 9.dp, topEnd = 9.dp),
                      )
                      .padding(horizontal = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = sub,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = if (isSubSelected) categoryAccent else TextSecondary,
                    fontWeight = if (isSubSelected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                  )
                }
              }
            }
          }

          // Component contents tray connected directly underneath the Subcategory buttons
          val visibleSections =
            remember(sections, selectedSubcategory) {
              if (selectedSubcategory == "All") sections
              else sections.filter { it.first == selectedSubcategory }
            }

          Box(
            modifier =
              Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(topStart = 0.dp, topEnd = 12.dp, bottomStart = 12.dp, bottomEnd = 12.dp))
                .background(SurfaceCard)
                .border(
                  1.dp,
                  BorderSubtle,
                  RoundedCornerShape(topStart = 0.dp, topEnd = 12.dp, bottomStart = 12.dp, bottomEnd = 12.dp),
                )
                .padding(horizontal = 8.dp, vertical = 6.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().fillMaxHeight().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.Bottom,
            ) {
              visibleSections.forEachIndexed { index, (groupTitle, groupItems) ->
                if (index > 0) {
                  Box(
                    modifier =
                      Modifier
                        .padding(horizontal = 2.dp, vertical = 6.dp)
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(BorderSubtle),
                  )
                }
                Column(
                  modifier = Modifier.fillMaxHeight(),
                  verticalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = groupTitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = if (sections.size > 1) categoryAccent else TextMuted,
                    maxLines = 1,
                    modifier = Modifier.padding(start = 2.dp),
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
          }
        }
      }
    }

    // Component Bar category selector (when selected in Settings):
    // Up & Down arrows with middle category logo expanding horizontally into available space briefly on select/cycle
    if (categoryUiStyle == CategoryUiStyle.COMPONENT_BAR) {
      ComponentBarCategorySelector(
        activeCategory = activeCategory,
        hideLogicsUi = hideLogicsUi,
        onSelectCategory = onSelectCategory,
      )
    }
  }
}

@Composable
private fun ComponentBarCategorySelector(
  activeCategory: ComponentCategory,
  hideLogicsUi: Boolean = false,
  onSelectCategory: (ComponentCategory) -> Unit,
) {
  var showName by remember { mutableStateOf(false) }
  var revealCounter by remember { mutableIntStateOf(0) }

  LaunchedEffect(activeCategory, revealCounter) {
    if (showName) {
      delay(1400L)
      showName = false
    }
  }

  val categories =
    remember(hideLogicsUi) {
      if (hideLogicsUi) ComponentCategory.entries.filter { it != ComponentCategory.UI }
      else ComponentCategory.entries
    }
  val idx = categories.indexOf(activeCategory).coerceAtLeast(0)
  val accent = categoryAccentColor(activeCategory)
  val icon = categoryIconForPanel(activeCategory)

  Column(
    modifier =
      Modifier
        .fillMaxHeight()
        .clip(RoundedCornerShape(12.dp))
        .background(SurfaceCard)
        .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
        .padding(horizontal = 4.dp, vertical = 2.dp)
        .testTag("component_bar_category_selector"),
    horizontalAlignment = Alignment.End,
    verticalArrangement = Arrangement.SpaceBetween,
  ) {
    IconButton(
      onClick = {
        val prev = categories[(idx - 1 + categories.size) % categories.size]
        showName = true
        revealCounter++
        onSelectCategory(prev)
      },
      modifier = Modifier.size(38.dp).minimumInteractiveComponentSize().testTag("category_bar_up_button"),
    ) {
      Icon(
        imageVector = Icons.Rounded.KeyboardArrowUp,
        contentDescription = "Previous Category",
        tint = TextSecondary,
        modifier = Modifier.size(20.dp),
      )
    }

    Row(
      modifier =
        Modifier
          .heightIn(min = 38.dp)
          .animateContentSize(
            animationSpec =
              spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow,
              ),
          )
          .clip(RoundedCornerShape(10.dp))
          .background(accent.copy(alpha = 0.16f))
          .border(1.dp, accent.copy(alpha = 0.72f), RoundedCornerShape(10.dp))
          .clickable {
            showName = true
            revealCounter++
          }
          .padding(horizontal = 9.dp, vertical = 6.dp)
          .testTag("category_${activeCategory.name.lowercase()}"),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      AnimatedVisibility(
        visible = showName,
        enter = expandHorizontally(expandFrom = Alignment.End) + fadeIn(),
        exit = shrinkHorizontally(shrinkTowards = Alignment.End) + fadeOut(),
      ) {
        Text(
          text = activeCategory.displayName,
          style = MaterialTheme.typography.labelMedium,
          color = accent,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
        )
      }
      Icon(
        imageVector = icon,
        contentDescription = activeCategory.displayName,
        tint = accent,
        modifier = Modifier.size(19.dp),
      )
    }

    IconButton(
      onClick = {
        val next = categories[(idx + 1) % categories.size]
        showName = true
        revealCounter++
        onSelectCategory(next)
      },
      modifier = Modifier.size(38.dp).minimumInteractiveComponentSize().testTag("category_bar_down_button"),
    ) {
      Icon(
        imageVector = Icons.Rounded.KeyboardArrowDown,
        contentDescription = "Next Category",
        tint = TextSecondary,
        modifier = Modifier.size(20.dp),
      )
    }
  }
}

private fun categoryIconForPanel(category: ComponentCategory): ImageVector =
  when (category) {
    ComponentCategory.DISPLAYS -> Icons.Rounded.Monitor
    ComponentCategory.MATH -> Icons.Rounded.Calculate
    ComponentCategory.GATES -> Icons.Rounded.Memory
    ComponentCategory.CONTROL -> Icons.Rounded.TouchApp
    ComponentCategory.STRING -> Icons.Rounded.TextFields
    ComponentCategory.MEMORY -> Icons.Rounded.SdCard
    ComponentCategory.COLOR -> Icons.Rounded.Palette
    ComponentCategory.VECTOR2 -> Icons.Rounded.Explore
    ComponentCategory.SENSORS -> Icons.Rounded.Sensors
    ComponentCategory.UI -> Icons.Rounded.Widgets
  }

private fun categoryAccentColor(category: ComponentCategory): Color {
  return when (category) {
    ComponentCategory.DISPLAYS -> NodeUniversalWhite
    ComponentCategory.MATH -> NodeNumberGreen
    ComponentCategory.GATES -> NodeBoolOrange
    ComponentCategory.CONTROL -> AccentCyan
    ComponentCategory.STRING -> NodeStringAmber
    ComponentCategory.MEMORY -> AccentMemoryTeal
    ComponentCategory.COLOR -> NodeHexOrange
    ComponentCategory.VECTOR2 -> NodeVectorPurple
    ComponentCategory.SENSORS -> ActionConfirmGreen
    ComponentCategory.UI -> AccentCyan
  }
}

@Composable
private fun BuildComponentTile(
  type: ComponentType,
  selected: Boolean,
  onClick: () -> Unit,
) {
  val accent = categoryAccentColor(type.category)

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
        val isRainbow = port.signalType == SignalType.RGB && !port.vehicleConnectionOnly
        val isDualRgbHex = port.extraAcceptedTypes.contains(SignalType.RGB) && !port.vehicleConnectionOnly
        val dotColor = if (port.vehicleConnectionOnly) ActionCancelGray else port.signalType.color
        val dotMod =
          when {
            isRainbow -> {
              val rainbowBrush = Brush.linearGradient(RainbowColors)
              Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (isInput) rainbowBrush else Brush.linearGradient(listOf(AmoledBlack, AmoledBlack)))
                .border(1.3.dp, rainbowBrush, CircleShape)
            }
            isDualRgbHex -> {
              Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (isInput) NodeHexOrange else AmoledBlack)
                .border(1.4.dp, Brush.linearGradient(RainbowColors), CircleShape)
            }
            else -> {
              Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (isInput) dotColor else AmoledBlack)
                .border(1.2.dp, dotColor, CircleShape)
            }
          }
        Box(modifier = dotMod)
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
  onUpdateCounterDefault: (String, Double) -> Unit,
  onResetCounter: (String) -> Unit,
  onResetMemory: (String) -> Unit,
  onUpdateMemoryStoredValue: (String, SignalValue) -> Unit,
  onUpdateMemoryDefaultConfig: (String, ConstantMode?, Double?, String?, Boolean?, Double?, Double?, String?, Triple<Int, Int, Int>?) -> Unit,
  onUpdateMemory8Address: (String, Int) -> Unit,
  onUpdateMemory8SlotValue: (String, Int, SignalValue) -> Unit,
  onClearMemory8Slot: (String, Int) -> Unit,
  onResetAllMemory8Slots: (String) -> Unit,
  onUpdateConstantConfig: (String, ConstantMode?, Double?, String?, Boolean?, Double?, Double?, String?, Triple<Int, Int, Int>?) -> Unit,
  onUpdateRgbSourceHex: (String, String) -> Unit,
  onUpdateHexEncoderRgb: (String, Int, Int, Int) -> Unit,
  onUpdateHexParserAsNumeral: (String, Boolean) -> Unit = { _, _ -> },
  onUpdateLampDefaultHex: (String, String) -> Unit,
  onUpdateButtonToggleable: (String, Boolean) -> Unit,
  onUpdateDualButtonToggleable: (String, Boolean, Boolean) -> Unit,
  onUpdateScreenCustomText: (String, String) -> Unit,
  onUpdate8x8Config: (String, Long?, Boolean?, Int?, Boolean?) -> Unit,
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
  onUpdateUiPlacerConfig: (String, Boolean?, Double?, String?) -> Unit,
  onUpdateScreenUiConfig: (String, String?, String?) -> Unit,
  onStartUiPlacement: (String) -> Unit,
  onClear8x8Pixels: (String) -> Unit,
  onShowHint: (String) -> Unit,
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
        modifier = Modifier.fillMaxWidth().heightIn(max = 270.dp).verticalScroll(rememberScrollState()),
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
              onUpdateDefault = { onUpdateCounterDefault(comp.id, it) },
              onReset = { onResetCounter(comp.id) },
            )
          }
          ComponentType.CONSTANT -> {
            ConstantConfigSection(
              comp = comp,
              onUpdateConstantConfig = { mode, numVal, strVal, boolVal, vecXVal, vecYVal, hexVal, rgbVal ->
                onUpdateConstantConfig(comp.id, mode, numVal, strVal, boolVal, vecXVal, vecYVal, hexVal, rgbVal)
              },
            )
          }
          ComponentType.MEMORY_1BIT -> {
            MemoryConfigSection(
              comp = comp,
              onResetMemory = { onResetMemory(comp.id) },
              onUpdateStoredValue = { onUpdateMemoryStoredValue(comp.id, it) },
              onUpdateDefaultConfig = { mode, numVal, strVal, boolVal, vecXVal, vecYVal, hexVal, rgbVal ->
                onUpdateMemoryDefaultConfig(comp.id, mode, numVal, strVal, boolVal, vecXVal, vecYVal, hexVal, rgbVal)
              },
            )
          }
          ComponentType.MEMORY_8BIT -> {
            val wiredAddr = wires.any { it.toComponentId == comp.id && it.toPortId == "addr" }
            Memory8BitConfigSection(
              comp = comp,
              isAddrWired = wiredAddr,
              onSelectAddress = { onUpdateMemory8Address(comp.id, it) },
              onUpdateSlotValue = { slot, sig -> onUpdateMemory8SlotValue(comp.id, slot, sig) },
              onClearSlot = { onClearMemory8Slot(comp.id, it) },
              onResetAll = { onResetAllMemory8Slots(comp.id) },
            )
          }
          ComponentType.LAMP -> {
            val wiredColor = wires.any { it.toComponentId == comp.id && it.toPortId == "color" }
            LampConfigSection(
              comp = comp,
              isColorWired = wiredColor,
              onUpdateDefaultHex = { onUpdateLampDefaultHex(comp.id, it) },
            )
          }
          ComponentType.RGB_SOURCE -> {
            RgbSourceConfigSection(
              comp = comp,
              onUpdateHex = { onUpdateRgbSourceHex(comp.id, it) },
            )
          }
          ComponentType.HEX_ENCODER -> {
            val wiredRgb = wires.any { it.toComponentId == comp.id && it.toPortId == "in" }
            HexEncoderConfigSection(
              comp = comp,
              isRgbWired = wiredRgb,
              onUpdateFallbackRgb = { r, g, b -> onUpdateHexEncoderRgb(comp.id, r, g, b) },
            )
          }
          ComponentType.COLOR_MIXER -> {
            val hexText = (comp.runtime.outputs["hex"] ?: SignalValue.Unconnected).formatShort()
            val rgbText = (comp.runtime.outputs["color"] ?: SignalValue.Unconnected).formatShort()
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              CurrentOutputCard(outText = "HEX: $hexText", valueColor = NodeHexOrange)
              CurrentOutputCard(outText = "RGB: $rgbText", valueColor = NodeRgbCyan)
            }
          }
          ComponentType.HEX_PARSER -> {
            val rText = (comp.runtime.outputs["r"] ?: SignalValue.Unconnected).formatShort()
            val gText = (comp.runtime.outputs["g"] ?: SignalValue.Unconnected).formatShort()
            val bText = (comp.runtime.outputs["b"] ?: SignalValue.Unconnected).formatShort()
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(SurfaceCard)
                    .border(1.dp, if (comp.config.hexParserAsNumeral) NodeNumberGreen else BorderSubtle, RoundedCornerShape(10.dp))
                    .clickable { onUpdateHexParserAsNumeral(comp.id, !comp.config.hexParserAsNumeral) }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("config_hex_parser_numeral_checkbox"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "Numeral (0–255)",
                  style = MaterialTheme.typography.labelMedium,
                  color = TextPrimary,
                  fontWeight = FontWeight.SemiBold,
                )
                androidx.compose.material3.Checkbox(
                  checked = comp.config.hexParserAsNumeral,
                  onCheckedChange = { onUpdateHexParserAsNumeral(comp.id, it) },
                )
              }
              CurrentOutputCard(
                outText = "R:$rText  G:$gText  B:$bText",
                valueColor = if (comp.config.hexParserAsNumeral) NodeNumberGreen else NodeStringAmber,
              )
            }
          }
          ComponentType.STRING_CONCAT,
          ComponentType.STRING_COMPARE_BOOL,
          ComponentType.STRING_COMPARE_STR -> {
            val wiredA = wires.any { it.toComponentId == comp.id && it.toPortId == "a" }
            val wiredB = wires.any { it.toComponentId == comp.id && it.toPortId == "b" }
            val labelB = if (comp.type == ComponentType.STRING_CONCAT) "+B Value" else "B Value"
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              ConstantStringRow(
                label = "A Value",
                value = comp.config.constStrA,
                isWired = wiredA,
                onValueChanged = { onUpdateConstStrA(comp.id, it) },
                testTagPrefix = "const_str_a",
              )
              ConstantStringRow(
                label = labelB,
                value = comp.config.constStrB,
                isWired = wiredB,
                onValueChanged = { onUpdateConstStrB(comp.id, it) },
                testTagPrefix = "const_str_b",
              )
              CurrentOutputCard(
                outText = (comp.runtime.outputs["out"] ?: SignalValue.Unconnected).formatShort(),
                valueColor =
                  if (comp.type == ComponentType.STRING_COMPARE_BOOL) NodeBoolOrange else NodeStringAmber,
              )
            }
          }
          ComponentType.STRING_LENGTH,
          ComponentType.STRING_REVERSE,
          ComponentType.STRING_LOWERCASE,
          ComponentType.STRING_UPPERCASE -> {
            val wiredIn = wires.any { it.toComponentId == comp.id && it.toPortId == "in" }
            val label =
              if (comp.type == ComponentType.STRING_LOWERCASE ||
                comp.type == ComponentType.STRING_UPPERCASE
              ) {
                "String (Str)"
              } else {
                "A Value"
              }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              ConstantStringRow(
                label = label,
                value = comp.config.constStrIn,
                isWired = wiredIn,
                onValueChanged = { onUpdateConstStrIn(comp.id, it) },
                testTagPrefix = "const_str_in",
              )
              CurrentOutputCard(
                outText = (comp.runtime.outputs["out"] ?: SignalValue.Unconnected).formatShort(),
                valueColor =
                  if (comp.type == ComponentType.STRING_LENGTH) NodeNumberGreen else NodeStringAmber,
              )
            }
          }
          ComponentType.STRING_SPLIT -> {
            val wiredInd = wires.any { it.toComponentId == comp.id && it.toPortId == "ind" }
            val wiredStr = wires.any { it.toComponentId == comp.id && it.toPortId == "str" }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              ConstantNumberRow(
                label = "Index (Ind, 1-based)",
                value = comp.config.constA,
                isWired = wiredInd,
                onValueChanged = { onUpdateConstA(comp.id, it) },
                testTagPrefix = "split_ind",
              )
              ConstantStringRow(
                label = "String (Str)",
                value = comp.config.constStrIn,
                isWired = wiredStr,
                onValueChanged = { onUpdateConstStrIn(comp.id, it) },
                testTagPrefix = "split_str",
              )
              CurrentOutputCard(
                outText = (comp.runtime.outputs["out"] ?: SignalValue.Unconnected).formatShort(),
                valueColor = NodeStringAmber,
              )
            }
          }
          ComponentType.STRING_SUBSTRING -> {
            val wiredInd1 = wires.any { it.toComponentId == comp.id && it.toPortId == "ind1" }
            val wiredInd2 = wires.any { it.toComponentId == comp.id && it.toPortId == "ind2" }
            val wiredStr = wires.any { it.toComponentId == comp.id && it.toPortId == "str" }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              ConstantNumberRow(
                label = "Start Index (ind1)",
                value = comp.config.constA,
                isWired = wiredInd1,
                onValueChanged = { onUpdateConstA(comp.id, it) },
                testTagPrefix = "sub_ind1",
              )
              ConstantNumberRow(
                label = "End Index (ind2)",
                value = comp.config.constB,
                isWired = wiredInd2,
                onValueChanged = { onUpdateConstB(comp.id, it) },
                testTagPrefix = "sub_ind2",
              )
              ConstantStringRow(
                label = "String (Str)",
                value = comp.config.constStrIn,
                isWired = wiredStr,
                onValueChanged = { onUpdateConstStrIn(comp.id, it) },
                testTagPrefix = "sub_str",
              )
              CurrentOutputCard(
                outText = (comp.runtime.outputs["out"] ?: SignalValue.Unconnected).formatShort(),
                valueColor = NodeStringAmber,
              )
            }
          }
          ComponentType.STRING_INSERT -> {
            val wiredInd1 = wires.any { it.toComponentId == comp.id && it.toPortId == "ind1" }
            val wiredInd2 = wires.any { it.toComponentId == comp.id && it.toPortId == "ind2" }
            val wiredStr = wires.any { it.toComponentId == comp.id && it.toPortId == "str" }
            val wiredSrcStr = wires.any { it.toComponentId == comp.id && it.toPortId == "srcstr" }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              ConstantNumberRow(
                label = "First Index (Ind1)",
                value = comp.config.constA,
                isWired = wiredInd1,
                onValueChanged = { onUpdateConstA(comp.id, it) },
                testTagPrefix = "insert_ind1",
              )
              ConstantNumberRow(
                label = "Second Index (Ind2)",
                value = comp.config.constB,
                isWired = wiredInd2,
                onValueChanged = { onUpdateConstB(comp.id, it) },
                testTagPrefix = "insert_ind2",
              )
              ConstantStringRow(
                label = "Insert String (Str)",
                value = comp.config.constStrA,
                isWired = wiredStr,
                onValueChanged = { onUpdateConstStrA(comp.id, it) },
                testTagPrefix = "insert_str",
              )
              ConstantStringRow(
                label = "Source String (Srcstr)",
                value = comp.config.constStrIn,
                isWired = wiredSrcStr,
                onValueChanged = { onUpdateConstStrIn(comp.id, it) },
                testTagPrefix = "insert_srcstr",
              )
              CurrentOutputCard(
                outText = (comp.runtime.outputs["out"] ?: SignalValue.Unconnected).formatShort(),
                valueColor = NodeStringAmber,
              )
            }
          }
          ComponentType.MUX -> {
            val actionVal = (comp.runtime.inputs["action"] as? SignalValue.BoolVal)?.value == true
            val trueVal = (comp.runtime.inputs["true_in"] ?: SignalValue.Unconnected).formatShort()
            val falseVal = (comp.runtime.inputs["false_in"] ?: SignalValue.Unconnected).formatShort()
            val outVal = (comp.runtime.outputs["out"] ?: SignalValue.Unconnected).formatShort()
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              CurrentOutputCard(
                outText = "${if (actionVal) "TRUE" else "FALSE"} ($trueVal / $falseVal) -> $outVal",
                valueColor = if (actionVal) NodeBoolOrange else NodeUniversalWhite,
              )
            }
          }
          ComponentType.MUX_4,
          ComponentType.MUX_6 -> {
            val maxCh = if (comp.type == ComponentType.MUX_4) 4 else 6
            val wiredAct = wires.any { it.toComponentId == comp.id && it.toPortId == "action" }
            val rawAct = (comp.runtime.inputs["action"] as? SignalValue.NumberVal)?.value ?: comp.config.constIn
            val ch = round(rawAct).toInt().coerceIn(1, maxCh)
            val outVal = (comp.runtime.outputs["out"] ?: SignalValue.Unconnected).formatShort()
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              ConstantNumberRow(
                label = "Action Channel (1..$maxCh)",
                value = comp.config.constIn,
                isWired = wiredAct,
                onValueChanged = { onUpdateConstIn(comp.id, it) },
                testTagPrefix = "mux_action",
              )
              CurrentOutputCard(
                outText = "CH$ch -> $outVal",
                valueColor = NodeVectorPurple,
              )
            }
          }
          ComponentType.BUTTON -> {
            ButtonConfigSection(
              comp = comp,
              onToggleableChanged = { onUpdateButtonToggleable(comp.id, it) },
            )
          }
          ComponentType.DUAL_BUTTON -> {
            DualButtonConfigSection(
              comp = comp,
              onToggleableChangedA = { onUpdateDualButtonToggleable(comp.id, true, it) },
              onToggleableChangedB = { onUpdateDualButtonToggleable(comp.id, false, it) },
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
              onUpdateConfig = { color, trail, res, vec2In ->
                onUpdate8x8Config(comp.id, color, trail, res, vec2In)
              },
              onClearPixels = { onClear8x8Pixels(comp.id) },
            )
          }
          ComponentType.ROUND -> {
            val wiredIn = wires.any { it.toComponentId == comp.id && it.toPortId == "in" }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              SingleNumeralConstSection(
                comp = comp,
                isWiredIn = wiredIn,
                onUpdateConstIn = { onUpdateConstIn(comp.id, it) },
              )
              RoundConfigSection(
                comp = comp,
                onUpdateDecimals = { onUpdateRoundDecimals(comp.id, it) },
              )
            }
          }
          ComponentType.ABSOLUTE,
          ComponentType.NEGATE,
          ComponentType.FLOOR,
          ComponentType.CEILING -> {
            val wiredIn = wires.any { it.toComponentId == comp.id && it.toPortId == "in" }
            SingleNumeralConstSection(
              comp = comp,
              isWiredIn = wiredIn,
              onUpdateConstIn = { onUpdateConstIn(comp.id, it) },
            )
          }
          ComponentType.EQUAL,
          ComponentType.GREATER_THAN,
          ComponentType.LESS_THAN,
          ComponentType.GREATER_OR_EQUAL,
          ComponentType.LESS_OR_EQUAL,
          ComponentType.ADD,
          ComponentType.SUBTRACT,
          ComponentType.DIVIDE,
          ComponentType.MULTIPLY,
          ComponentType.MODULO,
          ComponentType.POWER,
          ComponentType.MIN,
          ComponentType.MAX -> {
            val wiredA = wires.any { it.toComponentId == comp.id && it.toPortId == "a" }
            val wiredB = wires.any { it.toComponentId == comp.id && it.toPortId == "b" }
            DualNumeralConstSection(
              comp = comp,
              isWiredA = wiredA,
              isWiredB = wiredB,
              onUpdateConstA = { onUpdateConstA(comp.id, it) },
              onUpdateConstB = { onUpdateConstB(comp.id, it) },
            )
          }
          ComponentType.CLAMP -> {
            val wiredVal = wires.any { it.toComponentId == comp.id && it.toPortId == "val" }
            val wiredMin = wires.any { it.toComponentId == comp.id && it.toPortId == "min" }
            val wiredMax = wires.any { it.toComponentId == comp.id && it.toPortId == "max" }
            val outSig = (comp.runtime.outputs["out"] ?: SignalValue.NumberVal(0.0)).formatShort()
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              ConstantNumberRow(
                label = "Value",
                value = comp.config.constIn,
                isWired = wiredVal,
                onValueChanged = { onUpdateConstIn(comp.id, it) },
                testTagPrefix = "clamp_val",
              )
              ConstantNumberRow(
                label = "Min",
                value = comp.config.constA,
                isWired = wiredMin,
                onValueChanged = { onUpdateConstA(comp.id, it) },
                testTagPrefix = "clamp_min",
              )
              ConstantNumberRow(
                label = "Max",
                value = comp.config.constB,
                isWired = wiredMax,
                onValueChanged = { onUpdateConstB(comp.id, it) },
                testTagPrefix = "clamp_max",
              )
              CurrentOutputCard(
                outText = outSig,
                valueColor = NodeNumberGreen,
              )
            }
          }
          ComponentType.VECTOR2_COMBINER -> {
            val wiredX = wires.any { it.toComponentId == comp.id && it.toPortId == "x" }
            val wiredY = wires.any { it.toComponentId == comp.id && it.toPortId == "y" }
            val outVec = (comp.runtime.outputs["out"] ?: SignalValue.Unconnected).formatShort()
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              ConstantNumberRow(
                label = "X Number",
                value = comp.config.constA,
                isWired = wiredX,
                onValueChanged = { onUpdateConstA(comp.id, it) },
                testTagPrefix = "v2comb_x",
              )
              ConstantNumberRow(
                label = "Y Number",
                value = comp.config.constB,
                isWired = wiredY,
                onValueChanged = { onUpdateConstB(comp.id, it) },
                testTagPrefix = "v2comb_y",
              )
              CurrentOutputCard(
                outText = outVec,
                valueColor = NodeVectorPurple,
              )
            }
          }
          ComponentType.VECTOR2_DIST_DIAGONAL,
          ComponentType.VECTOR2_DIST_STRAIGHT -> {
            val wiredA = wires.any { it.toComponentId == comp.id && it.toPortId == "a" }
            val wiredB = wires.any { it.toComponentId == comp.id && it.toPortId == "b" }
            val outDist = (comp.runtime.outputs["out"] ?: SignalValue.Unconnected).formatShort()
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              ConstantNumberRow(
                label = "Fallback Pos A X",
                value = comp.config.constA,
                isWired = wiredA,
                onValueChanged = { onUpdateConstA(comp.id, it) },
                testTagPrefix = "v2dist_ax",
              )
              ConstantNumberRow(
                label = "Fallback Pos A Y",
                value = comp.config.constB,
                isWired = wiredA,
                onValueChanged = { onUpdateConstB(comp.id, it) },
                testTagPrefix = "v2dist_ay",
              )
              ConstantNumberRow(
                label = "Fallback Pos B X",
                value = comp.config.constVecBX,
                isWired = wiredB,
                onValueChanged = { onUpdateConstVecBX(comp.id, it) },
                testTagPrefix = "v2dist_bx",
              )
              ConstantNumberRow(
                label = "Fallback Pos B Y",
                value = comp.config.constVecBY,
                isWired = wiredB,
                onValueChanged = { onUpdateConstVecBY(comp.id, it) },
                testTagPrefix = "v2dist_by",
              )
              CurrentOutputCard(
                outText = outDist,
                valueColor = NodeNumberGreen,
              )
            }
          }
          ComponentType.VECTOR2_SPLIT,
          ComponentType.VECTOR2_NORMALIZE,
          ComponentType.VECTOR2_MAGNITUDE -> {
            val wiredIn = wires.any { it.toComponentId == comp.id && it.toPortId == "in" }
            val summaryText =
              if (comp.type == ComponentType.VECTOR2_SPLIT) {
                val outX = (comp.runtime.outputs["x"] ?: SignalValue.Unconnected).formatShort()
                val outY = (comp.runtime.outputs["y"] ?: SignalValue.Unconnected).formatShort()
                "X: $outX  |  Y: $outY"
              } else {
                (comp.runtime.outputs["out"] ?: SignalValue.Unconnected).formatShort()
              }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              ConstantNumberRow(
                label = "Fallback X (Const A)",
                value = comp.config.constA,
                isWired = wiredIn,
                onValueChanged = { onUpdateConstA(comp.id, it) },
                testTagPrefix = "v2split_x",
              )
              ConstantNumberRow(
                label = "Fallback Y (Const B)",
                value = comp.config.constB,
                isWired = wiredIn,
                onValueChanged = { onUpdateConstB(comp.id, it) },
                testTagPrefix = "v2split_y",
              )
              CurrentOutputCard(
                outText = summaryText,
                valueColor = NodeNumberGreen,
              )
            }
          }
          ComponentType.TOUCHSCREEN,
          ComponentType.TOUCHSCREEN_COMPONENT -> {
            TouchscreenConfigSection(
              comp = comp,
              onUpdateCoords = { x, y -> onUpdateTouchscreenCoords(comp.id, x, y) },
            )
          }
          ComponentType.UI_PLACER -> {
            UiPlacerConfigSection(
              comp = comp,
              onUpdateConfig = { hold, sz, lbl -> onUpdateUiPlacerConfig(comp.id, hold, sz, lbl) },
              onStartPlacement = { onStartUiPlacement(comp.id) },
            )
          }
          ComponentType.SCREEN_UI -> {
            ScreenUiConfigSection(
              comp = comp,
              onUpdateConfig = { lbl, hex -> onUpdateScreenUiConfig(comp.id, lbl, hex) },
              onStartPlacement = { onStartUiPlacement(comp.id) },
            )
          }
          ComponentType.SOURCE_INPUT -> {
            val outSig = comp.runtime.outputs["out"] ?: SignalValue.Unconnected
            val boundType = comp.runtime.vehicleBoundSignalType ?: SignalType.UNIVERSAL
            val tagText = comp.connectionTag.ifBlank { "---" }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text(
                text = "Tag #$tagText • Mode: ${boundType.displayName}",
                style = MaterialTheme.typography.labelMedium,
                fontFamily = JetBrainsMonoFontFamily,
                color = if (comp.runtime.vehicleBoundSignalType != null) boundType.color else AccentCyan,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "Receives vehicle telemetry via Connections. Universal node automatically adapts to the linked signal type.",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
              )
              CurrentOutputCard(
                outText = outSig.formatShort(),
                valueColor = boundType.color,
              )
            }
          }
          ComponentType.SOURCE_OUTPUT -> {
            val inSig = comp.runtime.inputs["in"] ?: SignalValue.Unconnected
            val boundType = comp.runtime.vehicleBoundSignalType ?: SignalType.UNIVERSAL
            val tagText = comp.connectionTag.ifBlank { "---" }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text(
                text = "Tag #$tagText • Mode: ${boundType.displayName}",
                style = MaterialTheme.typography.labelMedium,
                fontFamily = JetBrainsMonoFontFamily,
                color = if (comp.runtime.vehicleBoundSignalType != null) boundType.color else AccentCyan,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "Bridges Circuitry signal into a tagged Ingrounds Content connection. Universal node adapts to the required type when linked.",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
              )
              CurrentOutputCard(
                outText = inSig.formatShort(),
                valueColor = boundType.color,
              )
            }
          }
          else -> {
            val outColor =
              when (comp.type.category) {
                ComponentCategory.STRING -> NodeStringAmber
                ComponentCategory.MEMORY -> AccentMemoryTeal
                ComponentCategory.COLOR -> NodeHexOrange
                ComponentCategory.MATH -> NodeNumberGreen
                ComponentCategory.VECTOR2,
                ComponentCategory.SENSORS -> NodeVectorPurple
                else -> AccentCyan
              }
            CurrentOutputCard(
              outText = (comp.runtime.outputs["out"] ?: SignalValue.Unconnected).formatShort(),
              valueColor = outColor,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun OverviewBackendPanel(
  components: List<CircuitComponent>,
  selectedComponent: CircuitComponent?,
  wires: List<Wire>,
  onInspectComponent: (String) -> Unit,
  onReplayTips: () -> Unit,
) {
  val ordered =
    remember(components, selectedComponent?.id) {
      if (selectedComponent == null) {
        components
      } else {
        listOf(selectedComponent) + components.filterNot { it.id == selectedComponent.id }
      }
    }

  Box(
    modifier =
      Modifier
        .widthIn(max = 600.dp)
        .fillMaxWidth()
        .padding(horizontal = 10.dp)
        .clip(RoundedCornerShape(18.dp))
        .background(SurfacePanel)
        .border(1.dp, NodeVectorPurple.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
        .padding(12.dp)
        .testTag("overview_backend_panel"),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Backend Overview (${components.size})",
            style = MaterialTheme.typography.titleSmall,
            color = NodeVectorPurple,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "All I/O, functions & fallbacks • Tap Display or Distance on canvas",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = TextMuted,
          )
        }
        Row(
          modifier =
            Modifier
              .heightIn(min = 38.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(NodeVectorPurple.copy(alpha = 0.16f))
              .border(1.dp, NodeVectorPurple.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
              .clickable(onClick = onReplayTips)
              .padding(horizontal = 10.dp, vertical = 6.dp)
              .testTag("overview_replay_tips_button"),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.Lightbulb,
            contentDescription = "Show Overview Tips",
            tint = NodeVectorPurple,
            modifier = Modifier.size(15.dp),
          )
          Text(
            text = "Tips",
            style = MaterialTheme.typography.labelSmall,
            color = NodeVectorPurple,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      if (ordered.isEmpty()) {
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .background(SurfaceCard)
              .padding(12.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "No components placed yet. Build components to inspect backend data.",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
          )
        }
      } else {
        Column(
          modifier =
            Modifier
              .fillMaxWidth()
              .heightIn(max = 250.dp)
              .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          ordered.forEach { comp ->
            val info = remember(comp, wires) { describeComponentBackend(comp, wires) }
            val isSel = comp.id == selectedComponent?.id
            val inspectLabel =
              when (comp.type) {
                ComponentType.SCREEN_8X8 -> "Pixel Matrix"
                ComponentType.SCREEN -> "View Display"
                ComponentType.LAMP -> "View Lamp"
                ComponentType.VECTOR2_DIST_DIAGONAL,
                ComponentType.VECTOR2_DIST_STRAIGHT -> "Vector2 Plane"
                else -> null
              }

            Column(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .background(SurfaceCard)
                  .border(
                    width = 1.dp,
                    color = if (isSel) AccentCyan else BorderSubtle,
                    shape = RoundedCornerShape(10.dp),
                  )
                  .padding(horizontal = 10.dp, vertical = 8.dp)
                  .testTag("overview_item_${comp.id}"),
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "${comp.type.displayName} (${comp.type.shortLabel})",
                  style = MaterialTheme.typography.labelMedium,
                  color = if (isSel) AccentCyan else TextPrimary,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
                if (inspectLabel != null) {
                  Row(
                    modifier =
                      Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(7.dp))
                        .background(NodeVectorPurple.copy(alpha = 0.16f))
                        .border(1.dp, NodeVectorPurple.copy(alpha = 0.65f), RoundedCornerShape(7.dp))
                        .clickable { onInspectComponent(comp.id) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("overview_inspect_${comp.id}"),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Icon(
                      imageVector =
                        when (comp.type) {
                          ComponentType.SCREEN_8X8, ComponentType.SCREEN -> Icons.Rounded.GridOn
                          ComponentType.LAMP -> Icons.Rounded.Lightbulb
                          else -> Icons.Rounded.Explore
                        },
                      contentDescription = inspectLabel,
                      tint = NodeVectorPurple,
                      modifier = Modifier.size(13.dp),
                    )
                    Text(
                      text = inspectLabel,
                      style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                      color = NodeVectorPurple,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                }
              }

              // Stacked singular Inputs section
              Text(
                text = "Inputs",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = TextMuted,
                fontWeight = FontWeight.Bold,
              )
              if (info.inputStats.isEmpty()) {
                Text(
                  text = "  None",
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                  fontFamily = JetBrainsMonoFontFamily,
                  color = TextMuted,
                )
              } else {
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                  info.inputStats.forEach { stat ->
                    OverviewPortStatRow(stat = stat, valueColor = TextSecondary)
                  }
                }
              }

              // Stacked singular Outputs section
              Text(
                text = "Outputs",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = NodeNumberGreen,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 2.dp),
              )
              if (info.outputStats.isEmpty()) {
                Text(
                  text = "  None",
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                  fontFamily = JetBrainsMonoFontFamily,
                  color = TextMuted,
                )
              } else {
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                  info.outputStats.forEach { stat ->
                    OverviewPortStatRow(stat = stat, valueColor = NodeNumberGreen)
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun OverviewPortStatRow(
  stat: OverviewPortStat,
  valueColor: Color,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(start = 6.dp),
    horizontalArrangement = Arrangement.spacedBy(5.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = "${stat.portLabel}:",
      style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
      fontFamily = JetBrainsMonoFontFamily,
      color = TextMuted,
      maxLines = 1,
    )
    if (stat.literalColor != null) {
      Box(
        modifier =
          Modifier
            .size(10.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(stat.literalColor)
            .border(1.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(2.dp)),
      )
    }
    Text(
      text = stat.literalHex ?: stat.valueText,
      style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
      fontFamily = JetBrainsMonoFontFamily,
      color = if (stat.literalHex != null) stat.literalColor ?: NodeHexOrange else valueColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f, fill = false),
    )
  }
}

@Composable
private fun CurrentOutputCard(outText: String, valueColor: Color) {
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
      color = valueColor,
    )
  }
}

@Composable
private fun CounterConfigSection(
  comp: CircuitComponent,
  onUpdateStep: (Double) -> Unit,
  onUpdateDefault: (Double) -> Unit,
  onReset: () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    ConnectedValueChanger(
      label = "Increment Amount (+1 Input)",
      value = comp.config.counterStep,
      onValueChanged = { onUpdateStep(roundMax3Decimals(it)) },
      testTagPrefix = "counter_step",
      accentColor = NodeNumberGreen,
      stateKey = comp.id,
    )

    ConnectedValueChanger(
      label = "Default Value (on Reset)",
      subtitle = "Counter returns here when Rst triggers",
      value = comp.config.counterDefault,
      onValueChanged = { onUpdateDefault(roundMax3Decimals(it)) },
      testTagPrefix = "counter_default",
      accentColor = AccentCyan,
      stateKey = comp.id,
    )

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
                .minimumInteractiveComponentSize()
                .heightIn(min = 48.dp)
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
        modifier = Modifier.heightIn(min = 48.dp).testTag("counter_reset_button"),
      ) {
        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(stringResource(R.string.action_reset), fontSize = 12.sp)
      }
    }
  }
}

@Composable
private fun ConstantConfigSection(
  comp: CircuitComponent,
  onUpdateConstantConfig: (ConstantMode?, Double?, String?, Boolean?, Double?, Double?, String?, Triple<Int, Int, Int>?) -> Unit,
) {
  UniversalModeValueEditor(
    idKey = "${comp.id}_constant",
    mode = comp.config.constantMode,
    numberVal = comp.config.constantNumber,
    stringVal = comp.config.constantString,
    boolVal = comp.config.constantBool,
    vecXVal = comp.config.constantVecX,
    vecYVal = comp.config.constantVecY,
    hexVal = comp.config.constantHexColor,
    rgbVal = Triple(comp.config.constantRgbR, comp.config.constantRgbG, comp.config.constantRgbB),
    undefinedHint = "Undefined placeholder — outputs no active signal until set.",
    tagPrefix = "constant",
    onModeSelected = { onUpdateConstantConfig(it, null, null, null, null, null, null, null) },
    onNumberChanged = { onUpdateConstantConfig(null, it, null, null, null, null, null, null) },
    onStringChanged = { onUpdateConstantConfig(null, null, it, null, null, null, null, null) },
    onBoolChanged = { onUpdateConstantConfig(null, null, null, it, null, null, null, null) },
    onVecChanged = { vx, vy -> onUpdateConstantConfig(null, null, null, null, vx, vy, null, null) },
    onHexChanged = { onUpdateConstantConfig(null, null, null, null, null, null, it, null) },
    onRgbChanged = { r, g, b -> onUpdateConstantConfig(null, null, null, null, null, null, null, Triple(r, g, b)) },
  )
}

@Composable
private fun MemoryConfigSection(
  comp: CircuitComponent,
  onResetMemory: () -> Unit,
  onUpdateStoredValue: (SignalValue) -> Unit,
  onUpdateDefaultConfig: (ConstantMode?, Double?, String?, Boolean?, Double?, Double?, String?, Triple<Int, Int, Int>?) -> Unit,
) {
  val saved = comp.runtime.savedMemoryValue
  val released = comp.runtime.releasedMemoryValue
  val savedMode =
    when (saved) {
      is SignalValue.BoolVal -> ConstantMode.BOOL
      is SignalValue.NumberVal -> ConstantMode.NUMBER
      is SignalValue.StringVal -> ConstantMode.STRING
      is SignalValue.Vector2Val -> ConstantMode.VECTOR2
      is SignalValue.RgbVal -> ConstantMode.RGB
      is SignalValue.HexColorVal -> ConstantMode.HEX_COLOR
      SignalValue.Unconnected -> ConstantMode.UNDEFINED
    }
  var savedNum by remember(comp.id) {
    mutableStateOf((saved as? SignalValue.NumberVal)?.value ?: 0.0)
  }
  var savedStr by remember(comp.id) {
    mutableStateOf((saved as? SignalValue.StringVal)?.value ?: "")
  }
  var savedBool by remember(comp.id) {
    mutableStateOf((saved as? SignalValue.BoolVal)?.value ?: false)
  }
  var savedVecX by remember(comp.id) {
    mutableStateOf((saved as? SignalValue.Vector2Val)?.x ?: 0.0)
  }
  var savedVecY by remember(comp.id) {
    mutableStateOf((saved as? SignalValue.Vector2Val)?.y ?: 0.0)
  }
  var savedHex by remember(comp.id) {
    mutableStateOf((saved as? SignalValue.HexColorVal)?.hex ?: "#FF9100")
  }
  var savedRgb by remember(comp.id) {
    val c = (saved as? SignalValue.RgbVal)?.clamped()
    mutableStateOf(if (c != null) Triple(c.r, c.g, c.b) else Triple(56, 189, 248))
  }
  if (saved is SignalValue.NumberVal) savedNum = saved.value
  if (saved is SignalValue.StringVal) savedStr = saved.value
  if (saved is SignalValue.BoolVal) savedBool = saved.value
  if (saved is SignalValue.Vector2Val) {
    savedVecX = saved.x
    savedVecY = saved.y
  }
  if (saved is SignalValue.HexColorVal) savedHex = saved.hex
  if (saved is SignalValue.RgbVal) {
    val c = saved.clamped()
    savedRgb = Triple(c.r, c.g, c.b)
  }

  val savedColor =
    when (saved) {
      is SignalValue.BoolVal -> NodeBoolOrange
      is SignalValue.NumberVal -> NodeNumberGreen
      is SignalValue.StringVal -> NodeStringAmber
      is SignalValue.Vector2Val -> NodeVectorPurple
      is SignalValue.RgbVal -> NodeRgbCyan
      is SignalValue.HexColorVal -> hexToComposeColor(saved.hex, NodeHexOrange)
      SignalValue.Unconnected -> TextMuted
    }

  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    // Live Released Out summary + Reset button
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
          text = "Stored: ${if (saved == SignalValue.Unconnected) "--" else saved.formatShort()}",
          style = MaterialTheme.typography.titleSmall,
          fontFamily = JetBrainsMonoFontFamily,
          color = savedColor,
        )
        Text(
          text = "Released Out: ${if (released == SignalValue.Unconnected) "--" else released.formatShort()}",
          style = MaterialTheme.typography.labelSmall,
          fontFamily = JetBrainsMonoFontFamily,
          color = TextSecondary,
        )
      }

      Button(
        onClick = onResetMemory,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = SurfaceElevated,
            contentColor = NodeBoolOrange,
          ),
        modifier = Modifier.heightIn(min = 40.dp).testTag("memory_reset_button"),
      ) {
        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(stringResource(R.string.action_reset), fontSize = 12.sp)
      }
    }

    // Stored Value editor (editable like Constant, cleared/reset on Rst)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Text(
        text = "Stored Value (can be lost by Reset)",
        style = MaterialTheme.typography.labelMedium,
        color = TextSecondary,
      )
      UniversalModeValueEditor(
        idKey = "${comp.id}_stored",
        mode = savedMode,
        numberVal = savedNum,
        stringVal = savedStr,
        boolVal = savedBool,
        vecXVal = savedVecX,
        vecYVal = savedVecY,
        hexVal = savedHex,
        rgbVal = savedRgb,
        undefinedHint = "Stored value is empty (--).",
        tagPrefix = "memory_stored",
        onModeSelected = { nextMode ->
          when (nextMode) {
            ConstantMode.UNDEFINED -> onUpdateStoredValue(SignalValue.Unconnected)
            ConstantMode.NUMBER -> onUpdateStoredValue(SignalValue.NumberVal(savedNum))
            ConstantMode.STRING -> onUpdateStoredValue(SignalValue.StringVal(savedStr))
            ConstantMode.BOOL -> onUpdateStoredValue(SignalValue.BoolVal(savedBool))
            ConstantMode.VECTOR2 -> onUpdateStoredValue(SignalValue.Vector2Val(savedVecX, savedVecY))
            ConstantMode.RGB ->
              onUpdateStoredValue(SignalValue.RgbVal(savedRgb.first, savedRgb.second, savedRgb.third))
            ConstantMode.HEX_COLOR -> onUpdateStoredValue(SignalValue.HexColorVal(normalizeHexColor(savedHex)))
          }
        },
        onNumberChanged = { n ->
          savedNum = n
          onUpdateStoredValue(SignalValue.NumberVal(n))
        },
        onStringChanged = { s ->
          savedStr = s
          onUpdateStoredValue(SignalValue.StringVal(s))
        },
        onBoolChanged = { b ->
          savedBool = b
          onUpdateStoredValue(SignalValue.BoolVal(b))
        },
        onVecChanged = { vx, vy ->
          savedVecX = vx
          savedVecY = vy
          onUpdateStoredValue(SignalValue.Vector2Val(vx, vy))
        },
        onHexChanged = { hx ->
          savedHex = hx
          onUpdateStoredValue(SignalValue.HexColorVal(normalizeHexColor(hx)))
        },
        onRgbChanged = { r, g, b ->
          val next = Triple(r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))
          savedRgb = next
          onUpdateStoredValue(SignalValue.RgbVal(next.first, next.second, next.third))
        },
      )
    }

    // Default Value on Reset (defaults to Undefined)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Text(
        text = "Default Value (when Reset triggers)",
        style = MaterialTheme.typography.labelMedium,
        color = TextSecondary,
      )
      UniversalModeValueEditor(
        idKey = "${comp.id}_default",
        mode = comp.config.memoryDefaultMode,
        numberVal = comp.config.memoryDefaultNumber,
        stringVal = comp.config.memoryDefaultString,
        boolVal = comp.config.memoryDefaultBool,
        vecXVal = comp.config.memoryDefaultVecX,
        vecYVal = comp.config.memoryDefaultVecY,
        hexVal = comp.config.memoryDefaultHexColor,
        rgbVal = Triple(
          comp.config.memoryDefaultRgbR,
          comp.config.memoryDefaultRgbG,
          comp.config.memoryDefaultRgbB,
        ),
        undefinedHint = "Default on Reset is Undefined (--).",
        tagPrefix = "memory_default",
        onModeSelected = { onUpdateDefaultConfig(it, null, null, null, null, null, null, null) },
        onNumberChanged = { onUpdateDefaultConfig(null, it, null, null, null, null, null, null) },
        onStringChanged = { onUpdateDefaultConfig(null, null, it, null, null, null, null, null) },
        onBoolChanged = { onUpdateDefaultConfig(null, null, null, it, null, null, null, null) },
        onVecChanged = { vx, vy -> onUpdateDefaultConfig(null, null, null, null, vx, vy, null, null) },
        onHexChanged = { onUpdateDefaultConfig(null, null, null, null, null, null, it, null) },
        onRgbChanged = { r, g, b ->
          onUpdateDefaultConfig(null, null, null, null, null, null, null, Triple(r, g, b))
        },
      )
    }
  }
}

@Composable
private fun Memory8BitConfigSection(
  comp: CircuitComponent,
  isAddrWired: Boolean,
  onSelectAddress: (Int) -> Unit,
  onUpdateSlotValue: (Int, SignalValue) -> Unit,
  onClearSlot: (Int) -> Unit,
  onResetAll: () -> Unit,
) {
  val activeSlot =
    if (isAddrWired) {
      val raw = (comp.runtime.inputs["addr"] as? SignalValue.NumberVal)?.value ?: comp.config.memory8Address.toDouble()
      round(raw).toInt().coerceIn(1, 8)
    } else {
      comp.config.memory8Address.coerceIn(1, 8)
    }
  val slotSig = comp.runtime.memory8Slots[activeSlot] ?: SignalValue.Unconnected
  val slotMode =
    when (slotSig) {
      is SignalValue.BoolVal -> ConstantMode.BOOL
      is SignalValue.NumberVal -> ConstantMode.NUMBER
      is SignalValue.StringVal -> ConstantMode.STRING
      is SignalValue.Vector2Val -> ConstantMode.VECTOR2
      is SignalValue.RgbVal -> ConstantMode.RGB
      is SignalValue.HexColorVal -> ConstantMode.HEX_COLOR
      SignalValue.Unconnected -> ConstantMode.UNDEFINED
    }
  var slotNum by remember(comp.id, activeSlot) {
    mutableStateOf((slotSig as? SignalValue.NumberVal)?.value ?: 0.0)
  }
  var slotStr by remember(comp.id, activeSlot) {
    mutableStateOf((slotSig as? SignalValue.StringVal)?.value ?: "")
  }
  var slotBool by remember(comp.id, activeSlot) {
    mutableStateOf((slotSig as? SignalValue.BoolVal)?.value ?: false)
  }
  var slotVecX by remember(comp.id, activeSlot) {
    mutableStateOf((slotSig as? SignalValue.Vector2Val)?.x ?: 0.0)
  }
  var slotVecY by remember(comp.id, activeSlot) {
    mutableStateOf((slotSig as? SignalValue.Vector2Val)?.y ?: 0.0)
  }
  var slotHex by remember(comp.id, activeSlot) {
    mutableStateOf((slotSig as? SignalValue.HexColorVal)?.hex ?: "#FF9100")
  }
  var slotRgb by remember(comp.id, activeSlot) {
    val c = (slotSig as? SignalValue.RgbVal)?.clamped()
    mutableStateOf(if (c != null) Triple(c.r, c.g, c.b) else Triple(56, 189, 248))
  }
  if (slotSig is SignalValue.NumberVal) slotNum = slotSig.value
  if (slotSig is SignalValue.StringVal) slotStr = slotSig.value
  if (slotSig is SignalValue.BoolVal) slotBool = slotSig.value
  if (slotSig is SignalValue.Vector2Val) {
    slotVecX = slotSig.x
    slotVecY = slotSig.y
  }
  if (slotSig is SignalValue.HexColorVal) slotHex = slotSig.hex
  if (slotSig is SignalValue.RgbVal) {
    val c = slotSig.clamped()
    slotRgb = Triple(c.r, c.g, c.b)
  }

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Address Slots (1–8)",
          style = MaterialTheme.typography.titleSmall,
          color = TextPrimary,
        )
        Text(
          text =
            if (isAddrWired) {
              "WIRED"
            } else {
              "Tap slot #1..8 (${comp.runtime.memory8Slots.size}/8 stored permanently)"
            },
          style = MaterialTheme.typography.labelSmall,
          color = if (isAddrWired) NodeBoolOrange else AccentMemoryTeal,
        )
      }
      Button(
        onClick = onResetAll,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = SurfaceElevated,
            contentColor = ErrorRed,
          ),
        modifier = Modifier.heightIn(min = 48.dp).testTag("memory8_reset_all_button"),
      ) {
        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text("Reset All", fontSize = 12.sp)
      }
    }

    // 8 Slot Picker Grid
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      (1..8).forEach { slot ->
        val selected = slot == activeSlot
        val hasData = comp.runtime.memory8Slots.containsKey(slot)
        Box(
          modifier =
            Modifier
              .minimumInteractiveComponentSize()
              .size(width = 44.dp, height = 40.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(
                when {
                  selected -> AccentMemoryTeal.copy(alpha = 0.24f)
                  hasData -> SurfaceElevated
                  else -> SurfaceCard
                },
              )
              .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) AccentMemoryTeal else if (hasData) AccentMemoryTeal.copy(alpha = 0.45f) else BorderSubtle,
                shape = RoundedCornerShape(10.dp),
              )
              .clickable(enabled = !isAddrWired) { onSelectAddress(slot) }
              .testTag("memory8_slot_$slot"),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = if (hasData) "#$slot*" else "#$slot",
            style = MaterialTheme.typography.labelMedium,
            fontFamily = JetBrainsMonoFontFamily,
            color = if (selected) AccentMemoryTeal else if (hasData) TextPrimary else TextMuted,
            fontWeight = if (selected || hasData) FontWeight.Bold else FontWeight.Medium,
          )
        }
      }
    }

    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(10.dp))
          .background(SurfaceCard)
          .padding(horizontal = 12.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Slot #$activeSlot: ${if (slotSig == SignalValue.Unconnected) "EMPTY" else slotSig.formatShort()}",
        style = MaterialTheme.typography.labelMedium,
        fontFamily = JetBrainsMonoFontFamily,
        color = if (slotSig != SignalValue.Unconnected) AccentMemoryTeal else TextMuted,
      )
      if (slotSig != SignalValue.Unconnected) {
        Button(
          onClick = { onClearSlot(activeSlot) },
          colors =
            ButtonDefaults.buttonColors(
              containerColor = SurfaceElevated,
              contentColor = NodeBoolOrange,
            ),
          modifier = Modifier.heightIn(min = 48.dp).testTag("memory8_clear_slot_button"),
        ) {
          Text("Clear #$activeSlot", fontSize = 11.sp)
        }
      }
    }

    UniversalModeValueEditor(
      idKey = "${comp.id}_slot_$activeSlot",
      mode = slotMode,
      numberVal = slotNum,
      stringVal = slotStr,
      boolVal = slotBool,
      vecXVal = slotVecX,
      vecYVal = slotVecY,
      hexVal = slotHex,
      rgbVal = slotRgb,
      undefinedHint = "Slot #$activeSlot is empty until Set triggers or edited here.",
      tagPrefix = "memory8_slot_val",
      onModeSelected = { nextMode ->
        when (nextMode) {
          ConstantMode.UNDEFINED -> onUpdateSlotValue(activeSlot, SignalValue.Unconnected)
          ConstantMode.NUMBER -> onUpdateSlotValue(activeSlot, SignalValue.NumberVal(slotNum))
          ConstantMode.STRING -> onUpdateSlotValue(activeSlot, SignalValue.StringVal(slotStr))
          ConstantMode.BOOL -> onUpdateSlotValue(activeSlot, SignalValue.BoolVal(slotBool))
          ConstantMode.VECTOR2 -> onUpdateSlotValue(activeSlot, SignalValue.Vector2Val(slotVecX, slotVecY))
          ConstantMode.RGB ->
            onUpdateSlotValue(activeSlot, SignalValue.RgbVal(slotRgb.first, slotRgb.second, slotRgb.third))
          ConstantMode.HEX_COLOR -> onUpdateSlotValue(activeSlot, SignalValue.HexColorVal(normalizeHexColor(slotHex)))
        }
      },
      onNumberChanged = { n ->
        slotNum = n
        onUpdateSlotValue(activeSlot, SignalValue.NumberVal(n))
      },
      onStringChanged = { s ->
        slotStr = s
        onUpdateSlotValue(activeSlot, SignalValue.StringVal(s))
      },
      onBoolChanged = { b ->
        slotBool = b
        onUpdateSlotValue(activeSlot, SignalValue.BoolVal(b))
      },
      onVecChanged = { vx, vy ->
        slotVecX = vx
        slotVecY = vy
        onUpdateSlotValue(activeSlot, SignalValue.Vector2Val(vx, vy))
      },
      onHexChanged = { hx ->
        slotHex = hx
        onUpdateSlotValue(activeSlot, SignalValue.HexColorVal(normalizeHexColor(hx)))
      },
      onRgbChanged = { r, g, b ->
        val next = Triple(r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))
        slotRgb = next
        onUpdateSlotValue(activeSlot, SignalValue.RgbVal(next.first, next.second, next.third))
      },
    )
  }
}

@Composable
private fun RgbSourceConfigSection(
  comp: CircuitComponent,
  onUpdateHex: (String) -> Unit,
) {
  val clipboardManager = LocalClipboardManager.current
  val currentHex = normalizeHexColor(comp.config.rgbSourceHex)
  val (hueInit, satInit, valInit) = remember(currentHex) { hexToHsv(currentHex) }
  var hue by remember(comp.id) { mutableStateOf(hueInit) }
  var sat by remember(comp.id) { mutableStateOf(satInit) }
  var brightness by remember(comp.id) { mutableStateOf(valInit.coerceAtLeast(0.15f)) }
  var hexText by remember(comp.id, currentHex) { mutableStateOf(currentHex) }
  var pasteFeedback by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(currentHex) {
    val (h, s, v) = hexToHsv(currentHex)
    hue = h
    sat = s
    if (v > 0.02f) brightness = v
  }

  val rgb = parseHexToRgb(currentHex) ?: Triple(56, 189, 248)
  val previewColor = hexToComposeColor(currentHex, NodeRgbCyan)

  fun applyWheelTouch(offset: Offset, sidePx: Float) {
    val center = sidePx / 2f
    val maxR = (sidePx / 2f - 8f).coerceAtLeast(12f)
    val dx = offset.x - center
    val dy = offset.y - center
    val dist = hypot(dx, dy)
    val nextSat = (dist / maxR).coerceIn(0f, 1f)
    val angleRad = atan2(dy.toDouble(), dx.toDouble())
    val angleDeg = ((angleRad * 180.0 / PI).toFloat() + 360f) % 360f
    hue = angleDeg
    sat = nextSat
    val nextHex = hsvToHex(angleDeg, nextSat, brightness)
    hexText = nextHex
    pasteFeedback = null
    onUpdateHex(nextHex)
  }

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // Circular Color Wheel
      Box(
        modifier =
          Modifier
            .size(124.dp)
            .clip(CircleShape)
            .background(AmoledBlack)
            .testTag("rgb_source_color_wheel"),
        contentAlignment = Alignment.Center,
      ) {
        val wheelColors =
          listOf(
            Color(0xFFFF0000),
            Color(0xFFFFFF00),
            Color(0xFF00FF00),
            Color(0xFF00FFFF),
            Color(0xFF0000FF),
            Color(0xFFFF00FF),
            Color(0xFFFF0000),
          )
        Canvas(
          modifier =
            Modifier
              .size(124.dp)
              .pointerInput(brightness) {
                detectTapGestures { pos ->
                  applyWheelTouch(pos, size.width.toFloat())
                }
              }
              .pointerInput(brightness) {
                detectDragGestures { change, _ ->
                  change.consume()
                  applyWheelTouch(change.position, size.width.toFloat())
                }
              },
        ) {
          val r = (size.minDimension / 2f - 6f).coerceAtLeast(10f)
          val center = Offset(size.width / 2f, size.height / 2f)
          drawCircle(
            brush = Brush.sweepGradient(colors = wheelColors, center = center),
            radius = r,
            center = center,
          )
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(Color.White, Color.White.copy(alpha = 0f)),
                center = center,
                radius = r,
              ),
            radius = r,
            center = center,
          )
          if (brightness < 0.99f) {
            drawCircle(
              color = Color.Black.copy(alpha = (1f - brightness).coerceIn(0f, 0.85f)),
              radius = r,
              center = center,
            )
          }
          drawCircle(
            color = BorderActive,
            radius = r,
            center = center,
            style = Stroke(width = 1.6f),
          )
          val rad = (hue * PI / 180.0).toFloat()
          val knobPos =
            Offset(
              x = center.x + cos(rad) * sat * r,
              y = center.y + sin(rad) * sat * r,
            )
          drawCircle(color = previewColor, radius = 8f, center = knobPos)
          drawCircle(
            color = Color.White,
            radius = 8f,
            center = knobPos,
            style = Stroke(width = 2.2f),
          )
        }
      }

      // Live Hex <-> RGB Readout & Brightness Slider
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .background(SurfaceCard)
              .border(1.dp, previewColor.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
              .padding(horizontal = 10.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier =
              Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(previewColor)
                .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape),
          )
          Column {
            Text(
              text = currentHex,
              style = MaterialTheme.typography.titleSmall,
              fontFamily = JetBrainsMonoFontFamily,
              color = previewColor,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "RGB(${rgb.first}, ${rgb.second}, ${rgb.third})",
              style = MaterialTheme.typography.labelSmall,
              fontFamily = JetBrainsMonoFontFamily,
              color = NodeRgbCyan,
            )
          }
        }

        Text(
          text = "Brightness ${(brightness * 100).toInt()}%",
          style = MaterialTheme.typography.labelSmall,
          color = TextSecondary,
        )
        Slider(
          value = brightness,
          onValueChange = { v ->
            brightness = v
            val nextHex = hsvToHex(hue, sat, v)
            hexText = nextHex
            onUpdateHex(nextHex)
          },
          valueRange = 0.05f..1f,
          colors =
            SliderDefaults.colors(
              thumbColor = previewColor,
              activeTrackColor = previewColor,
              inactiveTrackColor = SurfaceElevated,
            ),
          modifier = Modifier.testTag("rgb_source_brightness_slider"),
        )
      }
    }

    // Direct Hex Input + Copy & Paste below the Circular Color Wheel
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      OutlinedTextField(
        value = hexText,
        onValueChange = { raw ->
          hexText = raw.take(7)
          if (isValidHexColor(raw)) {
            onUpdateHex(normalizeHexColor(raw))
          }
        },
        label = { Text("Hex") },
        singleLine = true,
        textStyle =
          MaterialTheme.typography.bodyMedium.copy(
            fontFamily = JetBrainsMonoFontFamily,
            color = previewColor,
          ),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = previewColor,
            unfocusedBorderColor = BorderSubtle,
            focusedContainerColor = AmoledBlack,
            unfocusedContainerColor = AmoledBlack,
          ),
        modifier = Modifier.weight(1.1f).testTag("rgb_source_hex_input"),
      )

      Button(
        onClick = {
          clipboardManager.setText(AnnotatedString(currentHex))
          pasteFeedback = "Copied $currentHex"
        },
        colors =
          ButtonDefaults.buttonColors(
            containerColor = SurfaceElevated,
            contentColor = NodeRgbCyan,
          ),
        modifier = Modifier.heightIn(min = 48.dp).testTag("rgb_source_copy_button"),
      ) {
        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Hex", modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text("Copy", fontSize = 12.sp)
      }

      Button(
        onClick = {
          val clip = clipboardManager.getText()?.text.orEmpty()
          val parsed = parseClipboardToHex(clip)
          if (parsed != null) {
            hexText = parsed
            onUpdateHex(parsed)
            pasteFeedback = "Pasted $parsed"
          } else {
            pasteFeedback = "Clipboard needs #RRGGBB or R,G,B"
          }
        },
        colors =
          ButtonDefaults.buttonColors(
            containerColor = SurfaceElevated,
            contentColor = NodeHexOrange,
          ),
        modifier = Modifier.heightIn(min = 48.dp).testTag("rgb_source_paste_button"),
      ) {
        Icon(Icons.Rounded.ContentPaste, contentDescription = "Paste Color", modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text("Paste", fontSize = 12.sp)
      }
    }

    pasteFeedback?.let { msg ->
      Text(
        text = msg,
        style = MaterialTheme.typography.labelSmall,
        color = if (msg.startsWith("Clipboard")) NodeBoolOrange else ActionConfirmGreen,
      )
    }
  }
}

@Composable
private fun HexEncoderConfigSection(
  comp: CircuitComponent,
  isRgbWired: Boolean,
  onUpdateFallbackRgb: (Int, Int, Int) -> Unit,
) {
  val outHex =
    (comp.runtime.outputs["out"] as? SignalValue.HexColorVal)?.let { normalizeHexColor(it.hex) }
      ?: rgbToHex(comp.config.hexEncoderR, comp.config.hexEncoderG, comp.config.hexEncoderB)
  val swatchColor = hexToComposeColor(outHex, NodeHexOrange)
  var rText by remember(comp.id, comp.config.hexEncoderR) { mutableStateOf(comp.config.hexEncoderR.toString()) }
  var gText by remember(comp.id, comp.config.hexEncoderG) { mutableStateOf(comp.config.hexEncoderG.toString()) }
  var bText by remember(comp.id, comp.config.hexEncoderB) { mutableStateOf(comp.config.hexEncoderB.toString()) }

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(SurfaceCard)
          .border(1.dp, swatchColor.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
          .padding(horizontal = 12.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier
              .size(26.dp)
              .clip(CircleShape)
              .background(swatchColor)
              .border(1.5.dp, Color.White.copy(alpha = 0.6f), CircleShape),
        )
        Column {
          Text("Encoded Hex Output", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
          Text(
            text = outHex,
            style = MaterialTheme.typography.titleMedium,
            fontFamily = JetBrainsMonoFontFamily,
            color = swatchColor,
            fontWeight = FontWeight.Bold,
          )
        }
      }
      Text(
        text = if (isRgbWired) "WIRED" else "Fallback RGB",
        style = MaterialTheme.typography.labelSmall,
        color = if (isRgbWired) NodeBoolOrange else TextMuted,
      )
    }

    if (!isRgbWired) {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = rText,
          onValueChange = { raw ->
            rText = raw
            raw.toIntOrNull()?.let { r ->
              onUpdateFallbackRgb(r, comp.config.hexEncoderG, comp.config.hexEncoderB)
            }
          },
          label = { Text("R (0-255)") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ErrorRed,
            unfocusedBorderColor = BorderSubtle,
            focusedContainerColor = AmoledBlack,
            unfocusedContainerColor = AmoledBlack,
          ),
          modifier = Modifier.weight(1f).testTag("hex_encoder_r_input"),
        )
        OutlinedTextField(
          value = gText,
          onValueChange = { raw ->
            gText = raw
            raw.toIntOrNull()?.let { g ->
              onUpdateFallbackRgb(comp.config.hexEncoderR, g, comp.config.hexEncoderB)
            }
          },
          label = { Text("G (0-255)") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = NodeNumberGreen,
            unfocusedBorderColor = BorderSubtle,
            focusedContainerColor = AmoledBlack,
            unfocusedContainerColor = AmoledBlack,
          ),
          modifier = Modifier.weight(1f).testTag("hex_encoder_g_input"),
        )
        OutlinedTextField(
          value = bText,
          onValueChange = { raw ->
            bText = raw
            raw.toIntOrNull()?.let { b ->
              onUpdateFallbackRgb(comp.config.hexEncoderR, comp.config.hexEncoderG, b)
            }
          },
          label = { Text("B (0-255)") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = NodeRgbCyan,
            unfocusedBorderColor = BorderSubtle,
            focusedContainerColor = AmoledBlack,
            unfocusedContainerColor = AmoledBlack,
          ),
          modifier = Modifier.weight(1f).testTag("hex_encoder_b_input"),
        )
      }
    }
  }
}

@Composable
private fun LampConfigSection(
  comp: CircuitComponent,
  isColorWired: Boolean,
  onUpdateDefaultHex: (String) -> Unit,
) {
  val isOn = (comp.runtime.inputs["in"] as? SignalValue.BoolVal)?.value == true
  val resolvedHex =
    when (val colorIn = comp.runtime.inputs["color"]) {
      is SignalValue.HexColorVal -> normalizeHexColor(colorIn.hex)
      is SignalValue.RgbVal -> {
        val c = colorIn.clamped()
        rgbToHex(c.r, c.g, c.b)
      }
      else -> normalizeHexColor(comp.config.lampDefaultHex)
    }
  val lampColor = resolveHexSignalColor(comp.runtime.inputs["color"]) ?: hexToComposeColor(resolvedHex, NodeHexOrange)
  var hexText by remember(comp.id, comp.config.lampDefaultHex) { mutableStateOf(normalizeHexColor(comp.config.lampDefaultHex)) }
  val presets = listOf("#FF9100", "#00E676", "#38BDF8", "#FF4D6D", "#A855F7", "#FFFFFF")

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(SurfaceCard)
          .border(1.dp, if (isOn) lampColor else BorderSubtle, RoundedCornerShape(12.dp))
          .padding(horizontal = 12.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier
              .size(24.dp)
              .clip(CircleShape)
              .background(if (isOn) lampColor else Color(0xFF1A202C))
              .border(1.5.dp, lampColor, CircleShape),
        )
        Text(
          text = if (isOn) "LAMP ON ($resolvedHex)" else "LAMP OFF ($resolvedHex)",
          style = MaterialTheme.typography.titleSmall,
          fontFamily = JetBrainsMonoFontFamily,
          color = if (isOn) lampColor else TextSecondary,
        )
      }
      Text(
        text = if (isColorWired) "WIRED" else "Fallback",
        style = MaterialTheme.typography.labelSmall,
        color = if (isColorWired) NodeBoolOrange else TextMuted,
      )
    }

    if (!isColorWired) {
      OutlinedTextField(
        value = hexText,
        onValueChange = { raw ->
          hexText = raw.take(7)
          if (isValidHexColor(raw)) {
            onUpdateDefaultHex(normalizeHexColor(raw))
          }
        },
        label = { Text("Default Lamp Hex (#RRGGBB)") },
        singleLine = true,
        textStyle =
          MaterialTheme.typography.bodyMedium.copy(
            fontFamily = JetBrainsMonoFontFamily,
            color = lampColor,
          ),
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = lampColor,
          unfocusedBorderColor = BorderSubtle,
          focusedContainerColor = AmoledBlack,
          unfocusedContainerColor = AmoledBlack,
        ),
        modifier = Modifier.fillMaxWidth().testTag("lamp_default_hex_input"),
      )

      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        presets.forEach { preset ->
          val c = hexToComposeColor(preset, NodeHexOrange)
          val selected = normalizeHexColor(comp.config.lampDefaultHex) == preset
          Box(
            modifier =
              Modifier
                .minimumInteractiveComponentSize()
                .size(34.dp)
                .clip(CircleShape)
                .background(c)
                .border(
                  width = if (selected) 2.5.dp else 1.dp,
                  color = if (selected) AccentCyan else BorderActive,
                  shape = CircleShape,
                )
                .clickable {
                  hexText = preset
                  onUpdateDefaultHex(preset)
                }
                .testTag("lamp_preset_${preset.removePrefix("#").lowercase()}"),
          )
        }
      }
    }
  }
}

@Composable
private fun UniversalModeValueEditor(
  idKey: String,
  mode: ConstantMode,
  numberVal: Double,
  stringVal: String,
  boolVal: Boolean,
  vecXVal: Double,
  vecYVal: Double,
  hexVal: String,
  rgbVal: Triple<Int, Int, Int> = Triple(56, 189, 248),
  undefinedHint: String,
  tagPrefix: String,
  onModeSelected: (ConstantMode) -> Unit,
  onNumberChanged: (Double) -> Unit,
  onStringChanged: (String) -> Unit,
  onBoolChanged: (Boolean) -> Unit,
  onVecChanged: (Double, Double) -> Unit,
  onHexChanged: (String) -> Unit,
  onRgbChanged: (Int, Int, Int) -> Unit = { _, _, _ -> },
) {
  var hexText by remember(idKey, hexVal) {
    mutableStateOf(normalizeHexColor(hexVal))
  }
  var rText by remember(idKey, rgbVal.first) { mutableStateOf(rgbVal.first.toString()) }
  var gText by remember(idKey, rgbVal.second) { mutableStateOf(rgbVal.second.toString()) }
  var bText by remember(idKey, rgbVal.third) { mutableStateOf(rgbVal.third.toString()) }

  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      val modes =
        listOf(
          Triple(ConstantMode.UNDEFINED, "Undef", TextSecondary),
          Triple(ConstantMode.NUMBER, "Number", NodeNumberGreen),
          Triple(ConstantMode.STRING, "String", NodeStringAmber),
          Triple(ConstantMode.BOOL, "Bool", NodeBoolOrange),
          Triple(ConstantMode.VECTOR2, "Vector2", NodeVectorPurple),
          Triple(ConstantMode.RGB, "RGB", NodeRgbCyan),
          Triple(ConstantMode.HEX_COLOR, "Hex", NodeHexOrange),
        )
      modes.forEach { (m, label, accent) ->
        val selected = mode == m
        val borderMod =
          if (selected && m == ConstantMode.RGB) {
            Modifier.border(1.3.dp, Brush.linearGradient(RainbowColors), RoundedCornerShape(10.dp))
          } else {
            Modifier.border(
              width = 1.dp,
              color = if (selected) accent else BorderSubtle,
              shape = RoundedCornerShape(10.dp),
            )
          }
        Box(
          modifier =
            Modifier
              .heightIn(min = 48.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(if (selected) accent.copy(alpha = 0.18f) else SurfaceCard)
              .then(borderMod)
              .clickable { onModeSelected(m) }
              .padding(horizontal = 10.dp, vertical = 8.dp)
              .testTag("${tagPrefix}_mode_${m.name.lowercase()}"),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) accent else TextSecondary,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
          )
        }
      }
    }

    when (mode) {
      ConstantMode.UNDEFINED -> {
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .background(SurfaceCard)
              .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
          Text(
            text = undefinedHint,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
          )
        }
      }

      ConstantMode.NUMBER -> {
        ConnectedValueChanger(
          label = "Value",
          value = numberVal,
          onValueChanged = { onNumberChanged(roundMax3Decimals(it)) },
          testTagPrefix = "${tagPrefix}_number",
          accentColor = NodeNumberGreen,
          stateKey = idKey,
        )
      }

      ConstantMode.STRING -> {
        OutlinedTextField(
          value = stringVal,
          onValueChange = { onStringChanged(it.take(64)) },
          label = { Text("String Text") },
          placeholder = { Text("e.g. Hello") },
          singleLine = true,
          textStyle =
            MaterialTheme.typography.bodyLarge.copy(
              fontFamily = JetBrainsMonoFontFamily,
              color = NodeStringAmber,
            ),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedBorderColor = NodeStringAmber,
              unfocusedBorderColor = BorderSubtle,
              focusedContainerColor = AmoledBlack,
              unfocusedContainerColor = AmoledBlack,
              focusedLabelColor = NodeStringAmber,
              unfocusedLabelColor = TextSecondary,
            ),
          modifier = Modifier.fillMaxWidth().testTag("${tagPrefix}_string_input"),
        )
      }

      ConstantMode.BOOL -> {
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(SurfaceCard)
              .padding(horizontal = 12.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = if (boolVal) "TRUE" else "FALSE",
            style = MaterialTheme.typography.titleSmall,
            fontFamily = JetBrainsMonoFontFamily,
            color = if (boolVal) NodeBoolOrange else TextSecondary,
          )
          Checkbox(
            checked = boolVal,
            onCheckedChange = onBoolChanged,
            colors =
              CheckboxDefaults.colors(
                checkedColor = NodeBoolOrange,
                uncheckedColor = TextSecondary,
                checkmarkColor = AmoledBlack,
              ),
            modifier = Modifier.testTag("${tagPrefix}_bool_checkbox"),
          )
        }
      }

      ConstantMode.VECTOR2 -> {
        ConnectedDualValueChanger(
          labelX = "X",
          valueX = vecXVal,
          onValueXChanged = { onVecChanged(roundMax3Decimals(it), vecYVal) },
          testTagPrefixX = "${tagPrefix}_vec_x",
          labelY = "Y",
          valueY = vecYVal,
          onValueYChanged = { onVecChanged(vecXVal, roundMax3Decimals(it)) },
          testTagPrefixY = "${tagPrefix}_vec_y",
          accentColor = NodeVectorPurple,
          stateKey = idKey,
        )
      }

      ConstantMode.RGB -> {
        val rc = rgbVal.first.coerceIn(0, 255)
        val gc = rgbVal.second.coerceIn(0, 255)
        val bc = rgbVal.third.coerceIn(0, 255)
        val rgbSwatch = Color(rc / 255f, gc / 255f, bc / 255f, 1f)
        val eqHex = rgbToHex(rc, gc, bc)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(SurfaceCard)
                .border(1.dp, Brush.linearGradient(RainbowColors), RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier =
                Modifier
                  .size(28.dp)
                  .clip(CircleShape)
                  .background(rgbSwatch)
                  .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape),
            )
            Text(
              text = "RGB($rc, $gc, $bc) • $eqHex",
              style = MaterialTheme.typography.labelMedium,
              fontFamily = JetBrainsMonoFontFamily,
              color = NodeRgbCyan,
              fontWeight = FontWeight.Bold,
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedTextField(
              value = rText,
              onValueChange = { raw ->
                rText = raw
                raw.toIntOrNull()?.let { r -> onRgbChanged(r.coerceIn(0, 255), gc, bc) }
              },
              label = { Text("R") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = ErrorRed,
                  unfocusedBorderColor = BorderSubtle,
                  focusedContainerColor = AmoledBlack,
                  unfocusedContainerColor = AmoledBlack,
                ),
              modifier = Modifier.weight(1f).testTag("${tagPrefix}_rgb_r_input"),
            )
            OutlinedTextField(
              value = gText,
              onValueChange = { raw ->
                gText = raw
                raw.toIntOrNull()?.let { g -> onRgbChanged(rc, g.coerceIn(0, 255), bc) }
              },
              label = { Text("G") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = NodeNumberGreen,
                  unfocusedBorderColor = BorderSubtle,
                  focusedContainerColor = AmoledBlack,
                  unfocusedContainerColor = AmoledBlack,
                ),
              modifier = Modifier.weight(1f).testTag("${tagPrefix}_rgb_g_input"),
            )
            OutlinedTextField(
              value = bText,
              onValueChange = { raw ->
                bText = raw
                raw.toIntOrNull()?.let { b -> onRgbChanged(rc, gc, b.coerceIn(0, 255)) }
              },
              label = { Text("B") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = NodeRgbCyan,
                  unfocusedBorderColor = BorderSubtle,
                  focusedContainerColor = AmoledBlack,
                  unfocusedContainerColor = AmoledBlack,
                ),
              modifier = Modifier.weight(1f).testTag("${tagPrefix}_rgb_b_input"),
            )
          }
        }
      }

      ConstantMode.HEX_COLOR -> {
        val hexPreview = hexToComposeColor(hexVal, NodeHexOrange)
        val hexPresets = listOf("#FF9100", "#00E676", "#38BDF8", "#FF4D6D", "#A855F7", "#FFFFFF")
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier =
                Modifier
                  .size(36.dp)
                  .clip(CircleShape)
                  .background(hexPreview)
                  .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape),
            )
            OutlinedTextField(
              value = hexText,
              onValueChange = { raw ->
                hexText = raw.take(7)
                if (isValidHexColor(raw)) {
                  onHexChanged(normalizeHexColor(raw))
                }
              },
              label = { Text("Hex Color (#RRGGBB)") },
              singleLine = true,
              textStyle =
                MaterialTheme.typography.bodyMedium.copy(
                  fontFamily = JetBrainsMonoFontFamily,
                  color = hexPreview,
                ),
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = hexPreview,
                  unfocusedBorderColor = BorderSubtle,
                  focusedContainerColor = AmoledBlack,
                  unfocusedContainerColor = AmoledBlack,
                ),
              modifier = Modifier.weight(1f).testTag("${tagPrefix}_hex_input"),
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            hexPresets.forEach { preset ->
              val pc = hexToComposeColor(preset, NodeHexOrange)
              val sel = normalizeHexColor(hexVal) == preset
              Box(
                modifier =
                  Modifier
                    .minimumInteractiveComponentSize()
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(pc)
                    .border(
                      width = if (sel) 2.5.dp else 1.dp,
                      color = if (sel) AccentCyan else BorderActive,
                      shape = CircleShape,
                    )
                    .clickable {
                      hexText = preset
                      onHexChanged(preset)
                    },
              )
            }
          }
        }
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
    Checkbox(
      checked = comp.config.buttonToggleable,
      onCheckedChange = onToggleableChanged,
      colors =
        CheckboxDefaults.colors(
          checkedColor = NodeBoolOrange,
          uncheckedColor = TextSecondary,
          checkmarkColor = AmoledBlack,
        ),
      modifier = Modifier.testTag("button_toggleable_checkbox"),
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
    if (isWired) {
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
        Text("Input", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        Text("WIRED", style = MaterialTheme.typography.labelSmall, color = NodeBoolOrange)
      }
    } else {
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
    }
  }
}

@Composable
private fun Screen8x8ConfigSection(
  comp: CircuitComponent,
  onUpdateConfig: (Long?, Boolean?, Int?, Boolean?) -> Unit,
  onClearPixels: () -> Unit,
) {
  val colors =
    listOf(
      "White" to 0xFFFFFFFFL,
      "Green" to 0xFF00E676L,
      "Orange" to 0xFFFF9100L,
      "Cyan" to 0xFF38BDF8L,
    )
  val resolutions = listOf(8, 16, 32, 64)
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Resolution",
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        resolutions.forEach { res ->
          val active = comp.config.screen8x8Resolution == res
          Box(
            modifier =
              Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (active) AccentCyan.copy(alpha = 0.2f) else SurfaceCard)
                .border(1.dp, if (active) AccentCyan else BorderSubtle, RoundedCornerShape(8.dp))
                .clickable { onUpdateConfig(null, null, res, null) }
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .testTag("pixel_res_${res}x"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "${res}x",
              style = MaterialTheme.typography.labelMedium,
              fontFamily = JetBrainsMonoFontFamily,
              color = if (active) AccentCyan else TextSecondary,
              fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            )
          }
        }
      }
    }

    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(SurfaceCard)
          .padding(horizontal = 12.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Vector2 Input",
          style = MaterialTheme.typography.bodyMedium,
          color = if (comp.config.screen8x8UseVector2Input) NodeVectorPurple else TextSecondary,
        )
        Text(
          text =
            if (comp.config.screen8x8UseVector2Input) {
              "True: combines X & Y into one Vector2 node"
            } else {
              "False: separate X and Y Number nodes"
            },
          style = MaterialTheme.typography.labelSmall,
          color = TextMuted,
        )
      }
      Checkbox(
        checked = comp.config.screen8x8UseVector2Input,
        onCheckedChange = { onUpdateConfig(null, null, null, it) },
        colors =
          CheckboxDefaults.colors(
            checkedColor = NodeVectorPurple,
            uncheckedColor = TextSecondary,
            checkmarkColor = AmoledBlack,
          ),
        modifier = Modifier.testTag("pixel_vector2_input_checkbox"),
      )
    }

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
                .minimumInteractiveComponentSize()
                .size(32.dp)
                .clip(CircleShape)
                .background(Color(argb))
                .border(
                  width = if (selected) 2.5.dp else 1.dp,
                  color = if (selected) AccentCyan else BorderActive,
                  shape = CircleShape,
                )
                .clickable { onUpdateConfig(argb, null, null, null) }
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
        Checkbox(
          checked = comp.config.screen8x8KeepTrail,
          onCheckedChange = { onUpdateConfig(null, it, null, null) },
          colors =
            CheckboxDefaults.colors(
              checkedColor = AccentCyan,
              uncheckedColor = TextSecondary,
              checkmarkColor = AmoledBlack,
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
          modifier = Modifier.heightIn(min = 48.dp),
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
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
      listOf(0, 1, 2, 3).forEach { dec ->
        val active = comp.config.roundDecimals == dec
        Box(
          modifier =
            Modifier
              .minimumInteractiveComponentSize()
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

@Composable
private fun DualButtonConfigSection(
  comp: CircuitComponent,
  onToggleableChangedA: (Boolean) -> Unit,
  onToggleableChangedB: (Boolean) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(SurfaceCard)
          .padding(horizontal = 12.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text("Button A Toggleable", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
      Checkbox(
        checked = comp.config.dualButtonAToggleable,
        onCheckedChange = onToggleableChangedA,
        colors =
          CheckboxDefaults.colors(
            checkedColor = NodeBoolOrange,
            uncheckedColor = TextSecondary,
            checkmarkColor = AmoledBlack,
          ),
        modifier = Modifier.testTag("dual_button_a_toggleable_checkbox"),
      )
    }
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(SurfaceCard)
          .padding(horizontal = 12.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text("Button B Toggleable", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
      Checkbox(
        checked = comp.config.dualButtonBToggleable,
        onCheckedChange = onToggleableChangedB,
        colors =
          CheckboxDefaults.colors(
            checkedColor = NodeBoolOrange,
            uncheckedColor = TextSecondary,
            checkmarkColor = AmoledBlack,
          ),
        modifier = Modifier.testTag("dual_button_b_toggleable_checkbox"),
      )
    }
  }
}

@Composable
private fun SingleNumeralConstSection(
  comp: CircuitComponent,
  isWiredIn: Boolean,
  onUpdateConstIn: (Double) -> Unit,
) {
  ConstantNumberRow(
    label = "Input Value",
    value = comp.config.constIn,
    isWired = isWiredIn,
    onValueChanged = onUpdateConstIn,
    testTagPrefix = "const_in",
  )
}

@Composable
private fun DualNumeralConstSection(
  comp: CircuitComponent,
  isWiredA: Boolean,
  isWiredB: Boolean,
  onUpdateConstA: (Double) -> Unit,
  onUpdateConstB: (Double) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    ConstantNumberRow(
      label = "A Value",
      value = comp.config.constA,
      isWired = isWiredA,
      onValueChanged = onUpdateConstA,
      testTagPrefix = "const_a",
    )
    ConstantNumberRow(
      label = "B Value",
      value = comp.config.constB,
      isWired = isWiredB,
      onValueChanged = onUpdateConstB,
      testTagPrefix = "const_b",
    )
  }
}

@Composable
private fun ConstantNumberRow(
  label: String,
  value: Double,
  isWired: Boolean,
  onValueChanged: (Double) -> Unit,
  testTagPrefix: String,
) {
  if (isWired) {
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
      Text(text = label, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
      Text(text = "WIRED", style = MaterialTheme.typography.labelSmall, color = NodeBoolOrange)
    }
  } else {
    ConnectedValueChanger(
      label = label,
      subtitle = "Constant when unwired",
      value = value,
      onValueChanged = { onValueChanged(roundMax3Decimals(it)) },
      testTagPrefix = testTagPrefix,
      accentColor = NodeNumberGreen,
      stateKey = testTagPrefix,
    )
  }
}

@Composable
private fun ConstantStringRow(
  label: String,
  value: String,
  isWired: Boolean,
  onValueChanged: (String) -> Unit,
  testTagPrefix: String,
) {
  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .background(SurfaceCard)
        .padding(horizontal = 12.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(text = label, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
      Text(
        text = if (isWired) "WIRED" else "Constant when unwired",
        style = MaterialTheme.typography.labelSmall,
        color = if (isWired) NodeBoolOrange else TextMuted,
      )
    }

    if (!isWired) {
      OutlinedTextField(
        value = value,
        onValueChange = { onValueChanged(it.take(64)) },
        placeholder = { Text("Enter text...") },
        singleLine = true,
        textStyle =
          MaterialTheme.typography.bodyMedium.copy(
            fontFamily = JetBrainsMonoFontFamily,
            color = NodeStringAmber,
          ),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = NodeStringAmber,
            unfocusedBorderColor = BorderSubtle,
            focusedContainerColor = AmoledBlack,
            unfocusedContainerColor = AmoledBlack,
          ),
        modifier = Modifier.fillMaxWidth().testTag("${testTagPrefix}_input"),
      )
    }
  }
}

@Composable
private fun TouchscreenConfigSection(
  comp: CircuitComponent,
  onUpdateCoords: (Double, Double) -> Unit,
) {
  val curX = comp.runtime.touchX
  val curY = comp.runtime.touchY

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(10.dp))
          .background(SurfaceCard)
          .padding(horizontal = 12.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text =
            if (comp.type == ComponentType.TOUCHSCREEN_COMPONENT) {
              "Component Pad Sensor"
            } else {
              "Canvas Screen Sensor"
            },
          style = MaterialTheme.typography.titleSmall,
          color = TextPrimary,
        )
        Text(
          text =
            if (comp.type == ComponentType.TOUCHSCREEN_COMPONENT) {
              "Captures taps inside this component only (3 decimals)"
            } else {
              "Captures world tap coordinates anywhere (3 decimals)"
            },
          style = MaterialTheme.typography.labelSmall,
          color = TextMuted,
        )
      }
      Button(
        onClick = { onUpdateCoords(0.0, 0.0) },
        colors =
          ButtonDefaults.buttonColors(
            containerColor = SurfaceElevated,
            contentColor = NodeVectorPurple,
          ),
        modifier = Modifier.heightIn(min = 48.dp).testTag("touchscreen_reset_button"),
      ) {
        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text("Reset (0, 0)", fontSize = 12.sp)
      }
    }

    ConnectedDualValueChanger(
      labelX = "Tap X",
      valueX = curX,
      onValueXChanged = { onUpdateCoords(roundMax3Decimals(it), curY) },
      testTagPrefixX = "touchscreen_x",
      labelY = "Tap Y",
      valueY = curY,
      onValueYChanged = { onUpdateCoords(curX, roundMax3Decimals(it)) },
      testTagPrefixY = "touchscreen_y",
      accentColor = NodeVectorPurple,
      stateKey = comp.id,
    )

    CurrentOutputCard(
      outText = (comp.runtime.outputs["out"] ?: SignalValue.Vector2Val(curX, curY)).formatShort(),
      valueColor = NodeVectorPurple,
    )
  }
}

@Composable
private fun UiPlacerConfigSection(
  comp: CircuitComponent,
  onUpdateConfig: (Boolean?, Double?, String?) -> Unit,
  onStartPlacement: () -> Unit,
) {
  val isActive = comp.runtime.uiButtonActive
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(SurfaceCard)
          .clickable { onUpdateConfig(!comp.config.uiPlacerHoldable, null, null) }
          .padding(horizontal = 12.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Holdable",
          style = MaterialTheme.typography.titleSmall,
          color = TextPrimary,
        )
        Text(
          text = if (comp.config.uiPlacerHoldable) "Hold active while pressed" else "Tap toggles Rel latch",
          style = MaterialTheme.typography.labelSmall,
          color = TextMuted,
        )
      }
      Checkbox(
        checked = comp.config.uiPlacerHoldable,
        onCheckedChange = { onUpdateConfig(it, null, null) },
        colors =
          CheckboxDefaults.colors(
            checkedColor = NodeBoolOrange,
            uncheckedColor = TextSecondary,
            checkmarkColor = AmoledBlack,
          ),
        modifier = Modifier.testTag("ui_placer_holdable_checkbox"),
      )
    }

    OutlinedTextField(
      value = comp.config.uiPlacerLabel,
      onValueChange = { onUpdateConfig(null, null, it.take(8)) },
      label = { Text("HUD Label") },
      singleLine = true,
      textStyle =
        MaterialTheme.typography.bodyMedium.copy(
          fontFamily = JetBrainsMonoFontFamily,
          color = AccentCyan,
        ),
      colors =
        OutlinedTextFieldDefaults.colors(
          focusedBorderColor = AccentCyan,
          unfocusedBorderColor = BorderSubtle,
          focusedContainerColor = AmoledBlack,
          unfocusedContainerColor = AmoledBlack,
        ),
      modifier = Modifier.fillMaxWidth().testTag("ui_placer_label_input"),
    )

    ConnectedValueChanger(
      label = "Size",
      subtitle = "HUD button size (dp)",
      value = comp.config.uiPlacerSize,
      onValueChanged = { onUpdateConfig(null, it.coerceIn(36.0, 200.0), null) },
      testTagPrefix = "ui_placer_size",
      accentColor = AccentCyan,
      stateKey = comp.id,
      initialStep = 10.0,
    )

    Button(
      onClick = onStartPlacement,
      colors =
        ButtonDefaults.buttonColors(
          containerColor = AccentCyan,
          contentColor = AmoledBlack,
        ),
      modifier =
        Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("ui_placer_placement_button"),
    ) {
      Icon(Icons.Rounded.GridOn, contentDescription = "Placement on Grounds", modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(8.dp))
      Text(
        text = "Placement",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
      )
    }

    CurrentOutputCard(
      outText = "Rel: ${if (isActive) "TRUE" else "FALSE"}",
      valueColor = if (isActive) NodeBoolOrange else TextSecondary,
    )
  }
}

@Composable
private fun ScreenUiConfigSection(
  comp: CircuitComponent,
  onUpdateConfig: (String?, String?) -> Unit,
  onStartPlacement: () -> Unit,
) {
  var hexText by remember(comp.id, comp.config.screenUiDefaultHex) {
    mutableStateOf(comp.config.screenUiDefaultHex)
  }
  val liveColor =
    resolveHexSignalColor(comp.runtime.inputs["color"])
      ?: hexToComposeColor(comp.config.screenUiDefaultHex, AccentCyan)
  val liveVal = comp.runtime.inputs["value"]?.formatShort() ?: "--"

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    OutlinedTextField(
      value = comp.config.uiPlacerLabel,
      onValueChange = { onUpdateConfig(it.take(10), null) },
      label = { Text("HUD Label") },
      singleLine = true,
      textStyle =
        MaterialTheme.typography.bodyMedium.copy(
          fontFamily = JetBrainsMonoFontFamily,
          color = liveColor,
        ),
      colors =
        OutlinedTextFieldDefaults.colors(
          focusedBorderColor = liveColor,
          unfocusedBorderColor = BorderSubtle,
          focusedContainerColor = AmoledBlack,
          unfocusedContainerColor = AmoledBlack,
        ),
      modifier = Modifier.fillMaxWidth().testTag("screen_ui_label_input"),
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(liveColor)
            .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape),
      )
      OutlinedTextField(
        value = hexText,
        onValueChange = { raw ->
          hexText = raw.take(7)
          if (isValidHexColor(raw)) {
            onUpdateConfig(null, normalizeHexColor(raw))
          }
        },
        label = { Text("Default Hex Color") },
        singleLine = true,
        textStyle =
          MaterialTheme.typography.bodyMedium.copy(
            fontFamily = JetBrainsMonoFontFamily,
            color = liveColor,
          ),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = liveColor,
            unfocusedBorderColor = BorderSubtle,
            focusedContainerColor = AmoledBlack,
            unfocusedContainerColor = AmoledBlack,
          ),
        modifier = Modifier.weight(1f).testTag("screen_ui_hex_input"),
      )
    }

    Button(
      onClick = onStartPlacement,
      colors =
        ButtonDefaults.buttonColors(
          containerColor = AccentCyan,
          contentColor = AmoledBlack,
        ),
      modifier =
        Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("screen_ui_placement_button"),
    ) {
      Icon(Icons.Rounded.GridOn, contentDescription = "Placement on Grounds", modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(8.dp))
      Text(
        text = "Placement",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
      )
    }

    CurrentOutputCard(
      outText = "${comp.config.uiPlacerLabel.ifBlank { "UI" }}: $liveVal",
      valueColor = liveColor,
    )
  }
}



