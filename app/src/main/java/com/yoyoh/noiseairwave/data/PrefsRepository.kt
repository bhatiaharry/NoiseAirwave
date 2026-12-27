package com.yoyoh.noiseairwave.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "noise_airwave_settings")

/** Persists the settings with DataStore so they survive process death. */
class PrefsRepository(context: Context) {

    private val store = context.applicationContext.settingsStore

    val settings: Flow<AppSettings> = store.data.map { prefs ->
        AppSettings(
            eqEnabled = prefs[Keys.EQ_ENABLED] ?: false,
            presetId = prefs[Keys.PRESET_ID] ?: "flat",
            bandGains = decodeGains(prefs[Keys.BAND_GAINS]),
            bassBoost = prefs[Keys.BASS_BOOST] ?: 0,
            autoApplyPreset = prefs[Keys.AUTO_APPLY] ?: false,
            autoLaunchApp = prefs[Keys.AUTO_LAUNCH] ?: false,
            launchAppPackage = prefs[Keys.LAUNCH_PACKAGE],
            launchAppLabel = prefs[Keys.LAUNCH_LABEL],
            keepServiceRunning = prefs[Keys.KEEP_SERVICE] ?: true,
        )
    }

    suspend fun setEqEnabled(value: Boolean) = store.edit { it[Keys.EQ_ENABLED] = value }

    suspend fun setPreset(value: String) = store.edit { it[Keys.PRESET_ID] = value }

    suspend fun setBandGains(gains: List<Float>) = store.edit { it[Keys.BAND_GAINS] = encodeGains(gains) }

    suspend fun setBassBoost(value: Int) = store.edit { it[Keys.BASS_BOOST] = value }

    suspend fun setAutoApplyPreset(value: Boolean) = store.edit { it[Keys.AUTO_APPLY] = value }

    suspend fun setAutoLaunchApp(value: Boolean) = store.edit { it[Keys.AUTO_LAUNCH] = value }

    suspend fun setLaunchApp(packageName: String?, label: String?) = store.edit {
        if (packageName == null) {
            it.remove(Keys.LAUNCH_PACKAGE)
            it.remove(Keys.LAUNCH_LABEL)
        } else {
            it[Keys.LAUNCH_PACKAGE] = packageName
            it[Keys.LAUNCH_LABEL] = label ?: packageName
        }
    }

    suspend fun setKeepServiceRunning(value: Boolean) = store.edit { it[Keys.KEEP_SERVICE] = value }

    private fun encodeGains(gains: List<Float>): String =
        gains.joinToString(",") { it.toString() }

    private fun decodeGains(raw: String?): List<Float> {
        if (raw.isNullOrBlank()) return List(AppSettings.BAND_COUNT) { 0f }
        val parsed = raw.split(",").mapNotNull { it.trim().toFloatOrNull() }
        if (parsed.size != AppSettings.BAND_COUNT) return List(AppSettings.BAND_COUNT) { 0f }
        return parsed
    }

    private object Keys {
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val PRESET_ID = stringPreferencesKey("preset_id")
        val BAND_GAINS = stringPreferencesKey("band_gains")
        val BASS_BOOST = intPreferencesKey("bass_boost")
        val AUTO_APPLY = booleanPreferencesKey("auto_apply_preset")
        val AUTO_LAUNCH = booleanPreferencesKey("auto_launch_app")
        val LAUNCH_PACKAGE = stringPreferencesKey("launch_package")
        val LAUNCH_LABEL = stringPreferencesKey("launch_label")
        val KEEP_SERVICE = booleanPreferencesKey("keep_service_running")
    }
}
