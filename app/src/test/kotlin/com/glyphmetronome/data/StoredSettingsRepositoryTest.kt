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
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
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

    /** A repository that has read its settings. */
    private fun TestScope.repository() =
        StoredSettingsRepository(store, backgroundScope, log = {}).also { runCurrent() }
}

/** Keeps the preferences in memory. */
private class FakeStore : DataStore<Preferences> {
    val preferences = MutableStateFlow(emptyPreferences())
    var failure: IOException? = null
    var writes = 0

    override val data: Flow<Preferences> = preferences.onStart { failure?.let { throw it } }

    override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
        failure?.let { throw it }
        writes++
        return transform(preferences.value).also { preferences.value = it }
    }
}
