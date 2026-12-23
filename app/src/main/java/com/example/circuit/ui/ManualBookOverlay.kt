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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Monitor
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SdCard
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Widgets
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.circuit.data.ManualEntry
import com.example.circuit.data.ManualRepository
import com.example.circuit.model.ComponentCategory
import com.example.circuit.model.ComponentType
import com.example.circuit.model.NodeDirection
import com.example.circuit.model.SignalType
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentMemoryTeal
import com.example.ui.theme.ActionCancelGray
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.BorderSubtle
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

@Composable
fun ManualBookOverlay(
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var selectedCategory by remember { mutableStateOf<ComponentCategory?>(ComponentCategory.DISPLAYS) }
  var isShortenedIoSelected by remember { mutableStateOf(false) }
  var openedType by remember { mutableStateOf<ComponentType?>(null) }

  BackHandler {
    if (openedType != null) {
      openedType = null
    } else {
      onClose()
    }
  }

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .background(AmoledBlack)
        .statusBarsPadding()
        .navigationBarsPadding()
        .testTag("manual_book_screen"),
  ) {
    // Top Bar of Manual Book: Title + Close button
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (openedType != null) {
          IconButton(
            onClick = { openedType = null },
            modifier = Modifier.size(48.dp).testTag("manual_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = "Back to components",
              tint = TextPrimary,
            )
          }
        } else {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
            contentDescription = null,
            tint = AccentCyan,
            modifier = Modifier.size(22.dp),
          )
        }
        Column {
          Text(
            text = openedType?.displayName ?: "Manual Book",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text =
              when {
                openedType != null -> "${openedType!!.category.displayName} • Explanation & Computation"
                isShortenedIoSelected -> "Shortened Inputs / Outputs Reference Key"
                else -> "Select a category, then tap a component"
              },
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
            .testTag("manual_close_button"),
      ) {
        Icon(Icons.Rounded.Close, contentDescription = "Close Manual", tint = TextPrimary)
      }
    }

    // Categories bar at top of the Manual Book
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = 14.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      ComponentCategory.entries.forEach { category ->
        val isSelected =
          !isShortenedIoSelected &&
            ((category == selectedCategory && openedType == null) ||
              (openedType != null && openedType?.category == category))
        val accent = categoryAccent(category)
        val icon = categoryIcon(category)

        Row(
          modifier =
            Modifier
              .height(44.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(if (isSelected) accent.copy(alpha = 0.16f) else SurfacePanel)
              .border(
                width = 1.dp,
                color = if (isSelected) accent else BorderSubtle,
                shape = RoundedCornerShape(12.dp),
              )
              .clickable {
                isShortenedIoSelected = false
                selectedCategory = category
                openedType = null
              }
              .padding(horizontal = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = icon,
            contentDescription = category.displayName,
            tint = if (isSelected) accent else TextSecondary,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = if (category.isUpcoming) "${category.displayName} (Soon)" else category.displayName,
            style = MaterialTheme.typography.titleSmall,
            color = if (isSelected) accent else if (category.isUpcoming) TextMuted else TextSecondary,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
          )
        }
      }

      // Shortened Inputs/Outputs Reference Category
      Row(
        modifier =
          Modifier
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isShortenedIoSelected) AccentCyan.copy(alpha = 0.16f) else SurfacePanel)
            .border(
              width = 1.dp,
              color = if (isShortenedIoSelected) AccentCyan else BorderSubtle,
              shape = RoundedCornerShape(12.dp),
            )
            .clickable {
              isShortenedIoSelected = true
              openedType = null
            }
            .padding(horizontal = 14.dp)
            .testTag("manual_category_shortened_io"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Label,
          contentDescription = "Shortened Inputs/Outputs",
          tint = if (isShortenedIoSelected) AccentCyan else TextSecondary,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = "Shortened I/O",
          style = MaterialTheme.typography.titleSmall,
          color = if (isShortenedIoSelected) AccentCyan else TextSecondary,
          fontWeight = if (isShortenedIoSelected) FontWeight.SemiBold else FontWeight.Medium,
        )
      }
    }

    Spacer(Modifier.height(8.dp))

    val currentDetail = openedType
    if (isShortenedIoSelected) {
      ShortenedIoGlossaryView()
    } else if (currentDetail == null) {
      val cat = selectedCategory ?: ComponentCategory.DISPLAYS
      if (cat.isUpcoming) {
        UpcomingManualCategoryView(category = cat)
      } else {
        val items = remember(cat) {
          ComponentType.entries.filter { it.category == cat }
        }
        val accent = categoryAccent(cat)

      LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 152.dp),
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(items, key = { it.name }) { type ->
          Column(
            modifier =
              Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(SurfacePanel)
                .border(
                  width = 1.dp,
                  color = BorderSubtle,
                  shape = RoundedCornerShape(14.dp),
                )
                .clickable { openedType = type }
                .padding(12.dp)
                .testTag("manual_item_${type.name.lowercase()}"),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = type.shortLabel,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = JetBrainsMonoFontFamily,
                color = accent,
                fontWeight = FontWeight.Bold,
              )
              type.miniCategory?.let { mini ->
                Text(
                  text = "($mini)",
                  style = MaterialTheme.typography.labelSmall,
                  color = TextMuted,
                )
              }
            }
            Text(
              text = type.displayName,
              style = MaterialTheme.typography.titleSmall,
              color = TextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = type.description,
              style = MaterialTheme.typography.labelSmall,
              color = TextSecondary,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
            Row(
              horizontalArrangement = Arrangement.spacedBy(5.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              type.ports.forEach { port ->
                val isInput = port.direction == NodeDirection.INPUT
                val isVehicleOnly = port.vehicleConnectionOnly
                val isRainbow = port.signalType == SignalType.RGB && !isVehicleOnly
                val isDualRgbHex = port.extraAcceptedTypes.contains(SignalType.RGB) && !isVehicleOnly
                val dotColor = if (isVehicleOnly) ActionCancelGray else port.signalType.color
                val dotMod =
                  when {
                    isRainbow -> {
                      val rainbowBrush = Brush.linearGradient(RainbowColors)
                      Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(
                          if (isInput) rainbowBrush else Brush.linearGradient(listOf(AmoledBlack, AmoledBlack)),
                        )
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
              Spacer(Modifier.weight(1f))
              Text(
                text = "Tap",
                style = MaterialTheme.typography.labelSmall,
                color = accent,
              )
            }
          }
        }
      }
      }
    } else {
      val entry = remember(currentDetail) { ManualRepository.getEntry(currentDetail) }
      ManualDetailView(entry = entry)
    }
  }
}

