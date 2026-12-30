package com.example

import com.example.circuit.data.CircuitSaveCodec
import com.example.circuit.data.CircuitSaveStorage
import com.example.circuit.data.SavedCircuitSnapshot
import com.example.circuit.engine.CircuitBugTesterBot
import com.example.circuit.engine.CircuitSimulator
import com.example.circuit.engine.WireValidationResult
import com.example.circuit.model.CircuitComponent
import com.example.circuit.model.ComponentConfig
import com.example.circuit.model.ComponentRuntime
import com.example.circuit.model.ComponentType
import com.example.circuit.model.ConstantMode
import com.example.circuit.model.SignalValue
import com.example.circuit.model.Wire
import com.example.circuit.model.formatShort
import com.example.circuit.model.hexToHsv
import com.example.circuit.model.hsvToHex
import com.example.circuit.model.parseClipboardToHex
import com.example.circuit.model.parseHexToRgb
import com.example.circuit.model.rgbToHex
import java.nio.file.Files
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
  fun `manual repository provides explanation and computation entries for every component`() {
    for (type in ComponentType.entries) {
      val entry = com.example.circuit.data.ManualRepository.getEntry(type)
      assertEquals(type, entry.type)
      assertTrue(entry.explanation.isNotBlank())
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

  @Test
  fun `counter resets to configured default value`() {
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
        config = ComponentConfig(counterStep = 2.0, counterDefault = 10.0),
        runtime = ComponentRuntime(counterValue = 10.0),
      )
    val wires =
      listOf(
        Wire("w1", "inc", "out", "cnt", "inc"),
        Wire("w2", "rst", "out", "cnt", "rst"),
      )

    // Step 1: rising +1 increments 10 -> 12
    var state = CircuitSimulator.step(listOf(incBtn, rstBtn, counter), wires, 100L)
    assertEquals(12.0, state.first { it.id == "cnt" }.runtime.counterValue, 1e-6)

    // Step 2: trigger Rst -> resets back to configured default value 10.0 (not 0!)
    state =
      state.map {
        if (it.id == "rst") it.copy(runtime = it.runtime.copy(buttonActive = true)) else it
      }
    state = CircuitSimulator.step(state, wires, 200L)
    assertEquals(10.0, state.first { it.id == "cnt" }.runtime.counterValue, 1e-6)
  }

  @Test
  fun `constant universal connects to any input and string suite computes accurately`() {
    val cHello =
      CircuitComponent(
        id = "ch",
        type = ComponentType.CONSTANT,
        gridX = 0,
        gridY = 0,
        config = ComponentConfig(constantMode = ConstantMode.STRING, constantString = "Hello"),
      )
    val cWorld =
      CircuitComponent(
        id = "cw",
        type = ComponentType.CONSTANT,
        gridX = 0,
        gridY = 3,
        config = ComponentConfig(constantMode = ConstantMode.STRING, constantString = "World"),
      )
    val cSame =
      CircuitComponent(
        id = "cs",
        type = ComponentType.CONSTANT,
        gridX = 0,
        gridY = 6,
        config = ComponentConfig(constantMode = ConstantMode.STRING, constantString = "Hello"),
      )
    val cInd1 =
      CircuitComponent(
        id = "i1",
        type = ComponentType.CONSTANT,
        gridX = 0,
        gridY = 9,
        config = ComponentConfig(constantMode = ConstantMode.NUMBER, constantNumber = 3.0),
      )
    val cInd2 =
      CircuitComponent(
        id = "i2",
        type = ComponentType.CONSTANT,
        gridX = 0,
        gridY = 12,
        config = ComponentConfig(constantMode = ConstantMode.NUMBER, constantNumber = 5.0),
      )

    val concat = CircuitComponent(id = "cat", type = ComponentType.STRING_CONCAT, gridX = 3, gridY = 0)
    val cmpBool = CircuitComponent(id = "cb", type = ComponentType.STRING_COMPARE_BOOL, gridX = 3, gridY = 3)
    val cmpStr = CircuitComponent(id = "cstr", type = ComponentType.STRING_COMPARE_STR, gridX = 3, gridY = 6)
    val len = CircuitComponent(id = "len", type = ComponentType.STRING_LENGTH, gridX = 3, gridY = 9)
    val rev = CircuitComponent(id = "rev", type = ComponentType.STRING_REVERSE, gridX = 3, gridY = 12)
    val split = CircuitComponent(id = "spl", type = ComponentType.STRING_SPLIT, gridX = 3, gridY = 15)
    val sub = CircuitComponent(id = "sub", type = ComponentType.STRING_SUBSTRING, gridX = 3, gridY = 18)

    // Verify Universal output can connect to both Number and String inputs
    val cOut = cInd1.type.ports.first { it.id == "out" }
    val subInd1 = sub.type.ports.first { it.id == "ind1" }
    val subStr = sub.type.ports.first { it.id == "str" }
    assertTrue(CircuitSimulator.validateWire(cInd1, cOut, sub, subInd1) is WireValidationResult.Valid)
    assertTrue(CircuitSimulator.validateWire(cHello, cOut, sub, subStr) is WireValidationResult.Valid)

    val wires =
      listOf(
        Wire("w1", "ch", "out", "cat", "a"),
        Wire("w2", "cw", "out", "cat", "b"),
        Wire("w3", "ch", "out", "cb", "a"),
        Wire("w4", "cs", "out", "cb", "b"),
        Wire("w5", "ch", "out", "cstr", "a"),
        Wire("w6", "cs", "out", "cstr", "b"),
        Wire("w7", "ch", "out", "len", "in"),
        Wire("w8", "ch", "out", "rev", "in"),
        Wire("w9", "i1", "out", "spl", "ind"),
        Wire("w10", "ch", "out", "spl", "str"),
        Wire("w11", "i1", "out", "sub", "ind1"),
        Wire("w12", "i2", "out", "sub", "ind2"),
        Wire("w13", "ch", "out", "sub", "str"),
      )

    val res =
      CircuitSimulator.step(
        listOf(cHello, cWorld, cSame, cInd1, cInd2, concat, cmpBool, cmpStr, len, rev, split, sub),
        wires,
        100L,
      ).associateBy { it.id }

    assertEquals(SignalValue.StringVal("HelloWorld"), res["cat"]!!.runtime.outputs["out"])
    assertEquals(SignalValue.BoolVal(true), res["cb"]!!.runtime.outputs["out"])
    assertEquals(SignalValue.StringVal("Hello"), res["cstr"]!!.runtime.outputs["out"])
    assertEquals(SignalValue.NumberVal(5.0), res["len"]!!.runtime.outputs["out"])
    assertEquals(SignalValue.StringVal("olleH"), res["rev"]!!.runtime.outputs["out"])
    // 1-based index 3 of "Hello" -> "l"
    assertEquals(SignalValue.StringVal("l"), res["spl"]!!.runtime.outputs["out"])
    // 1-based indexes 3..5 of "Hello" -> "llo"
    assertEquals(SignalValue.StringVal("llo"), res["sub"]!!.runtime.outputs["out"])
  }

  @Test
  fun `1 bit memory saves permanently across release cycles until reset`() {
    val valConst =
      CircuitComponent(
        id = "val",
        type = ComponentType.CONSTANT,
        gridX = 0,
        gridY = 0,
        config = ComponentConfig(constantMode = ConstantMode.STRING, constantString = "DATA"),
      )
    val savBtn =
      CircuitComponent(
        id = "sav",
        type = ComponentType.BUTTON,
        gridX = 0,
        gridY = 3,
        config = ComponentConfig(buttonToggleable = true),
        runtime = ComponentRuntime(buttonActive = true),
      )
    val rstBtn =
      CircuitComponent(
        id = "rst",
        type = ComponentType.BUTTON,
        gridX = 0,
        gridY = 6,
        config = ComponentConfig(buttonToggleable = true),
        runtime = ComponentRuntime(buttonActive = false),
      )
    val relBtn =
      CircuitComponent(
        id = "rel",
        type = ComponentType.BUTTON,
        gridX = 0,
        gridY = 9,
        config = ComponentConfig(buttonToggleable = true),
        runtime = ComponentRuntime(buttonActive = false),
      )
    val mem = CircuitComponent(id = "mem", type = ComponentType.MEMORY_1BIT, gridX = 3, gridY = 0)
    val wires =
      listOf(
        Wire("w1", "val", "out", "mem", "val"),
        Wire("w2", "sav", "out", "mem", "save"),
        Wire("w3", "rst", "out", "mem", "rst"),
        Wire("w4", "rel", "out", "mem", "rel"),
      )

    // 1. Save "DATA", Rel=false -> stored in memory, output Unconnected
    var state = CircuitSimulator.step(listOf(valConst, savBtn, rstBtn, relBtn, mem), wires, 100L)
    assertEquals(SignalValue.StringVal("DATA"), state.first { it.id == "mem" }.runtime.savedMemoryValue)
    assertEquals(SignalValue.Unconnected, state.first { it.id == "mem" }.runtime.outputs["out"])

    // 2. Turn off Sav, change Val to something else, and turn ON Rel -> releases original "DATA"
    state =
      state.map {
        when (it.id) {
          "sav" -> it.copy(runtime = it.runtime.copy(buttonActive = false))
          "val" -> it.copy(config = it.config.copy(constantString = "OTHER"))
          "rel" -> it.copy(runtime = it.runtime.copy(buttonActive = true))
          else -> it
        }
      }
    state = CircuitSimulator.step(state, wires, 200L)
    assertEquals(SignalValue.StringVal("DATA"), state.first { it.id == "mem" }.runtime.outputs["out"])

    // 3. Turn OFF Rel -> output STAYS latched at "DATA" (V1.3 fix) and "DATA" permanently stays saved!
    state =
      state.map {
        if (it.id == "rel") it.copy(runtime = it.runtime.copy(buttonActive = false)) else it
      }
    state = CircuitSimulator.step(state, wires, 300L)
    assertEquals(SignalValue.StringVal("DATA"), state.first { it.id == "mem" }.runtime.outputs["out"])
    assertEquals(SignalValue.StringVal("DATA"), state.first { it.id == "mem" }.runtime.savedMemoryValue)

    // 4. Save "OTHER" while Rel=FALSE -> saved updates to "OTHER", Out STILL holds "DATA" until Rel triggers again
    state =
      state.map {
        if (it.id == "sav") it.copy(runtime = it.runtime.copy(buttonActive = true)) else it
      }
    state = CircuitSimulator.step(state, wires, 350L)
    assertEquals(SignalValue.StringVal("OTHER"), state.first { it.id == "mem" }.runtime.savedMemoryValue)
    assertEquals(SignalValue.StringVal("DATA"), state.first { it.id == "mem" }.runtime.outputs["out"])

    // 5. Re-trigger Rel=TRUE -> Out updates to "OTHER"
    state =
      state.map {
        when (it.id) {
          "sav" -> it.copy(runtime = it.runtime.copy(buttonActive = false))
          "rel" -> it.copy(runtime = it.runtime.copy(buttonActive = true))
          else -> it
        }
      }
    state = CircuitSimulator.step(state, wires, 380L)
    assertEquals(SignalValue.StringVal("OTHER"), state.first { it.id == "mem" }.runtime.outputs["out"])

    // 6. Trigger Rst -> clears saved memory to configured default (Undefined by default)
    state =
      state.map {
        when (it.id) {
          "rel" -> it.copy(runtime = it.runtime.copy(buttonActive = false))
          "rst" -> it.copy(runtime = it.runtime.copy(buttonActive = true))
          else -> it
        }
      }
    state = CircuitSimulator.step(state, wires, 400L)
    assertEquals(SignalValue.Unconnected, state.first { it.id == "mem" }.runtime.savedMemoryValue)
    assertEquals(SignalValue.Unconnected, state.first { it.id == "mem" }.runtime.outputs["out"])
  }

  @Test
  fun `1 bit memory resets to configured default value and allows direct stored modification`() {
    val rstBtn =
      CircuitComponent(
        id = "rst",
        type = ComponentType.BUTTON,
        gridX = 0,
        gridY = 0,
        config = ComponentConfig(buttonToggleable = true),
        runtime = ComponentRuntime(buttonActive = true),
      )
    val mem =
      CircuitComponent(
        id = "mem",
        type = ComponentType.MEMORY_1BIT,
        gridX = 3,
        gridY = 0,
        config = ComponentConfig(memoryDefaultMode = ConstantMode.NUMBER, memoryDefaultNumber = 77.0),
        runtime = ComponentRuntime(savedMemoryValue = SignalValue.StringVal("CUSTOM")),
      )
    val wires = listOf(Wire("w1", "rst", "out", "mem", "rst"))

    val res = CircuitSimulator.step(listOf(rstBtn, mem), wires, 100L).first { it.id == "mem" }
    assertEquals(SignalValue.NumberVal(77.0), res.runtime.savedMemoryValue)
  }

  @Test
  fun `8x8 screen respects 16x 32x and 64x resolution bounds`() {
    val cx = CircuitComponent(id = "cx", type = ComponentType.CONSTANT, gridX = 0, gridY = 0, config = ComponentConfig(constantMode = ConstantMode.NUMBER, constantNumber = 63.0))
    val cy = CircuitComponent(id = "cy", type = ComponentType.CONSTANT, gridX = 0, gridY = 3, config = ComponentConfig(constantMode = ConstantMode.NUMBER, constantNumber = 63.0))
    val px64 = CircuitComponent(id = "px", type = ComponentType.SCREEN_8X8, gridX = 3, gridY = 0, config = ComponentConfig(screen8x8Resolution = 64))
    val wires = listOf(Wire("w1", "cx", "out", "px", "x"), Wire("w2", "cy", "out", "px", "y"))

    val res64 = CircuitSimulator.step(listOf(cx, cy, px64), wires, 100L).first { it.id == "px" }
    assertTrue(res64.runtime.litPixels.contains(63 to 63))

    // At 32x resolution, (63,63) is out of bounds and ignored while (31,31) lights up
    val px32 = CircuitComponent(id = "px", type = ComponentType.SCREEN_8X8, gridX = 3, gridY = 0, config = ComponentConfig(screen8x8Resolution = 32))
    val oob32 = CircuitSimulator.step(listOf(cx, cy, px32), wires, 200L).first { it.id == "px" }
    assertFalse(oob32.runtime.litPixels.contains(63 to 63))

    val c31x = cx.copy(config = cx.config.copy(constantNumber = 31.0))
    val c31y = cy.copy(config = cy.config.copy(constantNumber = 31.0))
    val in32 = CircuitSimulator.step(listOf(c31x, c31y, px32), wires, 300L).first { it.id == "px" }
    assertTrue(in32.runtime.litPixels.contains(31 to 31))
  }

  @Test
  fun `save codec and 3-slot storage round-trip preserves components wires and memory`() {
    val tempDir = Files.createTempDirectory("circuitry_saves_test").toFile()
    try {
      val storage = CircuitSaveStorage(tempDir)
      assertEquals(3, storage.listSlots().size)
      assertTrue(storage.listSlots().all { it.isEmpty })

      val memComp =
        CircuitComponent(
          id = "m1",
          type = ComponentType.MEMORY_1BIT,
          gridX = 2,
          gridY = 4,
          config = ComponentConfig(memoryDefaultMode = ConstantMode.STRING, memoryDefaultString = "DEF"),
          runtime =
            ComponentRuntime(
              savedMemoryValue = SignalValue.StringVal("SAVED\n\"OK\""),
              releasedMemoryValue = SignalValue.NumberVal(88.0),
            ),
        )
      val cntComp =
        CircuitComponent(
          id = "c1",
          type = ComponentType.COUNTER,
          gridX = -2,
          gridY = 0,
          config = ComponentConfig(counterStep = 3.0, counterDefault = 7.0),
          runtime = ComponentRuntime(counterValue = 13.0),
        )
      val pxComp =
        CircuitComponent(
          id = "p1",
          type = ComponentType.SCREEN_8X8,
          gridX = 6,
          gridY = 0,
          config = ComponentConfig(screen8x8Resolution = 32),
          runtime = ComponentRuntime(litPixels = setOf(31 to 15)),
        )
      val wire = Wire(id = "w1", fromComponentId = "c1", fromPortId = "out", toComponentId = "m1", toPortId = "val")

      val snapshot =
        SavedCircuitSnapshot(
          cameraOffsetX = 120.5f,
          cameraOffsetY = -45.25f,
          zoom = 1.4f,
          components = listOf(memComp, cntComp, pxComp),
          wires = listOf(wire),
        )

      val savedInfo = storage.saveToSlot(2, snapshot).getOrThrow()
      assertFalse(savedInfo.isEmpty)
      assertEquals(3, savedInfo.componentCount)
      assertEquals(1, savedInfo.wireCount)

      val exportedJson = storage.encodeSlotForDownload(2).getOrThrow()
      val decoded = CircuitSaveCodec.decode(exportedJson).getOrThrow()
      assertEquals(3, decoded.components.size)
      assertEquals(1, decoded.wires.size)

      val loadedMem = decoded.components.first { it.id == "m1" }
      val loadedCnt = decoded.components.first { it.id == "c1" }
      val loadedPx = decoded.components.first { it.id == "p1" }
      assertEquals(SignalValue.StringVal("SAVED\n\"OK\""), loadedMem.runtime.savedMemoryValue)
      assertEquals(SignalValue.NumberVal(88.0), loadedMem.runtime.releasedMemoryValue)
      assertEquals(ConstantMode.STRING, loadedMem.config.memoryDefaultMode)
      assertEquals("DEF", loadedMem.config.memoryDefaultString)
      assertEquals(7.0, loadedCnt.config.counterDefault, 1e-6)
      assertEquals(13.0, loadedCnt.runtime.counterValue, 1e-6)
      assertEquals(32, loadedPx.config.screen8x8Resolution)
      assertTrue(loadedPx.runtime.litPixels.contains(31 to 15))
      assertEquals(1.4f, decoded.zoom, 1e-4f)
    } finally {
      tempDir.deleteRecursively()
    }
  }

  @Test
  fun `mux routes Universal True or False input dynamically based on Bool Action`() {
    val tBool = CircuitComponent(id = "tb", type = ComponentType.CONSTANT, gridX = 0, gridY = 0, config = ComponentConfig(constantMode = ConstantMode.BOOL, constantBool = true))
    val fStr = CircuitComponent(id = "fs", type = ComponentType.CONSTANT, gridX = 0, gridY = 3, config = ComponentConfig(constantMode = ConstantMode.STRING, constantString = "ALT"))
    val act = CircuitComponent(id = "act", type = ComponentType.CONSTANT, gridX = 0, gridY = 6, config = ComponentConfig(constantMode = ConstantMode.BOOL, constantBool = true))
    val mux = CircuitComponent(id = "mux", type = ComponentType.MUX, gridX = 3, gridY = 0)

    val wires =
      listOf(
        Wire("w1", "tb", "out", "mux", "true_in"),
        Wire("w2", "fs", "out", "mux", "false_in"),
        Wire("w3", "act", "out", "mux", "action"),
      )

    var res = CircuitSimulator.step(listOf(tBool, fStr, act, mux), wires, 100L).associateBy { it.id }
    assertEquals(SignalValue.BoolVal(true), res["mux"]!!.runtime.outputs["out"])

    // Flip Action to FALSE -> routes String "ALT"
    val actFalse = listOf(tBool, fStr, act.copy(config = act.config.copy(constantBool = false)), mux)
    res = CircuitSimulator.step(actFalse, wires, 200L).associateBy { it.id }
    assertEquals(SignalValue.StringVal("ALT"), res["mux"]!!.runtime.outputs["out"])

    // Switch True branch to Number 42 and Action=TRUE -> routes Number 42
    val tNum = CircuitComponent(id = "tb", type = ComponentType.CONSTANT, gridX = 0, gridY = 0, config = ComponentConfig(constantMode = ConstantMode.NUMBER, constantNumber = 42.0))
    res = CircuitSimulator.step(listOf(tNum, fStr, act, mux), wires, 300L).associateBy { it.id }
    assertEquals(SignalValue.NumberVal(42.0), res["mux"]!!.runtime.outputs["out"])
  }

  @Test
  fun `string components apply configurable constants when unwired and cancel when wired`() {
    val concat = CircuitComponent(id = "cat", type = ComponentType.STRING_CONCAT, gridX = 0, gridY = 0, config = ComponentConfig(constStrA = "PRE_", constStrB = "SUF"))
    val cmpB = CircuitComponent(id = "cb", type = ComponentType.STRING_COMPARE_BOOL, gridX = 0, gridY = 3, config = ComponentConfig(constStrA = "KEY", constStrB = "KEY"))
    val len = CircuitComponent(id = "len", type = ComponentType.STRING_LENGTH, gridX = 0, gridY = 6, config = ComponentConfig(constStrIn = "Logic"))
    val rev = CircuitComponent(id = "rev", type = ComponentType.STRING_REVERSE, gridX = 0, gridY = 9, config = ComponentConfig(constStrIn = "ABC"))
    val spl = CircuitComponent(id = "spl", type = ComponentType.STRING_SPLIT, gridX = 0, gridY = 12, config = ComponentConfig(constA = 2.0, constStrIn = "GATE"))
    val sub = CircuitComponent(id = "sub", type = ComponentType.STRING_SUBSTRING, gridX = 0, gridY = 15, config = ComponentConfig(constA = 2.0, constB = 4.0, constStrIn = "SPARK"))

    // Unwired: all evaluate from internal constants
    var res = CircuitSimulator.step(listOf(concat, cmpB, len, rev, spl, sub), emptyList(), 100L).associateBy { it.id }
    assertEquals(SignalValue.StringVal("PRE_SUF"), res["cat"]!!.runtime.outputs["out"])
    assertEquals(SignalValue.BoolVal(true), res["cb"]!!.runtime.outputs["out"])
    assertEquals(SignalValue.NumberVal(5.0), res["len"]!!.runtime.outputs["out"])
    assertEquals(SignalValue.StringVal("CBA"), res["rev"]!!.runtime.outputs["out"])
    assertEquals(SignalValue.StringVal("A"), res["spl"]!!.runtime.outputs["out"])
    assertEquals(SignalValue.StringVal("PAR"), res["sub"]!!.runtime.outputs["out"])

    // Wire override into concat.b -> cancels constStrB ("SUF") while keeping constStrA ("PRE_")
    val liveB = CircuitComponent(id = "lb", type = ComponentType.CONSTANT, gridX = 3, gridY = 0, config = ComponentConfig(constantMode = ConstantMode.STRING, constantString = "LIVE"))
    res = CircuitSimulator.step(listOf(concat, liveB), listOf(Wire("w1", "lb", "out", "cat", "b")), 200L).associateBy { it.id }
    assertEquals(SignalValue.StringVal("PRE_LIVE"), res["cat"]!!.runtime.outputs["out"])
  }

  @Test
  fun `string lowercase uppercase and insert compute accurately including helo example`() {
    val cStr =
      CircuitComponent(
        id = "cs",
        type = ComponentType.CONSTANT,
        gridX = 0,
        gridY = 0,
        config = ComponentConfig(constantMode = ConstantMode.STRING, constantString = "CiRcUiTrY"),
      )
    val cIns =
      CircuitComponent(
        id = "cins",
        type = ComponentType.CONSTANT,
        gridX = 0,
        gridY = 3,
        config = ComponentConfig(constantMode = ConstantMode.STRING, constantString = "l"),
      )
    val cSrc =
      CircuitComponent(
        id = "csrc",
        type = ComponentType.CONSTANT,
        gridX = 0,
        gridY = 6,
        config = ComponentConfig(constantMode = ConstantMode.STRING, constantString = "helo"),
      )
    val cInd1 =
      CircuitComponent(
        id = "ci1",
        type = ComponentType.CONSTANT,
        gridX = 0,
        gridY = 9,
        config = ComponentConfig(constantMode = ConstantMode.NUMBER, constantNumber = 2.0),
      )
    val cInd2 =
      CircuitComponent(
        id = "ci2",
        type = ComponentType.CONSTANT,
        gridX = 0,
        gridY = 12,
        config = ComponentConfig(constantMode = ConstantMode.NUMBER, constantNumber = 4.0),
      )

    val lower =
      CircuitComponent(
        id = "low",
        type = ComponentType.STRING_LOWERCASE,
        gridX = 3,
        gridY = 0,
        config = ComponentConfig(constStrIn = "HeLLo"),
      )
    val upper =
      CircuitComponent(
        id = "upr",
        type = ComponentType.STRING_UPPERCASE,
        gridX = 3,
        gridY = 3,
        config = ComponentConfig(constStrIn = "Logic"),
      )
    val insertConst =
      CircuitComponent(
        id = "insc",
        type = ComponentType.STRING_INSERT,
        gridX = 3,
        gridY = 6,
        config = ComponentConfig(constA = 2.0, constB = 4.0, constStrA = "l", constStrIn = "helo"),
      )
    val insertWired =
      CircuitComponent(
        id = "insw",
        type = ComponentType.STRING_INSERT,
        gridX = 3,
        gridY = 9,
      )

    // Unwired: evaluate directly from component configuration constants
    var res =
      CircuitSimulator.step(listOf(lower, upper, insertConst), emptyList(), 100L).associateBy {
        it.id
      }
    assertEquals(SignalValue.StringVal("hello"), res["low"]!!.runtime.outputs["out"])
    assertEquals(SignalValue.StringVal("LOGIC"), res["upr"]!!.runtime.outputs["out"])
    assertEquals(SignalValue.StringVal("hello"), res["insc"]!!.runtime.outputs["out"])

    // Wired: verify exact "helo" + "l" with Ind1=2, Ind2=4 -> "hello" and Lower/Upper live signals
    val wires =
      listOf(
        Wire("w1", "cs", "out", "low", "in"),
        Wire("w2", "cs", "out", "upr", "in"),
        Wire("w3", "ci1", "out", "insw", "ind1"),
        Wire("w4", "ci2", "out", "insw", "ind2"),
        Wire("w5", "cins", "out", "insw", "str"),
        Wire("w6", "csrc", "out", "insw", "srcstr"),
      )
    res =
      CircuitSimulator.step(
        listOf(cStr, cIns, cSrc, cInd1, cInd2, lower, upper, insertWired),
        wires,
        200L,
      ).associateBy { it.id }

    assertEquals(SignalValue.StringVal("circuitry"), res["low"]!!.runtime.outputs["out"])
    assertEquals(SignalValue.StringVal("CIRCUITRY"), res["upr"]!!.runtime.outputs["out"])
    assertEquals(SignalValue.StringVal("hello"), res["insw"]!!.runtime.outputs["out"])
  }

  @Test
  fun `manual repository exposes shortened IO glossary and unlocked vector2 sensors categories`() {
    val tokens = com.example.circuit.data.ManualRepository.shortenedIoGlossary.map { it.symbol }
    assertTrue(tokens.containsAll(listOf("Str", "Num", "A / B", "Bool", "Uni", "Srcstr", "Ind", "Vec2")))
    assertFalse(com.example.circuit.model.ComponentCategory.VECTOR2.isUpcoming)
    assertFalse(com.example.circuit.model.ComponentCategory.SENSORS.isUpcoming)
  }

  @Test
  fun `touchscreen outputs detailed decimal coordinates and vector2 split extracts X and Y`() {
    val touch =
      CircuitComponent(
        id = "tch",
        type = ComponentType.TOUCHSCREEN,
        gridX = 0,
        gridY = 0,
        runtime = ComponentRuntime(touchX = 3.4827, touchY = -1.6294),
      )
    val split =
      CircuitComponent(
        id = "v2s",
        type = ComponentType.VECTOR2_SPLIT,
        gridX = 3,
        gridY = 0,
        config = ComponentConfig(constA = 9.0, constB = -4.5),
      )
    val screen = CircuitComponent(id = "scr", type = ComponentType.SCREEN, gridX = 6, gridY = 0)

    // Unwired Vector2 Split uses fallback constA/constB
    var res = CircuitSimulator.step(listOf(touch, split, screen), emptyList(), 100L).associateBy { it.id }
    assertEquals(SignalValue.Vector2Val(3.483, -1.629), res["tch"]!!.runtime.outputs["out"])
    assertEquals("(3.483, -1.629)", res["tch"]!!.runtime.outputs["out"]!!.formatShort())
    assertEquals(SignalValue.NumberVal(9.0), res["v2s"]!!.runtime.outputs["x"])
    assertEquals(SignalValue.NumberVal(-4.5), res["v2s"]!!.runtime.outputs["y"])

    // Wired: Touchscreen -> Vector2 Split + Touchscreen -> Universal Screen
    val wires =
      listOf(
        Wire("w1", "tch", "out", "v2s", "in"),
        Wire("w2", "tch", "out", "scr", "in"),
      )
    res = CircuitSimulator.step(listOf(touch, split, screen), wires, 200L).associateBy { it.id }
    assertEquals(3.483, (res["v2s"]!!.runtime.outputs["x"] as SignalValue.NumberVal).value, 1e-6)
    assertEquals(-1.629, (res["v2s"]!!.runtime.outputs["y"] as SignalValue.NumberVal).value, 1e-6)
    assertEquals(SignalValue.Vector2Val(3.483, -1.629), res["scr"]!!.runtime.inputs["in"])
  }

  @Test
  fun `vector2 wiring validates vector2 and universal ports while rejecting incompatible types`() {
    val touch = CircuitComponent(id = "t", type = ComponentType.TOUCHSCREEN, gridX = 0, gridY = 0)
    val split = CircuitComponent(id = "v", type = ComponentType.VECTOR2_SPLIT, gridX = 3, gridY = 0)
    val screen = CircuitComponent(id = "s", type = ComponentType.SCREEN, gridX = 6, gridY = 0)
    val add = CircuitComponent(id = "a", type = ComponentType.ADD, gridX = 6, gridY = 3)
    val cst = CircuitComponent(id = "c", type = ComponentType.CONSTANT, gridX = 0, gridY = 3)

    val touchOut = touch.type.ports.first { it.id == "out" }
    val splitIn = split.type.ports.first { it.id == "in" }
    val splitX = split.type.ports.first { it.id == "x" }
    val screenIn = screen.type.ports.first { it.id == "in" }
    val addInA = add.type.ports.first { it.id == "a" }
    val addOut = add.type.ports.first { it.id == "out" }
    val cstOut = cst.type.ports.first { it.id == "out" }

    assertTrue(CircuitSimulator.validateWire(touch, touchOut, split, splitIn) is WireValidationResult.Valid)
    assertTrue(CircuitSimulator.validateWire(touch, touchOut, screen, screenIn) is WireValidationResult.Valid)
    assertTrue(CircuitSimulator.validateWire(cst, cstOut, split, splitIn) is WireValidationResult.Valid)
    assertTrue(CircuitSimulator.validateWire(split, splitX, add, addInA) is WireValidationResult.Valid)
    assertTrue(CircuitSimulator.validateWire(touch, touchOut, add, addInA) is WireValidationResult.Invalid)
    assertTrue(CircuitSimulator.validateWire(add, addOut, split, splitIn) is WireValidationResult.Invalid)
  }

  @Test
  fun `v1_6 save codec round-trip preserves touchscreen coords and vector2 memory values`() {
    val touch =
      CircuitComponent(
        id = "t1",
        type = ComponentType.TOUCHSCREEN,
        gridX = 1,
        gridY = 2,
        runtime = ComponentRuntime(touchX = -4.1234, touchY = 7.5678),
      )
    val split =
      CircuitComponent(
        id = "v1",
        type = ComponentType.VECTOR2_SPLIT,
        gridX = 4,
        gridY = 2,
        config = ComponentConfig(constA = 2.5, constB = -3.75),
      )
    val mem =
      CircuitComponent(
        id = "m1",
        type = ComponentType.MEMORY_1BIT,
        gridX = 7,
        gridY = 2,
        runtime =
          ComponentRuntime(
            savedMemoryValue = SignalValue.Vector2Val(-4.1234, 7.5678),
            releasedMemoryValue = SignalValue.Vector2Val(2.5, -3.75),
          ),
      )
    val snap =
      SavedCircuitSnapshot(
        appVersion = CircuitSaveCodec.CURRENT_APP_VERSION,
        components = listOf(touch, split, mem),
        wires = listOf(Wire("w1", "t1", "out", "v1", "in")),
      )
    val encoded = CircuitSaveCodec.encode(snap, "V1.6 Vector2")
    val decoded = CircuitSaveCodec.decode(encoded).getOrThrow()

    assertEquals("3.07", decoded.appVersion)
    val decTouch = decoded.components.first { it.id == "t1" }
    val decSplit = decoded.components.first { it.id == "v1" }
    val decMem = decoded.components.first { it.id == "m1" }
    assertEquals(-4.1234, decTouch.runtime.touchX, 1e-6)
    assertEquals(7.5678, decTouch.runtime.touchY, 1e-6)
    assertEquals(SignalValue.Vector2Val(-4.1234, 7.5678), decTouch.runtime.outputs["out"])
    assertEquals(2.5, decSplit.config.constA, 1e-6)
    assertEquals(-3.75, decSplit.config.constB, 1e-6)
    assertEquals(SignalValue.Vector2Val(-4.1234, 7.5678), decMem.runtime.savedMemoryValue)
    assertEquals(SignalValue.Vector2Val(2.5, -3.75), decMem.runtime.releasedMemoryValue)
  }

  @Test
  fun `v1_9 accurate numerals cap at 3 decimals across math and round`() {
    val div =
      CircuitComponent(
        id = "div",
        type = ComponentType.DIVIDE,
        gridX = 0,
        gridY = 0,
        config = ComponentConfig(constA = 1.0, constB = 3.0),
      )
    val rnd =
      CircuitComponent(
        id = "rnd",
        type = ComponentType.ROUND,
        gridX = 3,
        gridY = 0,
        config = ComponentConfig(roundDecimals = 3, constIn = 3.14159265),
      )
    val res = CircuitSimulator.step(listOf(div, rnd), emptyList(), 100L).associateBy { it.id }
    assertEquals(0.333, (res["div"]!!.runtime.outputs["out"] as SignalValue.NumberVal).value, 1e-6)
    assertEquals("0.333", res["div"]!!.runtime.outputs["out"]!!.formatShort())
    assertEquals(3.142, (res["rnd"]!!.runtime.outputs["out"] as SignalValue.NumberVal).value, 1e-6)
  }

  @Test
  fun `v1_7 mux 4 and mux 6 route universal channels with action clamping and fallback`() {
    val s1 = CircuitComponent(id = "s1", type = ComponentType.CONSTANT, gridX = 0, gridY = 0, config = ComponentConfig(constantMode = ConstantMode.STRING, constantString = "ONE"))
    val n2 = CircuitComponent(id = "n2", type = ComponentType.CONSTANT, gridX = 0, gridY = 2, config = ComponentConfig(constantMode = ConstantMode.NUMBER, constantNumber = 22.5))
    val b3 = CircuitComponent(id = "b3", type = ComponentType.CONSTANT, gridX = 0, gridY = 4, config = ComponentConfig(constantMode = ConstantMode.BOOL, constantBool = true))
    val v4 = CircuitComponent(id = "v4", type = ComponentType.TOUCHSCREEN_COMPONENT, gridX = 0, gridY = 6, runtime = ComponentRuntime(touchX = 1.25, touchY = -2.75))
    val act4 = CircuitComponent(id = "a4", type = ComponentType.CONSTANT, gridX = 0, gridY = 8, config = ComponentConfig(constantMode = ConstantMode.NUMBER, constantNumber = 4.0))
    val mux4 = CircuitComponent(id = "m4", type = ComponentType.MUX_4, gridX = 3, gridY = 0, config = ComponentConfig(constIn = 2.0))
    val mux6 = CircuitComponent(id = "m6", type = ComponentType.MUX_6, gridX = 6, gridY = 0, config = ComponentConfig(constIn = 5.0))

    val wires =
      listOf(
        Wire("w1", "s1", "out", "m4", "in1"),
        Wire("w2", "n2", "out", "m4", "in2"),
        Wire("w3", "b3", "out", "m4", "in3"),
        Wire("w4", "v4", "out", "m4", "in4"),
        Wire("w5", "act4", "out", "m4", "action"),
        Wire("w6", "s1", "out", "m6", "in1"),
        Wire("w7", "b3", "out", "m6", "in5"),
        Wire("w8", "v4", "out", "m6", "in6"),
      )

    // Action=4 -> m4 outputs Vector2(1.25, -2.75); m6 unwired Action uses constIn=5 -> TRUE
    var res = CircuitSimulator.step(listOf(s1, n2, b3, v4, act4, mux4, mux6), wires.map { if (it.fromComponentId == "act4") it.copy(fromComponentId = "a4") else it }, 100L).associateBy { it.id }
    assertEquals(SignalValue.Vector2Val(1.25, -2.75), res["m4"]!!.runtime.outputs["out"])
    assertEquals(SignalValue.BoolVal(true), res["m6"]!!.runtime.outputs["out"])

    // Action=99 clamps to channel 4 on m4; Action=0 clamps to channel 1 on m4
    val clampedHi = res.values.map { if (it.id == "a4") it.copy(config = it.config.copy(constantNumber = 99.0)) else it }
    res = CircuitSimulator.step(clampedHi, wires.map { if (it.fromComponentId == "act4") it.copy(fromComponentId = "a4") else it }, 200L).associateBy { it.id }
    assertEquals(SignalValue.Vector2Val(1.25, -2.75), res["m4"]!!.runtime.outputs["out"])

    val clampedLo = res.values.map { if (it.id == "a4") it.copy(config = it.config.copy(constantNumber = -5.0)) else it }
    res = CircuitSimulator.step(clampedLo, wires.map { if (it.fromComponentId == "act4") it.copy(fromComponentId = "a4") else it }, 300L).associateBy { it.id }
    assertEquals(SignalValue.StringVal("ONE"), res["m4"]!!.runtime.outputs["out"])
  }

  @Test
  fun `v1_7 vector2 distance normalize magnitude and component touchscreen compute accurately`() {
    assertEquals("Touchscreen (Screen)", ComponentType.TOUCHSCREEN.displayName)
    assertEquals("Touchscreen (Component)", ComponentType.TOUCHSCREEN_COMPONENT.displayName)

    val tpad =
      CircuitComponent(
        id = "tpad",
        type = ComponentType.TOUCHSCREEN_COMPONENT,
        gridX = 0,
        gridY = 0,
        runtime = ComponentRuntime(touchX = 2.0, touchY = 3.0),
      )
    val diag = CircuitComponent(id = "diag", type = ComponentType.VECTOR2_DIST_DIAGONAL, gridX = 3, gridY = 0)
    val straight = CircuitComponent(id = "str", type = ComponentType.VECTOR2_DIST_STRAIGHT, gridX = 3, gridY = 3)
    val norm = CircuitComponent(id = "norm", type = ComponentType.VECTOR2_NORMALIZE, gridX = 3, gridY = 6)
    val mag = CircuitComponent(id = "mag", type = ComponentType.VECTOR2_MAGNITUDE, gridX = 3, gridY = 9)
    val diagFb =
      CircuitComponent(
        id = "dfb",
        type = ComponentType.VECTOR2_DIST_DIAGONAL,
        gridX = 6,
        gridY = 0,
        config = ComponentConfig(constA = 3.0, constB = 4.0),
      )

    val wires =
      listOf(
        Wire("w1", "tpad", "out", "diag", "a"),
        Wire("w2", "tpad", "out", "str", "a"),
        Wire("w3", "tpad", "out", "norm", "in"),
        Wire("w4", "tpad", "out", "mag", "in"),
      )

    val res = CircuitSimulator.step(listOf(tpad, diag, straight, norm, mag, diagFb), wires, 100L).associateBy { it.id }
    // hypot(2 - 0, 3 - 0) = 3.605551... -> 3.606 (3 decimal cap)
    assertEquals(3.606, (res["diag"]!!.runtime.outputs["out"] as SignalValue.NumberVal).value, 1e-6)
    assertEquals(5.0, (res["str"]!!.runtime.outputs["out"] as SignalValue.NumberVal).value, 1e-6)
    assertEquals(1.0, (res["norm"]!!.runtime.outputs["out"] as SignalValue.NumberVal).value, 1e-6)
    assertEquals(3.606, (res["mag"]!!.runtime.outputs["out"] as SignalValue.NumberVal).value, 1e-6)
    assertEquals(5.0, (res["dfb"]!!.runtime.outputs["out"] as SignalValue.NumberVal).value, 1e-6)

    // Backend service inspector reports function, fallbacks & state cleanly without Grid=(x,y)
    val overview = com.example.circuit.ui.describeComponentBackend(res["dfb"]!!, wires)
    assertTrue(overview.functionSummary.contains("hypot"))
    assertTrue(overview.fallbacksSummary.contains("A=(3,4)"))
    assertTrue(overview.fallbacksSummary.contains("B=(0,0)"))
    assertFalse(overview.stateSummary.contains("Grid="))
  }

  @Test
  fun `v1_8 rgb source hex encoder and color helpers translate accurately`() {
    assertEquals("#38BDF8", rgbToHex(56, 189, 248))
    assertEquals(Triple(56, 189, 248), parseHexToRgb("#38bdf8"))
    val (h, s, v) = hexToHsv("#FF9100")
    assertEquals("#FF9100", hsvToHex(h, s, v))
    assertEquals("#38BDF8", parseClipboardToHex("RGB(56, 189, 248)"))
    assertEquals("#33BBFF", parseClipboardToHex("#3bf"))

    val rgbSrc =
      CircuitComponent(
        id = "rgb",
        type = ComponentType.RGB_SOURCE,
        gridX = 0,
        gridY = 0,
        config = ComponentConfig(rgbSourceHex = "#22D3EE"),
      )
    val hexEncWired = CircuitComponent(id = "hexc", type = ComponentType.HEX_ENCODER, gridX = 3, gridY = 0)
    val hexEncFallback =
      CircuitComponent(
        id = "hexfb",
        type = ComponentType.HEX_ENCODER,
        gridX = 3,
        gridY = 3,
        config = ComponentConfig(hexEncoderR = 255, hexEncoderG = 94, hexEncoderB = 20),
      )

    val res =
      CircuitSimulator.step(
        listOf(rgbSrc, hexEncWired, hexEncFallback),
        listOf(Wire("w1", "rgb", "out", "hexc", "in")),
        100L,
      ).associateBy { it.id }

    assertEquals(SignalValue.RgbVal(34, 211, 238), res["rgb"]!!.runtime.outputs["out"])
    assertEquals(SignalValue.HexColorVal("#22D3EE"), res["hexc"]!!.runtime.outputs["out"])
    assertEquals(SignalValue.HexColorVal("#FF5E14"), res["hexfb"]!!.runtime.outputs["out"])
  }

  @Test
  fun `v1_8 lamp activation and hex color wiring with fallback`() {
    val btnOn =
      CircuitComponent(
        id = "btn",
        type = ComponentType.BUTTON,
        gridX = 0,
        gridY = 0,
        config = ComponentConfig(buttonToggleable = true),
        runtime = ComponentRuntime(buttonActive = true),
      )
    val hexConst =
      CircuitComponent(
        id = "hex",
        type = ComponentType.CONSTANT,
        gridX = 0,
        gridY = 3,
        config = ComponentConfig(constantMode = ConstantMode.HEX_COLOR, constantHexColor = "#A855F7"),
      )
    val lamp =
      CircuitComponent(
        id = "lamp",
        type = ComponentType.LAMP,
        gridX = 3,
        gridY = 0,
        config = ComponentConfig(lampDefaultHex = "#FF9100"),
      )

    // Activated with fallback Hex
    var res =
      CircuitSimulator.step(listOf(btnOn, hexConst, lamp), listOf(Wire("w1", "btn", "out", "lamp", "in")), 100L)
        .associateBy { it.id }
    assertEquals(SignalValue.BoolVal(true), res["lamp"]!!.runtime.inputs["in"])
    assertEquals(SignalValue.Unconnected, res["lamp"]!!.runtime.inputs["color"])

    // Activated with wired Hex color
    res =
      CircuitSimulator.step(
        listOf(btnOn, hexConst, lamp),
        listOf(Wire("w1", "btn", "out", "lamp", "in"), Wire("w2", "hex", "out", "lamp", "color")),
        200L,
      ).associateBy { it.id }
    assertEquals(SignalValue.HexColorVal("#A855F7"), res["lamp"]!!.runtime.inputs["color"])
  }

  @Test
  fun `v1_8 screen and 8x8 screen accept hex color without clobbering unwired screen text`() {
    val hexSrc =
      CircuitComponent(
        id = "h",
        type = ComponentType.CONSTANT,
        gridX = 0,
        gridY = 0,
        config = ComponentConfig(constantMode = ConstantMode.HEX_COLOR, constantHexColor = "#00E676"),
      )
    val scr =
      CircuitComponent(
        id = "scr",
        type = ComponentType.SCREEN,
        gridX = 3,
        gridY = 0,
        config = ComponentConfig(customDisplayText = "READY"),
      )
    val px = CircuitComponent(id = "px", type = ComponentType.SCREEN_8X8, gridX = 3, gridY = 3)
    val wires =
      listOf(
        Wire("w1", "h", "out", "scr", "color"),
        Wire("w2", "h", "out", "px", "color"),
      )

    val res = CircuitSimulator.step(listOf(hexSrc, scr, px), wires, 100L).associateBy { it.id }
    assertEquals(SignalValue.HexColorVal("#00E676"), res["scr"]!!.runtime.inputs["color"])
    assertEquals(SignalValue.Unconnected, res["scr"]!!.runtime.inputs["in"])
    assertEquals("READY", res["scr"]!!.config.customDisplayText)
    assertEquals(SignalValue.HexColorVal("#00E676"), res["px"]!!.runtime.inputs["color"])
  }

  @Test
  fun `v1_8 constant outputs vector2 and hex color modes`() {
    val cVec =
      CircuitComponent(
        id = "cv",
        type = ComponentType.CONSTANT,
        gridX = 0,
        gridY = 0,
        config = ComponentConfig(constantMode = ConstantMode.VECTOR2, constantVecX = 3.5, constantVecY = -2.25),
      )
    val cHex =
      CircuitComponent(
        id = "ch",
        type = ComponentType.CONSTANT,
        gridX = 0,
        gridY = 3,
        config = ComponentConfig(constantMode = ConstantMode.HEX_COLOR, constantHexColor = "#22d3ee"),
      )
    val res = CircuitSimulator.step(listOf(cVec, cHex), emptyList(), 100L).associateBy { it.id }
    assertEquals(SignalValue.Vector2Val(3.5, -2.25), res["cv"]!!.runtime.outputs["out"])
    assertEquals(SignalValue.HexColorVal("#22D3EE"), res["ch"]!!.runtime.outputs["out"])
  }

  @Test
  fun `v1_8 memory 8bit stores 8 independent permanent slots and clears only active address`() {
    val addrConst =
      CircuitComponent(
        id = "addr",
        type = ComponentType.CONSTANT,
        gridX = 0,
        gridY = 0,
        config = ComponentConfig(constantMode = ConstantMode.NUMBER, constantNumber = 1.0),
      )
    val clrConst =
      CircuitComponent(
        id = "clr",
        type = ComponentType.CONSTANT,
        gridX = 0,
        gridY = 2,
        config = ComponentConfig(constantMode = ConstantMode.BOOL, constantBool = false),
      )
    val setConst =
      CircuitComponent(
        id = "setv",
        type = ComponentType.CONSTANT,
        gridX = 0,
        gridY = 4,
        config = ComponentConfig(constantMode = ConstantMode.STRING, constantString = "SLOT_ONE"),
      )
    val mem8 = CircuitComponent(id = "m8", type = ComponentType.MEMORY_8BIT, gridX = 3, gridY = 0)
    val wires =
      listOf(
        Wire("w1", "addr", "out", "m8", "addr"),
        Wire("w2", "clr", "out", "m8", "clr"),
        Wire("w3", "setv", "out", "m8", "set"),
      )

    // Store Slot 1
    var state = CircuitSimulator.step(listOf(addrConst, clrConst, setConst, mem8), wires, 100L)
    assertEquals(SignalValue.StringVal("SLOT_ONE"), state.first { it.id == "m8" }.runtime.outputs["out"])

    // Switch to Slot 5 & store HexColorVal
    state =
      state.map {
        when (it.id) {
          "addr" -> it.copy(config = it.config.copy(constantNumber = 5.0))
          "setv" -> it.copy(config = it.config.copy(constantMode = ConstantMode.HEX_COLOR, constantHexColor = "#38BDF8"))
          else -> it
        }
      }
    state = CircuitSimulator.step(state, wires, 200L)
    assertEquals(SignalValue.HexColorVal("#38BDF8"), state.first { it.id == "m8" }.runtime.outputs["out"])
    assertEquals(SignalValue.StringVal("SLOT_ONE"), state.first { it.id == "m8" }.runtime.memory8Slots[1])

    // Switch back to Slot 1 (without Set) and trigger Clr -> ONLY Slot 1 clears
    state =
      state.map {
        when (it.id) {
          "addr" -> it.copy(config = it.config.copy(constantNumber = 1.0))
          "clr" -> it.copy(config = it.config.copy(constantBool = true))
          else -> it
        }
      }
    state = CircuitSimulator.step(state, wires.filterNot { it.id == "w3" }, 300L)
    val m8Cleared = state.first { it.id == "m8" }
    assertEquals(SignalValue.Unconnected, m8Cleared.runtime.outputs["out"])
    assertFalse(m8Cleared.runtime.memory8Slots.containsKey(1))
    assertEquals(SignalValue.HexColorVal("#38BDF8"), m8Cleared.runtime.memory8Slots[5])
  }

  @Test
  fun `v1_8 rgb and hex wiring validates color connections and rejects mismatches`() {
    val rgb = CircuitComponent(id = "rgb", type = ComponentType.RGB_SOURCE, gridX = 0, gridY = 0)
    val hex = CircuitComponent(id = "hex", type = ComponentType.HEX_ENCODER, gridX = 3, gridY = 0)
    val lamp = CircuitComponent(id = "lamp", type = ComponentType.LAMP, gridX = 6, gridY = 0)
    val scr = CircuitComponent(id = "scr", type = ComponentType.SCREEN, gridX = 6, gridY = 3)
    val cst = CircuitComponent(id = "cst", type = ComponentType.CONSTANT, gridX = 0, gridY = 3)

    val rgbOut = rgb.type.ports.first { it.id == "out" }
    val hexIn = hex.type.ports.first { it.id == "in" }
    val hexOut = hex.type.ports.first { it.id == "out" }
    val lampIn = lamp.type.ports.first { it.id == "in" }
    val lampColor = lamp.type.ports.first { it.id == "color" }
    val scrColor = scr.type.ports.first { it.id == "color" }
    val cstOut = cst.type.ports.first { it.id == "out" }

    assertTrue(CircuitSimulator.validateWire(rgb, rgbOut, hex, hexIn) is WireValidationResult.Valid)
    assertTrue(CircuitSimulator.validateWire(hex, hexOut, lamp, lampColor) is WireValidationResult.Valid)
    assertTrue(CircuitSimulator.validateWire(hex, hexOut, scr, scrColor) is WireValidationResult.Valid)
    assertTrue(CircuitSimulator.validateWire(cst, cstOut, lamp, lampColor) is WireValidationResult.Valid)
    // V1.9: Lamp & Screen now accept both RGB and HEX_COLOR on their color port
    assertTrue(CircuitSimulator.validateWire(rgb, rgbOut, lamp, lampColor) is WireValidationResult.Valid)
    assertTrue(CircuitSimulator.validateWire(rgb, rgbOut, scr, scrColor) is WireValidationResult.Valid)
    // HEX_ENCODER still strictly accepts RGB (not HEX_COLOR), and Lamp in remains BOOLEAN
    assertTrue(CircuitSimulator.validateWire(hex, hexOut, hex, hexIn) is WireValidationResult.Invalid)
    assertTrue(CircuitSimulator.validateWire(hex, hexOut, lamp, lampIn) is WireValidationResult.Invalid)
  }

  @Test
  fun `v1_8 save codec round-trip preserves color components 8bit memory and constant modes`() {
    val rgb = CircuitComponent(id = "rgb1", type = ComponentType.RGB_SOURCE, gridX = 0, gridY = 0, config = ComponentConfig(rgbSourceHex = "#A855F7"))
    val hex = CircuitComponent(id = "hex1", type = ComponentType.HEX_ENCODER, gridX = 3, gridY = 0, config = ComponentConfig(hexEncoderR = 11, hexEncoderG = 22, hexEncoderB = 33))
    val lamp = CircuitComponent(id = "lamp1", type = ComponentType.LAMP, gridX = 6, gridY = 0, config = ComponentConfig(lampDefaultHex = "#22D3EE"))
    val mem8 =
      CircuitComponent(
        id = "mem8",
        type = ComponentType.MEMORY_8BIT,
        gridX = 9,
        gridY = 0,
        config = ComponentConfig(memory8Address = 3),
        runtime =
          ComponentRuntime(
            memory8Slots = mapOf(1 to SignalValue.HexColorVal("#FF9100"), 3 to SignalValue.RgbVal(10, 20, 30)),
          ),
      )
    val cVec = CircuitComponent(id = "cv1", type = ComponentType.CONSTANT, gridX = 0, gridY = 4, config = ComponentConfig(constantMode = ConstantMode.VECTOR2, constantVecX = 4.5, constantVecY = -1.25))
    val cHex = CircuitComponent(id = "ch1", type = ComponentType.CONSTANT, gridX = 3, gridY = 4, config = ComponentConfig(constantMode = ConstantMode.HEX_COLOR, constantHexColor = "#00E676"))

    val json =
      CircuitSaveCodec.encode(
        SavedCircuitSnapshot(
          appVersion = CircuitSaveCodec.CURRENT_APP_VERSION,
          components = listOf(rgb, hex, lamp, mem8, cVec, cHex),
          wires = emptyList(),
        ),
        "V1.8 Color & 8MEM",
      )
    val dec = CircuitSaveCodec.decode(json).getOrThrow()
    assertEquals("3.07", dec.appVersion)
    assertEquals("#A855F7", dec.components.first { it.id == "rgb1" }.config.rgbSourceHex)
    assertEquals(22, dec.components.first { it.id == "hex1" }.config.hexEncoderG)
    assertEquals("#22D3EE", dec.components.first { it.id == "lamp1" }.config.lampDefaultHex)
    val decM8 = dec.components.first { it.id == "mem8" }
    assertEquals(3, decM8.config.memory8Address)
    assertEquals(SignalValue.HexColorVal("#FF9100"), decM8.runtime.memory8Slots[1])
    assertEquals(SignalValue.RgbVal(10, 20, 30), decM8.runtime.memory8Slots[3])
    assertEquals(ConstantMode.VECTOR2, dec.components.first { it.id == "cv1" }.config.constantMode)
    assertEquals("#00E676", dec.components.first { it.id == "ch1" }.config.constantHexColor)
  }

  @Test
  fun `debugger audits backend deep accuracy all 59 components and 1xNx4 cross matrix`() = runTest {
    val tempSavesDir = Files.createTempDirectory("circuitry_dbg_saves").toFile()
    try {
      val progressUpdates = mutableListOf<Int>()
      var finalComboCount = 0
      var expectedCombos = 0
      val report =
        CircuitBugTesterBot.runFullPlaytest(
          boardComponents =
            listOf(
              CircuitComponent(
                id = "board_const",
                type = ComponentType.CONSTANT,
                gridX = 0,
                gridY = 0,
                config = ComponentConfig(constantMode = ConstantMode.NUMBER, constantNumber = 21.0),
              ),
              CircuitComponent(id = "board_scr", type = ComponentType.SCREEN, gridX = 3, gridY = 0),
            ),
          boardWires = listOf(Wire("bw1", "board_const", "out", "board_scr", "in")),
          savesDir = tempSavesDir,
          stepDelayMs = 0L,
        ) { progress ->
          progressUpdates.add(progress.completedTests)
          finalComboCount = progress.combosTestedSoFar
          expectedCombos = progress.totalConnectionCombos
        }

      assertTrue("Expected all debugger suites to pass, failures=${report.entries.filter { !it.passed }}", report.allPassed)
      assertEquals(0, report.failedCount)
      assertEquals("3.07", report.appVersion)
      assertEquals(65, ComponentType.entries.size)
      val expectedPerComponent = 10 + 5 + ComponentType.entries.size * 4 // 10 + 5 + 260 = 275
      assertEquals(ComponentType.entries.size * expectedPerComponent, expectedCombos)
      assertEquals(17875, finalComboCount)
      assertTrue(report.entries.size >= ComponentType.entries.size + 9)
      assertTrue(report.entries.any { it.category == com.example.circuit.engine.DebuggerCategory.BACKEND })
      assertTrue(report.entries.any { it.category == com.example.circuit.engine.DebuggerCategory.COLOR })
      assertTrue(report.entries.any { it.category == com.example.circuit.engine.DebuggerCategory.VECTOR2 })
      assertTrue(report.entries.any { it.category == com.example.circuit.engine.DebuggerCategory.UI })
      val backendEntry = report.entries.first { it.id == "backend_deep_accuracy" }
      assertTrue(backendEntry.passed)
      assertTrue(backendEntry.traces.any { it.stepLabel.contains("V2.0 Grounds") && it.passed })

      // Every single component must have 10 randomized Proper & Improper wiring combos, 5 Config combos, and Cross-Matrix traces
      for (type in ComponentType.entries) {
        val entry = report.entries.first { it.componentType == type }
        val comboTraces = entry.traces.filter { it.taskAspect == "Proper" || it.taskAspect == "Improper" }
        assertEquals("Expected 10 randomized wiring combos for ${type.name}", 10, comboTraces.size)
        assertTrue("Expected Proper wiring combo(s) for ${type.name}", comboTraces.any { it.taskAspect == "Proper" })
        assertTrue("Expected Improper wiring combo(s) for ${type.name}", comboTraces.any { it.taskAspect == "Improper" })
        val cfgTraces = entry.traces.filter { it.taskAspect == "ConfigProper" || it.taskAspect == "ConfigImproper" }
        assertEquals("Expected 5 standalone config combos for ${type.name}", 5, cfgTraces.size)
        assertTrue("Expected ConfigProper for ${type.name}", cfgTraces.any { it.taskAspect == "ConfigProper" })
        assertTrue("Expected ConfigImproper for ${type.name}", cfgTraces.any { it.taskAspect == "ConfigImproper" })
        assertTrue("Expected Cross-Matrix traces for ${type.name}", entry.traces.any { it.stepLabel.startsWith("Cross-Matrix [") })
      }

      assertTrue(progressUpdates.isNotEmpty())
      val logText = report.toDetailedTextLog()
      assertTrue(logText.contains("CIRCUITRY V3.07 DEBUGGER PLAYTEST & BACKEND LOG"))
      assertTrue(logText.contains("CATEGORY: BACKEND"))
      assertTrue(logText.contains("CATEGORY: COLOR"))
      assertTrue(logText.contains("CATEGORY: UI"))
      assertTrue(logText.contains("Full 64x64 Matrix Sweep"))
    } finally {
      tempSavesDir.deleteRecursively()
    }
  }

  @Test
  fun `v1_9 signal display names and colors match Str amber Rgb rainbow and Hx orange`() {
    assertEquals("Str", com.example.circuit.model.SignalType.STRING.displayName)
    assertEquals("Rgb", com.example.circuit.model.SignalType.RGB.displayName)
    assertEquals("Hx", com.example.circuit.model.SignalType.HEX_COLOR.displayName)
    assertEquals(com.example.ui.theme.NodeStringAmber, com.example.circuit.model.SignalType.STRING.color)
    assertEquals(com.example.ui.theme.NodeHexOrange, com.example.circuit.model.SignalType.HEX_COLOR.color)
    assertEquals(com.example.ui.theme.NodeRgbCyan, com.example.circuit.model.SignalType.RGB.color)
    assertTrue(com.example.ui.theme.RainbowColors.size >= 6)
    assertTrue(com.example.ui.theme.RainbowDimColors.size >= 6)
  }

  @Test
  fun `v1_9 vector2 combiner combines wired and fallback X Y into Vector2`() {
    val cX = CircuitComponent(id = "cx", type = ComponentType.CONSTANT, gridX = 0, gridY = 0, config = ComponentConfig(constantMode = ConstantMode.NUMBER, constantNumber = 4.25))
    val cY = CircuitComponent(id = "cy", type = ComponentType.CONSTANT, gridX = 0, gridY = 2, config = ComponentConfig(constantMode = ConstantMode.NUMBER, constantNumber = -7.5))
    val combWired = CircuitComponent(id = "cmbw", type = ComponentType.VECTOR2_COMBINER, gridX = 3, gridY = 0)
    val combFb = CircuitComponent(id = "cmbf", type = ComponentType.VECTOR2_COMBINER, gridX = 3, gridY = 3, config = ComponentConfig(constA = -1.5, constB = 9.125))
    val wires = listOf(Wire("w1", "cx", "out", "cmbw", "x"), Wire("w2", "cy", "out", "cmbw", "y"))

    val res = CircuitSimulator.step(listOf(cX, cY, combWired, combFb), wires, 100L).associateBy { it.id }
    assertEquals(SignalValue.Vector2Val(4.25, -7.5), res["cmbw"]!!.runtime.outputs["out"])
    assertEquals(SignalValue.Vector2Val(-1.5, 9.125), res["cmbf"]!!.runtime.outputs["out"])
  }

  @Test
  fun `v1_9 vector2 distance computes two positions and migrates legacy in wire`() {
    val posA = CircuitComponent(id = "pa", type = ComponentType.CONSTANT, gridX = 0, gridY = 0, config = ComponentConfig(constantMode = ConstantMode.VECTOR2, constantVecX = 1.0, constantVecY = 2.0))
    val posB = CircuitComponent(id = "pb", type = ComponentType.CONSTANT, gridX = 0, gridY = 3, config = ComponentConfig(constantMode = ConstantMode.VECTOR2, constantVecX = 4.0, constantVecY = 6.0))
    val diag = CircuitComponent(id = "diag", type = ComponentType.VECTOR2_DIST_DIAGONAL, gridX = 3, gridY = 0)
    val str = CircuitComponent(id = "str", type = ComponentType.VECTOR2_DIST_STRAIGHT, gridX = 3, gridY = 3)
    val diagFb = CircuitComponent(
      id = "dfb",
      type = ComponentType.VECTOR2_DIST_DIAGONAL,
      gridX = 6,
      gridY = 0,
      config = ComponentConfig(constA = -1.0, constB = -1.0, constVecBX = 2.0, constVecBY = 3.0),
    )

    val wires = listOf(
      Wire("w1", "pa", "out", "diag", "a"),
      Wire("w2", "pb", "out", "diag", "b"),
      Wire("w3", "pa", "out", "str", "a"),
      Wire("w4", "pb", "out", "str", "b"),
    )

    val res = CircuitSimulator.step(listOf(posA, posB, diag, str, diagFb), wires, 100L).associateBy { it.id }
    // |4-1|=3, |6-2|=4 -> diagonal=5, straight=7
    assertEquals(5.0, (res["diag"]!!.runtime.outputs["out"] as SignalValue.NumberVal).value, 1e-6)
    assertEquals(7.0, (res["str"]!!.runtime.outputs["out"] as SignalValue.NumberVal).value, 1e-6)
    assertEquals(5.0, (res["dfb"]!!.runtime.outputs["out"] as SignalValue.NumberVal).value, 1e-6)

    // Verify legacy save wire pointing to "in" migrates cleanly to "a"
    val legacyJson =
      CircuitSaveCodec.encode(
        SavedCircuitSnapshot(
          appVersion = "1.8",
          components = listOf(posA, diag),
          wires = listOf(Wire("wl", "pa", "out", "diag", "in")),
        ),
        "Legacy Distance",
      )
    val migrated = CircuitSaveCodec.decode(legacyJson).getOrThrow()
    assertEquals("a", migrated.wires.first().toPortId)
  }

  @Test
  fun `v1_9 constant rgb mode outputs RgbVal and round-trips through save codec`() {
    val cRgb = CircuitComponent(
      id = "crgb",
      type = ComponentType.CONSTANT,
      gridX = 0,
      gridY = 0,
      config = ComponentConfig(constantMode = ConstantMode.RGB, constantRgbR = 12, constantRgbG = 199, constantRgbB = 245),
    )
    val stepped = CircuitSimulator.step(listOf(cRgb), emptyList(), 100L).first()
    assertEquals(SignalValue.RgbVal(12, 199, 245), stepped.runtime.outputs["out"])

    val json = CircuitSaveCodec.encode(
      SavedCircuitSnapshot(appVersion = CircuitSaveCodec.CURRENT_APP_VERSION, components = listOf(stepped), wires = emptyList()),
      "RGB Const",
    )
    val decoded = CircuitSaveCodec.decode(json).getOrThrow()
    val decConst = decoded.components.first()
    assertEquals(ConstantMode.RGB, decConst.config.constantMode)
    assertEquals(12, decConst.config.constantRgbR)
    assertEquals(199, decConst.config.constantRgbG)
    assertEquals(245, decConst.config.constantRgbB)
  }

  @Test
  fun `v1_9 display screen 8x8 and lamp accept both RGB and HEX_COLOR`() {
    val rgbSrc = CircuitComponent(id = "rgb", type = ComponentType.RGB_SOURCE, gridX = 0, gridY = 0, config = ComponentConfig(rgbSourceHex = "#10B981"))
    val btn = CircuitComponent(id = "btn", type = ComponentType.BUTTON, gridX = 0, gridY = 3, config = ComponentConfig(buttonToggleable = true), runtime = ComponentRuntime(buttonActive = true))
    val scr = CircuitComponent(id = "scr", type = ComponentType.SCREEN, gridX = 3, gridY = 0, config = ComponentConfig(customDisplayText = "RGB_OK"))
    val px = CircuitComponent(id = "px", type = ComponentType.SCREEN_8X8, gridX = 3, gridY = 3)
    val lamp = CircuitComponent(id = "lamp", type = ComponentType.LAMP, gridX = 3, gridY = 6)

    val wires = listOf(
      Wire("w1", "rgb", "out", "scr", "color"),
      Wire("w2", "rgb", "out", "px", "color"),
      Wire("w3", "btn", "out", "lamp", "in"),
      Wire("w4", "rgb", "out", "lamp", "color"),
    )

    val res = CircuitSimulator.step(listOf(rgbSrc, btn, scr, px, lamp), wires, 100L).associateBy { it.id }
    val expectedRgb = SignalValue.RgbVal(16, 185, 129)
    assertEquals(expectedRgb, res["scr"]!!.runtime.inputs["color"])
    assertEquals(expectedRgb, res["px"]!!.runtime.inputs["color"])
    assertEquals(expectedRgb, res["lamp"]!!.runtime.inputs["color"])
  }

  @Test
  fun `v1_9 8x8 screen vector2 input plots via vec port and prunes dangling wires`() {
    val vecConst = CircuitComponent(id = "vc", type = ComponentType.CONSTANT, gridX = 0, gridY = 0, config = ComponentConfig(constantMode = ConstantMode.VECTOR2, constantVecX = 4.0, constantVecY = 6.0))
    val pxVec = CircuitComponent(
      id = "pxv",
      type = ComponentType.SCREEN_8X8,
      gridX = 3,
      gridY = 0,
      config = ComponentConfig(screen8x8Resolution = 8, screen8x8UseVector2Input = true),
    )

    val effectiveIds = pxVec.effectivePorts().map { it.id }
    assertEquals(listOf("vec", "color"), effectiveIds)
    val vecPort = pxVec.effectivePorts().first { it.id == "vec" }
    assertTrue(CircuitSimulator.validateWire(vecConst, vecConst.type.ports.first(), pxVec, vecPort) is WireValidationResult.Valid)

    val res = CircuitSimulator.step(listOf(vecConst, pxVec), listOf(Wire("w1", "vc", "out", "pxv", "vec")), 100L).associateBy { it.id }
    assertTrue(res["pxv"]!!.runtime.litPixels.contains(4 to 6))

    // Save codec round-trip preserves screen8x8UseVector2Input
    val encoded = CircuitSaveCodec.encode(
      SavedCircuitSnapshot(appVersion = CircuitSaveCodec.CURRENT_APP_VERSION, components = listOf(pxVec), wires = emptyList()),
      "Vec8x8",
    )
    val decoded = CircuitSaveCodec.decode(encoded).getOrThrow()
    assertTrue(decoded.components.first().config.screen8x8UseVector2Input)
  }

  @Test
  fun `v1_9 plus val changer steps 10x up and down capped at 3 decimals`() {
    assertEquals(10.0, com.example.circuit.ui.stepValChangerUp(1.0), 1e-6)
    assertEquals(100.0, com.example.circuit.ui.stepValChangerUp(10.0), 1e-6)
    assertEquals(0.1, com.example.circuit.ui.stepValChangerDown(1.0), 1e-6)
    assertEquals(0.01, com.example.circuit.ui.stepValChangerDown(0.1), 1e-6)
    assertEquals(0.001, com.example.circuit.ui.stepValChangerDown(0.01), 1e-6)
    // Stays capped at 0.001 (3 decimals max)
    assertEquals(0.001, com.example.circuit.ui.stepValChangerDown(0.001), 1e-6)
    assertEquals(0.001, com.example.circuit.model.roundMax3Decimals(0.00149), 1e-6)
  }

  @Test
  fun `v1_9 plus overview singular input output stats display literal color and hex`() {
    val rgbSrc =
      CircuitComponent(
        id = "rgb1",
        type = ComponentType.RGB_SOURCE,
        gridX = 0,
        gridY = 0,
        config = ComponentConfig(rgbSourceHex = "#38BDF8"),
      )
    val hexEnc = CircuitComponent(id = "hex1", type = ComponentType.HEX_ENCODER, gridX = 3, gridY = 0)
    val wires = listOf(Wire("w1", "rgb1", "out", "hex1", "in"))
    val stepped = CircuitSimulator.step(listOf(rgbSrc, hexEnc), wires, 100L).associateBy { it.id }

    val hexInfo = com.example.circuit.ui.describeComponentBackend(stepped["hex1"]!!, wires)
    assertEquals(1, hexInfo.inputStats.size)
    assertNotNull(hexInfo.inputStats.first().literalColor)
    assertNull(hexInfo.inputStats.first().literalHex)
    assertEquals(1, hexInfo.outputStats.size)
    assertEquals("#38BDF8", hexInfo.outputStats.first().literalHex)
    assertNotNull(hexInfo.outputStats.first().literalColor)
  }

  @Test
  fun `v2_0 update logs expose present and historical versions and open on build mode`() {
    val versions = com.example.circuit.data.UpdateLogsRepository.versions
    assertTrue(versions.any { it.isPresent && it.version.contains("3.07") })
    assertTrue(versions.any { !it.isPresent && it.version == "2.95" && it.title == "Advertisement" })
    assertTrue(versions.any { !it.isPresent && it.version == "2.9" })
    assertTrue(versions.any { !it.isPresent && it.version == "2.85" })
    assertTrue(versions.any { !it.isPresent && it.version == "2.8" })
    assertTrue(versions.any { !it.isPresent && it.version.contains("2.1") })
    assertTrue(versions.count { !it.isPresent } >= 9)

    val initialState = com.example.circuit.viewmodel.CircuitUiState()
    assertEquals(com.example.circuit.model.AppMode.BUILD, initialState.appMode)
    assertTrue(initialState.isUpdateLogOpen)
    val dismissed = initialState.copy(isUpdateLogOpen = false)
    assertFalse(dismissed.isUpdateLogOpen)
    val reopened = dismissed.copy(isUpdateLogOpen = true)
    assertTrue(reopened.isUpdateLogOpen)
  }

  @Test
  fun `v2_0 ui placer outputs live bool and round-trips hud placement through save codec`() {
    val placerOff =
      CircuitComponent(
        id = "uip1",
        type = ComponentType.UI_PLACER,
        gridX = 0,
        gridY = 0,
        config =
          ComponentConfig(
            uiPlacerToggleable = true,
            uiPlacerX = 0.25f,
            uiPlacerY = 0.72f,
            uiPlacerWidthDp = 128f,
            uiPlacerHeightDp = 76f,
            uiPlacerSize = 102.0,
            uiPlacerLabel = "DRIVE",
          ),
        runtime = ComponentRuntime(uiButtonActive = false),
      )
    val steppedOff = CircuitSimulator.step(listOf(placerOff), emptyList(), 100L).first()
    assertEquals(SignalValue.BoolVal(false), steppedOff.runtime.outputs["out"])

    val steppedOn =
      CircuitSimulator.step(
        listOf(steppedOff.copy(runtime = steppedOff.runtime.copy(uiButtonActive = true))),
        emptyList(),
        200L,
      ).first()
    assertEquals(SignalValue.BoolVal(true), steppedOn.runtime.outputs["out"])

    val encoded =
      CircuitSaveCodec.encode(
        SavedCircuitSnapshot(
          appVersion = CircuitSaveCodec.CURRENT_APP_VERSION,
          components = listOf(steppedOn),
          wires = emptyList(),
        ),
        "UI Placer HUD",
      )
    val decoded = CircuitSaveCodec.decode(encoded).getOrThrow()
    val dec = decoded.components.first()
    assertEquals(ComponentType.UI_PLACER, dec.type)
    assertEquals(0.25f, dec.config.uiPlacerX, 1e-4f)
    assertEquals(0.72f, dec.config.uiPlacerY, 1e-4f)
    assertEquals(128f, dec.config.uiPlacerWidthDp, 1e-4f)
    assertEquals(76f, dec.config.uiPlacerHeightDp, 1e-4f)
    assertEquals("DRIVE", dec.config.uiPlacerLabel)
    assertTrue(dec.config.uiPlacerToggleable)
    assertTrue(dec.runtime.uiButtonActive)
  }

  @Test
  fun `v2_0 vehicle parts support uniform 1x1 to 5x5 wheel scaling and free block scaling`() {
    val wheel =
      com.example.circuit.model.VehiclePart(
        id = "w1",
        type = com.example.circuit.model.VehiclePartType.WHEEL_2X2,
        gridX = 0f,
        gridY = 0f,
      )
    val scaledUp = wheel.scaledHorizontally(4.6f, anchorRight = false)
    assertEquals(5f, scaledUp.width, 1e-6f)
    assertEquals(5f, scaledUp.height, 1e-6f)
    val scaledDown = wheel.scaledVertically(0.2f, anchorBottom = false)
    assertEquals(1f, scaledDown.width, 1e-6f)
    assertEquals(1f, scaledDown.height, 1e-6f)

    val block =
      com.example.circuit.model.VehiclePart(
        id = "b1",
        type = com.example.circuit.model.VehiclePartType.BLOCK_1X1,
        gridX = 0f,
        gridY = 0f,
      )
    val stretchedBlock = block.scaledHorizontally(3.5f, anchorRight = false)
    assertEquals(3.5f, stretchedBlock.width, 1e-6f)
    assertEquals(1f, stretchedBlock.height, 1e-6f)
  }

  @Test
  fun `v2_0 grounds baseplate terrain vehicle drive physics and save codec`() {
    // 50-width spawn baseplate spans [-25, +25] flat at y = 0
    assertTrue(com.example.circuit.engine.GroundsPhysicsEngine.isOnBaseplate(0f))
    assertTrue(com.example.circuit.engine.GroundsPhysicsEngine.isOnBaseplate(25f))
    assertFalse(com.example.circuit.engine.GroundsPhysicsEngine.isOnBaseplate(26f))
    assertEquals(0f, com.example.circuit.engine.GroundsPhysicsEngine.terrainHeightAt(-25f), 1e-6f)
    assertEquals(0f, com.example.circuit.engine.GroundsPhysicsEngine.terrainHeightAt(25f), 1e-6f)
    // Infinite volumetric terrain generates outside [-25, +25]
    val hFar = com.example.circuit.engine.GroundsPhysicsEngine.terrainHeightAt(65f)
    assertTrue(hFar.isFinite())

    val fwdConst =
      CircuitComponent(
        id = "spd",
        type = ComponentType.CONSTANT,
        gridX = 0,
        gridY = 0,
        config = ComponentConfig(constantMode = ConstantMode.NUMBER, constantNumber = 25.0),
      )
    val wheel =
      com.example.circuit.model.VehiclePart(
        id = "wh1",
        type = com.example.circuit.model.VehiclePartType.WHEEL_2X2,
        gridX = 0f,
        gridY = 0f,
        wheelSpeed = 30.0,
        wheelTorque = 40.0,
      )
    val block =
      com.example.circuit.model.VehiclePart(
        id = "bl1",
        type = com.example.circuit.model.VehiclePartType.BLOCK_1X1,
        gridX = 0f,
        gridY = -1f,
        width = 5f,
      )
    val wheelRear =
      wheel.copy(id = "wh2", gridX = 3f)
    val chassisParts = listOf(block, wheel, wheelRear)
    val conn = com.example.circuit.model.VehicleConnection(id = "vc1", fromComponentId = "spd", fromPortId = "out", toVehiclePartId = "wh1")

    var comps = CircuitSimulator.step(listOf(fwdConst), emptyList(), 100L)
    var phys = com.example.circuit.model.GroundsPhysicsState()
    repeat(10) {
      phys = com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(phys, chassisParts, listOf(conn), comps, 0.05f)
    }
    assertTrue("Expected positive forward velocity", phys.vx > 0f)
    assertTrue("Expected forward vehicleX displacement", phys.vehicleX > 0f)

    // Reverse negative speed drives backward
    comps =
      CircuitSimulator.step(
        listOf(fwdConst.copy(config = fwdConst.config.copy(constantNumber = -25.0))),
        emptyList(),
        200L,
      )
    var revPhys = com.example.circuit.model.GroundsPhysicsState()
    repeat(10) {
      revPhys = com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(revPhys, chassisParts, listOf(conn), comps, 0.05f)
    }
    assertTrue("Expected negative reverse velocity", revPhys.vx < 0f)
    assertTrue("Expected backward vehicleX displacement", revPhys.vehicleX < 0f)

    // Vehicle parts & connections round-trip cleanly in SaveCodec
    val encoded =
      CircuitSaveCodec.encode(
        SavedCircuitSnapshot(
          appVersion = CircuitSaveCodec.CURRENT_APP_VERSION,
          components = comps,
          wires = emptyList(),
          vehicleParts = chassisParts,
          vehicleConnections = listOf(conn),
        ),
        "Rover Build",
      )
    val decoded = CircuitSaveCodec.decode(encoded).getOrThrow()
    assertEquals(3, decoded.vehicleParts.size)
    assertEquals(1, decoded.vehicleConnections.size)
    assertEquals("wh1", decoded.vehicleConnections.first().toVehiclePartId)
  }

  @Test
  fun `v2_1 source input and source output enforce vehicle connection only nodes and propagate signals`() {
    val srcIn =
      CircuitComponent(
        id = "sin1",
        type = ComponentType.SOURCE_INPUT,
        gridX = 0,
        gridY = 0,
        runtime = ComponentRuntime(vehicleInputSignal = SignalValue.Vector2Val(12.5, 3.25)),
      )
    val srcOut =
      CircuitComponent(
        id = "sout1",
        type = ComponentType.SOURCE_OUTPUT,
        gridX = 3,
        gridY = 0,
      )
    val cnst =
      CircuitComponent(
        id = "c1",
        type = ComponentType.CONSTANT,
        gridX = -3,
        gridY = 0,
        config = ComponentConfig(constantMode = ConstantMode.NUMBER, constantNumber = 42.0),
      )
    val scr = CircuitComponent(id = "scr1", type = ComponentType.SCREEN, gridX = 6, gridY = 0)

    val sinInPort = srcIn.type.ports.first { it.id == "in" }
    val sinOutPort = srcIn.type.ports.first { it.id == "out" }
    val soutInPort = srcOut.type.ports.first { it.id == "in" }
    val soutOutPort = srcOut.type.ports.first { it.id == "out" }
    val cnstOut = cnst.type.ports.first { it.id == "out" }
    val scrIn = scr.type.ports.first { it.id == "in" }

    // vehicleConnectionOnly flags are set strictly on SOURCE_INPUT.in and SOURCE_OUTPUT.out
    assertTrue(sinInPort.vehicleConnectionOnly)
    assertFalse(sinOutPort.vehicleConnectionOnly)
    assertFalse(soutInPort.vehicleConnectionOnly)
    assertTrue(soutOutPort.vehicleConnectionOnly)

    // Regular canvas wires CANNOT connect to vehicleConnectionOnly nodes
    assertTrue(CircuitSimulator.validateWire(cnst, cnstOut, srcIn, sinInPort) is WireValidationResult.Invalid)
    assertTrue(CircuitSimulator.validateWire(srcOut, soutOutPort, scr, scrIn) is WireValidationResult.Invalid)

    // Standard Circuitry ports on SOURCE_INPUT.out and SOURCE_OUTPUT.in wire normally
    assertTrue(CircuitSimulator.validateWire(srcIn, sinOutPort, scr, scrIn) is WireValidationResult.Valid)
    assertTrue(CircuitSimulator.validateWire(cnst, cnstOut, srcOut, soutInPort) is WireValidationResult.Valid)

    val res =
      CircuitSimulator.step(
        listOf(cnst, srcIn, srcOut, scr),
        listOf(
          Wire("w1", "sin1", "out", "scr1", "in"),
          Wire("w2", "c1", "out", "sout1", "in"),
        ),
        100L,
      ).associateBy { it.id }

    assertEquals(SignalValue.Vector2Val(12.5, 3.25), res["sin1"]!!.runtime.outputs["out"])
    assertEquals(SignalValue.Vector2Val(12.5, 3.25), res["scr1"]!!.runtime.inputs["in"])
    assertEquals(SignalValue.NumberVal(42.0), res["sout1"]!!.runtime.outputs["out"])
  }

  @Test
  fun `v2_1 bidirectional vehicle connections resolve telemetry and round-trip through save codec`() {
    val speedConst =
      CircuitComponent(
        id = "c_spd",
        type = ComponentType.CONSTANT,
        gridX = 0,
        gridY = 0,
        config = ComponentConfig(constantMode = ConstantMode.NUMBER, constantNumber = 18.0),
      )
    val srcOut = CircuitComponent(id = "sout", type = ComponentType.SOURCE_OUTPUT, gridX = 3, gridY = 0)
    val srcIn = CircuitComponent(id = "sin", type = ComponentType.SOURCE_INPUT, gridX = 3, gridY = 3)
    val wheel =
      com.example.circuit.model.VehiclePart(
        id = "wh1",
        type = com.example.circuit.model.VehiclePartType.WHEEL_2X2,
        gridX = 0f,
        gridY = 0f,
      )

    val connDrive =
      com.example.circuit.model.VehicleConnection(
        id = "vc_drive",
        fromComponentId = "sout",
        fromPortId = "out",
        toVehiclePartId = "wh1",
        direction = com.example.circuit.model.VehicleConnectionDirection.LOGICS_TO_VEHICLE,
      )
    val connTelemetryVx =
      com.example.circuit.model.VehicleConnection(
        id = "vc_tel_vx",
        direction = com.example.circuit.model.VehicleConnectionDirection.VEHICLE_TO_LOGICS,
        fromTelemetryId = com.example.circuit.model.VehicleTelemetrySource.VEHICLE_VX.id,
        toComponentId = "sin",
        toPortId = "in",
      )
    val connTelemetryWhl =
      com.example.circuit.model.VehicleConnection(
        id = "vc_tel_whl",
        direction = com.example.circuit.model.VehicleConnectionDirection.VEHICLE_TO_LOGICS,
        fromVehiclePartId = "wh1",
        fromTelemetryId = com.example.circuit.model.VehicleTelemetrySource.WHEEL_SPEED.id,
        toComponentId = "sin",
        toPortId = "in",
      )

    val steppedComps =
      CircuitSimulator.step(
        listOf(speedConst, srcOut, srcIn),
        listOf(Wire("w1", "c_spd", "out", "sout", "in")),
        100L,
      )
    val compsById = steppedComps.associateBy { it.id }

    // LOGICS_TO_VEHICLE resolves speed signal cleanly from SOURCE_OUTPUT
    val resolvedWheelCmd =
      com.example.circuit.engine.GroundsPhysicsEngine.resolveWheelSpeedSignal(
        wheel = wheel,
        connections = listOf(connDrive, connTelemetryVx),
        componentsById = compsById,
      )
    assertNotNull(resolvedWheelCmd)
    assertEquals(18.0, resolvedWheelCmd!!, 1e-6)

    // VEHICLE_TO_LOGICS resolves live VX and wheel speed signals cleanly for SOURCE_INPUT
    val phys = com.example.circuit.model.GroundsPhysicsState(vehicleX = 14.5f, vehicleY = 1.25f, vx = 9.75f)
    val vxSig =
      com.example.circuit.engine.GroundsPhysicsEngine.resolveVehicleTelemetrySignal(
        conn = connTelemetryVx,
        state = phys,
        parts = listOf(wheel),
        connections = listOf(connDrive, connTelemetryVx),
        componentsById = compsById,
      )
    assertEquals(SignalValue.NumberVal(9.75), vxSig)

    val whlSig =
      com.example.circuit.engine.GroundsPhysicsEngine.resolveVehicleTelemetrySignal(
        conn = connTelemetryWhl,
        state = phys,
        parts = listOf(wheel),
        connections = listOf(connDrive, connTelemetryWhl),
        componentsById = compsById,
      )
    assertEquals(SignalValue.NumberVal(18.0), whlSig)

    // Bidirectional connections round-trip through SaveCodec
    val encoded =
      CircuitSaveCodec.encode(
        SavedCircuitSnapshot(
          appVersion = CircuitSaveCodec.CURRENT_APP_VERSION,
          components = steppedComps,
          wires = emptyList(),
          vehicleParts = listOf(wheel),
          vehicleConnections = listOf(connDrive, connTelemetryVx),
        ),
        "V2.1 Bidirectional",
      )
    val decoded = CircuitSaveCodec.decode(encoded).getOrThrow()
    assertEquals(2, decoded.vehicleConnections.size)
    assertEquals(
      com.example.circuit.model.VehicleConnectionDirection.VEHICLE_TO_LOGICS,
      decoded.vehicleConnections[1].direction,
    )
    assertEquals(
      com.example.circuit.model.VehicleTelemetrySource.VEHICLE_VX.id,
      decoded.vehicleConnections[1].fromTelemetryId,
    )
    assertEquals("sin", decoded.vehicleConnections[1].toComponentId)
  }

  @Test
  fun `v2_1 hud ui placer single-edge resize moves only dragged edge and preserves opposite edge`() {
    val density = 2f
    val screenW = 1000f
    val screenH = 500f
    val startX = 0.5f
    val startY = 0.5f
    val startW = 120f
    val startH = 60f

    // Dragging RIGHT handle rightward grows width +20dp and shifts center +10dp right -> left edge stays fixed
    val rightRes =
      com.example.circuit.ui.computeSingleEdgeUiResize(
        edge = com.example.circuit.ui.UiResizeEdge.RIGHT,
        currentNormX = startX,
        currentNormY = startY,
        currentWidthDp = startW,
        currentHeightDp = startH,
        deltaPx = 20f * density,
        density = density,
        screenWidthPx = screenW,
        screenHeightPx = screenH,
      )
    assertEquals(140f, rightRes.nextWidthDp, 1e-4f)
    assertEquals(startH, rightRes.nextHeightDp, 1e-4f)
    assertEquals(startY, rightRes.nextNormY, 1e-6f)
    val origLeftPx = startX * screenW - (startW * density) * 0.5f
    val newLeftPxAfterRightDrag = rightRes.nextNormX * screenW - (rightRes.nextWidthDp * density) * 0.5f
    assertEquals(origLeftPx, newLeftPxAfterRightDrag, 1e-2f)

    // Dragging LEFT handle leftward grows width +20dp and shifts center -10dp left -> right edge stays fixed
    val leftRes =
      com.example.circuit.ui.computeSingleEdgeUiResize(
        edge = com.example.circuit.ui.UiResizeEdge.LEFT,
        currentNormX = startX,
        currentNormY = startY,
        currentWidthDp = startW,
        currentHeightDp = startH,
        deltaPx = -20f * density,
        density = density,
        screenWidthPx = screenW,
        screenHeightPx = screenH,
      )
    assertEquals(140f, leftRes.nextWidthDp, 1e-4f)
    val origRightPx = startX * screenW + (startW * density) * 0.5f
    val newRightPxAfterLeftDrag = leftRes.nextNormX * screenW + (leftRes.nextWidthDp * density) * 0.5f
    assertEquals(origRightPx, newRightPxAfterLeftDrag, 1e-2f)

    // Dragging BOTTOM handle downward grows height +20dp -> top edge stays fixed
    val bottomRes =
      com.example.circuit.ui.computeSingleEdgeUiResize(
        edge = com.example.circuit.ui.UiResizeEdge.BOTTOM,
        currentNormX = startX,
        currentNormY = startY,
        currentWidthDp = startW,
        currentHeightDp = startH,
        deltaPx = 20f * density,
        density = density,
        screenWidthPx = screenW,
        screenHeightPx = screenH,
      )
    assertEquals(80f, bottomRes.nextHeightDp, 1e-4f)
    assertEquals(startX, bottomRes.nextNormX, 1e-6f)
    val origTopPx = startY * screenH - (startH * density) * 0.5f
    val newTopPxAfterBottomDrag = bottomRes.nextNormY * screenH - (bottomRes.nextHeightDp * density) * 0.5f
    assertEquals(origTopPx, newTopPxAfterBottomDrag, 1e-2f)

    // Dragging TOP handle upward grows height +20dp -> bottom edge stays fixed
    val topRes =
      com.example.circuit.ui.computeSingleEdgeUiResize(
        edge = com.example.circuit.ui.UiResizeEdge.TOP,
        currentNormX = startX,
        currentNormY = startY,
        currentWidthDp = startW,
        currentHeightDp = startH,
        deltaPx = -20f * density,
        density = density,
        screenWidthPx = screenW,
        screenHeightPx = screenH,
      )
    assertEquals(80f, topRes.nextHeightDp, 1e-4f)
    val origBottomPx = startY * screenH + (startH * density) * 0.5f
    val newBottomPxAfterTopDrag = topRes.nextNormY * screenH + (topRes.nextHeightDp * density) * 0.5f
    assertEquals(origBottomPx, newBottomPxAfterTopDrag, 1e-2f)
  }

  @Test
  fun `v2_1 vehicle part move and anchored edge scaling plus settings category ui default`() {
    val block =
      com.example.circuit.model.VehiclePart(
        id = "b_anchor",
        type = com.example.circuit.model.VehiclePartType.BLOCK_1X1,
        gridX = 2f,
        gridY = 3f,
        width = 2f,
        height = 2f,
      )
    val scaledLeft = block.scaledHorizontally(newWidth = 3.5f, anchorRight = true)
    assertEquals(3.5f, scaledLeft.width, 1e-6f)
    assertEquals(4f, scaledLeft.gridX + scaledLeft.width, 1e-6f) // Right edge stays anchored at 2 + 2 = 4

    val scaledTop = block.scaledVertically(newHeight = 4f, anchorBottom = true)
    assertEquals(4f, scaledTop.height, 1e-6f)
    assertEquals(5f, scaledTop.gridY + scaledTop.height, 1e-6f) // Bottom edge stays anchored at 3 + 2 = 5

    val defaultState = com.example.circuit.viewmodel.CircuitUiState()
    assertEquals(com.example.circuit.model.CategoryUiStyle.VERTICAL_BAR, defaultState.categoryUiStyle)
    assertFalse(defaultState.isSettingsOpen)
  }

  @Test
  fun `v2_2 clamp gate restricts values and handles swapped bounds`() {
    val cVal = CircuitComponent(id = "val", type = ComponentType.CONSTANT, gridX = 0, gridY = 0, config = ComponentConfig(constantMode = ConstantMode.NUMBER, constantNumber = 120.0))
    val cMin = CircuitComponent(id = "min", type = ComponentType.CONSTANT, gridX = 0, gridY = 1, config = ComponentConfig(constantMode = ConstantMode.NUMBER, constantNumber = -50.0))
    val cMax = CircuitComponent(id = "max", type = ComponentType.CONSTANT, gridX = 0, gridY = 2, config = ComponentConfig(constantMode = ConstantMode.NUMBER, constantNumber = 50.0))
    val clamp = CircuitComponent(id = "cl", type = ComponentType.CLAMP, gridX = 3, gridY = 1)
    val wires =
      listOf(
        Wire("w1", "val", "out", "cl", "val"),
        Wire("w2", "min", "out", "cl", "min"),
        Wire("w3", "max", "out", "cl", "max"),
      )
    val high = CircuitSimulator.step(listOf(cVal, cMin, cMax, clamp), wires, 100L).first { it.id == "cl" }
    assertEquals(SignalValue.NumberVal(50.0), high.runtime.outputs["out"])

    val low = CircuitSimulator.step(listOf(cVal.copy(config = cVal.config.copy(constantNumber = -99.5)), cMin, cMax, clamp), wires, 200L).first { it.id == "cl" }
    assertEquals(SignalValue.NumberVal(-50.0), low.runtime.outputs["out"])

    val mid = CircuitSimulator.step(listOf(cVal.copy(config = cVal.config.copy(constantNumber = 12.3456)), cMin, cMax, clamp), wires, 300L).first { it.id == "cl" }
    assertEquals(SignalValue.NumberVal(12.346), mid.runtime.outputs["out"])

    val swapped = CircuitSimulator.step(listOf(clamp.copy(config = ComponentConfig(constIn = 5.0, constA = 20.0, constB = 10.0))), emptyList(), 400L).first()
    assertEquals(SignalValue.NumberVal(10.0), swapped.runtime.outputs["out"])
  }

  @Test
  fun `v2_2 tags dynamic node retyping wedged autosave round-trip and physics overhaul`() {
    val used = mutableSetOf<String>()
    repeat(30) {
      val tag = com.example.circuit.model.generateUniqueConnectionTag(used)
      assertEquals(3, tag.length)
      val num = tag.toInt()
      assertTrue(num in 1..999)
      assertTrue(used.add(tag))
    }

    // Dynamic typing: SOURCE_OUTPUT switches from UNIVERSAL to NUMBER when bound
    val srcOutUnbound = CircuitComponent(id = "so", type = ComponentType.SOURCE_OUTPUT, gridX = 2, gridY = 2, connectionTag = "123")
    assertEquals(com.example.circuit.model.SignalType.UNIVERSAL, srcOutUnbound.effectivePorts().first { it.id == "in" }.signalType)
    val srcOutBound = srcOutUnbound.copy(runtime = srcOutUnbound.runtime.copy(vehicleBoundSignalType = com.example.circuit.model.SignalType.NUMBER))
    assertEquals(com.example.circuit.model.SignalType.NUMBER, srcOutBound.effectivePorts().first { it.id == "in" }.signalType)

    // Wheel wedged + tag + camera + connectionTag autosave round-trip
    val tempDir = java.io.File.createTempFile("circuit_v22_autosave_", "").apply { delete(); mkdirs() }
    try {
      val storage = com.example.circuit.data.CircuitSaveStorage(tempDir)
      val wheel =
        com.example.circuit.model.VehiclePart(
          id = "w1",
          type = com.example.circuit.model.VehiclePartType.WHEEL_2X2,
          gridX = 0f,
          gridY = 0f,
          wedged = true,
          tag = "456",
        )
      val snap =
        SavedCircuitSnapshot(
          appVersion = CircuitSaveCodec.CURRENT_APP_VERSION,
          components = listOf(srcOutBound),
          wires = emptyList(),
          vehicleParts = listOf(wheel),
          vehicleConnections = emptyList(),
          vehicleCameraOffsetX = 12.5f,
          vehicleCameraOffsetY = -8.25f,
          vehicleZoom = 1.4f,
        )
      assertTrue(storage.saveAutoSave(snap).isSuccess)
      val loaded = storage.loadAutoSave()?.getOrThrow()
      assertNotNull(loaded)
      assertEquals("123", loaded!!.components.first().connectionTag)
      assertTrue(loaded.vehicleParts.first().wedged)
      assertEquals("456", loaded.vehicleParts.first().tag)
      assertEquals(12.5f, loaded.vehicleCameraOffsetX, 1e-4f)
      assertEquals(-8.25f, loaded.vehicleCameraOffsetY, 1e-4f)
      assertEquals(1.4f, loaded.vehicleZoom, 1e-4f)
    } finally {
      tempDir.deleteRecursively()
    }

    // Physics overhaul: connected unbalanced heavy overhang on one wheel tips over naturally!
    val baseWheel = com.example.circuit.model.VehiclePart(id = "wl", type = com.example.circuit.model.VehiclePartType.WHEEL_2X2, gridX = 0f, gridY = 0f, tag = "001")
    val overhang = listOf(
      baseWheel,
      com.example.circuit.model.VehiclePart(id = "b1", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 1.8f, gridY = 0f, width = 3f, height = 1.5f),
      com.example.circuit.model.VehiclePart(id = "b2", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 4.5f, gridY = -1f, width = 3f, height = 2f),
    )
    var tipState = com.example.circuit.model.GroundsPhysicsState(vehicleX = 0f, vehicleY = 0f)
    repeat(20) {
      tipState =
        com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(
          state = tipState,
          parts = overhang,
          connections = emptyList(),
          components = emptyList(),
          dtSec = 0.05f,
        )
    }
    assertTrue("Expected positive mass, weight & inertia", tipState.totalMass > 14f && tipState.totalWeight > 300f && tipState.inertia > 0f)
    assertTrue("Expected unbalanced vehicle to tip or rotate", tipState.isTipping || kotlin.math.abs(tipState.angleRad) > 0.01f)

    // Powered wheel with both Speed & Torque connections moves forward
    val cSpd = CircuitComponent(id = "cSpd", type = ComponentType.CONSTANT, gridX = 0, gridY = 0, config = ComponentConfig(constantMode = ConstantMode.NUMBER, constantNumber = 25.0))
    val soSpd = CircuitComponent(id = "soSpd", type = ComponentType.SOURCE_OUTPUT, gridX = 2, gridY = 0, connectionTag = "101")
    val cTrq = CircuitComponent(id = "cTrq", type = ComponentType.CONSTANT, gridX = 0, gridY = 2, config = ComponentConfig(constantMode = ConstantMode.NUMBER, constantNumber = 80.0))
    val soTrq = CircuitComponent(id = "soTrq", type = ComponentType.SOURCE_OUTPUT, gridX = 2, gridY = 2, connectionTag = "102")
    val driveWires = listOf(Wire("ws", "cSpd", "out", "soSpd", "in"), Wire("wt", "cTrq", "out", "soTrq", "in"))
    val stepped = CircuitSimulator.step(listOf(cSpd, soSpd, cTrq, soTrq), driveWires, 100L)
    val conns =
      listOf(
        com.example.circuit.model.VehicleConnection(id = "vc1", fromComponentId = "soSpd", fromPortId = "out", toVehiclePartId = "wl", toInputId = "speed"),
        com.example.circuit.model.VehicleConnection(id = "vc2", fromComponentId = "soTrq", fromPortId = "out", toVehiclePartId = "wl", toInputId = "torque"),
      )
    val wheelRight = baseWheel.copy(id = "wr", gridX = 3f, tag = "002")
    var driveState = com.example.circuit.model.GroundsPhysicsState(vehicleX = 0f, vehicleY = 0f)
    repeat(15) {
      driveState =
        com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(
          state = driveState,
          parts = listOf(baseWheel, wheelRight),
          connections = conns,
          components = stepped,
          dtSec = 0.05f,
        )
    }
    assertTrue("Expected vehicle to accelerate forward with Torque + Speed", driveState.vehicleX > 0.5f && driveState.vx > 0f)
    assertTrue("Expected non-zero wheel torque readout", driveState.activeTorqueCmd > 0f)
  }

  @Test
  fun `v2_3 upside down wedged wheel flipWedge welds persistence multi body and free 360 physics`() {
    // 1. Remodeled upside-down wedge cap: flat top edge (both vertices share min Y), 3rd vertex below it
    val unflipped =
      com.example.circuit.model.VehiclePart(
        id = "wu",
        type = com.example.circuit.model.VehiclePartType.WHEEL_2X2,
        gridX = 0f,
        gridY = 0f,
        wedged = true,
        flipWedge = false,
        rotationSteps = 0,
      )
    val flipped = unflipped.copy(id = "wf", flipWedge = true)
    val polyU = com.example.circuit.engine.physics.VehicleHitboxes.wheelCapGridPolygon(unflipped)
    val polyF = com.example.circuit.engine.physics.VehicleHitboxes.wheelCapGridPolygon(flipped)
    assertEquals(3, polyU.size)
    assertEquals(3, polyF.size)
    // Both have flat top edge at y == 0f and 3rd vertex deeper (y > 0.8f)
    assertEquals(2, polyU.count { kotlin.math.abs(it.y - 0f) < 1e-4f })
    assertEquals(2, polyF.count { kotlin.math.abs(it.y - 0f) < 1e-4f })
    assertTrue("Unflipped deep corner on left", polyU.maxBy { it.y }.x < 0.1f)
    assertTrue("Flipped deep corner on right", polyF.maxBy { it.y }.x > 1.9f)

    // 2. 4-way rotation changes wedge vertices cleanly
    val wRot0 = com.example.circuit.model.VehiclePart(id = "wdg", type = com.example.circuit.model.VehiclePartType.WEDGE_1X1, gridX = 0f, gridY = 0f, rotationSteps = 0)
    val wRot2 = wRot0.copy(rotationSteps = 2)
    val p0 = com.example.circuit.engine.physics.VehicleHitboxes.partGridPolygon(wRot0)
    val p2 = com.example.circuit.engine.physics.VehicleHitboxes.partGridPolygon(wRot2)
    assertTrue(p0 != p2)

    // 3. Save/load round-trip preserves flipWedge & vehicleWelds (standalone, not connected to physics yet)
    val bA = com.example.circuit.model.VehiclePart(id = "ba", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 0f, gridY = 0f)
    val bB = com.example.circuit.model.VehiclePart(id = "bb", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 6f, gridY = -4f)
    val weld = com.example.circuit.model.VehicleWeld(id = "wld1", partAId = "ba", partBId = "bb")
    val encoded =
      CircuitSaveCodec.encode(
        SavedCircuitSnapshot(
          appVersion = CircuitSaveCodec.CURRENT_APP_VERSION,
          components = emptyList(),
          wires = emptyList(),
          vehicleParts = listOf(flipped, bA, bB),
          vehicleWelds = listOf(weld),
        ),
      )
    val decoded = CircuitSaveCodec.decode(encoded).getOrThrow()
    assertTrue(decoded.vehicleParts.first { it.id == "wf" }.flipWedge)
    assertEquals(1, decoded.vehicleWelds.size)
    assertTrue(decoded.vehicleWelds.first().connects("ba", "bb"))

    // 4. Multi-body clustering: detached floating block drops as its own independent rigid body
    val clusters = com.example.circuit.engine.GroundsPhysicsEngine.clusterParts(listOf(bA, bB))
    assertEquals(2, clusters.size)
    var mbState = com.example.circuit.model.GroundsPhysicsState()
    mbState = com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(mbState, listOf(bA, bB), emptyList(), emptyList(), 0.05f, clusters)
    assertEquals(2, mbState.bodies.size)
    val startHighY = mbState.bodies.maxOf { it.comY }
    repeat(12) {
      mbState = com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(mbState, listOf(bA, bB), emptyList(), emptyList(), 0.05f, clusters)
    }
    val endHighY = mbState.bodies.maxOf { it.comY }
    assertTrue("Detached elevated block should fall under gravity", endHighY < startHighY - 0.5f)

    // 5. Free-will 360° tumbling: strong angular velocity surpasses old scripted 1.92f clamp
    val blockClusters = com.example.circuit.engine.GroundsPhysicsEngine.clusterParts(listOf(bA))
    var spinState =
      com.example.circuit.model.GroundsPhysicsState(
        bodies =
          listOf(
            com.example.circuit.model.RigidBodyState(
              bodyId = blockClusters.first().bodyId,
              partIds = listOf("ba"),
              comX = 0f,
              comY = 20f,
              vy = 5f,
              angleRad = 1.8f,
              angularVelocity = 12f,
              comGridX = bA.centerX,
              comGridY = bA.centerY,
            ),
          ),
      )
    spinState = com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(spinState, listOf(bA), emptyList(), emptyList(), 0.05f, blockClusters)
    assertTrue("Angle must not be clamped to 1.92f during free airborne rotation", spinState.angleRad > 2.0f)
  }

  @Test
  fun `v2_4 sequential tags sensors servo two type welding physics telemetry and screen ui`() {
    // 1. Sequential tags 001..999 (lowest unused slot)
    val used = mutableSetOf<String>()
    val t1 = com.example.circuit.model.generateUniqueConnectionTag(used)
    used.add(t1)
    val t2 = com.example.circuit.model.generateUniqueConnectionTag(used)
    used.add(t2)
    val t3 = com.example.circuit.model.generateUniqueConnectionTag(used)
    assertEquals("001", t1)
    assertEquals("002", t2)
    assertEquals("003", t3)
    used.remove("002")
    assertEquals("002", com.example.circuit.model.generateUniqueConnectionTag(used))

    // 2. Two-Type Welding: Type 1 auto-weld ignores Type 2 weld-tool group
    val auto1 = com.example.circuit.model.VehiclePart(id = "a1", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 0f, gridY = 0f)
    val auto2 = com.example.circuit.model.VehiclePart(id = "a2", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 1f, gridY = 0f)
    val wt1 = com.example.circuit.model.VehiclePart(id = "w1", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 0f, gridY = 1f)
    val wt2 = com.example.circuit.model.VehiclePart(id = "w2", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 1f, gridY = 1f)
    val welds = listOf(com.example.circuit.model.VehicleWeld(id = "wl1", partAId = "w1", partBId = "w2"))
    val twoTypeClusters = com.example.circuit.engine.GroundsPhysicsEngine.clusterParts(listOf(auto1, auto2, wt1, wt2), welds)
    assertEquals("Type 1 and Type 2 touching groups must stay separate", 2, twoTypeClusters.size)

    // 3. Servo valid on-top weld rule (rot=0 -> up = -Y) + transitive child group
    val chassis = com.example.circuit.model.VehiclePart(id = "ch", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 0f, gridY = 2f)
    val servo = com.example.circuit.model.VehiclePart(id = "srv", type = com.example.circuit.model.VehiclePartType.SERVO, gridX = 0f, gridY = 1f, rotationSteps = 0)
    val arm = com.example.circuit.model.VehiclePart(id = "arm", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 0f, gridY = 0f)
    val tip = com.example.circuit.model.VehiclePart(id = "tip", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 1f, gridY = 0f)
    val validWelds =
      listOf(
        com.example.circuit.model.VehicleWeld(partAId = "ch", partBId = "srv"),
        com.example.circuit.model.VehicleWeld(partAId = "srv", partBId = "arm"),
        com.example.circuit.model.VehicleWeld(partAId = "arm", partBId = "tip"),
      )
    val servoClusters = com.example.circuit.engine.GroundsPhysicsEngine.clusterParts(listOf(chassis, servo, arm, tip), validWelds)
    assertEquals(1, servoClusters.size)
    val sMeta = servoClusters.first().servoGroups.first()
    assertTrue("arm must be controlled", "arm" in sMeta.controlledPartIds)
    assertTrue("tip must be transitively controlled", "tip" in sMeta.controlledPartIds)
    assertTrue("chassis must NOT be controlled", "ch" !in sMeta.controlledPartIds)

    // 4. V2.5 Servo rule: parts welded on sides and bottom are taken as solidly Welded to main vehicle body
    val sideBridge = com.example.circuit.model.VehiclePart(id = "sb", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 1f, gridY = 1f)
    val badWelds =
      validWelds +
        listOf(
          com.example.circuit.model.VehicleWeld(partAId = "srv", partBId = "sb"),
          com.example.circuit.model.VehicleWeld(partAId = "sb", partBId = "ch"),
          com.example.circuit.model.VehicleWeld(partAId = "sb", partBId = "tip"),
        )
    val sideWeldedClusters = com.example.circuit.engine.GroundsPhysicsEngine.clusterParts(listOf(chassis, servo, arm, tip, sideBridge), badWelds)
    assertEquals("V2.5: Servo sides & bottom stay welded to the main body", 1, sideWeldedClusters.size)
    val sideMeta = sideWeldedClusters.first().servoGroups.first()
    assertTrue("Side-welded part must stay welded (not rotated by Servo)", "sb" !in sideMeta.controlledPartIds)
    assertTrue("Bottom-welded chassis must stay welded (not rotated by Servo)", "ch" !in sideMeta.controlledPartIds)

    // 5. Servo target angle stepping + Momentum / Speed / Force / Trajectory telemetry
    val cAng = CircuitComponent(id = "cAng", type = ComponentType.CONSTANT, gridX = 0, gridY = 0, config = ComponentConfig(constantMode = ConstantMode.NUMBER, constantNumber = 45.0))
    val soAng = CircuitComponent(id = "soAng", type = ComponentType.SOURCE_OUTPUT, gridX = 2, gridY = 0, connectionTag = "001")
    val stepped = CircuitSimulator.step(listOf(cAng, soAng), listOf(Wire(fromComponentId = "cAng", fromPortId = "out", toComponentId = "soAng", toPortId = "in")), 100L)
    val srvConn = listOf(com.example.circuit.model.VehicleConnection(id = "sc1", fromComponentId = "soAng", fromPortId = "out", toVehiclePartId = "srv", toInputId = "angle"))
    var phys =
      com.example.circuit.model.GroundsPhysicsState(
        bodies =
          listOf(
            com.example.circuit.model.RigidBodyState(
              bodyId = servoClusters.first().bodyId,
              partIds = servoClusters.first().parts.map { it.id },
              comX = 0f,
              comY = 10f,
              vx = 6f,
              vy = 4f,
              comGridX = servoClusters.first().massProps.comGridX,
              comGridY = servoClusters.first().massProps.comGridY,
            ),
          ),
      )
    repeat(8) {
      phys = com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(phys, listOf(chassis, servo, arm, tip), srvConn, stepped, 0.05f, servoClusters, validWelds)
    }
    assertTrue("Servo angle should rotate toward +45°", (phys.servoAnglesRad["srv"] ?: 0f) > 0.2f)
    assertTrue("Speed must be positive when moving", phys.speed > 0.5f)
    assertTrue("Momentum magnitude must be positive", phys.momentumMag > 0.5f)
    assertTrue("Trajectory arc points must be generated", phys.trajectoryPoints.isNotEmpty())
    assertTrue("Net vertical force must be non-zero", kotlin.math.abs(phys.netForceY) > 0.1f)

    // 6. Angle Sensor & Weight Sensor telemetry resolution
    val angSensor = com.example.circuit.model.VehiclePart(id = "as1", type = com.example.circuit.model.VehiclePartType.ANGLE_SENSOR, gridX = 0f, gridY = 0f, rotationSteps = 1)
    val wgtSensor = com.example.circuit.model.VehiclePart(id = "ws1", type = com.example.circuit.model.VehiclePartType.WEIGHT_SENSOR, gridX = 0f, gridY = 0f)
    val angConn = com.example.circuit.model.VehicleConnection(id = "ac1", direction = com.example.circuit.model.VehicleConnectionDirection.VEHICLE_TO_LOGICS, fromVehiclePartId = "as1", fromTelemetryId = "block_angle", toComponentId = "si1")
    val wgtConn = com.example.circuit.model.VehicleConnection(id = "wc1", direction = com.example.circuit.model.VehicleConnectionDirection.VEHICLE_TO_LOGICS, fromVehiclePartId = "ws1", fromTelemetryId = "weight", toComponentId = "si2")
    val angSig = com.example.circuit.engine.GroundsPhysicsEngine.resolveVehicleTelemetrySignal(angConn, phys, listOf(angSensor, wgtSensor), emptyList(), emptyMap())
    val wgtSig = com.example.circuit.engine.GroundsPhysicsEngine.resolveVehicleTelemetrySignal(wgtConn, phys, listOf(angSensor, wgtSensor), emptyList(), emptyMap())
    assertTrue("Block angle should include 90° rotation offset", angSig is SignalValue.NumberVal && angSig.value >= 80.0)
    assertTrue("Weight sensor should output positive Newtons", wgtSig is SignalValue.NumberVal && wgtSig.value > 0.0)

    // 7. Screen UI simulation + UI Placer Holdable codec round-trip
    val sui =
      CircuitComponent(
        id = "sui1",
        type = ComponentType.SCREEN_UI,
        gridX = 4,
        gridY = 0,
        config = ComponentConfig(uiPlacerLabel = "SPD", screenUiDefaultHex = "#10B981"),
      )
    val holdBtn =
      CircuitComponent(
        id = "btn_hold",
        type = ComponentType.UI_PLACER,
        gridX = 8,
        gridY = 0,
        config = ComponentConfig(uiPlacerHoldable = false, uiPlacerToggleable = true, uiPlacerLabel = "ARM"),
      )
    val cTxt = CircuitComponent(id = "ctxt", type = ComponentType.CONSTANT, gridX = 0, gridY = 2, config = ComponentConfig(constantMode = ConstantMode.NUMBER, constantNumber = 77.5))
    val steppedSui = CircuitSimulator.step(listOf(cTxt, sui, holdBtn), listOf(Wire(fromComponentId = "ctxt", fromPortId = "out", toComponentId = "sui1", toPortId = "value")), 100L)
    assertEquals(SignalValue.NumberVal(77.5), steppedSui.first { it.id == "sui1" }.runtime.inputs["value"])
    val enc = CircuitSaveCodec.encode(SavedCircuitSnapshot(appVersion = CircuitSaveCodec.CURRENT_APP_VERSION, components = steppedSui, wires = emptyList()))
    val dec = CircuitSaveCodec.decode(enc).getOrThrow()
    assertEquals("3.07", dec.appVersion)
    assertEquals("#10B981", dec.components.first { it.id == "sui1" }.config.screenUiDefaultHex)
    assertEquals(false, dec.components.first { it.id == "btn_hold" }.config.uiPlacerHoldable)
  }

  @Test
  fun v2_5_collisions_servo_side_bottom_weld_heat_radar_and_heat_seeker() {
    // 1. Body-vs-body collision: two separate weld-tool groups moving toward each other bounce apart
    val boxA = com.example.circuit.model.VehiclePart(id = "ba", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 0f, gridY = 0f, width = 2f, height = 2f)
    val boxB = com.example.circuit.model.VehiclePart(id = "bb", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 3f, gridY = 0f, width = 2f, height = 2f)
    val colClusters = com.example.circuit.engine.GroundsPhysicsEngine.clusterParts(listOf(boxA, boxB), emptyList())
    assertEquals(2, colClusters.size)
    var colState =
      com.example.circuit.model.GroundsPhysicsState(
        bodies =
          listOf(
            com.example.circuit.model.RigidBodyState(
              bodyId = colClusters[0].bodyId,
              partIds = listOf("ba"),
              comX = 0f,
              comY = 5f,
              vx = 8f,
              vy = 0f,
              comGridX = colClusters[0].massProps.comGridX,
              comGridY = colClusters[0].massProps.comGridY,
            ),
            com.example.circuit.model.RigidBodyState(
              bodyId = colClusters[1].bodyId,
              partIds = listOf("bb"),
              comX = 2.6f,
              comY = 5f,
              vx = -8f,
              vy = 0f,
              comGridX = colClusters[1].massProps.comGridX,
              comGridY = colClusters[1].massProps.comGridY,
            ),
          ),
      )
    repeat(6) {
      colState = com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(colState, listOf(boxA, boxB), emptyList(), emptyList(), 0.04f, colClusters)
    }
    val bodyA = colState.bodies.first { it.partIds.contains("ba") }
    val bodyB = colState.bodies.first { it.partIds.contains("bb") }
    assertTrue("Colliding bodies must bounce apart / reverse velocity: A.vx=${bodyA.vx}, B.vx=${bodyB.vx}", bodyA.vx < bodyB.vx)
    assertTrue("Colliding bodies must not pass through each other: A.x=${bodyA.comX}, B.x=${bodyB.comX}", bodyB.comX - bodyA.comX >= 1.8f)

    // 2. Heat physics: driven Wheel heats up above threshold while static Block stays cool
    val hotWheel = com.example.circuit.model.VehiclePart(id = "hw", type = com.example.circuit.model.VehiclePartType.WHEEL_2X2, gridX = 10f, gridY = 0f, wheelTorque = 30.0)
    val coolBlock = com.example.circuit.model.VehiclePart(id = "cb", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 12f, gridY = 0f)
    val hClusters = com.example.circuit.engine.GroundsPhysicsEngine.clusterParts(listOf(hotWheel, coolBlock), emptyList())
    val cSpd = CircuitComponent(id = "cSpd", type = ComponentType.CONSTANT, gridX = 0, gridY = 0, config = ComponentConfig(constantMode = ConstantMode.NUMBER, constantNumber = 40.0))
    val soSpd = CircuitComponent(id = "soSpd", type = ComponentType.SOURCE_OUTPUT, gridX = 2, gridY = 0, connectionTag = "001")
    val steppedSpd = CircuitSimulator.step(listOf(cSpd, soSpd), listOf(Wire(fromComponentId = "cSpd", fromPortId = "out", toComponentId = "soSpd", toPortId = "in")), 100L)
    val spdConn = listOf(com.example.circuit.model.VehicleConnection(id = "wspd", fromComponentId = "soSpd", fromPortId = "out", toVehiclePartId = "hw", toInputId = "speed"))
    var heatState = com.example.circuit.model.GroundsPhysicsState()
    repeat(20) {
      heatState = com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(heatState, listOf(hotWheel, coolBlock), spdConn, steppedSpd, 0.05f, hClusters)
    }
    assertTrue("Driven wheel must heat up: hw=${heatState.partHeat["hw"]}", (heatState.partHeat["hw"] ?: 0f) > 5f)
    assertEquals("Unheated block must remain cool", 0f, heatState.partHeat["cb"] ?: 0f, 0.01f)

    // 3. Hidden-vision Radar & Heat Seeker Radar detection + Vector2 telemetry output
    val radar = com.example.circuit.model.VehiclePart(id = "rdr", type = com.example.circuit.model.VehiclePartType.RADAR, gridX = 0f, gridY = 0f, rotationSteps = 1, radarVisionDegrees = 60f) // Facing +X
    val heatRadar = com.example.circuit.model.VehiclePart(id = "hsr", type = com.example.circuit.model.VehiclePartType.HEAT_SEEKER_RADAR, gridX = 0f, gridY = 2f, rotationSteps = 1, radarVisionDegrees = 60f) // Facing +X
    val nearCold = com.example.circuit.model.VehiclePart(id = "nc", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 5f, gridY = 0f)
    val farHot = com.example.circuit.model.VehiclePart(id = "fh", type = com.example.circuit.model.VehiclePartType.WHEEL_2X2, gridX = 12f, gridY = 0f)
    val behindCold = com.example.circuit.model.VehiclePart(id = "bh", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = -4f, gridY = 0f)
    val rParts = listOf(radar, heatRadar, nearCold, farHot, behindCold)
    val rWelds = listOf(com.example.circuit.model.VehicleWeld(partAId = "rdr", partBId = "hsr"))
    val rClusters = com.example.circuit.engine.GroundsPhysicsEngine.clusterParts(rParts, rWelds)
    val rInit =
      com.example.circuit.model.GroundsPhysicsState(
        partHeat = mapOf("fh" to 45f),
        bodies =
          rClusters.map { cl ->
            com.example.circuit.model.RigidBodyState(
              bodyId = cl.bodyId,
              partIds = cl.parts.map { it.id },
              comX = cl.massProps.comGridX,
              comY = 5f - cl.massProps.comGridY,
              comGridX = cl.massProps.comGridX,
              comGridY = cl.massProps.comGridY,
              partHeat = if (cl.parts.any { it.id == "fh" }) mapOf("fh" to 45f) else emptyMap(),
            )
          },
      )
    val rStepped = com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(rInit, rParts, emptyList(), emptyList(), 0.02f, rClusters, rWelds)
    val rdrTarget = rStepped.radarTargets["rdr"]
    val hsrTarget = rStepped.radarTargets["hsr"]
    assertTrue("Radar must detect nearest in-vision block (nearCold ~x=5.5): $rdrTarget", rdrTarget != null && rdrTarget.first in 4.5f..6.5f)
    assertTrue("Heat Seeker Radar must ignore cold block & lock heated wheel (~x=13): $hsrTarget", hsrTarget != null && hsrTarget.first in 11.5f..14.5f)

    // Telemetry resolves to Vector2Val
    val rdrConn = com.example.circuit.model.VehicleConnection(id = "rc1", direction = com.example.circuit.model.VehicleConnectionDirection.VEHICLE_TO_LOGICS, fromVehiclePartId = "rdr", fromTelemetryId = "radar_target", toComponentId = "si1")
    val hsrConn = com.example.circuit.model.VehicleConnection(id = "hc1", direction = com.example.circuit.model.VehicleConnectionDirection.VEHICLE_TO_LOGICS, fromVehiclePartId = "hsr", fromTelemetryId = "heat_target", toComponentId = "si2")
    assertTrue(com.example.circuit.engine.GroundsPhysicsEngine.resolveVehicleTelemetrySignal(rdrConn, rStepped, rParts, emptyList(), emptyMap()) is SignalValue.Vector2Val)
    assertTrue(com.example.circuit.engine.GroundsPhysicsEngine.resolveVehicleTelemetrySignal(hsrConn, rStepped, rParts, emptyList(), emptyMap()) is SignalValue.Vector2Val)

    // Save codec round-trip preserves radarVisionDegrees
    val enc =
      CircuitSaveCodec.encode(
        SavedCircuitSnapshot(
          appVersion = CircuitSaveCodec.CURRENT_APP_VERSION,
          components = emptyList(),
          wires = emptyList(),
          vehicleParts = listOf(radar.copy(radarVisionDegrees = 95f), heatRadar.copy(radarVisionDegrees = 42f)),
        ),
      )
    val dec = CircuitSaveCodec.decode(enc).getOrThrow()
    assertEquals("3.07", dec.appVersion)
    assertEquals(95f, dec.vehicleParts.first { it.id == "rdr" }.radarVisionDegrees, 0.01f)
    assertEquals(42f, dec.vehicleParts.first { it.id == "hsr" }.radarVisionDegrees, 0.01f)
  }

  @Test
  fun v2_6_grid_scaler_layers_sea_buoyancy_and_save_roundtrip() {
    // 1. Default Build grid=1, rotation=90° and grid-aware scaler
    val initUi = com.example.circuit.viewmodel.CircuitUiState()
    assertEquals(1f, initUi.buildGridSnap, 1e-4f)
    assertEquals(90f, initUi.buildRotationStepDeg, 1e-4f)
    assertEquals(1, initUi.activeBuildLayer)
    assertEquals(com.example.circuit.model.GroundsLayer.INGROUNDS, initUi.groundsLayer)

    val blk =
      com.example.circuit.model.VehiclePart(
        id = "b1",
        type = com.example.circuit.model.VehiclePartType.BLOCK_1X1,
        gridX = 0f,
        gridY = 0f,
        width = 1f,
        height = 1f,
      )
    val scaledSnap1 = blk.scaledHorizontally(newWidth = 2.4f, anchorRight = false, gridSnap = 1f)
    assertEquals("Grid=1 snaps scaled width to integer 2f", 2f, scaledSnap1.width, 1e-4f)
    val scaledSnapQuarter = blk.scaledHorizontally(newWidth = 2.4f, anchorRight = false, gridSnap = 0.25f)
    assertEquals("Grid=0.25 snaps scaled width to 2.5f", 2.5f, scaledSnapQuarter.width, 1e-4f)

    // 2. V2.8 removed separate Layer 2 exclusion: all parts weld automatically into Layer 1 with auto Layer 2 backing
    val adjacentWedge =
      com.example.circuit.model.VehiclePart(
        id = "bg1",
        type = com.example.circuit.model.VehiclePartType.WEDGE_1X1,
        gridX = 1f,
        gridY = 0f,
      )
    val clusters = com.example.circuit.engine.GroundsPhysicsEngine.clusterParts(listOf(blk, adjacentWedge), emptyList())
    assertEquals(1, clusters.size)
    assertTrue("Touching parts weld into unified Layer 1 physics cluster", clusters.first().parts.any { it.id == "bg1" })

    // 3. Sea Layer buoyancy (Buoyancy x weight) floats buoyant block near surface & cools hot wheel
    val floatBlock =
      com.example.circuit.model.VehiclePart(
        id = "flt",
        type = com.example.circuit.model.VehiclePartType.BLOCK_1X1,
        gridX = 0f,
        gridY = 0f,
        width = 2f,
        height = 1f,
      )
    val seaClusters = com.example.circuit.engine.GroundsPhysicsEngine.clusterParts(listOf(floatBlock), emptyList())
    var seaState =
      com.example.circuit.model.GroundsPhysicsState(
        vehicleX = 0f,
        vehicleY = -2.5f,
        layer = com.example.circuit.model.GroundsLayer.SEA,
        bodies =
          seaClusters.mapIndexed { idx, cl ->
            com.example.circuit.model.RigidBodyState(
              bodyId = "sea_$idx",
              partIds = cl.parts.map { it.id },
              comX = 0f,
              comY = -2.5f,
              comGridX = cl.massProps.comGridX,
              comGridY = cl.massProps.comGridY,
            )
          },
      )
    repeat(30) {
      seaState =
        com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(
          state = seaState,
          parts = listOf(floatBlock),
          connections = emptyList(),
          components = emptyList(),
          dtSec = 0.05f,
          cachedClusters = seaClusters,
          layer = com.example.circuit.model.GroundsLayer.SEA,
          simTimeSec = seaState.seaTimeSec,
        )
    }
    assertTrue("Buoyant block must produce positive buoyancy force in Sea: ${seaState.buoyancyForce}", seaState.buoyancyForce > 0f)
    assertTrue("Buoyant block must rise toward surface (y > -1.5): ${seaState.vehicleY}", seaState.vehicleY > -1.5f)
    assertTrue("Sea water time advances for animated waves", seaState.seaTimeSec > 0.5f)

    // Hot wheel cools rapidly when submerged in Sea
    val hotWheel =
      com.example.circuit.model.VehiclePart(
        id = "hw",
        type = com.example.circuit.model.VehiclePartType.WHEEL_2X2,
        gridX = 0f,
        gridY = 0f,
      )
    val hwClusters = com.example.circuit.engine.GroundsPhysicsEngine.clusterParts(listOf(hotWheel), emptyList())
    val hwStart =
      com.example.circuit.model.GroundsPhysicsState(
        vehicleX = 0f,
        vehicleY = -2f,
        layer = com.example.circuit.model.GroundsLayer.SEA,
        bodies =
          listOf(
            com.example.circuit.model.RigidBodyState(
              bodyId = "hw_0",
              partIds = listOf("hw"),
              comX = 0f,
              comY = -2f,
              comGridX = hwClusters.first().massProps.comGridX,
              comGridY = hwClusters.first().massProps.comGridY,
              partHeat = mapOf("hw" to 80f),
            ),
          ),
      )
    val hwAfter =
      com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(
        state = hwStart,
        parts = listOf(hotWheel),
        connections = emptyList(),
        components = emptyList(),
        dtSec = 0.1f,
        cachedClusters = hwClusters,
        layer = com.example.circuit.model.GroundsLayer.SEA,
        simTimeSec = 0f,
      )
    assertTrue("Submerged hot wheel must cool significantly in Sea: ${hwAfter.maxHeat}", hwAfter.maxHeat < 75f)

    // 4. Save codec round-trip preserves buildLayer and custom rotationAngleDeg
    val customRotPart = blk.copy(id = "rot1", rotationSteps = 0, rotationAngleDeg = 30f, buildLayer = 2)
    val enc =
      CircuitSaveCodec.encode(
        SavedCircuitSnapshot(
          appVersion = CircuitSaveCodec.CURRENT_APP_VERSION,
          components = emptyList(),
          wires = emptyList(),
          vehicleParts = listOf(blk, customRotPart),
        ),
      )
    val dec = CircuitSaveCodec.decode(enc).getOrThrow()
    assertEquals("3.07", dec.appVersion)
    val decodedRot = dec.vehicleParts.first { it.id == "rot1" }
    assertEquals(1, decodedRot.buildLayer)
    assertEquals(30f, decodedRot.rotationAngleDeg ?: -1f, 0.01f)
  }

  @Test
  fun v2_6_dynamic_servo_calm_sea_ionex_separator_suspension_and_ocean_vfx() {
    // 1. Calm ripple-reactive Sea: flat 0f with no ripples, non-zero wave when ripple is active
    assertEquals(0f, com.example.circuit.engine.GroundsPhysicsEngine.seaWaveHeightAt(0f, 1.5f), 1e-5f)
    assertEquals(0f, com.example.circuit.engine.GroundsPhysicsEngine.seaWaveHeightAt(12.3f, 8.2f), 1e-5f)
    val ripple = com.example.circuit.model.SeaRipple(x = 0f, birthTimeSec = 1.0f, amplitude = 0.5f)
    val rippleWaveH =
      com.example.circuit.engine.GroundsPhysicsEngine.seaWaveHeightAt(
        worldX = 1.5f,
        timeSec = 1.3f,
        ripples = listOf(ripple),
      )
    assertTrue("Active ripple must displace calm sea surface: h=$rippleWaveH", kotlin.math.abs(rippleWaveH) > 0.01f)

    // 2. Dynamic Servo actuation: angular velocity drives arm smoothly toward target angle
    val servo =
      com.example.circuit.model.VehiclePart(
        id = "srv",
        type = com.example.circuit.model.VehiclePartType.SERVO,
        gridX = 0f,
        gridY = 0f,
        rotationSteps = 0, // top is -Y
      )
    val arm =
      com.example.circuit.model.VehiclePart(
        id = "arm",
        type = com.example.circuit.model.VehiclePartType.BLOCK_1X1,
        gridX = 0f,
        gridY = -1f,
      )
    val sideWall =
      com.example.circuit.model.VehiclePart(
        id = "wall",
        type = com.example.circuit.model.VehiclePartType.BLOCK_1X1,
        gridX = 1f,
        gridY = -1f,
        width = 1f,
        height = 1f,
      )
    val srvWeld = com.example.circuit.model.VehicleWeld(partAId = "srv", partBId = "arm")
    val cAng = CircuitComponent(id = "cAng", type = ComponentType.CONSTANT, gridX = 0, gridY = 0, config = ComponentConfig(constantMode = ConstantMode.NUMBER, constantNumber = 90.0))
    val soAng = CircuitComponent(id = "soAng", type = ComponentType.SOURCE_OUTPUT, gridX = 2, gridY = 0, connectionTag = "010")
    val steppedAng = CircuitSimulator.step(listOf(cAng, soAng), listOf(Wire(fromComponentId = "cAng", fromPortId = "out", toComponentId = "soAng", toPortId = "in")), 100L)
    val srvConn = listOf(com.example.circuit.model.VehicleConnection(id = "sv1", fromComponentId = "soAng", fromPortId = "out", toVehiclePartId = "srv", toInputId = "angle"))

    // Detached weld silently falls back (hidden validation)
    val floating = arm.copy(id = "flt_arm", gridX = 6f, gridY = -6f)
    val floatClusters =
      com.example.circuit.engine.GroundsPhysicsEngine.clusterParts(
        parts = listOf(servo, floating),
        welds = listOf(com.example.circuit.model.VehicleWeld(partAId = "srv", partBId = "flt_arm")),
      )
    assertTrue(
      "Detached part welded to Servo must not be included in controlledPartIds",
      floatClusters.flatMap { it.servoGroups }.none { "flt_arm" in it.controlledPartIds },
    )

    // Dynamic slew toward 90 deg (with free space)
    val freeClusters = com.example.circuit.engine.GroundsPhysicsEngine.clusterParts(listOf(servo, arm), listOf(srvWeld))
    var srvState = com.example.circuit.model.GroundsPhysicsState()
    srvState = com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(srvState, listOf(servo, arm), srvConn, steppedAng, 0.04f, freeClusters, listOf(srvWeld))
    assertTrue(
      "Dynamic Servo must build non-zero angular velocity: ${srvState.servoAngularVelocity["srv"]}",
      kotlin.math.abs(srvState.servoAngularVelocity["srv"] ?: 0f) > 0.05f,
    )
    repeat(20) {
      srvState = com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(srvState, listOf(servo, arm), srvConn, steppedAng, 0.04f, freeClusters, listOf(srvWeld))
    }
    assertTrue(
      "Dynamic Servo must advance toward target angle: ${srvState.servoAnglesRad["srv"]}",
      (srvState.servoAnglesRad["srv"] ?: 0f) > 0.4f,
    )

    // Anti-noclip: side obstacle welded to Servo base stops arm from clipping through
    val sideBaseWall = sideWall.copy(gridX = 1f, gridY = 0f)
    val wallWeld = com.example.circuit.model.VehicleWeld(partAId = "srv", partBId = "wall")
    val obsClusters = com.example.circuit.engine.GroundsPhysicsEngine.clusterParts(listOf(servo, arm, sideBaseWall), listOf(srvWeld, wallWeld))
    var obsState = com.example.circuit.model.GroundsPhysicsState()
    repeat(15) {
      obsState = com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(obsState, listOf(servo, arm, sideBaseWall), srvConn, steppedAng, 0.04f, obsClusters, listOf(srvWeld, wallWeld))
    }
    assertTrue(
      "Servo anti-noclip must prevent arm from sweeping fully through adjacent wall: angle=${obsState.servoAnglesRad["srv"]}",
      (obsState.servoAnglesRad["srv"] ?: 0f) < 1.3f,
    )

    // 3. Ionex propulsion (Thrust x Power%) + blue Ion trail + underwater steam/bubbles/ripples
    val ionex =
      com.example.circuit.model.VehiclePart(
        id = "ion1",
        type = com.example.circuit.model.VehiclePartType.IONEX,
        gridX = 0f,
        gridY = 0f,
        rotationSteps = 0, // pushes +Y upward, nozzle faces -Y
      )
    assertEquals("Propulsion", com.example.circuit.model.VehiclePartType.IONEX.subcategory)
    val cThr = CircuitComponent(id = "cThr", type = ComponentType.CONSTANT, gridX = 0, gridY = 0, config = ComponentConfig(constantMode = ConstantMode.NUMBER, constantNumber = 120.0))
    val soThr = CircuitComponent(id = "soThr", type = ComponentType.SOURCE_OUTPUT, gridX = 2, gridY = 0, connectionTag = "020")
    val cPwr = CircuitComponent(id = "cPwr", type = ComponentType.CONSTANT, gridX = 0, gridY = 2, config = ComponentConfig(constantMode = ConstantMode.NUMBER, constantNumber = 50.0))
    val soPwr = CircuitComponent(id = "soPwr", type = ComponentType.SOURCE_OUTPUT, gridX = 2, gridY = 2, connectionTag = "021")
    val ionComps =
      CircuitSimulator.step(
        listOf(cThr, soThr, cPwr, soPwr),
        listOf(
          Wire(fromComponentId = "cThr", fromPortId = "out", toComponentId = "soThr", toPortId = "in"),
          Wire(fromComponentId = "cPwr", fromPortId = "out", toComponentId = "soPwr", toPortId = "in"),
        ),
        100L,
      )
    val ionConns =
      listOf(
        com.example.circuit.model.VehicleConnection(id = "it1", fromComponentId = "soThr", fromPortId = "out", toVehiclePartId = "ion1", toInputId = "thrust"),
        com.example.circuit.model.VehicleConnection(id = "ip1", fromComponentId = "soPwr", fromPortId = "out", toVehiclePartId = "ion1", toInputId = "power"),
      )
    val ionClusters = com.example.circuit.engine.GroundsPhysicsEngine.clusterParts(listOf(ionex), emptyList())
    var ionAirState = com.example.circuit.model.GroundsPhysicsState(vehicleX = 0f, vehicleY = 4f)
    repeat(6) {
      ionAirState = com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(ionAirState, listOf(ionex), ionConns, ionComps, 0.04f, ionClusters)
    }
    assertEquals("Ionex effective thrust must equal Thrust * (Power / 100) = 60", 60f, ionAirState.activeIonexThrust["ion1"] ?: 0f, 0.1f)
    assertTrue("Ionex must accelerate upward", ionAirState.vy > 0f)
    assertTrue("Ionex must emit blue ION_TRAIL VFX", ionAirState.vfxParticles.any { it.kind == com.example.circuit.model.GroundsParticleKind.ION_TRAIL })

    // Underwater Ionex in calm Sea emits STEAM, spaced BUBBLE, and SeaRipple
    var ionSeaState =
      com.example.circuit.model.GroundsPhysicsState(
        vehicleX = 0f,
        vehicleY = -2f,
        layer = com.example.circuit.model.GroundsLayer.SEA,
        bodies =
          listOf(
            com.example.circuit.model.RigidBodyState(
              bodyId = ionClusters.first().bodyId,
              partIds = listOf("ion1"),
              comX = 0f,
              comY = -1.5f,
              comGridX = ionClusters.first().massProps.comGridX,
              comGridY = ionClusters.first().massProps.comGridY,
            ),
          ),
      )
    repeat(8) {
      ionSeaState =
        com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(
          state = ionSeaState,
          parts = listOf(ionex),
          connections = ionConns,
          components = ionComps,
          dtSec = 0.05f,
          cachedClusters = ionClusters,
          layer = com.example.circuit.model.GroundsLayer.SEA,
          simTimeSec = ionSeaState.seaTimeSec,
        )
    }
    assertTrue("V3.07: Underwater Ionex no longer emits STEAM puffs", ionSeaState.vfxParticles.none { it.kind == com.example.circuit.model.GroundsParticleKind.STEAM })
    assertTrue("Underwater Ionex must emit spaced BUBBLE particles", ionSeaState.vfxParticles.any { it.kind == com.example.circuit.model.GroundsParticleKind.BUBBLE })
    assertTrue("Underwater Ionex must generate calm ocean SeaRipples", ionSeaState.seaRipples.isNotEmpty())

    // 4. Separator rising-edge detachment + impulse + Suspension Physics subcategory
    val base = com.example.circuit.model.VehiclePart(id = "base", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 0f, gridY = 1f)
    val sep = com.example.circuit.model.VehiclePart(id = "sep", type = com.example.circuit.model.VehiclePartType.SEPARATOR, gridX = 0f, gridY = 0f, rotationSteps = 0, separatorForce = 600f)
    val payload = com.example.circuit.model.VehiclePart(id = "pay", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 0f, gridY = -1f)
    val sepParts = listOf(base, sep, payload)
    val cBool = CircuitComponent(id = "cBool", type = ComponentType.CONSTANT, gridX = 0, gridY = 0, config = ComponentConfig(constantMode = ConstantMode.BOOL, constantBool = true))
    val soBool = CircuitComponent(id = "soBool", type = ComponentType.SOURCE_OUTPUT, gridX = 2, gridY = 0, connectionTag = "030")
    val sepComps = CircuitSimulator.step(listOf(cBool, soBool), listOf(Wire(fromComponentId = "cBool", fromPortId = "out", toComponentId = "soBool", toPortId = "in")), 100L)
    val sepConns = listOf(com.example.circuit.model.VehicleConnection(id = "sc1", fromComponentId = "soBool", fromPortId = "out", toVehiclePartId = "sep", toInputId = "activate"))
    val sepClusters = com.example.circuit.engine.GroundsPhysicsEngine.clusterParts(sepParts, emptyList())
    assertEquals("Before activation, stacked parts form 1 body", 1, sepClusters.size)
    val sepAfter = com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(com.example.circuit.model.GroundsPhysicsState(), sepParts, sepConns, sepComps, 0.05f, sepClusters, emptyList())
    assertTrue("Separator must record triggered ID", "sep" in sepAfter.triggeredSeparatorIds)
    assertEquals("Separator must split top payload into separate rigid body", 2, sepAfter.bodies.size)
    val payBody = sepAfter.bodies.first { "pay" in it.partIds }
    assertTrue("Detached payload must receive upward impulse: vy=${payBody.vy}", payBody.vy > 1f)

    // 5. Suspension spring-damper & Physics subcategory + save codec round-trip
    assertEquals("Physics", com.example.circuit.model.VehiclePartType.SUSPENSION.subcategory)
    assertTrue("Suspension has no input ports", com.example.circuit.model.VehiclePartType.SUSPENSION.connectionPorts.isEmpty())
    val sus =
      com.example.circuit.model.VehiclePart(
        id = "sus1",
        type = com.example.circuit.model.VehiclePartType.SUSPENSION,
        gridX = 0f,
        gridY = 0f,
        suspensionStiffness = 120f,
        suspensionDamping = 18f,
      )
    val susClusters = com.example.circuit.engine.GroundsPhysicsEngine.clusterParts(listOf(sus), emptyList())
    val susInit =
      com.example.circuit.model.GroundsPhysicsState(
        bodies =
          listOf(
            com.example.circuit.model.RigidBodyState(
              bodyId = susClusters.first().bodyId,
              partIds = listOf("sus1"),
              comX = 0f,
              comY = 0.35f,
              vy = -3f,
              comGridX = susClusters.first().massProps.comGridX,
              comGridY = susClusters.first().massProps.comGridY,
            ),
          ),
      )
    val susAfter = com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(susInit, listOf(sus), emptyList(), emptyList(), 0.04f, susClusters)
    assertTrue("Compressed Suspension must populate compression ratio: ${susAfter.suspensionCompressions["sus1"]}", (susAfter.suspensionCompressions["sus1"] ?: 0f) > 0f)

    val enc =
      CircuitSaveCodec.encode(
        SavedCircuitSnapshot(
          appVersion = CircuitSaveCodec.CURRENT_APP_VERSION,
          components = emptyList(),
          wires = emptyList(),
          vehicleParts = listOf(ionex, sep, sus),
        ),
      )
    val dec = CircuitSaveCodec.decode(enc).getOrThrow()
    assertEquals(600f, dec.vehicleParts.first { it.id == "sep" }.separatorForce, 0.01f)
    assertEquals(120f, dec.vehicleParts.first { it.id == "sus1" }.suspensionStiffness, 0.01f)
    assertEquals(18f, dec.vehicleParts.first { it.id == "sus1" }.suspensionDamping, 0.01f)

    // 6. Grounds spawned vs viewed layer defaults
    val ui = com.example.circuit.viewmodel.CircuitUiState()
    assertEquals(com.example.circuit.model.GroundsLayer.INGROUNDS, ui.groundsSpawnedLayer)
    assertEquals(com.example.circuit.model.GroundsLayer.INGROUNDS, ui.groundsViewedLayer)
  }

  @Test
  fun v2_7_easy_mode_keybinds_grouping_direct_control_and_save_roundtrip() {
    // 1. Keybind grouping rules:
    // - Same key + same VehiclePartType => combined into ONE group with aggregated sorted tags
    // - Same key + different VehiclePartType => kept SEPARATE
    val ionA =
      com.example.circuit.model.VehiclePart(
        id = "ionA",
        type = com.example.circuit.model.VehiclePartType.IONEX,
        gridX = 0f,
        gridY = 0f,
        tag = "002",
        ionexThrustPreset = 120f,
        ionexPowerPreset = 50f,
        ionexKeybind = "w",
      )
    val ionB =
      ionA.copy(
        id = "ionB",
        gridX = 1f,
        tag = "001",
        ionexKeybind = " W ", // normalizes to "W"
      )
    val whSameKey =
      com.example.circuit.model.VehiclePart(
        id = "wh1",
        type = com.example.circuit.model.VehiclePartType.WHEEL_2X2,
        gridX = 2f,
        gridY = 0f,
        tag = "003",
        wheelMaxSpeedPreset = 65f,
        wheelTorquePreset = 80f,
        wheelReverseKeybind = "A",
        wheelForwardKeybind = "W",
      )
    val groups = com.example.circuit.model.buildKeybindGroups(listOf(ionA, ionB, whSameKey))
    val ionWGroups = groups.filter { it.keyLabel == "W" && it.partType == com.example.circuit.model.VehiclePartType.IONEX }
    val wheelWGroups = groups.filter { it.keyLabel == "W" && it.partType == com.example.circuit.model.VehiclePartType.WHEEL_2X2 }
    val wheelAGroups = groups.filter { it.keyLabel == "A" && it.partType == com.example.circuit.model.VehiclePartType.WHEEL_2X2 }

    assertEquals("Same key + same Ionex type must merge into 1 group", 1, ionWGroups.size)
    assertEquals(listOf("001", "002"), ionWGroups.first().tags)
    assertEquals("Ionex • #001, #002", ionWGroups.first().hoverSummary)
    assertEquals("Same key + different part type (Wheel vs Ionex) must remain separate", 1, wheelWGroups.size)
    assertEquals(listOf("003"), wheelWGroups.first().tags)
    assertEquals("Preloaded wheel A reverse key must exist", 1, wheelAGroups.size)

    // 2. Direct control in Easy Mode — Ionex instant 100% holdable key fires without Logics wiring
    val ionClusters = com.example.circuit.engine.GroundsPhysicsEngine.clusterParts(listOf(ionA), emptyList())
    val ionGroupKey = ionWGroups.first().groupKey
    val ionHeld =
      com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(
        state = com.example.circuit.model.GroundsPhysicsState(vehicleX = 0f, vehicleY = 4f),
        parts = listOf(ionA),
        connections = emptyList(),
        components = emptyList(),
        dtSec = 0.04f,
        cachedClusters = ionClusters,
        easyModeEnabled = true,
        activeKeybindGroupKeys = setOf(ionGroupKey),
      )
    assertEquals("Easy Mode Ionex hold must output Thrust * Power% = 60", 60f, ionHeld.activeIonexThrust["ionA"] ?: 0f, 0.1f)
    assertTrue("Easy Mode Ionex hold must push upward", ionHeld.vy > 0f)

    val ionReleased =
      com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(
        state = ionHeld,
        parts = listOf(ionA),
        connections = emptyList(),
        components = emptyList(),
        dtSec = 0.04f,
        cachedClusters = ionClusters,
        easyModeEnabled = true,
        activeKeybindGroupKeys = emptySet(),
      )
    assertEquals("Releasing Ionex keybind must cut thrust to 0", 0f, ionReleased.activeIonexThrust["ionA"] ?: 0f, 0.01f)

    // 3. Direct control in Easy Mode — Wheel A (reverse) / D (forward) preloaded presets
    val whBlock =
      com.example.circuit.model.VehiclePart(
        id = "whBlk",
        type = com.example.circuit.model.VehiclePartType.BLOCK_1X1,
        gridX = 0f,
        gridY = -1f,
        width = 4f,
      )
    val whFront =
      com.example.circuit.model.VehiclePart(
        id = "whF",
        type = com.example.circuit.model.VehiclePartType.WHEEL_2X2,
        gridX = 0f,
        gridY = 0f,
        wheelMaxSpeedPreset = 55f,
        wheelTorquePreset = 75f,
        wheelReverseKeybind = "A",
        wheelForwardKeybind = "D",
      )
    val whRear = whFront.copy(id = "whR", gridX = 2f)
    val roverParts = listOf(whBlock, whFront, whRear)
    val roverClusters = com.example.circuit.engine.GroundsPhysicsEngine.clusterParts(roverParts, emptyList())
    val roverGroups = com.example.circuit.model.buildKeybindGroups(roverParts)
    val fwdKey = roverGroups.first { it.role == com.example.circuit.model.KeybindActionRole.WHEEL_FORWARD }.groupKey
    val revKey = roverGroups.first { it.role == com.example.circuit.model.KeybindActionRole.WHEEL_REVERSE }.groupKey

    var fwdState = com.example.circuit.model.GroundsPhysicsState()
    repeat(10) {
      fwdState =
        com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(
          state = fwdState,
          parts = roverParts,
          connections = emptyList(),
          components = emptyList(),
          dtSec = 0.04f,
          cachedClusters = roverClusters,
          easyModeEnabled = true,
          activeKeybindGroupKeys = setOf(fwdKey),
        )
    }
    assertTrue("Easy Mode D key must drive Wheel forward: vx=${fwdState.vx}", fwdState.vx > 0f)

    var revState = com.example.circuit.model.GroundsPhysicsState()
    repeat(10) {
      revState =
        com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(
          state = revState,
          parts = roverParts,
          connections = emptyList(),
          components = emptyList(),
          dtSec = 0.04f,
          cachedClusters = roverClusters,
          easyModeEnabled = true,
          activeKeybindGroupKeys = setOf(revKey),
        )
    }
    assertTrue("Easy Mode A key must drive Wheel backward: vx=${revState.vx}", revState.vx < 0f)

    // 4. Save codec round-trip preserves Ionex/Wheel preset fields and keybindLayouts
    val savedPlacement = com.example.circuit.model.KeybindPlacement(groupKey = ionGroupKey, normX = 0.78f, normY = 0.64f, widthDp = 112f, heightDp = 62f)
    val encoded =
      CircuitSaveCodec.encode(
        SavedCircuitSnapshot(
          appVersion = CircuitSaveCodec.CURRENT_APP_VERSION,
          components = emptyList(),
          wires = emptyList(),
          vehicleParts = listOf(ionA, whSameKey),
          keybindLayouts = mapOf(ionGroupKey to savedPlacement),
        ),
        "Performance Update Rover",
      )
    val decoded = CircuitSaveCodec.decode(encoded).getOrThrow()
    assertEquals("3.07", decoded.appVersion)
    val decIon = decoded.vehicleParts.first { it.id == "ionA" }
    assertEquals(120f, decIon.ionexThrustPreset, 0.01f)
    assertEquals(50f, decIon.ionexPowerPreset, 0.01f)
    assertEquals("w", decIon.ionexKeybind)
    val decWh = decoded.vehicleParts.first { it.id == "wh1" }
    assertEquals(65f, decWh.wheelMaxSpeedPreset, 0.01f)
    assertEquals(80f, decWh.wheelTorquePreset, 0.01f)
    assertEquals("A", decWh.wheelReverseKeybind)
    assertEquals("W", decWh.wheelForwardKeybind)
    val decPlacement = decoded.keybindLayouts[ionGroupKey]
    assertNotNull(decPlacement)
    assertEquals(0.78f, decPlacement!!.normX, 0.001f)
    assertEquals(0.64f, decPlacement.normY, 0.001f)
    assertEquals(112f, decPlacement.widthDp, 0.01f)
    assertEquals(62f, decPlacement.heightDp, 0.01f)
  }

  @Test
  fun v2_8_mechanical_rotation_hardmode_joints_and_aerodynamics() {
    // 1. V2.8 part sizes & categories
    assertEquals(1f, com.example.circuit.model.VehiclePartType.SUSPENSION.defaultWidth, 0.01f)
    assertEquals(1f, com.example.circuit.model.VehiclePartType.SUSPENSION.defaultHeight, 0.01f)
    assertEquals(1f, com.example.circuit.model.VehiclePartType.IONEX.defaultWidth, 0.01f)
    assertEquals(1f, com.example.circuit.model.VehiclePartType.IONEX.defaultHeight, 0.01f)
    assertEquals(3f, com.example.circuit.model.VehiclePartType.TRACKS.defaultWidth, 0.01f)
    assertEquals(1f, com.example.circuit.model.VehiclePartType.TRACKS.defaultHeight, 0.01f)
    assertEquals(com.example.circuit.model.VehicleCategory.MOVEMENT, com.example.circuit.model.VehiclePartType.ELECTRICAL_MOTOR.category)
    assertEquals("Rotation", com.example.circuit.model.VehiclePartType.ELECTRICAL_MOTOR.subcategory)
    assertEquals(com.example.circuit.model.VehicleCategory.MOVEMENT, com.example.circuit.model.VehiclePartType.COMBUSTION_ENGINE.category)
    assertEquals("Rotation", com.example.circuit.model.VehiclePartType.COMBUSTION_ENGINE.subcategory)
    assertEquals(com.example.circuit.model.VehicleCategory.MOVEMENT, com.example.circuit.model.VehiclePartType.CLUTCH.category)
    assertEquals("Rotation", com.example.circuit.model.VehiclePartType.CLUTCH.subcategory)
    assertEquals(com.example.circuit.model.VehicleCategory.MOVEMENT, com.example.circuit.model.VehiclePartType.FLYWHEEL.category)
    assertEquals("Rotation", com.example.circuit.model.VehiclePartType.FLYWHEEL.subcategory)

    // 2. PulleyConnection port-role validation (Output -> Relay -> Input; invalid Output<->Output, Input<->Input)
    val motor = com.example.circuit.model.VehiclePart(id = "mot1", type = com.example.circuit.model.VehiclePartType.ELECTRICAL_MOTOR, gridX = 0f, gridY = -2f, motorForce = 120f)
    val engine = com.example.circuit.model.VehiclePart(id = "eng1", type = com.example.circuit.model.VehiclePartType.COMBUSTION_ENGINE, gridX = 1f, gridY = -2f)
    val clutch = com.example.circuit.model.VehiclePart(id = "clt1", type = com.example.circuit.model.VehiclePartType.CLUTCH, gridX = 2f, gridY = -2f, clutchEngaged = true)
    val flywheel = com.example.circuit.model.VehiclePart(id = "fly1", type = com.example.circuit.model.VehiclePartType.FLYWHEEL, gridX = 4f, gridY = -2f)
    val wh1 = com.example.circuit.model.VehiclePart(id = "wh1", type = com.example.circuit.model.VehiclePartType.WHEEL_2X2, gridX = 6f, gridY = 0f, wheelMaxSpeedPreset = 60f, wheelTorquePreset = 80f)
    val wh2 = wh1.copy(id = "wh2", gridX = 8f)
    val leftCaster = com.example.circuit.model.VehiclePart(id = "cst0", type = com.example.circuit.model.VehiclePartType.CASTER, gridX = 0f, gridY = 0f, width = 2f, height = 2f)
    assertTrue(com.example.circuit.model.validatePulleyConnection(motor, engine, emptyList()) is com.example.circuit.model.PulleyPairResult.Invalid)
    assertTrue(com.example.circuit.model.validatePulleyConnection(wh1, wh2, emptyList()) is com.example.circuit.model.PulleyPairResult.Invalid)
    val mcValid = com.example.circuit.model.validatePulleyConnection(motor, clutch, emptyList())
    assertTrue(mcValid is com.example.circuit.model.PulleyPairResult.Valid)
    val existingPulley = com.example.circuit.model.PulleyConnection(id = "p1", fromPartId = "mot1", toPartId = "clt1")
    assertTrue(com.example.circuit.model.validatePulleyConnection(motor, clutch, listOf(existingPulley)) is com.example.circuit.model.PulleyPairResult.RemoveExisting)

    // 3. Control modes & rotational force requirement (Pre-Hardmode requires rotational supply + keeps keybinds; Hardmode disables keybinds)
    assertFalse(com.example.circuit.model.VehicleControlMode.STANDARD.keybindsEnabled)
    assertTrue(com.example.circuit.model.VehicleControlMode.EASY.hideLogicsUi)
    assertTrue(com.example.circuit.model.VehicleControlMode.PRE_HARDMODE.requiresRotationalForce)
    assertTrue(com.example.circuit.model.VehicleControlMode.PRE_HARDMODE.keybindsEnabled)
    assertTrue(com.example.circuit.model.VehicleControlMode.HARDMODE.requiresRotationalForce)
    assertFalse(com.example.circuit.model.VehicleControlMode.HARDMODE.keybindsEnabled)

    val chassis = com.example.circuit.model.VehiclePart(id = "ch", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 0f, gridY = -1f, width = 8f, height = 1f)
    val preParts = listOf(chassis, motor, clutch, flywheel, leftCaster, wh1)
    val preGroups = com.example.circuit.model.buildKeybindGroups(preParts, com.example.circuit.model.VehicleControlMode.PRE_HARDMODE)
    assertTrue("Hardmode buildKeybindGroups must be empty", com.example.circuit.model.buildKeybindGroups(preParts, com.example.circuit.model.VehicleControlMode.HARDMODE).isEmpty())
    val fwdWheelKey = preGroups.first { it.role == com.example.circuit.model.KeybindActionRole.WHEEL_FORWARD }.groupKey
    val motorRunKey = preGroups.first { it.role == com.example.circuit.model.KeybindActionRole.MOTOR_RUN }.groupKey

    // Pre-Hardmode without pulleys: pressing wheel forward produces NO rotational supply or drive
    val noPulleyState =
      com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(
        state = com.example.circuit.model.GroundsPhysicsState(),
        parts = preParts,
        connections = emptyList(),
        components = emptyList(),
        dtSec = 0.04f,
        pulleyConnections = emptyList(),
        controlMode = com.example.circuit.model.VehicleControlMode.PRE_HARDMODE,
        activeKeybindGroupKeys = setOf(fwdWheelKey, motorRunKey),
      )
    assertEquals(0f, noPulleyState.rotationalSupplyByPart["wh1"] ?: 0f, 0.01f)

    // Pre-Hardmode WITH pulley chain Motor -> Clutch -> Flywheel -> Wheel: motor supplies rotational force
    val pulleys =
      listOf(
        com.example.circuit.model.PulleyConnection(id = "p_mc", fromPartId = "mot1", toPartId = "clt1"),
        com.example.circuit.model.PulleyConnection(id = "p_cf", fromPartId = "clt1", toPartId = "fly1"),
        com.example.circuit.model.PulleyConnection(id = "p_fw", fromPartId = "fly1", toPartId = "wh1"),
      )
    var poweredState = com.example.circuit.model.GroundsPhysicsState()
    repeat(8) {
      poweredState =
        com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(
          state = poweredState,
          parts = preParts,
          connections = emptyList(),
          components = emptyList(),
          dtSec = 0.04f,
          pulleyConnections = pulleys,
          controlMode = com.example.circuit.model.VehicleControlMode.PRE_HARDMODE,
          activeKeybindGroupKeys = setOf(fwdWheelKey, motorRunKey),
        )
    }
    assertTrue("Pulley chain must deliver rotational supply to Wheel: ${poweredState.rotationalSupplyByPart["wh1"]}", (poweredState.rotationalSupplyByPart["wh1"] ?: 0f) > 10f)
    assertTrue("Powered Wheel in Pre-Hardmode must move vehicle: vx=${poweredState.vx}", poweredState.vx > 0.1f)
    assertTrue("Flywheel must charge kinetic energy: ${poweredState.flywheelEnergy["fly1"]}", (poweredState.flywheelEnergy["fly1"] ?: 0f) > 0f)

    // 4. Ionex 3x power + Separator side-welding & keybind + Propeller + Caster + Tracks + Brakes
    val sep = com.example.circuit.model.VehiclePart(id = "sep28", type = com.example.circuit.model.VehiclePartType.SEPARATOR, gridX = 0f, gridY = 0f, separatorForce = 500f, separatorKeybind = "X")
    val sideBlk = com.example.circuit.model.VehiclePart(id = "sb1", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 1f, gridY = 0f)
    val topBlk = com.example.circuit.model.VehiclePart(id = "tb1", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 0f, gridY = -1f)
    val sepGroups = com.example.circuit.model.buildKeybindGroups(listOf(sep, sideBlk, topBlk), com.example.circuit.model.VehicleControlMode.EASY)
    val sepKey = sepGroups.first { it.role == com.example.circuit.model.KeybindActionRole.SEPARATOR_TRIGGER }.groupKey
    val sepAfter =
      com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(
        state = com.example.circuit.model.GroundsPhysicsState(),
        parts = listOf(sep, sideBlk, topBlk),
        connections = emptyList(),
        components = emptyList(),
        dtSec = 0.04f,
        controlMode = com.example.circuit.model.VehicleControlMode.EASY,
        activeKeybindGroupKeys = setOf(sepKey),
      )
    assertTrue("Separator keybind trigger detaches top payload", "sep28" in sepAfter.triggeredSeparatorIds)
    assertEquals("Side block remains welded to Separator while top payload splits into 2nd body", 2, sepAfter.bodies.size)

    // Ionex hidden 3x power accelerates upward much faster than gravity at lower nominal preset
    val ion3x = com.example.circuit.model.VehiclePart(id = "ion3", type = com.example.circuit.model.VehiclePartType.IONEX, gridX = 0f, gridY = 0f, ionexThrustPreset = 50f, ionexPowerPreset = 100f)
    val ion3Key = com.example.circuit.model.buildKeybindGroups(listOf(ion3x), com.example.circuit.model.VehicleControlMode.EASY).first().groupKey
    val ion3State =
      com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(
        state = com.example.circuit.model.GroundsPhysicsState(vehicleX = 0f, vehicleY = 5f),
        parts = listOf(ion3x),
        connections = emptyList(),
        components = emptyList(),
        dtSec = 0.05f,
        controlMode = com.example.circuit.model.VehicleControlMode.EASY,
        activeKeybindGroupKeys = setOf(ion3Key),
      )
    assertEquals("Ionex hidden 3x internal power maintains slider-facing value while boosting physics", 50f, ion3State.activeIonexThrust["ion3"] ?: 0f, 0.1f)
    assertTrue("Ionex 3x internal boost overcomes gravity even at 50 thrust", ion3State.vy > 0f)

    // Revolute & Prismatic joints extract controlled groups properly
    val rev = com.example.circuit.model.VehiclePart(id = "rev1", type = com.example.circuit.model.VehiclePartType.REVOLUTE_JOINT, gridX = 0f, gridY = 0f, rotationSteps = 0)
    val revChild = com.example.circuit.model.VehiclePart(id = "rc1", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 0f, gridY = -1f)
    val pris = com.example.circuit.model.VehiclePart(id = "prs1", type = com.example.circuit.model.VehiclePartType.PRISMATIC_JOINT, gridX = 3f, gridY = 0f, rotationSteps = 0)
    val prisChild = com.example.circuit.model.VehiclePart(id = "pc1", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 3f, gridY = -1f)
    val jClusters =
      com.example.circuit.engine.GroundsPhysicsEngine.clusterParts(
        parts = listOf(rev, revChild, pris, prisChild),
        welds =
          listOf(
            com.example.circuit.model.VehicleWeld(partAId = "rev1", partBId = "rc1"),
            com.example.circuit.model.VehicleWeld(partAId = "prs1", partBId = "pc1"),
          ),
      )
    assertTrue(jClusters.flatMap { it.revoluteGroups }.any { it.servoPartId == "rev1" && "rc1" in it.controlledPartIds })
    assertTrue(jClusters.flatMap { it.prismaticGroups }.any { it.jointPartId == "prs1" && "pc1" in it.controlledPartIds })

    // 5. Save codec V2.9 round-trip for controlMode, pulleys, and part fields (Brakes removed in V2.9)
    val prop = com.example.circuit.model.VehiclePart(id = "prp1", type = com.example.circuit.model.VehiclePartType.PROPELLER, gridX = 1f, gridY = 0f, propellerThrustPreset = 95f, propellerPowerPreset = 85f, propellerKeybindA = "Q", propellerKeybindB = "E")
    val trk = com.example.circuit.model.VehiclePart(id = "trk1", type = com.example.circuit.model.VehiclePartType.TRACKS, gridX = 2f, gridY = 0f, trackReverseKeybind = "Z", trackForwardKeybind = "C")
    val cst = com.example.circuit.model.VehiclePart(id = "cst1", type = com.example.circuit.model.VehiclePartType.CASTER, gridX = 5f, gridY = 0f)
    val enc28 =
      CircuitSaveCodec.encode(
        SavedCircuitSnapshot(
          appVersion = CircuitSaveCodec.CURRENT_APP_VERSION,
          components = emptyList(),
          wires = emptyList(),
          vehicleParts = listOf(motor, engine, clutch, flywheel, wh1, prop, trk, cst, rev, pris),
          vehiclePulleys = pulleys,
          controlMode = com.example.circuit.model.VehicleControlMode.PRE_HARDMODE,
        ),
        "V2.9 Mechanical",
      )
    val dec28 = CircuitSaveCodec.decode(enc28).getOrThrow()
    assertEquals("3.07", dec28.appVersion)
    assertEquals(com.example.circuit.model.VehicleControlMode.PRE_HARDMODE, dec28.controlMode)
    assertEquals(3, dec28.vehiclePulleys.size)
    assertEquals(95f, dec28.vehicleParts.first { it.id == "prp1" }.propellerThrustPreset, 0.01f)
    assertEquals("Q", dec28.vehicleParts.first { it.id == "prp1" }.propellerKeybindA)
    assertEquals("Z", dec28.vehicleParts.first { it.id == "trk1" }.trackReverseKeybind)
    assertTrue(dec28.vehicleParts.any { it.type == com.example.circuit.model.VehiclePartType.REVOLUTE_JOINT })
    assertTrue(dec28.vehicleParts.any { it.type == com.example.circuit.model.VehiclePartType.PRISMATIC_JOINT })
  }

  @Test
  fun v2_85_models_flywheel_persistence_propeller_spin_and_prismatic_size() {
    assertEquals("3.07", CircuitSaveCodec.CURRENT_APP_VERSION)
    assertEquals("3.07", SavedCircuitSnapshot(components = emptyList(), wires = emptyList()).appVersion)

    // 1. Prismatic Joint strictly uses its own size (no 1.35x overshoot, matches width/height by orientation)
    for (w in listOf(0.5f, 1f, 3f, 4f)) {
      val pj =
        com.example.circuit.model.VehiclePart(
          id = "pj_h_$w",
          type = com.example.circuit.model.VehiclePartType.PRISMATIC_JOINT,
          gridX = 0f,
          gridY = 0f,
          width = w,
          height = 1f,
          rotationSteps = 0,
        )
      val child =
        com.example.circuit.model.VehiclePart(
          id = "pc_h_$w",
          type = com.example.circuit.model.VehiclePartType.BLOCK_1X1,
          gridX = 0f,
          gridY = -1f,
        )
      val clusters =
        com.example.circuit.engine.GroundsPhysicsEngine.clusterParts(
          parts = listOf(pj, child),
          welds = listOf(com.example.circuit.model.VehicleWeld(partAId = pj.id, partBId = child.id)),
        )
      val meta = clusters.flatMap { it.prismaticGroups }.first { it.jointPartId == pj.id }
      assertEquals("Horizontal prismatic maxStroke must equal width*0.5", w * 0.5f, meta.maxStroke, 1e-4f)
    }
    for (h in listOf(1f, 3f)) {
      val pjV =
        com.example.circuit.model.VehiclePart(
          id = "pj_v_$h",
          type = com.example.circuit.model.VehiclePartType.PRISMATIC_JOINT,
          gridX = 0f,
          gridY = 0f,
          width = 1f,
          height = h,
          rotationSteps = 1,
        )
      val childV =
        com.example.circuit.model.VehiclePart(
          id = "pc_v_$h",
          type = com.example.circuit.model.VehiclePartType.BLOCK_1X1,
          gridX = 1f,
          gridY = 0f,
        )
      val clusters =
        com.example.circuit.engine.GroundsPhysicsEngine.clusterParts(
          parts = listOf(pjV, childV),
          welds = listOf(com.example.circuit.model.VehicleWeld(partAId = pjV.id, partBId = childV.id)),
        )
      val meta = clusters.flatMap { it.prismaticGroups }.first { it.jointPartId == pjV.id }
      assertEquals("Vertical prismatic maxStroke must equal height*0.5", h * 0.5f, meta.maxStroke, 1e-4f)
    }

    // Constant horizontal cruise speed must NOT falsely pin the slider against an end stop
    val cruisePris =
      com.example.circuit.model.VehiclePart(
        id = "c_pj",
        type = com.example.circuit.model.VehiclePartType.PRISMATIC_JOINT,
        gridX = 0f,
        gridY = 0f,
        width = 3f,
        height = 1f,
        rotationSteps = 0,
      )
    val cruiseChild =
      com.example.circuit.model.VehiclePart(
        id = "c_pc",
        type = com.example.circuit.model.VehiclePartType.BLOCK_1X1,
        gridX = 0f,
        gridY = -1f,
      )
    val cruiseWelds = listOf(com.example.circuit.model.VehicleWeld(partAId = "c_pj", partBId = "c_pc"))
    val cruiseClusters = com.example.circuit.engine.GroundsPhysicsEngine.clusterParts(listOf(cruisePris, cruiseChild), cruiseWelds)
    var cruiseState =
      com.example.circuit.model.GroundsPhysicsState(
        vehicleX = 0f,
        vehicleY = 10f,
        vx = 18f,
        bodies =
          cruiseClusters.map { cl ->
            com.example.circuit.model.RigidBodyState(
              bodyId = cl.bodyId,
              partIds = cl.parts.map { it.id },
              comX = 0f,
              comY = 10f,
              vx = 18f,
              comGridX = cl.massProps.comGridX,
              comGridY = cl.massProps.comGridY,
            )
          },
      )
    repeat(3) {
      cruiseState =
        com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(
          state = cruiseState,
          parts = listOf(cruisePris, cruiseChild),
          connections = emptyList(),
          components = emptyList(),
          dtSec = 0.02f,
          cachedClusters = cruiseClusters,
          welds = cruiseWelds,
        )
    }
    val cruiseOff = kotlin.math.abs(cruiseState.prismaticOffsets["c_pj"] ?: 0f)
    assertTrue("Steady horizontal cruise should keep slider near center (offset=$cruiseOff)", cruiseOff < 0.08f)

    // 2. Flywheel spins on rotational input and fades gradually (small by small) until consumed
    val chassis = com.example.circuit.model.VehiclePart(id = "ch85", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 0f, gridY = -1f, width = 6f, height = 1f)
    val motor = com.example.circuit.model.VehiclePart(id = "mot85", type = com.example.circuit.model.VehiclePartType.ELECTRICAL_MOTOR, gridX = 0f, gridY = -2f, motorForce = 120f)
    val fly = com.example.circuit.model.VehiclePart(id = "fly85", type = com.example.circuit.model.VehiclePartType.FLYWHEEL, gridX = 2f, gridY = -2f, width = 2f, height = 2f)
    val wh = com.example.circuit.model.VehiclePart(id = "wh85", type = com.example.circuit.model.VehiclePartType.WHEEL_2X2, gridX = 4f, gridY = 0f)
    val cst = com.example.circuit.model.VehiclePart(id = "cst85", type = com.example.circuit.model.VehiclePartType.CASTER, gridX = 0f, gridY = 0f)
    val flyParts = listOf(chassis, motor, fly, wh, cst)
    val flyPulleys =
      listOf(
        com.example.circuit.model.PulleyConnection(id = "p1", fromPartId = "mot85", toPartId = "fly85"),
        com.example.circuit.model.PulleyConnection(id = "p2", fromPartId = "fly85", toPartId = "wh85"),
      )
    val flyGroups = com.example.circuit.model.buildKeybindGroups(flyParts, com.example.circuit.model.VehicleControlMode.PRE_HARDMODE)
    val motorKey = flyGroups.first { it.role == com.example.circuit.model.KeybindActionRole.MOTOR_RUN }.groupKey
    var flyState = com.example.circuit.model.GroundsPhysicsState()
    repeat(20) {
      flyState =
        com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(
          state = flyState,
          parts = flyParts,
          connections = emptyList(),
          components = emptyList(),
          dtSec = 0.05f,
          pulleyConnections = flyPulleys,
          controlMode = com.example.circuit.model.VehicleControlMode.PRE_HARDMODE,
          activeKeybindGroupKeys = setOf(motorKey),
        )
    }
    val chargedEnergy = flyState.flywheelEnergy["fly85"] ?: 0f
    val chargedAngle = flyState.flywheelAnglesRad["fly85"] ?: 0f
    assertTrue("Flywheel must charge kinetic energy when driven ($chargedEnergy)", chargedEnergy > 30f)
    assertTrue("Flywheel must spin smoothly while receiving rotation ($chargedAngle)", kotlin.math.abs(chargedAngle) > 0.1f)

    // Cut motor input: flywheel continues spinning & fades small by small for 1 second
    var coastAngleDelta = 0f
    var prevCoastAngle = chargedAngle
    repeat(20) {
      flyState =
        com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(
          state = flyState,
          parts = flyParts,
          connections = emptyList(),
          components = emptyList(),
          dtSec = 0.05f,
          pulleyConnections = flyPulleys,
          controlMode = com.example.circuit.model.VehicleControlMode.PRE_HARDMODE,
          activeKeybindGroupKeys = emptySet(),
        )
      val curA = flyState.flywheelAnglesRad["fly85"] ?: prevCoastAngle
      var d = curA - prevCoastAngle
      if (d < -kotlin.math.PI.toFloat()) d += (2.0 * kotlin.math.PI).toFloat()
      coastAngleDelta += kotlin.math.abs(d)
      prevCoastAngle = curA
    }
    val after1sEnergy = flyState.flywheelEnergy["fly85"] ?: 0f
    assertTrue("Flywheel must keep spinning after motor cutoff (delta=$coastAngleDelta)", coastAngleDelta > 1.0f)
    assertTrue("Flywheel must fade slowly small-by-small ($after1sEnergy / $chargedEnergy)", after1sEnergy in (chargedEnergy * 0.72f)..(chargedEnergy * 0.99f))
    assertTrue("Flywheel continues supplying downstream rotational force while decaying", (flyState.rotationalSupplyByPart["wh85"] ?: 0f) > 5f)

    // Run until fully consumed (note: stepVehicle clamps each step dtSec to 0.05f max)
    repeat(500) {
      flyState =
        com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(
          state = flyState,
          parts = flyParts,
          connections = emptyList(),
          components = emptyList(),
          dtSec = 0.05f,
          pulleyConnections = flyPulleys,
          controlMode = com.example.circuit.model.VehicleControlMode.PRE_HARDMODE,
          activeKeybindGroupKeys = emptySet(),
        )
    }
    assertEquals("Flywheel energy eventually drains to zero when consumed", 0f, flyState.flywheelEnergy["fly85"] ?: -1f, 0.01f)

    // 3. Propeller spin angle advances under power and coasts smoothly when released
    val prop = com.example.circuit.model.VehiclePart(id = "prp85", type = com.example.circuit.model.VehiclePartType.PROPELLER, gridX = 0f, gridY = 0f, propellerThrustPreset = 80f, propellerPowerPreset = 100f)
    val propKey = com.example.circuit.model.buildKeybindGroups(listOf(prop), com.example.circuit.model.VehicleControlMode.EASY).first { it.role == com.example.circuit.model.KeybindActionRole.PROPELLER_A }.groupKey
    var propState = com.example.circuit.model.GroundsPhysicsState(vehicleY = 5f)
    repeat(10) {
      propState =
        com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(
          state = propState,
          parts = listOf(prop),
          connections = emptyList(),
          components = emptyList(),
          dtSec = 0.04f,
          controlMode = com.example.circuit.model.VehicleControlMode.EASY,
          activeKeybindGroupKeys = setOf(propKey),
        )
    }
    val peakPropVel = propState.bodies.first().propellerAngularVel["prp85"] ?: 0f
    assertTrue("Driven propeller must spin fast ($peakPropVel)", peakPropVel > 8f)
    assertTrue("Driven propeller must advance propellerAnglesRad", kotlin.math.abs(propState.propellerAnglesRad["prp85"] ?: 0f) > 0.1f)
    repeat(12) {
      propState =
        com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(
          state = propState,
          parts = listOf(prop),
          connections = emptyList(),
          components = emptyList(),
          dtSec = 0.04f,
          controlMode = com.example.circuit.model.VehicleControlMode.EASY,
          activeKeybindGroupKeys = emptySet(),
        )
    }
    val coastPropVel = propState.bodies.first().propellerAngularVel["prp85"] ?: -1f
    assertTrue("Idle propeller smoothly coasts down ($coastPropVel < $peakPropVel)", coastPropVel >= 0f && coastPropVel < peakPropVel)
  }

  @Test
  fun v2_9_tracks_pipe_pressure_depth_durability_enclosed_and_tnt() {
    // 1. Tracks drive properly on flat ground (roller contact fix)
    val trackBody = com.example.circuit.model.VehiclePart(id = "tb9", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 0f, gridY = -1f, width = 3f, height = 1f)
    val tracks = com.example.circuit.model.VehiclePart(id = "trk9", type = com.example.circuit.model.VehiclePartType.TRACKS, gridX = 0f, gridY = 0f, width = 3f, height = 1f, wheelMaxSpeedPreset = 60f, wheelTorquePreset = 90f)
    val trackFwdKey = com.example.circuit.model.buildKeybindGroups(listOf(trackBody, tracks), com.example.circuit.model.VehicleControlMode.EASY)
      .first { it.role == com.example.circuit.model.KeybindActionRole.TRACK_FORWARD }.groupKey
    var trkState = com.example.circuit.model.GroundsPhysicsState(vehicleX = 0f, vehicleY = 2f)
    repeat(30) {
      trkState =
        com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(
          state = trkState,
          parts = listOf(trackBody, tracks),
          connections = emptyList(),
          components = emptyList(),
          dtSec = 0.04f,
          controlMode = com.example.circuit.model.VehicleControlMode.EASY,
          activeKeybindGroupKeys = setOf(trackFwdKey),
        )
    }
    assertTrue("Tracks must drive forward smoothly (vx=${trkState.vx}, x=${trkState.vehicleX})", trkState.vehicleX > 0.4f && trkState.vx > 0.1f)

    // 2. Pipe validation rejects non-gas parts & accepts Air Pump -> Tank -> Valve -> Piston
    val blk = com.example.circuit.model.VehiclePart(id = "blk9", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 0f, gridY = 0f)
    val pump = com.example.circuit.model.VehiclePart(id = "pmp9", type = com.example.circuit.model.VehiclePartType.AIR_PUMP, gridX = 1f, gridY = 0f)
    val bag = com.example.circuit.model.VehiclePart(id = "bag9", type = com.example.circuit.model.VehiclePartType.AIR_BAG, gridX = 2f, gridY = 0f)
    val tank = com.example.circuit.model.VehiclePart(id = "tnk9", type = com.example.circuit.model.VehiclePartType.AIR_TANK, gridX = 3f, gridY = 0f)
    val valve = com.example.circuit.model.VehiclePart(id = "vlv9", type = com.example.circuit.model.VehiclePartType.VALVE, gridX = 4f, gridY = 0f, valveOpen = true)
    val piston = com.example.circuit.model.VehiclePart(id = "pst9", type = com.example.circuit.model.VehiclePartType.PNEUMATIC_PISTON, gridX = 5f, gridY = 0f, pistonTargetHeight = 3f)
    assertTrue(com.example.circuit.model.validatePipeConnection(pump, blk, emptyList()) is com.example.circuit.model.PipePairResult.Invalid)
    assertTrue(com.example.circuit.model.validatePipeConnection(pump, tank, emptyList()) is com.example.circuit.model.PipePairResult.Valid)
    assertTrue(com.example.circuit.model.validatePipeConnection(tank, valve, emptyList()) is com.example.circuit.model.PipePairResult.Valid)
    assertTrue(com.example.circuit.model.validatePipeConnection(valve, piston, emptyList()) is com.example.circuit.model.PipePairResult.Valid)

    // Capacity scaling: Air Bag = 50/area, Air Tank = 500/area
    assertEquals(50f, bag.airCapacity, 0.01f)
    assertEquals(200f, bag.copy(width = 2f, height = 2f).airCapacity, 0.01f)
    assertEquals(500f, tank.airCapacity, 0.01f)
    assertEquals(2000f, tank.copy(width = 2f, height = 2f).airCapacity, 0.01f)

    // 3. Controllable = false removes keybinds from buildKeybindGroups; TNT is never controllable
    val wheelNoCtrl = com.example.circuit.model.VehiclePart(id = "wn", type = com.example.circuit.model.VehiclePartType.WHEEL_2X2, gridX = 0f, gridY = 0f, isControllable = false)
    val tnt = com.example.circuit.model.VehiclePart(id = "tnt9", type = com.example.circuit.model.VehiclePartType.TNT, gridX = 0f, gridY = 0f, tntForce = 900f, tntRange = 8f, tntPower = 200f, isControllable = true)
    assertFalse(tnt.hasKeybindSupport)
    assertTrue(com.example.circuit.model.buildKeybindGroups(listOf(wheelNoCtrl, tnt), com.example.circuit.model.VehicleControlMode.EASY).isEmpty())

    // 4. Air Pump + Tank + Valve + Piston + Pressure Meter in Pre-Hardmode
    val meter = com.example.circuit.model.VehiclePart(id = "mtr9", type = com.example.circuit.model.VehiclePartType.PRESSURE_METER, gridX = 6f, gridY = 0f, pressureMeterTargetId = "tnk9")
    val pipes =
      listOf(
        com.example.circuit.model.PipeConnection(id = "pp1", fromPartId = "pmp9", toPartId = "tnk9"),
        com.example.circuit.model.PipeConnection(id = "pp2", fromPartId = "tnk9", toPartId = "vlv9"),
        com.example.circuit.model.PipeConnection(id = "pp3", fromPartId = "vlv9", toPartId = "pst9"),
      )
    val pParts = listOf(pump, tank, valve, piston, meter)
    val pushKey = com.example.circuit.model.buildKeybindGroups(pParts, com.example.circuit.model.VehicleControlMode.PRE_HARDMODE)
      .first { it.role == com.example.circuit.model.KeybindActionRole.PISTON_PUSH }.groupKey
    var pState = com.example.circuit.model.GroundsPhysicsState(vehicleY = 5f)
    repeat(40) {
      pState =
        com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(
          state = pState,
          parts = pParts,
          connections = emptyList(),
          components = emptyList(),
          dtSec = 0.05f,
          pipeConnections = pipes,
          controlMode = com.example.circuit.model.VehicleControlMode.PRE_HARDMODE,
          activeKeybindGroupKeys = setOf(pushKey),
        )
    }
    assertTrue("Air Tank stores air from Air Pump (${pState.partAirStored["tnk9"]})", (pState.partAirStored["tnk9"] ?: 0f) > 0f)
    assertTrue("Pressure Meter reads live PSU (${pState.partPressurePsu["mtr9"]})", (pState.partPressurePsu["mtr9"] ?: 0f) > 0f)
    assertTrue("Pneumatic Piston extends when pushed with air (${pState.pistonExtensions["pst9"]})", (pState.pistonExtensions["pst9"] ?: 0f) > 0.2f)

    // 5. Enclosed vehicle flood-fill detection
    val ring =
      listOf(
        com.example.circuit.model.VehiclePart(id = "r1", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 0f, gridY = 0f, width = 3f, height = 1f),
        com.example.circuit.model.VehiclePart(id = "r2", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 0f, gridY = 2f, width = 3f, height = 1f),
        com.example.circuit.model.VehiclePart(id = "r3", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 0f, gridY = 1f, width = 1f, height = 1f),
        com.example.circuit.model.VehiclePart(id = "r4", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 2f, gridY = 1f, width = 1f, height = 1f),
      )
    val spaces = com.example.circuit.engine.physics.PressureEnclosedSolver.detectEnclosedSpaces(ring)
    assertEquals("3x3 hollow box must detect 1 airtight enclosed cavity", 1, spaces.size)
    assertEquals(1f, spaces.first().volume, 0.01f)

    // 6. Ocean depth pressure & darkness attenuation
    assertTrue(com.example.circuit.engine.physics.GroundsTerrain.waterPressurePsuAt(worldY = -40f) > 50f)
    assertTrue(com.example.circuit.engine.physics.GroundsTerrain.waterLightFactorAt(worldY = -55f) < 0.05f)
    assertEquals(1f, com.example.circuit.engine.physics.GroundsTerrain.waterLightFactorAt(worldY = 2f), 0.001f)

    // 7. Spring Loaded unloads 1->2 blocks and flings nearby objects
    val spring = com.example.circuit.model.VehiclePart(id = "spr9", type = com.example.circuit.model.VehiclePartType.SPRING_LOADED, gridX = 0f, gridY = 0f)
    val sprKey = com.example.circuit.model.buildKeybindGroups(listOf(spring), com.example.circuit.model.VehicleControlMode.EASY)
      .first { it.role == com.example.circuit.model.KeybindActionRole.SPRING_UNLOAD }.groupKey
    val sprState =
      com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(
        state = com.example.circuit.model.GroundsPhysicsState(vehicleY = 5f),
        parts = listOf(spring),
        connections = emptyList(),
        components = emptyList(),
        dtSec = 0.05f,
        controlMode = com.example.circuit.model.VehicleControlMode.EASY,
        activeKeybindGroupKeys = setOf(sprKey),
      )
    assertTrue("Spring Loaded unloads on key", "spr9" in sprState.springUnloadedIds)
    assertTrue("Spring Loaded extension grows > 0", (sprState.springExtensions["spr9"] ?: 0f) > 0f)

    // 8. TNT explodes when subjected to high hydrostatic pressure deep underwater
    val deepTntState =
      com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(
        state = com.example.circuit.model.GroundsPhysicsState(vehicleY = -65f, layer = com.example.circuit.model.GroundsLayer.SEA),
        parts = listOf(tnt),
        connections = emptyList(),
        components = emptyList(),
        dtSec = 0.05f,
        layer = com.example.circuit.model.GroundsLayer.SEA,
      )
    assertTrue("TNT detonates under extreme hydrostatic depth pressure", "tnt9" in deepTntState.explodedTntIds)
    assertTrue("TNT detonation records blast event", deepTntState.blastEvents.isNotEmpty())

    // 9. Save Codec V2.9 round-trip for Pipes + new part configs
    val saveSnap =
      SavedCircuitSnapshot(
        appVersion = CircuitSaveCodec.CURRENT_APP_VERSION,
        components = emptyList(),
        wires = emptyList(),
        vehicleParts = listOf(pump, tank, bag, valve, piston, spring, tnt, meter, wheelNoCtrl),
        vehiclePipes = pipes,
        controlMode = com.example.circuit.model.VehicleControlMode.PRE_HARDMODE,
      )
    val dec = CircuitSaveCodec.decode(CircuitSaveCodec.encode(saveSnap, "V2.9 Test")).getOrThrow()
    assertEquals("3.07", dec.appVersion)
    assertEquals(3, dec.vehiclePipes.size)
    assertFalse(dec.vehicleParts.first { it.id == "wn" }.isControllable)
    assertEquals(900f, dec.vehicleParts.first { it.id == "tnt9" }.tntForce, 0.01f)
    assertEquals("tnk9", dec.vehicleParts.first { it.id == "mtr9" }.pressureMeterTargetId)
  }

  @Test
  fun v2_95_advertisement_settings_and_slides() {
    assertEquals("3.07", CircuitSaveCodec.CURRENT_APP_VERSION)
    assertEquals(7, com.example.circuit.ui.AdvertisementConfig.TOTAL_SLIDES)
    assertEquals(7, com.example.circuit.ui.AdvertisementConfig.READY_SLIDES)

    val state = com.example.circuit.viewmodel.CircuitUiState()
    assertFalse(state.isAdvertisementOpen)
    assertTrue(state.copy(isAdvertisementOpen = true).isAdvertisementOpen)

    val latest = com.example.circuit.data.UpdateLogsRepository.versions.first { it.isPresent }
    assertEquals("3.07", latest.version)
    assertTrue(com.example.circuit.data.UpdateLogsRepository.versions.any { it.version == "2.95" && it.title == "Advertisement" && !it.isPresent })
  }

  @Test
  fun v3_0_strict_welding_piston_airless_resting_stability_and_rotation() {
    // 1. Strict V3.0 Weld-tool rules:
    // - Non-welded part touching an explicitly welded top child (or host top) is EXCLUDED from the weld group
    // - Explicitly welded chain IS included
    val base = com.example.circuit.model.VehiclePart(id = "base3", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 0f, gridY = 2f)
    val piston = com.example.circuit.model.VehiclePart(id = "pst3", type = com.example.circuit.model.VehiclePartType.PNEUMATIC_PISTON, gridX = 0f, gridY = 1f, rotationSteps = 0, pistonTargetHeight = 2f)
    val topPlate = com.example.circuit.model.VehiclePart(id = "top3", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 0f, gridY = 0f)
    val chainTop = com.example.circuit.model.VehiclePart(id = "chn3", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 1f, gridY = 0f)
    val bystanderTouching = com.example.circuit.model.VehiclePart(id = "bys3", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = -1f, gridY = 0f)
    val strictWelds =
      listOf(
        com.example.circuit.model.VehicleWeld(partAId = "base3", partBId = "pst3"),
        com.example.circuit.model.VehicleWeld(partAId = "pst3", partBId = "top3"),
        com.example.circuit.model.VehicleWeld(partAId = "top3", partBId = "chn3"),
      )
    val strictClusters =
      com.example.circuit.engine.GroundsPhysicsEngine.clusterParts(
        listOf(base, piston, topPlate, chainTop, bystanderTouching),
        strictWelds,
      )
    assertEquals("Touching non-welded bystander must NOT be pulled into explicit weld group", 2, strictClusters.size)
    val weldCluster = strictClusters.first { it.isWeldToolGroup }
    assertTrue("pst3" in weldCluster.parts.map { it.id })
    assertTrue("bys3" !in weldCluster.parts.map { it.id })
    val pstMeta = weldCluster.pistonGroups.first()
    assertTrue("top3" in pstMeta.controlledPartIds)
    assertTrue("chn3" in pstMeta.controlledPartIds)
    assertTrue("base3" !in pstMeta.controlledPartIds)

    // 2. Manual weld rule helper: touching vs far apart
    assertTrue(com.example.circuit.engine.physics.VehicleHitboxes.partsSpatiallyTouch(piston, topPlate))
    assertFalse(
      com.example.circuit.engine.physics.VehicleHitboxes.partsSpatiallyTouch(
        piston,
        topPlate.copy(gridX = 10f, gridY = 10f),
      ),
    )

    // 3. Pneumatic Piston does NOT need Air in Easy (keybind) and Normal/STANDARD (Logics wire) modes
    val pushKey = com.example.circuit.model.buildKeybindGroups(listOf(piston), com.example.circuit.model.VehicleControlMode.EASY)
      .first { it.role == com.example.circuit.model.KeybindActionRole.PISTON_PUSH }.groupKey
    val pushConst =
      CircuitComponent(
        id = "push_const",
        type = ComponentType.CONSTANT,
        gridX = 0,
        gridY = 0,
        runtime = ComponentRuntime(outputs = mapOf("out" to SignalValue.BoolVal(true))),
      )
    val pushWire =
      com.example.circuit.model.VehicleConnection(
        id = "vc_push",
        direction = com.example.circuit.model.VehicleConnectionDirection.LOGICS_TO_VEHICLE,
        fromComponentId = "push_const",
        fromPortId = "out",
        toVehiclePartId = "pst3",
        toInputId = "push",
      )
    for (mode in listOf(com.example.circuit.model.VehicleControlMode.EASY, com.example.circuit.model.VehicleControlMode.STANDARD)) {
      var st = com.example.circuit.model.GroundsPhysicsState(vehicleY = 2f)
      val useWire = mode == com.example.circuit.model.VehicleControlMode.STANDARD
      repeat(18) {
        st =
          com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(
            state = st,
            parts = listOf(base, piston, topPlate, chainTop),
            welds = strictWelds,
            connections = if (useWire) listOf(pushWire) else emptyList(),
            components = if (useWire) listOf(pushConst) else emptyList(),
            dtSec = 0.04f,
            controlMode = mode,
            activeKeybindGroupKeys = if (useWire) emptySet() else setOf(pushKey),
          )
      }
      assertTrue(
        "Piston must extend without air in $mode mode (ext=${st.pistonExtensions["pst3"]})",
        (st.pistonExtensions["pst3"] ?: 0f) > 0.3f,
      )
    }

    // 4. Resting flat block stability: zero random rotation & zero leftward creep over 60 ticks
    val restBlock = com.example.circuit.model.VehiclePart(id = "rb3", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 0f, gridY = 0f, width = 2f, height = 1f)
    val restClusters = com.example.circuit.engine.GroundsPhysicsEngine.clusterParts(listOf(restBlock))
    var restState = com.example.circuit.model.GroundsPhysicsState(vehicleX = 0f, vehicleY = 0f)
    repeat(60) {
      restState =
        com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(
          state = restState,
          parts = listOf(restBlock),
          connections = emptyList(),
          components = emptyList(),
          dtSec = 0.03f,
          cachedClusters = restClusters,
        )
    }
    assertEquals("Resting flat block must not rotate randomly", 0f, restState.angleRad, 0.02f)
    assertEquals("Resting flat block must not creep left randomly", 0f, restState.vehicleX, 0.02f)

    // 5. Spring Loaded & Separator rotation directions match all 4 steps
    val dirRight = com.example.circuit.engine.physics.VehicleHitboxes.partTopDirectionGridDeg(90f)
    val dirDown = com.example.circuit.engine.physics.VehicleHitboxes.partTopDirectionGridDeg(180f)
    assertEquals(1f, dirRight.x, 0.01f)
    assertEquals(0f, dirRight.y, 0.01f)
    assertEquals(0f, dirDown.x, 0.01f)
    assertEquals(1f, dirDown.y, 0.01f)

    // 6. All 7 Advertisement slides are active
    assertEquals(7, com.example.circuit.ui.AdvertisementConfig.READY_SLIDES)
  }

  @Test
  fun v3_05_sync_pressure_controls_stability_and_color_logic() {
    // 1. Shutoff Valve rename & Servo keybindability
    assertEquals("Shutoff Valve", com.example.circuit.model.VehiclePartType.VALVE.displayName)
    assertTrue(com.example.circuit.model.VehiclePartType.SERVO.isKeybindable)

    // 2. RPM Governor caps high speed while passing lower speed unchanged + Tachometer reports live RPM
    val motor =
      com.example.circuit.model.VehiclePart(
        id = "m35",
        type = com.example.circuit.model.VehiclePartType.ELECTRICAL_MOTOR,
        gridX = 0f,
        gridY = 0f,
        motorForce = 100f,
      )
    val gov =
      com.example.circuit.model.VehiclePart(
        id = "g35",
        type = com.example.circuit.model.VehiclePartType.RPM_GOVERNOR,
        gridX = 1f,
        gridY = 0f,
        governorTargetRpm = 45f,
      )
    val flywheel =
      com.example.circuit.model.VehiclePart(
        id = "fw35",
        type = com.example.circuit.model.VehiclePartType.FLYWHEEL,
        gridX = 2f,
        gridY = 0f,
      )
    val wheel =
      com.example.circuit.model.VehiclePart(
        id = "w35",
        type = com.example.circuit.model.VehiclePartType.WHEEL_2X2,
        gridX = 3f,
        gridY = 0f,
      )
    val tach =
      com.example.circuit.model.VehiclePart(
        id = "t35",
        type = com.example.circuit.model.VehiclePartType.TACHOMETER,
        gridX = 4f,
        gridY = 0f,
        tachometerTargetId = "w35",
      )
    val rotParts = listOf(motor, gov, flywheel, wheel, tach)
    val pulleys =
      listOf(
        com.example.circuit.model.PulleyConnection(fromPartId = "m35", toPartId = "g35"),
        com.example.circuit.model.PulleyConnection(fromPartId = "g35", toPartId = "fw35"),
        com.example.circuit.model.PulleyConnection(fromPartId = "fw35", toPartId = "w35"),
      )
    val rotClusters = com.example.circuit.engine.GroundsPhysicsEngine.clusterParts(rotParts)
    val motorKey = com.example.circuit.model.makeKeybindGroupKey(motor.type, motor.motorKeybind)
    var rotState = com.example.circuit.model.GroundsPhysicsState(vehicleX = 0f, vehicleY = 0f)
    repeat(30) {
      rotState =
        com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(
          state = rotState,
          parts = rotParts,
          connections = emptyList(),
          components = emptyList(),
          dtSec = 0.05f,
          cachedClusters = rotClusters,
          pulleyConnections = pulleys,
          controlMode = com.example.circuit.model.VehicleControlMode.PRE_HARDMODE,
          activeKeybindGroupKeys = setOf(motorKey),
        )
    }
    val wheelRpm = rotState.rotationalRpmByPart["w35"] ?: 0f
    val fwRpm = rotState.rotationalRpmByPart["fw35"] ?: 0f
    assertTrue("Governor must cap RPM at ~45 (got $wheelRpm)", wheelRpm in 40f..46f)
    assertEquals("Flywheel and consumer RPM stay synchronized", fwRpm, wheelRpm, 1.5f)
    val tachConn =
      com.example.circuit.model.VehicleConnection(
        id = "tc35",
        direction = com.example.circuit.model.VehicleConnectionDirection.VEHICLE_TO_LOGICS,
        fromVehiclePartId = "t35",
        fromTelemetryId = com.example.circuit.model.VehicleTelemetrySource.TACHOMETER_RPM.id,
        toComponentId = "log",
        toPortId = "in",
      )
    val tachVal =
      com.example.circuit.engine.GroundsPhysicsEngine.resolveVehicleTelemetrySignal(
        conn = tachConn,
        state = rotState,
        parts = rotParts,
        connections = listOf(tachConn),
        componentsById = emptyMap(),
      )
    assertTrue("Tachometer reports live RPM numeral (got $tachVal)", tachVal is SignalValue.NumberVal && tachVal.value in 40.0..46.0)

    // Verify Flywheel drains slowly when motor turns off
    val preCoastRpm = rotState.rotationalRpmByPart["fw35"] ?: 0f
    repeat(10) {
      rotState =
        com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(
          state = rotState,
          parts = rotParts,
          connections = emptyList(),
          components = emptyList(),
          dtSec = 0.05f,
          cachedClusters = rotClusters,
          pulleyConnections = pulleys,
          controlMode = com.example.circuit.model.VehicleControlMode.PRE_HARDMODE,
          activeKeybindGroupKeys = emptySet(),
        )
    }
    val postCoastRpm = rotState.rotationalRpmByPart["fw35"] ?: 0f
    assertTrue("Flywheel drains gradually ($preCoastRpm -> $postCoastRpm)", postCoastRpm > 0f && postCoastRpm < preCoastRpm)

    // 3. Pressure: Relief Valve auto-opens above PSU limit, Gas Output vents instantaneously & generates thrust
    val tank =
      com.example.circuit.model.VehiclePart(
        id = "tnk35",
        type = com.example.circuit.model.VehiclePartType.AIR_TANK,
        gridX = 0f,
        gridY = 0f,
      )
    val relief =
      com.example.circuit.model.VehiclePart(
        id = "rv35",
        type = com.example.circuit.model.VehiclePartType.RELIEF_VALVE,
        gridX = 1f,
        gridY = 0f,
        reliefPsuLimit = 40f,
      )
    val restrictor =
      com.example.circuit.model.VehiclePart(
        id = "fr35",
        type = com.example.circuit.model.VehiclePartType.FLOW_RESTRICTOR,
        gridX = 2f,
        gridY = 0f,
        flowPercent = 100f,
      )
    val gasOut =
      com.example.circuit.model.VehiclePart(
        id = "go35",
        type = com.example.circuit.model.VehiclePartType.GAS_OUTPUT,
        gridX = 3f,
        gridY = 0f,
      )
    val pressureParts = listOf(tank, relief, restrictor, gasOut)
    val gasPipes =
      listOf(
        com.example.circuit.model.PipeConnection(fromPartId = "tnk35", toPartId = "rv35"),
        com.example.circuit.model.PipeConnection(fromPartId = "tnk35", toPartId = "fr35"),
        com.example.circuit.model.PipeConnection(fromPartId = "fr35", toPartId = "go35"),
      )
    val gasRes =
      com.example.circuit.engine.physics.PressureEnclosedSolver.stepGasAndDepth(
        parts = pressureParts,
        pipes = gasPipes,
        layer = com.example.circuit.model.GroundsLayer.INGROUNDS,
        controlMode = com.example.circuit.model.VehicleControlMode.PRE_HARDMODE,
        vehicleWorldY = 0f,
        dtSec = 0.05f,
        currentAir = mapOf("tnk35" to 400f),
        brokenPartIds = emptySet(),
        valveOpenByPart = emptyMap(),
        pistonRequestedIds = emptySet(),
        pistonAttachedWeights = emptyMap(),
        previousEnclosedSpaces = emptyList(),
        rotationalSupplyByPart = emptyMap(),
        flowPercentInput = mapOf("fr35" to 100f),
        gasOutputRequestedIds = setOf("go35"),
      )
    assertTrue("Relief Valve auto-opens above 40 PSU", gasRes.reliefValveOpenByPart["rv35"] == true)
    assertTrue("Gas Output produces thrust when venting", (gasRes.gasOutputThrustByPart["go35"] ?: 0f) > 5f)
    assertTrue("Gas released instantaneously on vent", (gasRes.partAirStored["tnk35"] ?: 400f) < 400f)

    // 4. Air-drop stability: flat block falling from air lands with zero spin and grounded flat angle
    val dropBlock =
      com.example.circuit.model.VehiclePart(
        id = "db35",
        type = com.example.circuit.model.VehiclePartType.BLOCK_1X1,
        gridX = 0f,
        gridY = 0f,
        width = 2f,
        height = 1f,
      )
    val dropClusters = com.example.circuit.engine.GroundsPhysicsEngine.clusterParts(listOf(dropBlock))
    var dropState = com.example.circuit.model.GroundsPhysicsState(vehicleX = 0f, vehicleY = 6f)
    repeat(120) {
      dropState =
        com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(
          state = dropState,
          parts = listOf(dropBlock),
          connections = emptyList(),
          components = emptyList(),
          dtSec = 0.03f,
          cachedClusters = dropClusters,
        )
    }
    assertEquals("Air-dropped flat block must land flat with 0 rotation", 0f, dropState.angleRad, 0.015f)
    val angConn =
      com.example.circuit.model.VehicleConnection(
        id = "ac35",
        direction = com.example.circuit.model.VehicleConnectionDirection.VEHICLE_TO_LOGICS,
        fromVehiclePartId = "db35",
        fromTelemetryId = com.example.circuit.model.VehicleTelemetrySource.VEHICLE_ANGLE.id,
        toComponentId = "log",
        toPortId = "in",
      )
    val angDegTel =
      com.example.circuit.engine.GroundsPhysicsEngine.resolveVehicleTelemetrySignal(
        conn = angConn,
        state = dropState,
        parts = listOf(dropBlock),
        connections = listOf(angConn),
        componentsById = emptyMap(),
      )
    assertEquals("Grounded angle telemetry stays clean 0.0°", SignalValue.NumberVal(0.0), angDegTel)

    // 5. Color Mixer & Hex Parser (String vs Numeral mode)
    val srcA =
      CircuitComponent(
        id = "ca35",
        type = ComponentType.CONSTANT,
        gridX = 0,
        gridY = 0,
        config = ComponentConfig(constantMode = ConstantMode.HEX_COLOR, constantHexColor = "#FF0000"),
      )
    val srcB =
      CircuitComponent(
        id = "cb35",
        type = ComponentType.CONSTANT,
        gridX = 0,
        gridY = 2,
        config = ComponentConfig(constantMode = ConstantMode.HEX_COLOR, constantHexColor = "#0000FF"),
      )
    val mixer = CircuitComponent(id = "mx35", type = ComponentType.COLOR_MIXER, gridX = 3, gridY = 0)
    val parserHex = CircuitComponent(id = "ph35", type = ComponentType.HEX_PARSER, gridX = 6, gridY = 0, config = ComponentConfig(hexParserAsNumeral = false))
    val parserNum = CircuitComponent(id = "pn35", type = ComponentType.HEX_PARSER, gridX = 6, gridY = 3, config = ComponentConfig(hexParserAsNumeral = true))
    val colorWires =
      listOf(
        Wire("w1", "ca35", "out", "mx35", "a"),
        Wire("w2", "cb35", "out", "mx35", "b"),
        Wire("w3", "mx35", "hex", "ph35", "in"),
        Wire("w4", "mx35", "hex", "pn35", "in"),
      )
    val colorRes = CircuitSimulator.step(listOf(srcA, srcB, mixer, parserHex, parserNum), colorWires, 100L)
    val mixOut = colorRes.first { it.id == "mx35" }
    assertEquals(SignalValue.HexColorVal("#800080"), mixOut.runtime.outputs["hex"])
    assertEquals(SignalValue.RgbVal(128, 0, 128), mixOut.runtime.outputs["color"])
    val phOut = colorRes.first { it.id == "ph35" }
    assertEquals(SignalValue.StringVal("80"), phOut.runtime.outputs["r"])
    assertEquals(SignalValue.StringVal("00"), phOut.runtime.outputs["g"])
    assertEquals(SignalValue.StringVal("80"), phOut.runtime.outputs["b"])
    val pnOut = colorRes.first { it.id == "pn35" }
    assertEquals(SignalValue.NumberVal(128.0), pnOut.runtime.outputs["r"])
    assertEquals(SignalValue.NumberVal(0.0), pnOut.runtime.outputs["g"])
    assertEquals(SignalValue.NumberVal(128.0), pnOut.runtime.outputs["b"])

    // 6. Save Codec V3.05 round-trip preserves all new configs
    val snap35 =
      SavedCircuitSnapshot(
        appVersion = CircuitSaveCodec.CURRENT_APP_VERSION,
        components = listOf(parserNum),
        wires = emptyList(),
        vehicleParts = listOf(tank, relief, restrictor, gasOut, gov, tach),
        vehiclePipes = gasPipes,
      )
    val dec35 = CircuitSaveCodec.decode(CircuitSaveCodec.encode(snap35, "V3.05 Test")).getOrThrow()
    assertEquals("3.07", dec35.appVersion)
    assertEquals(40f, dec35.vehicleParts.first { it.id == "rv35" }.reliefPsuLimit, 0.01f)
    assertEquals(100f, dec35.vehicleParts.first { it.id == "fr35" }.flowPercent, 0.01f)
    assertEquals(45f, dec35.vehicleParts.first { it.id == "g35" }.governorTargetRpm, 0.01f)
    assertEquals("w35", dec35.vehicleParts.first { it.id == "t35" }.tachometerTargetId)
    assertTrue(dec35.components.first { it.id == "pn35" }.config.hexParserAsNumeral)
  }

  @Test
  fun v3_06_side_welding_gas_output_rotation_sync_tracks_and_mass() {
    // 1. Side/bottom welding: functional parts touching the SIDE/BOTTOM of a top-actuated host
    //    auto-weld to the host vehicle body while top-face bystander stays strictly excluded
    val base = com.example.circuit.model.VehiclePart(id = "base36", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 0f, gridY = 2f)
    val servo = com.example.circuit.model.VehiclePart(id = "srv36", type = com.example.circuit.model.VehiclePartType.SERVO, gridX = 0f, gridY = 1f, rotationSteps = 0)
    val topPlate = com.example.circuit.model.VehiclePart(id = "top36", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 0f, gridY = 0f)
    val sideIonex = com.example.circuit.model.VehiclePart(id = "ion36", type = com.example.circuit.model.VehiclePartType.IONEX, gridX = 1f, gridY = 1f)
    val sideWheel = com.example.circuit.model.VehiclePart(id = "whl36", type = com.example.circuit.model.VehiclePartType.WHEEL_2X2, gridX = -2f, gridY = 1f)
    val topBystander = com.example.circuit.model.VehiclePart(id = "bys36", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = -1f, gridY = 0f)
    val welds =
      listOf(
        com.example.circuit.model.VehicleWeld(partAId = "base36", partBId = "srv36"),
        com.example.circuit.model.VehicleWeld(partAId = "srv36", partBId = "top36"),
      )
    val clusters =
      com.example.circuit.engine.GroundsPhysicsEngine.clusterParts(
        listOf(base, servo, topPlate, sideIonex, sideWheel, topBystander),
        welds,
      )
    val mainCluster = clusters.first { it.isWeldToolGroup }
    val mainIds = mainCluster.parts.map { it.id }.toSet()
    assertTrue("Side Ionex must weld to host vehicle body", "ion36" in mainIds)
    assertTrue("Side Wheel must weld to host vehicle body", "whl36" in mainIds)
    assertTrue("Top bystander must stay excluded", "bys36" !in mainIds)
    val srvMeta = mainCluster.servoGroups.first()
    assertTrue("top36" in srvMeta.controlledPartIds)
    assertTrue("Side Ionex must NOT be top-controlled", "ion36" !in srvMeta.controlledPartIds)
    assertTrue("Side Wheel must NOT be top-controlled", "whl36" !in srvMeta.controlledPartIds)

    // 2. Gas Output: no control keybind, no keybind group, constantly vents incoming gas pressure
    val gasOut =
      com.example.circuit.model.VehiclePart(
        id = "go36",
        type = com.example.circuit.model.VehiclePartType.GAS_OUTPUT,
        gridX = 2f,
        gridY = 0f,
      )
    val tank =
      com.example.circuit.model.VehiclePart(
        id = "tnk36",
        type = com.example.circuit.model.VehiclePartType.AIR_TANK,
        gridX = 0f,
        gridY = 0f,
      )
    assertFalse("GAS_OUTPUT must not be keybindable", gasOut.type.isKeybindable)
    assertFalse("GAS_OUTPUT must not have keybind support", gasOut.hasKeybindSupport)
    assertTrue(
      "GAS_OUTPUT must generate zero keybind groups",
      com.example.circuit.model.buildKeybindGroups(listOf(gasOut)).isEmpty(),
    )
    val gasPipe = listOf(com.example.circuit.model.PipeConnection(fromPartId = "tnk36", toPartId = "go36"))
    val gasState =
      com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(
        state =
          com.example.circuit.model.GroundsPhysicsState(
            partAirStored = mapOf("tnk36" to 400f),
          ),
        parts = listOf(tank, gasOut),
        connections = emptyList(),
        components = emptyList(),
        dtSec = 0.05f,
        pipeConnections = gasPipe,
        controlMode = com.example.circuit.model.VehicleControlMode.PRE_HARDMODE,
        activeKeybindGroupKeys = emptySet(),
      )
    assertTrue(
      "Gas Output constantly vents incoming gas with no keybind pressed",
      (gasState.gasOutputActiveThrust["go36"] ?: 0f) > 5f,
    )
    assertTrue(
      "Tank air drains automatically when connected to Gas Output",
      (gasState.partAirStored["tnk36"] ?: 400f) < 400f,
    )

    // 3. Rotation sync: faster motor RPM produces proportionally faster driven wheel speed
    fun runWithMotorForce(motorForce: Float): Float {
      val motor =
        com.example.circuit.model.VehiclePart(
          id = "mtr36",
          type = com.example.circuit.model.VehiclePartType.ELECTRICAL_MOTOR,
          gridX = 0f,
          gridY = 0f,
          motorForce = motorForce,
          isControllable = false,
        )
      val wheel =
        com.example.circuit.model.VehiclePart(
          id = "wh36",
          type = com.example.circuit.model.VehiclePartType.WHEEL_2X2,
          gridX = 2f,
          gridY = 0f,
          wheelMaxSpeedPreset = 60f,
          wheelTorquePreset = 80f,
        )
      val fwdKey =
        com.example.circuit.model.buildKeybindGroups(listOf(wheel), com.example.circuit.model.VehicleControlMode.PRE_HARDMODE)
          .first { it.role == com.example.circuit.model.KeybindActionRole.WHEEL_FORWARD }.groupKey
      val pul = listOf(com.example.circuit.model.PulleyConnection(fromPartId = "mtr36", toPartId = "wh36"))
      val cl = com.example.circuit.engine.GroundsPhysicsEngine.clusterParts(listOf(motor, wheel))
      var st = com.example.circuit.model.GroundsPhysicsState(vehicleY = 0f)
      repeat(10) {
        st =
          com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(
            state = st,
            parts = listOf(motor, wheel),
            connections = emptyList(),
            components = emptyList(),
            dtSec = 0.04f,
            cachedClusters = cl,
            pulleyConnections = pul,
            controlMode = com.example.circuit.model.VehicleControlMode.PRE_HARDMODE,
            activeKeybindGroupKeys = setOf(fwdKey),
          )
      }
      return st.activeSpeedCmd
    }
    val slowCmd = runWithMotorForce(30f)
    val fastCmd = runWithMotorForce(120f)
    assertTrue("Faster RPM must increase driven speed ($slowCmd -> $fastCmd)", fastCmd > slowCmd * 2.5f)

    // 4. Tracks resizing adds extra wheel models and physics rollers
    val w3 = com.example.circuit.engine.physics.VehicleHitboxes.trackIntermediateWheelCount(3f, 1f)
    val w5 = com.example.circuit.engine.physics.VehicleHitboxes.trackIntermediateWheelCount(5f, 1f)
    val w7 = com.example.circuit.engine.physics.VehicleHitboxes.trackIntermediateWheelCount(7f, 1f)
    assertTrue("Resizing Tracks longer must add extra wheels ($w3 -> $w5 -> $w7)", w5 > w3 && w7 > w5)
    val trk3 = com.example.circuit.model.VehiclePart(id = "t3", type = com.example.circuit.model.VehiclePartType.TRACKS, gridX = 0f, gridY = 0f, width = 3f, height = 1f)
    val trk6 = trk3.copy(id = "t6", width = 6f)
    val rollers3 = com.example.circuit.engine.GroundsPhysicsEngine.clusterParts(listOf(trk3)).first().hitboxes.first().extraWheelCentersLocal.size
    val rollers6 = com.example.circuit.engine.GroundsPhysicsEngine.clusterParts(listOf(trk6)).first().hitboxes.first().extraWheelCentersLocal.size
    assertTrue("Physics rollers grow when Tracks are resized ($rollers3 -> $rollers6)", rollers6 > rollers3)

    // 5. Resizing stacks weight additively unit-for-unit (W, W+W, W+W+W, W+W+W+W)
    val b1 = com.example.circuit.model.VehiclePart(id = "m1", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 0f, gridY = 0f, width = 1f, height = 1f)
    val b2 = b1.copy(width = 2f)
    val b3 = b1.copy(width = 3f)
    val b4 = b1.copy(width = 4f)
    assertEquals(b1.mass * 2f, b2.mass, 0.001f)
    assertEquals(b1.mass * 3f, b3.mass, 0.001f)
    assertEquals(b1.mass * 4f, b4.mass, 0.001f)
    val wh2 = com.example.circuit.model.VehiclePart(id = "wm2", type = com.example.circuit.model.VehiclePartType.WHEEL_2X2, gridX = 0f, gridY = 0f, width = 2f, height = 2f)
    val wh3 = wh2.copy(width = 3f, height = 3f)
    val wh4 = wh2.copy(width = 4f, height = 4f)
    assertEquals(wh2.mass * 2f, wh3.mass, 0.001f)
    assertEquals(wh2.mass * 3f, wh4.mass, 0.001f)
  }

  @Test
  fun v3_07_pairingPressureBuffsSmokeAndGunpowder() {
    // 1. Circuitry pairing checks: Tachometer, Flow Restrictor, RPM Governor, TNT, Gunpowder all expose valid ports
    assertTrue(com.example.circuit.model.VehiclePartType.TACHOMETER.connectionPorts.any { it.id == "rpm" })
    assertTrue(com.example.circuit.model.VehiclePartType.FLOW_RESTRICTOR.connectionPorts.any { it.id == "flow" })
    assertTrue(com.example.circuit.model.VehiclePartType.RPM_GOVERNOR.connectionPorts.any { it.id == "target_rpm" })
    assertTrue(com.example.circuit.model.VehiclePartType.TNT.connectionPorts.any { it.id == "detonate" })
    assertTrue(com.example.circuit.model.VehiclePartType.GUNPOWDER.connectionPorts.any { it.id == "ignite" })
    assertEquals(com.example.circuit.model.VehicleCategory.ARMAMENT, com.example.circuit.model.VehiclePartType.GUNPOWDER.category)
    assertEquals("Force", com.example.circuit.model.VehiclePartType.GUNPOWDER.subcategory)

    // 2. Hidden liquidic pressure constants (1.5x thick) & pocket stepping
    assertEquals(1.5f, com.example.circuit.engine.physics.PressureEnclosedSolver.PRESSURE_LIQUID_THICKNESS, 0.001f)
    val initialPocket =
      com.example.circuit.model.HiddenPressurePocket(x = 0f, y = 2f, pressurePsu = 200f, radius = 4f)
    val steppedPockets =
      com.example.circuit.engine.physics.PressureEnclosedSolver.stepHiddenPressurePockets(listOf(initialPocket), 0.1f)
    assertEquals(1, steppedPockets.size)
    assertTrue("Liquidic pressure pocket expands smoothly", steppedPockets.first().radius > initialPocket.radius)
    assertTrue("Liquidic pressure decays thickly over time", steppedPockets.first().pressurePsu < initialPocket.pressurePsu)

    // 3. TNT vs Gunpowder: Gunpowder deals 0.5x TNT damage at 1x, generates MORE invisible pressure, scales with Compressed (1..5)
    val tnt = com.example.circuit.model.VehiclePart(id = "tnt37", type = com.example.circuit.model.VehiclePartType.TNT, gridX = 0f, gridY = 0f)
    val gnp1 = com.example.circuit.model.VehiclePart(id = "gnp1", type = com.example.circuit.model.VehiclePartType.GUNPOWDER, gridX = 0f, gridY = 0f, gunpowderCompressed = 1)
    val gnp5 = gnp1.copy(id = "gnp5", gunpowderCompressed = 5)
    val triggerComp =
      com.example.circuit.model.CircuitComponent(
        id = "src37",
        type = com.example.circuit.model.ComponentType.SOURCE_OUTPUT,
        gridX = 0,
        gridY = 0,
        runtime = com.example.circuit.model.ComponentRuntime(outputs = mapOf("out" to com.example.circuit.model.SignalValue.BoolVal(true))),
      )
    fun runBlast(explosive: com.example.circuit.model.VehiclePart, portId: String): com.example.circuit.model.GroundsPhysicsState {
      val target = com.example.circuit.model.VehiclePart(id = "tgt37", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 2.5f, gridY = 0f, durability = 300f)
      val conn =
        com.example.circuit.model.VehicleConnection(
          direction = com.example.circuit.model.VehicleConnectionDirection.LOGICS_TO_VEHICLE,
          fromComponentId = triggerComp.id,
          fromPortId = "out",
          toVehiclePartId = explosive.id,
          toInputId = portId,
        )
      val parts = listOf(explosive, target)
      val cl = com.example.circuit.engine.GroundsPhysicsEngine.clusterParts(parts)
      return com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(
        state = com.example.circuit.model.GroundsPhysicsState(vehicleY = 4f),
        parts = parts,
        connections = listOf(conn),
        components = listOf(triggerComp),
        dtSec = 0.04f,
        cachedClusters = cl,
      )
    }
    val tntState = runBlast(tnt, "detonate")
    val gnp1State = runBlast(gnp1, "ignite")
    val gnp5State = runBlast(gnp5, "ignite")
    assertTrue("TNT creates hidden pressure pocket", tntState.hiddenPressurePockets.isNotEmpty())
    assertTrue("Gunpowder creates MORE pressure than TNT", gnp1State.hiddenPressurePockets.first().pressurePsu > tntState.hiddenPressurePockets.first().pressurePsu)
    assertTrue("Compressed 5x Gunpowder creates vastly more pressure than 1x", gnp5State.hiddenPressurePockets.first().pressurePsu > gnp1State.hiddenPressurePockets.first().pressurePsu * 4f)
    assertEquals(tntState.blastEvents.first().power * 0.5f, gnp1State.blastEvents.first().power, 0.5f)
    assertTrue("Compressed 5x multiplies Gunpowder damage", gnp5State.blastEvents.first().power > gnp1State.blastEvents.first().power * 4f)

    // 4. Weakest weld pops off under crammed hidden pressure and splits vehicle group
    val weakA = com.example.circuit.model.VehiclePart(id = "wkA", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 0f, gridY = 0f, durability = 20f)
    val weakB = com.example.circuit.model.VehiclePart(id = "wkB", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 1f, gridY = 0f, durability = 20f)
    val strongC = com.example.circuit.model.VehiclePart(id = "stC", type = com.example.circuit.model.VehiclePartType.BLOCK_1X1, gridX = 2f, gridY = 0f, durability = 200f)
    val wWeak = com.example.circuit.model.VehicleWeld(id = "wWeak", partAId = weakA.id, partBId = weakB.id)
    val wStrong = com.example.circuit.model.VehicleWeld(id = "wStrong", partAId = weakB.id, partBId = strongC.id)
    val partsW = listOf(weakA, weakB, strongC)
    val weldsW = listOf(wWeak, wStrong)
    val clW = com.example.circuit.engine.GroundsPhysicsEngine.clusterParts(partsW, weldsW)
    assertEquals(1, clW.size)
    val crammedState =
      com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(
        state = com.example.circuit.model.GroundsPhysicsState(
          vehicleY = 4f,
          hiddenPressurePockets = listOf(
            com.example.circuit.model.HiddenPressurePocket(x = 0.5f, y = 4.5f, pressurePsu = 250f, radius = 8f),
          ),
        ),
        parts = partsW,
        connections = emptyList(),
        components = emptyList(),
        dtSec = 0.04f,
        cachedClusters = clW,
        welds = weldsW,
      )
    assertTrue("Weakest weld pops off under crammed pressure", wWeak.id in crammedState.severedWeldIds)
    val splitClusters = com.example.circuit.engine.GroundsPhysicsEngine.clusterParts(partsW, weldsW, severedWeldIds = crammedState.severedWeldIds)
    assertEquals("Severed weld splits vehicle into 2 independent groups", 2, splitClusters.size)

    // 5. Ocean Ionex emits NO steam (bubbles/ripples remain); ground Ionex smoke bounces off terrain
    val ionex = com.example.circuit.model.VehiclePart(id = "ion37", type = com.example.circuit.model.VehiclePartType.IONEX, gridX = 0f, gridY = 0f, ionexThrustPreset = 100f, ionexPowerPreset = 100f)
    val ionKey = com.example.circuit.model.buildKeybindGroups(listOf(ionex), com.example.circuit.model.VehicleControlMode.EASY).first().groupKey
    val seaState =
      com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(
        state = com.example.circuit.model.GroundsPhysicsState(vehicleY = -2f),
        parts = listOf(ionex),
        connections = emptyList(),
        components = emptyList(),
        dtSec = 0.04f,
        cachedClusters = com.example.circuit.engine.GroundsPhysicsEngine.clusterParts(listOf(ionex)),
        layer = com.example.circuit.model.GroundsLayer.SEA,
        controlMode = com.example.circuit.model.VehicleControlMode.EASY,
        activeKeybindGroupKeys = setOf(ionKey),
      )
    assertTrue("Ocean Ionex must emit zero STEAM particles", seaState.vfxParticles.none { it.kind == com.example.circuit.model.GroundsParticleKind.STEAM })
    val lowSmoke =
      com.example.circuit.model.GroundsVfxParticle(
        kind = com.example.circuit.model.GroundsParticleKind.ION_TRAIL,
        x = 0f,
        y = com.example.circuit.engine.physics.GroundsTerrain.terrainHeightAt(0f) + 0.05f,
        vx = 2f,
        vy = -8f,
        ageSec = 0f,
        maxAgeSec = 1f,
        radius = 0.3f,
      )
    val bounceState =
      com.example.circuit.engine.GroundsPhysicsEngine.stepVehicle(
        state = com.example.circuit.model.GroundsPhysicsState(vehicleY = 2f, vfxParticles = listOf(lowSmoke)),
        parts = listOf(ionex),
        connections = emptyList(),
        components = emptyList(),
        dtSec = 0.04f,
        cachedClusters = com.example.circuit.engine.GroundsPhysicsEngine.clusterParts(listOf(ionex)),
        layer = com.example.circuit.model.GroundsLayer.INGROUNDS,
      )
    val bounced = bounceState.vfxParticles.first { it.kind == com.example.circuit.model.GroundsParticleKind.ION_TRAIL }
    assertTrue("Ionex thrust smoke bounces upward off terrain", bounced.vy > 0f)
    assertTrue("Ionex thrust smoke stays above ground", bounced.y >= com.example.circuit.engine.physics.GroundsTerrain.terrainHeightAt(bounced.x))

    // 6. Save/load round-trip preserves gunpowderCompressed & appVersion 3.07
    val snap = SavedCircuitSnapshot(components = emptyList(), wires = emptyList(), vehicleParts = listOf(gnp5))
    val encoded = CircuitSaveCodec.encode(snap, "V307")
    val decoded = CircuitSaveCodec.decode(encoded).getOrThrow()
    assertEquals("3.07", decoded.appVersion)
    assertEquals(5, decoded.vehicleParts.first().gunpowderCompressed)
    assertEquals(com.example.circuit.model.VehiclePartType.GUNPOWDER, decoded.vehicleParts.first().type)
  }
}
