package com.example.circuit.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.circuit.model.formatNumberClean
import com.example.circuit.model.roundMax3Decimals
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NodeNumberGreen
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

fun stepValChangerDown(currentStep: Double): Double {
  val normalized = roundMax3Decimals(currentStep)
  val scaled = roundMax3Decimals(normalized / 10.0)
  return if (scaled < 0.001) 0.001 else scaled
}

fun stepValChangerUp(currentStep: Double): Double {
  val normalized = roundMax3Decimals(currentStep).coerceAtLeast(0.001)
  val scaled = roundMax3Decimals(normalized * 10.0)
  return scaled.coerceAtMost(1000.0)
}

fun clampValChangerStep(raw: Double): Double {
  if (raw.isNaN() || raw.isInfinite()) return 1.0
  return roundMax3Decimals(kotlin.math.abs(raw)).coerceIn(0.001, 1000.0)
}

/**
 * Uniform two-tier control:
 * - Top tier ("Val Changer"): step size selector (+ multiplies by 10, - divides by 10, min 0.001 = 3 decimals).
 * - Bottom tier (Value Changer): adds/subtracts the Val Changer step to/from the target value.
 */
@Composable
fun ConnectedValueChanger(
  label: String,
  value: Double,
  onValueChanged: (Double) -> Unit,
  testTagPrefix: String,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
  accentColor: Color = NodeNumberGreen,
  stateKey: Any? = value,
  initialStep: Double = 1.0,
) {
  var stepAmount by rememberSaveable(testTagPrefix) { mutableDoubleStateOf(initialStep) }
  var stepText by remember(testTagPrefix, stepAmount) {
    mutableStateOf(formatNumberClean(stepAmount))
  }
  var valueText by remember(stateKey, value) {
    mutableStateOf(formatNumberClean(value))
  }

  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp)),
  ) {
    // Connected Top Tier: Small "Val Changer" bar
    ValChangerTopBar(
      stepAmount = stepAmount,
      stepText = stepText,
      testTagPrefix = testTagPrefix,
      onStepMinus = {
        val next = stepValChangerDown(stepAmount)
        stepAmount = next
        stepText = formatNumberClean(next)
      },
      onStepPlus = {
        val next = stepValChangerUp(stepAmount)
        stepAmount = next
        stepText = formatNumberClean(next)
      },
      onStepTyped = { raw ->
        stepText = raw
        raw.toDoubleOrNull()?.let { parsed ->
          if (parsed > 0.0) {
            stepAmount = clampValChangerStep(parsed)
          }
        }
      },
    )

    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(BorderSubtle))

    // Connected Bottom Tier: Main Value Changer
    ValueChangerRowBody(
      label = label,
      subtitle = subtitle,
      value = value,
      valueText = valueText,
      stepAmount = stepAmount,
      accentColor = accentColor,
      testTagPrefix = testTagPrefix,
      onMinus = { onValueChanged(roundMax3Decimals(value - stepAmount)) },
      onPlus = { onValueChanged(roundMax3Decimals(value + stepAmount)) },
      onValueTyped = { raw ->
        valueText = raw
        raw.toDoubleOrNull()?.let { parsed -> onValueChanged(roundMax3Decimals(parsed)) }
      },
    )
  }
}

/**
 * Dual X/Y variant sharing one uniform connected Val Changer bar on top.
 */
@Composable
fun ConnectedDualValueChanger(
  labelX: String,
  valueX: Double,
  onValueXChanged: (Double) -> Unit,
  testTagPrefixX: String,
  labelY: String,
  valueY: Double,
  onValueYChanged: (Double) -> Unit,
  testTagPrefixY: String,
  modifier: Modifier = Modifier,
  accentColor: Color = AccentCyan,
  stateKey: Any? = Unit,
  initialStep: Double = 1.0,
) {
  var stepAmount by rememberSaveable("${testTagPrefixX}_$testTagPrefixY") { mutableDoubleStateOf(initialStep) }
  var stepText by remember("${testTagPrefixX}_$testTagPrefixY", stepAmount) {
    mutableStateOf(formatNumberClean(stepAmount))
  }
  var xText by remember(stateKey, valueX) { mutableStateOf(formatNumberClean(valueX)) }
  var yText by remember(stateKey, valueY) { mutableStateOf(formatNumberClean(valueY)) }

  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp)),
  ) {
    ValChangerTopBar(
      stepAmount = stepAmount,
      stepText = stepText,
      testTagPrefix = "${testTagPrefixX}_val",
      onStepMinus = {
        val next = stepValChangerDown(stepAmount)
        stepAmount = next
        stepText = formatNumberClean(next)
      },
      onStepPlus = {
        val next = stepValChangerUp(stepAmount)
        stepAmount = next
        stepText = formatNumberClean(next)
      },
      onStepTyped = { raw ->
        stepText = raw
        raw.toDoubleOrNull()?.let { parsed ->
          if (parsed > 0.0) {
            stepAmount = clampValChangerStep(parsed)
          }
        }
      },
    )

    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(BorderSubtle))

    ValueChangerRowBody(
      label = labelX,
      subtitle = null,
      value = valueX,
      valueText = xText,
      stepAmount = stepAmount,
      accentColor = accentColor,
      testTagPrefix = testTagPrefixX,
      onMinus = { onValueXChanged(roundMax3Decimals(valueX - stepAmount)) },
      onPlus = { onValueXChanged(roundMax3Decimals(valueX + stepAmount)) },
      onValueTyped = { raw ->
        xText = raw
        raw.toDoubleOrNull()?.let { parsed -> onValueXChanged(roundMax3Decimals(parsed)) }
      },
    )

    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(BorderSubtle))

    ValueChangerRowBody(
      label = labelY,
      subtitle = null,
      value = valueY,
      valueText = yText,
      stepAmount = stepAmount,
      accentColor = accentColor,
      testTagPrefix = testTagPrefixY,
      onMinus = { onValueYChanged(roundMax3Decimals(valueY - stepAmount)) },
      onPlus = { onValueYChanged(roundMax3Decimals(valueY + stepAmount)) },
      onValueTyped = { raw ->
        yText = raw
        raw.toDoubleOrNull()?.let { parsed -> onValueYChanged(roundMax3Decimals(parsed)) }
      },
    )
  }
}

