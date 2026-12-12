package com.example.circuit.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.circuit.engine.BugTestEntry
import com.example.circuit.engine.BugTestProgress
import com.example.circuit.engine.BugTestReport
import com.example.circuit.engine.BugTestTickTrace
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.ActionConfirmGreen
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.BorderActive
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NodeBoolOrange
import com.example.ui.theme.NodeNumberGreen
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfacePanel
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private enum class LogFilter {
  ALL,
  PASSED,
  FAILED,
}

@Composable
fun BugTesterOverlay(
  isRunning: Boolean,
  progress: BugTestProgress?,
  report: BugTestReport?,
  onRunPlaytest: () -> Unit,
  onCancelPlaytest: () -> Unit,
  onCopyLog: (String) -> Unit,
  onExportLog: (String) -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler {
    if (isRunning) onCancelPlaytest() else onClose()
  }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(AmoledBlack.copy(alpha = 0.94f))
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(14.dp)
        .testTag("bug_tester_overlay"),
    contentAlignment = Alignment.Center,
  ) {
    if (isRunning) {
      BugTesterLoadingScreen(
        progress = progress,
        onCancel = onCancelPlaytest,
      )
    } else if (report != null) {
      BugTesterReportScreen(
        report = report,
        onReRun = onRunPlaytest,
        onCopyLog = { onCopyLog(report.toDetailedTextLog()) },
        onExportLog = { onExportLog(report.toDetailedTextLog()) },
        onClose = onClose,
      )
    } else {
      // Fallback ready state if opened without auto-start
      Column(
        modifier =
          Modifier
            .widthIn(max = 460.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(SurfacePanel)
            .border(1.dp, BorderActive, RoundedCornerShape(20.dp))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.BugReport,
          contentDescription = null,
          tint = AccentCyan,
          modifier = Modifier.size(40.dp),
        )
        Text(
          text = "Circuitry Bug Tester Bot",
          style = MaterialTheme.typography.titleMedium,
          color = TextPrimary,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "Runs automated background playtests on all 39 components, wiring rules, 8x–64x screens, sticky memory, save codec, and your live board.",
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Button(
            onClick = onClose,
            colors = ButtonDefaults.buttonColors(containerColor = SurfaceElevated, contentColor = TextPrimary),
          ) {
            Text("Close")
          }
          Button(
            onClick = onRunPlaytest,
            colors = ButtonDefaults.buttonColors(containerColor = AccentCyan, contentColor = AmoledBlack),
          ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Start Playtest", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@Composable
private fun BugTesterLoadingScreen(
  progress: BugTestProgress?,
  onCancel: () -> Unit,
) {
  val transition = rememberInfiniteTransition(label = "bot_pulse")
  val pulseAlpha by
    transition.animateFloat(
      initialValue = 0.45f,
      targetValue = 1.0f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 700, easing = LinearEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "pulse_alpha",
    )

  val targetFraction = progress?.fraction ?: 0f
  val animatedFraction by
    animateFloatAsState(
      targetValue = targetFraction,
      animationSpec = tween(durationMillis = 150),
      label = "progress_anim",
    )
  val pct = (animatedFraction * 100f).toInt().coerceIn(0, 100)

  Column(
    modifier =
      Modifier
        .widthIn(max = 480.dp)
        .fillMaxWidth()
        .clip(RoundedCornerShape(22.dp))
        .background(SurfacePanel)
        .border(1.dp, AccentCyan.copy(alpha = 0.6f), RoundedCornerShape(22.dp))
        .padding(22.dp)
        .testTag("bug_tester_loading_screen"),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Box(
      modifier =
        Modifier
          .size(64.dp)
          .clip(CircleShape)
          .background(AccentCyan.copy(alpha = 0.14f))
          .border(1.5.dp, AccentCyan.copy(alpha = pulseAlpha), CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Rounded.BugReport,
        contentDescription = "Bug Tester Bot",
        tint = AccentCyan,
        modifier = Modifier.size(34.dp).alpha(pulseAlpha),
      )
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(
        text = "Playtesting Everything...",
        style = MaterialTheme.typography.titleMedium,
        color = TextPrimary,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = progress?.currentPhase ?: "Initializing simulation engine",
        style = MaterialTheme.typography.labelMedium,
        color = AccentCyan,
        fontFamily = JetBrainsMonoFontFamily,
      )
      Text(
        text = progress?.currentTarget ?: "Preparing test benches...",
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      LinearProgressIndicator(
        progress = { animatedFraction },
        color = AccentCyan,
        trackColor = SurfaceCard,
        strokeCap = StrokeCap.Round,
        modifier = Modifier.fillMaxWidth().height(10.dp),
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "${progress?.completedTests ?: 0} / ${progress?.totalTests ?: 0} suites",
          style = MaterialTheme.typography.labelSmall,
          fontFamily = JetBrainsMonoFontFamily,
          color = TextMuted,
        )
        Text(
          text = "$pct%",
          style = MaterialTheme.typography.labelMedium,
          fontFamily = JetBrainsMonoFontFamily,
          color = AccentCyan,
          fontWeight = FontWeight.Bold,
        )
      }
    }

    // Live simulation telemetry
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(SurfaceCard)
          .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
          .padding(horizontal = 12.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
      MetricPill(label = "TICKS", value = "${progress?.ticksSimulated ?: 0}", color = TextPrimary)
      MetricPill(label = "PASSED", value = "${progress?.passedSoFar ?: 0}", color = NodeNumberGreen)
      MetricPill(
        label = "FAILED",
        value = "${progress?.failedSoFar ?: 0}",
        color = if ((progress?.failedSoFar ?: 0) > 0) ErrorRed else TextMuted,
      )
    }

    Button(
      onClick = onCancel,
      colors =
        ButtonDefaults.buttonColors(
          containerColor = SurfaceElevated,
          contentColor = TextPrimary,
        ),
      modifier = Modifier.heightIn(min = 48.dp).testTag("bug_tester_cancel_button"),
    ) {
      Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(6.dp))
      Text("Stop Playtest")
    }
  }
}

@Composable
private fun BugTesterReportScreen(
  report: BugTestReport,
  onReRun: () -> Unit,
  onCopyLog: () -> Unit,
  onExportLog: () -> Unit,
  onClose: () -> Unit,
) {
  var filter by remember { mutableStateOf(LogFilter.ALL) }
  var expandedIds by remember(report) {
    mutableStateOf(report.entries.filter { !it.passed }.map { it.id }.toSet())
  }

  val filteredEntries =
    remember(report, filter) {
      when (filter) {
        LogFilter.ALL -> report.entries
        LogFilter.PASSED -> report.entries.filter { it.passed }
        LogFilter.FAILED -> report.entries.filter { !it.passed }
      }
    }
  val allExpanded = filteredEntries.isNotEmpty() && filteredEntries.all { expandedIds.contains(it.id) }

  Column(
    modifier =
      Modifier
        .widthIn(max = 600.dp)
        .fillMaxSize()
        .clip(RoundedCornerShape(20.dp))
        .background(SurfacePanel)
        .border(1.dp, BorderActive, RoundedCornerShape(20.dp))
        .padding(14.dp)
        .testTag("bug_tester_report_screen"),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // Header
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.weight(1f),
      ) {
        Icon(
          imageVector = Icons.Rounded.BugReport,
          contentDescription = null,
          tint = if (report.allPassed) ActionConfirmGreen else ErrorRed,
          modifier = Modifier.size(24.dp),
        )
        Column {
          Text(
            text = "Playtest Log Report",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "${report.entries.size} suites • ${report.totalTicksSimulated} ticks • ${report.durationMs}ms",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = JetBrainsMonoFontFamily,
            color = TextMuted,
          )
        }
      }

      IconButton(
        onClick = onClose,
        modifier =
          Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(SurfaceCard)
            .testTag("bug_tester_close_button"),
      ) {
        Icon(Icons.Rounded.Close, contentDescription = "Close Bug Tester", tint = TextPrimary)
      }
    }

    // Status Banner
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(if (report.allPassed) ActionConfirmGreen.copy(alpha = 0.14f) else ErrorRed.copy(alpha = 0.16f))
          .border(
            1.dp,
            if (report.allPassed) ActionConfirmGreen.copy(alpha = 0.65f) else ErrorRed.copy(alpha = 0.7f),
            RoundedCornerShape(12.dp),
          )
          .padding(horizontal = 12.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = if (report.allPassed) Icons.Rounded.CheckCircle else Icons.Rounded.Error,
          contentDescription = null,
          tint = if (report.allPassed) ActionConfirmGreen else ErrorRed,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text =
            if (report.allPassed) {
              "ALL ${report.passedCount} SUITES PASSED"
            } else {
              "${report.failedCount} FAILED • ${report.passedCount} PASSED"
            },
          style = MaterialTheme.typography.labelLarge,
          fontFamily = JetBrainsMonoFontFamily,
          fontWeight = FontWeight.Bold,
          color = if (report.allPassed) ActionConfirmGreen else ErrorRed,
        )
      }
      Text(
        text = "39/39 PARTS",
        style = MaterialTheme.typography.labelSmall,
        fontFamily = JetBrainsMonoFontFamily,
        color = TextSecondary,
      )
    }

    // Filter + Expand All Row
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      FilterPill(
        label = "All (${report.entries.size})",
        selected = filter == LogFilter.ALL,
        accent = AccentCyan,
        onClick = { filter = LogFilter.ALL },
      )
      FilterPill(
        label = "Passed (${report.passedCount})",
        selected = filter == LogFilter.PASSED,
        accent = NodeNumberGreen,
        onClick = { filter = LogFilter.PASSED },
      )
      FilterPill(
        label = "Failed (${report.failedCount})",
        selected = filter == LogFilter.FAILED,
        accent = ErrorRed,
        onClick = { filter = LogFilter.FAILED },
      )

      Spacer(Modifier.width(4.dp))

      Row(
        modifier =
          Modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(SurfaceCard)
            .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
            .clickable {
              expandedIds =
                if (allExpanded) {
                  emptySet()
                } else {
                  filteredEntries.map { it.id }.toSet()
                }
            }
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("bug_tester_expand_all"),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = if (allExpanded) Icons.Rounded.UnfoldLess else Icons.Rounded.UnfoldMore,
          contentDescription = null,
          tint = TextSecondary,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = if (allExpanded) "Collapse" else "Expand All",
          style = MaterialTheme.typography.labelMedium,
          color = TextSecondary,
        )
      }
    }

    // Detailed Scrollable Log List
    LazyColumn(
      modifier = Modifier.weight(1f).fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(filteredEntries, key = { it.id }) { entry ->
        val isExpanded = expandedIds.contains(entry.id)
        BugTestEntryCard(
          entry = entry,
          expanded = isExpanded,
          onToggleExpand = {
            expandedIds =
              if (isExpanded) expandedIds - entry.id else expandedIds + entry.id
          },
        )
      }
    }

    // Bottom Actions: Re-Run / Copy Log / Export .txt
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      BotActionButton(
        label = "Re-Run",
        icon = Icons.Rounded.PlayArrow,
        accent = AccentCyan,
        testTag = "bug_tester_rerun_button",
        onClick = onReRun,
        modifier = Modifier.weight(1f),
      )
      BotActionButton(
        label = "Copy Log",
        icon = Icons.Rounded.ContentCopy,
        accent = NodeBoolOrange,
        testTag = "bug_tester_copy_button",
        onClick = onCopyLog,
        modifier = Modifier.weight(1f),
      )
      BotActionButton(
        label = "Export .txt",
        icon = Icons.Rounded.Download,
        accent = ActionConfirmGreen,
        testTag = "bug_tester_export_button",
        onClick = onExportLog,
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
private fun BugTestEntryCard(
  entry: BugTestEntry,
  expanded: Boolean,
  onToggleExpand: () -> Unit,
) {
  val statusColor = if (entry.passed) NodeNumberGreen else ErrorRed
  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .background(SurfaceCard)
        .border(
          width = 1.dp,
          color = if (entry.passed) BorderSubtle else ErrorRed.copy(alpha = 0.7f),
          shape = RoundedCornerShape(12.dp),
        )
        .clickable(onClick = onToggleExpand)
        .padding(12.dp)
        .testTag("bug_entry_${entry.id}"),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier
              .clip(RoundedCornerShape(6.dp))
              .background(statusColor.copy(alpha = 0.16f))
              .padding(horizontal = 6.dp, vertical = 2.dp),
        ) {
          Text(
            text = if (entry.passed) "PASS" else "FAIL",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            color = statusColor,
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = entry.title,
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${entry.phase} • ${entry.traces.size} check(s) • ${entry.durationMs}ms",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Icon(
        imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
        contentDescription = if (expanded) "Collapse" else "Expand",
        tint = TextSecondary,
        modifier = Modifier.size(20.dp),
      )
    }

    Text(
      text = entry.summary,
      style = MaterialTheme.typography.labelMedium,
      color = TextSecondary,
    )

    AnimatedVisibility(visible = expanded) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        entry.traces.forEach { trace ->
          BugTraceDetailBox(trace)
        }
      }
    }
  }
}

