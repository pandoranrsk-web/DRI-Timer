package com.dritimer.app.data

import kotlinx.coroutines.flow.Flow

class PresetRepository(private val dao: SavedPresetDao) {

    val allPresets: Flow<List<SavedPreset>> = dao.getAllPresets()

    suspend fun findByName(name: String): SavedPreset? {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return null
        val directMatch = dao.findByNameIgnoreCase(trimmed) ?: dao.findByNameLower(trimmed)
        if (directMatch != null) return directMatch
        // Fallback for non-ASCII (e.g. Cyrillic) case insensitivity if SQLite lower() collation differs
        return dao.getAllPresetsList().firstOrNull { it.name.trim().equals(trimmed, ignoreCase = true) }
    }

    suspend fun generateNextAvailableName(baseName: String): String {
        val trimmed = baseName.trim()
        if (trimmed.isBlank()) return ""

        val regex = Regex("""^(.*?)\s*\((\d+)\)$""")
        val match = regex.find(trimmed)
        val rootName = match?.groupValues?.get(1)?.trim() ?: trimmed

        // Query preset names with full Unicode case support
        val existingNames = dao.getAllPresetNames().map { it.trim().lowercase() }.toSet()

        if (!existingNames.contains(trimmed.lowercase())) {
            return trimmed
        }

        var counter = 2
        while (counter < 1000) {
            val candidate = "$rootName ($counter)"
            if (!existingNames.contains(candidate.lowercase())) {
                return candidate
            }
            counter++
        }
        return "$rootName (${System.currentTimeMillis() % 10000})"
    }

    suspend fun saveNewPreset(
        name: String,
        totalSeconds: Int,
        intervalSeconds: Int,
        signalMode: String,
        endMode: String
    ): SavedPreset {
        val now = System.currentTimeMillis()
        val newPreset = SavedPreset(
            name = name.trim(),
            totalSeconds = totalSeconds,
            intervalSeconds = intervalSeconds,
            signalMode = signalMode,
            endMode = endMode,
            updatedAt = now
        )
        val newId = dao.insert(newPreset)
        return newPreset.copy(id = newId)
    }

    suspend fun overwritePreset(
        existingId: Long,
        name: String,
        totalSeconds: Int,
        intervalSeconds: Int,
        signalMode: String,
        endMode: String
    ): SavedPreset {
        val now = System.currentTimeMillis()
        val updated = SavedPreset(
            id = existingId,
            name = name.trim(),
            totalSeconds = totalSeconds,
            intervalSeconds = intervalSeconds,
            signalMode = signalMode,
            endMode = endMode,
            updatedAt = now
        )
        dao.update(updated)
        return updated
    }

    suspend fun saveOrUpdatePreset(
        name: String,
        totalSeconds: Int,
        intervalSeconds: Int,
        signalMode: String,
        endMode: String
    ): Pair<SavedPreset, Boolean> {
        val trimmedName = name.trim()
        val now = System.currentTimeMillis()

        // Check if an EXACT matching timer configuration already exists
        var exactMatch = dao.findMatching(trimmedName, totalSeconds, intervalSeconds, signalMode, endMode)
            ?: dao.findMatchingLower(trimmedName, totalSeconds, intervalSeconds, signalMode, endMode)
        if (exactMatch == null && trimmedName.isNotBlank()) {
            // Fallback for non-ASCII case insensitivity if SQLite lower() collation differs
            exactMatch = dao.getAllPresetsList().firstOrNull {
                it.totalSeconds == totalSeconds &&
                it.intervalSeconds == intervalSeconds &&
                it.signalMode == signalMode &&
                it.endMode == endMode &&
                it.name.trim().equals(trimmedName, ignoreCase = true)
            }
        }
        if (exactMatch != null) {
            val updated = exactMatch.copy(updatedAt = now)
            dao.update(updated)
            return Pair(updated, true)
        }

        // Do NOT silently overwrite an existing preset with different parameters!
        val newPreset = SavedPreset(
            name = trimmedName,
            totalSeconds = totalSeconds,
            intervalSeconds = intervalSeconds,
            signalMode = signalMode,
            endMode = endMode,
            updatedAt = now
        )
        val newId = dao.insert(newPreset)
        return Pair(newPreset.copy(id = newId), false)
    }

    suspend fun deletePreset(preset: SavedPreset) {
        dao.delete(preset)
    }

    suspend fun restorePreset(preset: SavedPreset) {
        val insertedId = dao.insert(preset)
        if (insertedId == -1L) {
            dao.insert(preset.copy(id = 0))
        }
    }
}
