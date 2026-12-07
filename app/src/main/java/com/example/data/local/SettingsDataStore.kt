package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "barqscan_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val GLASS_OPACITY = floatPreferencesKey("glass_opacity")
        val GLASS_BLUR = booleanPreferencesKey("glass_blur")
        val HIGH_CONTRAST_GLASS = booleanPreferencesKey("high_contrast_glass")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val BEEP_ON_SCAN = booleanPreferencesKey("beep_on_scan")
        val VIBRATE_ON_SCAN = booleanPreferencesKey("vibrate_on_scan")
        val AUTO_SAVE_HISTORY = booleanPreferencesKey("auto_save_history")
        val PREVENT_DUPLICATES = booleanPreferencesKey("prevent_duplicates")
        val AUTO_COPY = booleanPreferencesKey("auto_copy")
        val AUTO_OPEN_URLS = booleanPreferencesKey("auto_open_urls")
        val BATCH_SCAN_DEFAULT = booleanPreferencesKey("batch_scan_default")
        val SAVE_GENERATED = booleanPreferencesKey("save_generated")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val USE_FRONT_CAMERA = booleanPreferencesKey("use_front_camera")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            glassOpacity = prefs[Keys.GLASS_OPACITY] ?: 0.24f,
            glassBlurEnabled = prefs[Keys.GLASS_BLUR] ?: true,
            highContrastGlass = prefs[Keys.HIGH_CONTRAST_GLASS] ?: false,
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            beepOnScan = prefs[Keys.BEEP_ON_SCAN] ?: true,
            vibrateOnScan = prefs[Keys.VIBRATE_ON_SCAN] ?: true,
            autoSaveHistory = prefs[Keys.AUTO_SAVE_HISTORY] ?: true,
            preventDuplicates = prefs[Keys.PREVENT_DUPLICATES] ?: true,
            autoCopyToClipboard = prefs[Keys.AUTO_COPY] ?: false,
            autoOpenUrls = prefs[Keys.AUTO_OPEN_URLS] ?: false,
            batchScanDefault = prefs[Keys.BATCH_SCAN_DEFAULT] ?: false,
            saveGeneratedToHistory = prefs[Keys.SAVE_GENERATED] ?: true,
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
            useFrontCamera = prefs[Keys.USE_FRONT_CAMERA] ?: false
        )
    }

    suspend fun updateGlassOpacity(value: Float) {
        context.settingsDataStore.edit { it[Keys.GLASS_OPACITY] = value.coerceIn(0.08f, 0.90f) }
    }

    suspend fun updateBoolean(key: String, value: Boolean) {
        val prefKey = when (key) {
            "glass_blur" -> Keys.GLASS_BLUR
            "high_contrast_glass" -> Keys.HIGH_CONTRAST_GLASS
            "reduced_motion" -> Keys.REDUCED_MOTION
            "beep_on_scan" -> Keys.BEEP_ON_SCAN
            "vibrate_on_scan" -> Keys.VIBRATE_ON_SCAN
            "auto_save_history" -> Keys.AUTO_SAVE_HISTORY
            "prevent_duplicates" -> Keys.PREVENT_DUPLICATES
            "auto_copy" -> Keys.AUTO_COPY
            "auto_open_urls" -> Keys.AUTO_OPEN_URLS
            "batch_scan_default" -> Keys.BATCH_SCAN_DEFAULT
            "save_generated" -> Keys.SAVE_GENERATED
            "auto_check_updates" -> Keys.AUTO_CHECK_UPDATES
            "use_front_camera" -> Keys.USE_FRONT_CAMERA
            else -> return
        }
        context.settingsDataStore.edit { it[prefKey] = value }
    }

    suspend fun resetDefaults() {
        context.settingsDataStore.edit { it.clear() }
    }
}
