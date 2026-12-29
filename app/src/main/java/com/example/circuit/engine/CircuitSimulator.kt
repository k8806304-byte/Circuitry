package com.example.circuit.engine

import com.example.circuit.model.CircuitComponent
import com.example.circuit.model.ComponentType
import com.example.circuit.model.ConstantMode
import com.example.circuit.model.NodeDirection
import com.example.circuit.model.PortSpec
import com.example.circuit.model.SignalType
import com.example.circuit.model.SignalValue
import com.example.circuit.model.Wire
import com.example.circuit.model.formatNumberClean
import com.example.circuit.model.normalizeHexColor
import com.example.circuit.model.parseHexToRgb
import com.example.circuit.model.rgbToHex
import com.example.circuit.model.roundMax3Decimals
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.round

sealed interface WireValidationResult {
  data class Valid(
    val outputComponentId: String,
    val outputPortId: String,
    val inputComponentId: String,
    val inputPortId: String,
  ) : WireValidationResult

  data class Invalid(val reason: String) : WireValidationResult
}

object CircuitSimulator {

  fun validateWire(
    compA: CircuitComponent,
    portA: PortSpec,
    compB: CircuitComponent,
    portB: PortSpec,
  ): WireValidationResult {
    if (compA.id == compB.id) {
      return WireValidationResult.Invalid("Cannot wire a component to itself")
    }
    if (portA.direction == portB.direction) {
      val msg =
        if (portA.direction == NodeDirection.INPUT) {
          "Cannot connect Input to Input"
        } else {
          "Cannot connect Output to Output"
        }
      return WireValidationResult.Invalid(msg)
    }

    val (outComp, outPort, inComp, inPort) =
      if (portA.direction == NodeDirection.OUTPUT) {
        Quad(compA, portA, compB, portB)
      } else {
        Quad(compB, portB, compA, portA)
      }

    if (outPort.vehicleConnectionOnly || inPort.vehicleConnectionOnly) {
      return WireValidationResult.Invalid("Vehicle connection node only (use Connections)")
    }

    if (!inPort.accepts(outPort.signalType)) {
      val acceptedDesc =
        if (inPort.extraAcceptedTypes.isEmpty()) {
          inPort.signalType.displayName
        } else {
          (listOf(inPort.signalType) + inPort.extraAcceptedTypes).joinToString("/") { it.displayName }
        }
      return WireValidationResult.Invalid(
        "Type mismatch: ${outPort.signalType.displayName} cannot connect to $acceptedDesc",
      )
    }

    return WireValidationResult.Valid(
      outputComponentId = outComp.id,
      outputPortId = outPort.id,
      inputComponentId = inComp.id,
      inputPortId = inPort.id,
    )
  }

  fun arePortsWireCompatible(outPort: PortSpec, inPort: PortSpec): Boolean =
    !outPort.vehicleConnectionOnly && !inPort.vehicleConnectionOnly && inPort.accepts(outPort.signalType)

  private data class Quad(
    val outComp: CircuitComponent,
    val outPort: PortSpec,
    val inComp: CircuitComponent,
    val inPort: PortSpec,
  )

