package com.example.circuit.data

import com.example.circuit.data.save.CircuitSaveCodecImpl
import com.example.circuit.data.save.SaveSlotInfo as SaveSlotInfoImpl
import com.example.circuit.data.save.SavedCircuitSnapshot as SavedCircuitSnapshotImpl
import java.io.File

typealias SaveSlotInfo = SaveSlotInfoImpl
typealias SavedCircuitSnapshot = SavedCircuitSnapshotImpl

/**
 * Thin façade over [com.example.circuit.data.save] keeping package-level compatibility
 * for callers across UI, ViewModel, Bug Tester, and tests.
 */
object CircuitSaveCodec {
  const val CURRENT_SCHEMA_VERSION = CircuitSaveCodecImpl.CURRENT_SCHEMA_VERSION
  const val CURRENT_APP_VERSION = CircuitSaveCodecImpl.CURRENT_APP_VERSION

  fun encode(snapshot: SavedCircuitSnapshot, slotName: String = "Circuit"): String =
    CircuitSaveCodecImpl.encode(snapshot, slotName)

  fun decode(rawJson: String): Result<SavedCircuitSnapshot> =
    CircuitSaveCodecImpl.decode(rawJson)
}

class CircuitSaveStorage(private val savesDir: File) {

  companion object {
    const val MAX_SLOTS = 3
  }

  private fun slotFile(slotIndex: Int): File {
    require(slotIndex in 1..MAX_SLOTS) { "Slot index must be 1..$MAX_SLOTS" }
    if (!savesDir.exists()) savesDir.mkdirs()
    return File(savesDir, "slot_$slotIndex.circuitry.json")
  }

  fun listSlots(): List<SaveSlotInfo> {
    return (1..MAX_SLOTS).map { slot ->
      val file = slotFile(slot)
      if (!file.exists()) {
        SaveSlotInfo(
          slotIndex = slot,
          isEmpty = true,
          slotName = "Slot $slot",
        )
      } else {
        val decoded = runCatching { CircuitSaveCodec.decode(file.readText()) }.getOrNull()?.getOrNull()
        if (decoded == null) {
          SaveSlotInfo(slotIndex = slot, isEmpty = true, slotName = "Slot $slot")
        } else {
          SaveSlotInfo(
            slotIndex = slot,
            isEmpty = false,
            slotName = "Slot $slot",
            savedAtMs = decoded.savedAtMs,
            componentCount = decoded.components.size,
            wireCount = decoded.wires.size,
            appVersion = decoded.appVersion,
          )
        }
      }
    }
  }

  fun saveToSlot(slotIndex: Int, snapshot: SavedCircuitSnapshot): Result<SaveSlotInfo> =
    runCatching {
      val stamped =
        snapshot.copy(
          appVersion = CircuitSaveCodec.CURRENT_APP_VERSION,
          savedAtMs = System.currentTimeMillis(),
        )
      val json = CircuitSaveCodec.encode(stamped, slotName = "Slot $slotIndex")
      slotFile(slotIndex).writeText(json)
      SaveSlotInfo(
        slotIndex = slotIndex,
        isEmpty = false,
        slotName = "Slot $slotIndex",
        savedAtMs = stamped.savedAtMs,
        componentCount = stamped.components.size,
        wireCount = stamped.wires.size,
        appVersion = stamped.appVersion,
      )
    }

  fun loadFromSlot(slotIndex: Int): Result<SavedCircuitSnapshot> =
    runCatching {
      val file = slotFile(slotIndex)
      if (!file.exists()) error("Slot $slotIndex is empty")
      CircuitSaveCodec.decode(file.readText()).getOrThrow()
    }

  fun deleteSlot(slotIndex: Int): Result<Unit> =
    runCatching {
      val file = slotFile(slotIndex)
      if (file.exists()) file.delete()
    }

  fun encodeSlotForDownload(slotIndex: Int): Result<String> =
    runCatching {
      val file = slotFile(slotIndex)
      if (!file.exists()) error("Slot $slotIndex is empty")
      file.readText()
    }

  private fun autoSaveFile(): File {
    if (!savesDir.exists()) savesDir.mkdirs()
    return File(savesDir, "autosave.json")
  }

  fun saveAutoSave(snapshot: SavedCircuitSnapshot): Result<Unit> =
    runCatching {
      val stamped =
        snapshot.copy(
          appVersion = CircuitSaveCodec.CURRENT_APP_VERSION,
          savedAtMs = System.currentTimeMillis(),
        )
      val json = CircuitSaveCodec.encode(stamped, slotName = "AutoSave")
      autoSaveFile().writeText(json)
    }

  fun loadAutoSave(): Result<SavedCircuitSnapshot>? {
    val file = autoSaveFile()
    if (!file.exists()) return null
    return runCatching { CircuitSaveCodec.decode(file.readText()).getOrThrow() }
  }
}
