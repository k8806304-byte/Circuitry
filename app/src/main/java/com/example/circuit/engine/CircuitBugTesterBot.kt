package com.example.circuit.engine

import com.example.circuit.data.CircuitSaveCodec
import com.example.circuit.data.CircuitSaveStorage
import com.example.circuit.data.ManualRepository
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
import com.example.circuit.model.hexToHsv
import com.example.circuit.model.hsvToHex
import com.example.circuit.model.normalizeHexColor
import com.example.circuit.model.parseClipboardToHex
import com.example.circuit.model.parseHexToRgb
import com.example.circuit.model.rgbToHex
import java.io.File
import java.nio.file.Files
import kotlin.math.abs
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.yield

enum class DebuggerCategory(val label: String, val accentHex: Long) {
  BACKEND("Backend", 0xFF38BDF8L),
  DISPLAYS("Displays", 0xFFFFFFFFL),
  MATH("Math", 0xFF00E676L),
  GATES("Gates", 0xFFFF9100L),
  CONTROL("Control", 0xFFFFAB40L),
  STRING("String", 0xFFFFC107L),
  MEMORY("Memory", 0xFF22D3EEL),
  COLOR("Color", 0xFFFF5E14L),
  VECTOR2("Vector2", 0xFFA855F7L),
  SENSORS("Sensors", 0xFF4ADE80L),
  UI("UI", 0xFF38BDF8L),
  SUBSYSTEMS("Subsystems & Tools", 0xFF4ADE80L),
}

fun ComponentCategory.toDebuggerCategory(): DebuggerCategory =
  when (this) {
    ComponentCategory.DISPLAYS -> DebuggerCategory.DISPLAYS
    ComponentCategory.MATH -> DebuggerCategory.MATH
    ComponentCategory.GATES -> DebuggerCategory.GATES
    ComponentCategory.CONTROL -> DebuggerCategory.CONTROL
    ComponentCategory.STRING -> DebuggerCategory.STRING
    ComponentCategory.MEMORY -> DebuggerCategory.MEMORY
    ComponentCategory.COLOR -> DebuggerCategory.COLOR
    ComponentCategory.VECTOR2 -> DebuggerCategory.VECTOR2
    ComponentCategory.SENSORS -> DebuggerCategory.SENSORS
    ComponentCategory.UI -> DebuggerCategory.UI
  }

data class BugTestTickTrace(
  val stepLabel: String,
  val tickMs: Long,
  val inputsSnapshot: String,
  val outputsSnapshot: String,
  val internalState: String,
  val expected: String,
  val actual: String,
  val passed: Boolean,
  val taskAspect: String = "Core",
)

data class BugTestEntry(
  val id: String,
  val category: DebuggerCategory,
  val phase: String,
  val title: String,
  val componentType: ComponentType? = null,
  val passed: Boolean,
  val summary: String,
  val durationMs: Long,
  val traces: List<BugTestTickTrace>,
  val tags: List<String> = emptyList(),
)

data class BugTestProgress(
  val completedTests: Int,
  val totalTests: Int,
  val currentCategory: DebuggerCategory,
  val currentPhase: String,
  val currentTarget: String,
  val currentTaskDetail: String = "",
  val ticksSimulated: Int,
  val passedSoFar: Int,
  val failedSoFar: Int,
  val combosTestedSoFar: Int = 0,
  val totalConnectionCombos: Int = CircuitBugTesterBot.totalConnectionCombinations(),
) {
  val fraction: Float
    get() = if (totalTests <= 0) 0f else (completedTests.toFloat() / totalTests.toFloat()).coerceIn(0f, 1f)
}

