package com.dritimer.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [SavedPreset::class], version = 3, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {

    abstract fun savedPresetDao(): SavedPresetDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS index_saved_presets_updatedAt ON saved_presets(updatedAt)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_saved_presets_name ON saved_presets(name)")
            }
        }

        private val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS saved_presets_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL COLLATE NOCASE,
                        totalSeconds INTEGER NOT NULL,
                        intervalSeconds INTEGER NOT NULL,
                        signalMode TEXT NOT NULL,
                        endMode TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO saved_presets_new (id, name, totalSeconds, intervalSeconds, signalMode, endMode, updatedAt)
                    SELECT id, name, totalSeconds, intervalSeconds, signalMode, endMode, updatedAt FROM saved_presets
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE saved_presets")
                db.execSQL("ALTER TABLE saved_presets_new RENAME TO saved_presets")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_saved_presets_updatedAt ON saved_presets(updatedAt)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_saved_presets_name ON saved_presets(name)")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "dri_timer_db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build().also {
                    INSTANCE = it
                }
            }
        }
    }
}
