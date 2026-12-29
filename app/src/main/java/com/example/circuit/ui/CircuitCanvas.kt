package com.example.circuit.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.circuit.engine.CircuitSimulator
import com.example.circuit.engine.WireValidationResult
import com.example.circuit.model.CircuitComponent
import com.example.circuit.model.ComponentType
import com.example.circuit.model.ConstantMode
import com.example.circuit.model.NodeDirection
import com.example.circuit.model.NodeRef
import com.example.circuit.model.PendingBuildPlacement
import com.example.circuit.model.PortSpec
import com.example.circuit.model.SignalType
import com.example.circuit.model.SignalValue
import com.example.circuit.model.ToolMode
import com.example.circuit.model.Wire
import com.example.circuit.model.formatNumberClean
import com.example.circuit.model.formatShort
import com.example.circuit.model.hexToComposeColor
import com.example.circuit.model.normalizeHexColor
import com.example.circuit.model.parseHexToRgb
import com.example.circuit.model.resolveHexSignalColor
import com.example.circuit.model.rgbToHex
import com.example.circuit.model.rotateNormCoords
import com.example.circuit.viewmodel.CircuitUiState
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentMemoryTeal
import com.example.ui.theme.ActionCancelGray
import com.example.ui.theme.ActionConfirmGreen
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.BorderActive
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GridMajor
import com.example.ui.theme.GridMinor
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NodeBoolOrange
import com.example.ui.theme.NodeBoolOrangeDim
import com.example.ui.theme.NodeHexOrange
import com.example.ui.theme.NodeHexOrangeDim
import com.example.ui.theme.NodeNumberGreen
import com.example.ui.theme.NodeNumberGreenDim
import com.example.ui.theme.NodeRgbCyan
import com.example.ui.theme.NodeRgbCyanDim
import com.example.ui.theme.NodeStringAmber
import com.example.ui.theme.NodeStringAmberDim
import com.example.ui.theme.NodeUniversalDim
import com.example.ui.theme.NodeUniversalWhite
import com.example.ui.theme.NodeVectorPurple
import com.example.ui.theme.NodeVectorPurpleDim
import com.example.ui.theme.RainbowColors
import com.example.ui.theme.RainbowDimColors
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.SurfacePanel
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.round

private data class ScreenPortPosition(
  val nodeRef: NodeRef,
  val component: CircuitComponent,
  val port: PortSpec,
  val screenPos: Offset,
  val outwardNormal: Offset,
)

@Composable
fun CircuitCanvas(
  uiState: CircuitUiState,
  onPan: (Offset) -> Unit,
  onZoom: (Float, Offset) -> Unit,
  onGridTap: (Int, Int, Float, Float) -> Unit,
  onNodeTapped: (NodeRef) -> Unit,
  onConnectNodes: (NodeRef, NodeRef) -> Unit,
  modifier: Modifier = Modifier,
) {
  val density = LocalDensity.current
  val viewConfig = LocalViewConfiguration.current
  val baseCellPx = with(density) { 46.dp.toPx() }
  val nodeHitRadiusPx = with(density) { 24.dp.toPx() }
  val textMeasurer = rememberTextMeasurer()

  val currentState by rememberUpdatedState(uiState)
  val currentOnPan by rememberUpdatedState(onPan)
  val currentOnZoom by rememberUpdatedState(onZoom)
  val currentOnGridTap by rememberUpdatedState(onGridTap)
  val currentOnNodeTapped by rememberUpdatedState(onNodeTapped)
  val currentOnConnectNodes by rememberUpdatedState(onConnectNodes)

  var dragWireStart by remember { mutableStateOf<NodeRef?>(null) }
  var dragWirePos by remember { mutableStateOf<Offset?>(null) }
  var canvasSize by remember { mutableStateOf(Size.Zero) }

  fun worldToScreen(worldX: Float, worldY: Float, state: CircuitUiState, size: Size): Offset {
    val cellPx = baseCellPx * state.zoom
    val center = Offset(size.width / 2f, size.height / 2f)
    return Offset(
      x = center.x + state.cameraOffset.x + worldX * cellPx,
      y = center.y + state.cameraOffset.y + worldY * cellPx,
    )
  }

  fun screenToWorld(screen: Offset, state: CircuitUiState, size: Size): Pair<Float, Float> {
    val cellPx = baseCellPx * state.zoom
    val center = Offset(size.width / 2f, size.height / 2f)
    val wx = (screen.x - center.x - state.cameraOffset.x) / cellPx
    val wy = (screen.y - center.y - state.cameraOffset.y) / cellPx
    return wx to wy
  }

  fun computePortPositions(state: CircuitUiState, size: Size): List<ScreenPortPosition> {
    val cellPx = baseCellPx * state.zoom
    val center = Offset(size.width / 2f, size.height / 2f)
    val list = ArrayList<ScreenPortPosition>(state.components.size * 3)
    for (comp in state.components) {
      val topLeftX = center.x + state.cameraOffset.x + comp.gridX * cellPx
      val topLeftY = center.y + state.cameraOffset.y + comp.gridY * cellPx
      val compSizePx = comp.span * cellPx
      for (port in comp.effectivePorts()) {
        val (rx, ry) = rotateNormCoords(port.normX, port.normY, comp.rotationSteps)
        val pos = Offset(topLeftX + rx * compSizePx, topLeftY + ry * compSizePx)
        val normal =
          when {
            rx <= 0.05f -> Offset(-1f, 0f)
            rx >= 0.95f -> Offset(1f, 0f)
            ry <= 0.05f -> Offset(0f, -1f)
            else -> Offset(0f, 1f)
          }
        list.add(
          ScreenPortPosition(
            nodeRef = NodeRef(comp.id, port.id),
            component = comp,
            port = port,
            screenPos = pos,
            outwardNormal = normal,
          ),
        )
      }
    }
    return list
  }

  fun findPortAt(screenPos: Offset, ports: List<ScreenPortPosition>): ScreenPortPosition? {
    return ports.minByOrNull { hypot(it.screenPos.x - screenPos.x, it.screenPos.y - screenPos.y) }
      ?.takeIf { hypot(it.screenPos.x - screenPos.x, it.screenPos.y - screenPos.y) <= nodeHitRadiusPx }
  }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(AmoledBlack)
        .pointerInput(Unit) {
          awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val stateAtDown = currentState
            val sizeAtDown = Size(size.width.toFloat(), size.height.toFloat())
            canvasSize = sizeAtDown
            val touchSlop = viewConfig.touchSlop

            // In WIRING mode, check if user touched a node dot first
            val portsAtDown =
              if (stateAtDown.activeTool == ToolMode.WIRING) {
                computePortPositions(stateAtDown, sizeAtDown)
              } else {
                emptyList()
              }
            val hitStartPort =
              if (stateAtDown.activeTool == ToolMode.WIRING) {
                findPortAt(down.position, portsAtDown)
              } else {
                null
              }

            if (hitStartPort != null) {
              if (hitStartPort.port.vehicleConnectionOnly) {
                // Vehicle connection nodes show no regular wire drag/preview; only report tap feedback
                while (true) {
                  val event = awaitPointerEvent()
                  val pointer = event.changes.firstOrNull { it.id == down.id } ?: break
                  if (pointer.positionChanged()) {
                    pointer.consume()
                  }
                  if (!pointer.pressed) {
                    break
                  }
                }
                currentOnNodeTapped(hitStartPort.nodeRef)
                dragWireStart = null
                dragWirePos = null
                return@awaitEachGesture
              }

              // Drag-to-connect OR click-to-connect on a node
              dragWireStart = hitStartPort.nodeRef
              dragWirePos = down.position
              var movedPastSlop = false
              var lastPos = down.position

              while (true) {
                val event = awaitPointerEvent()
                val pointer = event.changes.firstOrNull { it.id == down.id } ?: break
                lastPos = pointer.position
                val dist = hypot(lastPos.x - down.position.x, lastPos.y - down.position.y)
                if (dist > touchSlop) {
                  movedPastSlop = true
                }
                dragWirePos = lastPos
                if (pointer.positionChanged()) {
                  pointer.consume()
                }
                if (!pointer.pressed) {
                  break
                }
              }

              val finalState = currentState
              val finalPorts = computePortPositions(finalState, sizeAtDown)
              val hitEndPort = findPortAt(lastPos, finalPorts)
              if (!movedPastSlop) {
                currentOnNodeTapped(hitStartPort.nodeRef)
              } else if (hitEndPort != null && hitEndPort.nodeRef != hitStartPort.nodeRef) {
                currentOnConnectNodes(hitStartPort.nodeRef, hitEndPort.nodeRef)
              }
              dragWireStart = null
              dragWirePos = null
              return@awaitEachGesture
            }

            // Otherwise: unconditional Pan (and pinch zoom) OR single Tap
            var movedPastSlop = false
            var prevPointerCount = 1
            var lastCentroid = down.position
            val canvasCenter = Offset(sizeAtDown.width / 2f, sizeAtDown.height / 2f)

            while (true) {
              val event = awaitPointerEvent()
              val pressedChanges = event.changes.filter { it.pressed }

              if (pressedChanges.isEmpty()) {
                break
              }

              if (pressedChanges.size >= 2) {
                movedPastSlop = true
                val zoomChange = event.calculateZoom()
                val centroid =
                  pressedChanges.fold(Offset.Zero) { acc, c -> acc + c.position } /
                    pressedChanges.size.toFloat()

                if (prevPointerCount < 2) {
                  // Reset centroid on 1->2 finger transition to prevent jump
                  lastCentroid = centroid
                } else {
                  val panDelta = centroid - lastCentroid
                  if (panDelta != Offset.Zero) {
                    currentOnPan(panDelta)
                  }
                  if (zoomChange != 1f && zoomChange.isFinite()) {
                    currentOnZoom(zoomChange, centroid - canvasCenter)
                  }
                  lastCentroid = centroid
                }
                prevPointerCount = pressedChanges.size
                pressedChanges.forEach { it.consume() }
              } else {
                val pointer = pressedChanges.first()
                if (prevPointerCount >= 2) {
                  // Reset anchor on 2->1 finger transition to prevent jump
                  lastCentroid = pointer.position
                  prevPointerCount = 1
                  pointer.consume()
                } else {
                  val totalDist =
                    hypot(pointer.position.x - down.position.x, pointer.position.y - down.position.y)
                  if (totalDist > touchSlop) {
                    movedPastSlop = true
                  }
                  if (movedPastSlop) {
                    val delta = pointer.position - lastCentroid
                    if (delta != Offset.Zero) {
                      currentOnPan(delta)
                    }
                    pointer.consume()
                  }
                  lastCentroid = pointer.position
                  prevPointerCount = 1
                }
              }
            }

            if (!movedPastSlop) {
              val (wx, wy) = screenToWorld(down.position, currentState, sizeAtDown)
              currentOnGridTap(floor(wx).toInt(), floor(wy).toInt(), wx, wy)
            }
          }
        },
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      canvasSize = size
      val state = uiState
      val cellPx = baseCellPx * state.zoom
      val center = Offset(size.width / 2f, size.height / 2f)
      val origin = center + state.cameraOffset

      // 1. Pure Black AMOLED Grid with small thin lines
      drawAmoledGrid(origin = origin, cellPx = cellPx)

      // Compute all port screen coordinates
      val portPositions = computePortPositions(state, size)
      val portMap = portPositions.associateBy { it.nodeRef }

      // 2. Draw Wires (always visible so circuit connections are clear)
      drawWires(
        wires = state.wires,
        components = state.components,
        portMap = portMap,
        isWiringMode = state.activeTool == ToolMode.WIRING,
      )

      // 3. Draw Components
      for (comp in state.components) {
        val topLeft =
          Offset(
            x = origin.x + comp.gridX * cellPx,
            y = origin.y + comp.gridY * cellPx,
          )
        val compSize = comp.span * cellPx
        val isSelected = comp.id == state.selectedComponentId
        drawCircuitComponent(
          comp = comp,
          topLeft = topLeft,
          compSize = compSize,
          isSelected = isSelected,
          isConfigMode = state.activeTool == ToolMode.CONFIGURE,
          hasScreenInWire = state.wires.any { it.toComponentId == comp.id && it.toPortId == "in" },
          textMeasurer = textMeasurer,
        )
      }

      if (state.activeTool == ToolMode.OVERVIEW) {
        for (comp in state.components) {
          val topLeft =
            Offset(
              x = origin.x + comp.gridX * cellPx,
              y = origin.y + comp.gridY * cellPx,
            )
          val compSize = comp.span * cellPx
          drawBackendOverviewTag(
            comp = comp,
            wires = state.wires,
            topLeft = topLeft,
            compSize = compSize,
            isSelected = comp.id == state.selectedComponentId,
            textMeasurer = textMeasurer,
          )
        }
      }

      // 4. Draw Pending Build Ghost Preview (double-step build)
      state.pendingPlacement?.let { pending ->
        drawPendingPreview(
          pending = pending,
          origin = origin,
          cellPx = cellPx,
          textMeasurer = textMeasurer,
        )
      }

      // 5. Draw Wiring Nodes & Labels ONLY when Wiring tool is equipped
      if (state.activeTool == ToolMode.WIRING) {
        drawWiringNodes(
          ports = portPositions,
          selectedOrigin = state.selectedWireOrigin,
          dragStart = dragWireStart,
          dragCurrentPos = dragWirePos,
          components = state.components,
          textMeasurer = textMeasurer,
        )
      }
    }
  }
}

