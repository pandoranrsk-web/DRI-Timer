package com.dritimer.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedPresetDao {

    @Query("SELECT * FROM saved_presets ORDER BY updatedAt DESC")
    fun getAllPresets(): Flow<List<SavedPreset>>

    @Query(
        """
        SELECT * FROM saved_presets 
        WHERE totalSeconds = :totalSeconds 
          AND intervalSeconds = :intervalSeconds 
          AND signalMode = :signalMode 
          AND endMode = :endMode
          AND name = :name COLLATE NOCASE
        LIMIT 1
        """
    )
    suspend fun findMatching(
        name: String,
        totalSeconds: Int,
        intervalSeconds: Int,
        signalMode: String,
        endMode: String
    ): SavedPreset?

    @Query("SELECT * FROM saved_presets ORDER BY updatedAt DESC")
    suspend fun getAllPresetsList(): List<SavedPreset>

    @Query("SELECT name FROM saved_presets")
    suspend fun getAllPresetNames(): List<String>

    @Query("SELECT * FROM saved_presets WHERE name = :name COLLATE NOCASE LIMIT 1")
    suspend fun findByNameIgnoreCase(name: String): SavedPreset?

    @Query("SELECT * FROM saved_presets WHERE lower(name) = lower(:name) LIMIT 1")
    suspend fun findByNameLower(name: String): SavedPreset?

    @Query(
        """
        SELECT * FROM saved_presets 
        WHERE totalSeconds = :totalSeconds 
          AND intervalSeconds = :intervalSeconds 
          AND signalMode = :signalMode 
          AND endMode = :endMode
          AND lower(name) = lower(:name)
        LIMIT 1
        """
    )
    suspend fun findMatchingLower(
        name: String,
        totalSeconds: Int,
        intervalSeconds: Int,
        signalMode: String,
        endMode: String
    ): SavedPreset?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(preset: SavedPreset): Long

    @Update
    suspend fun update(preset: SavedPreset)

    @Query("DELETE FROM saved_presets WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Delete
    suspend fun delete(preset: SavedPreset)
}