@Composable
private fun ManualDetailView(entry: ManualEntry) {
  val accent = categoryAccent(entry.type.category)
  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 14.dp, vertical = 6.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // 1. Small Explanation & Ports Card
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(14.dp))
          .background(SurfacePanel)
          .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
          .padding(14.dp)
          .testTag("manual_explanation_card"),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = entry.type.shortLabel,
          style = MaterialTheme.typography.titleMedium,
          fontFamily = JetBrainsMonoFontFamily,
          color = accent,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = entry.type.miniCategory?.let { "${entry.type.category.displayName} • ($it)" }
            ?: entry.type.category.displayName,
          style = MaterialTheme.typography.labelMedium,
          color = TextMuted,
        )
      }
      Text(
        text = entry.explanation,
        style = MaterialTheme.typography.bodyMedium,
        color = TextPrimary,
      )
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(AmoledBlack)
            .border(1.dp, BorderSubtle, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
      ) {
        Text(
          text = entry.formula,
          style = MaterialTheme.typography.labelMedium,
          fontFamily = JetBrainsMonoFontFamily,
          color = accent,
        )
      }
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        entry.type.ports.forEach { port ->
          val isInput = port.direction == NodeDirection.INPUT
          val isVehicleOnly = port.vehicleConnectionOnly
          val isRainbow = port.signalType == SignalType.RGB && !isVehicleOnly
          val isDualRgbHex = port.extraAcceptedTypes.contains(SignalType.RGB) && !isVehicleOnly
          val dotColor = if (isVehicleOnly) ActionCancelGray else port.signalType.color
          val dotMod =
            when {
              isRainbow -> {
                val rainbowBrush = Brush.linearGradient(RainbowColors)
                Modifier
                  .size(8.dp)
                  .clip(CircleShape)
                  .background(
                    if (isInput) rainbowBrush else Brush.linearGradient(listOf(AmoledBlack, AmoledBlack)),
                  )
                  .border(1.5.dp, rainbowBrush, CircleShape)
              }
              isDualRgbHex -> {
                Modifier
                  .size(8.dp)
                  .clip(CircleShape)
                  .background(if (isInput) NodeHexOrange else AmoledBlack)
                  .border(1.6.dp, Brush.linearGradient(RainbowColors), CircleShape)
              }
              else -> {
                Modifier
                  .size(8.dp)
                  .clip(CircleShape)
                  .background(if (isInput) dotColor else AmoledBlack)
                  .border(1.5.dp, dotColor, CircleShape)
              }
            }
          val typeDesc =
            when {
              isVehicleOnly -> "Vehicle Connection (Grayed • No wires)"
              isDualRgbHex -> "Rgb/Hx"
              else -> port.signalType.displayName
            }
          Row(
            modifier =
              Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(SurfaceCard)
                .padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(modifier = dotMod)
            Text(
              text = "${port.label}: ${if (isInput) "In" else "Out"} ($typeDesc)",
              style = MaterialTheme.typography.labelSmall,
              color = if (isVehicleOnly) TextMuted else TextSecondary,
            )
          }
        }
      }
    }

    // 2. Computation Examples
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(14.dp))
          .background(SurfacePanel)
          .border(1.dp, NodeNumberGreen.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
          .padding(14.dp)
          .testTag("manual_computation_card"),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = "Computation Examples",
        style = MaterialTheme.typography.titleSmall,
        color = NodeNumberGreen,
        fontWeight = FontWeight.Bold,
      )
      entry.computations.forEach { row ->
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
            text = row.inputs,
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
          )
          Text(
            text = "->  ${row.output}",
            style = MaterialTheme.typography.labelMedium,
            fontFamily = JetBrainsMonoFontFamily,
            color = TextPrimary,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }

    // 3. Future Use Example
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(14.dp))
          .background(SurfaceElevated.copy(alpha = 0.7f))
          .border(1.dp, NodeBoolOrange.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
          .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Text(
        text = "Example Use: ${entry.futureUseTitle}",
        style = MaterialTheme.typography.titleSmall,
        color = NodeBoolOrange,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = entry.futureUseRecipe,
        style = MaterialTheme.typography.bodyMedium,
        color = TextPrimary,
      )
    }

    Spacer(Modifier.height(14.dp))
  }
}