private fun DrawScope.drawAmoledGrid(origin: Offset, cellPx: Float) {
  if (cellPx < 6f) return
  val startCol = floor(-origin.x / cellPx).toInt() - 1
  val endCol = ceil((size.width - origin.x) / cellPx).toInt() + 1
  val startRow = floor(-origin.y / cellPx).toInt() - 1
  val endRow = ceil((size.height - origin.y) / cellPx).toInt() + 1

  for (col in startCol..endCol) {
    val x = origin.x + col * cellPx
    val isMajor = col % 4 == 0
    drawLine(
      color = if (isMajor) GridMajor else GridMinor,
      start = Offset(x, 0f),
      end = Offset(x, size.height),
      strokeWidth = if (isMajor) 1.3f else 0.9f,
    )
  }

  for (row in startRow..endRow) {
    val y = origin.y + row * cellPx
    val isMajor = row % 4 == 0
    drawLine(
      color = if (isMajor) GridMajor else GridMinor,
      start = Offset(0f, y),
      end = Offset(size.width, y),
      strokeWidth = if (isMajor) 1.3f else 0.9f,
    )
  }

  // Subtle Cartesian plane X/Y origin axes through (0, 0)
  if (origin.y in -2f..(size.height + 2f)) {
    drawLine(
      color = BorderSubtle.copy(alpha = 0.55f),
      start = Offset(0f, origin.y),
      end = Offset(size.width, origin.y),
      strokeWidth = 1.6f,
    )
  }
  if (origin.x in -2f..(size.width + 2f)) {
    drawLine(
      color = BorderSubtle.copy(alpha = 0.55f),
      start = Offset(origin.x, 0f),
      end = Offset(origin.x, size.height),
      strokeWidth = 1.6f,
    )
  }
  val crossLen = (cellPx * 0.25f).coerceIn(6f, 16f)
  drawLine(
    color = BorderActive,
    start = Offset(origin.x - crossLen, origin.y),
    end = Offset(origin.x + crossLen, origin.y),
    strokeWidth = 1.9f,
  )
  drawLine(
    color = BorderActive,
    start = Offset(origin.x, origin.y - crossLen),
    end = Offset(origin.x, origin.y + crossLen),
    strokeWidth = 1.9f,
  )
}

private fun DrawScope.drawWires(
  wires: List<Wire>,
  components: List<CircuitComponent>,
  portMap: Map<NodeRef, ScreenPortPosition>,
  isWiringMode: Boolean,
) {
  val compMap = components.associateBy { it.id }
  for (wire in wires) {
    val fromPort = portMap[NodeRef(wire.fromComponentId, wire.fromPortId)] ?: continue
    val toPort = portMap[NodeRef(wire.toComponentId, wire.toPortId)] ?: continue
    val fromComp = compMap[wire.fromComponentId]
    val signal = fromComp?.runtime?.outputs?.get(wire.fromPortId) ?: SignalValue.Unconnected

    val wireColor =
      when (fromPort.port.signalType) {
        SignalType.BOOL -> {
          val active = (signal as? SignalValue.BoolVal)?.value == true
          if (active) NodeBoolOrange else NodeBoolOrangeDim
        }
        SignalType.NUMBER -> {
          val valNum = (signal as? SignalValue.NumberVal)?.value ?: 0.0
          if (valNum != 0.0) NodeNumberGreen else NodeNumberGreenDim
        }
        SignalType.STRING -> {
          val strVal = (signal as? SignalValue.StringVal)?.value
          if (!strVal.isNullOrEmpty()) NodeStringAmber else NodeStringAmberDim
        }
        SignalType.VECTOR2 -> {
          val vec = signal as? SignalValue.Vector2Val
          if (vec != null && (vec.x != 0.0 || vec.y != 0.0)) NodeVectorPurple else NodeVectorPurpleDim
        }
        SignalType.RGB -> {
          if (signal is SignalValue.RgbVal) NodeRgbCyan else NodeRgbCyanDim
        }
        SignalType.HEX_COLOR -> {
          if (signal is SignalValue.HexColorVal) hexToComposeColor(signal.hex, NodeHexOrange)
          else NodeHexOrangeDim
        }
        SignalType.UNIVERSAL -> {
          if (signal == SignalValue.Unconnected) NodeUniversalDim else NodeUniversalWhite
        }
      }

    val start = fromPort.screenPos
    val end = toPort.screenPos
    val dist = hypot(end.x - start.x, end.y - start.y)
    val handleLen = (dist * 0.42f).coerceIn(24f, 110f)
    val c1 = start + fromPort.outwardNormal * handleLen
    val c2 = end + toPort.outwardNormal * handleLen

    val path =
      Path().apply {
        moveTo(start.x, start.y)
        cubicTo(c1.x, c1.y, c2.x, c2.y, end.x, end.y)
      }

    val isLive =
      (signal as? SignalValue.BoolVal)?.value == true ||
        ((signal as? SignalValue.NumberVal)?.value ?: 0.0) != 0.0 ||
        !((signal as? SignalValue.StringVal)?.value.isNullOrEmpty()) ||
        (signal is SignalValue.Vector2Val && (signal.x != 0.0 || signal.y != 0.0)) ||
        signal is SignalValue.RgbVal ||
        signal is SignalValue.HexColorVal

    if (fromPort.port.signalType == SignalType.RGB) {
      val gradEnd = if (dist < 1f) Offset(start.x + 1f, start.y + 1f) else end
      val rainbowBrush =
        Brush.linearGradient(
          colors = if (isLive) RainbowColors else RainbowDimColors,
          start = start,
          end = gradEnd,
        )
      if (isLive) {
        drawPath(
          path = path,
          brush = rainbowBrush,
          alpha = 0.25f,
          style = Stroke(width = 7f, cap = StrokeCap.Round),
        )
      }
      drawPath(
        path = path,
        brush = rainbowBrush,
        alpha = if (isWiringMode) 1f else 0.88f,
        style = Stroke(width = if (isLive) 3.2f else 2.2f, cap = StrokeCap.Round),
      )
    } else {
      if (isLive) {
        drawPath(
          path = path,
          color = wireColor.copy(alpha = 0.25f),
          style = Stroke(width = 7f, cap = StrokeCap.Round),
        )
      }

      drawPath(
        path = path,
        color = if (isWiringMode) wireColor else wireColor.copy(alpha = 0.88f),
        style = Stroke(width = if (isLive) 3.2f else 2.2f, cap = StrokeCap.Round),
      )
    }
  }
}

