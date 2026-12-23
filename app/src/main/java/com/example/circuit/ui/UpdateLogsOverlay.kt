package com.example.circuit.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.circuit.data.UpdateLogsRepository
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.ActionConfirmGreen
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.BorderActive
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfacePanel
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun UpdateLogsOverlay(
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler { onDismiss() }

  val versions = remember { UpdateLogsRepository.versions }
  var selectedVersion by remember { mutableStateOf(versions.first()) }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(AmoledBlack.copy(alpha = 0.86f))
        .clickable(onClick = onDismiss)
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(16.dp)
        .testTag("update_logs_overlay"),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier
          .widthIn(max = 500.dp)
          .fillMaxWidth()
          .clip(RoundedCornerShape(20.dp))
          .background(SurfacePanel)
          .border(1.dp, BorderActive, RoundedCornerShape(20.dp))
          .clickable(enabled = false) {}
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
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f),
        ) {
          Box(
            modifier =
              Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(AccentCyan.copy(alpha = 0.14f))
                .border(1.dp, AccentCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.AutoAwesome,
              contentDescription = null,
              tint = AccentCyan,
              modifier = Modifier.size(19.dp),
            )
          }
          Column {
            Text(
              text = "Update Logs",
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = if (selectedVersion.isPresent) "Present Release" else "Historical Release",
              style = MaterialTheme.typography.labelSmall,
              color = if (selectedVersion.isPresent) ActionConfirmGreen else TextMuted,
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
              .testTag("update_logs_close_button"),
        ) {
          Icon(Icons.Rounded.Close, contentDescription = "Close Update Logs", tint = TextPrimary)
        }
      }

      // Version switcher row (Present + Historical)
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        versions.forEach { entry ->
          val isSelected = entry.version == selectedVersion.version
          val chipAccent = if (entry.isPresent) ActionConfirmGreen else AccentCyan
          Box(
            modifier =
              Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (isSelected) chipAccent.copy(alpha = 0.18f) else SurfaceCard)
                .border(
                  1.dp,
                  if (isSelected) chipAccent else BorderSubtle,
                  RoundedCornerShape(10.dp),
                )
                .clickable { selectedVersion = entry }
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .testTag("update_log_version_${entry.version}"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = if (entry.isPresent) "v${entry.version} (Now)" else "v${entry.version}",
              style = MaterialTheme.typography.labelMedium,
              fontFamily = JetBrainsMonoFontFamily,
              color = if (isSelected) chipAccent else TextSecondary,
              fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
              maxLines = 1,
            )
          }
        }
      }

      // Selected version content
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .heightIn(min = 140.dp, max = 300.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(SurfaceCard)
            .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "v${selectedVersion.version}",
            style = MaterialTheme.typography.labelLarge,
            fontFamily = JetBrainsMonoFontFamily,
            color = if (selectedVersion.isPresent) ActionConfirmGreen else AccentCyan,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = if (selectedVersion.isPresent) "PRESENT" else "ARCHIVED",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = JetBrainsMonoFontFamily,
            color = TextMuted,
          )
        }

        Text(
          text = selectedVersion.title,
          style = MaterialTheme.typography.titleSmall,
          color = TextPrimary,
          fontWeight = FontWeight.SemiBold,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )

        selectedVersion.highlights.forEach { bullet ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Box(
              modifier =
                Modifier
                  .padding(top = 6.dp)
                  .size(5.dp)
                  .clip(CircleShape)
                  .background(if (selectedVersion.isPresent) ActionConfirmGreen else AccentCyan),
            )
            Text(
              text = bullet,
              style = MaterialTheme.typography.bodySmall,
              color = TextSecondary,
            )
          }
        }
      }

      // Continue CTA
      Button(
        onClick = onDismiss,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = SurfaceElevated,
            contentColor = TextPrimary,
          ),
        shape = RoundedCornerShape(12.dp),
        modifier =
          Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .border(1.dp, BorderActive, RoundedCornerShape(12.dp))
            .testTag("update_logs_continue_button"),
      ) {
        Spacer(Modifier.size(4.dp))
        Text(
          text = "Continue",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
  }
}