@Composable
private fun ShortenedIoGlossaryView() {
  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 14.dp, vertical = 6.dp)
        .testTag("manual_shortened_io_view"),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(14.dp))
          .background(SurfacePanel)
          .border(1.dp, AccentCyan.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
          .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = "Shortened Inputs / Outputs",
        style = MaterialTheme.typography.titleSmall,
        color = AccentCyan,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = "Reference guide for all compact node labels used across Circuitry components.",
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary,
      )
    }

    // Vehicle Connection visual guide card
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(14.dp))
          .background(SurfacePanel)
          .border(1.dp, ActionCancelGray.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
          .padding(14.dp)
          .testTag("manual_vehicle_connection_card"),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier
              .size(12.dp)
              .clip(CircleShape)
              .background(ActionCancelGray.copy(alpha = 0.72f))
              .border(1.5.dp, TextMuted, CircleShape),
        )
        Text(
          text = "Vehicle Connection",
          style = MaterialTheme.typography.titleSmall,
          color = TextPrimary,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "NO WIRES • GRAYED NODE",
          style = MaterialTheme.typography.labelSmall,
          fontFamily = JetBrainsMonoFontFamily,
          color = TextMuted,
        )
      }
      Text(
        text = "Shows no regular Circuitry wires or canvas wire drag preview — instead the node appears grayed out on Source Input / Source Output and binds inside Connections between your Vehicle and Logics.",
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary,
      )
    }

    ManualRepository.shortenedIoGlossary.forEach { item ->
      val badgeColor =
        when (item.symbol) {
          "Str", "Srcstr" -> NodeStringAmber
          "Num", "Ind" -> NodeNumberGreen
          "Bool" -> NodeBoolOrange
          "Uni" -> NodeUniversalWhite
          "Vec2" -> NodeVectorPurple
          "Rgb", "RGB" -> NodeRgbCyan
          "Hx", "Hex" -> NodeHexOrange
          "Veh" -> ActionCancelGray
          else -> AccentCyan
        }
      val isRainbowBadge = item.symbol == "Rgb" || item.symbol == "RGB"
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfacePanel)
            .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
            .padding(12.dp),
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
            val badgeBorderMod =
              if (isRainbowBadge) {
                Modifier.border(1.2.dp, Brush.linearGradient(RainbowColors), RoundedCornerShape(6.dp))
              } else {
                Modifier.border(1.dp, badgeColor.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
              }
            Box(
              modifier =
                Modifier
                  .clip(RoundedCornerShape(6.dp))
                  .background(badgeColor.copy(alpha = 0.16f))
                  .then(badgeBorderMod)
                  .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
              Text(
                text = item.symbol,
                style = MaterialTheme.typography.labelMedium,
                fontFamily = JetBrainsMonoFontFamily,
                color = badgeColor,
                fontWeight = FontWeight.Bold,
              )
            }
            Text(
              text = item.meaning,
              style = MaterialTheme.typography.titleSmall,
              color = TextPrimary,
              fontWeight = FontWeight.SemiBold,
            )
          }
          Text(
            text = item.example,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = JetBrainsMonoFontFamily,
            color = badgeColor,
          )
        }
        Text(
          text = item.detail,
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary,
        )
      }
    }
    Spacer(Modifier.height(14.dp))
  }
}