private fun DrawScope.drawCircuitComponent(
  comp: CircuitComponent,
  topLeft: Offset,
  compSize: Float,
  isSelected: Boolean,
  isConfigMode: Boolean,
  hasScreenInWire: Boolean,
  textMeasurer: TextMeasurer,
) {
  val pad = compSize * 0.06f
  val rectTopLeft = Offset(topLeft.x + pad, topLeft.y + pad)
  val rectSize = Size(compSize - pad * 2f, compSize - pad * 2f)
  val corner = CornerRadius(compSize * 0.08f)

  // Selection highlight halo
  if (isSelected) {
    val highlightColor = if (isConfigMode) AccentCyan else BorderActive
    drawRoundRect(
      color = highlightColor.copy(alpha = 0.22f),
      topLeft = Offset(rectTopLeft.x - 4f, rectTopLeft.y - 4f),
      size = Size(rectSize.width + 8f, rectSize.height + 8f),
      cornerRadius = CornerRadius(compSize * 0.11f),
    )
  }

  when (comp.type) {
    ComponentType.SCREEN -> {
      // Thin border line and Pure black inside
      drawRoundRect(
        color = AmoledBlack,
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
      )
      drawRoundRect(
        color = if (isSelected) AccentCyan else BorderActive,
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
        style = Stroke(width = if (isSelected) 2.2f else 1.2f),
      )

      val inSignal = comp.runtime.inputs["in"] ?: SignalValue.Unconnected
      val hexColorOverride = resolveHexSignalColor(comp.runtime.inputs["color"])
      val displayText: String
      val baseColor: Color
      if (hasScreenInWire) {
        when (inSignal) {
          is SignalValue.BoolVal -> {
            displayText = if (inSignal.value) "TRUE" else "FALSE"
            baseColor = if (inSignal.value) NodeBoolOrange else TextSecondary
          }
          is SignalValue.NumberVal -> {
            displayText = formatNumberClean(inSignal.value)
            baseColor = NodeNumberGreen
          }
          is SignalValue.StringVal -> {
            displayText = inSignal.value.ifEmpty { "\"\"" }.take(12)
            baseColor = NodeStringAmber
          }
          is SignalValue.Vector2Val -> {
            displayText = "(${formatNumberClean(inSignal.x)}, ${formatNumberClean(inSignal.y)})"
            baseColor = NodeVectorPurple
          }
          is SignalValue.RgbVal -> {
            val c = inSignal.clamped()
            displayText = "${c.r},${c.g},${c.b}"
            baseColor = NodeRgbCyan
          }
          is SignalValue.HexColorVal -> {
            displayText = normalizeHexColor(inSignal.hex)
            baseColor = hexToComposeColor(inSignal.hex, NodeHexOrange)
          }
          SignalValue.Unconnected -> {
            displayText = "--"
            baseColor = TextMuted
          }
        }
      } else if (comp.config.customDisplayText.isNotBlank()) {
        displayText = comp.config.customDisplayText.take(10)
        baseColor = NodeUniversalWhite
      } else {
        displayText = "--"
        baseColor = TextMuted
      }
      val displayColor =
        if (hexColorOverride != null && displayText != "--") hexColorOverride else baseColor

      val fontScale = if (displayText.length > 9) 0.115f else 0.16f
      drawCenteredText(
        textMeasurer = textMeasurer,
        text = displayText,
        center = Offset(rectTopLeft.x + rectSize.width / 2f, rectTopLeft.y + rectSize.height / 2f),
        maxWidth = rectSize.width * 0.88f,
        style =
          TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (compSize * fontScale).coerceIn(8f, 22f).sp / density,
            color = displayColor,
          ),
      )
    }

    ComponentType.SCREEN_8X8 -> {
      // Thinner borderline and pure black inside with compacted 8x/16x/32x/64x pixels
      drawRoundRect(
        color = AmoledBlack,
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = CornerRadius(compSize * 0.03f),
      )

      val res =
        when (comp.config.screen8x8Resolution) {
          8, 16, 32, 64 -> comp.config.screen8x8Resolution
          else -> 8
        }
      val innerPad = 1.5f
      val gridW = (rectSize.width - innerPad * 2f).coerceAtLeast(8f)
      val gridH = (rectSize.height - innerPad * 2f).coerceAtLeast(8f)
      val pixelW = gridW / res.toFloat()
      val pixelH = gridH / res.toFloat()
      val pixelColor =
        resolveHexSignalColor(comp.runtime.inputs["color"]) ?: Color(comp.config.screen8x8ColorArgb)

      for ((px, py) in comp.runtime.litPixels) {
        if (px in 0 until res && py in 0 until res) {
          val cellLeft = rectTopLeft.x + innerPad + px * pixelW
          val cellTop = rectTopLeft.y + innerPad + py * pixelH
          drawRect(
            color = pixelColor,
            topLeft = Offset(cellLeft, cellTop),
            size = Size(pixelW + 0.35f, pixelH + 0.35f),
          )
        }
      }

      // Subtle hairline matrix lines scaled so 32x/64x remain crisp on pure black
      val lineStep =
        when (res) {
          8, 16 -> 1
          32 -> 4
          else -> 8
        }
      for (i in lineStep until res step lineStep) {
        val x = rectTopLeft.x + innerPad + i * pixelW
        val y = rectTopLeft.y + innerPad + i * pixelH
        drawLine(
          color = Color(0xFF10141C),
          start = Offset(x, rectTopLeft.y + innerPad),
          end = Offset(x, rectTopLeft.y + innerPad + gridH),
          strokeWidth = 0.55f,
        )
        drawLine(
          color = Color(0xFF10141C),
          start = Offset(rectTopLeft.x + innerPad, y),
          end = Offset(rectTopLeft.x + innerPad + gridW, y),
          strokeWidth = 0.55f,
        )
      }

      drawRoundRect(
        color = if (isSelected) AccentCyan else Color(0xFF333C4D),
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = CornerRadius(compSize * 0.03f),
        style = Stroke(width = if (isSelected) 1.8f else 0.9f),
      )
    }

    ComponentType.LAMP -> {
      val isOn = (comp.runtime.inputs["in"] as? SignalValue.BoolVal)?.value == true
      val fallbackHex = normalizeHexColor(comp.config.lampDefaultHex)
      val lampColor =
        resolveHexSignalColor(comp.runtime.inputs["color"])
          ?: hexToComposeColor(fallbackHex, NodeHexOrange)
      val resolvedHexText =
        when (val colorIn = comp.runtime.inputs["color"]) {
          is SignalValue.HexColorVal -> normalizeHexColor(colorIn.hex)
          is SignalValue.RgbVal -> {
            val c = colorIn.clamped()
            rgbToHex(c.r, c.g, c.b)
          }
          else -> fallbackHex
        }

      drawRoundRect(
        color = AmoledBlack,
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
      )
      drawRoundRect(
        color = if (isSelected) AccentCyan else if (isOn) lampColor else BorderSubtle,
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
        style = Stroke(width = if (isSelected || isOn) 2.2f else 1.4f),
      )
      val center = Offset(rectTopLeft.x + rectSize.width / 2f, rectTopLeft.y + rectSize.height / 2f)
      val bulbCenter = Offset(center.x, center.y - rectSize.height * 0.08f)
      val bulbR = rectSize.width * 0.24f
      if (isOn) {
        drawCircle(
          color = lampColor.copy(alpha = 0.28f),
          radius = bulbR * 1.45f,
          center = bulbCenter,
        )
        drawCircle(
          color = lampColor,
          radius = bulbR,
          center = bulbCenter,
        )
      } else {
        drawCircle(
          color = Color(0xFF161A22),
          radius = bulbR,
          center = bulbCenter,
        )
      }
      drawCircle(
        color = if (isOn) NodeUniversalWhite else lampColor.copy(alpha = 0.7f),
        radius = bulbR,
        center = bulbCenter,
        style = Stroke(width = 1.8f),
      )
      drawCenteredText(
        textMeasurer = textMeasurer,
        text = if (isOn) resolvedHexText else "OFF",
        center = Offset(center.x, center.y + rectSize.height * 0.29f),
        maxWidth = rectSize.width * 0.88f,
        style =
          TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (compSize * 0.115f).coerceIn(7f, 13f).sp / density,
            color = if (isOn) lampColor else TextMuted,
          ),
      )
    }

    ComponentType.BUTTON -> {
      val active = comp.runtime.buttonActive
      drawRoundRect(
        color = SurfacePanel,
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
      )
      drawRoundRect(
        color = if (isSelected) AccentCyan else if (active) NodeBoolOrange else BorderSubtle,
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
        style = Stroke(width = if (isSelected || active) 2.2f else 1.4f),
      )

      val center = Offset(rectTopLeft.x + rectSize.width / 2f, rectTopLeft.y + rectSize.height / 2f)
      val btnRadius = rectSize.width * 0.28f
      if (active) {
        drawCircle(
          color = NodeBoolOrange.copy(alpha = 0.25f),
          radius = btnRadius * 1.28f,
          center = center,
        )
      }
      drawCircle(
        color = if (active) NodeBoolOrange else Color(0xFF1A202C),
        radius = btnRadius,
        center = center,
      )
      drawCircle(
        color = if (active) NodeUniversalWhite else NodeBoolOrange,
        radius = btnRadius,
        center = center,
        style = Stroke(width = 2f),
      )

      if (comp.config.buttonToggleable) {
        drawCenteredText(
          textMeasurer = textMeasurer,
          text = if (active) "ON" else "OFF",
          center = center,
          maxWidth = btnRadius * 1.8f,
          style =
            TextStyle(
              fontFamily = JetBrainsMonoFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = (compSize * 0.13f).coerceIn(8f, 14f).sp / density,
              color = if (active) AmoledBlack else NodeBoolOrange,
            ),
        )
      }
    }

    ComponentType.DUAL_BUTTON -> {
      val activeA = comp.runtime.dualActiveA
      val activeB = comp.runtime.dualActiveB
      val anyActive = activeA || activeB
      drawRoundRect(
        color = SurfacePanel,
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
      )
      drawRoundRect(
        color = if (isSelected) AccentCyan else if (anyActive) NodeBoolOrange else BorderSubtle,
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
        style = Stroke(width = if (isSelected || anyActive) 2.2f else 1.4f),
      )

      val (ax, ay) = rotateNormCoords(0.5f, 0.29f, comp.rotationSteps)
      val (bx, by) = rotateNormCoords(0.5f, 0.71f, comp.rotationSteps)
      val padACenter = Offset(topLeft.x + ax * compSize, topLeft.y + ay * compSize)
      val padBCenter = Offset(topLeft.x + bx * compSize, topLeft.y + by * compSize)
      val padRadius = rectSize.width * 0.18f

      listOf(
        Triple(padACenter, activeA, "A"),
        Triple(padBCenter, activeB, "B"),
      ).forEach { (padCenter, isPadActive, padLabel) ->
        if (isPadActive) {
          drawCircle(
            color = NodeBoolOrange.copy(alpha = 0.28f),
            radius = padRadius * 1.25f,
            center = padCenter,
          )
        }
        drawCircle(
          color = if (isPadActive) NodeBoolOrange else Color(0xFF1A202C),
          radius = padRadius,
          center = padCenter,
        )
        drawCircle(
          color = if (isPadActive) NodeUniversalWhite else NodeBoolOrange,
          radius = padRadius,
          center = padCenter,
          style = Stroke(width = 1.8f),
        )
        drawCenteredText(
          textMeasurer = textMeasurer,
          text = padLabel,
          center = padCenter,
          maxWidth = padRadius * 1.6f,
          style =
            TextStyle(
              fontFamily = JetBrainsMonoFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = (compSize * 0.12f).coerceIn(8f, 13f).sp / density,
              color = if (isPadActive) AmoledBlack else NodeBoolOrange,
            ),
        )
      }
    }

    ComponentType.ADD,
    ComponentType.SUBTRACT,
    ComponentType.DIVIDE,
    ComponentType.MULTIPLY,
    ComponentType.MODULO,
    ComponentType.POWER,
    ComponentType.ABSOLUTE,
    ComponentType.NEGATE,
    ComponentType.COUNTER,
    ComponentType.ROUND,
    ComponentType.FLOOR,
    ComponentType.CEILING,
    ComponentType.MIN,
    ComponentType.MAX,
    ComponentType.CLAMP,
    ComponentType.STRING_LENGTH -> {
      val outNum = (comp.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: 0.0
      val isNonZero = outNum != 0.0
      drawRoundRect(
        color = SurfacePanel,
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
      )
      drawRoundRect(
        color =
          when {
            comp.runtime.divideByZero -> ErrorRed
            isSelected -> AccentCyan
            isNonZero -> NodeNumberGreen.copy(alpha = 0.7f)
            else -> BorderSubtle
          },
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
        style = Stroke(width = if (isSelected) 2.2f else 1.4f),
      )

      val center = Offset(rectTopLeft.x + rectSize.width / 2f, rectTopLeft.y + rectSize.height / 2f)
      val topLabel = comp.type.shortLabel
      val bottomValue =
        if (comp.runtime.divideByZero) {
          "ERR"
        } else if (comp.type == ComponentType.COUNTER) {
          formatNumberClean(comp.runtime.counterValue)
        } else {
          formatNumberClean(outNum)
        }

      drawCenteredText(
        textMeasurer = textMeasurer,
        text = topLabel,
        center = Offset(center.x, center.y - rectSize.height * 0.16f),
        maxWidth = rectSize.width * 0.85f,
        style =
          TextStyle(
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (compSize * 0.14f).coerceIn(9f, 16f).sp / density,
            color = TextSecondary,
          ),
      )
      drawCenteredText(
        textMeasurer = textMeasurer,
        text = bottomValue,
        center = Offset(center.x, center.y + rectSize.height * 0.16f),
        maxWidth = rectSize.width * 0.85f,
        style =
          TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (compSize * 0.18f).coerceIn(10f, 22f).sp / density,
            color = if (comp.runtime.divideByZero) ErrorRed else NodeNumberGreen,
          ),
      )
    }

    ComponentType.AND,
    ComponentType.OR,
    ComponentType.NAND,
    ComponentType.NOR,
    ComponentType.NOT,
    ComponentType.XOR,
    ComponentType.XNOR,
    ComponentType.EQUAL,
    ComponentType.GREATER_THAN,
    ComponentType.LESS_THAN,
    ComponentType.GREATER_OR_EQUAL,
    ComponentType.LESS_OR_EQUAL,
    ComponentType.SIGNAL_EDGE,
    ComponentType.STRING_COMPARE_BOOL -> {
      val outBool = (comp.runtime.outputs["out"] as? SignalValue.BoolVal)?.value ?: false
      val isFlashing =
        comp.type == ComponentType.SIGNAL_EDGE &&
          (outBool || System.currentTimeMillis() < comp.runtime.edgeFlashUntilMs)
      val isLit = outBool || isFlashing
      val litColor = if (comp.type == ComponentType.SIGNAL_EDGE) AccentCyan else NodeBoolOrange

      drawRoundRect(
        color = SurfacePanel,
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
      )
      drawRoundRect(
        color =
          when {
            isSelected -> AccentCyan
            isLit -> litColor
            else -> BorderSubtle
          },
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
        style = Stroke(width = if (isSelected || isLit) 2.1f else 1.4f),
      )

      val center = Offset(rectTopLeft.x + rectSize.width / 2f, rectTopLeft.y + rectSize.height / 2f)
      drawCenteredText(
        textMeasurer = textMeasurer,
        text = comp.type.shortLabel,
        center = Offset(center.x, center.y - rectSize.height * 0.12f),
        maxWidth = rectSize.width * 0.85f,
        style =
          TextStyle(
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (compSize * 0.15f).coerceIn(9f, 17f).sp / density,
            color = if (isLit) litColor else TextPrimary,
          ),
      )
      drawCenteredText(
        textMeasurer = textMeasurer,
        text = if (isLit) "1" else "0",
        center = Offset(center.x, center.y + rectSize.height * 0.18f),
        maxWidth = rectSize.width * 0.85f,
        style =
          TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (compSize * 0.14f).coerceIn(9f, 15f).sp / density,
            color = if (isLit) litColor else TextMuted,
          ),
      )
    }

    ComponentType.CONSTANT -> {
      val (valText, valColor) =
        when (comp.config.constantMode) {
          ConstantMode.UNDEFINED -> "UNDEF" to TextMuted
          ConstantMode.NUMBER -> formatNumberClean(comp.config.constantNumber) to NodeNumberGreen
          ConstantMode.STRING ->
            "\"${comp.config.constantString.take(6)}\"" to NodeStringAmber
          ConstantMode.BOOL ->
            (if (comp.config.constantBool) "TRUE" else "FALSE") to NodeBoolOrange
          ConstantMode.VECTOR2 ->
            "(${formatNumberClean(comp.config.constantVecX)},${formatNumberClean(comp.config.constantVecY)})" to
              NodeVectorPurple
          ConstantMode.RGB ->
            "${comp.config.constantRgbR},${comp.config.constantRgbG},${comp.config.constantRgbB}" to
              NodeRgbCyan
          ConstantMode.HEX_COLOR -> {
            val hex = normalizeHexColor(comp.config.constantHexColor)
            hex to hexToComposeColor(hex, NodeHexOrange)
          }
        }
      drawRoundRect(
        color = SurfacePanel,
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
      )
      drawRoundRect(
        color =
          when {
            isSelected -> AccentCyan
            comp.config.constantMode == ConstantMode.UNDEFINED -> BorderSubtle
            else -> NodeUniversalWhite.copy(alpha = 0.72f)
          },
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
        style = Stroke(width = if (isSelected) 2.2f else 1.4f),
      )
      val center = Offset(rectTopLeft.x + rectSize.width / 2f, rectTopLeft.y + rectSize.height / 2f)
      drawCenteredText(
        textMeasurer = textMeasurer,
        text = comp.type.shortLabel,
        center = Offset(center.x, center.y - rectSize.height * 0.16f),
        maxWidth = rectSize.width * 0.85f,
        style =
          TextStyle(
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (compSize * 0.13f).coerceIn(8f, 15f).sp / density,
            color = TextSecondary,
          ),
      )
      drawCenteredText(
        textMeasurer = textMeasurer,
        text = valText,
        center = Offset(center.x, center.y + rectSize.height * 0.16f),
        maxWidth = rectSize.width * 0.88f,
        style =
          TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (compSize * 0.15f).coerceIn(9f, 17f).sp / density,
            color = valColor,
          ),
      )
    }

    ComponentType.STRING_CONCAT,
    ComponentType.STRING_COMPARE_STR,
    ComponentType.STRING_REVERSE,
    ComponentType.STRING_SPLIT,
    ComponentType.STRING_SUBSTRING,
    ComponentType.STRING_LOWERCASE,
    ComponentType.STRING_UPPERCASE,
    ComponentType.STRING_INSERT -> {
      val outSig = comp.runtime.outputs["out"]
      val strText =
        when (outSig) {
          is SignalValue.StringVal ->
            if (outSig.value.isEmpty()) "\"\"" else "\"${outSig.value.take(7)}\""
          else -> "--"
        }
      val isActive = outSig is SignalValue.StringVal && outSig.value.isNotEmpty()
      drawRoundRect(
        color = SurfacePanel,
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
      )
      drawRoundRect(
        color =
          when {
            isSelected -> AccentCyan
            isActive -> NodeStringAmber.copy(alpha = 0.78f)
            else -> BorderSubtle
          },
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
        style = Stroke(width = if (isSelected) 2.2f else 1.4f),
      )
      val center = Offset(rectTopLeft.x + rectSize.width / 2f, rectTopLeft.y + rectSize.height / 2f)
      drawCenteredText(
        textMeasurer = textMeasurer,
        text = comp.type.shortLabel,
        center = Offset(center.x, center.y - rectSize.height * 0.16f),
        maxWidth = rectSize.width * 0.85f,
        style =
          TextStyle(
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (compSize * 0.14f).coerceIn(9f, 16f).sp / density,
            color = TextSecondary,
          ),
      )
      drawCenteredText(
        textMeasurer = textMeasurer,
        text = strText,
        center = Offset(center.x, center.y + rectSize.height * 0.16f),
        maxWidth = rectSize.width * 0.88f,
        style =
          TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (compSize * 0.15f).coerceIn(9f, 17f).sp / density,
            color = if (isActive) NodeStringAmber else TextMuted,
          ),
      )
    }

    ComponentType.MEMORY_1BIT -> {
      val saved = comp.runtime.savedMemoryValue
      val hasSaved = saved != SignalValue.Unconnected
      val isReleasing = (comp.runtime.outputs["out"] ?: SignalValue.Unconnected) != SignalValue.Unconnected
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

      drawRoundRect(
        color = SurfacePanel,
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
      )
      drawRoundRect(
        color =
          when {
            isSelected -> AccentCyan
            isReleasing -> NodeUniversalWhite
            hasSaved -> AccentMemoryTeal.copy(alpha = 0.85f)
            else -> BorderSubtle
          },
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
        style = Stroke(width = if (isSelected || isReleasing) 2.2f else 1.4f),
      )
      val center = Offset(rectTopLeft.x + rectSize.width / 2f, rectTopLeft.y + rectSize.height / 2f)
      drawCenteredText(
        textMeasurer = textMeasurer,
        text = if (isReleasing) "MEM•REL" else "MEM",
        center = Offset(center.x, center.y - rectSize.height * 0.17f),
        maxWidth = rectSize.width * 0.86f,
        style =
          TextStyle(
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (compSize * 0.13f).coerceIn(8f, 14f).sp / density,
            color = if (isReleasing) NodeUniversalWhite else AccentMemoryTeal,
          ),
      )
      drawCenteredText(
        textMeasurer = textMeasurer,
        text = if (hasSaved) saved.formatShort().take(8) else "EMPTY",
        center = Offset(center.x, center.y + rectSize.height * 0.17f),
        maxWidth = rectSize.width * 0.88f,
        style =
          TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (compSize * 0.14f).coerceIn(9f, 16f).sp / density,
            color = savedColor,
          ),
      )
    }

    ComponentType.MEMORY_8BIT -> {
      val rawAddr =
        (comp.runtime.inputs["addr"] as? SignalValue.NumberVal)?.value
          ?: comp.config.memory8Address.toDouble()
      val activeSlot = round(rawAddr).toInt().coerceIn(1, 8)
      val outSig = comp.runtime.outputs["out"] ?: SignalValue.Unconnected
      val hasValue = outSig != SignalValue.Unconnected
      val usedCount = comp.runtime.memory8Slots.size
      val outColor =
        when (outSig) {
          is SignalValue.BoolVal -> NodeBoolOrange
          is SignalValue.NumberVal -> NodeNumberGreen
          is SignalValue.StringVal -> NodeStringAmber
          is SignalValue.Vector2Val -> NodeVectorPurple
          is SignalValue.RgbVal -> NodeRgbCyan
          is SignalValue.HexColorVal -> hexToComposeColor(outSig.hex, NodeHexOrange)
          SignalValue.Unconnected -> TextMuted
        }
      drawRoundRect(
        color = SurfacePanel,
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
      )
      drawRoundRect(
        color =
          when {
            isSelected -> AccentCyan
            hasValue -> AccentMemoryTeal.copy(alpha = 0.9f)
            usedCount > 0 -> AccentMemoryTeal.copy(alpha = 0.55f)
            else -> BorderSubtle
          },
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
        style = Stroke(width = if (isSelected || hasValue) 2.2f else 1.4f),
      )
      val center = Offset(rectTopLeft.x + rectSize.width / 2f, rectTopLeft.y + rectSize.height / 2f)
      drawCenteredText(
        textMeasurer = textMeasurer,
        text = "8M#$activeSlot ($usedCount/8)",
        center = Offset(center.x, center.y - rectSize.height * 0.17f),
        maxWidth = rectSize.width * 0.88f,
        style =
          TextStyle(
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (compSize * 0.115f).coerceIn(8f, 13f).sp / density,
            color = AccentMemoryTeal,
          ),
      )
      drawCenteredText(
        textMeasurer = textMeasurer,
        text = if (hasValue) outSig.formatShort().take(9) else "EMPTY",
        center = Offset(center.x, center.y + rectSize.height * 0.17f),
        maxWidth = rectSize.width * 0.88f,
        style =
          TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (compSize * 0.135f).coerceIn(8f, 15f).sp / density,
            color = outColor,
          ),
      )
    }

    ComponentType.RGB_SOURCE -> {
      val outRgb = comp.runtime.outputs["out"] as? SignalValue.RgbVal
      val (r, g, b) =
        if (outRgb != null) {
          Triple(outRgb.r, outRgb.g, outRgb.b)
        } else {
          parseHexToRgb(comp.config.rgbSourceHex) ?: Triple(56, 189, 248)
        }
      val swatchColor = Color(r / 255f, g / 255f, b / 255f, 1f)
      drawRoundRect(
        color = SurfacePanel,
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
      )
      drawRoundRect(
        color = if (isSelected) AccentCyan else NodeRgbCyan.copy(alpha = 0.82f),
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
        style = Stroke(width = if (isSelected) 2.2f else 1.5f),
      )
      val center = Offset(rectTopLeft.x + rectSize.width / 2f, rectTopLeft.y + rectSize.height / 2f)
      val wheelCenter = Offset(center.x, center.y - rectSize.height * 0.11f)
      val wheelR = rectSize.width * 0.21f
      drawCircle(color = swatchColor, radius = wheelR, center = wheelCenter)
      drawCircle(
        brush = Brush.sweepGradient(colors = RainbowColors, center = wheelCenter),
        radius = wheelR,
        center = wheelCenter,
        style = Stroke(width = 2.0f),
      )
      drawCenteredText(
        textMeasurer = textMeasurer,
        text = "$r,$g,$b",
        center = Offset(center.x, center.y + rectSize.height * 0.26f),
        maxWidth = rectSize.width * 0.9f,
        style =
          TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (compSize * 0.11f).coerceIn(7f, 13f).sp / density,
            color = NodeRgbCyan,
          ),
      )
    }

    ComponentType.HEX_ENCODER -> {
      val fallbackHex = rgbToHex(comp.config.hexEncoderR, comp.config.hexEncoderG, comp.config.hexEncoderB)
      val hexOut =
        (comp.runtime.outputs["out"] as? SignalValue.HexColorVal)?.let { normalizeHexColor(it.hex) }
          ?: fallbackHex
      val swatchColor = hexToComposeColor(hexOut, NodeHexOrange)
      drawRoundRect(
        color = SurfacePanel,
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
      )
      drawRoundRect(
        color = if (isSelected) AccentCyan else NodeHexOrange.copy(alpha = 0.85f),
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
        style = Stroke(width = if (isSelected) 2.2f else 1.5f),
      )
      val center = Offset(rectTopLeft.x + rectSize.width / 2f, rectTopLeft.y + rectSize.height / 2f)
      val swatchSize = Size(rectSize.width * 0.42f, rectSize.height * 0.16f)
      drawRoundRect(
        color = swatchColor,
        topLeft = Offset(center.x - swatchSize.width / 2f, center.y - rectSize.height * 0.24f),
        size = swatchSize,
        cornerRadius = CornerRadius(compSize * 0.04f),
      )
      drawCenteredText(
        textMeasurer = textMeasurer,
        text = hexOut,
        center = Offset(center.x, center.y + rectSize.height * 0.16f),
        maxWidth = rectSize.width * 0.9f,
        style =
          TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (compSize * 0.125f).coerceIn(8f, 14f).sp / density,
            color = swatchColor,
          ),
      )
    }

    ComponentType.COLOR_MIXER -> {
      val hexOut =
        (comp.runtime.outputs["hex"] as? SignalValue.HexColorVal)?.let { normalizeHexColor(it.hex) }
          ?: "#000000"
      val mixedColor = hexToComposeColor(hexOut, NodeRgbCyan)
      drawRoundRect(
        color = SurfacePanel,
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
      )
      drawRoundRect(
        color = if (isSelected) AccentCyan else NodeRgbCyan.copy(alpha = 0.85f),
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
        style = Stroke(width = if (isSelected) 2.2f else 1.5f),
      )
      val center = Offset(rectTopLeft.x + rectSize.width / 2f, rectTopLeft.y + rectSize.height / 2f)
      val swatchSize = Size(rectSize.width * 0.48f, rectSize.height * 0.22f)
      drawRoundRect(
        color = mixedColor,
        topLeft = Offset(center.x - swatchSize.width / 2f, center.y - rectSize.height * 0.24f),
        size = swatchSize,
        cornerRadius = CornerRadius(compSize * 0.04f),
      )
      drawCenteredText(
        textMeasurer = textMeasurer,
        text = "MIX $hexOut",
        center = Offset(center.x, center.y + rectSize.height * 0.16f),
        maxWidth = rectSize.width * 0.92f,
        style =
          TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (compSize * 0.105f).coerceIn(7f, 12f).sp / density,
            color = mixedColor,
          ),
      )
    }

    ComponentType.HEX_PARSER -> {
      val rStr = (comp.runtime.outputs["r"] ?: SignalValue.StringVal("00")).formatShort()
      val gStr = (comp.runtime.outputs["g"] ?: SignalValue.StringVal("00")).formatShort()
      val bStr = (comp.runtime.outputs["b"] ?: SignalValue.StringVal("00")).formatShort()
      val accent = if (comp.config.hexParserAsNumeral) NodeNumberGreen else NodeHexOrange
      drawRoundRect(
        color = SurfacePanel,
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
      )
      drawRoundRect(
        color = if (isSelected) AccentCyan else accent.copy(alpha = 0.85f),
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
        style = Stroke(width = if (isSelected) 2.2f else 1.5f),
      )
      val center = Offset(rectTopLeft.x + rectSize.width / 2f, rectTopLeft.y + rectSize.height / 2f)
      drawCenteredText(
        textMeasurer = textMeasurer,
        text = if (comp.config.hexParserAsNumeral) "HEX->DEC" else "HEX->RGB",
        center = Offset(center.x, center.y - rectSize.height * 0.16f),
        maxWidth = rectSize.width * 0.9f,
        style =
          TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (compSize * 0.105f).coerceIn(7f, 12f).sp / density,
            color = accent,
          ),
      )
      drawCenteredText(
        textMeasurer = textMeasurer,
        text = "$rStr $gStr $bStr",
        center = Offset(center.x, center.y + rectSize.height * 0.14f),
        maxWidth = rectSize.width * 0.92f,
        style =
          TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (compSize * 0.105f).coerceIn(7f, 12f).sp / density,
            color = TextPrimary,
          ),
      )
    }

    ComponentType.MUX,
    ComponentType.MUX_4,
    ComponentType.MUX_6 -> {
      val outSig = comp.runtime.outputs["out"] ?: SignalValue.Unconnected
      val outColor =
        when (outSig) {
          is SignalValue.BoolVal -> if (outSig.value) NodeBoolOrange else TextSecondary
          is SignalValue.NumberVal -> NodeNumberGreen
          is SignalValue.StringVal -> NodeStringAmber
          is SignalValue.Vector2Val -> NodeVectorPurple
          is SignalValue.RgbVal -> NodeRgbCyan
          is SignalValue.HexColorVal -> hexToComposeColor(outSig.hex, NodeHexOrange)
          SignalValue.Unconnected -> TextMuted
        }
      val (headerText, actionActive) =
        if (comp.type == ComponentType.MUX) {
          val act = (comp.runtime.inputs["action"] as? SignalValue.BoolVal)?.value == true
          (if (act) "MUX•T" else "MUX•F") to act
        } else {
          val maxCh = if (comp.type == ComponentType.MUX_4) 4 else 6
          val rawAct = (comp.runtime.inputs["action"] as? SignalValue.NumberVal)?.value ?: comp.config.constIn
          val ch = round(rawAct).toInt().coerceIn(1, maxCh)
          "M$maxCh•CH$ch" to (outSig != SignalValue.Unconnected)
        }
      drawRoundRect(
        color = SurfacePanel,
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
      )
      drawRoundRect(
        color =
          when {
            isSelected -> AccentCyan
            actionActive -> NodeBoolOrange
            outSig != SignalValue.Unconnected -> NodeUniversalWhite.copy(alpha = 0.72f)
            else -> BorderSubtle
          },
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
        style = Stroke(width = if (isSelected || actionActive) 2.1f else 1.4f),
      )
      val center = Offset(rectTopLeft.x + rectSize.width / 2f, rectTopLeft.y + rectSize.height / 2f)
      drawCenteredText(
        textMeasurer = textMeasurer,
        text = headerText,
        center = Offset(center.x, center.y - rectSize.height * 0.16f),
        maxWidth = rectSize.width * 0.86f,
        style =
          TextStyle(
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (compSize * 0.135f).coerceIn(8f, 15f).sp / density,
            color = if (actionActive) NodeBoolOrange else TextPrimary,
          ),
      )
      drawCenteredText(
        textMeasurer = textMeasurer,
        text = outSig.formatShort().take(8),
        center = Offset(center.x, center.y + rectSize.height * 0.17f),
        maxWidth = rectSize.width * 0.88f,
        style =
          TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (compSize * 0.135f).coerceIn(8f, 16f).sp / density,
            color = outColor,
          ),
      )
    }

    ComponentType.VECTOR2_SPLIT -> {
      val xVal = (comp.runtime.outputs["x"] as? SignalValue.NumberVal)?.value ?: 0.0
      val yVal = (comp.runtime.outputs["y"] as? SignalValue.NumberVal)?.value ?: 0.0
      val isActive = xVal != 0.0 || yVal != 0.0
      drawRoundRect(
        color = SurfacePanel,
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
      )
      drawRoundRect(
        color =
          when {
            isSelected -> AccentCyan
            isActive -> NodeVectorPurple.copy(alpha = 0.85f)
            else -> BorderSubtle
          },
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
        style = Stroke(width = if (isSelected) 2.2f else 1.4f),
      )
      val center = Offset(rectTopLeft.x + rectSize.width / 2f, rectTopLeft.y + rectSize.height / 2f)
      drawCenteredText(
        textMeasurer = textMeasurer,
        text = comp.type.shortLabel,
        center = Offset(center.x, center.y - rectSize.height * 0.24f),
        maxWidth = rectSize.width * 0.85f,
        style =
          TextStyle(
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (compSize * 0.13f).coerceIn(8f, 15f).sp / density,
            color = NodeVectorPurple,
          ),
      )
      drawCenteredText(
        textMeasurer = textMeasurer,
        text = "X:${formatNumberClean(xVal)}",
        center = Offset(center.x, center.y + rectSize.height * 0.04f),
        maxWidth = rectSize.width * 0.88f,
        style =
          TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (compSize * 0.12f).coerceIn(8f, 14f).sp / density,
            color = NodeNumberGreen,
          ),
      )
      drawCenteredText(
        textMeasurer = textMeasurer,
        text = "Y:${formatNumberClean(yVal)}",
        center = Offset(center.x, center.y + rectSize.height * 0.27f),
        maxWidth = rectSize.width * 0.88f,
        style =
          TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (compSize * 0.12f).coerceIn(8f, 14f).sp / density,
            color = NodeNumberGreen,
          ),
      )
    }

    ComponentType.VECTOR2_COMBINER -> {
      val outVec = comp.runtime.outputs["out"] as? SignalValue.Vector2Val
      val vx = outVec?.x ?: comp.config.constA
      val vy = outVec?.y ?: comp.config.constB
      val isActive = vx != 0.0 || vy != 0.0
      drawRoundRect(
        color = SurfacePanel,
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
      )
      drawRoundRect(
        color =
          when {
            isSelected -> AccentCyan
            isActive -> NodeVectorPurple.copy(alpha = 0.85f)
            else -> BorderSubtle
          },
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
        style = Stroke(width = if (isSelected) 2.2f else 1.4f),
      )
      val center = Offset(rectTopLeft.x + rectSize.width / 2f, rectTopLeft.y + rectSize.height / 2f)
      drawCenteredText(
        textMeasurer = textMeasurer,
        text = comp.type.shortLabel,
        center = Offset(center.x, center.y - rectSize.height * 0.17f),
        maxWidth = rectSize.width * 0.86f,
        style =
          TextStyle(
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (compSize * 0.135f).coerceIn(8f, 15f).sp / density,
            color = TextSecondary,
          ),
      )
      drawCenteredText(
        textMeasurer = textMeasurer,
        text = "(${formatNumberClean(vx)},${formatNumberClean(vy)})",
        center = Offset(center.x, center.y + rectSize.height * 0.17f),
        maxWidth = rectSize.width * 0.9f,
        style =
          TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (compSize * 0.125f).coerceIn(8f, 15f).sp / density,
            color = NodeVectorPurple,
          ),
      )
    }

    ComponentType.VECTOR2_DIST_DIAGONAL,
    ComponentType.VECTOR2_DIST_STRAIGHT,
    ComponentType.VECTOR2_NORMALIZE,
    ComponentType.VECTOR2_MAGNITUDE -> {
      val outNum = (comp.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: 0.0
      val isNonZero = outNum != 0.0
      drawRoundRect(
        color = SurfacePanel,
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
      )
      drawRoundRect(
        color =
          when {
            isSelected -> AccentCyan
            isNonZero -> NodeVectorPurple.copy(alpha = 0.85f)
            else -> BorderSubtle
          },
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
        style = Stroke(width = if (isSelected) 2.2f else 1.4f),
      )
      val center = Offset(rectTopLeft.x + rectSize.width / 2f, rectTopLeft.y + rectSize.height / 2f)
      drawCenteredText(
        textMeasurer = textMeasurer,
        text = comp.type.shortLabel,
        center = Offset(center.x, center.y - rectSize.height * 0.17f),
        maxWidth = rectSize.width * 0.86f,
        style =
          TextStyle(
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (compSize * 0.135f).coerceIn(8f, 15f).sp / density,
            color = NodeVectorPurple,
          ),
      )
      drawCenteredText(
        textMeasurer = textMeasurer,
        text = formatNumberClean(outNum),
        center = Offset(center.x, center.y + rectSize.height * 0.17f),
        maxWidth = rectSize.width * 0.88f,
        style =
          TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (compSize * 0.16f).coerceIn(9f, 19f).sp / density,
            color = NodeNumberGreen,
          ),
      )
    }

    ComponentType.TOUCHSCREEN -> {
      val tx = comp.runtime.touchX
      val ty = comp.runtime.touchY
      val isNonZero = tx != 0.0 || ty != 0.0
      drawRoundRect(
        color = SurfacePanel,
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
      )
      drawRoundRect(
        color =
          when {
            isSelected -> AccentCyan
            isNonZero -> NodeVectorPurple.copy(alpha = 0.85f)
            else -> BorderSubtle
          },
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
        style = Stroke(width = if (isSelected) 2.2f else 1.4f),
      )

      val center = Offset(rectTopLeft.x + rectSize.width / 2f, rectTopLeft.y + rectSize.height / 2f)
      val reticleCenter = Offset(center.x, center.y - rectSize.height * 0.12f)
      val reticleR = rectSize.width * 0.14f
      drawCircle(
        color = NodeVectorPurple,
        radius = reticleR,
        center = reticleCenter,
        style = Stroke(width = 1.6f),
      )
      drawLine(
        color = NodeVectorPurple,
        start = Offset(reticleCenter.x - reticleR * 1.45f, reticleCenter.y),
        end = Offset(reticleCenter.x + reticleR * 1.45f, reticleCenter.y),
        strokeWidth = 1.4f,
      )
      drawLine(
        color = NodeVectorPurple,
        start = Offset(reticleCenter.x, reticleCenter.y - reticleR * 1.45f),
        end = Offset(reticleCenter.x, reticleCenter.y + reticleR * 1.45f),
        strokeWidth = 1.4f,
      )
      drawCircle(
        color = ActionConfirmGreen,
        radius = 2.4f,
        center = reticleCenter,
      )

      drawCenteredText(
        textMeasurer = textMeasurer,
        text = "(${formatNumberClean(tx)},${formatNumberClean(ty)})",
        center = Offset(center.x, center.y + rectSize.height * 0.25f),
        maxWidth = rectSize.width * 0.9f,
        style =
          TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (compSize * 0.105f).coerceIn(7f, 13f).sp / density,
            color = if (isNonZero) NodeVectorPurple else TextSecondary,
          ),
      )
    }

    ComponentType.TOUCHSCREEN_COMPONENT -> {
      val tx = comp.runtime.touchX
      val ty = comp.runtime.touchY
      val isNonZero = tx != 0.0 || ty != 0.0
      drawRoundRect(
        color = SurfacePanel,
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
      )
      drawRoundRect(
        color =
          when {
            isSelected -> AccentCyan
            isNonZero -> NodeVectorPurple.copy(alpha = 0.88f)
            else -> BorderSubtle
          },
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
        style = Stroke(width = if (isSelected) 2.2f else 1.4f),
      )

      val center = Offset(rectTopLeft.x + rectSize.width / 2f, rectTopLeft.y + rectSize.height / 2f)
      val padSize = Size(rectSize.width * 0.44f, rectSize.height * 0.28f)
      val padTopLeft = Offset(center.x - padSize.width / 2f, center.y - rectSize.height * 0.26f)
      drawRoundRect(
        color = AmoledBlack,
        topLeft = padTopLeft,
        size = padSize,
        cornerRadius = CornerRadius(compSize * 0.04f),
      )
      drawRoundRect(
        color = NodeVectorPurple,
        topLeft = padTopLeft,
        size = padSize,
        cornerRadius = CornerRadius(compSize * 0.04f),
        style = Stroke(width = 1.4f),
      )
      drawCenteredText(
        textMeasurer = textMeasurer,
        text = "TPAD",
        center = Offset(center.x, padTopLeft.y + padSize.height / 2f),
        maxWidth = padSize.width * 0.9f,
        style =
          TextStyle(
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (compSize * 0.105f).coerceIn(7f, 12f).sp / density,
            color = NodeVectorPurple,
          ),
      )
      drawCenteredText(
        textMeasurer = textMeasurer,
        text = "(${formatNumberClean(tx)},${formatNumberClean(ty)})",
        center = Offset(center.x, center.y + rectSize.height * 0.24f),
        maxWidth = rectSize.width * 0.9f,
        style =
          TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (compSize * 0.105f).coerceIn(7f, 13f).sp / density,
            color = if (isNonZero) NodeVectorPurple else TextSecondary,
          ),
      )
    }

    ComponentType.UI_PLACER -> {
      val active = comp.runtime.uiButtonActive
      drawRoundRect(
        color = SurfacePanel,
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
      )
      drawRoundRect(
        color = if (isSelected) AccentCyan else if (active) NodeBoolOrange else AccentCyan.copy(alpha = 0.72f),
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
        style = Stroke(width = if (isSelected || active) 2.2f else 1.4f),
      )
      val center = Offset(rectTopLeft.x + rectSize.width / 2f, rectTopLeft.y + rectSize.height / 2f)
      val hudBoxSize = Size(rectSize.width * 0.56f, rectSize.height * 0.34f)
      val hudTopLeft = Offset(center.x - hudBoxSize.width / 2f, center.y - rectSize.height * 0.24f)
      drawRoundRect(
        color = if (active) NodeBoolOrange.copy(alpha = 0.25f) else AmoledBlack,
        topLeft = hudTopLeft,
        size = hudBoxSize,
        cornerRadius = CornerRadius(compSize * 0.05f),
      )
      drawRoundRect(
        color = if (active) NodeBoolOrange else AccentCyan,
        topLeft = hudTopLeft,
        size = hudBoxSize,
        cornerRadius = CornerRadius(compSize * 0.05f),
        style = Stroke(width = 1.5f),
      )
      drawCenteredText(
        textMeasurer = textMeasurer,
        text = "UI",
        center = Offset(center.x, hudTopLeft.y + hudBoxSize.height / 2f),
        maxWidth = hudBoxSize.width * 0.9f,
        style =
          TextStyle(
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (compSize * 0.125f).coerceIn(8f, 14f).sp / density,
            color = if (active) NodeBoolOrange else AccentCyan,
          ),
      )
      drawCenteredText(
        textMeasurer = textMeasurer,
        text = if (comp.config.uiPlacerHoldable) "HOLD" else "TOGGLE",
        center = Offset(center.x, center.y + rectSize.height * 0.24f),
        maxWidth = rectSize.width * 0.9f,
        style =
          TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (compSize * 0.105f).coerceIn(7f, 12f).sp / density,
            color = if (active) NodeBoolOrange else TextSecondary,
          ),
      )
    }

    ComponentType.SCREEN_UI -> {
      val tintColor =
        resolveHexSignalColor(comp.runtime.inputs["color"])
          ?: hexToComposeColor(comp.config.screenUiDefaultHex, AccentCyan)
      val valSig = comp.runtime.inputs["value"]
      val displayText =
        if (valSig != null && valSig != SignalValue.Unconnected) valSig.formatShort() else "--"
      drawRoundRect(
        color = SurfacePanel,
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
      )
      drawRoundRect(
        color = if (isSelected) AccentCyan else tintColor,
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
        style = Stroke(width = if (isSelected) 2.2f else 1.5f),
      )
      val center = Offset(rectTopLeft.x + rectSize.width / 2f, rectTopLeft.y + rectSize.height / 2f)
      val hudBoxSize = Size(rectSize.width * 0.72f, rectSize.height * 0.42f)
      val hudTopLeft = Offset(center.x - hudBoxSize.width / 2f, center.y - rectSize.height * 0.26f)
      drawRoundRect(
        color = tintColor.copy(alpha = 0.14f),
        topLeft = hudTopLeft,
        size = hudBoxSize,
        cornerRadius = CornerRadius(compSize * 0.05f),
      )
      drawRoundRect(
        color = tintColor.copy(alpha = 0.85f),
        topLeft = hudTopLeft,
        size = hudBoxSize,
        cornerRadius = CornerRadius(compSize * 0.05f),
        style = Stroke(width = 1.2f),
      )
      drawCenteredText(
        textMeasurer = textMeasurer,
        text = displayText.take(8),
        center = Offset(center.x, hudTopLeft.y + hudBoxSize.height / 2f),
        maxWidth = hudBoxSize.width * 0.92f,
        style =
          TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (compSize * 0.11f).coerceIn(7f, 13f).sp / density,
            color = tintColor,
          ),
      )
      drawCenteredText(
        textMeasurer = textMeasurer,
        text = "SCREEN UI",
        center = Offset(center.x, center.y + rectSize.height * 0.28f),
        maxWidth = rectSize.width * 0.92f,
        style =
          TextStyle(
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (compSize * 0.092f).coerceIn(6.5f, 11f).sp / density,
            color = TextSecondary,
          ),
      )
    }

    ComponentType.SOURCE_INPUT,
    ComponentType.SOURCE_OUTPUT -> {
      val sig =
        if (comp.type == ComponentType.SOURCE_INPUT) {
          comp.runtime.outputs["out"] ?: SignalValue.Unconnected
        } else {
          comp.runtime.inputs["in"] ?: SignalValue.Unconnected
        }
      val hasSignal = sig != SignalValue.Unconnected
      val boundType = comp.runtime.vehicleBoundSignalType
      val accentColor = boundType?.color ?: AccentCyan
      val tagLabel = if (comp.connectionTag.isNotBlank()) "#${comp.connectionTag}" else "VEH"
      drawRoundRect(
        color = SurfacePanel,
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
      )
      drawRoundRect(
        color =
          when {
            isSelected -> AccentCyan
            boundType != null -> boundType.color.copy(alpha = 0.85f)
            hasSignal -> AccentCyan.copy(alpha = 0.8f)
            else -> BorderSubtle
          },
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = corner,
        style = Stroke(width = if (isSelected) 2.2f else 1.4f),
      )
      val center = Offset(rectTopLeft.x + rectSize.width / 2f, rectTopLeft.y + rectSize.height / 2f)
      drawCenteredText(
        textMeasurer = textMeasurer,
        text = comp.type.shortLabel,
        center = Offset(center.x, center.y - rectSize.height * 0.24f),
        maxWidth = rectSize.width * 0.88f,
        style =
          TextStyle(
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (compSize * 0.125f).coerceIn(8f, 14f).sp / density,
            color = accentColor,
          ),
      )
      drawCenteredText(
        textMeasurer = textMeasurer,
        text = tagLabel,
        center = Offset(center.x, center.y + rectSize.height * 0.01f),
        maxWidth = rectSize.width * 0.88f,
        style =
          TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (compSize * 0.115f).coerceIn(7f, 13f).sp / density,
            color = if (comp.connectionTag.isNotBlank()) TextSecondary else TextMuted,
          ),
      )
      drawCenteredText(
        textMeasurer = textMeasurer,
        text = if (hasSignal) sig.formatShort().take(9) else (boundType?.displayName ?: "Uni"),
        center = Offset(center.x, center.y + rectSize.height * 0.26f),
        maxWidth = rectSize.width * 0.88f,
        style =
          TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (compSize * 0.12f).coerceIn(7.5f, 13.5f).sp / density,
            color = if (hasSignal) accentColor else TextMuted,
          ),
      )
    }
  }
}