  fun step(
    components: List<CircuitComponent>,
    wires: List<Wire>,
    nowMs: Long,
  ): List<CircuitComponent> {
    if (components.isEmpty()) return components

    val stateMap = components.associateBy { it.id }.toMutableMap()
    val wiresByTarget = wires.associateBy { it.toComponentId to it.toPortId }

    // 1. Update momentary Button & Dual Button timers first
    for ((id, comp) in stateMap) {
      if (comp.type == ComponentType.BUTTON && !comp.config.buttonToggleable) {
        val active = comp.runtime.buttonPulseUntilMs > nowMs
        if (active != comp.runtime.buttonActive) {
          stateMap[id] = comp.copy(runtime = comp.runtime.copy(buttonActive = active))
        }
      } else if (comp.type == ComponentType.DUAL_BUTTON) {
        val activeA =
          if (comp.config.dualButtonAToggleable) {
            comp.runtime.dualActiveA
          } else {
            comp.runtime.dualPulseUntilAMs > nowMs
          }
        val activeB =
          if (comp.config.dualButtonBToggleable) {
            comp.runtime.dualActiveB
          } else {
            comp.runtime.dualPulseUntilBMs > nowMs
          }
        if (activeA != comp.runtime.dualActiveA || activeB != comp.runtime.dualActiveB) {
          stateMap[id] =
            comp.copy(runtime = comp.runtime.copy(dualActiveA = activeA, dualActiveB = activeB))
        }
      }
    }

    // 2. Propagate combinational logic until stable
    propagateCombinational(components, wiresByTarget, stateMap)

    // 3. Process Signal Edge detectors (convert rising Bool input into a clean single visible pulse)
    var edgeChanged = false
    for (comp in components) {
      if (comp.type != ComponentType.SIGNAL_EDGE) continue
      val current = stateMap[comp.id] ?: continue
      val resolvedInputs = resolveInputs(current, wiresByTarget, stateMap)
      val inVal = (resolvedInputs["in"] as? SignalValue.BoolVal)?.value ?: false
      val rising = !current.runtime.prevEdgeInput && inVal
      val pulseUntil = if (rising) nowMs + 220L else current.runtime.edgePulseUntilMs
      val activePulse = rising || (pulseUntil > nowMs)

      if (
        activePulse != current.runtime.edgePulseActive ||
          inVal != current.runtime.prevEdgeInput
      ) {
        edgeChanged = true
      }

      stateMap[comp.id] =
        current.copy(
          runtime =
            current.runtime.copy(
              inputs = resolvedInputs,
              prevEdgeInput = inVal,
              edgePulseActive = activePulse,
              edgePulseUntilMs = pulseUntil,
              edgeFlashUntilMs = pulseUntil,
              outputs = mapOf("out" to SignalValue.BoolVal(activePulse)),
            ),
        )
    }

    if (edgeChanged) {
      propagateCombinational(components, wiresByTarget, stateMap)
    }

    // 4. Process Counter sequential updates (+1 rising edge and Rst) once per tick
    var sequentialChanged = false
    for (comp in components) {
      if (comp.type != ComponentType.COUNTER) continue
      val current = stateMap[comp.id] ?: continue
      val resolvedInputs = resolveInputs(current, wiresByTarget, stateMap)
      val incVal = (resolvedInputs["inc"] as? SignalValue.BoolVal)?.value ?: false
      val rstVal = (resolvedInputs["rst"] as? SignalValue.BoolVal)?.value ?: false

      var newCount = roundMax3Decimals(current.runtime.counterValue)
      if (rstVal) {
        newCount = roundMax3Decimals(current.config.counterDefault)
      } else if (!current.runtime.prevIncSignal && incVal) {
        newCount = roundMax3Decimals(newCount + current.config.counterStep)
      }

      if (
        newCount != current.runtime.counterValue ||
          incVal != current.runtime.prevIncSignal
      ) {
        sequentialChanged = true
      }

      stateMap[comp.id] =
        current.copy(
          runtime =
            current.runtime.copy(
              inputs = resolvedInputs,
              counterValue = newCount,
              prevIncSignal = incVal,
              outputs = mapOf("out" to SignalValue.NumberVal(newCount)),
            ),
        )
    }

    // 4b. Process 1-Bit Memory (permanent):
    // Sav stores Val permanently; Rel latches saved value onto Out (stays released after Rel turns off
    // and only changes when Rel triggers again with a new saved value, or on Rst);
    // Rst restores saved value to configured Default Value (default Undefined).
    for (comp in components) {
      if (comp.type != ComponentType.MEMORY_1BIT) continue
      val current = stateMap[comp.id] ?: continue
      val resolvedInputs = resolveInputs(current, wiresByTarget, stateMap)
      val valSig = resolvedInputs["val"] ?: SignalValue.Unconnected
      val saveSig = (resolvedInputs["save"] as? SignalValue.BoolVal)?.value ?: false
      val rstSig = (resolvedInputs["rst"] as? SignalValue.BoolVal)?.value ?: false
      val relSig = (resolvedInputs["rel"] as? SignalValue.BoolVal)?.value ?: false

      val newSaved =
        when {
          rstSig -> current.config.memoryDefaultSignal()
          saveSig && valSig != SignalValue.Unconnected -> valSig
          else -> current.runtime.savedMemoryValue
        }
      val newReleased =
        when {
          rstSig -> if (relSig) newSaved else SignalValue.Unconnected
          relSig -> newSaved
          else -> current.runtime.releasedMemoryValue
        }

      if (
        newSaved != current.runtime.savedMemoryValue ||
          newReleased != current.runtime.releasedMemoryValue ||
          newReleased != current.runtime.outputs["out"]
      ) {
        sequentialChanged = true
      }

      stateMap[comp.id] =
        current.copy(
          runtime =
            current.runtime.copy(
              inputs = resolvedInputs,
              savedMemoryValue = newSaved,
              releasedMemoryValue = newReleased,
              outputs = mapOf("out" to newReleased),
            ),
        )
    }

    // 4c. Process 8-Bit Memory (permanent, 8 addressable slots 1..8):
    // Addr selects slot 1..8 (wired Number or config.memory8Address fallback);
    // Clr=TRUE clears ONLY the current active address;
    // Set (non-Unconnected Universal) permanently writes to the current active address;
    // Out continuously emits the value stored at the current active address.
    for (comp in components) {
      if (comp.type != ComponentType.MEMORY_8BIT) continue
      val current = stateMap[comp.id] ?: continue
      val resolvedInputs = resolveInputs(current, wiresByTarget, stateMap)
      val addrRaw =
        (resolvedInputs["addr"] as? SignalValue.NumberVal)?.value
          ?: current.config.memory8Address.coerceIn(1, 8).toDouble()
      val addr = round(addrRaw).toInt().coerceIn(1, 8)
      val clrSig = (resolvedInputs["clr"] as? SignalValue.BoolVal)?.value ?: false
      val setSig = resolvedInputs["set"] ?: SignalValue.Unconnected

      val nextSlots = current.runtime.memory8Slots.toMutableMap()
      if (clrSig) {
        nextSlots.remove(addr)
      } else if (setSig != SignalValue.Unconnected) {
        nextSlots[addr] = setSig
      }
      val outVal = nextSlots[addr] ?: SignalValue.Unconnected

      if (
        nextSlots != current.runtime.memory8Slots ||
          outVal != current.runtime.outputs["out"]
      ) {
        sequentialChanged = true
      }

      stateMap[comp.id] =
        current.copy(
          runtime =
            current.runtime.copy(
              inputs = resolvedInputs,
              memory8Slots = nextSlots.toMap(),
              outputs = mapOf("out" to outVal),
            ),
        )
    }

    // 5. Re-propagate if any sequential counter or memory changed so downstream nodes update immediately
    if (sequentialChanged) {
      propagateCombinational(components, wiresByTarget, stateMap)
    }

    // 6. Update Display components (Screen & 8x8 Screen) final visual state
    for (comp in components) {
      val current = stateMap[comp.id] ?: continue
      val resolvedInputs = resolveInputs(current, wiresByTarget, stateMap)
      if (current.type == ComponentType.SCREEN_8X8) {
        val resolution =
          when (current.config.screen8x8Resolution) {
            8, 16, 32, 64 -> current.config.screen8x8Resolution
            else -> 8
          }
        val newPixels =
          if (current.config.screen8x8UseVector2Input) {
            val hasVec = wiresByTarget.containsKey(current.id to "vec")
            val vecVal = resolvedInputs["vec"] as? SignalValue.Vector2Val
            if (!hasVec || vecVal == null) {
              if (current.config.screen8x8KeepTrail) current.runtime.litPixels else emptySet()
            } else {
              val px = floor(vecVal.x).toInt()
              val py = floor(vecVal.y).toInt()
              val targetSet =
                if (current.config.screen8x8KeepTrail) {
                  current.runtime.litPixels.toMutableSet()
                } else {
                  mutableSetOf()
                }
              if (px in 0 until resolution && py in 0 until resolution) {
                targetSet.add(px to py)
              }
              targetSet
            }
          } else {
            val hasX = wiresByTarget.containsKey(current.id to "x")
            val hasY = wiresByTarget.containsKey(current.id to "y")
            if (!hasX && !hasY) {
              if (current.config.screen8x8KeepTrail) current.runtime.litPixels else emptySet()
            } else {
              val rawX = (resolvedInputs["x"] as? SignalValue.NumberVal)?.value ?: 0.0
              val rawY = (resolvedInputs["y"] as? SignalValue.NumberVal)?.value ?: 0.0
              val px = floor(rawX).toInt()
              val py = floor(rawY).toInt()
              val targetSet =
                if (current.config.screen8x8KeepTrail) {
                  current.runtime.litPixels.toMutableSet()
                } else {
                  mutableSetOf()
                }
              if (px in 0 until resolution && py in 0 until resolution) {
                targetSet.add(px to py)
              }
              targetSet
            }
          }
        stateMap[comp.id] =
          current.copy(
            runtime =
              current.runtime.copy(
                inputs = resolvedInputs,
                litPixels = newPixels,
              ),
          )
      } else if (current.type == ComponentType.SCREEN || current.type == ComponentType.LAMP) {
        stateMap[comp.id] =
          current.copy(runtime = current.runtime.copy(inputs = resolvedInputs))
      }
    }

    return components.map { stateMap[it.id] ?: it }
  }