@Composable
private fun UpcomingManualCategoryView(category: ComponentCategory) {
  val accent = categoryAccent(category)
  val description =
    when (category) {
      ComponentCategory.VECTOR2 ->
        "2D Cartesian coordinate components (X, Y) for combining, splitting, distance math, and plane plotting — arriving in a future update."
      ComponentCategory.SENSORS ->
        "Environmental and proximity detection sensors for reactive Cartesian plane circuits — arriving in a future update."
      else -> "Upcoming category."
    }
  Box(
    modifier = Modifier.fillMaxSize().padding(18.dp),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .background(SurfacePanel)
          .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
          .padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = "${category.displayName} • Upcomer Category",
        style = MaterialTheme.typography.titleMedium,
        color = accent,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = description,
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
      )
    }
  }
}

private fun categoryAccent(category: ComponentCategory): Color =
  when (category) {
    ComponentCategory.DISPLAYS -> NodeUniversalWhite
    ComponentCategory.MATH -> NodeNumberGreen
    ComponentCategory.GATES -> NodeBoolOrange
    ComponentCategory.CONTROL -> AccentCyan
    ComponentCategory.STRING -> NodeStringAmber
    ComponentCategory.MEMORY -> AccentMemoryTeal
    ComponentCategory.COLOR -> NodeHexOrange
    ComponentCategory.VECTOR2 -> NodeVectorPurple
    ComponentCategory.SENSORS -> NodeNumberGreen
    ComponentCategory.UI -> AccentCyan
  }

private fun categoryIcon(category: ComponentCategory) =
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
