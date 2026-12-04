package com.dritimer.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.dritimer.app.model.EndMode
import com.dritimer.app.model.SignalMode

@Entity(
    tableName = "saved_presets",
    indices = [
        Index(value = ["updatedAt"]),
        Index(value = ["name"])
    ]
)
data class SavedPreset(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(collate = ColumnInfo.NOCASE)
    val name: String = "",
    val totalSeconds: Int,
    // Zero represents a saved timer without interval signals.
    val intervalSeconds: Int,
    val signalMode: String = SignalMode.SOUND.name,
    val endMode: String = EndMode.INDEPENDENT.name,
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun getParsedSignalMode(): SignalMode = try {
        SignalMode.valueOf(signalMode)
    } catch (e: Exception) {
        SignalMode.SOUND
    }

    fun getParsedEndMode(): EndMode = try {
        EndMode.valueOf(endMode)
    } catch (e: Exception) {
        EndMode.INDEPENDENT
    }

    fun getDisplayParams(): String {
        return com.dritimer.app.model.TimeFormatter.formatPresetParams(totalSeconds, intervalSeconds)
    }

    fun getDisplayTitle(): String {
        if (name.isNotBlank()) return name
        return getDisplayParams()
    }
}
