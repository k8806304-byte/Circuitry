package com.example.circuit.engine

import com.example.circuit.data.CircuitSaveCodec
import com.example.circuit.data.SavedCircuitSnapshot
import com.example.circuit.model.CircuitComponent
import com.example.circuit.model.ComponentCategory
import com.example.circuit.model.ComponentConfig
import com.example.circuit.model.ComponentRuntime
import com.example.circuit.model.ComponentType
import com.example.circuit.model.ConstantMode
import com.example.circuit.model.NodeDirection
import com.example.circuit.model.SignalType
import com.example.circuit.model.SignalValue
import com.example.circuit.model.Wire
import com.example.circuit.model.formatNumberClean
import com.example.circuit.model.formatShort
import kotlin.math.abs
import kotlinx.coroutines.delay
import kotlinx.coroutines.yield

data class BugTestTickTrace(
  val stepLabel: String,
  val tickMs: Long,
  val inputsSnapshot: String,
  val outputsSnapshot: String,
  val internalState: String,
  val expected: String,
  val actual: String,
  val passed: Boolean,
)

data class BugTestEntry(
  val id: String,
  val phase: String,
  val title: String,
  val componentType: ComponentType? = null,
  val passed: Boolean,
  val summary: String,
  val durationMs: Long,
  val traces: List<BugTestTickTrace>,
)

data class BugTestProgress(
  val completedTests: Int,
  val totalTests: Int,
  val currentPhase: String,
  val currentTarget: String,
  val ticksSimulated: Int,
  val passedSoFar: Int,
  val failedSoFar: Int,
) {
  val fraction: Float
    get() = if (totalTests <= 0) 0f else (completedTests.toFloat() / totalTests.toFloat()).coerceIn(0f, 1f)
}

data class BugTestReport(
  val startedAtMs: Long,
  val durationMs: Long,
  val totalTicksSimulated: Int,
  val entries: List<BugTestEntry>,
) {
  val passedCount: Int = entries.count { it.passed }
  val failedCount: Int = entries.count { !it.passed }
  val allPassed: Boolean = failedCount == 0

  fun toDetailedTextLog(): String {
    val sb = StringBuilder(8192)
    sb.appendLine("=== CIRCUITRY V1.3 BUG TESTER PLAYTEST LOG ===")
    sb.appendLine("Duration: ${durationMs}ms | Total Suites: ${entries.size} | Passed: $passedCount | Failed: $failedCount | Ticks Simulated: $totalTicksSimulated")
    sb.appendLine()
    for (entry in entries) {
      val badge = if (entry.passed) "[PASS]" else "[FAIL]"
      sb.appendLine("$badge [${entry.phase}] ${entry.title} (${entry.durationMs}ms)")
      sb.appendLine("  Summary: ${entry.summary}")
      for (trace in entry.traces) {
        val tBadge = if (trace.passed) "OK" else "FAIL"
        sb.appendLine("  - [$tBadge] ${trace.stepLabel} @ t=${trace.tickMs}ms")
        sb.appendLine("      Inputs  : ${trace.inputsSnapshot}")
        sb.appendLine("      Outputs : ${trace.outputsSnapshot}")
        if (trace.internalState.isNotBlank()) {
          sb.appendLine("      State   : ${trace.internalState}")
        }
        sb.appendLine("      Expected: ${trace.expected}")
        sb.appendLine("      Actual  : ${trace.actual}")
      }
      sb.appendLine()
    }
    return sb.toString()
  }
}

object CircuitBugTesterBot {

