package com.dritimer.app.ui

import com.dritimer.app.data.PresetRepository
import com.dritimer.app.data.SavedPreset
import com.dritimer.app.model.EndMode
import com.dritimer.app.model.SignalMode

sealed class PresetSaveResult {
    data class Saved(val preset: SavedPreset, val wasUpdated: Boolean) : PresetSaveResult()
    data class Conflict(val existing: SavedPreset) : PresetSaveResult()
    data class Error(val isZeroDuration: Boolean, val isIntervalTooLarge: Boolean) : PresetSaveResult()
}

class PresetSaveInteractor(private val repo: PresetRepository) {

    suspend fun handleSavePreset(
        rawName: String,
        totalSeconds: Int,
        intervalSeconds: Int,
        signalMode: SignalMode,
        endMode: EndMode,
        intervalsEnabled: Boolean = true
    ): PresetSaveResult {
        val name = rawName.trim()
        val savedInterval = if (intervalsEnabled) intervalSeconds else 0
        val config = com.dritimer.app.model.TimerConfig(
            totalMinutes = 0,
            totalSeconds = totalSeconds,
            intervalSeconds = savedInterval,
            signalMode = signalMode,
            endMode = endMode,
            intervalsEnabled = intervalsEnabled
        )
        if (totalSeconds <= 0 || (intervalsEnabled && intervalSeconds <= 0)) {
            return PresetSaveResult.Error(isZeroDuration = true, isIntervalTooLarge = false)
        }
        if (config.isIntervalTooLarge) {
            return PresetSaveResult.Error(isZeroDuration = false, isIntervalTooLarge = true)
        }

        if (name.isBlank()) {
            val (saved, wasUpdated) = repo.saveOrUpdatePreset(
                name = "",
                totalSeconds = totalSeconds,
                intervalSeconds = savedInterval,
                signalMode = signalMode.name,
                endMode = endMode.name
            )
            return PresetSaveResult.Saved(saved, wasUpdated)
        }

        val existing = repo.findByName(name)
        if (existing != null) {
            val isExactMatch = existing.totalSeconds == totalSeconds &&
                    existing.intervalSeconds == savedInterval &&
                    existing.signalMode == signalMode.name &&
                    existing.endMode == endMode.name

            if (isExactMatch) {
                val (updated, _) = repo.saveOrUpdatePreset(
                    name = existing.name,
                    totalSeconds = totalSeconds,
                    intervalSeconds = savedInterval,
                    signalMode = signalMode.name,
                    endMode = endMode.name
                )
                return PresetSaveResult.Saved(updated, wasUpdated = true)
            } else {
                return PresetSaveResult.Conflict(existing)
            }
        }

        val newPreset = repo.saveNewPreset(
            name = name,
            totalSeconds = totalSeconds,
            intervalSeconds = savedInterval,
            signalMode = signalMode.name,
            endMode = endMode.name
        )
        return PresetSaveResult.Saved(newPreset, wasUpdated = false)
    }

    suspend fun overwrite(
        existingId: Long,
        name: String,
        totalSeconds: Int,
        intervalSeconds: Int,
        signalMode: SignalMode,
        endMode: EndMode
    ): SavedPreset {
        return repo.overwritePreset(
            existingId = existingId,
            name = name,
            totalSeconds = totalSeconds,
            intervalSeconds = intervalSeconds,
            signalMode = signalMode.name,
            endMode = endMode.name
        )
    }

    suspend fun saveAsCopy(
        baseName: String,
        totalSeconds: Int,
        intervalSeconds: Int,
        signalMode: SignalMode,
        endMode: EndMode
    ): Pair<SavedPreset, String> {
        val uniqueName = repo.generateNextAvailableName(baseName)
        val saved = repo.saveNewPreset(
            name = uniqueName,
            totalSeconds = totalSeconds,
            intervalSeconds = intervalSeconds,
            signalMode = signalMode.name,
            endMode = endMode.name
        )
        return Pair(saved, uniqueName)
    }
}