@Composable
private fun BugTraceDetailBox(trace: BugTestTickTrace) {
  val accent = if (trace.passed) NodeNumberGreen else ErrorRed
  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(8.dp))
        .background(AmoledBlack)
        .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
        .padding(8.dp),
    verticalArrangement = Arrangement.spacedBy(3.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = trace.stepLabel,
        style = MaterialTheme.typography.labelMedium,
        color = TextPrimary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.weight(1f),
      )
      Text(
        text = if (trace.passed) "OK @ ${trace.tickMs}ms" else "FAIL @ ${trace.tickMs}ms",
        style = MaterialTheme.typography.labelSmall,
        fontFamily = JetBrainsMonoFontFamily,
        color = accent,
      )
    }
    TraceLine("IN ", trace.inputsSnapshot, TextSecondary)
    TraceLine("OUT", trace.outputsSnapshot, AccentCyan)
    if (trace.internalState.isNotBlank()) {
      TraceLine("ST ", trace.internalState, NodeBoolOrange)
    }
    TraceLine("EXP", trace.expected, TextMuted)
    TraceLine("ACT", trace.actual, accent)
  }
}

@Composable
private fun TraceLine(tag: String, value: String, color: Color) {
  Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    Text(
      text = tag,
      style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
      fontFamily = JetBrainsMonoFontFamily,
      color = TextMuted,
      fontWeight = FontWeight.Bold,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
      fontFamily = JetBrainsMonoFontFamily,
      color = color,
    )
  }
}