  private fun propagateCombinational(
    components: List<CircuitComponent>,
    wiresByTarget: Map<Pair<String, String>, Wire>,
    stateMap: MutableMap<String, CircuitComponent>,
  ) {
    val maxPasses = (components.size + 2).coerceIn(3, 32)
    repeat(maxPasses) {
      var changed = false
      for (comp in components) {
        val current = stateMap[comp.id] ?: continue
        val resolvedInputs = resolveInputs(current, wiresByTarget, stateMap)
        val (newOutputs, divByZero) = evaluateOutputs(current, resolvedInputs)
        if (
          newOutputs != current.runtime.outputs ||
            resolvedInputs != current.runtime.inputs ||
            divByZero != current.runtime.divideByZero
        ) {
          stateMap[comp.id] =
            current.copy(
              runtime =
                current.runtime.copy(
                  inputs = resolvedInputs,
                  outputs = newOutputs,
                  divideByZero = divByZero,
                ),
            )
          changed = true
        }
      }
      if (!changed) return
    }
  }

  private fun resolveInputs(
    comp: CircuitComponent,
    wiresByTarget: Map<Pair<String, String>, Wire>,
    stateMap: Map<String, CircuitComponent>,
  ): Map<String, SignalValue> {
    val result = mutableMapOf<String, SignalValue>()
    for (port in comp.effectivePorts()) {
      if (port.direction != NodeDirection.INPUT) continue
      if (port.vehicleConnectionOnly) {
        result[port.id] =
          if (comp.type == ComponentType.SOURCE_INPUT) comp.runtime.vehicleInputSignal
          else SignalValue.Unconnected
        continue
      }
      val wire = wiresByTarget[comp.id to port.id]
      if (wire == null) {
        result[port.id] = SignalValue.Unconnected
      } else {
        val sourceComp = stateMap[wire.fromComponentId]
        val value = sourceComp?.runtime?.outputs?.get(wire.fromPortId) ?: SignalValue.Unconnected
        result[port.id] = value
      }
    }
    return result
  }

