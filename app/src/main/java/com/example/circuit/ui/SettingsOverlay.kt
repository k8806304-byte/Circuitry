package com.example.circuit.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ViewSidebar
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.circuit.engine.BugTestProgress
import com.example.circuit.model.CategoryUiStyle
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.ActionConfirmGreen
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.BorderActive
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NodeVectorPurple
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfacePanel
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsOverlay(
  categoryUiStyle: CategoryUiStyle,
  isBugTesterRunning: Boolean,
  bugTestProgress: BugTestProgress?,
  hasUnreadBugReport: Boolean,
  bugTestReportPassed: Boolean?,
  onSelectCategoryUiStyle: (CategoryUiStyle) -> Unit,
  onOpenBugTester: () -> Unit,
  onOpenUpdateLogs: () -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val bugAccent =
    when {
      isBugTesterRunning -> AccentCyan
      bugTestReportPassed == false -> ErrorRed
      bugTestReportPassed == true -> ActionConfirmGreen
      else -> AccentCyan
    }
  val bugStatusText =
    when {
      isBugTesterRunning && bugTestProgress != null -> {
        val pct = (bugTestProgress.fraction * 100f).toInt().coerceIn(0, 99)
        "Running BG scan ($pct%)"
      }
      hasUnreadBugReport && bugTestReportPassed == false -> "Issues found • Tap to inspect"
      hasUnreadBugReport && bugTestReportPassed == true -> "All suites passed • Tap to view"
      bugTestReportPassed == true -> "Last run passed"
      bugTestReportPassed == false -> "Last run found issues"
      else -> "Run full backend & wiring diagnostic"
    }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(AmoledBlack.copy(alpha = 0.78f))
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onClose,
        )
        .padding(horizontal = 24.dp, vertical = 16.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier
          .widthIn(max = 580.dp)
          .fillMaxWidth()
          .heightIn(max = 350.dp)
          .clip(RoundedCornerShape(20.dp))
          .background(SurfacePanel)
          .border(1.2.dp, BorderActive, RoundedCornerShape(20.dp))
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {},
          )
          .padding(16.dp)
          .testTag("settings_overlay"),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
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
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(AccentCyan.copy(alpha = 0.16f))
                .border(1.dp, AccentCyan.copy(alpha = 0.6f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Settings,
              contentDescription = null,
              tint = AccentCyan,
              modifier = Modifier.size(20.dp),
            )
          }
          Column {
            Text(
              text = "Settings",
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Category UI Layout • Debugger & Update Logs",
              style = MaterialTheme.typography.labelSmall,
              color = TextMuted,
            )
          }
        }
        IconButton(
          onClick = onClose,
          modifier = Modifier.size(48.dp).testTag("settings_close_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "Close Settings",
            tint = TextPrimary,
          )
        }
      }

      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Section 1: Two-in-One Debugger & Update Logs
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "Diagnostics & Version Logs (2-in-1)",
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
            fontWeight = FontWeight.SemiBold,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            // Debugger card
            Row(
              modifier =
                Modifier
                  .weight(1f)
                  .heightIn(min = 58.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .background(bugAccent.copy(alpha = 0.13f))
                  .border(1.dp, bugAccent.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                  .clickable(onClick = onOpenBugTester)
                  .padding(horizontal = 12.dp, vertical = 10.dp)
                  .testTag("settings_debugger_button"),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.BugReport,
                contentDescription = "Debugger",
                tint = bugAccent,
                modifier = Modifier.size(22.dp),
              )
              Column(modifier = Modifier.weight(1f)) {
                Row(
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "Debugger",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                  )
                  if (hasUnreadBugReport) {
                    Box(
                      modifier =
                        Modifier
                          .size(8.dp)
                          .clip(CircleShape)
                          .background(bugAccent),
                    )
                  }
                }
                Text(
                  text = bugStatusText,
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                  color = bugAccent,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }

            // Update Logs card
            Row(
              modifier =
                Modifier
                  .weight(1f)
                  .heightIn(min = 58.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .background(SurfaceCard)
                  .border(1.dp, AccentCyan.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                  .clickable(onClick = onOpenUpdateLogs)
                  .padding(horizontal = 12.dp, vertical = 10.dp)
                  .testTag("settings_update_logs_button"),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = "Update Logs",
                tint = AccentCyan,
                modifier = Modifier.size(22.dp),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Update Logs",
                  style = MaterialTheme.typography.titleSmall,
                  color = TextPrimary,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "V2.1 Present & History",
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                  fontFamily = JetBrainsMonoFontFamily,
                  color = AccentCyan,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }

        // Section 2: Component Categories UI Style
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "Component Categories UI",
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
            fontWeight = FontWeight.SemiBold,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            CategoryUiOptionCard(
              title = "Vertical Bar",
              badge = "DEFAULT",
              description = "Logo rail in right-middle screen; expands leftward on select.",
              icon = Icons.Rounded.ViewSidebar,
              selected = categoryUiStyle == CategoryUiStyle.VERTICAL_BAR,
              onClick = { onSelectCategoryUiStyle(CategoryUiStyle.VERTICAL_BAR) },
              testTag = "settings_cat_vertical_bar",
              modifier = Modifier.weight(1f),
            )
            CategoryUiOptionCard(
              title = "Component Bar",
              badge = "IN PANEL",
              description = "Up/Down arrows & logo in right-middle of Component Panel.",
              icon = Icons.Rounded.ViewStream,
              selected = categoryUiStyle == CategoryUiStyle.COMPONENT_BAR,
              onClick = { onSelectCategoryUiStyle(CategoryUiStyle.COMPONENT_BAR) },
              testTag = "settings_cat_component_bar",
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun CategoryUiOptionCard(
  title: String,
  badge: String,
  description: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  val accent = if (selected) NodeVectorPurple else BorderSubtle
  Column(
    modifier =
      modifier
        .heightIn(min = 78.dp)
        .clip(RoundedCornerShape(14.dp))
        .background(if (selected) NodeVectorPurple.copy(alpha = 0.14f) else SurfaceCard)
        .border(if (selected) 1.5.dp else 1.dp, accent, RoundedCornerShape(14.dp))
        .clickable(onClick = onClick)
        .padding(horizontal = 12.dp, vertical = 10.dp)
        .testTag(testTag),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = if (selected) NodeVectorPurple else TextSecondary,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          color = if (selected) NodeVectorPurple else TextPrimary,
          fontWeight = FontWeight.Bold,
        )
      }
      if (selected) {
        Icon(
          imageVector = Icons.Rounded.CheckCircle,
          contentDescription = "Selected",
          tint = NodeVectorPurple,
          modifier = Modifier.size(16.dp),
        )
      } else {
        Text(
          text = badge,
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
          fontFamily = JetBrainsMonoFontFamily,
          color = TextMuted,
          modifier =
            Modifier
              .clip(RoundedCornerShape(4.dp))
              .background(SurfaceElevated)
              .padding(horizontal = 5.dp, vertical = 1.dp),
        )
      }
    }
    Text(
      text = description,
      style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
      color = TextSecondary,
      lineHeight = 13.sp,
    )
  }
}