@Composable
private fun ValChangerTopBar(
  stepAmount: Double,
  stepText: String,
  testTagPrefix: String,
  onStepMinus: () -> Unit,
  onStepPlus: () -> Unit,
  onStepTyped: (String) -> Unit,
) {
  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .background(SurfaceElevated)
        .padding(horizontal = 10.dp, vertical = 2.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.weight(1f),
    ) {
      Text(
        text = "Val Changer",
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
        color = AccentCyan,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = "±${formatNumberClean(stepAmount)}",
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
        fontFamily = JetBrainsMonoFontFamily,
        color = TextMuted,
        maxLines = 1,
      )
    }

    Row(
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      CompactStepButton(
        isPlus = false,
        contentDescription = "Decrease Val Changer step",
        testTag = "${testTagPrefix}_step_minus",
        onClick = onStepMinus,
      )
      Box(
        modifier =
          Modifier
            .width(56.dp)
            .height(26.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(AmoledBlack)
            .border(1.dp, BorderSubtle, RoundedCornerShape(6.dp))
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
      ) {
        BasicTextField(
          value = stepText,
          onValueChange = onStepTyped,
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          textStyle =
            MaterialTheme.typography.labelSmall.copy(
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 11.sp,
              color = AccentCyan,
              textAlign = TextAlign.Center,
              fontWeight = FontWeight.SemiBold,
            ),
          cursorBrush = SolidColor(AccentCyan),
          modifier = Modifier.fillMaxWidth().testTag("${testTagPrefix}_step_input"),
        )
      }
      CompactStepButton(
        isPlus = true,
        contentDescription = "Increase Val Changer step",
        testTag = "${testTagPrefix}_step_plus",
        onClick = onStepPlus,
      )
    }
  }
}

@Composable
private fun ValueChangerRowBody(
  label: String,
  subtitle: String?,
  value: Double,
  valueText: String,
  stepAmount: Double,
  accentColor: Color,
  testTagPrefix: String,
  onMinus: () -> Unit,
  onPlus: () -> Unit,
  onValueTyped: (String) -> Unit,
) {
  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .background(SurfaceCard)
        .padding(horizontal = 10.dp, vertical = 6.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.titleSmall,
        color = TextPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (!subtitle.isNullOrBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = TextMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    Row(
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(SurfaceElevated)
            .clickable(onClick = onMinus)
            .testTag("${testTagPrefix}_minus"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.Remove,
          contentDescription = "Decrease $label by ${formatNumberClean(stepAmount)}",
          tint = TextPrimary,
          modifier = Modifier.size(20.dp),
        )
      }

      OutlinedTextField(
        value = valueText,
        onValueChange = onValueTyped,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        textStyle =
          MaterialTheme.typography.bodyMedium.copy(
            fontFamily = JetBrainsMonoFontFamily,
            color = accentColor,
            textAlign = TextAlign.Center,
          ),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = accentColor,
            unfocusedBorderColor = BorderSubtle,
            focusedContainerColor = AmoledBlack,
            unfocusedContainerColor = AmoledBlack,
          ),
        modifier = Modifier.width(84.dp).testTag("${testTagPrefix}_input"),
      )

      Box(
        modifier =
          Modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(SurfaceElevated)
            .clickable(onClick = onPlus)
            .testTag("${testTagPrefix}_plus"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.Add,
          contentDescription = "Increase $label by ${formatNumberClean(stepAmount)}",
          tint = TextPrimary,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}

@Composable
private fun CompactStepButton(
  isPlus: Boolean,
  contentDescription: String,
  testTag: String,
  onClick: () -> Unit,
) {
  Box(
    modifier =
      Modifier
        .minimumInteractiveComponentSize()
        .heightIn(min = 48.dp)
        .clickable(onClick = onClick)
        .testTag(testTag),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier =
        Modifier
          .size(width = 30.dp, height = 26.dp)
          .clip(RoundedCornerShape(6.dp))
          .background(SurfaceCard)
          .border(1.dp, BorderSubtle, RoundedCornerShape(6.dp)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = if (isPlus) Icons.Rounded.Add else Icons.Rounded.Remove,
        contentDescription = contentDescription,
        tint = TextPrimary,
        modifier = Modifier.size(14.dp),
      )
    }
  }
}