  private fun evaluateOutputs(
    comp: CircuitComponent,
    inputs: Map<String, SignalValue>,
  ): Pair<Map<String, SignalValue>, Boolean> {
    // Use wired number if connected; fall back to configured constant when unwired
    fun num(portId: String): Double {
      val sig = inputs[portId]
      return if (sig is SignalValue.NumberVal) {
        sig.value
      } else {
        comp.config.constNumberForPort(portId)
      }
    }

    fun bool(portId: String): Boolean =
      (inputs[portId] as? SignalValue.BoolVal)?.value ?: false

    fun str(portId: String): String =
      when (val sig = inputs[portId]) {
        is SignalValue.StringVal -> sig.value
        is SignalValue.NumberVal -> formatNumberClean(sig.value)
        is SignalValue.BoolVal -> if (sig.value) "TRUE" else "FALSE"
        is SignalValue.Vector2Val -> "(${formatNumberClean(sig.x)}, ${formatNumberClean(sig.y)})"
        else -> comp.config.constStringForPort(comp.type, portId)
      }

    fun hasValue(portId: String): Boolean {
      val sig = inputs[portId]
      if (sig != null && sig != SignalValue.Unconnected) return true
      return comp.config.constStringForPort(comp.type, portId).isNotEmpty()
    }

    return when (comp.type) {
      ComponentType.SCREEN,
      ComponentType.SCREEN_8X8,
      ComponentType.LAMP -> emptyMap<String, SignalValue>() to false

      ComponentType.BUTTON ->
        mapOf("out" to SignalValue.BoolVal(comp.runtime.buttonActive)) to false

      ComponentType.DUAL_BUTTON ->
        mapOf(
          "a" to SignalValue.BoolVal(comp.runtime.dualActiveA),
          "b" to SignalValue.BoolVal(comp.runtime.dualActiveB),
        ) to false

      ComponentType.SIGNAL_EDGE ->
        mapOf("out" to SignalValue.BoolVal(comp.runtime.edgePulseActive)) to false

      ComponentType.CONSTANT -> {
        val outVal: SignalValue =
          when (comp.config.constantMode) {
            ConstantMode.UNDEFINED -> SignalValue.Unconnected
            ConstantMode.NUMBER -> SignalValue.NumberVal(roundMax3Decimals(comp.config.constantNumber))
            ConstantMode.STRING -> SignalValue.StringVal(comp.config.constantString)
            ConstantMode.BOOL -> SignalValue.BoolVal(comp.config.constantBool)
            ConstantMode.VECTOR2 ->
              SignalValue.Vector2Val(
                roundMax3Decimals(comp.config.constantVecX),
                roundMax3Decimals(comp.config.constantVecY),
              )
            ConstantMode.HEX_COLOR ->
              SignalValue.HexColorVal(normalizeHexColor(comp.config.constantHexColor))
            ConstantMode.RGB ->
              SignalValue.RgbVal(
                comp.config.constantRgbR.coerceIn(0, 255),
                comp.config.constantRgbG.coerceIn(0, 255),
                comp.config.constantRgbB.coerceIn(0, 255),
              )
          }
        mapOf("out" to outVal) to false
      }

      ComponentType.SOURCE_INPUT ->
        mapOf("out" to (inputs["in"] ?: comp.runtime.vehicleInputSignal)) to false

      ComponentType.SOURCE_OUTPUT ->
        mapOf("out" to (inputs["in"] ?: SignalValue.Unconnected)) to false

      ComponentType.COUNTER ->
        mapOf("out" to SignalValue.NumberVal(roundMax3Decimals(comp.runtime.counterValue))) to false

      ComponentType.MEMORY_1BIT ->
        mapOf("out" to comp.runtime.releasedMemoryValue) to false

      ComponentType.MEMORY_8BIT -> {
        val addrRaw =
          (inputs["addr"] as? SignalValue.NumberVal)?.value
            ?: comp.config.memory8Address.coerceIn(1, 8).toDouble()
        val addr = round(addrRaw).toInt().coerceIn(1, 8)
        val outVal = comp.runtime.memory8Slots[addr] ?: SignalValue.Unconnected
        mapOf("out" to outVal) to false
      }

      ComponentType.RGB_SOURCE -> {
        val (r, g, b) = parseHexToRgb(comp.config.rgbSourceHex) ?: Triple(56, 189, 248)
        mapOf("out" to SignalValue.RgbVal(r, g, b)) to false
      }

      ComponentType.HEX_ENCODER -> {
        val rgb =
          when (val sig = inputs["in"]) {
            is SignalValue.RgbVal -> sig.clamped()
            is SignalValue.HexColorVal -> {
              val t = parseHexToRgb(sig.hex) ?: Triple(0, 0, 0)
              SignalValue.RgbVal(t.first, t.second, t.third)
            }
            else ->
              SignalValue.RgbVal(
                comp.config.hexEncoderR.coerceIn(0, 255),
                comp.config.hexEncoderG.coerceIn(0, 255),
                comp.config.hexEncoderB.coerceIn(0, 255),
              )
          }
        mapOf("out" to SignalValue.HexColorVal(rgbToHex(rgb.r, rgb.g, rgb.b))) to false
      }

      ComponentType.COLOR_MIXER -> {
        fun resolveRgb(sig: SignalValue?, fallback: Triple<Int, Int, Int>): Triple<Int, Int, Int> =
          when (sig) {
            is SignalValue.RgbVal -> {
              val c = sig.clamped()
              Triple(c.r, c.g, c.b)
            }
            is SignalValue.HexColorVal -> parseHexToRgb(sig.hex) ?: fallback
            else -> fallback
          }
        val aSig = inputs["a"]
        val bSig = inputs["b"]
        val rgbA = resolveRgb(aSig, Triple(255, 145, 0))
        val rgbB = resolveRgb(bSig, Triple(56, 189, 248))
        val mixedR = kotlin.math.round((rgbA.first + rgbB.first) / 2.0).toInt().coerceIn(0, 255)
        val mixedG = kotlin.math.round((rgbA.second + rgbB.second) / 2.0).toInt().coerceIn(0, 255)
        val mixedB = kotlin.math.round((rgbA.third + rgbB.third) / 2.0).toInt().coerceIn(0, 255)
        val hex = rgbToHex(mixedR, mixedG, mixedB)
        mapOf(
          "hex" to SignalValue.HexColorVal(hex),
          "color" to SignalValue.RgbVal(mixedR, mixedG, mixedB),
        ) to false
      }

      ComponentType.HEX_PARSER -> {
        val (r, g, b) =
          when (val sig = inputs["in"]) {
            is SignalValue.HexColorVal -> parseHexToRgb(sig.hex) ?: Triple(0, 0, 0)
            is SignalValue.RgbVal -> {
              val c = sig.clamped()
              Triple(c.r, c.g, c.b)
            }
            is SignalValue.StringVal -> parseHexToRgb(sig.value) ?: Triple(0, 0, 0)
            else -> parseHexToRgb(comp.config.rgbSourceHex) ?: Triple(0, 0, 0)
          }
        if (comp.config.hexParserAsNumeral) {
          mapOf(
            "r" to SignalValue.NumberVal(r.toDouble()),
            "g" to SignalValue.NumberVal(g.toDouble()),
            "b" to SignalValue.NumberVal(b.toDouble()),
          ) to false
        } else {
          mapOf(
            "r" to SignalValue.StringVal(r.toString(16).uppercase().padStart(2, '0')),
            "g" to SignalValue.StringVal(g.toString(16).uppercase().padStart(2, '0')),
            "b" to SignalValue.StringVal(b.toString(16).uppercase().padStart(2, '0')),
          ) to false
        }
      }

      ComponentType.ADD ->
        mapOf("out" to SignalValue.NumberVal(roundMax3Decimals(num("a") + num("b")))) to false

      ComponentType.SUBTRACT ->
        mapOf("out" to SignalValue.NumberVal(roundMax3Decimals(num("a") - num("b")))) to false

      ComponentType.MULTIPLY ->
        mapOf("out" to SignalValue.NumberVal(roundMax3Decimals(num("a") * num("b")))) to false

      ComponentType.DIVIDE -> {
        val divisor = num("b")
        if (abs(divisor) < 1e-9) {
          mapOf("out" to SignalValue.NumberVal(0.0)) to true
        } else {
          val q = num("a") / divisor
          if (q.isNaN() || q.isInfinite()) {
            mapOf("out" to SignalValue.NumberVal(0.0)) to true
          } else {
            mapOf("out" to SignalValue.NumberVal(roundMax3Decimals(q))) to false
          }
        }
      }

      ComponentType.MODULO -> {
        val divisor = num("b")
        if (abs(divisor) < 1e-9) {
          mapOf("out" to SignalValue.NumberVal(0.0)) to true
        } else {
          val rem = num("a") % divisor
          if (rem.isNaN() || rem.isInfinite()) {
            mapOf("out" to SignalValue.NumberVal(0.0)) to true
          } else {
            mapOf("out" to SignalValue.NumberVal(roundMax3Decimals(rem))) to false
          }
        }
      }

      ComponentType.POWER -> {
        val res = num("a").pow(num("b"))
        if (res.isNaN() || res.isInfinite()) {
          mapOf("out" to SignalValue.NumberVal(0.0)) to true
        } else {
          mapOf("out" to SignalValue.NumberVal(roundMax3Decimals(res))) to false
        }
      }

      ComponentType.ABSOLUTE ->
        mapOf("out" to SignalValue.NumberVal(roundMax3Decimals(abs(num("in"))))) to false

      ComponentType.NEGATE ->
        mapOf("out" to SignalValue.NumberVal(roundMax3Decimals(-num("in")))) to false

      ComponentType.ROUND -> {
        val decimals = comp.config.roundDecimals.coerceIn(0, 3)
        val factor = 10.0.pow(decimals)
        val rounded = round(num("in") * factor) / factor
        mapOf("out" to SignalValue.NumberVal(roundMax3Decimals(rounded))) to false
      }

      ComponentType.FLOOR ->
        mapOf("out" to SignalValue.NumberVal(roundMax3Decimals(floor(num("in"))))) to false

      ComponentType.CEILING ->
        mapOf("out" to SignalValue.NumberVal(roundMax3Decimals(ceil(num("in"))))) to false

      ComponentType.MIN ->
        mapOf("out" to SignalValue.NumberVal(roundMax3Decimals(minOf(num("a"), num("b"))))) to false

      ComponentType.MAX ->
        mapOf("out" to SignalValue.NumberVal(roundMax3Decimals(maxOf(num("a"), num("b"))))) to false

      ComponentType.AND ->
        mapOf("out" to SignalValue.BoolVal(bool("a") && bool("b"))) to false

      ComponentType.OR ->
        mapOf("out" to SignalValue.BoolVal(bool("a") || bool("b"))) to false

      ComponentType.NAND ->
        mapOf("out" to SignalValue.BoolVal(!(bool("a") && bool("b")))) to false

      ComponentType.NOR ->
        mapOf("out" to SignalValue.BoolVal(!(bool("a") || bool("b")))) to false

      ComponentType.NOT ->
        mapOf("out" to SignalValue.BoolVal(!bool("in"))) to false

      ComponentType.XOR ->
        mapOf("out" to SignalValue.BoolVal(bool("a") != bool("b"))) to false

      ComponentType.XNOR ->
        mapOf("out" to SignalValue.BoolVal(bool("a") == bool("b"))) to false

      ComponentType.MUX -> {
        val selectedPort = if (bool("action")) "true_in" else "false_in"
        val outVal = inputs[selectedPort] ?: SignalValue.Unconnected
        mapOf("out" to outVal) to false
      }

      ComponentType.MUX_4 -> {
        val idx = round(num("action")).toInt().coerceIn(1, 4)
        val outVal = inputs["in$idx"] ?: SignalValue.Unconnected
        mapOf("out" to outVal) to false
      }

      ComponentType.MUX_6 -> {
        val idx = round(num("action")).toInt().coerceIn(1, 6)
        val outVal = inputs["in$idx"] ?: SignalValue.Unconnected
        mapOf("out" to outVal) to false
      }

      ComponentType.EQUAL ->
        mapOf("out" to SignalValue.BoolVal(abs(num("a") - num("b")) < 1e-6)) to false

      ComponentType.GREATER_THAN ->
        mapOf("out" to SignalValue.BoolVal(num("a") > num("b") + 1e-9)) to false

      ComponentType.LESS_THAN ->
        mapOf("out" to SignalValue.BoolVal(num("a") < num("b") - 1e-9)) to false

      ComponentType.GREATER_OR_EQUAL ->
        mapOf("out" to SignalValue.BoolVal(num("a") >= num("b") - 1e-9)) to false

      ComponentType.LESS_OR_EQUAL ->
        mapOf("out" to SignalValue.BoolVal(num("a") <= num("b") + 1e-9)) to false

      ComponentType.CLAMP -> {
        val rawVal = num("val")
        val boundA = num("min")
        val boundB = num("max")
        val lo = minOf(boundA, boundB)
        val hi = maxOf(boundA, boundB)
        val clamped = rawVal.coerceIn(lo, hi)
        mapOf("out" to SignalValue.NumberVal(roundMax3Decimals(clamped))) to false
      }

      ComponentType.STRING_CONCAT ->
        mapOf("out" to SignalValue.StringVal(str("a") + str("b"))) to false

      ComponentType.STRING_COMPARE_BOOL -> {
        val active = hasValue("a") || hasValue("b")
        val matches = active && str("a") == str("b")
        mapOf("out" to SignalValue.BoolVal(matches)) to false
      }

      ComponentType.STRING_COMPARE_STR -> {
        val active = hasValue("a") || hasValue("b")
        val aStr = str("a")
        val outVal: SignalValue =
          if (active && aStr == str("b")) SignalValue.StringVal(aStr) else SignalValue.Unconnected
        mapOf("out" to outVal) to false
      }

      ComponentType.STRING_LENGTH ->
        mapOf("out" to SignalValue.NumberVal(str("in").length.toDouble())) to false

      ComponentType.STRING_REVERSE ->
        mapOf("out" to SignalValue.StringVal(str("in").reversed())) to false

      ComponentType.STRING_SPLIT -> {
        val s = str("str")
        val idx = floor(num("ind")).toInt() - 1
        val ch = if (idx in s.indices) s[idx].toString() else ""
        mapOf("out" to SignalValue.StringVal(ch)) to false
      }

      ComponentType.STRING_SUBSTRING -> {
        val s = str("str")
        val start1 = floor(num("ind1")).toInt()
        val end1 = floor(num("ind2")).toInt()
        val startIdx = (start1 - 1).coerceAtLeast(0)
        val endIdx = (end1 - 1).coerceAtMost(s.length - 1)
        val taken =
          if (s.isEmpty() || end1 < 1 || start1 > s.length || startIdx > endIdx) {
            ""
          } else {
            s.substring(startIdx, endIdx + 1)
          }
        mapOf("out" to SignalValue.StringVal(taken)) to false
      }

      ComponentType.STRING_LOWERCASE ->
        mapOf("out" to SignalValue.StringVal(str("in").lowercase(java.util.Locale.US))) to false

      ComponentType.STRING_UPPERCASE ->
        mapOf("out" to SignalValue.StringVal(str("in").uppercase(java.util.Locale.US))) to false

      ComponentType.STRING_INSERT -> {
        val src = str("srcstr")
        val addStr = str("str")
        val ind1 = floor(num("ind1")).toInt()
        val ind2 = floor(num("ind2")).toInt()
        val insertPos = floor((ind1 + ind2) / 2.0).toInt().coerceIn(0, src.length)
        val combined = src.substring(0, insertPos) + addStr + src.substring(insertPos)
        mapOf("out" to SignalValue.StringVal(combined)) to false
      }

      ComponentType.TOUCHSCREEN,
      ComponentType.TOUCHSCREEN_COMPONENT ->
        mapOf(
          "out" to SignalValue.Vector2Val(
            roundMax3Decimals(comp.runtime.touchX),
            roundMax3Decimals(comp.runtime.touchY),
          ),
        ) to false

      ComponentType.VECTOR2_COMBINER ->
        mapOf(
          "out" to
            SignalValue.Vector2Val(
              roundMax3Decimals(num("x")),
              roundMax3Decimals(num("y")),
            ),
        ) to false

      ComponentType.VECTOR2_SPLIT -> {
        val (vx, vy) = resolveVec2(inputs["in"], comp)
        mapOf(
          "x" to SignalValue.NumberVal(roundMax3Decimals(vx)),
          "y" to SignalValue.NumberVal(roundMax3Decimals(vy)),
        ) to false
      }

      ComponentType.VECTOR2_DIST_DIAGONAL -> {
        val (ax, ay) = resolveVec2Fallback(inputs["a"], comp.config.constA, comp.config.constB)
        val (bx, by) = resolveVec2Fallback(inputs["b"], comp.config.constVecBX, comp.config.constVecBY)
        val dist = roundMax3Decimals(hypot(bx - ax, by - ay))
        mapOf("out" to SignalValue.NumberVal(dist)) to false
      }

      ComponentType.VECTOR2_DIST_STRAIGHT -> {
        val (ax, ay) = resolveVec2Fallback(inputs["a"], comp.config.constA, comp.config.constB)
        val (bx, by) = resolveVec2Fallback(inputs["b"], comp.config.constVecBX, comp.config.constVecBY)
        val dist = roundMax3Decimals(abs(bx - ax) + abs(by - ay))
        mapOf("out" to SignalValue.NumberVal(dist)) to false
      }

      ComponentType.VECTOR2_MAGNITUDE -> {
        val (vx, vy) = resolveVec2(inputs["in"], comp)
        val dist = roundMax3Decimals(hypot(vx, vy))
        mapOf("out" to SignalValue.NumberVal(dist)) to false
      }

      ComponentType.VECTOR2_NORMALIZE -> {
        val (vx, vy) = resolveVec2(inputs["in"], comp)
        val len = if (hypot(vx, vy) > 1e-9) 1.0 else 0.0
        mapOf("out" to SignalValue.NumberVal(len)) to false
      }

      ComponentType.UI_PLACER ->
        mapOf("out" to SignalValue.BoolVal(comp.runtime.uiButtonActive)) to false

      ComponentType.SCREEN_UI ->
        emptyMap<String, SignalValue>() to false
    }
  }

  private fun resolveVec2(signal: SignalValue?, comp: CircuitComponent): Pair<Double, Double> =
    resolveVec2Fallback(signal, comp.config.constA, comp.config.constB)

  private fun resolveVec2Fallback(
    signal: SignalValue?,
    fallbackX: Double,
    fallbackY: Double,
  ): Pair<Double, Double> =
    when (signal) {
      is SignalValue.Vector2Val -> signal.x to signal.y
      SignalValue.Unconnected, null -> fallbackX to fallbackY
      else -> 0.0 to 0.0
    }
}
