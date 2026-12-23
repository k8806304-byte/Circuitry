package com.example.circuit.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.circuit.data.CircuitSaveCodec
import com.example.circuit.data.SaveSlotInfo
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.ActionConfirmGreen
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.BorderActive
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NodeNumberGreen
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfacePanel
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SavesOverlay(
  slots: List<SaveSlotInfo>,
  currentComponentCount: Int,
  currentWireCount: Int,
  onSaveSlot: (Int) -> Unit,
  onLoadSlot: (Int) -> Unit,
  onDeleteSlot: (Int) -> Unit,
  onDownloadSlot: (Int) -> Unit,
  onDownloadCurrent: () -> Unit,
  onImportFile: () -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler { onClose() }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(AmoledBlack.copy(alpha = 0.88f))
        .clickable(onClick = onClose)
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(14.dp)
        .testTag("saves_overlay"),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier
          .widthIn(max = 560.dp)
          .fillMaxWidth()
          .clip(RoundedCornerShape(20.dp))
          .background(SurfacePanel)
          .border(1.dp, BorderActive, RoundedCornerShape(20.dp))
          .clickable(enabled = false) {}
          .padding(16.dp)
          .verticalScroll(rememberScrollState()),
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
        ) {
          Icon(
            imageVector = Icons.Rounded.Bookmark,
            contentDescription = null,
            tint = ActionConfirmGreen,
            modifier = Modifier.size(22.dp),
          )
          Column {
            Text(
              text = "Circuit Saves",
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "$currentComponentCount parts • $currentWireCount wires • v${CircuitSaveCodec.CURRENT_APP_VERSION}",
              style = MaterialTheme.typography.labelSmall,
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
              .testTag("saves_close_button"),
        ) {
          Icon(Icons.Rounded.Close, contentDescription = "Close Saves", tint = TextPrimary)
        }
      }

      // 3 Save Slots
      slots.forEach { slot ->
        SaveSlotCard(
          slot = slot,
          onSave = { onSaveSlot(slot.slotIndex) },
          onLoad = { onLoadSlot(slot.slotIndex) },
          onDownload = { onDownloadSlot(slot.slotIndex) },
          onDelete = { onDeleteSlot(slot.slotIndex) },
        )
      }

      // Download Current / Import File row for portable backups across updates
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        SaveActionButton(
          label = "Download Current",
          icon = Icons.Rounded.Download,
          accent = AccentCyan,
          testTag = "saves_download_current_button",
          onClick = onDownloadCurrent,
          modifier = Modifier.weight(1f),
        )
        SaveActionButton(
          label = "Import File",
          icon = Icons.Rounded.FileUpload,
          accent = NodeNumberGreen,
          testTag = "saves_import_button",
          onClick = onImportFile,
          modifier = Modifier.weight(1f),
        )
      }

      Text(
        text = "Exported .circuitry.json files are saved cleanly so you can re-import your builds in future updates.",
        style = MaterialTheme.typography.labelSmall,
        color = TextMuted,
      )
    }
  }
}

@Composable
private fun SaveSlotCard(
  slot: SaveSlotInfo,
  onSave: () -> Unit,
  onLoad: () -> Unit,
  onDownload: () -> Unit,
  onDelete: () -> Unit,
) {
  val dateText =
    remember(slot.savedAtMs) {
      if (slot.savedAtMs <= 0L) ""
      else SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(slot.savedAtMs))
    }

  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .background(SurfaceCard)
        .border(
          width = 1.dp,
          color = if (slot.isEmpty) BorderSubtle else ActionConfirmGreen.copy(alpha = 0.45f),
          shape = RoundedCornerShape(14.dp),
        )
        .padding(12.dp)
        .testTag("save_slot_${slot.slotIndex}"),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = slot.slotName,
          style = MaterialTheme.typography.titleSmall,
          color = if (slot.isEmpty) TextSecondary else TextPrimary,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text =
            if (slot.isEmpty) {
              "Empty slot"
            } else {
              "${slot.componentCount} parts • ${slot.wireCount} wires • v${slot.appVersion}"
            },
          style = MaterialTheme.typography.labelSmall,
          fontFamily = JetBrainsMonoFontFamily,
          color = if (slot.isEmpty) TextMuted else AccentCyan,
        )
      }

      if (!slot.isEmpty && dateText.isNotEmpty()) {
        Text(
          text = dateText,
          style = MaterialTheme.typography.labelSmall,
          color = TextMuted,
        )
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      SaveActionButton(
        label = if (slot.isEmpty) "Save Here" else "Overwrite",
        icon = Icons.Rounded.Save,
        accent = ActionConfirmGreen,
        testTag = "save_slot_${slot.slotIndex}_save",
        onClick = onSave,
        modifier = Modifier.weight(1f),
      )

      if (!slot.isEmpty) {
        SaveActionButton(
          label = "Load",
          icon = Icons.Rounded.PlayArrow,
          accent = AccentCyan,
          testTag = "save_slot_${slot.slotIndex}_load",
          onClick = onLoad,
          modifier = Modifier.weight(1f),
        )

        IconButton(
          onClick = onDownload,
          modifier =
            Modifier
              .size(48.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(SurfaceElevated)
              .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
              .testTag("save_slot_${slot.slotIndex}_download"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Download,
            contentDescription = "Download ${slot.slotName}",
            tint = TextPrimary,
            modifier = Modifier.size(19.dp),
          )
        }

        IconButton(
          onClick = onDelete,
          modifier =
            Modifier
              .size(48.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(SurfaceElevated)
              .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
              .testTag("save_slot_${slot.slotIndex}_delete"),
        ) {
          Icon(
            imageVector = Icons.Rounded.DeleteOutline,
            contentDescription = "Delete ${slot.slotName}",
            tint = ErrorRed,
            modifier = Modifier.size(19.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun SaveActionButton(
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
        .clip(RoundedCornerShape(10.dp))
        .background(accent.copy(alpha = 0.14f))
        .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
        .clickable(onClick = onClick)
        .padding(horizontal = 10.dp, vertical = 8.dp)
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
    Spacer(Modifier.size(5.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = accent,
      fontWeight = FontWeight.SemiBold,
    )
  }
}
