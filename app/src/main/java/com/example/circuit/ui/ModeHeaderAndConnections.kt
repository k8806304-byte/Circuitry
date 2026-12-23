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
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.Cable
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.circuit.model.NodeDirection
import com.example.circuit.model.SignalType
import com.example.circuit.model.SignalValue
import com.example.circuit.model.VehicleConnection
import com.example.circuit.model.VehicleConnectionDirection
import com.example.circuit.model.VehiclePart
import com.example.circuit.model.VehiclePartType
import com.example.circuit.model.VehicleTelemetrySource
import com.example.circuit.model.formatNumberClean
import com.example.circuit.model.formatShort
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.ActionConfirmGreen
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.BorderActive
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ModeAccentBuild
import com.example.ui.theme.ModeAccentGrounds
import com.example.ui.theme.NodeNumberGreen
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfacePanel
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun TopLeftModeNavigationBar(
  appMode: AppMode,
  connectionCount: Int,
  showConnectionsButton: Boolean,
  onSelectMode: (AppMode) -> Unit,
  onOpenConnections: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier =
      modifier
        .statusBarsPadding()
        .padding(start = 12.dp, top = 8.dp),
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
        icon = Icons.Rounded.Terrain,
        selected = appMode == AppMode.GROUNDS,
        accent = ModeAccentGrounds,
        testTag = "mode_grounds_button",
        onClick = { onSelectMode(AppMode.GROUNDS) },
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

    if (showConnectionsButton) {
      Row(
        modifier =
          Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(SurfacePanel.copy(alpha = 0.94f))
            .border(
              1.dp,
              if (connectionCount > 0) NodeNumberGreen.copy(alpha = 0.7f) else BorderActive,
              RoundedCornerShape(14.dp),
            )
            .clickable(onClick = onOpenConnections)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("connections_button"),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Rounded.Cable,
          contentDescription = stringResource(R.string.action_connections),
          tint = if (connectionCount > 0) NodeNumberGreen else AccentCyan,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text =
            if (connectionCount > 0) "${stringResource(R.string.action_connections)} ($connectionCount)"
            else stringResource(R.string.action_connections),
          style = MaterialTheme.typography.labelMedium,
          color = TextPrimary,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
        )
      }
    }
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

