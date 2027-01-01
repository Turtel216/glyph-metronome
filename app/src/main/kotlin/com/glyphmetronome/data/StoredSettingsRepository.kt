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
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retry
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val SAVE_DELAY = 500.milliseconds

// The screen stays empty while it retries. So keep it small
private const val READ_RETRIES = 3L
private val READ_RETRY_DELAY = 100.milliseconds

private val TEMPO = intPreferencesKey("tempo_bpm")
private val ACCENT = booleanPreferencesKey("accent")
private val LIGHTS = booleanPreferencesKey("lights")
private val LIGHT_OFFSET = intPreferencesKey("light_offset_ms")

/** A damaged file is replaced, so the app goes on with the defaults. */
val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(
    name = "settings",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

/** Keeps the settings in memory and saves what changed once they stop changing.*/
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
            // After a failed read these are the defaults, so only what the user changes is saved.
            var saved = read()
            current.value = saved
            settings.collectLatest { latest ->
                delay(SAVE_DELAY)
                // A newer change waits for the write to end.
                withContext(NonCancellable) { saved = save(saved, latest) }
            }
        }
    }

    override fun update(change: (Settings) -> Settings) = current.update { it?.let(change) }

    private suspend fun read(): Settings =
        store.data
            .retry(READ_RETRIES) { error -> (error is IOException).also { if (it) delay(READ_RETRY_DELAY) } }
            .catch { error ->
                if (error !is IOException) throw error
                log("Reading the settings failed: $error")
                emit(emptyPreferences())
            }
            .map { it.toSettings() }
            .first()

    /** Returns the settings that are saved afterwards, which are the old ones when saving fails. */
    private suspend fun save(old: Settings, new: Settings): Settings {
        if (new == old) return old
        return try {
            store.edit { it.writeChanges(old, new) }
            new
        } catch (error: IOException) {
            log("Saving the settings failed: $error")
            old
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

/** Leaves every value alone that is the same in both settings. */
private fun MutablePreferences.writeChanges(old: Settings, new: Settings) {
    fun <T> writeChange(key: Preferences.Key<T>, value: (Settings) -> T) {
        if (value(new) != value(old)) this[key] = value(new)
    }
    writeChange(TEMPO) { it.tempo.bpm }
    writeChange(ACCENT) { it.hasAccent }
    writeChange(LIGHTS) { it.hasLights }
    writeChange(LIGHT_OFFSET) { it.lightOffset.inWholeMilliseconds.toInt() }
}