  suspend fun runFullPlaytest(
    boardComponents: List<CircuitComponent> = emptyList(),
    boardWires: List<Wire> = emptyList(),
    stepDelayMs: Long = 0L,
    onProgress: suspend (BugTestProgress) -> Unit = {},
  ): BugTestReport {
    val startedAt = System.currentTimeMillis()
    val entries = mutableListOf<BugTestEntry>()
    var totalTicks = 0
    val hasBoard = boardComponents.isNotEmpty()
    val totalTests = ComponentType.entries.size + 4 + if (hasBoard) 1 else 0

    suspend fun emitProgress(phase: String, target: String) {
      onProgress(
        BugTestProgress(
          completedTests = entries.size,
          totalTests = totalTests,
          currentPhase = phase,
          currentTarget = target,
          ticksSimulated = totalTicks,
          passedSoFar = entries.count { it.passed },
          failedSoFar = entries.count { !it.passed },
        ),
      )
      yield()
      if (stepDelayMs > 0L) delay(stepDelayMs)
    }

    // 1. Playtest all 39 ComponentTypes in order by category
    for (type in ComponentType.entries) {
      val phase = "Component: ${type.category.displayName}"
      emitProgress(phase, type.displayName)
      val tStart = System.currentTimeMillis()
      val (traces, ticksUsed) = playtestSingleComponent(type)
      totalTicks += ticksUsed
      val allOk = traces.all { it.passed }
      val summary =
        if (allOk) {
          "All ${traces.size} checks passed across $ticksUsed simulation tick(s)."
        } else {
          val failCount = traces.count { !it.passed }
          "$failCount of ${traces.size} check(s) failed!"
        }
      entries.add(
        BugTestEntry(
          id = "comp_${type.name.lowercase()}",
          phase = phase,
          title = "${type.displayName} (${type.shortLabel})",
          componentType = type,
          passed = allOk,
          summary = summary,
          durationMs = (System.currentTimeMillis() - tStart).coerceAtLeast(1L),
          traces = traces,
        ),
      )
    }

    // 2. Wiring validation matrix
    emitProgress("Subsystem: Wiring", "Signal & Direction Matrix")
    run {
      val tStart = System.currentTimeMillis()
      val traces = playtestWiringMatrix()
      val allOk = traces.all { it.passed }
      entries.add(
        BugTestEntry(
          id = "sub_wiring_matrix",
          phase = "Subsystem: Wiring",
          title = "Wiring Validation Rules Matrix",
          passed = allOk,
          summary =
            if (allOk) "Verified ${traces.size} port/direction/type wiring rules."
            else "${traces.count { !it.passed }} wiring rule(s) failed.",
          durationMs = (System.currentTimeMillis() - tStart).coerceAtLeast(1L),
          traces = traces,
        ),
      )
    }

    // 3. 8x8 Pixel Screen multi-resolution sweep (8x, 16x, 32x, full 64x64)
    emitProgress("Subsystem: Display", "64x64 Resolution Sweep (4,096 px)")
    run {
      val tStart = System.currentTimeMillis()
      val (traces, ticksUsed) = playtestPixelScreenAllResolutions { subTarget, ticks ->
        onProgress(
          BugTestProgress(
            completedTests = entries.size,
            totalTests = totalTests,
            currentPhase = "Subsystem: Display",
            currentTarget = subTarget,
            ticksSimulated = totalTicks + ticks,
            passedSoFar = entries.count { it.passed },
            failedSoFar = entries.count { !it.passed },
          ),
        )
        yield()
      }
      totalTicks += ticksUsed
      val allOk = traces.all { it.passed }
      entries.add(
        BugTestEntry(
          id = "sub_pixel_resolutions",
          phase = "Subsystem: Display",
          title = "Pixel Screen 8x / 16x / 32x / 64x Sweep",
          componentType = ComponentType.SCREEN_8X8,
          passed = allOk,
          summary =
            if (allOk) "Verified 8x, 16x, 32x, and full 64x64 (4,096 pixels) across $ticksUsed ticks."
            else "Resolution pixel sweep detected failure(s).",
          durationMs = (System.currentTimeMillis() - tStart).coerceAtLeast(1L),
          traces = traces,
        ),
      )
    }

    // 4. 1-Bit Memory sticky release + default value reset + stored value edit
    emitProgress("Subsystem: Memory", "Sticky Release & Default Reset")
    run {
      val tStart = System.currentTimeMillis()
      val (traces, ticksUsed) = playtestMemoryStickyLifecycle()
      totalTicks += ticksUsed
      val allOk = traces.all { it.passed }
      entries.add(
        BugTestEntry(
          id = "sub_memory_sticky",
          phase = "Subsystem: Memory",
          title = "1-Bit Memory Sticky Rel & Default Reset",
          componentType = ComponentType.MEMORY_1BIT,
          passed = allOk,
          summary =
            if (allOk) "Verified sticky Rel output, deferred re-release, and custom Default reset."
            else "Memory lifecycle test failed.",
          durationMs = (System.currentTimeMillis() - tStart).coerceAtLeast(1L),
          traces = traces,
        ),
      )
    }

    // 5. Save/Load V1.3 Codec Round-Trip
    emitProgress("Subsystem: Storage", "V1.3 Save/Load Codec")
    run {
      val tStart = System.currentTimeMillis()
      val traces = playtestSaveCodecRoundTrip()
      val allOk = traces.all { it.passed }
      entries.add(
        BugTestEntry(
          id = "sub_save_codec",
          phase = "Subsystem: Storage",
          title = "Save/Load JSON Codec V1.3 Round-Trip",
          passed = allOk,
          summary =
            if (allOk) "Verified V1.3 fields (64x resolution, memory default, released Out) persist cleanly."
            else "Codec round-trip mismatch detected.",
          durationMs = (System.currentTimeMillis() - tStart).coerceAtLeast(1L),
          traces = traces,
        ),
      )
    }

    // 6. Live User Board Audit (when user has placed components)
    if (hasBoard) {
      emitProgress("Live Board Audit", "${boardComponents.size} placed component(s)")
      val tStart = System.currentTimeMillis()
      val (traces, ticksUsed) = playtestUserBoard(boardComponents, boardWires)
      totalTicks += ticksUsed
      val allOk = traces.all { it.passed }
      entries.add(
        BugTestEntry(
          id = "live_board_audit",
          phase = "Live Board Audit",
          title = "Active Canvas Board (${boardComponents.size} parts, ${boardWires.size} wires)",
          passed = allOk,
          summary =
            if (allOk) "Stepped user board without runtime faults across ${boardComponents.size} components."
            else "Detected ${traces.count { !it.passed }} warning(s) on active canvas.",
          durationMs = (System.currentTimeMillis() - tStart).coerceAtLeast(1L),
          traces = traces,
        ),
      )
    }

    val finishedAt = System.currentTimeMillis()
    onProgress(
      BugTestProgress(
        completedTests = entries.size,
        totalTests = totalTests,
        currentPhase = "Complete",
        currentTarget = "Playtest Finished",
        ticksSimulated = totalTicks,
        passedSoFar = entries.count { it.passed },
        failedSoFar = entries.count { !it.passed },
      ),
    )

    return BugTestReport(
      startedAtMs = startedAt,
      durationMs = (finishedAt - startedAt).coerceAtLeast(1L),
      totalTicksSimulated = totalTicks,
      entries = entries,
    )
  }

  private fun formatPortMap(comp: CircuitComponent): Pair<String, String> {
    val inStr =
      comp.type.ports
        .filter { it.direction == NodeDirection.INPUT }
        .joinToString(", ") { p ->
          val v = comp.runtime.inputs[p.id] ?: SignalValue.Unconnected
          "${p.label}=${v.formatShort()}"
        }
        .ifBlank { "(none)" }
    val outStr =
      comp.type.ports
        .filter { it.direction == NodeDirection.OUTPUT }
        .joinToString(", ") { p ->
          val v = comp.runtime.outputs[p.id] ?: SignalValue.Unconnected
          "${p.label}=${v.formatShort()}"
        }
        .ifBlank { "(display)" }
    return inStr to outStr
  }

  private fun numConst(id: String, value: Double) =
    CircuitComponent(
      id = id,
      type = ComponentType.CONSTANT,
      gridX = 0,
      gridY = 0,
      config = ComponentConfig(constantMode = ConstantMode.NUMBER, constantNumber = value),
    )

  private fun strConst(id: String, value: String) =
    CircuitComponent(
      id = id,
      type = ComponentType.CONSTANT,
      gridX = 0,
      gridY = 0,
      config = ComponentConfig(constantMode = ConstantMode.STRING, constantString = value),
    )

  private fun boolConst(id: String, value: Boolean) =
    CircuitComponent(
      id = id,
      type = ComponentType.CONSTANT,
      gridX = 0,
      gridY = 0,
      config = ComponentConfig(constantMode = ConstantMode.BOOL, constantBool = value),
    )

  private fun approx(a: Double, b: Double): Boolean = abs(a - b) < 1e-6

