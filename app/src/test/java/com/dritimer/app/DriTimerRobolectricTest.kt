package com.dritimer.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.dritimer.app.data.SavedPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DriTimerRobolectricTest {

    @Test
    fun plainTimerModePersistsAndCannotChangeDuringSession() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val prefs = com.dritimer.app.data.PreferencesManager(app).apply {
            lastTotalMinutes = 0
            lastTotalSeconds = 31
            lastIntervalSeconds = 60
            lastEndMode = com.dritimer.app.model.EndMode.ALIGNMENT
            intervalsEnabled = true
        }
        val db = androidx.room.Room.inMemoryDatabaseBuilder(app, com.dritimer.app.data.AppDatabase::class.java).build()
        val engine = com.dritimer.app.engine.TimerEngine(app)
        try {
            val vm = com.dritimer.app.ui.TimerViewModel(app, prefs, com.dritimer.app.data.PresetRepository(db.savedPresetDao()), engine)
            assertFalse(vm.uiState.value.canStart)
            vm.onIntervalsToggled(false)
            assertTrue(vm.uiState.value.canStart)
            assertFalse(com.dritimer.app.data.PreferencesManager(app).intervalsEnabled)
            vm.onStartClicked()
            assertEquals(com.dritimer.app.model.TimerState.RUNNING, engine.snapshot.value.state)
            assertEquals(31, engine.snapshot.value.effectiveTotalSeconds)
            assertFalse(engine.snapshot.value.intervalsEnabled)
            assertEquals(0L, engine.snapshot.value.intervalRemainingSeconds)
            assertEquals(0, engine.snapshot.value.totalSegments)
            vm.onIntervalsToggled(true)
            assertFalse(vm.uiState.value.intervalsEnabled)
            vm.onPauseClicked()
            vm.onIntervalsToggled(true)
            assertFalse(vm.uiState.value.intervalsEnabled)
            vm.onResumeClicked()
            vm.onStopClicked()
            vm.onIntervalsToggled(true)
            assertEquals("60", vm.uiState.value.intervalInput)
            assertTrue(engine.snapshot.value.intervalsEnabled)
            assertFalse(vm.uiState.value.canStart)
        } finally {
            engine.release()
            db.close()
        }
    }

    @Test
    fun plainTimerPresetsSaveCopyOverwriteAndLoad() = kotlinx.coroutines.runBlocking {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(app, com.dritimer.app.data.AppDatabase::class.java).build()
        val engine = com.dritimer.app.engine.TimerEngine(app)
        try {
            val repo = com.dritimer.app.data.PresetRepository(db.savedPresetDao())
            val interactor = com.dritimer.app.ui.PresetSaveInteractor(repo)
            val saved = interactor.handleSavePreset("Plain", 31, 0, com.dritimer.app.model.SignalMode.SOUND, com.dritimer.app.model.EndMode.ALIGNMENT, intervalsEnabled = false)
                as com.dritimer.app.ui.PresetSaveResult.Saved
            assertEquals("0:31", saved.preset.getDisplayParams())
            val copy = interactor.saveAsCopy("Plain", 31, 0, com.dritimer.app.model.SignalMode.SOUND, com.dritimer.app.model.EndMode.ALIGNMENT).first
            assertEquals(0, copy.intervalSeconds)
            interactor.overwrite(saved.preset.id, "Plain", 42, 0, com.dritimer.app.model.SignalMode.SOUND, com.dritimer.app.model.EndMode.ALIGNMENT)
            val loaded = repo.findByName("Plain")!!
            val vm = com.dritimer.app.ui.TimerViewModel(app, com.dritimer.app.data.PreferencesManager(app), repo, engine)
            vm.loadPreset(loaded)
            assertFalse(vm.uiState.value.intervalsEnabled)
            assertEquals(42, engine.snapshot.value.effectiveTotalSeconds)
            assertTrue(vm.uiState.value.canStart)
            vm.loadPreset(com.dritimer.app.data.SavedPreset(totalSeconds = 300, intervalSeconds = 20))
            assertTrue(vm.uiState.value.intervalsEnabled)
            assertEquals(20L, engine.snapshot.value.intervalRemainingSeconds)
        } finally {
            engine.release()
            db.close()
        }
    }

    @Test
    fun readAppNameFromContext() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("DRI Timer", appName)
    }

    @Test
    fun testSavedPresetDisplayTitle() {
        val presetWithName = SavedPreset(
            name = "Tabata",
            totalSeconds = 240,
            intervalSeconds = 20
        )
        assertEquals("Tabata", presetWithName.getDisplayTitle())

        val presetWithoutName = SavedPreset(
            name = "",
            totalSeconds = 300,
            intervalSeconds = 20
        )
        assertEquals("5:00 / 20s", presetWithoutName.getDisplayTitle())
    }

    @Test
    fun testTimerEngineStartAndStop() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = com.dritimer.app.engine.TimerEngine(context)
        assertEquals(com.dritimer.app.model.TimerState.STOPPED, engine.snapshot.value.state)

        engine.start()
        assertEquals(com.dritimer.app.model.TimerState.RUNNING, engine.snapshot.value.state)

        engine.pause()
        assertEquals(com.dritimer.app.model.TimerState.PAUSED, engine.snapshot.value.state)

        engine.resume()
        assertEquals(com.dritimer.app.model.TimerState.RUNNING, engine.snapshot.value.state)

        engine.stop()
        assertEquals(com.dritimer.app.model.TimerState.STOPPED, engine.snapshot.value.state)
        engine.release()
    }

    @Test
    fun testTimerEngineRestartAfterConfigChange() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = com.dritimer.app.engine.TimerEngine(context)

        engine.start()
        assertEquals(com.dritimer.app.model.TimerState.RUNNING, engine.snapshot.value.state)
        engine.stop()
        assertEquals(com.dritimer.app.model.TimerState.STOPPED, engine.snapshot.value.state)

        val newConfig = com.dritimer.app.model.TimerConfig(
            totalMinutes = 0,
            totalSeconds = 30,
            intervalSeconds = 15
        )
        engine.updateConfig(newConfig)
        assertEquals(30L, engine.snapshot.value.totalRemainingSeconds)
        assertEquals(15L, engine.snapshot.value.intervalRemainingSeconds)

        engine.start()
        assertEquals(com.dritimer.app.model.TimerState.RUNNING, engine.snapshot.value.state)
        engine.stop()
        assertEquals(com.dritimer.app.model.TimerState.STOPPED, engine.snapshot.value.state)
        engine.release()
    }

    @Test
    fun testPresetConflictAndAutoRenaming() = kotlinx.coroutines.runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(context, com.dritimer.app.data.AppDatabase::class.java).build()
        val dao = db.savedPresetDao()
        val repo = com.dritimer.app.data.PresetRepository(dao)

        val original = repo.saveNewPreset(
            name = "Workout",
            totalSeconds = 300,
            intervalSeconds = 20,
            signalMode = "SOUND",
            endMode = "INDEPENDENT"
        )
        assertEquals("Workout", original.name)
        assertEquals(300, original.totalSeconds)

        val existing = repo.findByName("Workout")
        assertNotNull(existing)
        assertEquals(original.id, existing?.id)

        val autoName2 = repo.generateNextAvailableName("Workout")
        assertEquals("Workout (2)", autoName2)

        val copy = repo.saveNewPreset(
            name = autoName2,
            totalSeconds = 600,
            intervalSeconds = 30,
            signalMode = "SOUND",
            endMode = "INDEPENDENT"
        )
        assertEquals("Workout (2)", copy.name)
        assertEquals(600, copy.totalSeconds)

        val all = dao.getAllPresetsList()
        assertEquals(2, all.size)
        val originalInDb = all.find { it.name == "Workout" }
        val copyInDb = all.find { it.name == "Workout (2)" }
        assertEquals(300, originalInDb?.totalSeconds)
        assertEquals(600, copyInDb?.totalSeconds)

        val autoName3 = repo.generateNextAvailableName("Workout")
        assertEquals("Workout (3)", autoName3)
        val autoNameFromCopy = repo.generateNextAvailableName("Workout (2)")
        assertEquals("Workout (3)", autoNameFromCopy)

        val overwritten = repo.overwritePreset(
            existingId = original.id,
            name = "Workout",
            totalSeconds = 480,
            intervalSeconds = 25,
            signalMode = "VIBRATION",
            endMode = "ALIGNMENT"
        )
        assertEquals(original.id, overwritten.id)
        assertEquals(480, overwritten.totalSeconds)
        assertEquals(25, overwritten.intervalSeconds)

        val updatedAll = dao.getAllPresetsList()
        assertEquals(2, updatedAll.size)
        val updatedOriginal = updatedAll.find { it.id == original.id }
        assertEquals(480, updatedOriginal?.totalSeconds)

        val names = dao.getAllPresetNames()
        assertEquals(2, names.size)

        val deletedPreset = copy.copy()
        repo.deletePreset(copy)
        repo.saveNewPreset("Another", 120, 15, "SOUND", "INDEPENDENT")
        repo.restorePreset(deletedPreset)
        val allAfterRestore = dao.getAllPresetsList()
        assertEquals(3, allAfterRestore.size)

        val (cyrillicPreset, created) = repo.saveOrUpdatePreset(
            name = "Разминка",
            totalSeconds = 180,
            intervalSeconds = 30,
            signalMode = "SOUND",
            endMode = "INDEPENDENT"
        )
        assertFalse(created)
        assertEquals("Разминка", cyrillicPreset.name)

        val (matchedCyrillic, wasUpdated) = repo.saveOrUpdatePreset(
            name = "разминка",
            totalSeconds = 180,
            intervalSeconds = 30,
            signalMode = "SOUND",
            endMode = "INDEPENDENT"
        )
        assertTrue(wasUpdated)
        assertEquals(cyrillicPreset.id, matchedCyrillic.id)

        db.close()
    }

    @Test
    fun testTimeFormatterHandlesNegativeGracefully() {
        assertEquals("0:00", com.dritimer.app.model.TimeFormatter.formatDisplayTime(-10))
        assertEquals("0:00 / 0s", com.dritimer.app.model.TimeFormatter.formatPresetParams(-10, -5))
    }

    @Test
    fun testTimerViewModelSecondsMinuteRollover() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val prefs = com.dritimer.app.data.PreferencesManager(app).apply {
            lastTotalMinutes = 5
            lastTotalSeconds = 0
            lastIntervalSeconds = 20
        }
        val db = androidx.room.Room.inMemoryDatabaseBuilder(app, com.dritimer.app.data.AppDatabase::class.java).build()
        val repo = com.dritimer.app.data.PresetRepository(db.savedPresetDao())
        val engine = com.dritimer.app.engine.TimerEngine(app)

        val vm = com.dritimer.app.ui.TimerViewModel(app, prefs, repo, engine)

        assertEquals("5", vm.uiState.value.minutesInput)
        assertEquals("00", vm.uiState.value.secondsInput)

        vm.decrementSeconds()
        assertEquals("4", vm.uiState.value.minutesInput)
        assertEquals("59", vm.uiState.value.secondsInput)
        assertEquals(299, vm.uiState.value.totalDurationSeconds)

        vm.incrementSeconds()
        assertEquals("5", vm.uiState.value.minutesInput)
        assertEquals("00", vm.uiState.value.secondsInput)
        assertEquals(300, vm.uiState.value.totalDurationSeconds)

        engine.release()
        db.close()
    }
}
