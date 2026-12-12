package com.example.circuit.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Monitor
import androidx.compose.material.icons.rounded.TouchApp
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.circuit.data.ManualEntry
import com.example.circuit.data.ManualGraphKind
import com.example.circuit.data.ManualRepository
import com.example.circuit.model.ComponentCategory
import com.example.circuit.model.ComponentType
import com.example.circuit.model.NodeDirection
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.BorderActive
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.GridMajor
import com.example.ui.theme.GridMinor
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
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.round

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ManualBookOverlay(
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var selectedCategory by remember { mutableStateOf(ComponentCategory.DISPLAYS) }
  var highlightedType by remember { mutableStateOf<ComponentType?>(null) }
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
    // Top Bar of Manual Book: Title + Close button + Categories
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
              if (openedType != null) {
                "${openedType!!.category.displayName} • Computation & Graph"
              } else {
                "Select a category, then double-tap a component"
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
        val isSelected = category == selectedCategory && openedType == null ||
          (openedType != null && openedType?.category == category)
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
                selectedCategory = category
                openedType = null
                highlightedType = null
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
            text = category.displayName,
            style = MaterialTheme.typography.titleSmall,
            color = if (isSelected) accent else TextSecondary,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
          )
        }
      }
    }

    Spacer(Modifier.height(8.dp))

    val currentDetail = openedType
    if (currentDetail == null) {
      val items = remember(selectedCategory) {
        ComponentType.entries.filter { it.category == selectedCategory }
      }
      val accent = categoryAccent(selectedCategory)

      if (highlightedType != null && highlightedType?.category == selectedCategory) {
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 4.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(SurfacePanel)
              .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
              .padding(horizontal = 12.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "${highlightedType!!.displayName} — Double-tap card to open examples",
            style = MaterialTheme.typography.labelMedium,
            color = accent,
          )
        }
      }

      LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 152.dp),
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(items, key = { it.name }) { type ->
          val isHighlighted = type == highlightedType
          Column(
            modifier =
              Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(if (isHighlighted) accent.copy(alpha = 0.14f) else SurfacePanel)
                .border(
                  width = if (isHighlighted) 1.5.dp else 1.dp,
                  color = if (isHighlighted) accent else BorderSubtle,
                  shape = RoundedCornerShape(14.dp),
                )
                .combinedClickable(
                  onClick = { highlightedType = type },
                  onDoubleClick = {
                    highlightedType = type
                    openedType = type
                  },
                )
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
                Box(
                  modifier =
                    Modifier
                      .size(7.dp)
                      .clip(CircleShape)
                      .background(if (isInput) port.signalType.color else AmoledBlack)
                      .border(1.2.dp, port.signalType.color, CircleShape),
                )
              }
              Spacer(Modifier.weight(1f))
              Text(
                text = "2x tap",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
              )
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
    // Overview & Ports Card
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(14.dp))
          .background(SurfacePanel)
          .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
          .padding(14.dp),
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
        text = entry.formula,
        style = MaterialTheme.typography.bodyMedium,
        color = TextPrimary,
      )
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        entry.type.ports.forEach { port ->
          val isInput = port.direction == NodeDirection.INPUT
          Row(
            modifier =
              Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(SurfaceCard)
                .padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier =
                Modifier
                  .size(8.dp)
                  .clip(CircleShape)
                  .background(if (isInput) port.signalType.color else AmoledBlack)
                  .border(1.5.dp, port.signalType.color, CircleShape),
            )
            Text(
              text = "${port.label}: ${if (isInput) "In" else "Out"} (${port.signalType.displayName})",
              style = MaterialTheme.typography.labelSmall,
              color = TextSecondary,
            )
          }
        }
      }
    }

    // Example 1: Computation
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
        text = "1. Computation Examples",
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
            modifier = Modifier.weight(1f),
          )
          Text(
            text = "→  ${row.output}",
            style = MaterialTheme.typography.labelMedium,
            fontFamily = JetBrainsMonoFontFamily,
            color = TextPrimary,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }

    // Example 2: Visual Graph
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(14.dp))
          .background(SurfacePanel)
          .border(1.dp, AccentCyan.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
          .padding(14.dp)
          .testTag("manual_graph_card"),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = "2. Visual Graph",
        style = MaterialTheme.typography.titleSmall,
        color = AccentCyan,
        fontWeight = FontWeight.Bold,
      )
      ManualVisualGraphCanvas(
        type = entry.type,
        graphKind = entry.graphKind,
        modifier =
          Modifier
            .fillMaxWidth()
            .height(175.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(AmoledBlack)
            .border(1.dp, GridMajor, RoundedCornerShape(10.dp)),
      )
      Text(
        text = entry.graphCaption,
        style = MaterialTheme.typography.labelSmall,
        color = TextSecondary,
      )
    }

    // Very Good Example / Future Use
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
        text = "Future Use: ${entry.futureUseTitle}",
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
private fun ManualVisualGraphCanvas(
  type: ComponentType,
  graphKind: ManualGraphKind,
  modifier: Modifier = Modifier,
) {
  val textMeasurer = rememberTextMeasurer()

  Canvas(modifier = modifier) {
    val padL = 34f
    val padR = 16f
    val padT = 18f
    val padB = 26f
    val w = (size.width - padL - padR).coerceAtLeast(10f)
    val h = (size.height - padT - padB).coerceAtLeast(10f)

    // Background subtle grid
    for (i in 0..4) {
      val gx = padL + w * (i / 4f)
      val gy = padT + h * (i / 4f)
      drawLine(GridMinor, Offset(gx, padT), Offset(gx, padT + h), strokeWidth = 1f)
      drawLine(GridMinor, Offset(padL, gy), Offset(padL + w, gy), strokeWidth = 1f)
    }

    when (graphKind) {
      ManualGraphKind.MATH_CURVE -> {
        val xMin = -4f
        val xMax = 4f
        val yMin = -6f
        val yMax = 10f
        fun toX(x: Float) = padL + ((x - xMin) / (xMax - xMin)) * w
        fun toY(y: Float) = padT + h - ((y.coerceIn(yMin, yMax) - yMin) / (yMax - yMin)) * h

        // Axes
        drawLine(BorderActive, Offset(padL, toY(0f)), Offset(padL + w, toY(0f)), strokeWidth = 1.5f)
        drawLine(BorderActive, Offset(toX(0f), padT), Offset(toX(0f), padT + h), strokeWidth = 1.5f)

        val steps = 80
        val path = Path()
        var started = false
        for (i in 0..steps) {
          val x = xMin + (xMax - xMin) * (i / steps.toFloat())
          val y = evalMathPlot(type, x)
          if (y == null || y.isNaN() || y.isInfinite()) {
            started = false
            continue
          }
          val pt = Offset(toX(x), toY(y))
          if (!started) {
            path.moveTo(pt.x, pt.y)
            started = true
          } else {
            path.lineTo(pt.x, pt.y)
          }
        }
        drawPath(path, NodeNumberGreen, style = Stroke(width = 3f, cap = StrokeCap.Round))

        // Highlight integer points
        for (xi in -3..3) {
          val y = evalMathPlot(type, xi.toFloat()) ?: continue
          if (y in yMin..yMax) {
            drawCircle(NodeNumberGreen, radius = 4.5f, center = Offset(toX(xi.toFloat()), toY(y)))
          }
        }

        val labelStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, color = TextMuted)
        drawText(textMeasurer.measure("-4", labelStyle), topLeft = Offset(padL, padT + h + 4f))
        drawText(textMeasurer.measure("0", labelStyle), topLeft = Offset(toX(0f) - 4f, padT + h + 4f))
        drawText(textMeasurer.measure("+4", labelStyle), topLeft = Offset(padL + w - 16f, padT + h + 4f))
      }

      ManualGraphKind.THRESHOLD_COMPARE -> {
        val xMin = 0f
        val xMax = 6f
        val bVal = 3f
        fun toX(x: Float) = padL + ((x - xMin) / (xMax - xMin)) * w
        val midY = padT + h * 0.55f
        val highY = padT + h * 0.20f
        val lowY = padT + h * 0.80f

        // Threshold marker B = 3
        drawLine(
          color = AccentCyan.copy(alpha = 0.6f),
          start = Offset(toX(bVal), padT),
          end = Offset(toX(bVal), padT + h),
          strokeWidth = 1.5f,
          pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
        )

        val steps = 60
        var prevPt: Offset? = null
        for (i in 0..steps) {
          val a = xMin + (xMax - xMin) * (i / steps.toFloat())
          val cond =
            when (type) {
              ComponentType.EQUAL -> abs(a - bVal) < 0.12f
              ComponentType.GREATER_THAN -> a > bVal + 0.05f
              ComponentType.LESS_THAN -> a < bVal - 0.05f
              ComponentType.GREATER_OR_EQUAL -> a >= bVal - 0.05f
              ComponentType.LESS_OR_EQUAL -> a <= bVal + 0.05f
              else -> false
            }
          val pt = Offset(toX(a), if (cond) highY else lowY)
          prevPt?.let { p ->
            drawLine(NodeBoolOrange, p, pt, strokeWidth = 3f, cap = StrokeCap.Round)
          }
          prevPt = pt
        }

        val labelStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, color = TextSecondary)
        drawText(textMeasurer.measure("T", labelStyle), topLeft = Offset(8f, highY - 7f))
        drawText(textMeasurer.measure("F", labelStyle), topLeft = Offset(8f, lowY - 7f))
        drawText(textMeasurer.measure("B=3", labelStyle.copy(color = AccentCyan)), topLeft = Offset(toX(bVal) - 10f, midY - 22f))
        drawText(textMeasurer.measure("A: 0..6", labelStyle.copy(color = TextMuted)), topLeft = Offset(padL + w - 46f, padT + h + 4f))
      }

      ManualGraphKind.LOGIC_WAVEFORM -> {
        val labelStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, color = TextSecondary)
        val seqA = listOf(0, 1, 1, 0, 1, 0)
        val seqB = listOf(0, 0, 1, 1, 0, 0)
        val seqOut =
          when (type) {
            ComponentType.AND -> seqA.zip(seqB) { a, b -> if (a == 1 && b == 1) 1 else 0 }
            ComponentType.OR -> seqA.zip(seqB) { a, b -> if (a == 1 || b == 1) 1 else 0 }
            ComponentType.NAND -> seqA.zip(seqB) { a, b -> if (!(a == 1 && b == 1)) 1 else 0 }
            ComponentType.NOR -> seqA.zip(seqB) { a, b -> if (!(a == 1 || b == 1)) 1 else 0 }
            ComponentType.NOT -> seqA.map { a -> if (a == 0) 1 else 0 }
            ComponentType.XOR -> seqA.zip(seqB) { a, b -> if (a != b) 1 else 0 }
            ComponentType.XNOR -> seqA.zip(seqB) { a, b -> if (a == b) 1 else 0 }
            ComponentType.SIGNAL_EDGE -> listOf(0, 1, 0, 0, 1, 0)
            ComponentType.COUNTER -> listOf(0, 1, 2, 2, 3, 0)
            ComponentType.DUAL_BUTTON -> seqB
            else -> seqA
          }

        val showB = type.ports.count { it.direction == NodeDirection.INPUT } >= 2 || type == ComponentType.DUAL_BUTTON
        val rows =
          if (showB) {
            listOf(
              Triple(if (type == ComponentType.COUNTER) "+1" else "A", seqA, AccentCyan),
              Triple(if (type == ComponentType.COUNTER) "Rst" else "B", if (type == ComponentType.COUNTER) listOf(0, 0, 0, 0, 0, 1) else seqB, TextSecondary),
              Triple("Out", seqOut, NodeBoolOrange),
            )
          } else {
            listOf(
              Triple("In", seqA, AccentCyan),
              Triple("Out", seqOut, NodeBoolOrange),
            )
          }

        val rowHeight = h / rows.size.toFloat()
        val segW = w / seqA.size.toFloat()
        rows.forEachIndexed { rowIndex, (rowName, values, color) ->
          val baseTop = padT + rowIndex * rowHeight + rowHeight * 0.18f
          val rowSpan = rowHeight * 0.64f
          val maxVal = values.maxOrNull()?.coerceAtLeast(1) ?: 1

          drawText(textMeasurer.measure(rowName, labelStyle), topLeft = Offset(6f, baseTop + rowSpan * 0.25f))

          val path = Path()
          values.forEachIndexed { idx, v ->
            val x0 = padL + idx * segW
            val x1 = padL + (idx + 1) * segW
            val y = baseTop + rowSpan * (1f - v.toFloat() / maxVal.toFloat())
            if (idx == 0) {
              path.moveTo(x0, y)
            } else {
              path.lineTo(x0, y)
            }
            path.lineTo(x1, y)
          }
          drawPath(path, color, style = Stroke(width = 2.6f, cap = StrokeCap.Square))
        }
      }

      ManualGraphKind.DISPLAY_MATRIX -> {
        if (type == ComponentType.SCREEN_8X8) {
          val side = minOf(w, h) * 0.88f
          val left = padL + (w - side) / 2f
          val top = padT + (h - side) / 2f
          val cell = side / 8f
          val litDemo = setOf(1 to 1, 2 to 1, 2 to 2, 3 to 2, 3 to 3, 4 to 3, 5 to 3, 5 to 4)
          for (py in 0 until 8) {
            for (px in 0 until 8) {
              if (litDemo.contains(px to py)) {
                drawRect(
                  color = NodeUniversalWhite,
                  topLeft = Offset(left + px * cell, top + py * cell),
                  size = Size(cell, cell),
                )
              }
            }
          }
          for (i in 0..8) {
            drawLine(GridMajor, Offset(left + i * cell, top), Offset(left + i * cell, top + side), 0.9f)
            drawLine(GridMajor, Offset(left, top + i * cell), Offset(left + side, top + i * cell), 0.9f)
          }
          val labelStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, color = NodeNumberGreen)
          drawText(textMeasurer.measure("X:0..7 ->", labelStyle), topLeft = Offset(left, top + side + 4f))
          drawText(textMeasurer.measure("Y", labelStyle), topLeft = Offset(left - 16f, top))
        } else {
          val boxW = w * 0.40f
          val boxH = h * 0.56f
          val leftBox = Offset(padL + 8f, padT + h * 0.22f)
          val rightBox = Offset(padL + w - boxW - 8f, padT + h * 0.22f)

          drawRect(SurfacePanel, leftBox, Size(boxW, boxH))
          drawRect(NodeUniversalWhite, leftBox, Size(boxW, boxH), style = Stroke(1.5f))
          drawRect(AmoledBlack, rightBox, Size(boxW, boxH))
          drawRect(AccentCyan, rightBox, Size(boxW, boxH), style = Stroke(1.5f))

          drawLine(
            color = NodeBoolOrange,
            start = Offset(leftBox.x + boxW, leftBox.y + boxH / 2f),
            end = Offset(rightBox.x, rightBox.y + boxH / 2f),
            strokeWidth = 2.5f,
          )
          val s = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = TextPrimary)
          drawText(textMeasurer.measure("Signal", s), topLeft = Offset(leftBox.x + 12f, leftBox.y + boxH * 0.35f))
          drawText(textMeasurer.measure("TRUE", s.copy(color = NodeBoolOrange)), topLeft = Offset(rightBox.x + 16f, rightBox.y + boxH * 0.35f))
        }
      }
    }
  }
}