private fun DrawScope.drawBackendOverviewTag(
  comp: CircuitComponent,
  wires: List<Wire>,
  topLeft: Offset,
  compSize: Float,
  isSelected: Boolean,
  textMeasurer: TextMeasurer,
) {
  val overview = describeComponentBackend(comp, wires)
  val tagLine1 = overview.functionSummary.take(36)
  val tagLine2 =
    if (overview.fallbacksSummary != "None") {
      "FB: ${overview.fallbacksSummary.take(32)}"
    } else {
      overview.stateSummary.take(34)
    }
  val text = "$tagLine1\n$tagLine2"
  val style =
    TextStyle(
      fontFamily = JetBrainsMonoFontFamily,
      fontSize = 8.sp,
      lineHeight = 10.sp,
      color = TextPrimary,
    )
  val measured = textMeasurer.measure(text = text, style = style, maxLines = 2)
  val boxW = measured.size.width + 10f
  val boxH = measured.size.height + 6f
  val tagTopLeft =
    Offset(
      x = topLeft.x + compSize / 2f - boxW / 2f,
      y = topLeft.y + compSize + 3f,
    )
  drawRoundRect(
    color = SurfacePanel.copy(alpha = 0.94f),
    topLeft = tagTopLeft,
    size = Size(boxW, boxH),
    cornerRadius = CornerRadius(6f),
  )
  drawRoundRect(
    color = if (isSelected) AccentCyan else NodeVectorPurple.copy(alpha = 0.7f),
    topLeft = tagTopLeft,
    size = Size(boxW, boxH),
    cornerRadius = CornerRadius(6f),
    style = Stroke(width = if (isSelected) 1.6f else 1f),
  )
  drawText(
    textLayoutResult = measured,
    topLeft = Offset(tagTopLeft.x + 5f, tagTopLeft.y + 3f),
  )
}