@Composable
fun VehicleConnectionsOverlay(
  vehicleParts: List<VehiclePart>,
  components: List<CircuitComponent>,
  connections: List<VehicleConnection>,
  onConnect: (fromComponentId: String, fromPortId: String, partId: String, inputId: String) -> Unit,
  onConnectTelemetry: (telemetrySource: VehicleTelemetrySource, fromPartId: String, toComponentId: String) -> Unit = { _, _, _ -> },
  onDisconnect: (connectionId: String) -> Unit,
  onClose: () -> Unit,
) {
  val connectableContents = remember(vehicleParts) { vehicleParts.filter { it.hasConnections } }
  val sourceOutputs = remember(components) { components.filter { it.type == ComponentType.SOURCE_OUTPUT } }
  val sourceInputs = remember(components) { components.filter { it.type == ComponentType.SOURCE_INPUT } }
  var activeTab by remember { mutableIntStateOf(0) } // 0 = Contents (2-col -> detail), 1 = Vehicle -> Source Input
  var selectedContentId by remember { mutableStateOf<String?>(null) }
  if (selectedContentId != null && connectableContents.none { it.id == selectedContentId }) {
    selectedContentId = null
  }
  var activePortSpecId by remember { mutableStateOf<String?>(null) }
  var selectedSourceInputId by remember(sourceInputs) { mutableStateOf(sourceInputs.firstOrNull()?.id) }
  if (selectedSourceInputId != null && sourceInputs.none { it.id == selectedSourceInputId }) {
    selectedSourceInputId = sourceInputs.firstOrNull()?.id
  }
  val componentsById = remember(components) { components.associateBy { it.id } }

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
          .widthIn(max = 740.dp)
          .fillMaxWidth()
          .heightIn(max = 370.dp)
          .clip(RoundedCornerShape(18.dp))
          .background(SurfacePanel)
          .border(1.dp, AccentCyan.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
          .clickable(enabled = false) {}
          .padding(14.dp)
          .testTag("connections_overlay"),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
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
          modifier = Modifier.weight(1f),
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

      // Direction tabs
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier =
            Modifier
              .weight(1f)
              .heightIn(min = 42.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(if (activeTab == 0) ModeAccentBuild.copy(alpha = 0.16f) else SurfaceCard)
              .border(
                1.dp,
                if (activeTab == 0) ModeAccentBuild else BorderSubtle,
                RoundedCornerShape(10.dp),
              )
              .clickable {
                activeTab = 0
              }
              .padding(horizontal = 12.dp, vertical = 6.dp)
              .testTag("conn_tab_logics_to_wheel"),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.Build,
            contentDescription = null,
            tint = if (activeTab == 0) ModeAccentBuild else TextSecondary,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = "Contents (${connectableContents.size})",
            style = MaterialTheme.typography.labelMedium,
            color = if (activeTab == 0) ModeAccentBuild else TextSecondary,
            fontWeight = FontWeight.Bold,
          )
        }
        Row(
          modifier =
            Modifier
              .weight(1f)
              .heightIn(min = 42.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(if (activeTab == 1) AccentCyan.copy(alpha = 0.16f) else SurfaceCard)
              .border(
                1.dp,
                if (activeTab == 1) AccentCyan else BorderSubtle,
                RoundedCornerShape(10.dp),
              )
              .clickable { activeTab = 1 }
              .padding(horizontal = 12.dp, vertical = 6.dp)
              .testTag("conn_tab_vehicle_to_logics"),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.Sensors,
            contentDescription = null,
            tint = if (activeTab == 1) AccentCyan else TextSecondary,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = "Source Inputs (${sourceInputs.size})",
            style = MaterialTheme.typography.labelMedium,
            color = if (activeTab == 1) AccentCyan else TextSecondary,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      if (activeTab == 0) {
        val selectedContent = connectableContents.find { it.id == selectedContentId }
        if (connectableContents.isEmpty()) {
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
              text = "No connectable Contents placed in Build yet.",
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary,
            )
          }
        } else if (selectedContent == null) {
          // 2-Column List of Contents
          Column(
            modifier =
              Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceCard)
                .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
                .padding(10.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            connectableContents.chunked(2).forEachIndexed { rowIdx, pair ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                pair.forEachIndexed { colIdx, part ->
                  val displayIdx = rowIdx * 2 + colIdx + 1
                  val tagStr = part.tag.ifBlank { "---" }
                  val sizeInt = part.width.toInt().coerceIn(1, 5)
                  val linkedCount =
                    connections.count {
                      it.direction == VehicleConnectionDirection.LOGICS_TO_VEHICLE &&
                        it.toVehiclePartId == part.id
                    }
                  val totalPorts = part.type.connectionPorts.size
                  Column(
                    modifier =
                      Modifier
                        .weight(1f)
                        .heightIn(min = 58.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SurfaceElevated.copy(alpha = 0.65f))
                        .border(
                          1.dp,
                          if (linkedCount > 0) NodeNumberGreen.copy(alpha = 0.7f) else BorderSubtle,
                          RoundedCornerShape(12.dp),
                        )
                        .clickable {
                          selectedContentId = part.id
                          activePortSpecId = part.type.connectionPorts.firstOrNull()?.id
                        }
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                        .testTag("conn_content_card_$displayIdx"),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text(
                        text = "${part.type.displayName} (${sizeInt}x$sizeInt)",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                      )
                      Text(
                        text = "#$tagStr",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = AccentCyan,
                        fontWeight = FontWeight.Bold,
                      )
                    }
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text(
                        text = "${part.type.connectionPorts.joinToString(" • ") { it.label }}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = "$linkedCount/$totalPorts",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontFamily = JetBrainsMonoFontFamily,
                        color = if (linkedCount > 0) NodeNumberGreen else TextMuted,
                        fontWeight = FontWeight.Bold,
                      )
                    }
                  }
                }
                if (pair.size == 1) {
                  Spacer(Modifier.weight(1f))
                }
              }
            }
          }
        } else {
          // Connection Selected UI:
          // Header: Content name | #Tag
          // Rows: Connection | Node (only eligible Source Outputs shown)
          val specs = selectedContent.type.connectionPorts
          val selectedSpec = specs.find { it.id == activePortSpecId } ?: specs.firstOrNull()
          val tagStr = selectedContent.tag.ifBlank { "---" }
          val contentSize = selectedContent.width.toInt().coerceIn(1, 5)
          val eligibleSourceOutputs =
            remember(sourceOutputs, selectedSpec, connections, selectedContent.id) {
              if (selectedSpec == null) {
                emptyList()
              } else {
                sourceOutputs.filter { srcOut ->
                  val bound = srcOut.runtime.vehicleBoundSignalType
                  val compatibleType = bound == null || bound == selectedSpec.signalType
                  val linkedHere =
                    connections.any {
                      it.direction == VehicleConnectionDirection.LOGICS_TO_VEHICLE &&
                        it.fromComponentId == srcOut.id &&
                        it.toVehiclePartId == selectedContent.id &&
                        it.toInputId == selectedSpec.id
                    }
                  compatibleType || linkedHere
                }
              }
            }

          Column(
            modifier =
              Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceCard)
                .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            // Content name | #Tag header with back chip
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
                      .heightIn(min = 36.dp)
                      .clip(RoundedCornerShape(8.dp))
                      .background(SurfaceElevated)
                      .border(1.dp, BorderSubtle, RoundedCornerShape(8.dp))
                      .clickable { selectedContentId = null }
                      .padding(horizontal = 10.dp, vertical = 6.dp)
                      .testTag("conn_back_to_contents"),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = "< List",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                  )
                }
                Text(
                  text = "${selectedContent.type.displayName} (${contentSize}x$contentSize)",
                  style = MaterialTheme.typography.titleSmall,
                  color = TextPrimary,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "|",
                  style = MaterialTheme.typography.titleSmall,
                  color = TextMuted,
                )
                Text(
                  text = "#$tagStr",
                  style = MaterialTheme.typography.titleSmall,
                  fontFamily = JetBrainsMonoFontFamily,
                  color = AccentCyan,
                  fontWeight = FontWeight.Bold,
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth().weight(1f),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              // Left column: Connection | Node slots on this Content
              Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                specs.forEach { spec ->
                  val isSel = selectedSpec?.id == spec.id
                  val existingConn =
                    connections.find {
                      it.direction == VehicleConnectionDirection.LOGICS_TO_VEHICLE &&
                        it.toVehiclePartId == selectedContent.id &&
                        it.toInputId == spec.id
                    }
                  val linkedSrc = existingConn?.let { componentsById[it.fromComponentId] }
                  val liveVal =
                    when (spec.id) {
                      "speed" -> GroundsPhysicsEngine.resolveWheelSpeedSignal(selectedContent, connections, componentsById)
                      "torque" -> GroundsPhysicsEngine.resolveWheelTorqueSignal(selectedContent, connections, componentsById)
                      else -> null
                    }
                  Column(
                    modifier =
                      Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSel) ModeAccentBuild.copy(alpha = 0.16f) else SurfaceElevated.copy(alpha = 0.55f))
                        .border(
                          1.dp,
                          if (isSel) ModeAccentBuild else BorderSubtle,
                          RoundedCornerShape(10.dp),
                        )
                        .clickable { activePortSpecId = spec.id }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("conn_port_${spec.id}"),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text(
                        text = "${spec.label} | ${spec.signalType.displayName}",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSel) ModeAccentBuild else TextPrimary,
                        fontWeight = FontWeight.Bold,
                      )
                      Text(
                        text =
                          if (liveVal != null) formatNumberClean(liveVal)
                          else "UNWIRED",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = if (liveVal != null) spec.signalType.color else TextMuted,
                      )
                    }
                    if (existingConn != null && linkedSrc != null) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Text(
                          text = "SRCOUT #${linkedSrc.connectionTag.ifBlank { "---" }}",
                          style = MaterialTheme.typography.labelSmall,
                          fontFamily = JetBrainsMonoFontFamily,
                          color = AccentCyan,
                          modifier = Modifier.weight(1f),
                        )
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
                      }
                    }
                  }
                }
              }

              // Right column: Eligible Source Output nodes ONLY (never unavailable/mismatched)
              Column(
                modifier =
                  Modifier
                    .weight(1.1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text =
                    if (selectedSpec != null) "Available Nodes (${selectedSpec.signalType.displayName})"
                    else "Available Nodes",
                  style = MaterialTheme.typography.labelSmall,
                  color = AccentCyan,
                  fontWeight = FontWeight.Bold,
                )
                if (eligibleSourceOutputs.isEmpty()) {
                  Text(
                    text = "No compatible Source Output placed in Logics.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    modifier = Modifier.padding(vertical = 8.dp),
                  )
                } else if (selectedSpec != null) {
                  eligibleSourceOutputs.forEach { srcComp ->
                    val boundType = srcComp.runtime.vehicleBoundSignalType
                    val outColor = boundType?.color ?: selectedSpec.signalType.color
                    val activeInput = srcComp.runtime.inputs["in"]
                    val isLinked =
                      connections.any {
                        it.direction == VehicleConnectionDirection.LOGICS_TO_VEHICLE &&
                          it.fromComponentId == srcComp.id &&
                          it.toVehiclePartId == selectedContent.id &&
                          it.toInputId == selectedSpec.id
                      }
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
                            onConnect(srcComp.id, "out", selectedContent.id, selectedSpec.id)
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
                              .background(outColor),
                        )
                        Column {
                          Text(
                            text = "SRCOUT #${srcComp.connectionTag.ifBlank { "---" }}",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                          )
                          Text(
                            text = "${(boundType ?: SignalType.UNIVERSAL).displayName} = ${activeInput?.formatShort() ?: "--"}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = outColor,
                          )
                        }
                      }
                      Spacer(Modifier.width(6.dp))
                      Text(
                        text = if (isLinked) "LINKED" else "BIND",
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
      } else {
        // Tab 1: Vehicle Telemetry -> Circuitry Source Input (only compatible feeds shown)
        if (sourceInputs.isEmpty()) {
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
              text = "No Source Input placed in Logics yet.",
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary,
            )
          }
        } else {
          Row(
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            // Left pane: Source Input receivers
            Column(
              modifier =
                Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(12.dp))
                  .background(SurfaceCard)
                  .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
                  .padding(10.dp)
                  .verticalScroll(rememberScrollState()),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = "Source Inputs (${sourceInputs.size})",
                style = MaterialTheme.typography.labelMedium,
                color = AccentCyan,
                fontWeight = FontWeight.Bold,
              )
              sourceInputs.forEachIndexed { idx, srcComp ->
                val isSel = srcComp.id == selectedSourceInputId
                val existingConn =
                  connections.find {
                    it.direction == VehicleConnectionDirection.VEHICLE_TO_LOGICS &&
                      it.toComponentId == srcComp.id &&
                      it.toPortId == "in"
                  }
                val liveOut = (srcComp.runtime.outputs["out"] ?: SignalValue.Unconnected).formatShort()
                val boundType = srcComp.runtime.vehicleBoundSignalType
                Column(
                  modifier =
                    Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(10.dp))
                      .background(if (isSel) AccentCyan.copy(alpha = 0.16f) else SurfaceElevated.copy(alpha = 0.55f))
                      .border(
                        1.dp,
                        if (isSel) AccentCyan else BorderSubtle,
                        RoundedCornerShape(10.dp),
                      )
                      .clickable { selectedSourceInputId = srcComp.id }
                      .padding(horizontal = 10.dp, vertical = 8.dp)
                      .testTag("conn_srcin_${idx + 1}"),
                  verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = "SRCIN #${srcComp.connectionTag.ifBlank { "---" }}",
                      style = MaterialTheme.typography.labelLarge,
                      fontFamily = JetBrainsMonoFontFamily,
                      color = if (isSel) AccentCyan else TextPrimary,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = boundType?.displayName ?: "UNI",
                      style = MaterialTheme.typography.labelSmall,
                      fontFamily = JetBrainsMonoFontFamily,
                      color = boundType?.color ?: TextMuted,
                    )
                  }
                  Text(
                    text = "OUT: $liveOut",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = if (existingConn != null) NodeNumberGreen else TextMuted,
                  )
                  if (existingConn != null) {
                    val srcLabel =
                      VehicleTelemetrySource.entries
                        .find { it.id == existingConn.fromTelemetryId }
                        ?.displayName
                        ?: existingConn.fromTelemetryId
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text(
                        text = srcLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = ModeAccentBuild,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                      )
                      IconButton(
                        onClick = { onDisconnect(existingConn.id) },
                        modifier = Modifier.size(48.dp).testTag("conn_srcin_unlink_${idx + 1}"),
                      ) {
                        Icon(
                          imageVector = Icons.Rounded.LinkOff,
                          contentDescription = "Disconnect Source Input",
                          tint = ErrorRed,
                          modifier = Modifier.size(16.dp),
                        )
                      }
                    }
                  }
                }
              }
            }

            // Right pane: Available Telemetry Feeds
            Column(
              modifier =
                Modifier
                  .weight(1.15f)
                  .clip(RoundedCornerShape(12.dp))
                  .background(SurfaceCard)
                  .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
                  .padding(10.dp)
                  .verticalScroll(rememberScrollState()),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = "Available Feeds",
                style = MaterialTheme.typography.labelMedium,
                color = ModeAccentBuild,
                fontWeight = FontWeight.Bold,
              )
              val targetSrcIn = sourceInputs.find { it.id == selectedSourceInputId }
              val vehicleFeeds =
                buildList {
                  add(VehicleTelemetrySource.VEHICLE_VX to "")
                  add(VehicleTelemetrySource.VEHICLE_X to "")
                  add(VehicleTelemetrySource.VEHICLE_Y to "")
                  add(VehicleTelemetrySource.VEHICLE_POS to "")
                  connectableContents.filter { it.type == VehiclePartType.WHEEL_2X2 }.forEach { w ->
                    add(VehicleTelemetrySource.WHEEL_SPEED to w.id)
                  }
                }
              vehicleFeeds.forEachIndexed { feedIdx, (telemetry, partId) ->
                val isLinked =
                  targetSrcIn != null &&
                    connections.any {
                      it.direction == VehicleConnectionDirection.VEHICLE_TO_LOGICS &&
                        it.toComponentId == targetSrcIn.id &&
                        it.fromTelemetryId == telemetry.id &&
                        it.fromVehiclePartId == partId
                    }
                val label =
                  if (telemetry == VehicleTelemetrySource.WHEEL_SPEED) {
                    val part = connectableContents.find { it.id == partId }
                    "Wheel #${part?.tag?.ifBlank { "---" } ?: "---"} Speed"
                  } else {
                    telemetry.displayName
                  }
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
                      .clickable(enabled = targetSrcIn != null) {
                        if (targetSrcIn != null) {
                          onConnectTelemetry(telemetry, partId, targetSrcIn.id)
                        }
                      }
                      .padding(horizontal = 10.dp, vertical = 6.dp)
                      .testTag("conn_telemetry_${feedIdx}"),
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
                          .background(telemetry.signalType.color),
                    )
                    Text(
                      text = label,
                      style = MaterialTheme.typography.labelMedium,
                      color = TextPrimary,
                      modifier = Modifier.weight(1f),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  Spacer(Modifier.width(6.dp))
                  Text(
                    text = if (isLinked) "LINKED" else "BIND",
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