private fun evalMathPlot(type: ComponentType, x: Float): Float? =
  when (type) {
    ComponentType.ADD -> x + 2f
    ComponentType.SUBTRACT -> x - 2f
    ComponentType.MULTIPLY -> x * 2f
    ComponentType.DIVIDE -> if (abs(x) < 0.2f) null else 6f / x
    ComponentType.MODULO -> ((x % 3f) + 3f) % 3f
    ComponentType.POWER -> x.pow(2)
    ComponentType.ABSOLUTE -> abs(x)
    ComponentType.NEGATE -> -x
    ComponentType.ROUND -> round(x)
    ComponentType.FLOOR -> floor(x)
    ComponentType.CEILING -> ceil(x)
    ComponentType.MIN -> minOf(x, 2f)
    ComponentType.MAX -> maxOf(x, 0f)
    else -> x
  }

private fun categoryAccent(category: ComponentCategory): Color =
  when (category) {
    ComponentCategory.DISPLAYS -> NodeUniversalWhite
    ComponentCategory.MATH -> NodeNumberGreen
    ComponentCategory.GATES -> NodeBoolOrange
    ComponentCategory.CONTROL -> AccentCyan
  }

private fun categoryIcon(category: ComponentCategory) =
  when (category) {
    ComponentCategory.DISPLAYS -> Icons.Rounded.Monitor
    ComponentCategory.MATH -> Icons.Rounded.Calculate
    ComponentCategory.GATES -> Icons.Rounded.Memory
    ComponentCategory.CONTROL -> Icons.Rounded.TouchApp
  }
