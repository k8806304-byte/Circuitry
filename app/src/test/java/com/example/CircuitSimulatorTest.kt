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

    assertTrue(
      CircuitSimulator.validateWire(button, btnOut, andGate, andInA) is WireValidationResult.Valid,
    )
    assertTrue(
      CircuitSimulator.validateWire(andGate, andInA, andGate.copy(id = "and2"), andInB)
        is WireValidationResult.Invalid,
    )
    assertTrue(
      CircuitSimulator.validateWire(button, btnOut, addMath, addInA) is WireValidationResult.Invalid,
    )
    assertTrue(
      CircuitSimulator.validateWire(button, btnOut, screen, scrIn) is WireValidationResult.Valid,
    )
    assertTrue(
      CircuitSimulator.validateWire(addMath, addOut, screen, scrIn) is WireValidationResult.Valid,
    )
  }

  @Test
  fun `logic gates evaluate AND OR NAND NOR NOT XOR XNOR accurately`() {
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
    val nandGate = CircuitComponent(id = "nand", type = ComponentType.NAND, gridX = 3, gridY = 6)
    val norGate = CircuitComponent(id = "nor", type = ComponentType.NOR, gridX = 3, gridY = 9)
    val notGate = CircuitComponent(id = "not", type = ComponentType.NOT, gridX = 3, gridY = 12)
    val xorGate = CircuitComponent(id = "xor", type = ComponentType.XOR, gridX = 3, gridY = 15)
    val xnorGate = CircuitComponent(id = "xnor", type = ComponentType.XNOR, gridX = 3, gridY = 18)

    val wires =
      listOf(
        Wire("w1", "a", "out", "and", "a"),
        Wire("w2", "b", "out", "and", "b"),
        Wire("w3", "a", "out", "or", "a"),
        Wire("w4", "b", "out", "or", "b"),
        Wire("w5", "a", "out", "nand", "a"),
        Wire("w6", "b", "out", "nand", "b"),
        Wire("w7", "a", "out", "nor", "a"),
        Wire("w8", "b", "out", "nor", "b"),
        Wire("w9", "a", "out", "not", "in"),
        Wire("w10", "a", "out", "xor", "a"),
        Wire("w11", "b", "out", "xor", "b"),
        Wire("w12", "a", "out", "xnor", "a"),
        Wire("w13", "b", "out", "xnor", "b"),
      )

    val result =
      CircuitSimulator.step(
        listOf(btnA, btnB, andGate, orGate, nandGate, norGate, notGate, xorGate, xnorGate),
        wires,
        1000L,
      ).associateBy { it.id }

    assertEquals(SignalValue.BoolVal(false), result["and"]!!.runtime.outputs["out"])
    assertEquals(SignalValue.BoolVal(true), result["or"]!!.runtime.outputs["out"])
    assertEquals(SignalValue.BoolVal(true), result["nand"]!!.runtime.outputs["out"])
    assertEquals(SignalValue.BoolVal(false), result["nor"]!!.runtime.outputs["out"])
    assertEquals(SignalValue.BoolVal(false), result["not"]!!.runtime.outputs["out"])
    assertEquals(SignalValue.BoolVal(true), result["xor"]!!.runtime.outputs["out"])
    assertEquals(SignalValue.BoolVal(false), result["xnor"]!!.runtime.outputs["out"])
  }

  @Test
  fun `numeral comparison gates evaluate Equal GT LT GTE LTE accurately`() {
    val numA =
      CircuitComponent(
        id = "na",
        type = ComponentType.COUNTER,
        gridX = 0,
        gridY = 0,
        runtime = ComponentRuntime(counterValue = 5.0, outputs = mapOf("out" to SignalValue.NumberVal(5.0))),
      )
    val numB =
      CircuitComponent(
        id = "nb",
        type = ComponentType.COUNTER,
        gridX = 0,
        gridY = 3,
        runtime = ComponentRuntime(counterValue = 3.0, outputs = mapOf("out" to SignalValue.NumberVal(3.0))),
      )
    val eq = CircuitComponent(id = "eq", type = ComponentType.EQUAL, gridX = 3, gridY = 0)
    val gt = CircuitComponent(id = "gt", type = ComponentType.GREATER_THAN, gridX = 3, gridY = 3)
    val lt = CircuitComponent(id = "lt", type = ComponentType.LESS_THAN, gridX = 3, gridY = 6)
    val gte = CircuitComponent(id = "gte", type = ComponentType.GREATER_OR_EQUAL, gridX = 3, gridY = 9)
    val lte = CircuitComponent(id = "lte", type = ComponentType.LESS_OR_EQUAL, gridX = 3, gridY = 12)

    val wires =
      listOf(
        Wire("w1", "na", "out", "eq", "a"),
        Wire("w2", "nb", "out", "eq", "b"),
        Wire("w3", "na", "out", "gt", "a"),
        Wire("w4", "nb", "out", "gt", "b"),
        Wire("w5", "na", "out", "lt", "a"),
        Wire("w6", "nb", "out", "lt", "b"),
        Wire("w7", "na", "out", "gte", "a"),
        Wire("w8", "nb", "out", "gte", "b"),
        Wire("w9", "na", "out", "lte", "a"),
        Wire("w10", "nb", "out", "lte", "b"),
      )

    val res =
      CircuitSimulator.step(listOf(numA, numB, eq, gt, lt, gte, lte), wires, 100L)
        .associateBy { it.id }

    assertEquals(SignalValue.BoolVal(false), res["eq"]!!.runtime.outputs["out"])
    assertEquals(SignalValue.BoolVal(true), res["gt"]!!.runtime.outputs["out"])
    assertEquals(SignalValue.BoolVal(false), res["lt"]!!.runtime.outputs["out"])
    assertEquals(SignalValue.BoolVal(true), res["gte"]!!.runtime.outputs["out"])
    assertEquals(SignalValue.BoolVal(false), res["lte"]!!.runtime.outputs["out"])
  }

  @Test
  fun `new math operations and state functions compute accurately`() {
    val a =
      CircuitComponent(
        id = "a",
        type = ComponentType.COUNTER,
        gridX = 0,
        gridY = 0,
        runtime = ComponentRuntime(counterValue = 7.0, outputs = mapOf("out" to SignalValue.NumberVal(7.0))),
      )
    val b =
      CircuitComponent(
        id = "b",
        type = ComponentType.COUNTER,
        gridX = 0,
        gridY = 3,
        runtime = ComponentRuntime(counterValue = 3.0, outputs = mapOf("out" to SignalValue.NumberVal(3.0))),
      )
    val negSrc =
      CircuitComponent(
        id = "ns",
        type = ComponentType.COUNTER,
        gridX = 0,
        gridY = 6,
        runtime = ComponentRuntime(counterValue = -2.6, outputs = mapOf("out" to SignalValue.NumberVal(-2.6))),
      )

    val mod = CircuitComponent(id = "mod", type = ComponentType.MODULO, gridX = 3, gridY = 0)
    val pow = CircuitComponent(id = "pow", type = ComponentType.POWER, gridX = 3, gridY = 3)
    val absComp = CircuitComponent(id = "abs", type = ComponentType.ABSOLUTE, gridX = 3, gridY = 6)
    val negComp = CircuitComponent(id = "neg", type = ComponentType.NEGATE, gridX = 3, gridY = 9)
    val rnd = CircuitComponent(id = "rnd", type = ComponentType.ROUND, gridX = 3, gridY = 12)
    val flr = CircuitComponent(id = "flr", type = ComponentType.FLOOR, gridX = 3, gridY = 15)
    val ceilComp = CircuitComponent(id = "ceil", type = ComponentType.CEILING, gridX = 3, gridY = 18)
    val minComp = CircuitComponent(id = "min", type = ComponentType.MIN, gridX = 3, gridY = 21)
    val maxComp = CircuitComponent(id = "max", type = ComponentType.MAX, gridX = 3, gridY = 24)

    val wires =
      listOf(
        Wire("w1", "a", "out", "mod", "a"),
        Wire("w2", "b", "out", "mod", "b"),
        Wire("w3", "a", "out", "pow", "a"),
        Wire("w4", "b", "out", "pow", "b"),
        Wire("w5", "ns", "out", "abs", "in"),
        Wire("w6", "ns", "out", "neg", "in"),
        Wire("w7", "ns", "out", "rnd", "in"),
        Wire("w8", "ns", "out", "flr", "in"),
        Wire("w9", "ns", "out", "ceil", "in"),
        Wire("w10", "a", "out", "min", "a"),
        Wire("w11", "b", "out", "min", "b"),
        Wire("w12", "a", "out", "max", "a"),
        Wire("w13", "b", "out", "max", "b"),
      )

    val res =
      CircuitSimulator.step(
        listOf(a, b, negSrc, mod, pow, absComp, negComp, rnd, flr, ceilComp, minComp, maxComp),
        wires,
        100L,
      ).associateBy { it.id }

    assertEquals(1.0, (res["mod"]!!.runtime.outputs["out"] as SignalValue.NumberVal).value, 1e-6)
    assertEquals(343.0, (res["pow"]!!.runtime.outputs["out"] as SignalValue.NumberVal).value, 1e-6)
    assertEquals(2.6, (res["abs"]!!.runtime.outputs["out"] as SignalValue.NumberVal).value, 1e-6)
    assertEquals(2.6, (res["neg"]!!.runtime.outputs["out"] as SignalValue.NumberVal).value, 1e-6)
    assertEquals(-3.0, (res["rnd"]!!.runtime.outputs["out"] as SignalValue.NumberVal).value, 1e-6)
    assertEquals(-3.0, (res["flr"]!!.runtime.outputs["out"] as SignalValue.NumberVal).value, 1e-6)
    assertEquals(-2.0, (res["ceil"]!!.runtime.outputs["out"] as SignalValue.NumberVal).value, 1e-6)
    assertEquals(3.0, (res["min"]!!.runtime.outputs["out"] as SignalValue.NumberVal).value, 1e-6)
    assertEquals(7.0, (res["max"]!!.runtime.outputs["out"] as SignalValue.NumberVal).value, 1e-6)
  }

  @Test
  fun `signal edge converts continuous bool into single pulse for counter`() {
    val toggleBtn =
      CircuitComponent(
        id = "btn",
        type = ComponentType.BUTTON,
        gridX = 0,
        gridY = 0,
        config = ComponentConfig(buttonToggleable = true),
        runtime = ComponentRuntime(buttonActive = true),
      )
    val edge = CircuitComponent(id = "edge", type = ComponentType.SIGNAL_EDGE, gridX = 3, gridY = 0)
    val counter = CircuitComponent(id = "cnt", type = ComponentType.COUNTER, gridX = 6, gridY = 0)
    val wires =
      listOf(
        Wire("w1", "btn", "out", "edge", "in"),
        Wire("w2", "edge", "out", "cnt", "inc"),
      )

    // Tick 1: Signal Edge sees rising transition -> emits single pulse -> Counter becomes 1
    var state = CircuitSimulator.step(listOf(toggleBtn, edge, counter), wires, 100L)
    assertEquals(SignalValue.BoolVal(true), state.first { it.id == "edge" }.runtime.outputs["out"])
    assertEquals(1.0, state.first { it.id == "cnt" }.runtime.counterValue, 1e-6)

    // Tick 2 at 400ms (after 220ms pulse): Button still ON -> Signal Edge drops to false, Counter stays 1
    state = CircuitSimulator.step(state, wires, 400L)
    assertEquals(SignalValue.BoolVal(false), state.first { it.id == "edge" }.runtime.outputs["out"])
    assertEquals(1.0, state.first { it.id == "cnt" }.runtime.counterValue, 1e-6)
  }

  @Test
  fun `numeral gate and state constants apply when unwired and cancel when wired`() {
    val cnt =
      CircuitComponent(
        id = "cnt",
        type = ComponentType.COUNTER,
        gridX = 0,
        gridY = 0,
        runtime = ComponentRuntime(counterValue = 4.0, outputs = mapOf("out" to SignalValue.NumberVal(4.0))),
      )
    val gt =
      CircuitComponent(
        id = "gt",
        type = ComponentType.GREATER_THAN,
        gridX = 3,
        gridY = 0,
        config = ComponentConfig(constA = 6.0, constB = 5.0),
      )
    val rnd =
      CircuitComponent(
        id = "rnd",
        type = ComponentType.ROUND,
        gridX = 3,
        gridY = 3,
        config = ComponentConfig(constIn = 3.7),
      )

    // Unwired: GT uses constA=6 > constB=5 -> TRUE; Round uses constIn=3.7 -> 4
    var res = CircuitSimulator.step(listOf(cnt, gt, rnd), emptyList(), 100L).associateBy { it.id }
    assertEquals(SignalValue.BoolVal(true), res["gt"]!!.runtime.outputs["out"])
    assertEquals(4.0, (res["rnd"]!!.runtime.outputs["out"] as SignalValue.NumberVal).value, 1e-6)

    // Wire cnt (4) into GT input A -> constA=6 is cancelled, now 4 > 5 -> FALSE
    val wires = listOf(Wire("w1", "cnt", "out", "gt", "a"))
    res = CircuitSimulator.step(listOf(cnt, gt, rnd), wires, 200L).associateBy { it.id }
    assertEquals(SignalValue.BoolVal(false), res["gt"]!!.runtime.outputs["out"])
  }

  @Test
  fun `dual button outputs A and B independently`() {
    val dual =
      CircuitComponent(
        id = "db",
        type = ComponentType.DUAL_BUTTON,
        gridX = 0,
        gridY = 0,
        config = ComponentConfig(dualButtonAToggleable = true, dualButtonBToggleable = false),
        runtime = ComponentRuntime(dualActiveA = true, dualActiveB = false),
      )
    val res = CircuitSimulator.step(listOf(dual), emptyList(), 100L).first()
    assertEquals(SignalValue.BoolVal(true), res.runtime.outputs["a"])
    assertEquals(SignalValue.BoolVal(false), res.runtime.outputs["b"])
  }

  @Test
  fun `manual repository provides computation and graph entries for every component`() {
    for (type in ComponentType.entries) {
      val entry = com.example.circuit.data.ManualRepository.getEntry(type)
      assertEquals(type, entry.type)
      assertTrue(entry.computations.isNotEmpty())
      assertTrue(entry.formula.isNotBlank())
      assertTrue(entry.futureUseRecipe.isNotBlank())
    }
  }

  @Test
  fun `8x8 screen matches screen size and keeps past pixel positions colored`() {
    assertEquals(ComponentType.SCREEN.gridSpan, ComponentType.SCREEN_8X8.gridSpan)

    val cx =
      CircuitComponent(
        id = "cx",
        type = ComponentType.COUNTER,
        gridX = 0,
        gridY = 0,
        runtime = ComponentRuntime(counterValue = 1.0, outputs = mapOf("out" to SignalValue.NumberVal(1.0))),
      )
    val cy =
      CircuitComponent(
        id = "cy",
        type = ComponentType.COUNTER,
        gridX = 0,
        gridY = 3,
        runtime = ComponentRuntime(counterValue = 2.0, outputs = mapOf("out" to SignalValue.NumberVal(2.0))),
      )
    val screen8x8 = CircuitComponent(id = "px", type = ComponentType.SCREEN_8X8, gridX = 3, gridY = 0)
    val wires =
      listOf(
        Wire("w1", "cx", "out", "px", "x"),
        Wire("w2", "cy", "out", "px", "y"),
      )

    var state = CircuitSimulator.step(listOf(cx, cy, screen8x8), wires, 100L)
    assertTrue(state.first { it.id == "px" }.runtime.litPixels.contains(1 to 2))

    // Move to new coordinate (4, 5) — old coordinate (1, 2) must stay colored!
    val movedState =
      state.map {
        when (it.id) {
          "cx" -> it.copy(runtime = it.runtime.copy(counterValue = 4.0, outputs = mapOf("out" to SignalValue.NumberVal(4.0))))
          "cy" -> it.copy(runtime = it.runtime.copy(counterValue = 5.0, outputs = mapOf("out" to SignalValue.NumberVal(5.0))))
          else -> it
        }
      }
    state = CircuitSimulator.step(movedState, wires, 200L)
    val pixels = state.first { it.id == "px" }.runtime.litPixels
    assertTrue(pixels.contains(1 to 2))
    assertTrue(pixels.contains(4 to 5))
    assertFalse(pixels.contains(0 to 0))
  }
}
