package com.glyphmetronome.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.preferencesOf
import com.glyphmetronome.core.Tempo
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class StoredSettingsRepositoryTest {

    private val store = FakeStore()

    @Test
    fun `the first start uses the defaults`() = runTest {
        assertEquals(Settings(), repository().settings.first())
    }

    @Test
    fun `settings survive a restart`() = runTest {
        val changed = Settings(Tempo(87), hasAccent = false, hasLights = false, lightOffset = (-15).milliseconds)

        repository().update { changed }
        advanceTimeBy(1.seconds)

        assertEquals(changed, repository().settings.first())
    }

    @Test
    fun `changes show right away and are saved once they stop`() = runTest {
        val repository = repository()

        (100..140).forEach { bpm ->
            repository.update { it.copy(tempo = Tempo(bpm)) }
            assertEquals(Tempo(bpm), repository.settings.first().tempo)
            advanceTimeBy(20.milliseconds)
        }
        assertEquals(0, store.writes)

        advanceTimeBy(1.seconds)
        assertEquals(1, store.writes)
    }

    @Test
    fun `a change before the settings are read does not replace them`() = runTest {
        store.preferences.value = preferencesOf(intPreferencesKey("tempo_bpm") to 87)
        val repository = StoredSettingsRepository(store, backgroundScope, log = {})

        repository.update { it.copy(tempo = Tempo(200)) }

        assertEquals(Tempo(87), repository.settings.first().tempo)
    }

    @Test
    fun `saved values out of range move to the nearest limit`() = runTest {
        store.preferences.value = preferencesOf(
            intPreferencesKey("tempo_bpm") to 999,
            intPreferencesKey("light_offset_ms") to -999,
        )

        assertEquals(
            Settings(tempo = Tempo(240), lightOffset = (-50).milliseconds),
            repository().settings.first(),
        )
    }

    @Test
    fun `the app works on when the storage fails`() = runTest {
        store.failure = IOException("No storage")
        val repository = repository()

        repository.update { it.copy(tempo = Tempo(60)) }
        advanceTimeBy(1.seconds)
        repository.update { it.copy(tempo = Tempo(61)) }

        assertEquals(Settings(tempo = Tempo(61)), repository.settings.first())
    }

    @Test
    fun `nothing is saved while nothing changes`() = runTest {
        repository()
        advanceTimeBy(1.seconds)

        assertEquals(0, store.writes)
    }

    @Test
    fun `a failed read leaves the saved settings alone`() = runTest {
        store.preferences.value = preferencesOf(intPreferencesKey("tempo_bpm") to 87)
        store.failure = IOException("No storage")
        repository()

        store.failure = null
        advanceTimeBy(1.seconds)

        assertEquals(Settings(tempo = Tempo(87)), repository().settings.first())
    }

    @Test
    fun `a change after a failed read keeps the other saved settings`() = runTest {
        store.preferences.value = preferencesOf(intPreferencesKey("tempo_bpm") to 87)
        store.failure = IOException("No storage")
        val repository = repository()

        store.failure = null
        repository.update { it.copy(hasLights = false) }
        advanceTimeBy(1.seconds)

        assertEquals(Settings(tempo = Tempo(87), hasLights = false), repository().settings.first())
    }

    @Test
    fun `a change that could not be saved is saved with the next one`() = runTest {
        val repository = repository()

        store.failure = IOException("No storage")
        repository.update { it.copy(tempo = Tempo(87)) }
        advanceTimeBy(1.seconds)

        store.failure = null
        repository.update { it.copy(hasLights = false) }
        advanceTimeBy(1.seconds)

        assertEquals(Settings(tempo = Tempo(87), hasLights = false), repository().settings.first())
    }

    @Test
    fun `a change that is undone during its write is undone in the store too`() = runTest {
        store.writeTime = 100.milliseconds
        val repository = repository()

        repository.update { it.copy(tempo = Tempo(87)) }
        advanceTimeBy(550.milliseconds)
        assertEquals(1, store.writes)

        repository.update { it.copy(tempo = Tempo(120)) }
        advanceTimeBy(1.seconds)

        assertEquals(Settings(tempo = Tempo(120)), repository().settings.first())
    }

    @Test
    fun `a short read failure does not hide the saved settings`() = runTest {
        store.preferences.value = preferencesOf(intPreferencesKey("tempo_bpm") to 87)
        store.failure = IOException("No storage")
        val repository = StoredSettingsRepository(store, backgroundScope, log = {})
        runCurrent()

        store.failure = null

        assertEquals(Settings(tempo = Tempo(87)), repository.settings.first())
    }

    @Test
    fun `a lasting read failure ends with the defaults in less than a second`() = runTest {
        store.failure = IOException("No storage")

        assertEquals(Settings(), repository().settings.first())
        assertTrue(currentTime < 1_000, "Took $currentTime ms")
    }

    /** A repository that has read its settings. */
    private suspend fun TestScope.repository() =
        StoredSettingsRepository(store, backgroundScope, log = {}).also { it.settings.first() }
}

/** Keeps the preferences in memory. */
private class FakeStore : DataStore<Preferences> {
    val preferences = MutableStateFlow(emptyPreferences())
    var failure: IOException? = null
    var writes = 0

    // How long the caller waits after the new values are in place.
    var writeTime = Duration.ZERO

    override val data: Flow<Preferences> = preferences.onStart { failure?.let { throw it } }

    override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
        failure?.let { throw it }
        writes++
        return transform(preferences.value).also {
            preferences.value = it
            delay(writeTime)
        }
    }
}