  private fun playtestSingleComponent(type: ComponentType): Pair<List<BugTestTickTrace>, Int> {
    val traces = mutableListOf<BugTestTickTrace>()
    var ticks = 0

    fun runSim(
      stepLabel: String,
      tickMs: Long,
      comps: List<CircuitComponent>,
      wires: List<Wire>,
      targetId: String,
      expectedText: String,
      check: (CircuitComponent) -> Pair<Boolean, String>,
    ): List<CircuitComponent> {
      val stepped = CircuitSimulator.step(comps, wires, tickMs)
      ticks++
      val target = stepped.first { it.id == targetId }
      val (inStr, outStr) = formatPortMap(target)
      val (ok, actualText) = check(target)
      val stateStr =
        when (target.type) {
          ComponentType.COUNTER -> "counterValue=${formatNumberClean(target.runtime.counterValue)}, step=${formatNumberClean(target.config.counterStep)}, def=${formatNumberClean(target.config.counterDefault)}"
          ComponentType.MEMORY_1BIT -> "saved=${target.runtime.savedMemoryValue.formatShort()}, released=${target.runtime.releasedMemoryValue.formatShort()}, def=${target.config.memoryDefaultSignal().formatShort()}"
          ComponentType.SCREEN_8X8 -> "res=${target.config.screen8x8Resolution}x, litPixels=${target.runtime.litPixels.sortedBy { it.first * 100 + it.second }}"
          ComponentType.SIGNAL_EDGE -> "prevIn=${target.runtime.prevEdgeInput}, pulseActive=${target.runtime.edgePulseActive}"
          ComponentType.BUTTON -> "buttonActive=${target.runtime.buttonActive}, toggle=${target.config.buttonToggleable}"
          ComponentType.DUAL_BUTTON -> "A=${target.runtime.dualActiveA}, B=${target.runtime.dualActiveB}"
          else -> if (target.runtime.divideByZero) "divideByZero=TRUE" else ""
        }
      traces.add(
        BugTestTickTrace(
          stepLabel = stepLabel,
          tickMs = tickMs,
          inputsSnapshot = inStr,
          outputsSnapshot = outStr,
          internalState = stateStr,
          expected = expectedText,
          actual = actualText,
          passed = ok,
        ),
      )
      return stepped
    }

    when (type) {
      ComponentType.SCREEN -> {
        val src = strConst("src", "OK")
        val scr = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0, config = ComponentConfig(customDisplayText = "IDLE"))
        runSim("Unwired custom text", 100L, listOf(scr), emptyList(), "dut", "config.customDisplayText=\"IDLE\"") {
          val ok = it.config.customDisplayText == "IDLE" && (it.runtime.inputs["in"] == SignalValue.Unconnected)
          ok to "in=${(it.runtime.inputs["in"] ?: SignalValue.Unconnected).formatShort()}, custom=\"${it.config.customDisplayText}\""
        }
        runSim("Wired Universal String", 200L, listOf(src, scr), listOf(Wire("w1", "src", "out", "dut", "in")), "dut", "In=\"OK\"") {
          val sig = it.runtime.inputs["in"]
          (sig == SignalValue.StringVal("OK")) to "In=${(sig ?: SignalValue.Unconnected).formatShort()}"
        }
      }

      ComponentType.SCREEN_8X8 -> {
        val cx = numConst("cx", 2.0)
        val cy = numConst("cy", 5.0)
        val px = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0)
        val wires = listOf(Wire("w1", "cx", "out", "dut", "x"), Wire("w2", "cy", "out", "dut", "y"))
        val s1 = runSim("Plot (2, 5) at 8x", 100L, listOf(cx, cy, px), wires, "dut", "(2,5) lit") {
          it.runtime.litPixels.contains(2 to 5) to "litPixels=${it.runtime.litPixels}"
        }
        val moved = s1.map {
          when (it.id) {
            "cx" -> it.copy(config = it.config.copy(constantNumber = 14.0))
            "cy" -> it.copy(config = it.config.copy(constantNumber = 15.0))
            "dut" -> it.copy(config = it.config.copy(screen8x8Resolution = 16))
            else -> it
          }
        }
        runSim("Trail keeps (2,5) + plots (14,15) at 16x", 200L, moved, wires, "dut", "{(2,5), (14,15)} lit") {
          val p = it.runtime.litPixels
          (p.contains(2 to 5) && p.contains(14 to 15)) to "litPixels=$p"
        }
      }

