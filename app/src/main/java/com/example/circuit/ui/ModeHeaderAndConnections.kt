package com.example.circuit.ui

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material.icons.rounded.Waves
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.circuit.engine.GroundsPhysicsEngine
import com.example.circuit.model.AppMode
import com.example.circuit.model.CircuitComponent
import com.example.circuit.model.ComponentType
import com.example.circuit.model.ContentConnectionPortSpec
import com.example.circuit.model.GroundsLayer
import com.example.circuit.model.NodeDirection
import com.example.circuit.model.SignalType
import com.example.circuit.model.SignalValue
import com.example.circuit.model.VehicleConnection
import com.example.circuit.model.VehicleConnectionDirection
import com.example.circuit.model.VehiclePart
import com.example.circuit.model.VehicleTelemetrySource
import com.example.circuit.model.formatNumberClean
import com.example.circuit.model.formatShort
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.ActionConfirmGreen
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ModeAccentBuild
import com.example.ui.theme.ModeAccentGrounds
import com.example.ui.theme.ModeAccentSea
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfacePanel
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun TopLeftModeNavigationBar(
  appMode: AppMode,
  activeLayer: Int = 1,
  easyModeEnabled: Boolean = false,
  isPlacingKeybinds: Boolean = false,
  @Suppress("UNUSED_PARAMETER")
  connectionCount: Int = 0,
  @Suppress("UNUSED_PARAMETER")
  showConnectionsButton: Boolean = false,
  onSelectMode: (AppMode) -> Unit,
  onOpenGroundsPicker: () -> Unit = { onSelectMode(AppMode.GROUNDS) },
  onSelectLayer: (Int) -> Unit = {},
  onOpenKeybinds: () -> Unit = {},
  @Suppress("UNUSED_PARAMETER")
  onOpenConnections: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .statusBarsPadding()
        .padding(start = 12.dp, top = 8.dp),
    verticalArrangement = Arrangement.spacedBy(5.dp),
    horizontalAlignment = Alignment.Start,
  ) {
    Row(
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        modifier =
          Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(SurfacePanel.copy(alpha = 0.94f))
            .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
            .padding(horizontal = 4.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        ModeSwitchChip(
          label = stringResource(R.string.mode_grounds),
          icon = if (appMode == AppMode.GROUNDS && activeLayer == 2) Icons.Rounded.Waves else Icons.Rounded.Terrain,
          selected = appMode == AppMode.GROUNDS,
          accent = if (appMode == AppMode.GROUNDS && activeLayer == 2) ModeAccentSea else ModeAccentGrounds,
          testTag = "mode_grounds_button",
          onClick = { onOpenGroundsPicker() },
        )
        ModeSwitchChip(
          label = stringResource(R.string.mode_build),
          icon = Icons.Rounded.Build,
          selected = appMode == AppMode.BUILD,
          accent = ModeAccentBuild,
          testTag = "mode_build_button",
          onClick = { onSelectMode(AppMode.BUILD) },
        )
        ModeSwitchChip(
          label = stringResource(R.string.mode_logics),
          icon = Icons.Rounded.Memory,
          selected = appMode == AppMode.LOGICS,
          accent = AccentCyan,
          testTag = "mode_logics_button",
          onClick = { onSelectMode(AppMode.LOGICS) },
        )
      }

      if (easyModeEnabled) {
        Row(
          modifier =
            Modifier
              .heightIn(min = 48.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(
                if (isPlacingKeybinds) ActionConfirmGreen.copy(alpha = 0.22f)
                else SurfacePanel.copy(alpha = 0.94f),
              )
              .border(
                1.dp,
                if (isPlacingKeybinds) ActionConfirmGreen else ActionConfirmGreen.copy(alpha = 0.65f),
                RoundedCornerShape(14.dp),
              )
              .clickable(onClick = onOpenKeybinds)
              .padding(horizontal = 10.dp, vertical = 6.dp)
              .testTag("nav_keybinds_button"),
          horizontalArrangement = Arrangement.spacedBy(5.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.Keyboard,
            contentDescription = "Keybinds",
            tint = ActionConfirmGreen,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = "Keybinds",
            style = MaterialTheme.typography.labelMedium,
            color = ActionConfirmGreen,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
          )
        }
      }
    }

    // V2.6 Layer bar right below Grounds | Build | Logics (default: Layer 1)
    val layer1Label =
      when (appMode) {
        AppMode.GROUNDS -> "1: Ingrounds"
        AppMode.BUILD -> "1: Collide"
        AppMode.LOGICS -> "Layer 1"
      }
    val layer2Label =
      when (appMode) {
        AppMode.GROUNDS -> "2: Sea"
        AppMode.BUILD -> "2: BG"
        AppMode.LOGICS -> "Layer 2"
      }
    val layer1Accent = if (appMode == AppMode.GROUNDS) ModeAccentGrounds else ModeAccentBuild
    val layer2Accent = if (appMode == AppMode.GROUNDS) ModeAccentSea else AccentCyan

    Row(
      modifier =
        Modifier
          .clip(RoundedCornerShape(12.dp))
          .background(SurfacePanel.copy(alpha = 0.92f))
          .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
          .padding(horizontal = 4.dp, vertical = 2.dp)
          .testTag("layer_switcher_bar"),
      horizontalArrangement = Arrangement.spacedBy(3.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = Icons.Rounded.Layers,
        contentDescription = "Active Layer",
        tint = TextMuted,
        modifier = Modifier.padding(start = 4.dp, end = 2.dp).size(14.dp),
      )
      LayerPillChip(
        label = layer1Label,
        selected = activeLayer == 1,
        accent = layer1Accent,
        testTag = "layer_1_button",
        onClick = { onSelectLayer(1) },
      )
      LayerPillChip(
        label = layer2Label,
        selected = activeLayer == 2,
        accent = layer2Accent,
        testTag = "layer_2_button",
        onClick = { onSelectLayer(2) },
      )
    }
  }
}