data class BugTestReport(
  val startedAtMs: Long,
  val durationMs: Long,
  val totalTicksSimulated: Int,
  val entries: List<BugTestEntry>,
  val appVersion: String = CircuitSaveCodec.CURRENT_APP_VERSION,
) {
  val passedCount: Int = entries.count { it.passed }
  val failedCount: Int = entries.count { !it.passed }
  val allPassed: Boolean = failedCount == 0

  fun entriesForCategory(category: DebuggerCategory?): List<BugTestEntry> =
    if (category == null) entries else entries.filter { it.category == category }

  fun toDetailedTextLog(): String {
    val sb = StringBuilder(16384)
    sb.appendLine("=== CIRCUITRY V$appVersion DEBUGGER PLAYTEST & BACKEND LOG ===")
    sb.appendLine(
      "Duration: ${durationMs}ms | Suites: ${entries.size} | Components: ${ComponentType.entries.size}/${ComponentType.entries.size} | Passed: $passedCount | Failed: $failedCount | Ticks: $totalTicksSimulated",
    )
    sb.appendLine()
    for (cat in DebuggerCategory.entries) {
      val catEntries = entries.filter { it.category == cat }
      if (catEntries.isEmpty()) continue
      val catPass = catEntries.count { it.passed }
      sb.appendLine("------------------------------------------------------------")
      sb.appendLine("CATEGORY: ${cat.label.uppercase()} ($catPass/${catEntries.size} passed)")
      sb.appendLine("------------------------------------------------------------")
      for (entry in catEntries) {
        val badge = if (entry.passed) "[PASS]" else "[FAIL]"
        sb.appendLine("$badge [${entry.phase}] ${entry.title} (${entry.durationMs}ms)")
        sb.appendLine("  Summary: ${entry.summary}")
        for (trace in entry.traces) {
          val tBadge = if (trace.passed) "OK" else "FAIL"
          sb.appendLine("  - [$tBadge][${trace.taskAspect}] ${trace.stepLabel} @ t=${trace.tickMs}ms")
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
    }
    return sb.toString()
  }
}

object CircuitBugTesterBot {

  const val COMBOS_PER_COMPONENT = 10
  const val CONFIG_COMBOS_PER_COMPONENT = 5
  const val CROSS_MULTIPLIER = 4

  fun totalCrossCombosPerComponent(): Int = ComponentType.entries.size * CROSS_MULTIPLIER

  fun totalConnectionCombinations(): Int =
    ComponentType.entries.size * (COMBOS_PER_COMPONENT + CONFIG_COMBOS_PER_COMPONENT + totalCrossCombosPerComponent())

  fun expectedTotalSuites(hasBoard: Boolean): Int =
    5 + ComponentType.entries.size + 4 + if (hasBoard) 1 else 0

  suspend fun runFullPlaytest(
    boardComponents: List<CircuitComponent> = emptyList(),
    boardWires: List<Wire> = emptyList(),
    savesDir: File? = null,
    stepDelayMs: Long = 0L,
    onProgress: suspend (BugTestProgress) -> Unit = {},
  ): BugTestReport {
    val startedAt = System.currentTimeMillis()
    val entries = mutableListOf<BugTestEntry>()
    var totalTicks = 0
    var totalCombosTested = 0
    val expectedCombos = totalConnectionCombinations()
    val hasBoard = boardComponents.isNotEmpty()
    val totalTests = expectedTotalSuites(hasBoard)

    suspend fun emitProgress(
      category: DebuggerCategory,
      phase: String,
      target: String,
      detail: String = "",
    ) {
      onProgress(
        BugTestProgress(
          completedTests = entries.size,
          totalTests = totalTests,
          currentCategory = category,
          currentPhase = phase,
          currentTarget = target,
          currentTaskDetail = detail,
          ticksSimulated = totalTicks,
          passedSoFar = entries.count { it.passed },
          failedSoFar = entries.count { !it.passed },
          combosTestedSoFar = totalCombosTested,
          totalConnectionCombos = expectedCombos,
        ),
      )
      yield()
      if (stepDelayMs > 0L) delay(stepDelayMs)
    }

    // 1. BACKEND DIAGNOSTICS (Storage, Codec Compatibility, Manual & Model Integrity, Simulator Safety)
    emitProgress(
      DebuggerCategory.BACKEND,
      "Backend: Storage",
      "Slot Files & Isolated Write Probe",
      "Checking 3-slot persistence & export integrity",
    )
    run {
      val tStart = System.currentTimeMillis()
      val traces = playtestBackendStorage(savesDir)
      val allOk = traces.all { it.passed }
      entries.add(
        BugTestEntry(
          id = "backend_storage_slots",
          category = DebuggerCategory.BACKEND,
          phase = "Backend: Storage",
          title = "Save Slot Backend & File I/O Probe",
          passed = allOk,
          summary =
            if (allOk) "Verified live slot integrity + full write/load/export/delete backend probe."
            else "${traces.count { !it.passed }} backend storage check(s) failed.",
          durationMs = (System.currentTimeMillis() - tStart).coerceAtLeast(1L),
          traces = traces,
          tags = listOf("Backend", "Persistence"),
        ),
      )
    }

    emitProgress(
      DebuggerCategory.BACKEND,
      "Backend: Codec",
      "V1.0 - V1.9 JSON Compatibility",
      "Testing Constant RGB, 8x8 Vec2 Input, 2-Pos Distance, Combiner, Color, 8MEM & legacy load",
    )
    run {
      val tStart = System.currentTimeMillis()
      val traces = playtestSaveCodecRoundTrip()
      val allOk = traces.all { it.passed }
      entries.add(
        BugTestEntry(
          id = "backend_codec_compat",
          category = DebuggerCategory.BACKEND,
          phase = "Backend: Codec",
          title = "Save/Load Codec V1.0–V1.9 & Error Handling",
          passed = allOk,
          summary =
            if (allOk) "Verified V1.9 Constant RGB, 8x8 Vector2 mode, 2-Pos Distance, legacy \"in\"->\"a\" migration, Color, 8-Bit Memory, V1.0 load, and corrupt JSON defense."
            else "${traces.count { !it.passed }} codec check(s) failed.",
          durationMs = (System.currentTimeMillis() - tStart).coerceAtLeast(1L),
          traces = traces,
          tags = listOf("Backend", "Codec"),
        ),
      )
    }

    emitProgress(
      DebuggerCategory.BACKEND,
      "Backend: Schema & Manual",
      "All ${ComponentType.entries.size} Component Schemas",
      "Auditing port specs, coordinates, and Manual Repository coverage",
    )
    run {
      val tStart = System.currentTimeMillis()
      val traces = playtestBackendModelAndManual()
      val allOk = traces.all { it.passed }
      entries.add(
        BugTestEntry(
          id = "backend_manual_model",
          category = DebuggerCategory.BACKEND,
          phase = "Backend: Schema & Manual",
          title = "Model Schema & Manual Coverage (${ComponentType.entries.size} parts)",
          passed = allOk,
          summary =
            if (allOk) "All ${ComponentType.entries.size} components have valid ports and complete Manual entries."
            else "${traces.count { !it.passed }} schema/manual issue(s) found.",
          durationMs = (System.currentTimeMillis() - tStart).coerceAtLeast(1L),
          traces = traces,
          tags = listOf("Backend", "Manual"),
        ),
      )
    }

    emitProgress(
      DebuggerCategory.BACKEND,
      "Backend: Simulator",
      "Determinism & Dangling Wire Safety",
      "Verifying empty canvas, stale wires, and deterministic repeats",
    )
    run {
      val tStart = System.currentTimeMillis()
      val (traces, simTicks) = playtestBackendSimulatorSafety()
      totalTicks += simTicks
      val allOk = traces.all { it.passed }
      entries.add(
        BugTestEntry(
          id = "backend_sim_safety",
          category = DebuggerCategory.BACKEND,
          phase = "Backend: Simulator",
          title = "Simulator Safety, Bounds & Determinism",
          passed = allOk,
          summary =
            if (allOk) "Verified empty board, orphan wire tolerance, and deterministic evaluation."
            else "Simulator safety assertion failed.",
          durationMs = (System.currentTimeMillis() - tStart).coerceAtLeast(1L),
          traces = traces,
          tags = listOf("Backend", "Engine"),
        ),
      )
    }

    emitProgress(
      DebuggerCategory.BACKEND,
      "Backend: Deep Accuracy",
      "200-Tick Precision & Rogue-Wire Stress",
      "Verifying 3-decimal drift immunity, memory cycles & improper wire rejection",
    )
    run {
      val tStart = System.currentTimeMillis()
      val (traces, deepTicks) = playtestDeepPrecisionAndStress()
      totalTicks += deepTicks
      val allOk = traces.all { it.passed }
      entries.add(
        BugTestEntry(
          id = "backend_deep_accuracy",
          category = DebuggerCategory.BACKEND,
          phase = "Backend: Deep Accuracy",
          title = "Extended Precision & Rogue-Wire Isolation ($deepTicks ticks)",
          passed = allOk,
          summary =
            if (allOk) "Verified zero drift over 120 pipeline ticks, 50 memory latches, and illegal-wire isolation."
            else "Deep accuracy stress check detected failure(s).",
          durationMs = (System.currentTimeMillis() - tStart).coerceAtLeast(1L),
          traces = traces,
          tags = listOf("Backend", "Accuracy"),
        ),
      )
    }

    // 2. ALL COMPONENTS BY CATEGORY (Core + Reaction + Adaptability + 10 Random In/Out Wiring Combos + 5 Config Combos + 1×N×4 Cross-Component Matrix)
    val crossPerComp = totalCrossCombosPerComponent()
    for (type in ComponentType.entries) {
      val dbgCategory = type.category.toDebuggerCategory()
      val phase = "Component: ${type.category.displayName}"
      emitProgress(
        dbgCategory,
        phase,
        type.displayName,
        "Running Core + 10 Random Wiring + $CONFIG_COMBOS_PER_COMPONENT Config + $crossPerComp Cross checks",
      )
      val tStart = System.currentTimeMillis()
      val (coreTraces, ticksUsed) = playtestSingleComponent(type)
      totalTicks += ticksUsed

      val (comboTraces, comboTicks) =
        playtestTenConnectionCombinations(type) { doneInComp ->
          totalCombosTested++
          if (doneInComp % 5 == 0 || doneInComp == COMBOS_PER_COMPONENT) {
            onProgress(
              BugTestProgress(
                completedTests = entries.size,
                totalTests = totalTests,
                currentCategory = dbgCategory,
                currentPhase = phase,
                currentTarget = type.displayName,
                currentTaskDetail = "Random Wiring: $doneInComp/$COMBOS_PER_COMPONENT • Config: 0/$CONFIG_COMBOS_PER_COMPONENT",
                ticksSimulated = totalTicks + doneInComp,
                passedSoFar = entries.count { it.passed },
                failedSoFar = entries.count { !it.passed },
                combosTestedSoFar = totalCombosTested,
                totalConnectionCombos = expectedCombos,
              ),
            )
            yield()
            if (stepDelayMs > 0L) delay((stepDelayMs / 4).coerceAtLeast(2L))
          }
        }
      totalTicks += comboTicks

      val (configTraces, configTicks) =
        playtestFiveConfigCombinations(type) { doneCfg ->
          totalCombosTested++
          if (doneCfg == CONFIG_COMBOS_PER_COMPONENT) {
            onProgress(
              BugTestProgress(
                completedTests = entries.size,
                totalTests = totalTests,
                currentCategory = dbgCategory,
                currentPhase = phase,
                currentTarget = type.displayName,
                currentTaskDetail = "Config Combos: $doneCfg/$CONFIG_COMBOS_PER_COMPONENT • Cross-Matrix: 0/$crossPerComp",
                ticksSimulated = totalTicks + doneCfg,
                passedSoFar = entries.count { it.passed },
                failedSoFar = entries.count { !it.passed },
                combosTestedSoFar = totalCombosTested,
                totalConnectionCombos = expectedCombos,
              ),
            )
            yield()
          }
        }
      totalTicks += configTicks

      val (crossTraces, crossTicks, crossProperCount, crossImproperCount) =
        playtestCrossComponentCombinations(type) { doneCross, peerLabel ->
          totalCombosTested++
          if (doneCross % 38 == 0 || doneCross == crossPerComp) {
            onProgress(
              BugTestProgress(
                completedTests = entries.size,
                totalTests = totalTests,
                currentCategory = dbgCategory,
                currentPhase = phase,
                currentTarget = type.displayName,
                currentTaskDetail = "Cross-Matrix: $doneCross/$crossPerComp ($peerLabel)",
                ticksSimulated = totalTicks + doneCross,
                passedSoFar = entries.count { it.passed },
                failedSoFar = entries.count { !it.passed },
                combosTestedSoFar = totalCombosTested,
                totalConnectionCombos = expectedCombos,
              ),
            )
            yield()
            if (stepDelayMs > 0L) delay(2L)
          }
        }
      totalTicks += crossTicks

      val traces = coreTraces + comboTraces + configTraces + crossTraces
      val allOk = traces.all { it.passed }
      val properCount =
        comboTraces.count { it.taskAspect == "Proper" } +
          configTraces.count { it.taskAspect == "ConfigProper" } +
          crossProperCount
      val improperCount =
        comboTraces.count { it.taskAspect == "Improper" } +
          configTraces.count { it.taskAspect == "ConfigImproper" } +
          crossImproperCount
      val totalCompCombos = COMBOS_PER_COMPONENT + CONFIG_COMBOS_PER_COMPONENT + crossPerComp
      val summary =
        if (allOk) {
          "Passed ${coreTraces.size} core + $totalCompCombos checks ($properCount Proper / $improperCount Improper across wiring, config & ${ComponentType.entries.size} peers) in ${ticksUsed + comboTicks + configTicks + crossTicks} ticks."
        } else {
          "${traces.count { !it.passed }} of ${traces.size} trace(s) failed!"
        }
      entries.add(
        BugTestEntry(
          id = "comp_${type.name.lowercase()}",
          category = dbgCategory,
          phase = phase,
          title = "${type.displayName} (${type.shortLabel})",
          componentType = type,
          passed = allOk,
          summary = summary,
          durationMs = (System.currentTimeMillis() - tStart).coerceAtLeast(1L),
          traces = traces,
          tags = (coreTraces.map { it.taskAspect } + listOf("Proper", "Improper", "Config", "CrossMatrix")).distinct(),
        ),
      )
    }

    // 3. SUBSYSTEMS & TOOLS (Wiring Matrix, Properties/Wiring Tools Chain, 64x64 Matrix, Memory Sticky)
    emitProgress(
      DebuggerCategory.SUBSYSTEMS,
      "Subsystem: Wiring",
      "Signal, Mux & Direction Matrix",
      "Testing type locks, direction locks & self-wire rules",
    )
    run {
      val tStart = System.currentTimeMillis()
      val traces = playtestWiringMatrix()
      val allOk = traces.all { it.passed }
      entries.add(
        BugTestEntry(
          id = "sub_wiring_matrix",
          category = DebuggerCategory.SUBSYSTEMS,
          phase = "Subsystem: Wiring",
          title = "Wiring Validation Rules Matrix",
          passed = allOk,
          summary =
            if (allOk) "Verified ${traces.size} port/direction/Universal/Mux wiring rules."
            else "${traces.count { !it.passed }} wiring rule(s) failed.",
          durationMs = (System.currentTimeMillis() - tStart).coerceAtLeast(1L),
          traces = traces,
          tags = listOf("Tools", "Wiring"),
        ),
      )
    }

    emitProgress(
      DebuggerCategory.SUBSYSTEMS,
      "Tools: Properties & Wiring",
      "Adaptability & Flexibility Pipeline",
      "Mutating properties, rewiring live chains & testing 0°–270° rotation",
    )
    run {
      val tStart = System.currentTimeMillis()
      val (traces, ticksUsed) = playtestToolAdaptabilityAndFlexibility()
      totalTicks += ticksUsed
      val allOk = traces.all { it.passed }
      entries.add(
        BugTestEntry(
          id = "sub_tool_automation",
          category = DebuggerCategory.SUBSYSTEMS,
          phase = "Tools: Properties & Wiring",
          title = "Integrated Chain, Reaction, Adaptability & Flexibility",
          passed = allOk,
          summary =
            if (allOk) "Verified end-to-end 7-part pipeline, live tool reconfig/rewire, and 360° rotation across $ticksUsed ticks."
            else "${traces.count { !it.passed }} integration/tool check(s) failed.",
          durationMs = (System.currentTimeMillis() - tStart).coerceAtLeast(1L),
          traces = traces,
          tags = listOf("Tools", "Reaction", "Adaptability", "Flexibility"),
        ),
      )
    }

    emitProgress(
      DebuggerCategory.DISPLAYS,
      "Subsystem: Display",
      "8x–64x Matrix Sweep (4,096 px)",
      "Sweeping resolution switching & coordinate trails",
    )
    run {
      val tStart = System.currentTimeMillis()
      val (traces, ticksUsed) = playtestPixelScreenAllResolutions { subTarget, ticks ->
        onProgress(
          BugTestProgress(
            completedTests = entries.size,
            totalTests = totalTests,
            currentCategory = DebuggerCategory.DISPLAYS,
            currentPhase = "Subsystem: Display",
            currentTarget = subTarget,
            currentTaskDetail = "Pixel matrix stress sweep",
            ticksSimulated = totalTicks + ticks,
            passedSoFar = entries.count { it.passed },
            failedSoFar = entries.count { !it.passed },
            combosTestedSoFar = totalCombosTested,
            totalConnectionCombos = expectedCombos,
          ),
        )
        yield()
      }
      totalTicks += ticksUsed
      val allOk = traces.all { it.passed }
      entries.add(
        BugTestEntry(
          id = "sub_pixel_resolutions",
          category = DebuggerCategory.DISPLAYS,
          phase = "Subsystem: Display",
          title = "Pixel Screen 8x / 16x / 32x / 64x Sweep",
          componentType = ComponentType.SCREEN_8X8,
          passed = allOk,
          summary =
            if (allOk) "Verified 8x, 16x, 32x, and full 64x64 (4,096 pixels) across $ticksUsed ticks."
            else "Resolution pixel sweep detected failure(s).",
          durationMs = (System.currentTimeMillis() - tStart).coerceAtLeast(1L),
          traces = traces,
          tags = listOf("Flexibility", "Adaptability"),
        ),
      )
    }

    emitProgress(
      DebuggerCategory.MEMORY,
      "Subsystem: Memory",
      "Sticky Release & Default Reset",
      "Testing permanent storage, deferred re-release & reset defaults",
    )
    run {
      val tStart = System.currentTimeMillis()
      val (traces, ticksUsed) = playtestMemoryStickyLifecycle()
      totalTicks += ticksUsed
      val allOk = traces.all { it.passed }
      entries.add(
        BugTestEntry(
          id = "sub_memory_sticky",
          category = DebuggerCategory.MEMORY,
          phase = "Subsystem: Memory",
          title = "1-Bit Memory Sticky Rel & Default Reset",
          componentType = ComponentType.MEMORY_1BIT,
          passed = allOk,
          summary =
            if (allOk) "Verified sticky Rel latch, deferred update, and custom Default reset."
            else "Memory lifecycle test failed.",
          durationMs = (System.currentTimeMillis() - tStart).coerceAtLeast(1L),
          traces = traces,
          tags = listOf("Reaction", "Adaptability"),
        ),
      )
    }

    // 4. LIVE USER BOARD AUDIT (when canvas has placed components)
    if (hasBoard) {
      emitProgress(
        DebuggerCategory.SUBSYSTEMS,
        "Live Board Audit",
        "${boardComponents.size} placed component(s)",
        "Inspecting active canvas wiring & runtime stability",
      )
      val tStart = System.currentTimeMillis()
      val (traces, ticksUsed) = playtestUserBoard(boardComponents, boardWires)
      totalTicks += ticksUsed
      val allOk = traces.all { it.passed }
      entries.add(
        BugTestEntry(
          id = "live_board_audit",
          category = DebuggerCategory.SUBSYSTEMS,
          phase = "Live Board Audit",
          title = "Active Canvas Board (${boardComponents.size} parts, ${boardWires.size} wires)",
          passed = allOk,
          summary =
            if (allOk) "Verified ${boardComponents.size} live component(s) cleanly across stability ticks."
            else "Detected ${traces.count { !it.passed }} warning(s) on active canvas.",
          durationMs = (System.currentTimeMillis() - tStart).coerceAtLeast(1L),
          traces = traces,
          tags = listOf("Live", "Tools"),
        ),
      )
    }

    val finishedAt = System.currentTimeMillis()
    onProgress(
      BugTestProgress(
        completedTests = entries.size,
        totalTests = totalTests,
        currentCategory = DebuggerCategory.SUBSYSTEMS,
        currentPhase = "Complete",
        currentTarget = "Debugger Finished",
        currentTaskDetail = "${entries.size} suites • $totalCombosTested combos verified",
        ticksSimulated = totalTicks,
        passedSoFar = entries.count { it.passed },
        failedSoFar = entries.count { !it.passed },
        combosTestedSoFar = totalCombosTested,
        totalConnectionCombos = expectedCombos,
      ),
    )

    return BugTestReport(
      startedAtMs = startedAt,
      durationMs = (finishedAt - startedAt).coerceAtLeast(1L),
      totalTicksSimulated = totalTicks,
      entries = entries,
      appVersion = CircuitSaveCodec.CURRENT_APP_VERSION,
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

  private fun playtestBackendStorage(savesDir: File?): List<BugTestTickTrace> {
    val traces = mutableListOf<BugTestTickTrace>()

    if (savesDir != null) {
      val liveStorage = CircuitSaveStorage(savesDir)
      val slots = liveStorage.listSlots()
      val nonEmpty = slots.filter { !it.isEmpty }
      val loadedAll =
        nonEmpty.all { info ->
          liveStorage.loadFromSlot(info.slotIndex).isSuccess
        }
      traces.add(
        BugTestTickTrace(
          stepLabel = "Audit existing User Save Slots (1..3)",
          tickMs = 0L,
          inputsSnapshot = "dir=${savesDir.name}, occupiedSlots=${nonEmpty.map { it.slotIndex }}",
          outputsSnapshot = "totalSlots=${slots.size}, readable=${loadedAll}",
          internalState = slots.joinToString("; ") { s ->
            if (s.isEmpty) "Slot${s.slotIndex}:Empty"
            else "Slot${s.slotIndex}:${s.componentCount}p/${s.wireCount}w(v${s.appVersion})"
          },
          expected = "3 slots listed & all occupied slots decode cleanly",
          actual = if (slots.size == 3 && loadedAll) "All valid" else "Corrupt slot",
          passed = slots.size == 3 && loadedAll,
          taskAspect = "Backend",
        ),
      )
    }

    val probeRoot =
      if (savesDir != null) {
        File(savesDir.parentFile ?: savesDir, "_debugger_probe_${System.currentTimeMillis()}")
      } else {
        Files.createTempDirectory("circuitry_dbg_backend").toFile()
      }

    try {
      val probeStorage = CircuitSaveStorage(probeRoot)
      val emptySlots = probeStorage.listSlots()
      val initOk = emptySlots.size == 3 && emptySlots.all { it.isEmpty }
      traces.add(
        BugTestTickTrace(
          stepLabel = "Initialize fresh 3-slot storage directory",
          tickMs = 0L,
          inputsSnapshot = "probeDir=${probeRoot.name}",
          outputsSnapshot = "slots=${emptySlots.size}, empty=${emptySlots.count { it.isEmpty }}",
          internalState = "writable=${probeRoot.canWrite()}",
          expected = "3 empty slots",
          actual = "${emptySlots.size} slots (${emptySlots.count { it.isEmpty }} empty)",
          passed = initOk,
          taskAspect = "Backend",
        ),
      )

      val mux =
        CircuitComponent(
          id = "m_probe",
          type = ComponentType.MUX,
          gridX = 4,
          gridY = 2,
          rotationSteps = 1,
        )
      val cat =
        CircuitComponent(
          id = "s_probe",
          type = ComponentType.STRING_CONCAT,
          gridX = 8,
          gridY = 2,
          config = ComponentConfig(constStrA = "DBG_", constStrB = "OK"),
        )
      val snap =
        SavedCircuitSnapshot(
          appVersion = CircuitSaveCodec.CURRENT_APP_VERSION,
          savedAtMs = 999999L,
          cameraOffsetX = 42.5f,
          cameraOffsetY = -18.25f,
          zoom = 1.25f,
          components = listOf(mux, cat),
          wires = emptyList(),
        )

      val saveRes = probeStorage.saveToSlot(3, snap)
      val loadRes = probeStorage.loadFromSlot(3)
      val exportRes = probeStorage.encodeSlotForDownload(3)
      val loadedSnap = loadRes.getOrNull()
      val loadedCat = loadedSnap?.components?.find { it.id == "s_probe" }
      val loadedMux = loadedSnap?.components?.find { it.id == "m_probe" }
      val writeLoadOk =
        saveRes.isSuccess &&
          loadRes.isSuccess &&
          exportRes.isSuccess &&
          loadedCat?.config?.constStrA == "DBG_" &&
          loadedCat.config.constStrB == "OK" &&
          loadedMux?.type == ComponentType.MUX &&
          loadedMux.rotationSteps == 1

      traces.add(
        BugTestTickTrace(
          stepLabel = "Write -> List -> Load -> Export Slot 3 Probe",
          tickMs = 0L,
          inputsSnapshot = "2 parts (MUX rot=90°, CONCAT \"DBG_\"+\"OK\")",
          outputsSnapshot = "loaded=${loadedSnap?.components?.size ?: 0}, exportLen=${exportRes.getOrNull()?.length ?: 0}",
          internalState = "constStrA=${loadedCat?.config?.constStrA}, muxRot=${loadedMux?.rotationSteps}",
          expected = "Exact write/load/export preservation",
          actual = if (writeLoadOk) "Exact match" else "Storage probe failure",
          passed = writeLoadOk,
          taskAspect = "Backend",
        ),
      )

      val delRes = probeStorage.deleteSlot(3)
      val afterDel = probeStorage.listSlots().first { it.slotIndex == 3 }
      traces.add(
        BugTestTickTrace(
          stepLabel = "Delete Slot 3 & Verify Cleanup",
          tickMs = 0L,
          inputsSnapshot = "deleteSlot(3)",
          outputsSnapshot = "isEmpty=${afterDel.isEmpty}",
          internalState = "delSuccess=${delRes.isSuccess}",
          expected = "Slot 3 empty after delete",
          actual = if (delRes.isSuccess && afterDel.isEmpty) "Cleared cleanly" else "Remained present",
          passed = delRes.isSuccess && afterDel.isEmpty,
          taskAspect = "Backend",
        ),
      )
    } finally {
      probeRoot.deleteRecursively()
    }

    return traces
  }

  private fun playtestBackendModelAndManual(): List<BugTestTickTrace> {
    val invalidPorts = mutableListOf<String>()
    val missingManuals = mutableListOf<String>()
    val duplicateNames =
      ComponentType.entries
        .groupBy { it.displayName }
        .filter { it.value.size > 1 }
        .keys

    for (type in ComponentType.entries) {
      if (type.ports.isEmpty() || type.ports.map { it.id }.distinct().size != type.ports.size) {
        invalidPorts.add(type.name)
      }
      if (type.ports.any { it.normX !in 0f..1f || it.normY !in 0f..1f }) {
        invalidPorts.add("${type.name}(bounds)")
      }
      val manual = ManualRepository.getEntry(type)
      if (
        manual.type != type ||
          manual.explanation.isBlank() ||
          manual.formula.isBlank() ||
          manual.computations.isEmpty() ||
          manual.futureUseRecipe.isBlank()
      ) {
        missingManuals.add(type.name)
      }
    }

    val glossary = ManualRepository.shortenedIoGlossary
    val requiredTokens = listOf("Str", "Num", "A / B", "Bool", "Uni", "Srcstr", "Ind", "Vec2", "Rgb", "Hx")
    val missingTokens = requiredTokens.filter { tok -> glossary.none { it.symbol == tok && it.meaning.isNotBlank() } }
    val categoriesActiveOk =
      ComponentCategory.entries.all { cat ->
        !cat.isUpcoming && ComponentType.entries.any { it.category == cat }
      }
    val v19SignalsOk =
      SignalType.STRING.displayName == "Str" &&
        SignalType.RGB.displayName == "Rgb" &&
        SignalType.HEX_COLOR.displayName == "Hx" &&
        ComponentType.SCREEN.ports.first { it.id == "color" }.accepts(SignalType.RGB) &&
        ComponentType.SCREEN_8X8.ports.first { it.id == "color" }.accepts(SignalType.RGB) &&
        ComponentType.LAMP.ports.first { it.id == "color" }.accepts(SignalType.RGB) &&
        !ComponentType.HEX_ENCODER.ports.first { it.id == "in" }.accepts(SignalType.HEX_COLOR)

    // V1.8/V1.9 Color helper & HSV/RGB translation audit
    val rgbTuple = parseHexToRgb("#38BDF8")
    val hexBack = rgbTuple?.let { rgbToHex(it.first, it.second, it.third) }
    val hsvTri = hexToHsv("#FF9100")
    val hexFromHsv = hsvToHex(hsvTri.first, hsvTri.second, hsvTri.third)
    val clipHex = parseClipboardToHex("RGB(56, 189, 248)")
    val clipHexShort = parseClipboardToHex("#3bf")
    val colorEngineOk =
      rgbTuple == Triple(56, 189, 248) &&
        hexBack == "#38BDF8" &&
        hexFromHsv == "#FF9100" &&
        normalizeHexColor("22d3ee") == "#22D3EE" &&
        clipHex == "#38BDF8" &&
        clipHexShort == "#33BBFF"

    return listOf(
      BugTestTickTrace(
        stepLabel = "All ${ComponentType.entries.size} Component Port & Grid Specs + V1.9 Signals",
        tickMs = 0L,
        inputsSnapshot = "count=${ComponentType.entries.size}, categories=${ComponentCategory.entries.size}",
        outputsSnapshot = "invalidPorts=$invalidPorts, dupNames=$duplicateNames, v19Signals=$v19SignalsOk",
        internalState = "Str/Rgb/Hx names & dual Rgb/Hx ports=$v19SignalsOk, V2CMB=${ComponentType.entries.contains(ComponentType.VECTOR2_COMBINER)}",
        expected = "0 invalid ports, 0 duplicate names, all categories active, V1.9 dual Rgb/Hx active",
        actual = if (invalidPorts.isEmpty() && duplicateNames.isEmpty() && categoriesActiveOk && v19SignalsOk) "All valid" else "Errors found",
        passed = invalidPorts.isEmpty() && duplicateNames.isEmpty() && categoriesActiveOk && v19SignalsOk,
        taskAspect = "Backend",
      ),
      BugTestTickTrace(
        stepLabel = "ManualRepository Coverage & Shortened I/O Glossary",
        tickMs = 0L,
        inputsSnapshot = "requested=${ComponentType.entries.size} entries + ${requiredTokens.size} glossary tokens",
        outputsSnapshot = "missingManuals=$missingManuals, missingTokens=$missingTokens",
        internalState = "computations, futureUse & shortenedIoGlossary(${glossary.size}) verified",
        expected = "100% manual & glossary coverage",
        actual =
          if (missingManuals.isEmpty() && missingTokens.isEmpty()) {
            "${ComponentType.entries.size}/${ComponentType.entries.size} + ${glossary.size} tokens complete"
          } else {
            "Missing manuals=$missingManuals tokens=$missingTokens"
          },
        passed = missingManuals.isEmpty() && missingTokens.isEmpty(),
        taskAspect = "Backend",
      ),
      BugTestTickTrace(
        stepLabel = "V1.9 Color Engine (RGB <-> Hex, HSV Wheel, Clipboard Parser)",
        tickMs = 0L,
        inputsSnapshot = "#38BDF8, HSV(#FF9100), clip=\"RGB(56, 189, 248)\", clip=\"#3bf\"",
        outputsSnapshot = "hexBack=$hexBack, hsvBack=$hexFromHsv, clipHex=$clipHex",
        internalState = "rgbTuple=$rgbTuple, clipShort=$clipHexShort",
        expected = "All Hex/RGB/HSV/Clipboard conversions exact",
        actual = if (colorEngineOk) "Exact match" else "Color conversion mismatch",
        passed = colorEngineOk,
        taskAspect = "Backend",
      ),
    )
  }

  private fun playtestBackendSimulatorSafety(): Pair<List<BugTestTickTrace>, Int> {
    var ticks = 0
    val emptyRes = CircuitSimulator.step(emptyList(), emptyList(), 100L)
    ticks++

    val add = CircuitComponent(id = "a1", type = ComponentType.ADD, gridX = 0, gridY = 0, config = ComponentConfig(constA = 3.0, constB = 4.0))
    val danglingWires =
      listOf(
        Wire("bad1", "missing_src", "out", "a1", "a"),
        Wire("bad2", "a1", "out", "missing_dst", "in"),
      )
    val safeRes = CircuitSimulator.step(listOf(add), danglingWires, 200L)
    ticks++
    val addVal = (safeRes.first().runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN

    // Determinism check: identical inputs + timestamp produce identical outputs
    val d1 = CircuitSimulator.step(listOf(add), emptyList(), 300L).first().runtime.outputs["out"]
    val d2 = CircuitSimulator.step(listOf(add), emptyList(), 300L).first().runtime.outputs["out"]
    ticks += 2

    return listOf(
      BugTestTickTrace(
        stepLabel = "Empty board step safety",
        tickMs = 100L,
        inputsSnapshot = "0 components, 0 wires",
        outputsSnapshot = "resultSize=${emptyRes.size}",
        internalState = "",
        expected = "empty list, no exception",
        actual = "size=${emptyRes.size}",
        passed = emptyRes.isEmpty(),
        taskAspect = "Backend",
      ),
      BugTestTickTrace(
        stepLabel = "Orphan wire tolerance & fallback to constA/B",
        tickMs = 200L,
        inputsSnapshot = "2 dangling wires to/from missing IDs",
        outputsSnapshot = "Add Out=${formatNumberClean(addVal)}",
        internalState = "fallback A=3, B=4",
        expected = "Out=7 without crash",
        actual = "Out=${formatNumberClean(addVal)}",
        passed = approx(addVal, 7.0),
        taskAspect = "Backend",
      ),
      BugTestTickTrace(
        stepLabel = "Deterministic repeated evaluation",
        tickMs = 300L,
        inputsSnapshot = "identical snapshot x2",
        outputsSnapshot = "d1=${d1?.formatShort()}, d2=${d2?.formatShort()}",
        internalState = "",
        expected = "d1 == d2",
        actual = if (d1 == d2) "Deterministic match" else "Diverged",
        passed = d1 == d2,
        taskAspect = "Backend",
      ),
    ) to ticks
  }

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
      taskAspect: String = "Core",
      check: (CircuitComponent) -> Pair<Boolean, String>,
    ): List<CircuitComponent> {
      val stepped = CircuitSimulator.step(comps, wires, tickMs)
      ticks++
      val target = stepped.first { it.id == targetId }
      val (inStr, outStr) = formatPortMap(target)
      val (ok, actualText) = check(target)
      val stateStr =
        when (target.type) {
          ComponentType.COUNTER ->
            "val=${formatNumberClean(target.runtime.counterValue)}, step=${formatNumberClean(target.config.counterStep)}, def=${formatNumberClean(target.config.counterDefault)}"
          ComponentType.MEMORY_1BIT ->
            "saved=${target.runtime.savedMemoryValue.formatShort()}, released=${target.runtime.releasedMemoryValue.formatShort()}, def=${target.config.memoryDefaultSignal().formatShort()}"
          ComponentType.MEMORY_8BIT ->
            "addr=${target.config.memory8Address}, slots=${target.runtime.memory8Slots.size}"
          ComponentType.RGB_SOURCE ->
            "hex=${target.config.rgbSourceHex}"
          ComponentType.HEX_ENCODER ->
            "fallbackRgb=(${target.config.hexEncoderR},${target.config.hexEncoderG},${target.config.hexEncoderB})"
          ComponentType.LAMP ->
            "in=${(target.runtime.inputs["in"] ?: SignalValue.Unconnected).formatShort()}, lampDef=${target.config.lampDefaultHex}"
          ComponentType.SCREEN_8X8 ->
            "res=${target.config.screen8x8Resolution}x, trail=${target.config.screen8x8KeepTrail}, lit=${target.runtime.litPixels.size}"
          ComponentType.SIGNAL_EDGE ->
            "prevIn=${target.runtime.prevEdgeInput}, pulseActive=${target.runtime.edgePulseActive}"
          ComponentType.BUTTON ->
            "active=${target.runtime.buttonActive}, toggle=${target.config.buttonToggleable}"
          ComponentType.DUAL_BUTTON ->
            "A=${target.runtime.dualActiveA}, B=${target.runtime.dualActiveB}"
          ComponentType.MUX ->
            "action=${(target.runtime.inputs["action"] ?: SignalValue.Unconnected).formatShort()}"
          ComponentType.MUX_4,
          ComponentType.MUX_6 ->
            "action=${(target.runtime.inputs["action"] ?: SignalValue.NumberVal(target.config.constIn)).formatShort()}"
          ComponentType.TOUCHSCREEN,
          ComponentType.TOUCHSCREEN_COMPONENT ->
            "tap=(${formatNumberClean(target.runtime.touchX)}, ${formatNumberClean(target.runtime.touchY)})"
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
          taskAspect = taskAspect,
        ),
      )
      return stepped
    }

    when (type) {
      ComponentType.SCREEN -> {
        val strSrc = strConst("src", "OK")
        val numSrc = numConst("num", 98.6)
        val hexSrc =
          CircuitComponent(
            id = "hsrc",
            type = ComponentType.CONSTANT,
            gridX = 0,
            gridY = 2,
            config = ComponentConfig(constantMode = ConstantMode.HEX_COLOR, constantHexColor = "#22D3EE"),
          )
        val scr = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0, config = ComponentConfig(customDisplayText = "IDLE"))
        runSim("Unwired custom placeholder text", 100L, listOf(scr), emptyList(), "dut", "custom=\"IDLE\"", "Core") {
          (it.config.customDisplayText == "IDLE" && it.runtime.inputs["in"] == SignalValue.Unconnected) to
            "in=${(it.runtime.inputs["in"] ?: SignalValue.Unconnected).formatShort()}, custom=\"${it.config.customDisplayText}\""
        }
        runSim("React to Universal String signal", 200L, listOf(strSrc, scr), listOf(Wire("w1", "src", "out", "dut", "in")), "dut", "In=\"OK\"", "Reaction") {
          val sig = it.runtime.inputs["in"]
          (sig == SignalValue.StringVal("OK")) to "In=${(sig ?: SignalValue.Unconnected).formatShort()}"
        }
        runSim("Adapt to Universal Number signal", 300L, listOf(numSrc, scr), listOf(Wire("w2", "num", "out", "dut", "in")), "dut", "In=98.6", "Adaptability") {
          val sig = it.runtime.inputs["in"]
          (sig == SignalValue.NumberVal(98.6)) to "In=${(sig ?: SignalValue.Unconnected).formatShort()}"
        }
        runSim("Hex Color only leaves In=Unconnected & sets Hex=#22D3EE", 400L, listOf(hexSrc, scr), listOf(Wire("w3", "hsrc", "out", "dut", "color")), "dut", "In=--, Color=#22D3EE", "Flexibility") {
          val sigIn = it.runtime.inputs["in"]
          val sigCol = it.runtime.inputs["color"]
          (sigIn == SignalValue.Unconnected && sigCol == SignalValue.HexColorVal("#22D3EE")) to
            "In=${(sigIn ?: SignalValue.Unconnected).formatShort()}, Color=${(sigCol ?: SignalValue.Unconnected).formatShort()}"
        }
        val rgbSrc = CircuitComponent(id = "rsrc", type = ComponentType.RGB_SOURCE, gridX = 0, gridY = 4, config = ComponentConfig(rgbSourceHex = "#38BDF8"))
        runSim("Dual Rgb/Hx accepts RGB(56, 189, 248) directly", 500L, listOf(rgbSrc, scr), listOf(Wire("w4", "rsrc", "out", "dut", "color")), "dut", "Color=RGB(56, 189, 248)", "Adaptability") {
          val sigCol = it.runtime.inputs["color"]
          (sigCol == SignalValue.RgbVal(56, 189, 248)) to
            "Color=${(sigCol ?: SignalValue.Unconnected).formatShort()}"
        }
      }

      ComponentType.SCREEN_8X8 -> {
        val cx = numConst("cx", 2.0)
        val cy = numConst("cy", 5.0)
        val hexSrc =
          CircuitComponent(
            id = "hsrc",
            type = ComponentType.CONSTANT,
            gridX = 0,
            gridY = 4,
            config = ComponentConfig(constantMode = ConstantMode.HEX_COLOR, constantHexColor = "#00E676"),
          )
        val px = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0)
        val wires = listOf(Wire("w1", "cx", "out", "dut", "x"), Wire("w2", "cy", "out", "dut", "y"))
        val s1 = runSim("Plot (2, 5) at 8x", 100L, listOf(cx, cy, px), wires, "dut", "(2,5) lit", "Core") {
          it.runtime.litPixels.contains(2 to 5) to "lit=${it.runtime.litPixels}"
        }
        val moved = s1.map {
          when (it.id) {
            "cx" -> it.copy(config = it.config.copy(constantNumber = 14.0))
            "cy" -> it.copy(config = it.config.copy(constantNumber = 15.0))
            "dut" -> it.copy(config = it.config.copy(screen8x8Resolution = 16))
            else -> it
          }
        }
        val s2 = runSim("Adapt 8x->16x & keep trail {(2,5),(14,15)}", 200L, moved, wires, "dut", "{(2,5), (14,15)} lit", "Adaptability") {
          val p = it.runtime.litPixels
          (p.contains(2 to 5) && p.contains(14 to 15)) to "lit=$p"
        }
        val singleMode = s2.map {
          when (it.id) {
            "cx" -> it.copy(config = it.config.copy(constantNumber = 1.0))
            "cy" -> it.copy(config = it.config.copy(constantNumber = 1.0))
            "dut" -> it.copy(config = it.config.copy(screen8x8KeepTrail = false))
            else -> it
          }
        }
        val s3 = runSim("React to keepTrail=false (single pixel mode)", 300L, singleMode, wires, "dut", "only {(1,1)} lit", "Reaction") {
          (it.runtime.litPixels == setOf(1 to 1)) to "lit=${it.runtime.litPixels}"
        }
        val colorWires = wires + Wire("wc", "hsrc", "out", "dut", "color")
        val s4 = runSim("Hex pixel color override (#00E676)", 400L, s3 + hexSrc, colorWires, "dut", "Color=#00E676, (1,1) lit", "Flexibility") {
          val cSig = it.runtime.inputs["color"]
          (cSig == SignalValue.HexColorVal("#00E676") && it.runtime.litPixels.contains(1 to 1)) to
            "Color=${(cSig ?: SignalValue.Unconnected).formatShort()}, lit=${it.runtime.litPixels}"
        }
        val tVec = CircuitComponent(id = "tvec", type = ComponentType.TOUCHSCREEN_COMPONENT, gridX = 0, gridY = 6, runtime = ComponentRuntime(touchX = 3.2, touchY = 6.4))
        val rgbSrc = CircuitComponent(id = "rsrc", type = ComponentType.RGB_SOURCE, gridX = 0, gridY = 8, config = ComponentConfig(rgbSourceHex = "#FF5500"))
        val vecDut = s4.first { it.id == "dut" }.copy(config = s4.first { it.id == "dut" }.config.copy(screen8x8UseVector2Input = true))
        val vecWires = listOf(Wire("wv", "tvec", "out", "dut", "vec"), Wire("wrc", "rsrc", "out", "dut", "color"))
        runSim("V1.9 Vector2 Input toggle + direct RGB color", 500L, listOf(tVec, rgbSrc, vecDut), vecWires, "dut", "(3,6) lit, Color=RGB(255, 85, 0)", "Adaptability") {
          val cSig = it.runtime.inputs["color"]
          (it.runtime.litPixels == setOf(3 to 6) && cSig == SignalValue.RgbVal(255, 85, 0)) to
            "Color=${(cSig ?: SignalValue.Unconnected).formatShort()}, lit=${it.runtime.litPixels}"
        }
      }

      ComponentType.LAMP -> {
        val boolSrc = boolConst("b", false)
        val hexSrc =
          CircuitComponent(
            id = "hsrc",
            type = ComponentType.CONSTANT,
            gridX = 0,
            gridY = 2,
            config = ComponentConfig(constantMode = ConstantMode.HEX_COLOR, constantHexColor = "#22D3EE"),
          )
        val rgbSrc =
          CircuitComponent(
            id = "rsrc",
            type = ComponentType.RGB_SOURCE,
            gridX = 0,
            gridY = 4,
            config = ComponentConfig(rgbSourceHex = "#FF5500"),
          )
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0, config = ComponentConfig(lampDefaultHex = "#FF9100"))
        runSim("Unwired Lamp stays OFF with fallback #FF9100", 100L, listOf(dut), emptyList(), "dut", "In=--, Color=--, Def=#FF9100", "Core") {
          val inSig = it.runtime.inputs["in"]
          (inSig == SignalValue.Unconnected && it.config.lampDefaultHex == "#FF9100") to
            "In=${(inSig ?: SignalValue.Unconnected).formatShort()}, Def=${it.config.lampDefaultHex}"
        }
        val bOn = boolSrc.copy(config = boolSrc.config.copy(constantBool = true))
        runSim("Bool=TRUE activates Lamp with fallback color", 200L, listOf(bOn, dut), listOf(Wire("wb", "b", "out", "dut", "in")), "dut", "In=TRUE", "Reaction") {
          (it.runtime.inputs["in"] == SignalValue.BoolVal(true)) to "In=${it.runtime.inputs["in"]?.formatShort()}"
        }
        runSim("Bool=TRUE + Hex=#22D3EE drives colored Lamp", 300L, listOf(bOn, hexSrc, dut), listOf(Wire("wb", "b", "out", "dut", "in"), Wire("wc", "hsrc", "out", "dut", "color")), "dut", "In=TRUE, Color=#22D3EE", "Adaptability") {
          (it.runtime.inputs["in"] == SignalValue.BoolVal(true) && it.runtime.inputs["color"] == SignalValue.HexColorVal("#22D3EE")) to
            "In=${it.runtime.inputs["in"]?.formatShort()}, Color=${it.runtime.inputs["color"]?.formatShort()}"
        }
        runSim("Bool=TRUE + RGB(255,85,0) drives colored Lamp", 350L, listOf(bOn, rgbSrc, dut), listOf(Wire("wb", "b", "out", "dut", "in"), Wire("wrc", "rsrc", "out", "dut", "color")), "dut", "In=TRUE, Color=RGB(255, 85, 0)", "Flexibility") {
          (it.runtime.inputs["in"] == SignalValue.BoolVal(true) && it.runtime.inputs["color"] == SignalValue.RgbVal(255, 85, 0)) to
            "In=${it.runtime.inputs["in"]?.formatShort()}, Color=${it.runtime.inputs["color"]?.formatShort()}"
        }
        val bOff = boolSrc.copy(config = boolSrc.config.copy(constantBool = false))
        runSim("Bool=FALSE extinguishes Lamp while preserving Hex", 400L, listOf(bOff, hexSrc, dut), listOf(Wire("wb", "b", "out", "dut", "in"), Wire("wc", "hsrc", "out", "dut", "color")), "dut", "In=FALSE, Color=#22D3EE", "Reaction") {
          (it.runtime.inputs["in"] == SignalValue.BoolVal(false) && it.runtime.inputs["color"] == SignalValue.HexColorVal("#22D3EE")) to
            "In=${it.runtime.inputs["in"]?.formatShort()}, Color=${it.runtime.inputs["color"]?.formatShort()}"
        }
      }

      ComponentType.ADD -> {
        val a = numConst("a", 12.0); val b = numConst("b", 5.5)
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0, config = ComponentConfig(constA = 3.0, constB = 4.0))
        runSim("Unwired constants 3 + 4", 100L, listOf(dut), emptyList(), "dut", "Out=7", "Adaptability") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 7.0) to "Out=${formatNumberClean(v)}"
        }
        runSim("Wired 12 + 5.5 cancels constants", 200L, listOf(a, b, dut), listOf(Wire("w1", "a", "out", "dut", "a"), Wire("w2", "b", "out", "dut", "b")), "dut", "Out=17.5", "Core") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 17.5) to "Out=${formatNumberClean(v)}"
        }
      }

      ComponentType.SUBTRACT -> {
        val a = numConst("a", 9.0); val b = numConst("b", 13.0)
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0, config = ComponentConfig(constA = 20.0, constB = 7.0))
        runSim("Unwired constants 20 - 7", 100L, listOf(dut), emptyList(), "dut", "Out=13", "Adaptability") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 13.0) to "Out=${formatNumberClean(v)}"
        }
        runSim("Wired 9 - 13", 200L, listOf(a, b, dut), listOf(Wire("w1", "a", "out", "dut", "a"), Wire("w2", "b", "out", "dut", "b")), "dut", "Out=-4", "Core") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, -4.0) to "Out=${formatNumberClean(v)}"
        }
      }

      ComponentType.DIVIDE -> {
        val a = numConst("a", 15.0); val b = numConst("b", 4.0); val z = numConst("z", 0.0)
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0, config = ComponentConfig(constA = 9.0, constB = 3.0))
        runSim("Unwired constants 9 / 3", 100L, listOf(dut), emptyList(), "dut", "Out=3", "Adaptability") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          (approx(v, 3.0) && !it.runtime.divideByZero) to "Out=${formatNumberClean(v)}"
        }
        runSim("15 / 4", 200L, listOf(a, b, dut), listOf(Wire("w1", "a", "out", "dut", "a"), Wire("w2", "b", "out", "dut", "b")), "dut", "Out=3.75", "Core") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          (approx(v, 3.75) && !it.runtime.divideByZero) to "Out=${formatNumberClean(v)}, err=${it.runtime.divideByZero}"
        }
        runSim("15 / 0 divideByZero safety", 300L, listOf(a, z, dut), listOf(Wire("w1", "a", "out", "dut", "a"), Wire("w2", "z", "out", "dut", "b")), "dut", "Out=0, divideByZero=true", "Reaction") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          (approx(v, 0.0) && it.runtime.divideByZero) to "Out=${formatNumberClean(v)}, err=${it.runtime.divideByZero}"
        }
      }

      ComponentType.MULTIPLY -> {
        val a = numConst("a", -3.0); val b = numConst("b", 7.0)
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0, config = ComponentConfig(constA = 6.0, constB = 5.0))
        runSim("Unwired constants 6 * 5", 100L, listOf(dut), emptyList(), "dut", "Out=30", "Adaptability") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 30.0) to "Out=${formatNumberClean(v)}"
        }
        runSim("Wired -3 * 7", 200L, listOf(a, b, dut), listOf(Wire("w1", "a", "out", "dut", "a"), Wire("w2", "b", "out", "dut", "b")), "dut", "Out=-21", "Core") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, -21.0) to "Out=${formatNumberClean(v)}"
        }
      }

      ComponentType.MODULO -> {
        val a = numConst("a", 17.0); val b = numConst("b", 5.0); val z = numConst("z", 0.0)
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0, config = ComponentConfig(constA = 10.0, constB = 4.0))
        runSim("Unwired constants 10 % 4", 100L, listOf(dut), emptyList(), "dut", "Out=2", "Adaptability") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 2.0) to "Out=${formatNumberClean(v)}"
        }
        runSim("Wired 17 % 5", 200L, listOf(a, b, dut), listOf(Wire("w1", "a", "out", "dut", "a"), Wire("w2", "b", "out", "dut", "b")), "dut", "Out=2", "Core") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 2.0) to "Out=${formatNumberClean(v)}"
        }
        runSim("17 % 0 divideByZero safety", 300L, listOf(a, z, dut), listOf(Wire("w1", "a", "out", "dut", "a"), Wire("w2", "z", "out", "dut", "b")), "dut", "Out=0, divideByZero=true", "Reaction") {
          it.runtime.divideByZero to "err=${it.runtime.divideByZero}"
        }
      }

      ComponentType.POWER -> {
        val a = numConst("a", 2.0); val b = numConst("b", 8.0)
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0, config = ComponentConfig(constA = 3.0, constB = 3.0))
        runSim("Unwired constants 3^3", 100L, listOf(dut), emptyList(), "dut", "Out=27", "Adaptability") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 27.0) to "Out=${formatNumberClean(v)}"
        }
        runSim("Wired 2^8", 200L, listOf(a, b, dut), listOf(Wire("w1", "a", "out", "dut", "a"), Wire("w2", "b", "out", "dut", "b")), "dut", "Out=256", "Core") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 256.0) to "Out=${formatNumberClean(v)}"
        }
      }

      ComponentType.ABSOLUTE -> {
        val a = numConst("a", -42.5)
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0, config = ComponentConfig(constIn = -9.0))
        runSim("Unwired constIn |-9|", 100L, listOf(dut), emptyList(), "dut", "Out=9", "Adaptability") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 9.0) to "Out=${formatNumberClean(v)}"
        }
        runSim("Wired |-42.5|", 200L, listOf(a, dut), listOf(Wire("w1", "a", "out", "dut", "in")), "dut", "Out=42.5", "Core") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 42.5) to "Out=${formatNumberClean(v)}"
        }
      }

      ComponentType.NEGATE -> {
        val a = numConst("a", 19.0)
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0, config = ComponentConfig(constIn = -12.0))
        runSim("Unwired constIn -(-12)", 100L, listOf(dut), emptyList(), "dut", "Out=12", "Adaptability") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 12.0) to "Out=${formatNumberClean(v)}"
        }
        runSim("Wired -(19)", 200L, listOf(a, dut), listOf(Wire("w1", "a", "out", "dut", "in")), "dut", "Out=-19", "Core") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, -19.0) to "Out=${formatNumberClean(v)}"
        }
      }

      ComponentType.COUNTER -> {
        val inc = boolConst("inc", true)
        val rst = boolConst("rst", false)
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0, config = ComponentConfig(counterStep = 3.0, counterDefault = 10.0), runtime = ComponentRuntime(counterValue = 10.0))
        val wires = listOf(Wire("w1", "inc", "out", "dut", "inc"), Wire("w2", "rst", "out", "dut", "rst"))
        val s1 = runSim("Rising +1 (step=3, def=10)", 100L, listOf(inc, rst, dut), wires, "dut", "Out=13", "Reaction") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 13.0) to "Out=${formatNumberClean(v)}"
        }
        val s2 = runSim("Held +1 does not double count", 200L, s1, wires, "dut", "Out=13", "Reaction") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 13.0) to "Out=${formatNumberClean(v)}"
        }
        val dropInc = s2.map { if (it.id == "inc") it.copy(config = it.config.copy(constantBool = false)) else it }
        val s3 = runSim("Fall +1 low, then prepare next pulse", 300L, dropInc, wires, "dut", "Out=13", "Reaction") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 13.0) to "Out=${formatNumberClean(v)}"
        }
        val rePulse = s3.map {
          when (it.id) {
            "inc" -> it.copy(config = it.config.copy(constantBool = true))
            "dut" -> it.copy(config = it.config.copy(counterStep = 5.0))
            else -> it
          }
        }
        val s4 = runSim("Adapt step=5 on 2nd rising pulse -> 18", 400L, rePulse, wires, "dut", "Out=18", "Adaptability") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 18.0) to "Out=${formatNumberClean(v)}"
        }
        val resetComps = s4.map { if (it.id == "rst") it.copy(config = it.config.copy(constantBool = true)) else it }
        runSim("Rst=TRUE restores Default=10", 500L, resetComps, wires, "dut", "Out=10", "Core") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 10.0) to "Out=${formatNumberClean(v)}"
        }
      }

      ComponentType.ROUND -> {
        val a = numConst("a", 3.146)
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0, config = ComponentConfig(roundDecimals = 2, constIn = 4.6))
        runSim("Unwired constIn=4.6 (dec=2)", 100L, listOf(dut), emptyList(), "dut", "Out=4.6", "Adaptability") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 4.6) to "Out=${formatNumberClean(v)}"
        }
        runSim("Wired round(3.146, dec=2)", 200L, listOf(a, dut), listOf(Wire("w1", "a", "out", "dut", "in")), "dut", "Out=3.15", "Core") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 3.15) to "Out=${formatNumberClean(v)}"
        }
      }

      ComponentType.FLOOR -> {
        val a = numConst("a", -1.2)
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0, config = ComponentConfig(constIn = 5.9))
        runSim("Unwired constIn floor(5.9)", 100L, listOf(dut), emptyList(), "dut", "Out=5", "Adaptability") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 5.0) to "Out=${formatNumberClean(v)}"
        }
        runSim("Wired floor(-1.2)", 200L, listOf(a, dut), listOf(Wire("w1", "a", "out", "dut", "in")), "dut", "Out=-2", "Core") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, -2.0) to "Out=${formatNumberClean(v)}"
        }
      }

      ComponentType.CEILING -> {
        val a = numConst("a", 3.1)
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0, config = ComponentConfig(constIn = -1.9))
        runSim("Unwired constIn ceil(-1.9)", 100L, listOf(dut), emptyList(), "dut", "Out=-1", "Adaptability") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, -1.0) to "Out=${formatNumberClean(v)}"
        }
        runSim("Wired ceil(3.1)", 200L, listOf(a, dut), listOf(Wire("w1", "a", "out", "dut", "in")), "dut", "Out=4", "Core") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 4.0) to "Out=${formatNumberClean(v)}"
        }
      }

      ComponentType.MIN -> {
        val a = numConst("a", 12.0); val b = numConst("b", -5.0)
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0, config = ComponentConfig(constA = 2.0, constB = 8.0))
        runSim("Unwired min(2, 8)", 100L, listOf(dut), emptyList(), "dut", "Out=2", "Adaptability") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 2.0) to "Out=${formatNumberClean(v)}"
        }
        runSim("Wired min(12, -5)", 200L, listOf(a, b, dut), listOf(Wire("w1", "a", "out", "dut", "a"), Wire("w2", "b", "out", "dut", "b")), "dut", "Out=-5", "Core") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, -5.0) to "Out=${formatNumberClean(v)}"
        }
      }

      ComponentType.MAX -> {
        val a = numConst("a", 12.0); val b = numConst("b", -5.0)
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0, config = ComponentConfig(constA = 2.0, constB = 8.0))
        runSim("Unwired max(2, 8)", 100L, listOf(dut), emptyList(), "dut", "Out=8", "Adaptability") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 8.0) to "Out=${formatNumberClean(v)}"
        }
        runSim("Wired max(12, -5)", 200L, listOf(a, b, dut), listOf(Wire("w1", "a", "out", "dut", "a"), Wire("w2", "b", "out", "dut", "b")), "dut", "Out=12", "Core") {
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
          runSim("Truth row ${idx + 1}: A=$va, B=$vb", (idx + 1) * 100L, listOf(ca, cb, dut), wires, "dut", "Out=${expected.toString().uppercase()}", "Core") {
            val out = (it.runtime.outputs["out"] as? SignalValue.BoolVal)?.value
            (out == expected) to "Out=${out?.toString()?.uppercase() ?: "--"}"
          }
        }
      }

      ComponentType.NOT -> {
        listOf(false to true, true to false).forEachIndexed { idx, (vin, exp) ->
          val cin = boolConst("in", vin)
          val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0)
          runSim("In=$vin", (idx + 1) * 100L, listOf(cin, dut), listOf(Wire("w1", "in", "out", "dut", "in")), "dut", "Out=${exp.toString().uppercase()}", "Core") {
            val out = (it.runtime.outputs["out"] as? SignalValue.BoolVal)?.value
            (out == exp) to "Out=${out?.toString()?.uppercase() ?: "--"}"
          }
        }
      }

      ComponentType.MUX -> {
        val tBool = boolConst("t_b", true)
        val fStr = strConst("f_s", "ALT")
        val act = boolConst("act", true)
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0)
        val wiresBase =
          listOf(
            Wire("w1", "t_b", "out", "dut", "true_in"),
            Wire("w2", "f_s", "out", "dut", "false_in"),
            Wire("w3", "act", "out", "dut", "action"),
          )
        val s1 = runSim("Action=TRUE selects Universal True branch (Bool TRUE)", 100L, listOf(tBool, fStr, act, dut), wiresBase, "dut", "Out=TRUE", "Core") {
          (it.runtime.outputs["out"] == SignalValue.BoolVal(true)) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        val actFalse = s1.map { if (it.id == "act") it.copy(config = it.config.copy(constantBool = false)) else it }
        runSim("React Action=FALSE immediately switches to String \"ALT\"", 200L, actFalse, wiresBase, "dut", "Out=\"ALT\"", "Reaction") {
          (it.runtime.outputs["out"] == SignalValue.StringVal("ALT")) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        val tNum = numConst("t_n", 99.5)
        val actTrue = boolConst("act", true)
        val numWires =
          listOf(
            Wire("w1", "t_n", "out", "dut", "true_in"),
            Wire("w2", "f_s", "out", "dut", "false_in"),
            Wire("w3", "act", "out", "dut", "action"),
          )
        runSim("Adapt Universal True branch to Number 99.5", 300L, listOf(tNum, fStr, actTrue, dut), numWires, "dut", "Out=99.5", "Adaptability") {
          (it.runtime.outputs["out"] == SignalValue.NumberVal(99.5)) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        runSim("Unwired True branch stays Undefined (--)", 400L, listOf(actTrue, dut), listOf(Wire("w3", "act", "out", "dut", "action")), "dut", "Out=--", "Flexibility") {
          (it.runtime.outputs["out"] == SignalValue.Unconnected) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
      }

      ComponentType.MUX_4 -> {
        val c1 = strConst("c1", "CH1")
        val c2 = numConst("c2", 22.25)
        val c3 = boolConst("c3", true)
        val act = numConst("act", 3.0)
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0, config = ComponentConfig(constIn = 2.0))
        val wires =
          listOf(
            Wire("w1", "c1", "out", "dut", "in1"),
            Wire("w2", "c2", "out", "dut", "in2"),
            Wire("w3", "c3", "out", "dut", "in3"),
            Wire("w5", "act", "out", "dut", "action"),
          )
        runSim("Wired Action=3 selects Universal In 3 (TRUE)", 100L, listOf(c1, c2, c3, act, dut), wires, "dut", "Out=TRUE", "Core") {
          (it.runtime.outputs["out"] == SignalValue.BoolVal(true)) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        val actClampHi = numConst("act", 9.0)
        runSim("Action=9 clamps to 4 -> Unwired In 4 (--)", 200L, listOf(c1, c2, c3, actClampHi, dut), wires, "dut", "Out=--", "Flexibility") {
          (it.runtime.outputs["out"] == SignalValue.Unconnected) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        val actClampLo = numConst("act", -4.0)
        runSim("Action=-4 clamps to 1 -> \"CH1\"", 300L, listOf(c1, c2, c3, actClampLo, dut), wires, "dut", "Out=\"CH1\"", "Reaction") {
          (it.runtime.outputs["out"] == SignalValue.StringVal("CH1")) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        val unwiredActWires = wires.filterNot { it.toPortId == "action" }
        runSim("Unwired Action falls back to constIn=2 -> 22.25", 400L, listOf(c1, c2, c3, dut), unwiredActWires, "dut", "Out=22.25", "Adaptability") {
          (it.runtime.outputs["out"] == SignalValue.NumberVal(22.25)) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
      }

      ComponentType.MUX_6 -> {
        val c1 = strConst("c1", "ONE")
        val c4 = numConst("c4", 44.5)
        val c5 = boolConst("c5", true)
        val c6 = CircuitComponent(id = "c6", type = ComponentType.TOUCHSCREEN_COMPONENT, gridX = 0, gridY = 6, runtime = ComponentRuntime(touchX = 1.5, touchY = -2.5))
        val act = numConst("act", 6.0)
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0, config = ComponentConfig(constIn = 4.0))
        val wires =
          listOf(
            Wire("w1", "c1", "out", "dut", "in1"),
            Wire("w4", "c4", "out", "dut", "in4"),
            Wire("w5", "c5", "out", "dut", "in5"),
            Wire("w6", "c6", "out", "dut", "in6"),
            Wire("wa", "act", "out", "dut", "action"),
          )
        runSim("Wired Action=6 routes Vector2(1.5, -2.5)", 100L, listOf(c1, c4, c5, c6, act, dut), wires, "dut", "Out=(1.5, -2.5)", "Core") {
          (it.runtime.outputs["out"] == SignalValue.Vector2Val(1.5, -2.5)) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        val actFive = numConst("act", 5.0)
        runSim("React Action=5 routes Bool TRUE", 200L, listOf(c1, c4, c5, c6, actFive, dut), wires, "dut", "Out=TRUE", "Reaction") {
          (it.runtime.outputs["out"] == SignalValue.BoolVal(true)) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        val actClamp = numConst("act", 99.0)
        runSim("Action=99 clamps to 6 -> Vector2(1.5, -2.5)", 300L, listOf(c1, c4, c5, c6, actClamp, dut), wires, "dut", "Out=(1.5, -2.5)", "Flexibility") {
          (it.runtime.outputs["out"] == SignalValue.Vector2Val(1.5, -2.5)) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        val unwiredActWires = wires.filterNot { it.toPortId == "action" }
        runSim("Unwired Action falls back to constIn=4 -> 44.5", 400L, listOf(c1, c4, c5, c6, dut), unwiredActWires, "dut", "Out=44.5", "Adaptability") {
          (it.runtime.outputs["out"] == SignalValue.NumberVal(44.5)) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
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
          runSim("Compare $label", (idx + 1) * 100L, listOf(ca, cb, dut), wires, "dut", "Out=${exp.toString().uppercase()}", "Core") {
            val out = (it.runtime.outputs["out"] as? SignalValue.BoolVal)?.value
            (out == exp) to "Out=${out?.toString()?.uppercase() ?: "--"}"
          }
        }
        // Adaptability: Unwired constants + wired override
        val constDut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0, config = ComponentConfig(constA = 10.0, constB = 4.0))
        val expUnwired =
          when (type) {
            ComponentType.EQUAL -> false
            ComponentType.GREATER_THAN -> true
            ComponentType.LESS_THAN -> false
            ComponentType.GREATER_OR_EQUAL -> true
            ComponentType.LESS_OR_EQUAL -> false
            else -> false
          }
        runSim("Unwired constants A=10, B=4", 400L, listOf(constDut), emptyList(), "dut", "Out=${expUnwired.toString().uppercase()}", "Adaptability") {
          val out = (it.runtime.outputs["out"] as? SignalValue.BoolVal)?.value
          (out == expUnwired) to "Out=${out?.toString()?.uppercase() ?: "--"}"
        }
      }

      ComponentType.CLAMP -> {
        val cVal = numConst("val", 120.0)
        val cMin = numConst("min", -50.0)
        val cMax = numConst("max", 50.0)
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0)
        val wires =
          listOf(
            Wire("w1", "val", "out", "dut", "val"),
            Wire("w2", "min", "out", "dut", "min"),
            Wire("w3", "max", "out", "dut", "max"),
          )
        runSim("Clamp upper bound (120 in [-50, 50])", 100L, listOf(cVal, cMin, cMax, dut), wires, "dut", "Out=50", "Core") {
          val out = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value
          (out != null && approx(out, 50.0)) to "Out=${out?.let(::formatNumberClean) ?: "--"}"
        }
        val cLow = numConst("val", -80.0)
        runSim("Clamp lower bound (-80 in [-50, 50])", 200L, listOf(cLow, cMin, cMax, dut), wires, "dut", "Out=-50", "Core") {
          val out = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value
          (out != null && approx(out, -50.0)) to "Out=${out?.let(::formatNumberClean) ?: "--"}"
        }
        val cMid = numConst("val", 12.345)
        runSim("Clamp pass-through (12.345 in [-50, 50])", 300L, listOf(cMid, cMin, cMax, dut), wires, "dut", "Out=12.345", "Core") {
          val out = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value
          (out != null && approx(out, 12.345)) to "Out=${out?.let(::formatNumberClean) ?: "--"}"
        }
        val cfgDut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0, config = ComponentConfig(constIn = 7.0, constA = 20.0, constB = 10.0))
        runSim("Unwired swapped bounds (7 in [20, 10])", 400L, listOf(cfgDut), emptyList(), "dut", "Out=10", "Adaptability") {
          val out = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value
          (out != null && approx(out, 10.0)) to "Out=${out?.let(::formatNumberClean) ?: "--"}"
        }
      }

      ComponentType.BUTTON -> {
        val dutPulse = CircuitComponent(id = "dut", type = type, gridX = 0, gridY = 0, runtime = ComponentRuntime(buttonActive = true, buttonPulseUntilMs = 450L))
        val s1 = runSim("Momentary pulse active (100ms < 450ms)", 100L, listOf(dutPulse), emptyList(), "dut", "Out=TRUE", "Reaction") {
          (it.runtime.outputs["out"] == SignalValue.BoolVal(true)) to "Out=${(it.runtime.outputs["out"] ?: SignalValue.Unconnected).formatShort()}"
        }
        runSim("Momentary pulse expires (600ms > 450ms)", 600L, s1, emptyList(), "dut", "Out=FALSE", "Reaction") {
          (it.runtime.outputs["out"] == SignalValue.BoolVal(false)) to "Out=${(it.runtime.outputs["out"] ?: SignalValue.Unconnected).formatShort()}"
        }
        val dutToggle = CircuitComponent(id = "dut", type = type, gridX = 0, gridY = 0, config = ComponentConfig(buttonToggleable = true), runtime = ComponentRuntime(buttonActive = true))
        runSim("Adapt to Toggleable latch ON", 900L, listOf(dutToggle), emptyList(), "dut", "Out=TRUE", "Adaptability") {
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
        val s1 = runSim("A=Toggle(ON), B=Pulse(ON)", 100L, listOf(dut), emptyList(), "dut", "A=TRUE, B=TRUE", "Core") {
          (it.runtime.outputs["a"] == SignalValue.BoolVal(true) && it.runtime.outputs["b"] == SignalValue.BoolVal(true)) to
            "A=${it.runtime.outputs["a"]?.formatShort()}, B=${it.runtime.outputs["b"]?.formatShort()}"
        }
        runSim("After pulse expiry: A stays TRUE, B drops FALSE", 450L, s1, emptyList(), "dut", "A=TRUE, B=FALSE", "Reaction") {
          (it.runtime.outputs["a"] == SignalValue.BoolVal(true) && it.runtime.outputs["b"] == SignalValue.BoolVal(false)) to
            "A=${it.runtime.outputs["a"]?.formatShort()}, B=${it.runtime.outputs["b"]?.formatShort()}"
        }
      }

      ComponentType.SIGNAL_EDGE -> {
        val src = boolConst("src", true)
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0)
        val wires = listOf(Wire("w1", "src", "out", "dut", "in"))
        val s1 = runSim("Rising FALSE -> TRUE emits pulse", 100L, listOf(src, dut), wires, "dut", "Out=TRUE", "Reaction") {
          (it.runtime.outputs["out"] == SignalValue.BoolVal(true)) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        val s2 = runSim("Sustained TRUE returns Out=FALSE after pulse window", 400L, s1, wires, "dut", "Out=FALSE", "Reaction") {
          (it.runtime.outputs["out"] == SignalValue.BoolVal(false)) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        val dropped = s2.map { if (it.id == "src") it.copy(config = it.config.copy(constantBool = false)) else it }
        val s3 = runSim("Drop In=FALSE to re-arm detector", 500L, dropped, wires, "dut", "Out=FALSE (armed)", "Adaptability") {
          (it.runtime.outputs["out"] == SignalValue.BoolVal(false) && !it.runtime.prevEdgeInput) to "prevIn=${it.runtime.prevEdgeInput}"
        }
        val risen = s3.map { if (it.id == "src") it.copy(config = it.config.copy(constantBool = true)) else it }
        runSim("2nd rising edge re-triggers single pulse", 600L, risen, wires, "dut", "Out=TRUE", "Flexibility") {
          (it.runtime.outputs["out"] == SignalValue.BoolVal(true)) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
      }

      ComponentType.CONSTANT -> {
        val cUndef = CircuitComponent(id = "dut", type = type, gridX = 0, gridY = 0, config = ComponentConfig(constantMode = ConstantMode.UNDEFINED))
        runSim("Mode=UNDEFINED", 100L, listOf(cUndef), emptyList(), "dut", "Out=--", "Core") {
          (it.runtime.outputs["out"] == SignalValue.Unconnected) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        val cNum = cUndef.copy(config = ComponentConfig(constantMode = ConstantMode.NUMBER, constantNumber = 42.0))
        runSim("Mode=NUMBER(42)", 200L, listOf(cNum), emptyList(), "dut", "Out=42", "Adaptability") {
          (it.runtime.outputs["out"] == SignalValue.NumberVal(42.0)) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        val cStr = cUndef.copy(config = ComponentConfig(constantMode = ConstantMode.STRING, constantString = "ABC"))
        runSim("Mode=STRING(\"ABC\")", 300L, listOf(cStr), emptyList(), "dut", "Out=\"ABC\"", "Adaptability") {
          (it.runtime.outputs["out"] == SignalValue.StringVal("ABC")) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        val cBool = cUndef.copy(config = ComponentConfig(constantMode = ConstantMode.BOOL, constantBool = true))
        runSim("Mode=BOOL(TRUE)", 400L, listOf(cBool), emptyList(), "dut", "Out=TRUE", "Adaptability") {
          (it.runtime.outputs["out"] == SignalValue.BoolVal(true)) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        val cVec = cUndef.copy(config = ComponentConfig(constantMode = ConstantMode.VECTOR2, constantVecX = 2.5, constantVecY = -3.25))
        runSim("Mode=VECTOR2(2.5, -3.25)", 500L, listOf(cVec), emptyList(), "dut", "Out=(2.5, -3.25)", "Adaptability") {
          (it.runtime.outputs["out"] == SignalValue.Vector2Val(2.5, -3.25)) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        val cHex = cUndef.copy(config = ComponentConfig(constantMode = ConstantMode.HEX_COLOR, constantHexColor = "#22d3ee"))
        runSim("Mode=HEX_COLOR(#22D3EE)", 600L, listOf(cHex), emptyList(), "dut", "Out=#22D3EE", "Adaptability") {
          (it.runtime.outputs["out"] == SignalValue.HexColorVal("#22D3EE")) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        val cRgb = cUndef.copy(config = ComponentConfig(constantMode = ConstantMode.RGB, constantRgbR = 12, constantRgbG = 210, constantRgbB = 250))
        runSim("Mode=RGB(12, 210, 250)", 700L, listOf(cRgb), emptyList(), "dut", "Out=RGB(12, 210, 250)", "Adaptability") {
          (it.runtime.outputs["out"] == SignalValue.RgbVal(12, 210, 250)) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
      }

      ComponentType.SOURCE_INPUT -> {
        val dut = CircuitComponent(id = "dut", type = type, gridX = 0, gridY = 0)
        val s1 = runSim("Unconnected Vehicle Bridge -> --", 100L, listOf(dut), emptyList(), "dut", "Out=--", "Core") {
          (it.runtime.outputs["out"] == SignalValue.Unconnected) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        val driven = s1.map { it.copy(runtime = it.runtime.copy(vehicleInputSignal = SignalValue.NumberVal(18.5))) }
        val s2 = runSim("Vehicle Connection Number(18.5) -> Out=18.5", 200L, driven, emptyList(), "dut", "Out=18.5", "Reaction") {
          (it.runtime.outputs["out"] == SignalValue.NumberVal(18.5)) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        val vecDriven = s2.map { it.copy(runtime = it.runtime.copy(vehicleInputSignal = SignalValue.Vector2Val(12.25, 0.5))) }
        runSim("Adapt Vehicle Connection to Vector2(12.25, 0.5)", 300L, vecDriven, emptyList(), "dut", "Out=(12.25, 0.5)", "Adaptability") {
          (it.runtime.outputs["out"] == SignalValue.Vector2Val(12.25, 0.5)) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
      }

      ComponentType.SOURCE_OUTPUT -> {
        val num = numConst("n", 25.0)
        val str = strConst("s", "DRIVE")
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0)
        val s1 = runSim("Unwired Universal input -> --", 100L, listOf(dut), emptyList(), "dut", "Out=--", "Core") {
          (it.runtime.outputs["out"] == SignalValue.Unconnected) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        val wNum = listOf(Wire("wn", "n", "out", "dut", "in"))
        runSim("Wired Number(25) exposed on Vehicle Output node", 200L, listOf(num, s1.first()), wNum, "dut", "Out=25", "Reaction") {
          (it.runtime.outputs["out"] == SignalValue.NumberVal(25.0)) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        val wStr = listOf(Wire("ws", "s", "out", "dut", "in"))
        runSim("Adapt Universal input to String(\"DRIVE\")", 300L, listOf(str, s1.first()), wStr, "dut", "Out=\"DRIVE\"", "Adaptability") {
          (it.runtime.outputs["out"] == SignalValue.StringVal("DRIVE")) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
      }

      ComponentType.STRING_CONCAT -> {
        val a = strConst("a", "Hello"); val b = strConst("b", "World")
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0, config = ComponentConfig(constStrA = "CfgA_", constStrB = "CfgB"))
        runSim("Unwired constStrA+B \"CfgA_\"+\"CfgB\"", 100L, listOf(dut), emptyList(), "dut", "Out=\"CfgA_CfgB\"", "Adaptability") {
          (it.runtime.outputs["out"] == SignalValue.StringVal("CfgA_CfgB")) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        runSim("Wire A+B cancels constStrA/B -> \"HelloWorld\"", 200L, listOf(a, b, dut), listOf(Wire("w1", "a", "out", "dut", "a"), Wire("w2", "b", "out", "dut", "b")), "dut", "Out=\"HelloWorld\"", "Core") {
          (it.runtime.outputs["out"] == SignalValue.StringVal("HelloWorld")) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        runSim("Partial wire B=\"World\" keeps constStrA=\"CfgA_\"", 300L, listOf(b, dut), listOf(Wire("w2", "b", "out", "dut", "b")), "dut", "Out=\"CfgA_World\"", "Flexibility") {
          (it.runtime.outputs["out"] == SignalValue.StringVal("CfgA_World")) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
      }

      ComponentType.STRING_COMPARE_BOOL -> {
        val a = strConst("a", "KEY"); val bSame = strConst("b", "KEY"); val bDiff = strConst("b", "key")
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0, config = ComponentConfig(constStrA = "PIN", constStrB = "PIN"))
        runSim("Unwired constStrA==constStrB (\"PIN\"==\"PIN\")", 100L, listOf(dut), emptyList(), "dut", "Out=TRUE", "Adaptability") {
          (it.runtime.outputs["out"] == SignalValue.BoolVal(true)) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        val wires = listOf(Wire("w1", "a", "out", "dut", "a"), Wire("w2", "b", "out", "dut", "b"))
        runSim("Wired Compare \"KEY\" == \"KEY\"", 200L, listOf(a, bSame, dut), wires, "dut", "Out=TRUE", "Core") {
          (it.runtime.outputs["out"] == SignalValue.BoolVal(true)) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        runSim("Wired Compare \"KEY\" == \"key\"", 300L, listOf(a, bDiff, dut), wires, "dut", "Out=FALSE", "Core") {
          (it.runtime.outputs["out"] == SignalValue.BoolVal(false)) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
      }

      ComponentType.STRING_COMPARE_STR -> {
        val a = strConst("a", "PASS"); val bSame = strConst("b", "PASS"); val bDiff = strConst("b", "FAIL")
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0, config = ComponentConfig(constStrA = "SYNC", constStrB = "SYNC"))
        runSim("Unwired constStr match passes \"SYNC\"", 100L, listOf(dut), emptyList(), "dut", "Out=\"SYNC\"", "Adaptability") {
          (it.runtime.outputs["out"] == SignalValue.StringVal("SYNC")) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        val wires = listOf(Wire("w1", "a", "out", "dut", "a"), Wire("w2", "b", "out", "dut", "b"))
        runSim("Wired match \"PASS\"", 200L, listOf(a, bSame, dut), wires, "dut", "Out=\"PASS\"", "Core") {
          (it.runtime.outputs["out"] == SignalValue.StringVal("PASS")) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        runSim("Block mismatch \"PASS\" vs \"FAIL\"", 300L, listOf(a, bDiff, dut), wires, "dut", "Out=--", "Reaction") {
          (it.runtime.outputs["out"] == SignalValue.Unconnected) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
      }

      ComponentType.STRING_LENGTH -> {
        val a = strConst("a", "Circuitry")
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0, config = ComponentConfig(constStrIn = "Logic"))
        runSim("Unwired constStrIn=\"Logic\" -> 5", 100L, listOf(dut), emptyList(), "dut", "Out=5", "Adaptability") {
          (it.runtime.outputs["out"] == SignalValue.NumberVal(5.0)) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        runSim("Wired Length(\"Circuitry\") -> 9", 200L, listOf(a, dut), listOf(Wire("w1", "a", "out", "dut", "in")), "dut", "Out=9", "Core") {
          (it.runtime.outputs["out"] == SignalValue.NumberVal(9.0)) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
      }

      ComponentType.STRING_REVERSE -> {
        val a = strConst("a", "ABCDE")
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0, config = ComponentConfig(constStrIn = "123"))
        runSim("Unwired constStrIn=\"123\" -> \"321\"", 100L, listOf(dut), emptyList(), "dut", "Out=\"321\"", "Adaptability") {
          (it.runtime.outputs["out"] == SignalValue.StringVal("321")) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        runSim("Wired Reverse(\"ABCDE\") -> \"EDCBA\"", 200L, listOf(a, dut), listOf(Wire("w1", "a", "out", "dut", "in")), "dut", "Out=\"EDCBA\"", "Core") {
          (it.runtime.outputs["out"] == SignalValue.StringVal("EDCBA")) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
      }

      ComponentType.STRING_SPLIT -> {
        val ind = numConst("ind", 3.0); val s = strConst("str", "Hello")
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0, config = ComponentConfig(constA = 2.0, constStrIn = "GATE"))
        runSim("Unwired constA=2, constStrIn=\"GATE\" -> \"A\"", 100L, listOf(dut), emptyList(), "dut", "Out=\"A\"", "Adaptability") {
          (it.runtime.outputs["out"] == SignalValue.StringVal("A")) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        runSim("Wired Split(\"Hello\", Ind=3) -> \"l\"", 200L, listOf(ind, s, dut), listOf(Wire("w1", "ind", "out", "dut", "ind"), Wire("w2", "str", "out", "dut", "str")), "dut", "Out=\"l\"", "Core") {
          (it.runtime.outputs["out"] == SignalValue.StringVal("l")) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
      }

      ComponentType.STRING_SUBSTRING -> {
        val i1 = numConst("i1", 3.0); val i2 = numConst("i2", 5.0); val s = strConst("str", "Hello")
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0, config = ComponentConfig(constA = 2.0, constB = 4.0, constStrIn = "SPARK"))
        runSim("Unwired consts \"SPARK\"[2..4] -> \"PAR\"", 100L, listOf(dut), emptyList(), "dut", "Out=\"PAR\"", "Adaptability") {
          (it.runtime.outputs["out"] == SignalValue.StringVal("PAR")) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        val wires = listOf(Wire("w1", "i1", "out", "dut", "ind1"), Wire("w2", "i2", "out", "dut", "ind2"), Wire("w3", "str", "out", "dut", "str"))
        runSim("Wired Substring(\"Hello\", 3..5) -> \"llo\"", 200L, listOf(i1, i2, s, dut), wires, "dut", "Out=\"llo\"", "Core") {
          (it.runtime.outputs["out"] == SignalValue.StringVal("llo")) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
      }

      ComponentType.STRING_LOWERCASE -> {
        val s = strConst("str", "CIRCUITRY")
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0, config = ComponentConfig(constStrIn = "HeLLo"))
        runSim("Unwired constStrIn=\"HeLLo\" -> \"hello\"", 100L, listOf(dut), emptyList(), "dut", "Out=\"hello\"", "Adaptability") {
          (it.runtime.outputs["out"] == SignalValue.StringVal("hello")) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        runSim("Wired Lowercase(\"CIRCUITRY\") -> \"circuitry\"", 200L, listOf(s, dut), listOf(Wire("w1", "str", "out", "dut", "in")), "dut", "Out=\"circuitry\"", "Core") {
          (it.runtime.outputs["out"] == SignalValue.StringVal("circuitry")) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
      }

      ComponentType.STRING_UPPERCASE -> {
        val s = strConst("str", "helo")
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0, config = ComponentConfig(constStrIn = "Logic"))
        runSim("Unwired constStrIn=\"Logic\" -> \"LOGIC\"", 100L, listOf(dut), emptyList(), "dut", "Out=\"LOGIC\"", "Adaptability") {
          (it.runtime.outputs["out"] == SignalValue.StringVal("LOGIC")) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        runSim("Wired Uppercase(\"helo\") -> \"HELO\"", 200L, listOf(s, dut), listOf(Wire("w1", "str", "out", "dut", "in")), "dut", "Out=\"HELO\"", "Core") {
          (it.runtime.outputs["out"] == SignalValue.StringVal("HELO")) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
      }

      ComponentType.STRING_INSERT -> {
        val i1 = numConst("i1", 1.0); val i2 = numConst("i2", 3.0)
        val ins = strConst("ins", "-"); val src = strConst("src", "abcd")
        val dut =
          CircuitComponent(
            id = "dut",
            type = type,
            gridX = 3,
            gridY = 0,
            config = ComponentConfig(constA = 2.0, constB = 4.0, constStrA = "l", constStrIn = "helo"),
          )
        runSim("Unwired consts \"helo\" + \"l\" (Ind1=2, Ind2=4) -> \"hello\"", 100L, listOf(dut), emptyList(), "dut", "Out=\"hello\"", "Adaptability") {
          (it.runtime.outputs["out"] == SignalValue.StringVal("hello")) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        val wires =
          listOf(
            Wire("w1", "i1", "out", "dut", "ind1"),
            Wire("w2", "i2", "out", "dut", "ind2"),
            Wire("w3", "ins", "out", "dut", "str"),
            Wire("w4", "src", "out", "dut", "srcstr"),
          )
        runSim("Wired Insert(\"abcd\", \"-\", 1, 3) -> \"ab-cd\"", 200L, listOf(i1, i2, ins, src, dut), wires, "dut", "Out=\"ab-cd\"", "Core") {
          (it.runtime.outputs["out"] == SignalValue.StringVal("ab-cd")) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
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
        val s1 = runSim("Save \"PIN42\" with Rel=FALSE", 100L, listOf(v, sav, rst, rel, dut), wires, "dut", "Saved=\"PIN42\", Out=--", "Core") {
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
        val s2 = runSim("Trigger Rel=TRUE -> Out=\"PIN42\"", 200L, relOn, wires, "dut", "Out=\"PIN42\"", "Reaction") {
          (it.runtime.outputs["out"] == SignalValue.StringVal("PIN42")) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        val relOff = s2.map { if (it.id == "rel") it.copy(config = it.config.copy(constantBool = false)) else it }
        runSim("Rel=FALSE stays latched!", 300L, relOff, wires, "dut", "Out=\"PIN42\" (sticky)", "Adaptability") {
          (it.runtime.outputs["out"] == SignalValue.StringVal("PIN42")) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
      }

      ComponentType.MEMORY_8BIT -> {
        val addr = numConst("addr", 1.0)
        val clr = boolConst("clr", false)
        val setVal = strConst("setv", "SLOT_1")
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0)
        val wires =
          listOf(
            Wire("w1", "addr", "out", "dut", "addr"),
            Wire("w2", "clr", "out", "dut", "clr"),
            Wire("w3", "setv", "out", "dut", "set"),
          )
        val s1 = runSim("Addr=1 Set=\"SLOT_1\" stores & outputs", 100L, listOf(addr, clr, setVal, dut), wires, "dut", "Out=\"SLOT_1\"", "Core") {
          (it.runtime.outputs["out"] == SignalValue.StringVal("SLOT_1") && it.runtime.memory8Slots[1] == SignalValue.StringVal("SLOT_1")) to
            "Out=${it.runtime.outputs["out"]?.formatShort()}, slots=${it.runtime.memory8Slots.keys}"
        }
        val switchTo3 =
          s1.filterNot { it.id == "setv" }.map { c ->
            if (c.id == "addr") c.copy(config = c.config.copy(constantNumber = 3.0)) else c
          } + numConst("setv", 333.0)
        val s2 = runSim("Addr=3 Set=333 leaves Slot 1 intact", 200L, switchTo3, wires, "dut", "Out=333, slots={1,3}", "Adaptability") {
          (it.runtime.outputs["out"] == SignalValue.NumberVal(333.0) &&
            it.runtime.memory8Slots[1] == SignalValue.StringVal("SLOT_1") &&
            it.runtime.memory8Slots[3] == SignalValue.NumberVal(333.0)) to
            "Out=${it.runtime.outputs["out"]?.formatShort()}, slots=${it.runtime.memory8Slots}"
        }
        val readSlot1 =
          s2.map { c ->
            if (c.id == "addr") c.copy(config = c.config.copy(constantNumber = 1.0)) else c
          }
        val s3 = runSim("Addr=1 recalls \"SLOT_1\" permanently", 300L, readSlot1, wires.filterNot { it.id == "w3" }, "dut", "Out=\"SLOT_1\"", "Reaction") {
          (it.runtime.outputs["out"] == SignalValue.StringVal("SLOT_1")) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        val clrSlot1 = s3.map { if (it.id == "clr") it.copy(config = it.config.copy(constantBool = true)) else it }
        val s4 = runSim("Clr=TRUE clears ONLY Addr=1", 400L, clrSlot1, wires.filterNot { it.id == "w3" }, "dut", "Out=--, slot 3 intact", "Reaction") {
          (it.runtime.outputs["out"] == SignalValue.Unconnected &&
            !it.runtime.memory8Slots.containsKey(1) &&
            it.runtime.memory8Slots[3] == SignalValue.NumberVal(333.0)) to
            "Out=${it.runtime.outputs["out"]?.formatShort()}, slots=${it.runtime.memory8Slots}"
        }
        val verifySlot3 =
          s4.map {
            when (it.id) {
              "addr" -> it.copy(config = it.config.copy(constantNumber = 3.0))
              "clr" -> it.copy(config = it.config.copy(constantBool = false))
              else -> it
            }
          }
        runSim("Addr=3 still retains 333 after Slot 1 clear", 500L, verifySlot3, wires.filterNot { it.id == "w3" }, "dut", "Out=333", "Flexibility") {
          (it.runtime.outputs["out"] == SignalValue.NumberVal(333.0)) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
      }

      ComponentType.RGB_SOURCE -> {
        val dut = CircuitComponent(id = "dut", type = type, gridX = 0, gridY = 0, config = ComponentConfig(rgbSourceHex = "#38BDF8"))
        val s1 = runSim("Wheel Hex #38BDF8 -> RGB(56, 189, 248)", 100L, listOf(dut), emptyList(), "dut", "RGB(56,189,248)", "Core") {
          (it.runtime.outputs["out"] == SignalValue.RgbVal(56, 189, 248)) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        val updated = s1.map { it.copy(config = it.config.copy(rgbSourceHex = "#FF5E14")) }
        runSim("Adapt wheel Hex to #FF5E14 -> RGB(255, 94, 20)", 200L, updated, emptyList(), "dut", "RGB(255,94,20)", "Adaptability") {
          (it.runtime.outputs["out"] == SignalValue.RgbVal(255, 94, 20)) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
      }

      ComponentType.HEX_ENCODER -> {
        val rgbSrc = CircuitComponent(id = "rgb", type = ComponentType.RGB_SOURCE, gridX = 0, gridY = 0, config = ComponentConfig(rgbSourceHex = "#38BDF8"))
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0, config = ComponentConfig(hexEncoderR = 255, hexEncoderG = 145, hexEncoderB = 0))
        runSim("Unwired fallback RGB(255,145,0) -> #FF9100", 100L, listOf(dut), emptyList(), "dut", "#FF9100", "Adaptability") {
          (it.runtime.outputs["out"] == SignalValue.HexColorVal("#FF9100")) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        val s2 = runSim("Wired RGB_SOURCE(#38BDF8) -> #38BDF8", 200L, listOf(rgbSrc, dut), listOf(Wire("w1", "rgb", "out", "dut", "in")), "dut", "#38BDF8", "Core") {
          (it.runtime.outputs["out"] == SignalValue.HexColorVal("#38BDF8")) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        val reactive = s2.map { if (it.id == "rgb") it.copy(config = it.config.copy(rgbSourceHex = "#00E676")) else it }
        runSim("Reactive RGB change -> #00E676", 300L, reactive, listOf(Wire("w1", "rgb", "out", "dut", "in")), "dut", "#00E676", "Reaction") {
          (it.runtime.outputs["out"] == SignalValue.HexColorVal("#00E676")) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
      }

      ComponentType.COLOR_MIXER -> {
        val hexA =
          CircuitComponent(
            id = "ha",
            type = ComponentType.CONSTANT,
            gridX = 0,
            gridY = 0,
            config = ComponentConfig(constantMode = ConstantMode.HEX_COLOR, constantHexColor = "#FF0000"),
          )
        val hexB =
          CircuitComponent(
            id = "hb",
            type = ComponentType.CONSTANT,
            gridX = 0,
            gridY = 2,
            config = ComponentConfig(constantMode = ConstantMode.HEX_COLOR, constantHexColor = "#0000FF"),
          )
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0)
        runSim(
          "Mix #FF0000 + #0000FF -> #800080 & RGB(128,0,128)",
          100L,
          listOf(hexA, hexB, dut),
          listOf(Wire("w1", "ha", "out", "dut", "a"), Wire("w2", "hb", "out", "dut", "b")),
          "dut",
          "hex=#800080, color=RGB(128,0,128)",
          "Core",
        ) {
          val ok =
            it.runtime.outputs["hex"] == SignalValue.HexColorVal("#800080") &&
              it.runtime.outputs["color"] == SignalValue.RgbVal(128, 0, 128)
          ok to "hex=${it.runtime.outputs["hex"]?.formatShort()}, color=${it.runtime.outputs["color"]?.formatShort()}"
        }
      }

      ComponentType.HEX_PARSER -> {
        val hexSrc =
          CircuitComponent(
            id = "hs",
            type = ComponentType.CONSTANT,
            gridX = 0,
            gridY = 0,
            config = ComponentConfig(constantMode = ConstantMode.HEX_COLOR, constantHexColor = "#1A80FF"),
          )
        val dutStr = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0, config = ComponentConfig(hexParserAsNumeral = false))
        runSim(
          "Parse #1A80FF as hex strings -> 1A, 80, FF",
          100L,
          listOf(hexSrc, dutStr),
          listOf(Wire("w1", "hs", "out", "dut", "in")),
          "dut",
          "R=1A, G=80, B=FF",
          "Core",
        ) {
          val ok =
            it.runtime.outputs["r"] == SignalValue.StringVal("1A") &&
              it.runtime.outputs["g"] == SignalValue.StringVal("80") &&
              it.runtime.outputs["b"] == SignalValue.StringVal("FF")
          ok to "R=${it.runtime.outputs["r"]?.formatShort()}, G=${it.runtime.outputs["g"]?.formatShort()}, B=${it.runtime.outputs["b"]?.formatShort()}"
        }
        val dutNum = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0, config = ComponentConfig(hexParserAsNumeral = true))
        runSim(
          "Parse #1A80FF as numerals -> 26, 128, 255",
          200L,
          listOf(hexSrc, dutNum),
          listOf(Wire("w1", "hs", "out", "dut", "in")),
          "dut",
          "R=26, G=128, B=255",
          "Adaptability",
        ) {
          val ok =
            it.runtime.outputs["r"] == SignalValue.NumberVal(26.0) &&
              it.runtime.outputs["g"] == SignalValue.NumberVal(128.0) &&
              it.runtime.outputs["b"] == SignalValue.NumberVal(255.0)
          ok to "R=${it.runtime.outputs["r"]?.formatShort()}, G=${it.runtime.outputs["g"]?.formatShort()}, B=${it.runtime.outputs["b"]?.formatShort()}"
        }
      }

      ComponentType.VECTOR2_COMBINER -> {
        val cx = numConst("cx", 1.25)
        val cy = numConst("cy", -4.75)
        val dut =
          CircuitComponent(
            id = "dut",
            type = type,
            gridX = 3,
            gridY = 0,
            config = ComponentConfig(constA = 3.5, constB = -2.25),
          )
        runSim("Unwired fallback X=3.5, Y=-2.25 -> (3.5, -2.25)", 100L, listOf(dut), emptyList(), "dut", "Out=(3.5, -2.25)", "Adaptability") {
          (it.runtime.outputs["out"] == SignalValue.Vector2Val(3.5, -2.25)) to
            "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        val wires = listOf(Wire("wx", "cx", "out", "dut", "x"), Wire("wy", "cy", "out", "dut", "y"))
        runSim("Wired X=1.25, Y=-4.75 -> (1.25, -4.75)", 200L, listOf(cx, cy, dut), wires, "dut", "Out=(1.25, -4.75)", "Core") {
          (it.runtime.outputs["out"] == SignalValue.Vector2Val(1.25, -4.75)) to
            "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
      }

      ComponentType.VECTOR2_SPLIT -> {
        val touch =
          CircuitComponent(
            id = "src",
            type = ComponentType.TOUCHSCREEN,
            gridX = 0,
            gridY = 0,
            runtime = ComponentRuntime(touchX = 2.4375, touchY = -1.8125),
          )
        val dut =
          CircuitComponent(
            id = "dut",
            type = type,
            gridX = 3,
            gridY = 0,
            config = ComponentConfig(constA = 3.5, constB = -2.25),
          )
        runSim("Unwired fallback X=3.5, Y=-2.25", 100L, listOf(dut), emptyList(), "dut", "X=3.5, Y=-2.25", "Adaptability") {
          val vx = (it.runtime.outputs["x"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          val vy = (it.runtime.outputs["y"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          (approx(vx, 3.5) && approx(vy, -2.25)) to "X=${formatNumberClean(vx)}, Y=${formatNumberClean(vy)}"
        }
        val wires = listOf(Wire("w1", "src", "out", "dut", "in"))
        runSim("Wired Vector2(2.438, -1.812) splits X & Y", 200L, listOf(touch, dut), wires, "dut", "X=2.438, Y=-1.812", "Core") {
          val vx = (it.runtime.outputs["x"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          val vy = (it.runtime.outputs["y"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          (approx(vx, 2.438) && approx(vy, -1.812)) to "X=${formatNumberClean(vx)}, Y=${formatNumberClean(vy)}"
        }
      }

      ComponentType.VECTOR2_DIST_DIAGONAL -> {
        val posA =
          CircuitComponent(
            id = "srcA",
            type = ComponentType.TOUCHSCREEN_COMPONENT,
            gridX = 0,
            gridY = 0,
            runtime = ComponentRuntime(touchX = 1.0, touchY = 2.0),
          )
        val posB =
          CircuitComponent(
            id = "srcB",
            type = ComponentType.TOUCHSCREEN,
            gridX = 0,
            gridY = 2,
            runtime = ComponentRuntime(touchX = 4.0, touchY = 6.0),
          )
        val dut =
          CircuitComponent(
            id = "dut",
            type = type,
            gridX = 3,
            gridY = 0,
            config = ComponentConfig(constA = 0.0, constB = 0.0, constVecBX = 3.0, constVecBY = 4.0),
          )
        runSim("Unwired fallback Pos A(0,0)->Pos B(3,4) hypot=5", 100L, listOf(dut), emptyList(), "dut", "Out=5", "Adaptability") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 5.0) to "Out=${formatNumberClean(v)}"
        }
        runSim(
          "Wired 2-Pos Diagonal (1,2) -> (4,6) = 5",
          200L,
          listOf(posA, posB, dut),
          listOf(Wire("wa", "srcA", "out", "dut", "a"), Wire("wb", "srcB", "out", "dut", "b")),
          "dut",
          "Out=5",
          "Core",
        ) {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 5.0) to "Out=${formatNumberClean(v)}"
        }
        val zeroPosB = posB.copy(runtime = posB.runtime.copy(touchX = 2.0, touchY = 3.0))
        runSim(
          "Diagonal Δ(1,1) rounds √2 to 3 decimals (1.414)",
          300L,
          listOf(posA, zeroPosB, dut),
          listOf(Wire("wa", "srcA", "out", "dut", "a"), Wire("wb", "srcB", "out", "dut", "b")),
          "dut",
          "Out=1.414",
          "Accuracy",
        ) {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 1.414) to "Out=${formatNumberClean(v)}"
        }
      }

      ComponentType.VECTOR2_DIST_STRAIGHT -> {
        val posA =
          CircuitComponent(
            id = "srcA",
            type = ComponentType.TOUCHSCREEN,
            gridX = 0,
            gridY = 0,
            runtime = ComponentRuntime(touchX = -2.25, touchY = 1.5),
          )
        val posB =
          CircuitComponent(
            id = "srcB",
            type = ComponentType.TOUCHSCREEN_COMPONENT,
            gridX = 0,
            gridY = 2,
            runtime = ComponentRuntime(touchX = 1.75, touchY = -2.5),
          )
        val dut =
          CircuitComponent(
            id = "dut",
            type = type,
            gridX = 3,
            gridY = 0,
            config = ComponentConfig(constA = 1.0, constB = 1.0, constVecBX = 4.0, constVecBY = 5.0),
          )
        runSim("Unwired fallback Pos A(1,1)->Pos B(4,5) = |3|+|4|=7", 100L, listOf(dut), emptyList(), "dut", "Out=7", "Adaptability") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 7.0) to "Out=${formatNumberClean(v)}"
        }
        runSim(
          "Wired 2-Pos Straight (-2.25,1.5) -> (1.75,-2.5) = 8",
          200L,
          listOf(posA, posB, dut),
          listOf(Wire("wa", "srcA", "out", "dut", "a"), Wire("wb", "srcB", "out", "dut", "b")),
          "dut",
          "Out=8",
          "Core",
        ) {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 8.0) to "Out=${formatNumberClean(v)}"
        }
      }

      ComponentType.VECTOR2_NORMALIZE -> {
        val touch =
          CircuitComponent(
            id = "src",
            type = ComponentType.TOUCHSCREEN,
            gridX = 0,
            gridY = 0,
            runtime = ComponentRuntime(touchX = 3.0, touchY = 4.0),
          )
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0, config = ComponentConfig(constA = 0.0, constB = 0.0))
        runSim("Zero Vector2 (0, 0) normalizes to 0", 100L, listOf(dut), emptyList(), "dut", "Out=0", "Flexibility") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 0.0) to "Out=${formatNumberClean(v)}"
        }
        runSim("Non-zero Vector2 (3, 4) normalizes to unit length 1", 200L, listOf(touch, dut), listOf(Wire("w1", "src", "out", "dut", "in")), "dut", "Out=1", "Core") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 1.0) to "Out=${formatNumberClean(v)}"
        }
      }

      ComponentType.VECTOR2_MAGNITUDE -> {
        val touch =
          CircuitComponent(
            id = "src",
            type = ComponentType.TOUCHSCREEN_COMPONENT,
            gridX = 0,
            gridY = 0,
            runtime = ComponentRuntime(touchX = 2.0, touchY = 3.0),
          )
        val dut = CircuitComponent(id = "dut", type = type, gridX = 3, gridY = 0, config = ComponentConfig(constA = 5.0, constB = 12.0))
        runSim("Unwired fallback (5, 12) -> magnitude=13", 100L, listOf(dut), emptyList(), "dut", "Out=13", "Adaptability") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 13.0) to "Out=${formatNumberClean(v)}"
        }
        runSim("Wired (2, 3) magnitude caps at 3 decimals (3.606)", 200L, listOf(touch, dut), listOf(Wire("w1", "src", "out", "dut", "in")), "dut", "Out=3.606", "Core") {
          val v = (it.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
          approx(v, 3.606) to "Out=${formatNumberClean(v)}"
        }
      }

      ComponentType.TOUCHSCREEN,
      ComponentType.TOUCHSCREEN_COMPONENT -> {
        val dut = CircuitComponent(id = "dut", type = type, gridX = 0, gridY = 0)
        val s1 = runSim("Default idle (0, 0)", 100L, listOf(dut), emptyList(), "dut", "Out=(0, 0)", "Core") {
          (it.runtime.outputs["out"] == SignalValue.Vector2Val(0.0, 0.0)) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        val tapped1 = s1.map { it.copy(runtime = it.runtime.copy(touchX = 2.4375, touchY = -1.8125)) }
        val s2 = runSim("Tap at (2.438, -1.812) caps at 3 decimals", 200L, tapped1, emptyList(), "dut", "Out=(2.438, -1.812)", "Reaction") {
          val out = it.runtime.outputs["out"] as? SignalValue.Vector2Val
          val ok = out != null && approx(out.x, 2.438) && approx(out.y, -1.812)
          ok to "Out=${out?.formatShort()}"
        }
        val tapped2 = s2.map { it.copy(runtime = it.runtime.copy(touchX = -7.12549, touchY = 4.9375)) }
        runSim("Re-tap updates & caps precision at 3 decimals (-7.125, 4.938)", 300L, tapped2, emptyList(), "dut", "Out=(-7.125, 4.938)", "Adaptability") {
          val out = it.runtime.outputs["out"] as? SignalValue.Vector2Val
          val ok = out != null && approx(out.x, -7.125) && approx(out.y, 4.938)
          ok to "Out=${out?.formatShort()}"
        }
      }

      ComponentType.UI_PLACER -> {
        val dut =
          CircuitComponent(
            id = "dut",
            type = type,
            gridX = 0,
            gridY = 0,
            config = ComponentConfig(uiPlacerToggleable = true, uiPlacerSize = 72.0, uiPlacerX = 0.25f, uiPlacerY = 0.70f),
            runtime = ComponentRuntime(uiButtonActive = false),
          )
        val s1 = runSim("Idle Grounds HUD button outputs Rel=FALSE", 100L, listOf(dut), emptyList(), "dut", "Out=FALSE", "Core") {
          (it.runtime.outputs["out"] == SignalValue.BoolVal(false)) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        val pressed = s1.map { it.copy(runtime = it.runtime.copy(uiButtonActive = true)) }
        val s2 = runSim("Active HUD tap latches Toggleable Rel=TRUE", 200L, pressed, emptyList(), "dut", "Out=TRUE", "Reaction") {
          (it.runtime.outputs["out"] == SignalValue.BoolVal(true)) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
        val released = s2.map { it.copy(runtime = it.runtime.copy(uiButtonActive = false)) }
        runSim("Release / Second toggle returns Rel=FALSE", 300L, released, emptyList(), "dut", "Out=FALSE", "Adaptability") {
          (it.runtime.outputs["out"] == SignalValue.BoolVal(false)) to "Out=${it.runtime.outputs["out"]?.formatShort()}"
        }
      }

      ComponentType.SCREEN_UI -> {
        val srcVal =
          CircuitComponent(
            id = "src_val",
            type = ComponentType.CONSTANT,
            gridX = -4,
            gridY = 0,
            config = ComponentConfig(constantMode = ConstantMode.NUMBER, constantNumber = 42.5),
          )
        val srcCol =
          CircuitComponent(
            id = "src_col",
            type = ComponentType.CONSTANT,
            gridX = -4,
            gridY = 3,
            config = ComponentConfig(constantMode = ConstantMode.HEX_COLOR, constantHexColor = "#22D3EE"),
          )
        val dut =
          CircuitComponent(
            id = "dut",
            type = type,
            gridX = 0,
            gridY = 0,
            config = ComponentConfig(uiPlacerLabel = "SPD", screenUiDefaultHex = "#38BDF8"),
          )
        val wires =
          listOf(
            Wire(fromComponentId = "src_val", fromPortId = "out", toComponentId = "dut", toPortId = "value"),
            Wire(fromComponentId = "src_col", fromPortId = "out", toComponentId = "dut", toPortId = "color"),
          )
        runSim("Receives Universal value & HEX/RGB color tint", 100L, listOf(srcVal, srcCol, dut), wires, "dut", "Val=42.5", "Core") {
          val okVal = it.runtime.inputs["value"] == SignalValue.NumberVal(42.5)
          val okCol = it.runtime.inputs["color"] == SignalValue.HexColorVal("#22D3EE")
          (okVal && okCol) to "Val=${it.runtime.inputs["value"]?.formatShort()} Col=${it.runtime.inputs["color"]?.formatShort()}"
        }
        val rgbCol = srcCol.copy(config = ComponentConfig(constantMode = ConstantMode.RGB, constantRgbR = 255, constantRgbG = 80, constantRgbB = 120))
        runSim("Accepts RGB color signal seamlessly", 200L, listOf(srcVal, rgbCol, dut), wires, "dut", "Col=RGB(255,80,120)", "Adaptability") {
          val okCol = it.runtime.inputs["color"] == SignalValue.RgbVal(255, 80, 120)
          okCol to "Col=${it.runtime.inputs["color"]?.formatShort()}"
        }
      }
    }

    return traces to ticks
  }

  private suspend fun playtestTenConnectionCombinations(
    type: ComponentType,
    onComboDone: suspend (Int) -> Unit,
  ): Pair<List<BugTestTickTrace>, Int> {
    data class ComboCase(
      val label: String,
      val fromComp: CircuitComponent,
      val fromPortId: String,
      val toComp: CircuitComponent,
      val toPortId: String,
      val expectValid: Boolean,
      val isInboundToDut: Boolean,
    )

    val rng = Random.Default
    val dut = buildProbeComponent("dut_conn", type, 4, 4)

    // Build randomized real peer instances from all component types across the catalog
    val peerNodes =
      ComponentType.entries.mapIndexed { idx, peerType ->
        buildProbeComponent("rp_${idx}_${peerType.name.lowercase()}", peerType, 8, idx * 2)
      }

    val properIn = mutableListOf<ComboCase>()
    val properOut = mutableListOf<ComboCase>()
    val improperIn = mutableListOf<ComboCase>()
    val improperOut = mutableListOf<ComboCase>()

    val inPorts = type.ports.filter { it.direction == NodeDirection.INPUT }
    val outPorts = type.ports.filter { it.direction == NodeDirection.OUTPUT }

    for (peer in peerNodes) {
      val peerIns = peer.type.ports.filter { it.direction == NodeDirection.INPUT }
      val peerOuts = peer.type.ports.filter { it.direction == NodeDirection.OUTPUT }

      // Inbound to DUT: peer.out -> dut.in (proper / improper mismatch) & peer.in -> dut.in (In->In improper)
      for (dutIn in inPorts) {
        for (pOut in peerOuts) {
          val ok = CircuitSimulator.arePortsWireCompatible(pOut, dutIn)
          val item =
            ComboCase(
              label = "${peer.type.shortLabel}.${pOut.label} -> ${type.shortLabel}.${dutIn.label}",
              fromComp = peer,
              fromPortId = pOut.id,
              toComp = dut,
              toPortId = dutIn.id,
              expectValid = ok,
              isInboundToDut = true,
            )
          if (ok) properIn.add(item) else improperIn.add(item)
        }
        for (pIn in peerIns) {
          improperIn.add(
            ComboCase(
              label = "In->In: ${peer.type.shortLabel}.${pIn.label} -> ${type.shortLabel}.${dutIn.label}",
              fromComp = peer,
              fromPortId = pIn.id,
              toComp = dut,
              toPortId = dutIn.id,
              expectValid = false,
              isInboundToDut = true,
            ),
          )
        }
      }

      // Outbound from DUT: dut.out -> peer.in (proper / improper mismatch) & dut.out -> peer.out (Out->Out improper)
      for (dutOut in outPorts) {
        for (pIn in peerIns) {
          val ok = CircuitSimulator.arePortsWireCompatible(dutOut, pIn)
          val item =
            ComboCase(
              label = "${type.shortLabel}.${dutOut.label} -> ${peer.type.shortLabel}.${pIn.label}",
              fromComp = dut,
              fromPortId = dutOut.id,
              toComp = peer,
              toPortId = pIn.id,
              expectValid = ok,
              isInboundToDut = false,
            )
          if (ok) properOut.add(item) else improperOut.add(item)
        }
        for (pOut in peerOuts) {
          improperOut.add(
            ComboCase(
              label = "Out->Out: ${type.shortLabel}.${dutOut.label} -> ${peer.type.shortLabel}.${pOut.label}",
              fromComp = dut,
              fromPortId = dutOut.id,
              toComp = peer,
              toPortId = pOut.id,
              expectValid = false,
              isInboundToDut = false,
            ),
          )
        }
      }
    }

    // Add self-port / self-loop improper checks on DUT itself
    for (pIn in inPorts) {
      improperIn.add(ComboCase("Self-port: ${type.shortLabel}.${pIn.label} -> itself", dut, pIn.id, dut, pIn.id, false, true))
      outPorts.firstOrNull()?.let { fOut ->
        improperIn.add(ComboCase("Self-loop: ${type.shortLabel}.${fOut.label} -> .${pIn.label}", dut, fOut.id, dut, pIn.id, false, true))
      }
    }
    for (pOut in outPorts) {
      improperOut.add(ComboCase("Self-port: ${type.shortLabel}.${pOut.label} -> itself", dut, pOut.id, dut, pOut.id, false, false))
    }

    // Shuffle randomly across peers and interleave IN + OUT directions
    val shuffledProperIn = properIn.shuffled(rng).iterator()
    val shuffledProperOut = properOut.shuffled(rng).iterator()
    val properPool = mutableListOf<ComboCase>()
    while (properPool.size < 5 && (shuffledProperIn.hasNext() || shuffledProperOut.hasNext())) {
      if (shuffledProperIn.hasNext()) properPool.add(shuffledProperIn.next())
      if (properPool.size < 5 && shuffledProperOut.hasNext()) properPool.add(shuffledProperOut.next())
    }

    val needImproper = COMBOS_PER_COMPONENT - properPool.size
    val shuffledImproperIn = improperIn.shuffled(rng).iterator()
    val shuffledImproperOut = improperOut.shuffled(rng).iterator()
    val improperPool = mutableListOf<ComboCase>()
    while (improperPool.size < needImproper && (shuffledImproperIn.hasNext() || shuffledImproperOut.hasNext())) {
      if (shuffledImproperIn.hasNext()) improperPool.add(shuffledImproperIn.next())
      if (improperPool.size < needImproper && shuffledImproperOut.hasNext()) improperPool.add(shuffledImproperOut.next())
    }

    val mixedCombos = mutableListOf<ComboCase>()
    val maxIdx = maxOf(properPool.size, improperPool.size)
    for (i in 0 until maxIdx) {
      if (i < properPool.size) mixedCombos.add(properPool[i])
      if (i < improperPool.size) mixedCombos.add(improperPool[i])
    }

    val traces = mutableListOf<BugTestTickTrace>()
    var ticks = 0
    mixedCombos.take(COMBOS_PER_COMPONENT).forEachIndexed { idx, combo ->
      val pFrom = combo.fromComp.type.ports.first { it.id == combo.fromPortId }
      val pTo = combo.toComp.type.ports.first { it.id == combo.toPortId }
      val validation = CircuitSimulator.validateWire(combo.fromComp, pFrom, combo.toComp, pTo)
      val validBool = validation is WireValidationResult.Valid

      val activeComps = listOf(combo.fromComp, combo.toComp).distinctBy { it.id }
      val testWire = Wire("combo_${type.name}_$idx", combo.fromComp.id, combo.fromPortId, combo.toComp.id, combo.toPortId)
      val stepped = CircuitSimulator.step(activeComps, listOf(testWire), (idx + 1) * 25L)
      ticks++
      val steppedDut = stepped.first { it.id == "dut_conn" }
      val hasNaN =
        stepped.any { c ->
          c.runtime.outputs.values.any { v -> v is SignalValue.NumberVal && (v.value.isNaN() || v.value.isInfinite()) }
        }
      val engineSafe = !steppedDut.runtime.divideByZero && !hasNaN

      val passed = (validBool == combo.expectValid) && engineSafe
      val reasonText =
        when (validation) {
          is WireValidationResult.Valid -> "Valid"
          is WireValidationResult.Invalid -> "Invalid(${validation.reason})"
        }
      val dirTag = if (combo.isInboundToDut) "IN" else "OUT"
      val (inSnap, outSnap) = formatPortMap(steppedDut)
      traces.add(
        BugTestTickTrace(
          stepLabel = "Random Wiring $idx+1/$COMBOS_PER_COMPONENT [$dirTag ${if (combo.expectValid) "PROPER" else "IMPROPER"}] ${combo.label}".replace("$idx+1", "${idx + 1}"),
          tickMs = (idx + 1) * 25L,
          inputsSnapshot = "${pFrom.signalType.displayName}(${pFrom.direction.name}) -> ${pTo.signalType.displayName}(${pTo.direction.name}) | $inSnap",
          outputsSnapshot = "Rule=$reasonText | $outSnap",
          internalState = "dir=$dirTag, comboIndex=${idx + 1}/$COMBOS_PER_COMPONENT, engineSafe=$engineSafe",
          expected = if (combo.expectValid) "Accepted (Proper) & clean tick" else "Rejected (Improper) & engine isolated",
          actual = "$reasonText, engineSafe=$engineSafe",
          passed = passed,
          taskAspect = if (combo.expectValid) "Proper" else "Improper",
        ),
      )
      onComboDone(idx + 1)
    }

    return traces to ticks
  }

  private suspend fun playtestFiveConfigCombinations(
    type: ComponentType,
    onConfigDone: suspend (Int) -> Unit,
  ): Pair<List<BugTestTickTrace>, Int> {
    data class ConfigCase(
      val label: String,
      val isProper: Boolean,
      val setup: () -> CircuitComponent,
      val verify: (CircuitComponent) -> Pair<Boolean, String>,
    )

    fun noNaN(comp: CircuitComponent): Boolean =
      comp.runtime.outputs.values.none { v ->
        when (v) {
          is SignalValue.NumberVal -> v.value.isNaN() || v.value.isInfinite()
          is SignalValue.Vector2Val -> v.x.isNaN() || v.x.isInfinite() || v.y.isNaN() || v.y.isInfinite()
          else -> false
        }
      }

    val base = buildProbeComponent("cfg_${type.name.lowercase()}", type, 0, 0)
    val cfgCases =
      listOf(
        // 1. Proper: Custom valid domain configuration + clean evaluation
        ConfigCase(
          label = "Custom valid config evaluation",
          isProper = true,
          setup = {
            when (type) {
              ComponentType.CONSTANT ->
                base.copy(config = base.config.copy(constantMode = ConstantMode.VECTOR2, constantVecX = 3.125, constantVecY = -4.375))
              ComponentType.ROUND ->
                base.copy(config = base.config.copy(roundDecimals = 3, constIn = 2.71828))
              ComponentType.COUNTER ->
                base.copy(config = base.config.copy(counterStep = 0.25, counterDefault = 1.5), runtime = ComponentRuntime(counterValue = 1.5))
              ComponentType.SCREEN ->
                base.copy(config = base.config.copy(customDisplayText = "V1.9_CFG"))
              ComponentType.SCREEN_8X8 ->
                base.copy(config = base.config.copy(screen8x8Resolution = 16, screen8x8UseVector2Input = true, screen8x8KeepTrail = true))
              ComponentType.RGB_SOURCE ->
                base.copy(config = base.config.copy(rgbSourceHex = "#22D3EE"))
              ComponentType.HEX_ENCODER ->
                base.copy(config = base.config.copy(hexEncoderR = 16, hexEncoderG = 185, hexEncoderB = 129))
              ComponentType.LAMP ->
                base.copy(config = base.config.copy(lampDefaultHex = "#A855F7"))
              ComponentType.MEMORY_1BIT ->
                base.copy(config = base.config.copy(memoryDefaultMode = ConstantMode.HEX_COLOR, memoryDefaultHexColor = "#38BDF8"))
              ComponentType.MEMORY_8BIT ->
                base.copy(config = base.config.copy(memory8Address = 6), runtime = ComponentRuntime(memory8Slots = mapOf(6 to SignalValue.NumberVal(6.5))))
              ComponentType.TOUCHSCREEN,
              ComponentType.TOUCHSCREEN_COMPONENT ->
                base.copy(runtime = ComponentRuntime(touchX = 1.234, touchY = -5.678))
              ComponentType.UI_PLACER ->
                base.copy(config = base.config.copy(uiPlacerToggleable = true, uiPlacerHoldable = false, uiPlacerSize = 84.0, uiPlacerX = 0.22f, uiPlacerY = 0.72f), runtime = ComponentRuntime(uiButtonActive = true))
              ComponentType.SCREEN_UI ->
                base.copy(config = base.config.copy(uiPlacerLabel = "HUD", screenUiDefaultHex = "#10B981", uiPlacerX = 0.25f, uiPlacerY = 0.20f))
              else ->
                base.copy(config = base.config.copy(constA = 6.25, constB = 2.5, constIn = 3.0, constStrA = "CFG", constStrB = "TEST", constStrIn = "Circuitry"))
            }
          },
          verify = { c ->
            val ok = !c.runtime.divideByZero && noNaN(c)
            val specificOk =
              when (type) {
                ComponentType.CONSTANT -> c.runtime.outputs["out"] == SignalValue.Vector2Val(3.125, -4.375)
                ComponentType.ROUND -> c.runtime.outputs["out"] == SignalValue.NumberVal(2.718)
                ComponentType.RGB_SOURCE -> c.runtime.outputs["out"] == SignalValue.RgbVal(34, 211, 238)
                ComponentType.HEX_ENCODER -> c.runtime.outputs["out"] == SignalValue.HexColorVal("#10B981")
                ComponentType.MEMORY_8BIT -> c.runtime.outputs["out"] == SignalValue.NumberVal(6.5)
                ComponentType.TOUCHSCREEN,
                ComponentType.TOUCHSCREEN_COMPONENT -> c.runtime.outputs["out"] == SignalValue.Vector2Val(1.234, -5.678)
                ComponentType.UI_PLACER -> c.runtime.outputs["out"] == SignalValue.BoolVal(true)
                else -> true
              }
            (ok && specificOk) to "out=${formatPortMap(c).second}"
          },
        ),
        // 2. Proper: Codec round-trip persistence + rotation=270° determinism
        ConfigCase(
          label = "Config codec round-trip & 270° rotation",
          isProper = true,
          setup = {
            base.copy(
              rotationSteps = 3,
              config = base.config.copy(
                constantMode = ConstantMode.RGB,
                constantRgbR = 12,
                constantRgbG = 210,
                constantRgbB = 250,
                roundDecimals = 2,
                screen8x8Resolution = 32,
                constA = 4.125,
                constB = 2.5,
                constIn = 2.0,
              ),
            )
          },
          verify = { c ->
            val json = CircuitSaveCodec.encode(SavedCircuitSnapshot(appVersion = CircuitSaveCodec.CURRENT_APP_VERSION, components = listOf(c), wires = emptyList()), "CfgTest")
            val decoded = CircuitSaveCodec.decode(json).getOrNull()?.components?.firstOrNull()
            val roundTripOk = decoded != null && decoded.type == c.type && decoded.rotationSteps == 3 && !c.runtime.divideByZero && noNaN(c)
            roundTripOk to "rot=${decoded?.rotationSteps}, roundTrip=$roundTripOk"
          },
        ),
        // 3. Proper: Alternate valid boundary config (3-decimal precision / mode switch)
        ConfigCase(
          label = "Boundary valid config & 3-decimal cap",
          isProper = true,
          setup = {
            when (type) {
              ComponentType.CONSTANT ->
                base.copy(config = base.config.copy(constantMode = ConstantMode.UNDEFINED))
              ComponentType.ROUND ->
                base.copy(config = base.config.copy(roundDecimals = 0, constIn = 9.4))
              ComponentType.BUTTON ->
                base.copy(config = base.config.copy(buttonToggleable = false), runtime = ComponentRuntime(buttonActive = false))
              ComponentType.SCREEN_8X8 ->
                base.copy(config = base.config.copy(screen8x8Resolution = 64, screen8x8UseVector2Input = false, constA = 63.0, constB = 63.0))
              ComponentType.VECTOR2_DIST_DIAGONAL ->
                base.copy(config = base.config.copy(constA = 0.0, constB = 0.0, constVecBX = 1.0, constVecBY = 1.0))
              ComponentType.TOUCHSCREEN,
              ComponentType.TOUCHSCREEN_COMPONENT ->
                base.copy(runtime = ComponentRuntime(touchX = 0.001, touchY = -0.001))
              else ->
                base.copy(config = base.config.copy(constA = 1.5, constB = 3.0, constIn = 1.0, memory8Address = 8))
            }
          },
          verify = { c ->
            val ok = !c.runtime.divideByZero && noNaN(c)
            val boundOk =
              when (type) {
                ComponentType.CONSTANT -> c.runtime.outputs["out"] == SignalValue.Unconnected
                ComponentType.ROUND -> c.runtime.outputs["out"] == SignalValue.NumberVal(9.0)
                ComponentType.VECTOR2_DIST_DIAGONAL -> c.runtime.outputs["out"] == SignalValue.NumberVal(1.414)
                else -> true
              }
            (ok && boundOk) to "out=${formatPortMap(c).second}"
          },
        ),
        // 4. Improper: Out-of-bounds parameters & malformed strings
        ConfigCase(
          label = "Improper OOB config bounds defense",
          isProper = false,
          setup = {
            base.copy(
              config =
                base.config.copy(
                  roundDecimals = 99,
                  screen8x8Resolution = 999,
                  memory8Address = 99,
                  hexEncoderR = 999,
                  hexEncoderG = -40,
                  hexEncoderB = 300,
                  rgbSourceHex = "NOT_A_HEX",
                  lampDefaultHex = "ZZZ",
                  constA = 20.0,
                  constB = 0.0, // division/modulo zero trap handled safely via divideByZero flag
                  constIn = -99.0, // mux selector / clamp check
                  constStrIn = "",
                ),
            )
          },
          verify = { c ->
            val safe = noNaN(c)
            val oobOk =
              when (type) {
                ComponentType.DIVIDE,
                ComponentType.MODULO -> c.runtime.divideByZero && safe
                ComponentType.ROUND -> {
                  val out = (c.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
                  !out.isNaN() && safe
                }
                else -> safe
              }
            oobOk to "safe=$safe, div0=${c.runtime.divideByZero}"
          },
        ),
        // 5. Improper: Negative / inverted indices, oversized display text, or over-precision truncation
        ConfigCase(
          label = "Improper inverted bounds & 3-dec sanitization",
          isProper = false,
          setup = {
            base.copy(
              config =
                base.config.copy(
                  roundDecimals = -5,
                  screen8x8Resolution = -8,
                  memory8Address = -3,
                  customDisplayText = "OVERSIZED_CONFIG_LABEL_1234567890",
                  constA = -2.0,
                  constB = 0.5, // POW(-2, 0.5) domain fault handled safely
                  constIn = 3.14159265,
                  constStrA = "x",
                  constStrB = "y",
                  constStrIn = "ab",
                ),
              runtime = base.runtime.copy(touchX = 3.14159265, touchY = -2.7182818),
            )
          },
          verify = { c ->
            val safe = noNaN(c)
            val domainOk =
              when (type) {
                ComponentType.POWER -> c.runtime.divideByZero && safe
                ComponentType.TOUCHSCREEN,
                ComponentType.TOUCHSCREEN_COMPONENT -> {
                  val vec = c.runtime.outputs["out"] as? SignalValue.Vector2Val
                  vec != null && approx(vec.x, 3.142) && approx(vec.y, -2.718)
                }
                else -> safe
              }
            domainOk to "safe=$safe, out=${formatPortMap(c).second}"
          },
        ),
      )

    val traces = mutableListOf<BugTestTickTrace>()
    var ticks = 0
    cfgCases.forEachIndexed { idx, cfgCase ->
      val configured = cfgCase.setup()
      val stepped = CircuitSimulator.step(listOf(configured), emptyList(), (idx + 1) * 20L).first()
      ticks++
      val (passed, actualDetail) = cfgCase.verify(stepped)
      val (inSnap, outSnap) = formatPortMap(stepped)
      traces.add(
        BugTestTickTrace(
          stepLabel = "Config ${idx + 1}/$CONFIG_COMBOS_PER_COMPONENT [${if (cfgCase.isProper) "PROPER" else "IMPROPER"}] ${cfgCase.label}",
          tickMs = (idx + 1) * 20L,
          inputsSnapshot = "Standalone ${type.shortLabel} | $inSnap",
          outputsSnapshot = outSnap,
          internalState = "rot=${stepped.rotationSteps}, div0=${stepped.runtime.divideByZero}",
          expected = if (cfgCase.isProper) "Valid config applied cleanly" else "Improper config sanitized/clamped safely",
          actual = actualDetail,
          passed = passed,
          taskAspect = if (cfgCase.isProper) "ConfigProper" else "ConfigImproper",
        ),
      )
      onConfigDone(idx + 1)
    }

    return traces to ticks
  }

  private data class CrossMatrixResult(
    val traces: List<BugTestTickTrace>,
    val ticks: Int,
    val properCount: Int,
    val improperCount: Int,
  )

  private fun buildProbeComponent(
    id: String,
    type: ComponentType,
    gridX: Int,
    gridY: Int,
  ): CircuitComponent =
    CircuitComponent(
      id = id,
      type = type,
      gridX = gridX,
      gridY = gridY,
      config =
        ComponentConfig(
          constantMode = ConstantMode.NUMBER,
          constantNumber = 3.0,
          counterDefault = 2.0,
          constA = 5.0,
          constB = 2.0,
          constIn = 2.0,
          constStrA = "AB",
          constStrB = "CD",
          constStrIn = "Circuit",
          rgbSourceHex = "#38BDF8",
          hexEncoderR = 255,
          hexEncoderG = 145,
          hexEncoderB = 0,
          lampDefaultHex = "#FF9100",
          memory8Address = 1,
          buttonToggleable = true,
          dualButtonAToggleable = true,
        ),
      runtime =
        ComponentRuntime(
          counterValue = 2.0,
          touchX = 3.0,
          touchY = 4.0,
          buttonActive = true,
          dualActiveA = true,
        ),
    )

  private suspend fun playtestCrossComponentCombinations(
    dutType: ComponentType,
    onCrossDone: suspend (Int, String) -> Unit,
  ): CrossMatrixResult {
    data class MatrixProbe(
      val label: String,
      val fromComp: CircuitComponent,
      val fromPortId: String,
      val toComp: CircuitComponent,
      val toPortId: String,
      val expectValid: Boolean,
      val extraNodes: List<CircuitComponent> = emptyList(),
    )

    val dut = buildProbeComponent("dut_mx", dutType, 0, 0)
    val bridgeConst =
      CircuitComponent(
        id = "br_const",
        type = ComponentType.CONSTANT,
        gridX = 8,
        gridY = 0,
        config = ComponentConfig(constantMode = ConstantMode.NUMBER, constantNumber = 2.0),
      )
    val bridgeScreen = CircuitComponent(id = "br_scr", type = ComponentType.SCREEN, gridX = 8, gridY = 4)

    fun isCompat(outPort: com.example.circuit.model.PortSpec, inPort: com.example.circuit.model.PortSpec): Boolean =
      CircuitSimulator.arePortsWireCompatible(outPort, inPort)

    var doneCount = 0
    var ticks = 0
    var totalProper = 0
    var totalImproper = 0
    val failureTraces = mutableListOf<BugTestTickTrace>()
    val catStats = mutableMapOf<ComponentCategory, IntArray>() // [properOk, improperOk, total]

    for (peerType in ComponentType.entries) {
      val peer = buildProbeComponent("peer_${peerType.name.lowercase()}", peerType, 4, 0)
      val dutIns = dutType.ports.filter { it.direction == NodeDirection.INPUT }
      val dutOuts = dutType.ports.filter { it.direction == NodeDirection.OUTPUT }
      val peerIns = peerType.ports.filter { it.direction == NodeDirection.INPUT }
      val peerOuts = peerType.ports.filter { it.direction == NodeDirection.OUTPUT }

      val properPool = mutableListOf<MatrixProbe>()
      for (po in dutOuts) {
        for (pi in peerIns) {
          if (isCompat(po, pi)) {
            properPool.add(MatrixProbe("${dutType.shortLabel}.${po.label} -> ${peerType.shortLabel}.${pi.label}", dut, po.id, peer, pi.id, true))
          }
        }
      }
      for (po in peerOuts) {
        for (pi in dutIns) {
          if (isCompat(po, pi)) {
            properPool.add(MatrixProbe("${peerType.shortLabel}.${po.label} -> ${dutType.shortLabel}.${pi.label}", peer, po.id, dut, pi.id, true))
          }
        }
      }
      if (properPool.size < 2) {
        for (pi in peerIns) {
          if (!pi.vehicleConnectionOnly) {
            properPool.add(MatrixProbe("BridgeConst -> ${peerType.shortLabel}.${pi.label}", bridgeConst, "out", peer, pi.id, true, listOf(bridgeConst)))
          }
        }
        for (pi in dutIns) {
          if (!pi.vehicleConnectionOnly) {
            properPool.add(MatrixProbe("BridgeConst -> ${dutType.shortLabel}.${pi.label}", bridgeConst, "out", dut, pi.id, true, listOf(bridgeConst)))
          }
        }
        for (po in dutOuts) {
          if (!po.vehicleConnectionOnly) {
            properPool.add(MatrixProbe("${dutType.shortLabel}.${po.label} -> BridgeScreen", dut, po.id, bridgeScreen, "in", true, listOf(bridgeScreen)))
          }
        }
        for (po in peerOuts) {
          if (!po.vehicleConnectionOnly) {
            properPool.add(MatrixProbe("${peerType.shortLabel}.${po.label} -> BridgeScreen", peer, po.id, bridgeScreen, "in", true, listOf(bridgeScreen)))
          }
        }
      }

      val improperPool = mutableListOf<MatrixProbe>()
      // 1. Type-mismatched Output -> Input between DUT and Peer
      for (po in dutOuts) {
        for (pi in peerIns) {
          if (!isCompat(po, pi)) {
            improperPool.add(MatrixProbe("Mismatch ${dutType.shortLabel}.${po.label} -> ${peerType.shortLabel}.${pi.label}", dut, po.id, peer, pi.id, false))
          }
        }
      }
      for (po in peerOuts) {
        for (pi in dutIns) {
          if (!isCompat(po, pi)) {
            improperPool.add(MatrixProbe("Mismatch ${peerType.shortLabel}.${po.label} -> ${dutType.shortLabel}.${pi.label}", peer, po.id, dut, pi.id, false))
          }
        }
      }
      // 2. Output -> Output direction violations between DUT and Peer
      for (poA in dutOuts) {
        for (poB in peerOuts) {
          improperPool.add(MatrixProbe("Out->Out ${dutType.shortLabel}.${poA.label} -> ${peerType.shortLabel}.${poB.label}", dut, poA.id, peer, poB.id, false))
          improperPool.add(MatrixProbe("Out->Out ${peerType.shortLabel}.${poB.label} -> ${dutType.shortLabel}.${poA.label}", peer, poB.id, dut, poA.id, false))
        }
      }
      // 3. Input -> Input direction violations between DUT and Peer
      for (piA in dutIns) {
        for (piB in peerIns) {
          improperPool.add(MatrixProbe("In->In ${dutType.shortLabel}.${piA.label} -> ${peerType.shortLabel}.${piB.label}", dut, piA.id, peer, piB.id, false))
          improperPool.add(MatrixProbe("In->In ${peerType.shortLabel}.${piB.label} -> ${dutType.shortLabel}.${piA.label}", peer, piB.id, dut, piA.id, false))
        }
      }
      // 4. Self-wire fallback when DUT only has Inputs and Peer only has Outputs (e.g. SCREEN + CONSTANT)
      for (pA in dutType.ports) {
        for (pB in dutType.ports) {
          improperPool.add(MatrixProbe("Self ${dutType.shortLabel}.${pA.label} -> ${dutType.shortLabel}.${pB.label}", dut, pA.id, dut, pB.id, false))
        }
      }
      for (pA in peerType.ports) {
        for (pB in peerType.ports) {
          improperPool.add(MatrixProbe("Self ${peerType.shortLabel}.${pA.label} -> ${peerType.shortLabel}.${pB.label}", peer, pA.id, peer, pB.id, false))
        }
      }

      val distinctProper = properPool.distinctBy { "${it.fromComp.id}:${it.fromPortId}->${it.toComp.id}:${it.toPortId}" }
      val distinctImproper = improperPool.distinctBy { "${it.fromComp.id}:${it.fromPortId}->${it.toComp.id}:${it.toPortId}" }

      val p1 = distinctProper[0]
      val p2 = distinctProper.getOrElse(1) { distinctProper[0] }
      val i1 = distinctImproper[0]
      val i2 = distinctImproper.getOrElse(1) { distinctImproper[0] }
      val fourProbes = listOf(p1, i1, p2, i2)

      val stats = catStats.getOrPut(peerType.category) { IntArray(3) }
      for ((idxInPeer, probe) in fourProbes.withIndex()) {
        val pFrom = probe.fromComp.type.ports.first { it.id == probe.fromPortId }
        val pTo = probe.toComp.type.ports.first { it.id == probe.toPortId }
        val validation = CircuitSimulator.validateWire(probe.fromComp, pFrom, probe.toComp, pTo)
        val validBool = validation is WireValidationResult.Valid

        val activeNodes = (listOf(dut, peer) + probe.extraNodes).distinctBy { it.id }
        val testWire = Wire("mx_${dutType.name}_${peerType.name}_$idxInPeer", probe.fromComp.id, probe.fromPortId, probe.toComp.id, probe.toPortId)
        val stepped = CircuitSimulator.step(activeNodes, listOf(testWire), (doneCount + 1) * 10L)
        ticks++

        val steppedDut = stepped.first { it.id == dut.id }
        val hasNaN =
          stepped.any { c ->
            c.runtime.outputs.values.any { v -> v is SignalValue.NumberVal && (v.value.isNaN() || v.value.isInfinite()) }
          }
        val engineSafe =
          if (probe.expectValid) {
            !steppedDut.runtime.divideByZero && !hasNaN
          } else {
            !hasNaN
          }

        val ok = (validBool == probe.expectValid) && engineSafe
        stats[2]++
        if (probe.expectValid) {
          totalProper++
          if (ok) stats[0]++
        } else {
          totalImproper++
          if (ok) stats[1]++
        }

        if (!ok && failureTraces.size < 16) {
          val reasonText =
            when (validation) {
              is WireValidationResult.Valid -> "Valid"
              is WireValidationResult.Invalid -> "Invalid(${validation.reason})"
            }
          failureTraces.add(
            BugTestTickTrace(
              stepLabel = "Cross-Matrix FAIL vs ${peerType.displayName}: ${probe.label}",
              tickMs = (doneCount + 1) * 10L,
              inputsSnapshot = "${pFrom.signalType.displayName} -> ${pTo.signalType.displayName}",
              outputsSnapshot = "Rule=$reasonText, hasNaN=$hasNaN, div0=${steppedDut.runtime.divideByZero}",
              internalState = "peer=${peerType.name}, expectValid=${probe.expectValid}",
              expected = if (probe.expectValid) "Valid & clean step" else "Invalid & isolated step",
              actual = "$reasonText, engineSafe=$engineSafe",
              passed = false,
              taskAspect = if (probe.expectValid) "Proper" else "Improper",
            ),
          )
        }

        doneCount++
        onCrossDone(doneCount, peerType.shortLabel)
      }
    }

    val categoryTraces =
      ComponentCategory.entries.mapNotNull { cat ->
        val stats = catStats[cat] ?: return@mapNotNull null
        val peerCount = ComponentType.entries.count { it.category == cat }
        val expectedCat = peerCount * CROSS_MULTIPLIER
        val passedCat = stats[0] + stats[1]
        val catOk = passedCat == stats[2] && stats[2] == expectedCat
        BugTestTickTrace(
          stepLabel = "Cross-Matrix [${cat.displayName}] $passedCat/${stats[2]} (${peerCount}×$CROSS_MULTIPLIER Proper/Improper)",
          tickMs = ticks * 10L,
          inputsSnapshot = "$peerCount ${cat.displayName} peer component(s) × $CROSS_MULTIPLIER probes each",
          outputsSnapshot = "ProperOK=${stats[0]}, ImproperOK=${stats[1]}",
          internalState = "DUT=${dutType.shortLabel}, expected=$expectedCat, scanned=${stats[2]}",
          expected = "$expectedCat/$expectedCat Proper+Improper cross checks clean",
          actual = "$passedCat/${stats[2]} passed",
          passed = catOk,
          taskAspect = "Flexibility",
        )
      }

    return CrossMatrixResult(
      traces = categoryTraces + failureTraces,
      ticks = ticks,
      properCount = totalProper,
      improperCount = totalImproper,
    )
  }

  private fun playtestDeepPrecisionAndStress(): Pair<List<BugTestTickTrace>, Int> {
    val traces = mutableListOf<BugTestTickTrace>()
    var ticks = 0

    // 1. 120-tick chained precision check (Constant(1)/Constant(3) -> Divide -> Round(3))
    val c1 = numConst("dc1", 1.0)
    val c3 = numConst("dc3", 3.0)
    val div = CircuitComponent(id = "ddiv", type = ComponentType.DIVIDE, gridX = 3, gridY = 0)
    val rnd = CircuitComponent(id = "drnd", type = ComponentType.ROUND, gridX = 6, gridY = 0, config = ComponentConfig(roundDecimals = 3))
    val deepWires =
      listOf(
        Wire("dw1", "dc1", "out", "ddiv", "a"),
        Wire("dw2", "dc3", "out", "ddiv", "b"),
        Wire("dw3", "ddiv", "out", "drnd", "in"),
      )
    var chainState = listOf(c1, c3, div, rnd)
    repeat(120) { i ->
      chainState = CircuitSimulator.step(chainState, deepWires, (i + 1) * 20L)
      ticks++
    }
    val finalRounded = (chainState.first { it.id == "drnd" }.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
    traces.add(
      BugTestTickTrace(
        stepLabel = "120-tick 3-decimal stability loop (1 ÷ 3 -> Round 3)",
        tickMs = 2400L,
        inputsSnapshot = "A=1, B=3 across 120 continuous simulation ticks",
        outputsSnapshot = "Out=${formatNumberClean(finalRounded)}",
        internalState = "drift=${abs(finalRounded - 0.333)}",
        expected = "0.333 exact after 120 ticks",
        actual = formatNumberClean(finalRounded),
        passed = approx(finalRounded, 0.333),
        taskAspect = "Accuracy",
      ),
    )

    // 2. 50-cycle Memory Save/Release latch stress loop
    val v = strConst("mv", "V175")
    val sav = boolConst("ms", false)
    val rel = boolConst("ml", false)
    val rst = boolConst("mr", false)
    val mem = CircuitComponent(id = "mmem", type = ComponentType.MEMORY_1BIT, gridX = 3, gridY = 0, config = ComponentConfig(memoryDefaultMode = ConstantMode.STRING, memoryDefaultString = "INIT"))
    val memWires = listOf(Wire("mw1", "mv", "out", "mmem", "val"), Wire("mw2", "ms", "out", "mmem", "save"), Wire("mw3", "mr", "out", "mmem", "rst"), Wire("mw4", "ml", "out", "mmem", "rel"))
    var memState = listOf(v, sav, rel, rst, mem)
    var memLoopOk = true
    repeat(50) { cycle ->
      val expectedTag = "C_$cycle"
      memState = memState.map {
        when (it.id) {
          "mv" -> it.copy(config = it.config.copy(constantString = expectedTag))
          "ms" -> it.copy(config = it.config.copy(constantBool = true))
          "ml" -> it.copy(config = it.config.copy(constantBool = true))
          "mr" -> it.copy(config = it.config.copy(constantBool = false))
          else -> it
        }
      }
      memState = CircuitSimulator.step(memState, memWires, (cycle * 2 + 1) * 30L)
      ticks++
      val mOut = memState.first { it.id == "mmem" }.runtime.outputs["out"]
      if (mOut != SignalValue.StringVal(expectedTag)) memLoopOk = false
    }
    traces.add(
      BugTestTickTrace(
        stepLabel = "50-cycle Memory 1-Bit rapid latch integrity",
        tickMs = 3000L,
        inputsSnapshot = "50 sequential Save+Release cycles",
        outputsSnapshot = "finalOut=${memState.first { it.id == "mmem" }.runtime.outputs["out"]?.formatShort()}",
        internalState = "all50Matched=$memLoopOk",
        expected = "50/50 exact latch retention",
        actual = if (memLoopOk) "50/50 passed" else "Mismatch in cycle",
        passed = memLoopOk,
        taskAspect = "Accuracy",
      ),
    )

    // 3. Rogue/Improper wire isolation audit across all typed destinations
    val rogueSrcBool = boolConst("rb", true)
    val rogueSrcStr = strConst("rs", "BAD_NUM")
    val rogueSrcVec = CircuitComponent(id = "rv", type = ComponentType.TOUCHSCREEN, gridX = 0, gridY = 0, runtime = ComponentRuntime(touchX = 9.0, touchY = 12.0))
    val safeAdd = CircuitComponent(id = "sadd", type = ComponentType.ADD, gridX = 3, gridY = 0, config = ComponentConfig(constA = 4.0, constB = 6.0))
    val safeNot = CircuitComponent(id = "snot", type = ComponentType.NOT, gridX = 3, gridY = 2)
    val safeVec = CircuitComponent(id = "svec", type = ComponentType.VECTOR2_DIST_DIAGONAL, gridX = 3, gridY = 4, config = ComponentConfig(constA = 3.0, constB = 4.0))
    val rogueWires =
      listOf(
        Wire("rw_str_to_num", "rs", "out", "sadd", "a"),
        Wire("rw_vec_to_bool", "rv", "out", "snot", "in"),
        Wire("rw_bool_to_vec", "rb", "out", "svec", "a"),
      )
    val isolated = CircuitSimulator.step(listOf(rogueSrcBool, rogueSrcStr, rogueSrcVec, safeAdd, safeNot, safeVec), rogueWires, 5000L).associateBy { it.id }
    ticks++
    val addVal = (isolated["sadd"]!!.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
    val notVal = (isolated["snot"]!!.runtime.outputs["out"] as? SignalValue.BoolVal)?.value
    val vecVal = (isolated["svec"]!!.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
    val isolationOk = approx(addVal, 10.0) && notVal == true && approx(vecVal, 0.0)
    traces.add(
      BugTestTickTrace(
        stepLabel = "Injected Improper Wires Runtime Fault Isolation",
        tickMs = 5000L,
        inputsSnapshot = "Str->Num, Vec->Bool, Bool->Vec injected bypassing UI lock",
        outputsSnapshot = "Add=${formatNumberClean(addVal)}, Not=$notVal, Dist=${formatNumberClean(vecVal)}",
        internalState = "noExceptions=true",
        expected = "Add=10 (fallback), Not=TRUE (safe false), Dist=0",
        actual = "Add=${formatNumberClean(addVal)}, Not=$notVal, Dist=${formatNumberClean(vecVal)}",
        passed = isolationOk,
        taskAspect = "Improper",
      ),
    )

    // 4. V1.8 End-to-End Color Pipeline: RGB_SOURCE -> HEX_ENCODER -> SCREEN.color & LAMP.color
    val rgbS = CircuitComponent(id = "c_rgb", type = ComponentType.RGB_SOURCE, gridX = 0, gridY = 0, config = ComponentConfig(rgbSourceHex = "#A855F7"))
    val hexE = CircuitComponent(id = "c_hex", type = ComponentType.HEX_ENCODER, gridX = 3, gridY = 0)
    val bOn = boolConst("c_btn", true)
    val lampC = CircuitComponent(id = "c_lamp", type = ComponentType.LAMP, gridX = 6, gridY = 0)
    val scrC = CircuitComponent(id = "c_scr", type = ComponentType.SCREEN, gridX = 6, gridY = 3, config = ComponentConfig(customDisplayText = "RGB"))
    val colWires =
      listOf(
        Wire("cw1", "c_rgb", "out", "c_hex", "in"),
        Wire("cw2", "c_hex", "out", "c_lamp", "color"),
        Wire("cw3", "c_btn", "out", "c_lamp", "in"),
        Wire("cw4", "c_hex", "out", "c_scr", "color"),
      )
    val colStepped = CircuitSimulator.step(listOf(rgbS, hexE, bOn, lampC, scrC), colWires, 5100L).associateBy { it.id }
    ticks++
    val hexOut = colStepped["c_hex"]!!.runtime.outputs["out"]
    val lampColor = colStepped["c_lamp"]!!.runtime.inputs["color"]
    val scrColor = colStepped["c_scr"]!!.runtime.inputs["color"]
    val scrIn = colStepped["c_scr"]!!.runtime.inputs["in"]
    val colorPipeOk =
      hexOut == SignalValue.HexColorVal("#A855F7") &&
        lampColor == SignalValue.HexColorVal("#A855F7") &&
        scrColor == SignalValue.HexColorVal("#A855F7") &&
        scrIn == SignalValue.Unconnected
    traces.add(
      BugTestTickTrace(
        stepLabel = "V1.8 Color Pipeline (RGB_SOURCE -> HEX_ENCODER -> LAMP + SCREEN.color)",
        tickMs = 5100L,
        inputsSnapshot = "RGB_SOURCE=#A855F7 -> HEX_ENCODER -> LAMP & SCREEN.color",
        outputsSnapshot = "HexOut=${hexOut?.formatShort()}, LampHex=${lampColor?.formatShort()}, ScrIn=${scrIn?.formatShort()}",
        internalState = "screenPrimaryUnwired=${scrIn == SignalValue.Unconnected}",
        expected = "#A855F7 propagated cleanly without overwriting Screen In",
        actual = "HexOut=${hexOut?.formatShort()}, ScrIn=${scrIn?.formatShort()}",
        passed = colorPipeOk,
        taskAspect = "Accuracy",
      ),
    )

    // 5. V2.0 Grounds Baseplate & Procedural Terrain + Driven Wheel Vehicle Physics
    val baseFlat = GroundsPhysicsEngine.terrainHeightAt(0f) == 0f && GroundsPhysicsEngine.terrainHeightAt(25f) == 0f
    val worldXBeyond = GroundsPhysicsEngine.terrainHeightAt(62f)
    val wheelPart = com.example.circuit.model.VehiclePart(id = "v_whl", type = com.example.circuit.model.VehiclePartType.WHEEL_2X2, gridX = 0f, gridY = 0f, width = 2f, height = 2f)
    val speedConst = numConst("v_spd", 20.0)
    val steppedConst = CircuitSimulator.step(listOf(speedConst), emptyList(), 100L)
    val vConn = com.example.circuit.model.VehicleConnection(id = "vc_1", fromComponentId = "v_spd", fromPortId = "out", toVehiclePartId = "v_whl")
    var phys = com.example.circuit.model.GroundsPhysicsState()
    repeat(12) {
      phys = GroundsPhysicsEngine.stepVehicle(phys, listOf(wheelPart), listOf(vConn), steppedConst, 0.05f)
      ticks++
    }
    val groundsOk = baseFlat && !worldXBeyond.isNaN() && phys.vehicleX > 0.2f && !phys.vehicleY.isNaN()
    traces.add(
      BugTestTickTrace(
        stepLabel = "V2.0 Grounds 50-Width Baseplate + Procedural Terrain & Driven 2x2 Wheel",
        tickMs = 600L,
        inputsSnapshot = "Baseplate[-25..25], Wheel 2x2 wired to Constant(20)",
        outputsSnapshot = "vehicleX=${formatNumberClean(phys.vehicleX.toDouble())}, vx=${formatNumberClean(phys.vx.toDouble())}",
        internalState = "baseFlat=$baseFlat, hill62=${formatNumberClean(worldXBeyond.toDouble())}",
        expected = "Flat baseplate & forward vehicle displacement > 0.2",
        actual = "vehicleX=${formatNumberClean(phys.vehicleX.toDouble())}",
        passed = groundsOk,
        taskAspect = "Accuracy",
      ),
    )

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
    val mux = CircuitComponent(id = "mux", type = ComponentType.MUX, gridX = 15, gridY = 0)
    val touch = CircuitComponent(id = "touch", type = ComponentType.TOUCHSCREEN, gridX = 0, gridY = 6)
    val v2s = CircuitComponent(id = "v2s", type = ComponentType.VECTOR2_SPLIT, gridX = 3, gridY = 6)
    val mem = CircuitComponent(id = "mem", type = ComponentType.MEMORY_1BIT, gridX = 6, gridY = 6)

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
          taskAspect = "Tools",
        ),
      )
    }

    val v2d = CircuitComponent(id = "v2d", type = ComponentType.VECTOR2_DIST_DIAGONAL, gridX = 9, gridY = 6)
    val v2c = CircuitComponent(id = "v2c", type = ComponentType.VECTOR2_COMBINER, gridX = 12, gridY = 9)
    val mux4 = CircuitComponent(id = "mux4", type = ComponentType.MUX_4, gridX = 12, gridY = 6)
    val rgbSrc = CircuitComponent(id = "rgbs", type = ComponentType.RGB_SOURCE, gridX = 0, gridY = 9)
    val hexEnc = CircuitComponent(id = "hexe", type = ComponentType.HEX_ENCODER, gridX = 3, gridY = 9)
    val lamp = CircuitComponent(id = "lamp", type = ComponentType.LAMP, gridX = 6, gridY = 9)
    val mem8 = CircuitComponent(id = "mem8", type = ComponentType.MEMORY_8BIT, gridX = 9, gridY = 9)

    checkRule("Bool Out -> Bool In", btn, "out", andGate, "a", true)
    checkRule("Number Out -> Universal In", add, "out", scr, "in", true)
    checkRule("Universal Out -> String In", cst, "out", strCat, "a", true)
    checkRule("Universal Out -> Number In", cst, "out", add, "a", true)
    checkRule("Vector2 Out -> Vector2 In", touch, "out", v2s, "in", true)
    checkRule("Vector2 Out -> Distance Pos A In", touch, "out", v2d, "a", true)
    checkRule("Vector2 Out -> Distance Pos B In", touch, "out", v2d, "b", true)
    checkRule("Number Out -> Vector2 Combiner X In", add, "out", v2c, "x", true)
    checkRule("Combiner Vector2 Out -> Distance Pos A", v2c, "out", v2d, "a", true)
    checkRule("Distance Number Out -> Add In", v2d, "out", add, "a", true)
    checkRule("Vector2 Out -> Universal Screen", touch, "out", scr, "in", true)
    checkRule("Vector2 Out -> Universal Mem", touch, "out", mem, "val", true)
    checkRule("Universal Out -> Vector2 In", cst, "out", v2s, "in", true)
    checkRule("RGB Out -> HEX Encoder In", rgbSrc, "out", hexEnc, "in", true)
    checkRule("RGB Out -> Lamp Rgb/Hx In (V1.9)", rgbSrc, "out", lamp, "color", true)
    checkRule("RGB Out -> Screen Rgb/Hx In (V1.9)", rgbSrc, "out", scr, "color", true)
    checkRule("HEX Out -> Lamp Rgb/Hx In", hexEnc, "out", lamp, "color", true)
    checkRule("HEX Out -> Screen Rgb/Hx In", hexEnc, "out", scr, "color", true)
    checkRule("Bool Out -> Lamp Bool In", btn, "out", lamp, "in", true)
    checkRule("Universal Out -> 8-Bit Mem Set", cst, "out", mem8, "set", true)
    checkRule("HEX Out -> HEX Encoder RGB In rejected", hexEnc, "out", hexEnc, "in", false)
    checkRule("HEX Out -> Lamp Bool In mismatch rejected", hexEnc, "out", lamp, "in", false)
    checkRule("String Out -> Mux Universal True In", strCat, "out", mux, "true_in", true)
    checkRule("Bool Out -> Mux Action Selector", btn, "out", mux, "action", true)
    checkRule("Number Out -> Mux 4:1 Action Selector", add, "out", mux4, "action", true)
    checkRule("Bool Out -> Mux 4:1 Action (Number) rejected", btn, "out", mux4, "action", false)
    checkRule("Mux Universal Out -> Universal Screen", mux, "out", scr, "in", true)
    checkRule("Vector2 Out -> Number In rejected", touch, "out", add, "a", false)
    checkRule("Number Out -> Vector2 In rejected", add, "out", v2s, "in", false)
    checkRule("Number Out -> Mux Action (Bool) rejected", add, "out", mux, "action", false)
    checkRule("Self-connection rejected", andGate, "out", andGate, "a", false)
    checkRule("Input -> Input rejected", andGate, "a", add, "a", false)
    checkRule("Output -> Output rejected", btn, "out", add, "out", false)
    checkRule("Bool -> Number mismatch rejected", btn, "out", add, "a", false)
    checkRule("Number -> String mismatch rejected", add, "out", strCat, "a", false)

    val srcInComp = CircuitComponent(id = "src_in", type = ComponentType.SOURCE_INPUT, gridX = 12, gridY = 12)
    val srcOutComp = CircuitComponent(id = "src_out", type = ComponentType.SOURCE_OUTPUT, gridX = 15, gridY = 12)
    checkRule("Source Input Veh In rejects regular canvas wires", cst, "out", srcInComp, "in", false)
    checkRule("Source Input Out -> Universal Screen", srcInComp, "out", scr, "in", true)
    checkRule("Constant Out -> Source Output Universal In", cst, "out", srcOutComp, "in", true)
    checkRule("Source Output Veh Out rejects regular canvas wires", srcOutComp, "out", scr, "in", false)

    return traces
  }

  private fun playtestToolAdaptabilityAndFlexibility(): Pair<List<BugTestTickTrace>, Int> {
    val traces = mutableListOf<BugTestTickTrace>()
    var ticks = 0

    // Integrated 7-part circuit: DualButton -> SignalEdge -> Counter -> GreaterOrEqual -> Mux -> StringConcat -> Screen
    val dual =
      CircuitComponent(
        id = "db",
        type = ComponentType.DUAL_BUTTON,
        gridX = 0,
        gridY = 0,
        config = ComponentConfig(dualButtonAToggleable = true, dualButtonBToggleable = true),
        runtime = ComponentRuntime(dualActiveA = true, dualActiveB = false),
      )
    val edge = CircuitComponent(id = "edge", type = ComponentType.SIGNAL_EDGE, gridX = 3, gridY = 0)
    val cnt = CircuitComponent(id = "cnt", type = ComponentType.COUNTER, gridX = 6, gridY = 0, config = ComponentConfig(counterStep = 1.0, counterDefault = 0.0))
    val gte = CircuitComponent(id = "gte", type = ComponentType.GREATER_OR_EQUAL, gridX = 9, gridY = 0, config = ComponentConfig(constB = 2.0))
    val sHi = strConst("s_hi", "READY")
    val sLo = strConst("s_lo", "WAIT")
    val mux = CircuitComponent(id = "mux", type = ComponentType.MUX, gridX = 12, gridY = 0)
    val cat = CircuitComponent(id = "cat", type = ComponentType.STRING_CONCAT, gridX = 15, gridY = 0, config = ComponentConfig(constStrA = "STATE:"))
    val scr = CircuitComponent(id = "scr", type = ComponentType.SCREEN, gridX = 18, gridY = 0)

    var comps = listOf(dual, edge, cnt, gte, sHi, sLo, mux, cat, scr)
    var wires =
      listOf(
        Wire("w1", "db", "a", "edge", "in"),
        Wire("w2", "edge", "out", "cnt", "inc"),
        Wire("w3", "db", "b", "cnt", "rst"),
        Wire("w4", "cnt", "out", "gte", "a"),
        Wire("w5", "s_hi", "out", "mux", "true_in"),
        Wire("w6", "s_lo", "out", "mux", "false_in"),
        Wire("w7", "gte", "out", "mux", "action"),
        Wire("w8", "mux", "out", "cat", "b"),
        Wire("w9", "cat", "out", "scr", "in"),
      )

    fun stepPipeline(timeMs: Long): CircuitComponent {
      comps = CircuitSimulator.step(comps, wires, timeMs)
      ticks++
      return comps.first { it.id == "scr" }
    }

    // Pulse 1: Counter=1, GTE(1>=2)=FALSE -> Mux picks "WAIT" -> Screen sees "STATE:WAIT"
    var screenOut = stepPipeline(100L).runtime.inputs["in"]
    var cntVal = comps.first { it.id == "cnt" }.runtime.counterValue
    traces.add(
      BugTestTickTrace(
        stepLabel = "Chain Phase 1: Pulse 1 -> Counter=1 (<2) -> Mux False Branch",
        tickMs = 100L,
        inputsSnapshot = "DualA=ON, GTE constB=2, Concat constStrA=\"STATE:\"",
        outputsSnapshot = "Screen In=${screenOut?.formatShort()}",
        internalState = "Counter=${formatNumberClean(cntVal)}",
        expected = "Counter=1, Screen In=\"STATE:WAIT\"",
        actual = "Counter=${formatNumberClean(cntVal)}, Screen In=${screenOut?.formatShort()}",
        passed = approx(cntVal, 1.0) && screenOut == SignalValue.StringVal("STATE:WAIT"),
        taskAspect = "Flexibility",
      ),
    )

    // Tool Property Mutation mid-run: change GTE threshold B from 2 -> 1 AND Concat prefix to "STATUS:"
    comps =
      comps.map { c ->
        when (c.id) {
          "gte" -> c.copy(config = c.config.copy(constB = 1.0))
          "cat" -> c.copy(config = c.config.copy(constStrA = "STATUS:"))
          else -> c
        }
      }
    screenOut = stepPipeline(200L).runtime.inputs["in"]
    traces.add(
      BugTestTickTrace(
        stepLabel = "Properties Tool Task: Mutate GTE.constB=1 & Concat.constStrA=\"STATUS:\"",
        tickMs = 200L,
        inputsSnapshot = "Counter=1 >= constB=1 -> TRUE",
        outputsSnapshot = "Screen In=${screenOut?.formatShort()}",
        internalState = "Mux Action flipped TRUE",
        expected = "Screen In=\"STATUS:READY\"",
        actual = "Screen In=${screenOut?.formatShort()}",
        passed = screenOut == SignalValue.StringVal("STATUS:READY"),
        taskAspect = "Adaptability",
      ),
    )

    // Tool Wiring Mutation: remove edge->cnt wire and replace with DualB->cnt directly + test 90/180/270° rotation invariance
    wires = wires.filterNot { it.id == "w5" } + Wire("w5_new", "cnt", "out", "mux", "true_in")
    comps = comps.map { it.copy(rotationSteps = (it.rotationSteps + 1) % 4) }
    screenOut = stepPipeline(300L).runtime.inputs["in"]
    traces.add(
      BugTestTickTrace(
        stepLabel = "Wiring + Rotation Tool Task: Rewire Mux True->Counter & Rotate +90°",
        tickMs = 300L,
        inputsSnapshot = "Mux True=Number(1) converted via Concat constStrA=\"STATUS:\"?",
        outputsSnapshot = "Screen In=${screenOut?.formatShort()}",
        internalState = "rot=90° on all 9 parts",
        expected = "No crash under rotation; Number wire rejected for String Concat or passes Number on Mux",
        actual = "Mux Out=${comps.first { it.id == "mux" }.runtime.outputs["out"]?.formatShort()}, Concat=${screenOut?.formatShort()}",
        passed = comps.first { it.id == "mux" }.runtime.outputs["out"] == SignalValue.NumberVal(1.0),
        taskAspect = "Tools",
      ),
    )

    // Rotation invariance 0°, 90°, 180°, 270° on Mux + Add + StringConcat
    val rotResults =
      (0..3).map { rot ->
        val a = numConst("ra", 11.0).copy(rotationSteps = rot)
        val b = numConst("rb", 4.0).copy(rotationSteps = (rot + 1) % 4)
        val add = CircuitComponent(id = "radd", type = ComponentType.ADD, gridX = 3, gridY = 0, rotationSteps = (rot + 2) % 4)
        val res = CircuitSimulator.step(listOf(a, b, add), listOf(Wire("rw1", "ra", "out", "radd", "a"), Wire("rw2", "rb", "out", "radd", "b")), 400L + rot)
        ticks++
        (res.first { it.id == "radd" }.runtime.outputs["out"] as? SignalValue.NumberVal)?.value ?: Double.NaN
      }
    val rotOk = rotResults.all { approx(it, 15.0) }
    traces.add(
      BugTestTickTrace(
        stepLabel = "Rotation Invariance Check (0°, 90°, 180°, 270°)",
        tickMs = 403L,
        inputsSnapshot = "A=11, B=4 across all 4 rotations",
        outputsSnapshot = "results=${rotResults.map { formatNumberClean(it) }}",
        internalState = "steps=0..3",
        expected = "[15, 15, 15, 15]",
        actual = rotResults.map { formatNumberClean(it) }.toString(),
        passed = rotOk,
        taskAspect = "Flexibility",
      ),
    )

    return traces to ticks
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
          taskAspect = "Flexibility",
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
          taskAspect = "Adaptability",
        ),
      )
    }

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
        taskAspect = "Flexibility",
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

    fun stepAndLog(
      label: String,
      state: List<CircuitComponent>,
      expected: String,
      aspect: String,
      check: (CircuitComponent) -> Boolean,
    ): List<CircuitComponent> {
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
          taskAspect = aspect,
        ),
      )
      return next
    }

    var state = stepAndLog("1. Save ALPHA with Rel=FALSE", listOf(v, sav, rst, rel, mem), "Saved=\"ALPHA\", Out=--", "Core") {
      it.runtime.savedMemoryValue == SignalValue.StringVal("ALPHA") && it.runtime.outputs["out"] == SignalValue.Unconnected
    }

    state = state.map {
      when (it.id) {
        "sav" -> it.copy(config = it.config.copy(constantBool = false))
        "rel" -> it.copy(config = it.config.copy(constantBool = true))
        else -> it
      }
    }
    state = stepAndLog("2. Trigger Rel=TRUE", state, "Out=\"ALPHA\"", "Reaction") {
      it.runtime.outputs["out"] == SignalValue.StringVal("ALPHA")
    }

    state = state.map { if (it.id == "rel") it.copy(config = it.config.copy(constantBool = false)) else it }
    state = stepAndLog("3. Turn Rel=FALSE (must stay latched!)", state, "Out=\"ALPHA\"", "Reaction") {
      it.runtime.outputs["out"] == SignalValue.StringVal("ALPHA")
    }

    state = state.map {
      when (it.id) {
        "v" -> it.copy(config = it.config.copy(constantString = "BETA"))
        "sav" -> it.copy(config = it.config.copy(constantBool = true))
        else -> it
      }
    }
    state = stepAndLog("4. Save BETA while Rel=FALSE (Out holds ALPHA)", state, "Saved=\"BETA\", Out=\"ALPHA\"", "Adaptability") {
      it.runtime.savedMemoryValue == SignalValue.StringVal("BETA") && it.runtime.outputs["out"] == SignalValue.StringVal("ALPHA")
    }

    state = state.map {
      when (it.id) {
        "sav" -> it.copy(config = it.config.copy(constantBool = false))
        "rel" -> it.copy(config = it.config.copy(constantBool = true))
        else -> it
      }
    }
    state = stepAndLog("5. Re-trigger Rel=TRUE (Out updates to BETA)", state, "Out=\"BETA\"", "Reaction") {
      it.runtime.outputs["out"] == SignalValue.StringVal("BETA")
    }

    state = state.map {
      when (it.id) {
        "rel" -> it.copy(config = it.config.copy(constantBool = false))
        "rst" -> it.copy(config = it.config.copy(constantBool = true))
        else -> it
      }
    }
    stepAndLog("6. Rst=TRUE restores Default=\"DEFAULT\"", state, "Saved=\"DEFAULT\", Out=--", "Adaptability") {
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
        config =
          ComponentConfig(
            screen8x8Resolution = 64,
            screen8x8ColorArgb = 0xFF38BDF8L,
            screen8x8UseVector2Input = true,
          ),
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
    val strComp =
      CircuitComponent(
        id = "str1",
        type = ComponentType.STRING_CONCAT,
        gridX = 6,
        gridY = 0,
        config = ComponentConfig(constStrA = "PRE_", constStrB = "POST"),
      )
    val subComp =
      CircuitComponent(
        id = "sub1",
        type = ComponentType.STRING_SUBSTRING,
        gridX = 9,
        gridY = 0,
        config = ComponentConfig(constA = 2.0, constB = 4.0, constStrIn = "WORLD"),
      )
    val muxComp =
      CircuitComponent(
        id = "mux1",
        type = ComponentType.MUX,
        gridX = 12,
        gridY = 0,
        rotationSteps = 2,
      )
    val insComp =
      CircuitComponent(
        id = "ins1",
        type = ComponentType.STRING_INSERT,
        gridX = 15,
        gridY = 0,
        config = ComponentConfig(constA = 2.0, constB = 4.0, constStrA = "l", constStrIn = "helo"),
      )
    val touchComp =
      CircuitComponent(
        id = "tch1",
        type = ComponentType.TOUCHSCREEN,
        gridX = 0,
        gridY = 4,
        runtime = ComponentRuntime(touchX = 3.4827, touchY = -1.6294),
      )
    val v2sComp =
      CircuitComponent(
        id = "v2s1",
        type = ComponentType.VECTOR2_SPLIT,
        gridX = 3,
        gridY = 4,
        config = ComponentConfig(constA = 1.25, constB = -4.5),
      )
    val memVecComp =
      CircuitComponent(
        id = "mem2",
        type = ComponentType.MEMORY_1BIT,
        gridX = 6,
        gridY = 4,
        runtime =
          ComponentRuntime(
            savedMemoryValue = SignalValue.Vector2Val(3.4827, -1.6294),
            releasedMemoryValue = SignalValue.Vector2Val(1.25, -4.5),
          ),
      )
    val touchComp2 =
      CircuitComponent(
        id = "tpad1",
        type = ComponentType.TOUCHSCREEN_COMPONENT,
        gridX = 9,
        gridY = 4,
        runtime = ComponentRuntime(touchX = -2.1234, touchY = 5.6789),
      )
    val mux4Comp =
      CircuitComponent(
        id = "mux4",
        type = ComponentType.MUX_4,
        gridX = 12,
        gridY = 4,
        config = ComponentConfig(constIn = 3.0),
      )
    val distComp =
      CircuitComponent(
        id = "v2d1",
        type = ComponentType.VECTOR2_DIST_DIAGONAL,
        gridX = 15,
        gridY = 4,
        config = ComponentConfig(constA = 3.0, constB = 4.0, constVecBX = 6.0, constVecBY = -8.0),
      )
    val combComp =
      CircuitComponent(
        id = "v2c1",
        type = ComponentType.VECTOR2_COMBINER,
        gridX = 18,
        gridY = 4,
        config = ComponentConfig(constA = 3.5, constB = -2.25),
      )
    val rgbComp =
      CircuitComponent(
        id = "rgb1",
        type = ComponentType.RGB_SOURCE,
        gridX = 0,
        gridY = 8,
        config = ComponentConfig(rgbSourceHex = "#A855F7"),
      )
    val hexComp =
      CircuitComponent(
        id = "hex1",
        type = ComponentType.HEX_ENCODER,
        gridX = 3,
        gridY = 8,
        config = ComponentConfig(hexEncoderR = 12, hexEncoderG = 34, hexEncoderB = 56),
      )
    val lampComp =
      CircuitComponent(
        id = "lamp1",
        type = ComponentType.LAMP,
        gridX = 6,
        gridY = 8,
        config = ComponentConfig(lampDefaultHex = "#22D3EE"),
      )
    val mem8Comp =
      CircuitComponent(
        id = "mem8_1",
        type = ComponentType.MEMORY_8BIT,
        gridX = 9,
        gridY = 8,
        config = ComponentConfig(memory8Address = 4),
        runtime =
          ComponentRuntime(
            memory8Slots =
              mapOf(
                1 to SignalValue.HexColorVal("#FF9100"),
                4 to SignalValue.Vector2Val(2.5, -3.5),
                8 to SignalValue.RgbVal(10, 20, 30),
              ),
          ),
      )
    val constVecComp =
      CircuitComponent(
        id = "cvec1",
        type = ComponentType.CONSTANT,
        gridX = 12,
        gridY = 8,
        config = ComponentConfig(constantMode = ConstantMode.VECTOR2, constantVecX = 7.25, constantVecY = -1.5),
      )
    val constRgbComp =
      CircuitComponent(
        id = "crgb1",
        type = ComponentType.CONSTANT,
        gridX = 15,
        gridY = 8,
        config = ComponentConfig(constantMode = ConstantMode.RGB, constantRgbR = 12, constantRgbG = 210, constantRgbB = 250),
      )
    val snap =
      SavedCircuitSnapshot(
        appVersion = CircuitSaveCodec.CURRENT_APP_VERSION,
        savedAtMs = 123456L,
        components =
          listOf(
            pxComp,
            memComp,
            strComp,
            subComp,
            muxComp,
            insComp,
            touchComp,
            v2sComp,
            memVecComp,
            touchComp2,
            mux4Comp,
            distComp,
            combComp,
            rgbComp,
            hexComp,
            lampComp,
            mem8Comp,
            constVecComp,
            constRgbComp,
          ),
        wires = listOf(Wire("legacy_v2d", "tch1", "out", "v2d1", "in")),
      )
    val json = CircuitSaveCodec.encode(snap, "BotTest")
    val decoded = CircuitSaveCodec.decode(json).getOrNull()
    val decPx = decoded?.components?.find { it.id == "px64" }
    val decMem = decoded?.components?.find { it.id == "mem1" }
    val decStr = decoded?.components?.find { it.id == "str1" }
    val decSub = decoded?.components?.find { it.id == "sub1" }
    val decMux = decoded?.components?.find { it.id == "mux1" }
    val decIns = decoded?.components?.find { it.id == "ins1" }
    val decTch = decoded?.components?.find { it.id == "tch1" }
    val decV2s = decoded?.components?.find { it.id == "v2s1" }
    val decMemVec = decoded?.components?.find { it.id == "mem2" }
    val decTpad = decoded?.components?.find { it.id == "tpad1" }
    val decMux4 = decoded?.components?.find { it.id == "mux4" }
    val decV2d = decoded?.components?.find { it.id == "v2d1" }
    val decV2c = decoded?.components?.find { it.id == "v2c1" }
    val decRgb = decoded?.components?.find { it.id == "rgb1" }
    val decHex = decoded?.components?.find { it.id == "hex1" }
    val decLamp = decoded?.components?.find { it.id == "lamp1" }
    val decMem8 = decoded?.components?.find { it.id == "mem8_1" }
    val decCvec = decoded?.components?.find { it.id == "cvec1" }
    val decCrgb = decoded?.components?.find { it.id == "crgb1" }
    val migratedWire = decoded?.wires?.find { it.id == "legacy_v2d" }

    val pxOk =
      decPx != null &&
        decPx.config.screen8x8Resolution == 64 &&
        decPx.config.screen8x8UseVector2Input &&
        decPx.runtime.litPixels == setOf(0 to 0, 63 to 63)
    val memOk =
      decMem != null &&
        decMem.config.memoryDefaultMode == ConstantMode.NUMBER &&
        approx(decMem.config.memoryDefaultNumber, 99.0) &&
        decMem.runtime.savedMemoryValue == SignalValue.StringVal("LIVE") &&
        decMem.runtime.releasedMemoryValue == SignalValue.NumberVal(42.0)
    val v17Ok =
      decStr?.config?.constStrA == "PRE_" &&
        decStr.config.constStrB == "POST" &&
        decSub?.config?.constStrIn == "WORLD" &&
        decMux?.type == ComponentType.MUX &&
        decMux.rotationSteps == 2 &&
        decIns?.type == ComponentType.STRING_INSERT &&
        decIns.config.constStrA == "l" &&
        decIns.config.constStrIn == "helo" &&
        decTch?.type == ComponentType.TOUCHSCREEN &&
        approx(decTch.runtime.touchX, 3.4827) &&
        approx(decTch.runtime.touchY, -1.6294) &&
        decV2s?.type == ComponentType.VECTOR2_SPLIT &&
        approx(decV2s.config.constA, 1.25) &&
        approx(decV2s.config.constB, -4.5) &&
        decMemVec?.runtime?.savedMemoryValue == SignalValue.Vector2Val(3.4827, -1.6294) &&
        decMemVec?.runtime?.releasedMemoryValue == SignalValue.Vector2Val(1.25, -4.5) &&
        decTpad?.type == ComponentType.TOUCHSCREEN_COMPONENT &&
        approx(decTpad.runtime.touchX, -2.1234) &&
        approx(decTpad.runtime.touchY, 5.6789) &&
        decMux4?.type == ComponentType.MUX_4 &&
        approx(decMux4.config.constIn, 3.0) &&
        decV2d?.type == ComponentType.VECTOR2_DIST_DIAGONAL &&
        approx(decV2d.config.constA, 3.0) &&
        approx(decV2d.config.constB, 4.0)
    val v19Ok =
      decRgb?.config?.rgbSourceHex == "#A855F7" &&
        decHex?.config?.hexEncoderR == 12 &&
        decHex.config.hexEncoderG == 34 &&
        decHex.config.hexEncoderB == 56 &&
        decLamp?.config?.lampDefaultHex == "#22D3EE" &&
        decMem8?.config?.memory8Address == 4 &&
        decMem8.runtime.memory8Slots[1] == SignalValue.HexColorVal("#FF9100") &&
        decMem8.runtime.memory8Slots[4] == SignalValue.Vector2Val(2.5, -3.5) &&
        decMem8.runtime.memory8Slots[8] == SignalValue.RgbVal(10, 20, 30) &&
        decCvec?.config?.constantMode == ConstantMode.VECTOR2 &&
        approx(decCvec.config.constantVecX, 7.25) &&
        approx(decCvec.config.constantVecY, -1.5) &&
        decCrgb?.config?.constantMode == ConstantMode.RGB &&
        decCrgb.config.constantRgbR == 12 &&
        decCrgb.config.constantRgbG == 210 &&
        decCrgb.config.constantRgbB == 250 &&
        decV2c?.type == ComponentType.VECTOR2_COMBINER &&
        approx(decV2c.config.constA, 3.5) &&
        approx(decV2c.config.constB, -2.25) &&
        approx(decV2d?.config?.constVecBX ?: Double.NaN, 6.0) &&
        approx(decV2d?.config?.constVecBY ?: Double.NaN, -8.0) &&
        migratedWire?.toPortId == "a"

    val v10Minimal =
      """{"schemaVersion":1,"appVersion":"1.0","components":[{"id":"old_add","type":"ADD","gridX":1,"gridY":2,"rotationSteps":0,"config":{"constA":5,"constB":6}}],"wires":[]}"""
    val legacyRes = CircuitSaveCodec.decode(v10Minimal)
    val legacyAdd = legacyRes.getOrNull()?.components?.firstOrNull()
    val legacyOk = legacyRes.isSuccess && legacyAdd?.type == ComponentType.ADD && approx(legacyAdd.config.constA, 5.0)

    val corruptRes = CircuitSaveCodec.decode("{not-valid-json!!")

    return listOf(
      BugTestTickTrace(
        stepLabel = "Encode & Decode 64x Pixel Screen & Vector2 Toggle",
        tickMs = 0L,
        inputsSnapshot = "res=64, vec2=true, litPixels={(0,0),(63,63)}",
        outputsSnapshot = "decodedRes=${decPx?.config?.screen8x8Resolution}, vec2=${decPx?.config?.screen8x8UseVector2Input}",
        internalState = "litPixels=${decPx?.runtime?.litPixels}",
        expected = "res=64, vec2=true & pixels preserved",
        actual = if (pxOk) "Exact match" else "Mismatch",
        passed = pxOk,
        taskAspect = "Backend",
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
        taskAspect = "Backend",
      ),
      BugTestTickTrace(
        stepLabel = "Encode & Decode V1.7 Vector2, Distance, Mux 4:1 & Touchscreens",
        tickMs = 0L,
        inputsSnapshot = "TSCR(3.4827,-1.6294), TPAD(-2.1234,5.6789), MUX_4, V2_DIST_DIAG",
        outputsSnapshot = "decodedVersion=${decoded?.appVersion}, tpad=(${decTpad?.runtime?.touchX}, ${decTpad?.runtime?.touchY})",
        internalState = "memVec=${decMemVec?.runtime?.savedMemoryValue?.formatShort()}, mux4=${decMux4?.config?.constIn}",
        expected = "All V1.7 fields & Vector2 values preserved",
        actual = if (v17Ok) "Exact V1.7 match" else "Missing V1.7 fields",
        passed = v17Ok,
        taskAspect = "Backend",
      ),
      BugTestTickTrace(
        stepLabel = "Encode & Decode V1.9 RGB Constant, Combiner, 2-Pos Dist, 8MEM & Wire Migration",
        tickMs = 0L,
        inputsSnapshot = "RGB(#A855F7), CONST_RGB(12,210,250), V2CMB, V2_DIST PosB(6,-8), legacy in->a",
        outputsSnapshot = "migrated=${migratedWire?.toPortId}, crgb=(${decCrgb?.config?.constantRgbR},${decCrgb?.config?.constantRgbG},${decCrgb?.config?.constantRgbB}), v2c=${decV2c?.type}",
        internalState = "rgb=${decRgb?.config?.rgbSourceHex}, lamp=${decLamp?.config?.lampDefaultHex}",
        expected = "All V1.9 fields & legacy distance port migration preserved",
        actual = if (v19Ok) "Exact V1.9 match" else "Missing V1.9 fields",
        passed = v19Ok,
        taskAspect = "Backend",
      ),
      BugTestTickTrace(
        stepLabel = "V1.0 Minimal Legacy Backward Compatibility & Malformed JSON Defense",
        tickMs = 0L,
        inputsSnapshot = "legacy V1.0 JSON + malformed string",
        outputsSnapshot = "legacyLoaded=${legacyOk}, corruptRejected=${corruptRes.isFailure}",
        internalState = "legacyConstA=${legacyAdd?.config?.constA}",
        expected = "legacy=true, corruptRejected=true",
        actual = "legacy=$legacyOk, rejected=${corruptRes.isFailure}",
        passed = legacyOk && corruptRes.isFailure,
        taskAspect = "Backend",
      ),
    )
  }

  private fun playtestUserBoard(
    boardComponents: List<CircuitComponent>,
    boardWires: List<Wire>,
  ): Pair<List<BugTestTickTrace>, Int> {
    var stepped = CircuitSimulator.step(boardComponents, boardWires, System.currentTimeMillis())
    stepped = CircuitSimulator.step(stepped, boardWires, System.currentTimeMillis() + 50L)
    val traces =
      stepped.mapIndexed { idx, comp ->
        val (inStr, outStr) = formatPortMap(comp)
        val hasErr = comp.runtime.divideByZero
        val wireCount = boardWires.count { it.fromComponentId == comp.id || it.toComponentId == comp.id }
        BugTestTickTrace(
          stepLabel = "#${idx + 1} ${comp.type.displayName} @ (${comp.gridX},${comp.gridY})",
          tickMs = 50L,
          inputsSnapshot = inStr,
          outputsSnapshot = outStr,
          internalState =
            when (comp.type) {
              ComponentType.MEMORY_1BIT ->
                "saved=${comp.runtime.savedMemoryValue.formatShort()}, released=${comp.runtime.releasedMemoryValue.formatShort()}, wires=$wireCount"
              ComponentType.MEMORY_8BIT ->
                "addr=${comp.config.memory8Address}, slots=${comp.runtime.memory8Slots.size}, wires=$wireCount"
              ComponentType.RGB_SOURCE ->
                "hex=${comp.config.rgbSourceHex}, wires=$wireCount"
              ComponentType.HEX_ENCODER ->
                "rgb=(${comp.config.hexEncoderR},${comp.config.hexEncoderG},${comp.config.hexEncoderB}), wires=$wireCount"
              ComponentType.LAMP ->
                "lampDef=${comp.config.lampDefaultHex}, wires=$wireCount"
              ComponentType.SCREEN_8X8 ->
                "res=${comp.config.screen8x8Resolution}x, lit=${comp.runtime.litPixels.size}px, wires=$wireCount"
              ComponentType.COUNTER ->
                "count=${formatNumberClean(comp.runtime.counterValue)}, wires=$wireCount"
              ComponentType.TOUCHSCREEN,
              ComponentType.TOUCHSCREEN_COMPONENT ->
                "tap=(${formatNumberClean(comp.runtime.touchX)}, ${formatNumberClean(comp.runtime.touchY)}), wires=$wireCount"
              else ->
                if (hasErr) "divideByZero=TRUE" else "rot=${(comp.rotationSteps % 4) * 90}°, wires=$wireCount"
            },
          expected = "No simulation fault",
          actual = if (hasErr) "ERR: Divide/Power fault" else "OK ($outStr)",
          passed = !hasErr,
          taskAspect = "Live",
        )
      }
    return traces to 2
  }
}
