package com.happypuppy.simplebreathe.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.happypuppy.simplebreathe.domain.model.CueMode
import com.happypuppy.simplebreathe.domain.model.ThemeMode
import com.happypuppy.simplebreathe.domain.model.UserPreferences
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.breatheDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "simple_breathe_prefs",
)

interface UserPreferencesStore {
    val preferences: Flow<UserPreferences>
    suspend fun getCurrent(): UserPreferences
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setCueMode(mode: CueMode)
    suspend fun setNatureSoundId(soundId: String?)
    suspend fun setNatureSoundGain(gain: Float)
    suspend fun setVibrationEnabled(enabled: Boolean)
    suspend fun setStartInstantly(enabled: Boolean)
    suspend fun setHideCountdown(hidden: Boolean)
    suspend fun setHideTimer(hidden: Boolean)
    suspend fun setHideCycleIndicator(hidden: Boolean)
    suspend fun replaceAll(prefs: UserPreferences)
    suspend fun resetToDefaults()
}

class UserPreferencesRepository(
    private val dataStore: DataStore<Preferences>,
) : UserPreferencesStore {

    constructor(context: Context) : this(context.applicationContext.breatheDataStore)

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CUE_MODE = stringPreferencesKey("cue_mode")
        val NATURE_SOUND_ID = stringPreferencesKey("nature_sound_id")
        val NATURE_SOUND_GAIN = floatPreferencesKey("nature_sound_gain")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val START_INSTANTLY = booleanPreferencesKey("start_instantly")
        val HIDE_COUNTDOWN = booleanPreferencesKey("hide_countdown")
        val HIDE_TIMER = booleanPreferencesKey("hide_timer")
        val HIDE_CYCLE_INDICATOR = booleanPreferencesKey("hide_cycle_indicator")
    }

    override val preferences: Flow<UserPreferences> = dataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { prefs ->
            UserPreferences(
                themeMode = prefs[Keys.THEME_MODE]
                    ?.let { raw -> ThemeMode.entries.firstOrNull { it.name == raw } }
                    ?: ThemeMode.SYSTEM,
                cueMode = prefs[Keys.CUE_MODE]
                    ?.let { raw -> CueMode.entries.firstOrNull { it.name == raw } }
                    ?: CueMode.BELL,
                natureSoundId = prefs[Keys.NATURE_SOUND_ID]?.takeIf { it.isNotBlank() },
                natureSoundGain = (prefs[Keys.NATURE_SOUND_GAIN] ?: 0.5f).coerceIn(0f, 1f),
                vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
                startInstantly = prefs[Keys.START_INSTANTLY] ?: false,
                hideCountdown = prefs[Keys.HIDE_COUNTDOWN] ?: false,
                hideTimer = prefs[Keys.HIDE_TIMER] ?: false,
                hideCycleIndicator = prefs[Keys.HIDE_CYCLE_INDICATOR] ?: false,
            )
        }

    override suspend fun getCurrent(): UserPreferences = preferences.first()

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    override suspend fun setCueMode(mode: CueMode) {
        dataStore.edit { it[Keys.CUE_MODE] = mode.name }
    }

    override suspend fun setNatureSoundId(soundId: String?) {
        dataStore.edit { prefs ->
            if (soundId.isNullOrBlank()) {
                prefs.remove(Keys.NATURE_SOUND_ID)
            } else {
                prefs[Keys.NATURE_SOUND_ID] = soundId
            }
        }
    }

    override suspend fun setNatureSoundGain(gain: Float) {
        dataStore.edit { it[Keys.NATURE_SOUND_GAIN] = gain.coerceIn(0f, 1f) }
    }

    override suspend fun setVibrationEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.VIBRATION_ENABLED] = enabled }
    }

    override suspend fun setStartInstantly(enabled: Boolean) {
        dataStore.edit { it[Keys.START_INSTANTLY] = enabled }
    }

    override suspend fun setHideCountdown(hidden: Boolean) {
        dataStore.edit { it[Keys.HIDE_COUNTDOWN] = hidden }
    }

    override suspend fun setHideTimer(hidden: Boolean) {
        dataStore.edit { it[Keys.HIDE_TIMER] = hidden }
    }

    override suspend fun setHideCycleIndicator(hidden: Boolean) {
        dataStore.edit { it[Keys.HIDE_CYCLE_INDICATOR] = hidden }
    }

    override suspend fun replaceAll(prefs: UserPreferences) {
        dataStore.edit { mutable ->
            mutable[Keys.THEME_MODE] = prefs.themeMode.name
            mutable[Keys.CUE_MODE] = prefs.cueMode.name
            if (prefs.natureSoundId.isNullOrBlank()) {
                mutable.remove(Keys.NATURE_SOUND_ID)
            } else {
                mutable[Keys.NATURE_SOUND_ID] = prefs.natureSoundId
            }
            mutable[Keys.NATURE_SOUND_GAIN] = prefs.natureSoundGain.coerceIn(0f, 1f)
            mutable[Keys.VIBRATION_ENABLED] = prefs.vibrationEnabled
            mutable[Keys.START_INSTANTLY] = prefs.startInstantly
            mutable[Keys.HIDE_COUNTDOWN] = prefs.hideCountdown
            mutable[Keys.HIDE_TIMER] = prefs.hideTimer
            mutable[Keys.HIDE_CYCLE_INDICATOR] = prefs.hideCycleIndicator
        }
    }

    override suspend fun resetToDefaults() {
        replaceAll(UserPreferences())
    }
}
