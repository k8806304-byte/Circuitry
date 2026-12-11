package com.example

import com.example.circuit.engine.CircuitSimulator
import com.example.circuit.engine.WireValidationResult
import com.example.circuit.model.CircuitComponent
import com.example.circuit.model.ComponentConfig
import com.example.circuit.model.ComponentRuntime
import com.example.circuit.model.ComponentType
import com.example.circuit.model.SignalValue
import com.example.circuit.model.Wire
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CircuitSimulatorTest {

  @Test
  fun `wiring validation enforces direction and signal type rules`() {
    val button = CircuitComponent(id = "btn", type = ComponentType.BUTTON, gridX = 0, gridY = 0)
    val andGate = CircuitComponent(id = "and", type = ComponentType.AND, gridX = 3, gridY = 0)
    val addMath = CircuitComponent(id = "add", type = ComponentType.ADD, gridX = 6, gridY = 0)
    val screen = CircuitComponent(id = "scr", type = ComponentType.SCREEN, gridX = 9, gridY = 0)

    val btnOut = button.type.ports.first { it.id == "out" }
    val andInA = andGate.type.ports.first { it.id == "a" }
    val andInB = andGate.type.ports.first { it.id == "b" }
    val addInA = addMath.type.ports.first { it.id == "a" }
    val scrIn = screen.type.ports.first { it.id == "in" }
    val addOut = addMath.type.ports.first { it.id == "out" }

    // Bool Output -> Bool Input: valid
    assertTrue(
      CircuitSimulator.validateWire(button, btnOut, andGate, andInA) is WireValidationResult.Valid,
    )

    // Input -> Input: invalid
    assertTrue(
      CircuitSimulator.validateWire(andGate, andInA, andGate.copy(id = "and2"), andInB)
        is WireValidationResult.Invalid,
    )

    // Bool Output -> Number Input: invalid
    assertTrue(
      CircuitSimulator.validateWire(button, btnOut, addMath, addInA) is WireValidationResult.Invalid,
    )

    // Bool Output -> Universal Input: valid
    assertTrue(
      CircuitSimulator.validateWire(button, btnOut, screen, scrIn) is WireValidationResult.Valid,
    )

    // Number Output -> Universal Input: valid
    assertTrue(
      CircuitSimulator.validateWire(addMath, addOut, screen, scrIn) is WireValidationResult.Valid,
    )
  }

  @Test
  fun `logic gates evaluate AND OR NOR NOT XNOR accurately`() {
    val btnA =
      CircuitComponent(
        id = "a",
        type = ComponentType.BUTTON,
        gridX = 0,
        gridY = 0,
        runtime = ComponentRuntime(buttonActive = true, buttonPulseUntilMs = 2000L),
      )
    val btnB =
      CircuitComponent(
        id = "b",
        type = ComponentType.BUTTON,
        gridX = 0,
        gridY = 3,
        runtime = ComponentRuntime(buttonActive = false),
      )
    val andGate = CircuitComponent(id = "and", type = ComponentType.AND, gridX = 3, gridY = 0)
    val orGate = CircuitComponent(id = "or", type = ComponentType.OR, gridX = 3, gridY = 3)
    val norGate = CircuitComponent(id = "nor", type = ComponentType.NOR, gridX = 3, gridY = 6)
    val notGate = CircuitComponent(id = "not", type = ComponentType.NOT, gridX = 3, gridY = 9)
    val xnorGate = CircuitComponent(id = "xnor", type = ComponentType.XNOR, gridX = 3, gridY = 12)

    val wires =
      listOf(
        Wire("w1", "a", "out", "and", "a"),
        Wire("w2", "b", "out", "and", "b"),
        Wire("w3", "a", "out", "or", "a"),
        Wire("w4", "b", "out", "or", "b"),
        Wire("w5", "a", "out", "nor", "a"),
        Wire("w6", "b", "out", "nor", "b"),
        Wire("w7", "a", "out", "not", "in"),
        Wire("w8", "a", "out", "xnor", "a"),
        Wire("w9", "b", "out", "xnor", "b"),
      )

    val result =
      CircuitSimulator.step(
        listOf(btnA, btnB, andGate, orGate, norGate, notGate, xnorGate),
        wires,
        1000L,
      ).associateBy { it.id }

    assertEquals(SignalValue.BoolVal(false), result["and"]!!.runtime.outputs["out"])
    assertEquals(SignalValue.BoolVal(true), result["or"]!!.runtime.outputs["out"])
    assertEquals(SignalValue.BoolVal(false), result["nor"]!!.runtime.outputs["out"])
    assertEquals(SignalValue.BoolVal(false), result["not"]!!.runtime.outputs["out"])
    assertEquals(SignalValue.BoolVal(false), result["xnor"]!!.runtime.outputs["out"])
  }

  @Test
  fun `counter increments by configured step on rising edge and resets on Rst`() {
    val incBtn =
      CircuitComponent(
        id = "inc",
        type = ComponentType.BUTTON,
        gridX = 0,
        gridY = 0,
        config = ComponentConfig(buttonToggleable = true),
        runtime = ComponentRuntime(buttonActive = true),
      )
    val rstBtn =
      CircuitComponent(
        id = "rst",
        type = ComponentType.BUTTON,
        gridX = 0,
        gridY = 3,
        config = ComponentConfig(buttonToggleable = true),
        runtime = ComponentRuntime(buttonActive = false),
      )
    val counter =
      CircuitComponent(
        id = "cnt",
        type = ComponentType.COUNTER,
        gridX = 3,
        gridY = 0,
        config = ComponentConfig(counterStep = 5.0),
      )
    val wires =
      listOf(
        Wire("w1", "inc", "out", "cnt", "inc"),
        Wire("w2", "rst", "out", "cnt", "rst"),
      )

    // Rising edge -> +5
    var state = CircuitSimulator.step(listOf(incBtn, rstBtn, counter), wires, 100L)
    assertEquals(5.0, state.first { it.id == "cnt" }.runtime.counterValue, 1e-6)

    // Held high -> stays 5
    state = CircuitSimulator.step(state, wires, 200L)
    assertEquals(5.0, state.first { it.id == "cnt" }.runtime.counterValue, 1e-6)

    // Drop low, then press Reset -> 0
    val released =
      state.map {
        if (it.id == "inc") it.copy(runtime = it.runtime.copy(buttonActive = false))
        else if (it.id == "rst") it.copy(runtime = it.runtime.copy(buttonActive = true))
        else it
      }
    state = CircuitSimulator.step(released, wires, 300L)
    assertEquals(0.0, state.first { it.id == "cnt" }.runtime.counterValue, 1e-6)
  }

  @Test
  fun `math operations and 8x8 screen pixelation work together`() {
    val cntX =
      CircuitComponent(
        id = "cx",
        type = ComponentType.COUNTER,
        gridX = 0,
        gridY = 0,
        runtime = ComponentRuntime(counterValue = 2.0, outputs = mapOf("out" to SignalValue.NumberVal(2.0))),
      )
    val cntY =
      CircuitComponent(
        id = "cy",
        type = ComponentType.COUNTER,
        gridX = 0,
        gridY = 3,
        runtime = ComponentRuntime(counterValue = 3.0, outputs = mapOf("out" to SignalValue.NumberVal(3.0))),
      )
    val mul = CircuitComponent(id = "mul", type = ComponentType.MULTIPLY, gridX = 3, gridY = 0)
    val screen8x8 = CircuitComponent(id = "px", type = ComponentType.SCREEN_8X8, gridX = 6, gridY = 0)
    val wires =
      listOf(
        Wire("w1", "cx", "out", "mul", "a"),
        Wire("w2", "cy", "out", "mul", "b"),
        Wire("w3", "mul", "out", "px", "x"),
        Wire("w4", "cy", "out", "px", "y"),
      )

    val result =
      CircuitSimulator.step(listOf(cntX, cntY, mul, screen8x8), wires, 100L).associateBy { it.id }

    assertEquals(SignalValue.NumberVal(6.0), result["mul"]!!.runtime.outputs["out"])
    assertTrue(result["px"]!!.runtime.litPixels.contains(6 to 3))
    assertFalse(result["px"]!!.runtime.litPixels.contains(2 to 3))
  }
}
