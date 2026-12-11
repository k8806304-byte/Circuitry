package com.example.circuit.engine

import com.example.circuit.model.CircuitComponent
import com.example.circuit.model.ComponentType
import com.example.circuit.model.NodeDirection
import com.example.circuit.model.PortSpec
import com.example.circuit.model.SignalType
import com.example.circuit.model.SignalValue
import com.example.circuit.model.Wire
import kotlin.math.floor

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

    val compatible =
      outPort.signalType == inPort.signalType ||
        outPort.signalType == SignalType.UNIVERSAL ||
        inPort.signalType == SignalType.UNIVERSAL

    if (!compatible) {
      return WireValidationResult.Invalid(
        "Type mismatch: ${outPort.signalType.displayName} cannot connect to ${inPort.signalType.displayName}",
      )
    }

    return WireValidationResult.Valid(
      outputComponentId = outComp.id,
      outputPortId = outPort.id,
      inputComponentId = inComp.id,
      inputPortId = inPort.id,
    )
  }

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

    // 1. Update momentary button timers first
    for ((id, comp) in stateMap) {
      if (comp.type == ComponentType.BUTTON && !comp.config.buttonToggleable) {
        val active = comp.runtime.buttonPulseUntilMs > nowMs
        if (active != comp.runtime.buttonActive) {
          stateMap[id] =
            comp.copy(runtime = comp.runtime.copy(buttonActive = active))
        }
      }
    }

    // 2. Propagate combinational logic until stable (max N + 2 passes)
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
      if (!changed) return@repeat
    }

    // 3. Process sequential components (Counter rising-edge +1 and Rst) once per tick
    var sequentialChanged = false
    for (comp in components) {
      if (comp.type != ComponentType.COUNTER) continue
      val current = stateMap[comp.id] ?: continue
      val resolvedInputs = resolveInputs(current, wiresByTarget, stateMap)
      val incVal = (resolvedInputs["inc"] as? SignalValue.BoolVal)?.value ?: false
      val rstVal = (resolvedInputs["rst"] as? SignalValue.BoolVal)?.value ?: false

      var newCount = current.runtime.counterValue
      if (rstVal) {
        newCount = 0.0
      } else if (!current.runtime.prevIncSignal && incVal) {
        newCount += current.config.counterStep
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

    // 4. Re-propagate if any sequential counter changed so downstream math/displays update immediately
    if (sequentialChanged) {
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
        if (!changed) return@repeat
      }
    }

    // 5. Update Display components (Screen & 8x8 Screen) final visual state
    for (comp in components) {
      val current = stateMap[comp.id] ?: continue
      val resolvedInputs = resolveInputs(current, wiresByTarget, stateMap)
      if (current.type == ComponentType.SCREEN_8X8) {
        val hasX = wiresByTarget.containsKey(current.id to "x")
        val hasY = wiresByTarget.containsKey(current.id to "y")
        val newPixels =
          if (!hasX && !hasY) {
            emptySet()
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
            if (px in 0..7 && py in 0..7) {
              targetSet.add(px to py)
            }
            targetSet
          }
        stateMap[comp.id] =
          current.copy(
            runtime =
              current.runtime.copy(
                inputs = resolvedInputs,
                litPixels = newPixels,
              ),
          )
      } else if (current.type == ComponentType.SCREEN) {
        stateMap[comp.id] =
          current.copy(runtime = current.runtime.copy(inputs = resolvedInputs))
      }
    }

    return components.map { stateMap[it.id] ?: it }
  }

  private fun resolveInputs(
    comp: CircuitComponent,
    wiresByTarget: Map<Pair<String, String>, Wire>,
    stateMap: Map<String, CircuitComponent>,
  ): Map<String, SignalValue> {
    val result = mutableMapOf<String, SignalValue>()
    for (port in comp.type.ports) {
      if (port.direction != NodeDirection.INPUT) continue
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
    fun num(portId: String): Double =
      (inputs[portId] as? SignalValue.NumberVal)?.value ?: 0.0

    fun bool(portId: String): Boolean =
      (inputs[portId] as? SignalValue.BoolVal)?.value ?: false

    return when (comp.type) {
      ComponentType.SCREEN,
      ComponentType.SCREEN_8X8 -> emptyMap<String, SignalValue>() to false

      ComponentType.BUTTON ->
        mapOf("out" to SignalValue.BoolVal(comp.runtime.buttonActive)) to false

      ComponentType.COUNTER ->
        mapOf("out" to SignalValue.NumberVal(comp.runtime.counterValue)) to false

      ComponentType.ADD ->
        mapOf("out" to SignalValue.NumberVal(num("a") + num("b"))) to false

      ComponentType.SUBTRACT ->
        mapOf("out" to SignalValue.NumberVal(num("a") - num("b"))) to false

      ComponentType.MULTIPLY ->
        mapOf("out" to SignalValue.NumberVal(num("a") * num("b"))) to false

      ComponentType.DIVIDE -> {
        val divisor = num("b")
        if (kotlin.math.abs(divisor) < 1e-9) {
          mapOf("out" to SignalValue.NumberVal(0.0)) to true
        } else {
          mapOf("out" to SignalValue.NumberVal(num("a") / divisor)) to false
        }
      }

      ComponentType.AND ->
        mapOf("out" to SignalValue.BoolVal(bool("a") && bool("b"))) to false

      ComponentType.OR ->
        mapOf("out" to SignalValue.BoolVal(bool("a") || bool("b"))) to false

      ComponentType.NOR ->
        mapOf("out" to SignalValue.BoolVal(!(bool("a") || bool("b")))) to false

      ComponentType.NOT ->
        mapOf("out" to SignalValue.BoolVal(!bool("in"))) to false

      ComponentType.XNOR ->
        mapOf("out" to SignalValue.BoolVal(bool("a") == bool("b"))) to false
    }
  }
}