      ComponentType.ADD -> {
        val a = numConst("a", 12.0); val b = numConst("b", 5.5)
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0)
        runSim("12 + 5.5", 100L, listOf(a, b, dut), listOf(Wire("w1", "a", "out", "dut", "a"), Wire("w2", "b", "out", "dut", "b")), "dut", "Out=17.5") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 17.5) to "Out=${formatNumberClean(v)}"
        }
      }

      ComponentType.SUBTRACT -> {
        val a = numConst("a", 9.0); val b = numConst("b", 13.0)
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0)
        runSim("9 - 13", 100L, listOf(a, b, dut), listOf(Wire("w1", "a", "out", "dut", "a"), Wire("w2", "b", "out", "dut", "b")), "dut", "Out=-4") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, -4.0) to "Out=${formatNumberClean(v)}"
        }
      }

      ComponentType.DIVIDE -> {
        val a = numConst("a", 15.0); val b = numConst("b", 4.0); val z = numConst("z", 0.0)
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0)
        runSim("15 / 4", 100L, listOf(a, b, dut), listOf(Wire("w1", "a", "out", "dut", "a"), Wire("w2", "b", "out", "dut", "b")), "dut", "Out=3.75") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          (approx(v, 3.75) && !it.runtime.divideByZero) to "Out=${formatNumberClean(v)}, err=${it.runtime.divideByZero}"
        }
        runSim("15 / 0 safety", 200L, listOf(a, z, dut), listOf(Wire("w1", "a", "out", "dut", "a"), Wire("w2", "z", "out", "dut", "b")), "dut", "Out=0, divideByZero=true") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          (approx(v, 0.0) && it.runtime.divideByZero) to "Out=${formatNumberClean(v)}, err=${it.runtime.divideByZero}"
        }
      }

      ComponentType.MULTIPLY -> {
        val a = numConst("a", -3.0); val b = numConst("b", 7.0)
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0)
        runSim("-3 * 7", 100L, listOf(a, b, dut), listOf(Wire("w1", "a", "out", "dut", "a"), Wire("w2", "b", "out", "dut", "b")), "dut", "Out=-21") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, -21.0) to "Out=${formatNumberClean(v)}"
        }
      }

      ComponentType.MODULO -> {
        val a = numConst("a", 17.0); val b = numConst("b", 5.0)
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0)
        runSim("17 % 5", 100L, listOf(a, b, dut), listOf(Wire("w1", "a", "out", "dut", "a"), Wire("w2", "b", "out", "dut", "b")), "dut", "Out=2") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 2.0) to "Out=${formatNumberClean(v)}"
        }
      }

      ComponentType.POWER -> {
        val a = numConst("a", 2.0); val b = numConst("b", 8.0)
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0)
        runSim("2 ^ 8", 100L, listOf(a, b, dut), listOf(Wire("w1", "a", "out", "dut", "a"), Wire("w2", "b", "out", "dut", "b")), "dut", "Out=256") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 256.0) to "Out=${formatNumberClean(v)}"
        }
      }

      ComponentType.ABSOLUTE -> {
        val a = numConst("a", -42.5)
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0)
        runSim("|-42.5|", 100L, listOf(a, dut), listOf(Wire("w1", "a", "out", "dut", "in")), "dut", "Out=42.5") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 42.5) to "Out=${formatNumberClean(v)}"
        }
      }

      ComponentType.NEGATE -> {
        val a = numConst("a", 19.0)
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0)
        runSim("-(19)", 100L, listOf(a, dut), listOf(Wire("w1", "a", "out", "dut", "in")), "dut", "Out=-19") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, -19.0) to "Out=${formatNumberClean(v)}"
        }
      }

      ComponentType.COUNTER -> {
        val inc = boolConst("inc", true)
        val rst = boolConst("rst", false)
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0, config = ComponentConfig(counterStep = 3.0, counterDefault = 10.0), runtime = ComponentRuntime(counterValue = 10.0))
        val wires = listOf(Wire("w1", "inc", "out", "dut", "inc"), Wire("w2", "rst", "out", "dut", "rst"))
        val s1 = runSim("Rising +1 (step=3, def=10)", 100L, listOf(inc, rst, dut), wires, "dut", "Out=13") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 13.0) to "Out=${formatNumberClean(v)}"
        }
        val s2 = runSim("Held +1 does not double count", 200L, s1, wires, "dut", "Out=13") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 13.0) to "Out=${formatNumberClean(v)}"
        }
        val resetComps = s2.map { if (it.id == "rst") it.copy(config = it.config.copy(constantBool = true)) else it }
        runSim("Rst=TRUE resets to Default=10", 300L, resetComps, wires, "dut", "Out=10") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 10.0) to "Out=${formatNumberClean(v)}"
        }
      }

      ComponentType.ROUND -> {
        val a = numConst("a", 3.146)
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0, config = ComponentConfig(roundDecimals = 2))
        runSim("round(3.146, dec=2)", 100L, listOf(a, dut), listOf(Wire("w1", "a", "out", "dut", "in")), "dut", "Out=3.15") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 3.15) to "Out=${formatNumberClean(v)}"
        }
      }

      ComponentType.FLOOR -> {
        val a = numConst("a", -1.2)
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0)
        runSim("floor(-1.2)", 100L, listOf(a, dut), listOf(Wire("w1", "a", "out", "dut", "in")), "dut", "Out=-2") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, -2.0) to "Out=${formatNumberClean(v)}"
        }
      }

      ComponentType.CEILING -> {
        val a = numConst("a", 3.1)
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0)
        runSim("ceil(3.1)", 100L, listOf(a, dut), listOf(Wire("w1", "a", "out", "dut", "in")), "dut", "Out=4") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 4.0) to "Out=${formatNumberClean(v)}"
        }
      }

      ComponentType.MIN -> {
        val a = numConst("a", 12.0); val b = numConst("b", -5.0)
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0)
        runSim("min(12, -5)", 100L, listOf(a, b, dut), listOf(Wire("w1", "a", "out", "dut", "a"), Wire("w2", "b", "out", "dut", "b")), "dut", "Out=-5") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, -5.0) to "Out=${formatNumberClean(v)}"
        }
      }

      ComponentType.MAX -> {
        val a = numConst("a", 12.0); val b = numConst("b", -5.0)
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0)
        runSim("max(12, -5)", 100L, listOf(a, b, dut), listOf(Wire("w1", "a", "out", "dut", "a"), Wire("w2", "b", "out", "dut", "b")), "dut", "Out=12") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 12.0) to "Out=${formatNumberClean(v)}"
        }
      }

      ComponentType.AND,
      ComponentType.OR,
      ComponentType.NAND,
      ComponentType.NOR,
      ComponentType.XOR,
      ComponentType.XNOR -> {
        val pairs = listOf(false to false, false to true, true to false, true to true)
        for ((idx, pair) in pairs.withIndex()) {
          val (va, vb) = pair
          val expected =
            when (type) {
              ComponentType.AND -> va && vb
              ComponentType.OR -> va || vb
              ComponentType.NAND -> !(va && vb)
              ComponentType.NOR -> !(va || vb)
              ComponentType.XOR -> va != vb
              ComponentType.XNOR -> va == vb
              else -> false
            }
          val ca = boolConst("a", va)
          val cb = boolConst("b", vb)
          val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0)
          val wires = listOf(Wire("w1", "a", "out", "dut", "a"), Wire("w2", "b", "out", "dut", "b"))
          runSim("Truth row ${idx + 1}: A=$va, B=$vb", (idx + 1) * 100L, listOf(ca, cb, dut), wires, "dut", "Out=${expected.toString().uppercase()}") {
            val out = (it.runtime.outputs["out"] as? SignalValue.BoolVal)?.value
            (out == expected) to "Out=${out?.toString()?.uppercase() ?: "--"}"
          }
        }
      }

      ComponentType.NOT -> {
        listOf(false to true, true to false).forEachIndexed { idx, (vin, exp) ->
          val cin = boolConst("in", vin)
          val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0)
          runSim("In=$vin", (idx + 1) * 100L, listOf(cin, dut), listOf(Wire("w1", "in", "out", "dut", "in")), "dut", "Out=${exp.toString().uppercase()}") {
            val out = (it.runtime.outputs["out"] as? SignalValue.BoolVal)?.value
            (out == exp) to "Out=${out?.toString()?.uppercase() ?: "--"}"
          }
        }
      }

      ComponentType.EQUAL,
      ComponentType.GREATER_THAN,
      ComponentType.LESS_THAN,
      ComponentType.GREATER_OR_EQUAL,
      ComponentType.LESS_OR_EQUAL -> {
        val cases = listOf(Triple(5.0, 5.0, "5 vs 5"), Triple(8.0, 3.0, "8 vs 3"), Triple(2.0, 6.0, "2 vs 6"))
        cases.forEachIndexed { idx, (va, vb, label) ->
          val exp =
            when (type) {
              ComponentType.EQUAL -> approx(va, vb)
              ComponentType.GREATER_THAN -> va > vb
              ComponentType.LESS_THAN -> va < vb
              ComponentType.GREATER_OR_EQUAL -> va >= vb
              ComponentType.LESS_OR_EQUAL -> va <= vb
              else -> false
            }
          val ca = numConst("a", va); val cb = numConst("b", vb)
          val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0)
          val wires = listOf(Wire("w1", "a", "out", "dut", "a"), Wire("w2", "b", "out", "dut", "b"))
          runSim("Compare $label", (idx + 1) * 100L, listOf(ca, cb, dut), wires, "dut", "Out=${exp.toString().uppercase()}") {
            val out = (it.runtime.outputs["out"] as? SignalValue.BoolVal)?.value
            (out == exp) to "Out=${out?.toString()?.uppercase() ?: "--"}"
          }
        }
      }

      ComponentType.BUTTON -> {
        val dutPulse = CircuitComponent(id = "dut", type = type, gridX = 0, gridY = 0, runtime = ComponentRuntime(buttonActive = true, buttonPulseUntilMs = 450L))
        val s1 = runSim("Momentary pulse active (100ms < 450ms)", 100L, listOf(dutPulse), emptyList(), "dut", "Out=TRUE") {
          (it.runtime.outputs["out"] == SignalValue.BoolVal(true)) to "Out=${(it.runtime.outputs["out"] ?: SignalValue.Unconnected).formatShort()}"
        }
        runSim("Momentary pulse expires (600ms > 450ms)", 600L, s1, emptyList(), "dut", "Out=FALSE") {
          (it.runtime.outputs["out"] == SignalValue.BoolVal(false)) to "Out=${(it.runtime.outputs["out"] ?: SignalValue.Unconnected).formatShort()}"
        }
        val dutToggle = CircuitComponent(id = "dut", type = type, gridX = 0, gridY = 0, config = ComponentConfig(buttonToggleable = true), runtime = ComponentRuntime(buttonActive = true))
        runSim("Toggleable button latched ON", 900L, listOf(dutToggle), emptyList(), "dut", "Out=TRUE") {
          (it.runtime.outputs["out"] == SignalValue.BoolVal(true)) to "Out=${(it.runtime.outputs["out"] ?: SignalValue.Unconnected).formatShort()}"
        }
      }

      ComponentType.DUAL_BUTTON -> {
        val dut =
          CircuitComponent(
            id = "dut",
            type = type,
            gridX = 0,
            gridY = 0,
            config = ComponentConfig(dualButtonAToggleable = true, dualButtonBToggleable = false),
            runtime = ComponentRuntime(dualActiveA = true, dualActiveB = true, dualPulseUntilBMs = 300L),
          )
        val s1 = runSim("A=Toggle(ON), B=Pulse(ON)", 100L, listOf(dut), emptyList(), "dut", "A=TRUE, B=TRUE") {
          (it.runtime.outputs["a"] == SignalValue.BoolVal(true) && it.runtime.outputs["b"] == SignalValue.BoolVal(true)) to
            "A=${it.runtime.outputs["a"]?.formatShort()}, B=${it.runtime.outputs["b"]?.formatShort()}"
        }
        runSim("After pulse expiry: A stays TRUE, B drops FALSE", 450L, s1, emptyList(), "dut", "A=TRUE, B=FALSE") {
          (it.runtime.outputs["a"] == SignalValue.BoolVal(true) && it.runtime.outputs["b"] == SignalValue.BoolVal(false)) to
            "A=${it.runtime.outputs["a"]?.formatShort()}, B=${it.runtime.outputs["b"]?.formatShort()}"
        }
      }

      ComponentType.SIGNAL_EDGE -> {
        val src = boolConst("src", true)
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0)
        val wires = listOf(Wire("w1", "src", "out", "dut", "in"))
        val s1 = runSim("Rising FALSE -> TRUE emits pulse", 100L, listOf(src, dut), wires, "dut", "Out=TRUE") {
          (it.runtime.outputs["out"] == SignalValue.BoolVal(true)) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        runSim("Sustained TRUE returns Out=FALSE after pulse window", 400L, s1, wires, "dut", "Out=FALSE") {
          (it.runtime.outputs["out"] == SignalValue.BoolVal(false)) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
      }

      ComponentType.CONSTANT -> {
        val cUndef = CircuitComponent(id = "dut", type = type, gridX = 0, gridY = 0, config = ComponentConfig(constantMode = ConstantMode.UNDEFINED))
        runSim("Mode=UNDEFINED", 100L, listOf(cUndef), emptyList(), "dut", "Out=--") {
          (it.runtime.outputs["out"] == SignalValue.Unconnected) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        val cNum = cUndef.copy(config = ComponentConfig(constantMode = ConstantMode.NUMBER, constantNumber = 42.0))
        runSim("Mode=NUMBER(42)", 200L, listOf(cNum), emptyList(), "dut", "Out=42") {
          (it.runtime.outputs["out"] == SignalValue.NumberVal(42.0)) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        val cStr = cUndef.copy(config = ComponentConfig(constantMode = ConstantMode.STRING, constantString = "ABC"))
        runSim("Mode=STRING(\"ABC\")", 300L, listOf(cStr), emptyList(), "dut", "Out=\"ABC\"") {
          (it.runtime.outputs["out"] == SignalValue.StringVal("ABC")) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        val cBool = cUndef.copy(config = ComponentConfig(constantMode = ConstantMode.BOOL, constantBool = true))
        runSim("Mode=BOOL(TRUE)", 400L, listOf(cBool), emptyList(), "dut", "Out=TRUE") {
          (it.runtime.outputs["out"] == SignalValue.BoolVal(true)) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
      }

      ComponentType.STRING_CONCAT -> {
        val a = strConst("a", "Hello"); val b = strConst("b", "World")
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0)
        runSim("Concat \"Hello\" + \"World\"", 100L, listOf(a, b, dut), listOf(Wire("w1", "a", "out", "dut", "a"), Wire("w2", "b", "out", "dut", "b")), "dut", "Out=\"HelloWorld\"") {
          (it.runtime.outputs["out"] == SignalValue.StringVal("HelloWorld")) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
      }

      ComponentType.STRING_COMPARE_BOOL -> {
        val a = strConst("a", "KEY"); val bSame = strConst("b", "KEY"); val bDiff = strConst("b", "key")
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0)
        val wires = listOf(Wire("w1", "a", "out", "dut", "a"), Wire("w2", "b", "out", "dut", "b"))
        runSim("Compare \"KEY\" == \"KEY\"", 100L, listOf(a, bSame, dut), wires, "dut", "Out=TRUE") {
          (it.runtime.outputs["out"] == SignalValue.BoolVal(true)) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        runSim("Compare \"KEY\" == \"key\"", 200L, listOf(a, bDiff, dut), wires, "dut", "Out=FALSE") {
          (it.runtime.outputs["out"] == SignalValue.BoolVal(false)) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
      }

      ComponentType.STRING_COMPARE_STR -> {
        val a = strConst("a", "PASS"); val bSame = strConst("b", "PASS"); val bDiff = strConst("b", "FAIL")
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0)
        val wires = listOf(Wire("w1", "a", "out", "dut", "a"), Wire("w2", "b", "out", "dut", "b"))
        runSim("Pass matching \"PASS\"", 100L, listOf(a, bSame, dut), wires, "dut", "Out=\"PASS\"") {
          (it.runtime.outputs["out"] == SignalValue.StringVal("PASS")) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        runSim("Block mismatch \"PASS\" vs \"FAIL\"", 200L, listOf(a, bDiff, dut), wires, "dut", "Out=--") {
          (it.runtime.outputs["out"] == SignalValue.Unconnected) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
      }

      ComponentType.STRING_LENGTH -> {
        val a = strConst("a", "Circuitry")
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0)
        runSim("Length(\"Circuitry\")", 100L, listOf(a, dut), listOf(Wire("w1", "a", "out", "dut", "in")), "dut", "Out=9") {
          (it.runtime.outputs["out"] == SignalValue.NumberVal(9.0)) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
      }

      ComponentType.STRING_REVERSE -> {
        val a = strConst("a", "ABCDE")
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0)
        runSim("Reverse(\"ABCDE\")", 100L, listOf(a, dut), listOf(Wire("w1", "a", "out", "dut", "in")), "dut", "Out=\"EDCBA\"") {
          (it.runtime.outputs["out"] == SignalValue.StringVal("EDCBA")) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
      }

      ComponentType.STRING_SPLIT -> {
        val ind = numConst("ind", 3.0); val s = strConst("str", "Hello")
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0)
        runSim("Split(\"Hello\", Ind=3)", 100L, listOf(ind, s, dut), listOf(Wire("w1", "ind", "out", "dut", "ind"), Wire("w2", "str", "out", "dut", "str")), "dut", "Out=\"l\"") {
          (it.runtime.outputs["out"] == SignalValue.StringVal("l")) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
      }

      ComponentType.STRING_SUBSTRING -> {
        val i1 = numConst("i1", 3.0); val i2 = numConst("i2", 5.0); val s = strConst("str", "Hello")
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0)
        val wires = listOf(Wire("w1", "i1", "out", "dut", "ind1"), Wire("w2", "i2", "out", "dut", "ind2"), Wire("w3", "str", "out", "dut", "str"))
        runSim("Substring(\"Hello\", 3..5)", 100L, listOf(i1, i2, s, dut), wires, "dut", "Out=\"llo\"") {
          (it.runtime.outputs["out"] == SignalValue.StringVal("llo")) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
      }

      ComponentType.MEMORY_1BIT -> {
        val v = strConst("v", "PIN42")
        val sav = boolConst("sav", true)
        val rst = boolConst("rst", false)
        val rel = boolConst("rel", false)
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0)
        val wires = listOf(
          Wire("w1", "v", "out", "dut", "val"),
          Wire("w2", "sav", "out", "dut", "save"),
          Wire("w3", "rst", "out", "dut", "rst"),
          Wire("w4", "rel", "out", "dut", "rel"),
        )
        val s1 = runSim("Save \"PIN42\" with Rel=FALSE", 100L, listOf(v, sav, rst, rel, dut), wires, "dut", "Saved=\"PIN42\", Out=--") {
          (it.runtime.savedMemoryValue == SignalValue.StringVal("PIN42") && it.runtime.outputs["out"] == SignalValue.Unconnected) to
            "Saved=${it.runtime.savedMemoryValue.formatShort()}, Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        val relOn = s1.map {
          when (it.id) {
            "sav" -> it.copy(config = it.config.copy(constantBool = false))
            "rel" -> it.copy(config = it.config.copy(constantBool = true))
            else -> it
          }
        }
        val s2 = runSim("Trigger Rel=TRUE", 200L, relOn, wires, "dut", "Out=\"PIN42\"") {
          (it.runtime.outputs["out"] == SignalValue.StringVal("PIN42")) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        val relOff = s2.map { if (it.id == "rel") it.copy(config = it.config.copy(constantBool = false)) else it }
        runSim("Rel=FALSE keeps Out latched!", 300L, relOff, wires, "dut", "Out=\"PIN42\" (sticky)") {
          (it.runtime.outputs["out"] == SignalValue.StringVal("PIN42")) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
      }
    }

    return traces to ticks
  }

  private fun playtestWiringMatrix(): List<BugTestTickTrace> {
    val traces = mutableListOf<BugTestTickTrace>()
    val btn = CircuitComponent(id = "btn", type = ComponentType.BUTTON, gridX = 0, gridY = 0)
    val andGate = CircuitComponent(id = "and", type = ComponentType.AND, gridX = 3, gridY = 0)
    val add = CircuitComponent(id = "add", type = ComponentType.ADD, gridX = 6, gridY = 0)
    val strCat = CircuitComponent(id = "cat", type = ComponentType.STRING_CONCAT, gridX = 9, gridY = 0)
    val cst = CircuitComponent(id = "cst", type = ComponentType.CONSTANT, gridX = 0, gridY = 3)
    val scr = CircuitComponent(id = "scr", type = ComponentType.SCREEN, gridX = 12, gridY = 0)

    fun checkRule(
      label: String,
      c1: CircuitComponent,
      p1: String,
      c2: CircuitComponent,
      p2: String,
      expectValid: Boolean,
    ) {
      val port1 = c1.type.ports.first { it.id == p1 }
      val port2 = c2.type.ports.first { it.id == p2 }
      val res = CircuitSimulator.validateWire(c1, port1, c2, port2)
      val isValid = res is WireValidationResult.Valid
      val actualMsg =
        when (res) {
          is WireValidationResult.Valid -> "Valid"
          is WireValidationResult.Invalid -> "Invalid(${res.reason})"
        }
      traces.add(
        BugTestTickTrace(
          stepLabel = label,
          tickMs = 0L,
          inputsSnapshot = "${c1.type.shortLabel}.${port1.label} (${port1.direction}/${port1.signalType.displayName}) -> ${c2.type.shortLabel}.${port2.label} (${port2.direction}/${port2.signalType.displayName})",
          outputsSnapshot = actualMsg,
          internalState = "",
          expected = if (expectValid) "Valid" else "Invalid",
          actual = actualMsg,
          passed = (isValid == expectValid),
        ),
      )
    }

    checkRule("Bool Out -> Bool In", btn, "out", andGate, "a", true)
    checkRule("Number Out -> Universal In", add, "out", scr, "in", true)
    checkRule("Universal Out -> String In", cst, "out", strCat, "a", true)
    checkRule("Universal Out -> Number In", cst, "out", add, "a", true)
    checkRule("Self-connection rejected", andGate, "out", andGate, "a", false)
    checkRule("Input -> Input rejected", andGate, "a", add, "a", false)
    checkRule("Output -> Output rejected", btn, "out", add, "out", false)
    checkRule("Bool -> Number mismatch rejected", btn, "out", add, "a", false)
    checkRule("Number -> String mismatch rejected", add, "out", strCat, "a", false)

    return traces
  }

  private suspend fun playtestPixelScreenAllResolutions(
    onSubProgress: suspend (String, Int) -> Unit,
  ): Pair<List<BugTestTickTrace>, Int> {
    val traces = mutableListOf<BugTestTickTrace>()
    var ticks = 0

    for (res in listOf(8, 16, 32)) {
      val cx = numConst("cx", (res - 1).toDouble())
      val cy = numConst("cy", (res - 1).toDouble())
      val dut = CircuitComponent(id = "dut", type = ComponentType.SCREEN_8X8, gridX = 3, gridY = 0, config = ComponentConfig(screen8x8Resolution = res))
      val wires = listOf(Wire("w1", "cx", "out", "dut", "x"), Wire("w2", "cy", "out", "dut", "y"))
      val sMax = CircuitSimulator.step(listOf(cx, cy, dut), wires, 100L)
      ticks++
      val litIn = sMax.first { it.id == "dut" }.runtime.litPixels
      traces.add(
        BugTestTickTrace(
          stepLabel = "Resolution ${res}x corner (${res - 1},${res - 1})",
          tickMs = 100L,
          inputsSnapshot = "X=${res - 1}, Y=${res - 1}, Res=${res}x",
          outputsSnapshot = "litPixels=$litIn",
          internalState = "count=${litIn.size}",
          expected = "(${res - 1},${res - 1}) lit",
          actual = if (litIn.contains((res - 1) to (res - 1))) "Lit" else "Missing",
          passed = litIn.contains((res - 1) to (res - 1)),
        ),
      )

      val oob = listOf(numConst("cx", res.toDouble()), numConst("cy", res.toDouble()), sMax.first { it.id == "dut" })
      val sOob = CircuitSimulator.step(oob, wires, 200L)
      ticks++
      val litOob = sOob.first { it.id == "dut" }.runtime.litPixels
      traces.add(
        BugTestTickTrace(
          stepLabel = "Resolution ${res}x OOB ($res,$res) ignored",
          tickMs = 200L,
          inputsSnapshot = "X=$res, Y=$res, Res=${res}x",
          outputsSnapshot = "litPixels.size=${litOob.size}",
          internalState = "containsOOB=${litOob.contains(res to res)}",
          expected = "($res,$res) ignored",
          actual = if (!litOob.contains(res to res)) "Ignored cleanly" else "Leak",
          passed = !litOob.contains(res to res),
        ),
      )
    }

    // Full 64x64 coordinate sweep (4,096 pixels)
    var comps =
      listOf(
        numConst("cx", 0.0),
        numConst("cy", 0.0),
        CircuitComponent(id = "dut", type = ComponentType.SCREEN_8X8, gridX = 3, gridY = 0, config = ComponentConfig(screen8x8Resolution = 64)),
      )
    val wires = listOf(Wire("w1", "cx", "out", "dut", "x"), Wire("w2", "cy", "out", "dut", "y"))
    for (y in 0 until 64) {
      for (x in 0 until 64) {
        comps =
          comps.map {
            when (it.id) {
              "cx" -> it.copy(config = it.config.copy(constantNumber = x.toDouble()))
              "cy" -> it.copy(config = it.config.copy(constantNumber = y.toDouble()))
              else -> it
            }
          }
        comps = CircuitSimulator.step(comps, wires, ticks.toLong() + 1L)
        ticks++
      }
      if (y % 8 == 7) {
        onSubProgress("64x64 Sweep Row ${y + 1}/64 (${(y + 1) * 64}/4096 px)", ticks)
      }
    }
    val finalLit = comps.first { it.id == "dut" }.runtime.litPixels
    traces.add(
      BugTestTickTrace(
        stepLabel = "Full 64x64 Matrix Sweep (4,096 coords)",
        tickMs = ticks.toLong(),
        inputsSnapshot = "X=0..63, Y=0..63, Res=64x",
        outputsSnapshot = "litPixels.size=${finalLit.size}",
        internalState = "min=(0,0) max=(63,63)",
        expected = "4096 unique lit pixels",
        actual = "${finalLit.size} lit pixels",
        passed = finalLit.size == 4096 && finalLit.contains(0 to 0) && finalLit.contains(63 to 63),
      ),
    )

    return traces to ticks
  }

  private fun playtestMemoryStickyLifecycle(): Pair<List<BugTestTickTrace>, Int> {
    val traces = mutableListOf<BugTestTickTrace>()
    var ticks = 0

    val v = strConst("v", "ALPHA")
    val sav = boolConst("sav", true)
    val rst = boolConst("rst", false)
    val rel = boolConst("rel", false)
    val mem =
      CircuitComponent(
        id = "mem",
        type = ComponentType.MEMORY_1BIT,
        gridX = 3,
        gridY = 0,
        config = ComponentConfig(memoryDefaultMode = ConstantMode.STRING, memoryDefaultString = "DEFAULT"),
      )
    val wires = listOf(
      Wire("w1", "v", "out", "mem", "val"),
      Wire("w2", "sav", "out", "mem", "save"),
      Wire("w3", "rst", "out", "mem", "rst"),
      Wire("w4", "rel", "out", "mem", "rel"),
    )

    fun stepAndLog(label: String, state: List<CircuitComponent>, expected: String, check: (CircuitComponent) -> Boolean): List<CircuitComponent> {
      ticks++
      val next = CircuitSimulator.step(state, wires, ticks * 100L)
      val m = next.first { it.id == "mem" }
      val (inStr, outStr) = formatPortMap(m)
      val ok = check(m)
      traces.add(
        BugTestTickTrace(
          stepLabel = label,
          tickMs = ticks * 100L,
          inputsSnapshot = inStr,
          outputsSnapshot = outStr,
          internalState = "saved=${m.runtime.savedMemoryValue.formatShort()}, released=${m.runtime.releasedMemoryValue.formatShort()}",
          expected = expected,
          actual = "Saved=${m.runtime.savedMemoryValue.formatShort()}, Out=${(m.runtime.outputs["out"] ?: SignalValue.Unconnected).formatShort()}",
          passed = ok,
        ),
      )
      return next
    }

    var state = stepAndLog("1. Save ALPHA with Rel=FALSE", listOf(v, sav, rst, rel, mem), "Saved=\"ALPHA\", Out=--") {
      it.runtime.savedMemoryValue == SignalValue.StringVal("ALPHA") && it.runtime.outputs["out"] == SignalValue.Unconnected
    }

    state = state.map {
      when (it.id) {
        "sav" -> it.copy(config = it.config.copy(constantBool = false))
        "rel" -> it.copy(config = it.config.copy(constantBool = true))
        else -> it
      }
    }
    state = stepAndLog("2. Trigger Rel=TRUE", state, "Out=\"ALPHA\"") {
      it.runtime.outputs["out"] == SignalValue.StringVal("ALPHA")
    }

    state = state.map { if (it.id == "rel") it.copy(config = it.config.copy(constantBool = false)) else it }
    state = stepAndLog("3. Turn Rel=FALSE (must stay latched!)", state, "Out=\"ALPHA\"") {
      it.runtime.outputs["out"] == SignalValue.StringVal("ALPHA")
    }

    state = state.map {
      when (it.id) {
        "v" -> it.copy(config = it.config.copy(constantString = "BETA"))
        "sav" -> it.copy(config = it.config.copy(constantBool = true))
        else -> it
      }
    }
    state = stepAndLog("4. Save BETA while Rel=FALSE (Out holds ALPHA)", state, "Saved=\"BETA\", Out=\"ALPHA\"") {
      it.runtime.savedMemoryValue == SignalValue.StringVal("BETA") && it.runtime.outputs["out"] == SignalValue.StringVal("ALPHA")
    }

    state = state.map {
      when (it.id) {
        "sav" -> it.copy(config = it.config.copy(constantBool = false))
        "rel" -> it.copy(config = it.config.copy(constantBool = true))
        else -> it
      }
    }
    state = stepAndLog("5. Re-trigger Rel=TRUE (Out updates to BETA)", state, "Out=\"BETA\"") {
      it.runtime.outputs["out"] == SignalValue.StringVal("BETA")
    }

    state = state.map {
      when (it.id) {
        "rel" -> it.copy(config = it.config.copy(constantBool = false))
        "rst" -> it.copy(config = it.config.copy(constantBool = true))
        else -> it
      }
    }
    stepAndLog("6. Rst=TRUE restores Default=\"DEFAULT\"", state, "Saved=\"DEFAULT\", Out=--") {
      it.runtime.savedMemoryValue == SignalValue.StringVal("DEFAULT") && it.runtime.outputs["out"] == SignalValue.Unconnected
    }

    return traces to ticks
  }

  private fun playtestSaveCodecRoundTrip(): List<BugTestTickTrace> {
    val pxComp =
      CircuitComponent(
        id = "px64",
        type = ComponentType.SCREEN_8X8,
        gridX = 0,
        gridY = 0,
        config = ComponentConfig(screen8x8Resolution = 64, screen8x8ColorArgb = 0xFF38BDF8L),
        runtime = ComponentRuntime(litPixels = setOf(0 to 0, 63 to 63)),
      )
    val memComp =
      CircuitComponent(
        id = "mem1",
        type = ComponentType.MEMORY_1BIT,
        gridX = 3,
        gridY = 0,
        config = ComponentConfig(memoryDefaultMode = ConstantMode.NUMBER, memoryDefaultNumber = 99.0),
        runtime =
          ComponentRuntime(
            savedMemoryValue = SignalValue.StringVal("LIVE"),
            releasedMemoryValue = SignalValue.NumberVal(42.0),
          ),
      )
    val snap =
      SavedCircuitSnapshot(
        appVersion = CircuitSaveCodec.CURRENT_APP_VERSION,
        savedAtMs = 123456L,
        components = listOf(pxComp, memComp),
        wires = emptyList(),
      )
    val json = CircuitSaveCodec.encode(snap, "BotTest")
    val decoded = CircuitSaveCodec.decode(json).getOrNull()
    val decPx = decoded?.components?.find { it.id == "px64" }
    val decMem = decoded?.components?.find { it.id == "mem1" }

    val pxOk =
      decPx != null &&
        decPx.config.screen8x8Resolution == 64 &&
        decPx.runtime.litPixels == setOf(0 to 0, 63 to 63)
    val memOk =
      decMem != null &&
        decMem.config.memoryDefaultMode == ConstantMode.NUMBER &&
        approx(decMem.config.memoryDefaultNumber, 99.0) &&
        decMem.runtime.savedMemoryValue == SignalValue.StringVal("LIVE") &&
        decMem.runtime.releasedMemoryValue == SignalValue.NumberVal(42.0)

    return listOf(
      BugTestTickTrace(
        stepLabel = "Encode & Decode 64x Pixel Screen",
        tickMs = 0L,
        inputsSnapshot = "res=64, litPixels={(0,0),(63,63)}",
        outputsSnapshot = "decodedRes=${decPx?.config?.screen8x8Resolution}",
        internalState = "litPixels=${decPx?.runtime?.litPixels}",
        expected = "res=64 & pixels preserved",
        actual = if (pxOk) "Exact match" else "Mismatch",
        passed = pxOk,
      ),
      BugTestTickTrace(
        stepLabel = "Encode & Decode Memory Default + Latched Out",
        tickMs = 0L,
        inputsSnapshot = "default=99, saved=\"LIVE\", released=42",
        outputsSnapshot = "decodedOut=${decMem?.runtime?.releasedMemoryValue?.formatShort()}",
        internalState = "decodedDefault=${decMem?.config?.memoryDefaultSignal()?.formatShort()}",
        expected = "default=99, saved=\"LIVE\", released=42",
        actual = if (memOk) "Exact match" else "Mismatch",
        passed = memOk,
      ),
    )
  }

  private fun playtestUserBoard(
    boardComponents: List<CircuitComponent>,
    boardWires: List<Wire>,
  ): Pair<List<BugTestTickTrace>, Int> {
    val stepped = CircuitSimulator.step(boardComponents, boardWires, System.currentTimeMillis())
    val traces =
      stepped.mapIndexed { idx, comp ->
        val (inStr, outStr) = formatPortMap(comp)
        val hasErr = comp.runtime.divideByZero
        BugTestTickTrace(
          stepLabel = "#${idx + 1} ${comp.type.displayName} @ (${comp.gridX},${comp.gridY})",
          tickMs = 0L,
          inputsSnapshot = inStr,
          outputsSnapshot = outStr,
          internalState =
            when (comp.type) {
              ComponentType.MEMORY_1BIT -> "saved=${comp.runtime.savedMemoryValue.formatShort()}, released=${comp.runtime.releasedMemoryValue.formatShort()}"
              ComponentType.SCREEN_8X8 -> "res=${comp.config.screen8x8Resolution}x, lit=${comp.runtime.litPixels.size}px"
              ComponentType.COUNTER -> "count=${formatNumberClean(comp.runtime.counterValue)}"
              else -> if (hasErr) "divideByZero=TRUE" else "rot=${(comp.rotationSteps % 4) * 90}°"
            },
          expected = "No simulation fault",
          actual = if (hasErr) "ERR: Divide/Power fault" else "OK ($outStr)",
          passed = !hasErr,
        )
      }
    return traces to 1
  }
}