@Composable
private fun MetricPill(label: String, value: String, color: Color) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(
      text = value,
      style = MaterialTheme.typography.titleMedium,
      fontFamily = JetBrainsMonoFontFamily,
      fontWeight = FontWeight.Bold,
      color = color,
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
      color = TextMuted,
    )
  }
}

@Composable
private fun FilterPill(
  label: String,
  selected: Boolean,
  accent: Color,
  onClick: () -> Unit,
) {
  Box(
    modifier =
      Modifier
        .heightIn(min = 38.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(if (selected) accent.copy(alpha = 0.18f) else SurfaceCard)
        .border(1.dp, if (selected) accent else BorderSubtle, RoundedCornerShape(10.dp))
        .clickable(onClick = onClick)
        .padding(horizontal = 10.dp, vertical = 6.dp),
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

@Composable
private fun BotActionButton(
  label: String,
  icon: ImageVector,
  accent: Color,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier =
      modifier
        .heightIn(min = 48.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(accent.copy(alpha = 0.14f))
        .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
        .clickable(onClick = onClick)
        .padding(horizontal = 8.dp, vertical = 10.dp)
        .testTag(testTag),
    horizontalArrangement = Arrangement.Center,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = accent,
      modifier = Modifier.size(17.dp),
    )
    Spacer(Modifier.width(4.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = accent,
      fontWeight = FontWeight.SemiBold,
      maxLines = 1,
    )
  }
}