@Composable
private fun LayerPillChip(
  label: String,
  selected: Boolean,
  accent: Color,
  testTag: String,
  onClick: () -> Unit,
) {
  Box(
    modifier =
      Modifier
        .heightIn(min = 48.dp)
        .clip(RoundedCornerShape(9.dp))
        .background(if (selected) accent.copy(alpha = 0.2f) else Color.Transparent)
        .border(
          width = 1.dp,
          color = if (selected) accent.copy(alpha = 0.75f) else Color.Transparent,
          shape = RoundedCornerShape(9.dp),
        )
        .clickable(onClick = onClick)
        .padding(horizontal = 10.dp, vertical = 4.dp)
        .testTag(testTag),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      fontFamily = JetBrainsMonoFontFamily,
      color = if (selected) accent else TextSecondary,
      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
      maxLines = 1,
    )
  }
}

@Composable
fun GroundsSpawnLayerDialog(
  onSelectLayer: (GroundsLayer) -> Unit,
  onDismiss: () -> Unit,
) {
  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(AmoledBlack.copy(alpha = 0.72f))
        .clickable(onClick = onDismiss)
        .padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier
          .widthIn(max = 420.dp)
          .fillMaxWidth()
          .clip(RoundedCornerShape(18.dp))
          .background(SurfacePanel)
          .border(1.dp, BorderSubtle, RoundedCornerShape(18.dp))
          .clickable(enabled = false) {}
          .padding(16.dp)
          .testTag("grounds_spawn_layer_dialog"),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "Spawn Layer",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "Choose where to launch your vehicle",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
          )
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.size(48.dp).testTag("grounds_spawn_picker_close"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "Cancel",
            tint = TextPrimary,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        SpawnLayerOptionCard(
          title = "Layer 1",
          subtitle = "Ingrounds",
          detail = "Baseplate & Terrain",
          icon = Icons.Rounded.Terrain,
          accent = ModeAccentGrounds,
          testTag = "spawn_layer_1_ingrounds",
          onClick = { onSelectLayer(GroundsLayer.INGROUNDS) },
          modifier = Modifier.weight(1f),
        )
        SpawnLayerOptionCard(
          title = "Layer 2",
          subtitle = "Sea",
          detail = "Waves & Buoyancy",
          icon = Icons.Rounded.Waves,
          accent = ModeAccentSea,
          testTag = "spawn_layer_2_sea",
          onClick = { onSelectLayer(GroundsLayer.SEA) },
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
private fun SpawnLayerOptionCard(
  title: String,
  subtitle: String,
  detail: String,
  icon: ImageVector,
  accent: Color,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .heightIn(min = 112.dp)
        .clip(RoundedCornerShape(14.dp))
        .background(SurfaceCard)
        .border(1.5.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
        .clickable(onClick = onClick)
        .padding(14.dp)
        .testTag(testTag),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Box(
      modifier =
        Modifier
          .size(38.dp)
          .clip(CircleShape)
          .background(accent.copy(alpha = 0.18f)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = "$title $subtitle",
        tint = accent,
        modifier = Modifier.size(22.dp),
      )
    }
    Text(
      text = title,
      style = MaterialTheme.typography.labelSmall,
      fontFamily = JetBrainsMonoFontFamily,
      color = accent,
      fontWeight = FontWeight.Bold,
    )
    Text(
      text = subtitle,
      style = MaterialTheme.typography.titleSmall,
      color = TextPrimary,
      fontWeight = FontWeight.Bold,
    )
    Text(
      text = detail,
      style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
      color = TextSecondary,
      maxLines = 1,
    )
  }
}

@Composable
private fun ModeSwitchChip(
  label: String,
  icon: ImageVector,
  selected: Boolean,
  accent: Color,
  testTag: String,
  onClick: () -> Unit,
) {
  Row(
    modifier =
      Modifier
        .heightIn(min = 48.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(if (selected) accent.copy(alpha = 0.2f) else Color.Transparent)
        .border(
          width = 1.dp,
          color = if (selected) accent.copy(alpha = 0.75f) else Color.Transparent,
          shape = RoundedCornerShape(10.dp),
        )
        .clickable(onClick = onClick)
        .padding(horizontal = 8.dp, vertical = 6.dp)
        .testTag(testTag),
    horizontalArrangement = Arrangement.spacedBy(4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = if (selected) accent else TextSecondary,
      modifier = Modifier.size(15.dp),
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = if (selected) accent else TextSecondary,
      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
      maxLines = 1,
    )
  }
}

/**
 * Revamped V2.4 Connections Overlay:
 * ```
 * Content name | #Tag
 * In/out | Src
 * In/out | Src
 * In/out | Src
 * ```
 * Clicking any In/out slot filters the pairing list to ONLY applicable Src components:
 * - INPUT slot -> compatible `SOURCE_OUTPUT` components
 * - OUTPUT slot -> compatible `SOURCE_INPUT` components
 */
@Composable
fun VehicleConnectionsOverlay(
  vehicleParts: List<VehiclePart>,
  components: List<CircuitComponent>,
  connections: List<VehicleConnection>,
  initialSelectedPartId: String? = null,
  onConnect: (fromComponentId: String, fromPortId: String, partId: String, inputId: String) -> Unit,
  onConnectTelemetry: (telemetrySource: VehicleTelemetrySource, fromPartId: String, toComponentId: String) -> Unit = { _, _, _ -> },
  onDisconnect: (connectionId: String) -> Unit,
  onClose: () -> Unit,
) {
  val connectableContents = remember(vehicleParts) { vehicleParts.filter { it.hasConnections } }
  val sourceOutputs = remember(components) { components.filter { it.type == ComponentType.SOURCE_OUTPUT } }
  val sourceInputs = remember(components) { components.filter { it.type == ComponentType.SOURCE_INPUT } }
  val componentsById = remember(components) { components.associateBy { it.id } }

  var selectedContentId by remember(initialSelectedPartId) {
    mutableStateOf(
      if (initialSelectedPartId != null && connectableContents.any { it.id == initialSelectedPartId }) {
        initialSelectedPartId
      } else {
        connectableContents.firstOrNull()?.id
      },
    )
  }
  if (selectedContentId != null && connectableContents.none { it.id == selectedContentId }) {
    selectedContentId = connectableContents.firstOrNull()?.id
  }

  val selectedContent = connectableContents.find { it.id == selectedContentId }
  var activePortSpecId by remember(selectedContent?.id) {
    mutableStateOf(selectedContent?.type?.connectionPorts?.firstOrNull()?.id)
  }

  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(AmoledBlack.copy(alpha = 0.78f))
        .clickable(onClick = onClose)
        .padding(horizontal = 24.dp, vertical = 18.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier
          .widthIn(max = 680.dp)
          .fillMaxWidth()
          .heightIn(max = 350.dp)
          .clip(RoundedCornerShape(18.dp))
          .background(SurfacePanel)
          .border(1.dp, AccentCyan.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
          .clickable(enabled = false) {}
          .padding(14.dp)
          .testTag("connections_overlay"),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      if (selectedContent == null) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Connections",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            fontWeight = FontWeight.Bold,
          )
          IconButton(
            onClick = onClose,
            modifier = Modifier.size(48.dp).testTag("connections_close_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = "Close Connections",
              tint = TextPrimary,
            )
          }
        }
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .weight(1f)
              .clip(RoundedCornerShape(12.dp))
              .background(SurfaceCard)
              .padding(16.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "Tap any Wheel, Sensor, or Servo in Build to manage its Src connections.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
          )
        }
      } else {
        val specs = selectedContent.type.connectionPorts
        val selectedSpec = specs.find { it.id == activePortSpecId } ?: specs.firstOrNull()
        val tagStr = selectedContent.tag.ifBlank { "---" }

        // Header: Content name | #Tag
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
            Text(
              text = selectedContent.type.displayName,
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "|",
              style = MaterialTheme.typography.titleMedium,
              color = TextMuted,
            )
            Text(
              text = "#$tagStr",
              style = MaterialTheme.typography.titleMedium,
              fontFamily = JetBrainsMonoFontFamily,
              color = AccentCyan,
              fontWeight = FontWeight.Bold,
            )
          }
          IconButton(
            onClick = onClose,
            modifier = Modifier.size(48.dp).testTag("connections_close_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = "Close Connections",
              tint = TextPrimary,
            )
          }
        }

        // Main two-pane body: Left = In/out | Src table rows, Right = Applicable Src picker for selected slot
        Row(
          modifier = Modifier.fillMaxWidth().weight(1f),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          // Left pane: In/out | Src rows
          Column(
            modifier =
              Modifier
                .weight(1.05f)
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceCard)
                .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
                .padding(8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            // Column header
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "In/out",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "Src",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                fontWeight = FontWeight.Bold,
              )
            }

            specs.forEach { spec ->
              val isSel = selectedSpec?.id == spec.id
              val existingConn = findConnectionForPort(selectedContent.id, spec, connections)
              val linkedSrc =
                existingConn?.let { c ->
                  if (spec.direction == NodeDirection.INPUT) componentsById[c.fromComponentId]
                  else componentsById[c.toComponentId]
                }
              val dirPrefix = if (spec.direction == NodeDirection.INPUT) "IN" else "OUT"
              val srcText =
                when {
                  linkedSrc == null -> "--"
                  spec.direction == NodeDirection.INPUT -> "SRCOUT #${linkedSrc.connectionTag.ifBlank { "---" }}"
                  else -> "SRCIN #${linkedSrc.connectionTag.ifBlank { "---" }}"
                }
              val liveReadout =
                when {
                  spec.direction == NodeDirection.INPUT && spec.id == "speed" ->
                    GroundsPhysicsEngine.resolveWheelSpeedSignal(selectedContent, connections, componentsById)
                      ?.let { formatNumberClean(it) }
                  spec.direction == NodeDirection.INPUT && spec.id == "torque" ->
                    GroundsPhysicsEngine.resolveWheelTorqueSignal(selectedContent, connections, componentsById)
                      ?.let { formatNumberClean(it) }
                  spec.direction == NodeDirection.INPUT && spec.id == "angle" ->
                    formatNumberClean(
                      Math.toDegrees(
                        GroundsPhysicsEngine.resolveServoAngleSignal(selectedContent, connections, componentsById).toDouble(),
                      ),
                    ) + "°"
                  spec.direction == NodeDirection.OUTPUT && linkedSrc != null ->
                    (linkedSrc.runtime.outputs["out"] ?: SignalValue.Unconnected).formatShort()
                  else -> null
                }

              Row(
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                      if (isSel) ModeAccentBuild.copy(alpha = 0.16f)
                      else SurfaceElevated.copy(alpha = 0.55f),
                    )
                    .border(
                      1.dp,
                      if (isSel) ModeAccentBuild else BorderSubtle,
                      RoundedCornerShape(10.dp),
                    )
                    .clickable { activePortSpecId = spec.id }
                    .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                    .testTag("conn_port_${spec.id}"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "${spec.label} ($dirPrefix)",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSel) ModeAccentBuild else TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text =
                      if (liveReadout != null) "${spec.signalType.displayName} • $liveReadout"
                      else spec.signalType.displayName,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    fontFamily = JetBrainsMonoFontFamily,
                    color = if (liveReadout != null) spec.signalType.color else TextMuted,
                  )
                }
                Text(
                  text = "|",
                  style = MaterialTheme.typography.labelLarge,
                  color = TextMuted,
                  modifier = Modifier.padding(horizontal = 6.dp),
                )
                Text(
                  text = srcText,
                  style = MaterialTheme.typography.labelSmall,
                  fontFamily = JetBrainsMonoFontFamily,
                  color = if (linkedSrc != null) AccentCyan else TextMuted,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                )
                if (existingConn != null) {
                  IconButton(
                    onClick = { onDisconnect(existingConn.id) },
                    modifier = Modifier.size(48.dp).testTag("conn_unlink_${spec.id}"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.LinkOff,
                      contentDescription = "Disconnect ${spec.label}",
                      tint = ErrorRed,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                } else {
                  Spacer(Modifier.width(8.dp))
                }
              }
            }
          }

          // Right pane: ONLY applicable Src components for the currently selected In/out slot
          Column(
            modifier =
              Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceCard)
                .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
                .padding(8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            if (selectedSpec == null) {
              Text(
                text = "Select an In/out slot on the left.",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
              )
            } else {
              val isInput = selectedSpec.direction == NodeDirection.INPUT
              val headerTitle = if (isInput) "Applicable Src Outputs" else "Applicable Src Inputs"
              val applicableSrcs =
                remember(isInput, sourceOutputs, sourceInputs, selectedSpec, connections, selectedContent.id) {
                  val pool = if (isInput) sourceOutputs else sourceInputs
                  pool.filter { src ->
                    val bound = src.runtime.vehicleBoundSignalType
                    val compatible = bound == null || bound == selectedSpec.signalType
                    val alreadyLinkedHere =
                      if (isInput) {
                        connections.any {
                          it.direction == VehicleConnectionDirection.LOGICS_TO_VEHICLE &&
                            it.fromComponentId == src.id &&
                            it.toVehiclePartId == selectedContent.id &&
                            it.toInputId == selectedSpec.id
                        }
                      } else {
                        val telemetry = telemetrySourceForPortId(selectedSpec.id)
                        telemetry != null &&
                          connections.any {
                            it.direction == VehicleConnectionDirection.VEHICLE_TO_LOGICS &&
                              it.toComponentId == src.id &&
                              it.fromVehiclePartId == selectedContent.id &&
                              it.fromTelemetryId == telemetry.id
                          }
                      }
                    compatible || alreadyLinkedHere
                  }
                }

              Text(
                text = headerTitle,
                style = MaterialTheme.typography.labelSmall,
                color = AccentCyan,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 4.dp),
              )

              if (applicableSrcs.isEmpty()) {
                Text(
                  text =
                    if (isInput) "Place a compatible Source Output in Logics to pair."
                    else "Place a compatible Source Input in Logics to pair.",
                  style = MaterialTheme.typography.bodySmall,
                  color = TextMuted,
                  modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
                )
              } else {
                applicableSrcs.forEach { srcComp ->
                  val boundType = srcComp.runtime.vehicleBoundSignalType
                  val accentColor = boundType?.color ?: selectedSpec.signalType.color
                  val telemetry = telemetrySourceForPortId(selectedSpec.id)
                  val isLinked =
                    if (isInput) {
                      connections.any {
                        it.direction == VehicleConnectionDirection.LOGICS_TO_VEHICLE &&
                          it.fromComponentId == srcComp.id &&
                          it.toVehiclePartId == selectedContent.id &&
                          it.toInputId == selectedSpec.id
                      }
                    } else {
                      telemetry != null &&
                        connections.any {
                          it.direction == VehicleConnectionDirection.VEHICLE_TO_LOGICS &&
                            it.toComponentId == srcComp.id &&
                            it.fromVehiclePartId == selectedContent.id &&
                            it.fromTelemetryId == telemetry.id
                        }
                    }
                  val srcLabel =
                    if (isInput) "SRCOUT #${srcComp.connectionTag.ifBlank { "---" }}"
                    else "SRCIN #${srcComp.connectionTag.ifBlank { "---" }}"
                  val valStr =
                    if (isInput) srcComp.runtime.inputs["in"]?.formatShort() ?: "--"
                    else srcComp.runtime.outputs["out"]?.formatShort() ?: "--"

                  Row(
                    modifier =
                      Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                          if (isLinked) ActionConfirmGreen.copy(alpha = 0.16f)
                          else SurfaceElevated.copy(alpha = 0.55f),
                        )
                        .border(
                          1.dp,
                          if (isLinked) ActionConfirmGreen else BorderSubtle,
                          RoundedCornerShape(10.dp),
                        )
                        .clickable {
                          if (isInput) {
                            onConnect(srcComp.id, "out", selectedContent.id, selectedSpec.id)
                          } else if (telemetry != null) {
                            onConnectTelemetry(telemetry, selectedContent.id, srcComp.id)
                          }
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("conn_src_${srcComp.id}_${selectedSpec.id}"),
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
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(accentColor),
                      )
                      Column {
                        Text(
                          text = srcLabel,
                          style = MaterialTheme.typography.labelMedium,
                          fontFamily = JetBrainsMonoFontFamily,
                          color = TextPrimary,
                          fontWeight = FontWeight.Bold,
                        )
                        Text(
                          text = "${(boundType ?: SignalType.UNIVERSAL).displayName} • $valStr",
                          style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                          fontFamily = JetBrainsMonoFontFamily,
                          color = accentColor,
                        )
                      }
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                      text = if (isLinked) "PAIRED" else "PAIR",
                      style = MaterialTheme.typography.labelSmall,
                      fontFamily = JetBrainsMonoFontFamily,
                      fontWeight = FontWeight.Bold,
                      color = if (isLinked) ActionConfirmGreen else AccentCyan,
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
}

private fun telemetrySourceForPortId(portId: String): VehicleTelemetrySource? =
  when (portId) {
    "block_angle" -> VehicleTelemetrySource.BLOCK_ANGLE
    "vehicle_angle" -> VehicleTelemetrySource.VEHICLE_ANGLE
    "weight" -> VehicleTelemetrySource.SENSOR_WEIGHT
    "radar_target" -> VehicleTelemetrySource.RADAR_TARGET
    "heat_target" -> VehicleTelemetrySource.HEAT_TARGET
    "wheel_speed" -> VehicleTelemetrySource.WHEEL_SPEED
    else -> null
  }

private fun findConnectionForPort(
  partId: String,
  spec: ContentConnectionPortSpec,
  connections: List<VehicleConnection>,
): VehicleConnection? =
  if (spec.direction == NodeDirection.INPUT) {
    connections.find {
      it.direction == VehicleConnectionDirection.LOGICS_TO_VEHICLE &&
        it.toVehiclePartId == partId &&
        it.toInputId == spec.id
    }
  } else {
    val telemetry = telemetrySourceForPortId(spec.id) ?: return null
    connections.find {
      it.direction == VehicleConnectionDirection.VEHICLE_TO_LOGICS &&
        it.fromVehiclePartId == partId &&
        it.fromTelemetryId == telemetry.id
    }
  }