private fun DrawScope.drawPendingPreview(
  pending: PendingBuildPlacement,
  origin: Offset,
  cellPx: Float,
  textMeasurer: TextMeasurer,
) {
  val spanPx = pending.type.gridSpan * cellPx
  val topLeft = Offset(origin.x + pending.gridX * cellPx, origin.y + pending.gridY * cellPx)
  val pad = spanPx * 0.05f
  val rectTopLeft = Offset(topLeft.x + pad, topLeft.y + pad)
  val rectSize = Size(spanPx - pad * 2f, spanPx - pad * 2f)
  val accent = if (pending.isValidSpot) ActionConfirmGreen else ErrorRed

  drawRoundRect(
    color = accent.copy(alpha = 0.14f),
    topLeft = rectTopLeft,
    size = rectSize,
    cornerRadius = CornerRadius(spanPx * 0.08f),
  )
  drawRoundRect(
    color = accent,
    topLeft = rectTopLeft,
    size = rectSize,
    cornerRadius = CornerRadius(spanPx * 0.08f),
    style =
      Stroke(
        width = 2.5f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
      ),
  )

  drawCenteredText(
    textMeasurer = textMeasurer,
    text = pending.type.shortLabel,
    center = Offset(rectTopLeft.x + rectSize.width / 2f, rectTopLeft.y + rectSize.height / 2f),
    maxWidth = rectSize.width * 0.85f,
    style =
      TextStyle(
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (spanPx * 0.15f).coerceIn(10f, 18f).sp / density,
        color = accent,
      ),
  )

  // Show port indicators on preview so user sees rotation clearly before confirming
  for (port in pending.type.ports) {
    val (rx, ry) = rotateNormCoords(port.normX, port.normY, pending.rotationSteps)
    val pos = Offset(topLeft.x + rx * spanPx, topLeft.y + ry * spanPx)
    if (port.vehicleConnectionOnly) {
      if (port.direction == NodeDirection.INPUT) {
        drawCircle(color = ActionCancelGray, radius = 6f, center = pos)
      } else {
        drawCircle(color = AmoledBlack, radius = 6f, center = pos)
        drawCircle(color = ActionCancelGray, radius = 6f, center = pos, style = Stroke(width = 2f))
      }
      continue
    }
    val isRainbow = port.signalType == SignalType.RGB
    val isDualRgbHex = port.extraAcceptedTypes.contains(SignalType.RGB)
    if (port.direction == NodeDirection.INPUT) {
      when {
        isRainbow ->
          drawCircle(
            brush = Brush.sweepGradient(colors = RainbowColors, center = pos),
            radius = 6f,
            center = pos,
          )
        isDualRgbHex -> {
          drawCircle(color = NodeHexOrange, radius = 6f, center = pos)
          drawCircle(
            brush = Brush.sweepGradient(colors = RainbowColors, center = pos),
            radius = 6f,
            center = pos,
            style = Stroke(width = 2.2f),
          )
        }
        else -> drawCircle(color = port.signalType.color, radius = 6f, center = pos)
      }
    } else {
      drawCircle(color = AmoledBlack, radius = 6f, center = pos)
      if (isRainbow) {
        drawCircle(
          brush = Brush.sweepGradient(colors = RainbowColors, center = pos),
          radius = 6f,
          center = pos,
          style = Stroke(width = 2f),
        )
      } else {
        drawCircle(color = port.signalType.color, radius = 6f, center = pos, style = Stroke(width = 2f))
      }
    }
  }
}

