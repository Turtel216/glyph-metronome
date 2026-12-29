package com.glyphmetronome.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.glyphmetronome.core.Tempo
import java.io.IOException
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private val SAVE_DELAY = 500.milliseconds

private val TEMPO = intPreferencesKey("tempo_bpm")
private val ACCENT = booleanPreferencesKey("accent")
private val LIGHTS = booleanPreferencesKey("lights")
private val LIGHT_OFFSET = intPreferencesKey("light_offset_ms")

/** A damaged file is replaced, so the app goes on with the defaults. */
val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(
    name = "settings",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

/** Keeps the settings in memory and saves them once they stop changing.*/
class StoredSettingsRepository(
    private val store: DataStore<Preferences>,
    scope: CoroutineScope,
    private val log: (String) -> Unit,
) : SettingsRepository {

    // Null until the saved settings have been read.
    private val current = MutableStateFlow<Settings?>(null)

    override val settings: Flow<Settings> = current.filterNotNull()

    init {
        scope.launch {
            current.value = read()
            settings.collectLatest {
                delay(SAVE_DELAY)
                save(it)
            }
        }
    }

    override fun update(change: (Settings) -> Settings) = current.update { it?.let(change) }

    private suspend fun read(): Settings =
        store.data
            .catch { error ->
                if (error !is IOException) throw error
                log("Reading the settings failed: $error")
                emit(emptyPreferences())
            }
            .map { it.toSettings() }
            .first()

    private suspend fun save(settings: Settings) {
        try {
            store.edit { it.write(settings) }
        } catch (error: IOException) {
            log("Saving the settings failed: $error")
        }
    }
}

/** Uses the default for a missing value and the nearest limit for one that is out of range. */
private fun Preferences.toSettings(): Settings {
    val defaults = Settings()
    return Settings(
        tempo = this[TEMPO]?.let { Tempo.closestTo(it) } ?: defaults.tempo,
        hasAccent = this[ACCENT] ?: defaults.hasAccent,
        hasLights = this[LIGHTS] ?: defaults.hasLights,
        lightOffset = this[LIGHT_OFFSET]?.milliseconds?.coerceIn(Settings.LIGHT_OFFSETS) ?: defaults.lightOffset,
    )
}

private fun MutablePreferences.write(settings: Settings) {
    this[TEMPO] = settings.tempo.bpm
    this[ACCENT] = settings.hasAccent
    this[LIGHTS] = settings.hasLights
    this[LIGHT_OFFSET] = settings.lightOffset.inWholeMilliseconds.toInt()
}