private fun DrawScope.drawWiringNodes(
  ports: List<ScreenPortPosition>,
  selectedOrigin: NodeRef?,
  dragStart: NodeRef?,
  dragCurrentPos: Offset?,
  components: List<CircuitComponent>,
  textMeasurer: TextMeasurer,
) {
  val dotRadius = 7.5f
  val compMap = components.associateBy { it.id }

  // Draw live drag wire if dragging from a node
  if (dragStart != null && dragCurrentPos != null) {
    val startPort = ports.find { it.nodeRef == dragStart }
    if (startPort != null) {
      val hoveredTarget =
        ports
          .minByOrNull {
            hypot(it.screenPos.x - dragCurrentPos.x, it.screenPos.y - dragCurrentPos.y)
          }
          ?.takeIf {
            hypot(it.screenPos.x - dragCurrentPos.x, it.screenPos.y - dragCurrentPos.y) <= 36f &&
              it.nodeRef != dragStart
          }

      val isValidHover =
        if (hoveredTarget != null) {
          val cA = compMap[startPort.component.id]
          val cB = compMap[hoveredTarget.component.id]
          cA != null &&
            cB != null &&
            (CircuitSimulator.validateWire(cA, startPort.port, cB, hoveredTarget.port) is
              WireValidationResult.Valid)
        } else {
          true
        }

      val endPoint = hoveredTarget?.screenPos ?: dragCurrentPos
      val useRainbowDrag = isValidHover && startPort.port.signalType == SignalType.RGB
      val lineColor =
        if (!isValidHover) ErrorRed else startPort.port.signalType.color

      if (useRainbowDrag) {
        val gradEnd =
          if (hypot(endPoint.x - startPort.screenPos.x, endPoint.y - startPort.screenPos.y) < 1f) {
            Offset(startPort.screenPos.x + 1f, startPort.screenPos.y + 1f)
          } else {
            endPoint
          }
        val rainbowBrush = Brush.linearGradient(colors = RainbowColors, start = startPort.screenPos, end = gradEnd)
        drawLine(
          brush = rainbowBrush,
          alpha = 0.3f,
          start = startPort.screenPos,
          end = endPoint,
          strokeWidth = 7f,
          cap = StrokeCap.Round,
        )
        drawLine(
          brush = rainbowBrush,
          start = startPort.screenPos,
          end = endPoint,
          strokeWidth = 2.8f,
          cap = StrokeCap.Round,
        )
      } else {
        drawLine(
          color = lineColor.copy(alpha = 0.3f),
          start = startPort.screenPos,
          end = endPoint,
          strokeWidth = 7f,
          cap = StrokeCap.Round,
        )
        drawLine(
          color = lineColor,
          start = startPort.screenPos,
          end = endPoint,
          strokeWidth = 2.8f,
          cap = StrokeCap.Round,
        )
      }
    }
  }

  for (item in ports) {
    val isVehicleOnly = item.port.vehicleConnectionOnly
    val isSelected = !isVehicleOnly && (item.nodeRef == selectedOrigin || item.nodeRef == dragStart)
    val nodeColor = if (isVehicleOnly) ActionCancelGray else item.port.signalType.color
    val isRainbow = !isVehicleOnly && item.port.signalType == SignalType.RGB
    val isDualRgbHex = !isVehicleOnly && item.port.extraAcceptedTypes.contains(SignalType.RGB)

    if (isSelected) {
      if (isRainbow) {
        drawCircle(
          brush = Brush.sweepGradient(colors = RainbowColors, center = item.screenPos),
          alpha = 0.28f,
          radius = dotRadius * 2.1f,
          center = item.screenPos,
        )
      } else {
        drawCircle(
          color = nodeColor.copy(alpha = 0.28f),
          radius = dotRadius * 2.1f,
          center = item.screenPos,
        )
      }
      drawCircle(
        color = AccentCyan,
        radius = dotRadius * 1.6f,
        center = item.screenPos,
        style = Stroke(width = 2f),
      )
    }

    // Filled dot = Input, Hollow dot = Output; Vehicle Connection nodes render grayed out
    if (isVehicleOnly) {
      if (item.port.direction == NodeDirection.INPUT) {
        drawCircle(
          color = ActionCancelGray.copy(alpha = 0.72f),
          radius = dotRadius,
          center = item.screenPos,
        )
        drawCircle(
          color = TextMuted,
          radius = dotRadius,
          center = item.screenPos,
          style = Stroke(width = 1.6f),
        )
      } else {
        drawCircle(
          color = AmoledBlack,
          radius = dotRadius,
          center = item.screenPos,
        )
        drawCircle(
          color = ActionCancelGray.copy(alpha = 0.78f),
          radius = dotRadius,
          center = item.screenPos,
          style = Stroke(width = 2.2f),
        )
      }
    } else if (item.port.direction == NodeDirection.INPUT) {
      when {
        isRainbow ->
          drawCircle(
            brush = Brush.sweepGradient(colors = RainbowColors, center = item.screenPos),
            radius = dotRadius,
            center = item.screenPos,
          )
        isDualRgbHex -> {
          drawCircle(
            color = NodeHexOrange,
            radius = dotRadius,
            center = item.screenPos,
          )
          drawCircle(
            brush = Brush.sweepGradient(colors = RainbowColors, center = item.screenPos),
            radius = dotRadius,
            center = item.screenPos,
            style = Stroke(width = 2.5f),
          )
        }
        else ->
          drawCircle(
            color = nodeColor,
            radius = dotRadius,
            center = item.screenPos,
          )
      }
    } else {
      drawCircle(
        color = AmoledBlack,
        radius = dotRadius,
        center = item.screenPos,
      )
      if (isRainbow) {
        drawCircle(
          brush = Brush.sweepGradient(colors = RainbowColors, center = item.screenPos),
          radius = dotRadius,
          center = item.screenPos,
          style = Stroke(width = 2.6f),
        )
      } else {
        drawCircle(
          color = nodeColor,
          radius = dotRadius,
          center = item.screenPos,
          style = Stroke(width = 2.6f),
        )
      }
    }

    // Small name beside the dot
    val labelLayout =
      textMeasurer.measure(
        text = item.port.label,
        style =
          TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 10.sp,
            color =
              when {
                isVehicleOnly -> TextMuted
                isRainbow -> NodeRgbCyan
                else -> nodeColor
              },
          ),
      )
    val labelOffset =
      when {
        item.outwardNormal.x < -0.5f ->
          Offset(
            x = item.screenPos.x - dotRadius - 5f - labelLayout.size.width,
            y = item.screenPos.y - labelLayout.size.height / 2f,
          )
        item.outwardNormal.x > 0.5f ->
          Offset(
            x = item.screenPos.x + dotRadius + 5f,
            y = item.screenPos.y - labelLayout.size.height / 2f,
          )
        item.outwardNormal.y < -0.5f ->
          Offset(
            x = item.screenPos.x - labelLayout.size.width / 2f,
            y = item.screenPos.y - dotRadius - 4f - labelLayout.size.height,
          )
        else ->
          Offset(
            x = item.screenPos.x - labelLayout.size.width / 2f,
            y = item.screenPos.y + dotRadius + 4f,
          )
      }
    drawText(textLayoutResult = labelLayout, topLeft = labelOffset)
  }
}

private fun DrawScope.drawCenteredText(
  textMeasurer: TextMeasurer,
  text: String,
  center: Offset,
  maxWidth: Float,
  style: TextStyle,
) {
  val measured = textMeasurer.measure(text = text, style = style, maxLines = 1)
  val x = center.x - measured.size.width / 2f
  val y = center.y - measured.size.height / 2f
  drawText(
    textLayoutResult = measured,
    topLeft = Offset(x.coerceAtLeast(center.x - maxWidth / 2f), y),
  )
}
