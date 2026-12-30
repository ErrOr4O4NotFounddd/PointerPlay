package com.pointerplay.music.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.pointerplay.music.data.model.EqualizerUiState
import com.pointerplay.music.data.model.SettingsState
import com.pointerplay.music.data.model.SortOrder
import java.io.File

interface SettingsRepository {
    fun loadSettings(): SettingsState
    fun saveSettings(settings: SettingsState)
}

class SharedPreferencesSettingsRepository(
    context: Context
) : SettingsRepository {

    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    override fun loadSettings(): SettingsState {
        val sortName = prefs.getString(KEY_DEFAULT_SORT_ORDER, SortOrder.TITLE_ASC.name)
        val sortOrder = SortOrder.entries.firstOrNull { it.name == sortName } ?: SortOrder.TITLE_ASC

        val rawGlobalBgPath = prefs.getString(KEY_GLOBAL_BACKGROUND_PATH, null)
        val validGlobalBgPath = rawGlobalBgPath?.takeIf { it.isNotBlank() && File(it).exists() }
        val globalBgUpdatedAt = if (validGlobalBgPath != null) {
            prefs.getLong(KEY_GLOBAL_BACKGROUND_UPDATED_AT, 0L)
        } else {
            0L
        }

        // One-time migration: ensure per-song images never hijack the main app background.
        val migratedBgScope = prefs.getBoolean(KEY_BG_SCOPE_MIGRATED_V1, false)
        if (!migratedBgScope) {
            prefs.edit()
                .putBoolean(KEY_SHOW_SONG_BG_ACROSS_APP, false)
                .putBoolean(KEY_BG_SCOPE_MIGRATED_V1, true)
                .apply()
        }

        return SettingsState(
            glassTransparency = prefs.getFloat(
                KEY_GLASS_TRANSPARENCY,
                SettingsState.DEFAULT_GLASS_TRANSPARENCY
            ).coerceIn(0f, 1f),
            blurIntensity = prefs.getFloat(
                KEY_BLUR_INTENSITY,
                SettingsState.DEFAULT_BLUR_INTENSITY
            ).coerceIn(0f, 1f),
            crystalTouchFeedback = prefs.getBoolean(KEY_CRYSTAL_TOUCH_FEEDBACK, true),
            pressMagnification = prefs.getBoolean(KEY_PRESS_MAGNIFICATION, true),
            hideShortAudio = prefs.getBoolean(KEY_HIDE_SHORT_AUDIO, true),
            hideRecordings = prefs.getBoolean(KEY_HIDE_RECORDINGS, true),
            defaultSortOrder = sortOrder,
            globalBackgroundPath = validGlobalBgPath,
            globalBackgroundUpdatedAt = globalBgUpdatedAt,
            backgroundDimIntensity = prefs.getFloat(
                KEY_BACKGROUND_DIM_INTENSITY,
                SettingsState.DEFAULT_BACKGROUND_DIM_INTENSITY
            ).coerceIn(
                SettingsState.MIN_BACKGROUND_DIM_INTENSITY,
                SettingsState.MAX_BACKGROUND_DIM_INTENSITY
            ),
            songRowOpacity = prefs.getFloat(
                KEY_SONG_ROW_OPACITY,
                SettingsState.DEFAULT_SONG_ROW_OPACITY
            ).coerceIn(0f, 1f),
            showSongBackgroundAcrossApp = false,
            eqEnabled = prefs.getBoolean(KEY_EQ_ENABLED, false),
            eqPresetName = prefs.getString(KEY_EQ_PRESET_NAME, EqualizerUiState.PRESET_NORMAL)
                ?.takeIf { it.isNotBlank() } ?: EqualizerUiState.PRESET_NORMAL,
            eqBandLevels = deserializeBandLevels(prefs.getString(KEY_EQ_BAND_LEVELS, null)),
            bassBoostStrength = prefs.getInt(KEY_BASS_BOOST_STRENGTH, 0)
                .coerceIn(0, EqualizerUiState.MAX_EFFECT_STRENGTH),
            virtualizerStrength = prefs.getInt(KEY_VIRTUALIZER_STRENGTH, 0)
                .coerceIn(0, EqualizerUiState.MAX_EFFECT_STRENGTH)
        )
    }

    override fun saveSettings(settings: SettingsState) {
        prefs.edit()
            .putFloat(KEY_GLASS_TRANSPARENCY, settings.glassTransparency.coerceIn(0f, 1f))
            .putFloat(KEY_BLUR_INTENSITY, settings.blurIntensity.coerceIn(0f, 1f))
            .putBoolean(KEY_CRYSTAL_TOUCH_FEEDBACK, settings.crystalTouchFeedback)
            .putBoolean(KEY_PRESS_MAGNIFICATION, settings.pressMagnification)
            .putBoolean(KEY_HIDE_SHORT_AUDIO, settings.hideShortAudio)
            .putBoolean(KEY_HIDE_RECORDINGS, settings.hideRecordings)
            .putString(KEY_DEFAULT_SORT_ORDER, settings.defaultSortOrder.name)
            .putString(KEY_GLOBAL_BACKGROUND_PATH, settings.globalBackgroundPath)
            .putLong(KEY_GLOBAL_BACKGROUND_UPDATED_AT, settings.globalBackgroundUpdatedAt)
            .putFloat(
                KEY_BACKGROUND_DIM_INTENSITY,
                settings.backgroundDimIntensity.coerceIn(
                    SettingsState.MIN_BACKGROUND_DIM_INTENSITY,
                    SettingsState.MAX_BACKGROUND_DIM_INTENSITY
                )
            )
            .putFloat(KEY_SONG_ROW_OPACITY, settings.songRowOpacity.coerceIn(0f, 1f))
            .putBoolean(KEY_SHOW_SONG_BG_ACROSS_APP, false)
            .putBoolean(KEY_BG_SCOPE_MIGRATED_V1, true)
            .putBoolean(KEY_EQ_ENABLED, settings.eqEnabled)
            .putString(KEY_EQ_PRESET_NAME, settings.eqPresetName)
            .putString(KEY_EQ_BAND_LEVELS, serializeBandLevels(settings.eqBandLevels))
            .putInt(
                KEY_BASS_BOOST_STRENGTH,
                settings.bassBoostStrength.coerceIn(0, EqualizerUiState.MAX_EFFECT_STRENGTH)
            )
            .putInt(
                KEY_VIRTUALIZER_STRENGTH,
                settings.virtualizerStrength.coerceIn(0, EqualizerUiState.MAX_EFFECT_STRENGTH)
            )
            .apply()
    }

    fun saveEqualizerState(
        enabled: Boolean,
        presetName: String,
        bandLevelsMb: List<Int>,
        bassBoostStrength: Int,
        virtualizerStrength: Int
    ) {
        prefs.edit()
            .putBoolean(KEY_EQ_ENABLED, enabled)
            .putString(KEY_EQ_PRESET_NAME, presetName)
            .putString(KEY_EQ_BAND_LEVELS, serializeBandLevels(bandLevelsMb))
            .putInt(KEY_BASS_BOOST_STRENGTH, bassBoostStrength.coerceIn(0, EqualizerUiState.MAX_EFFECT_STRENGTH))
            .putInt(KEY_VIRTUALIZER_STRENGTH, virtualizerStrength.coerceIn(0, EqualizerUiState.MAX_EFFECT_STRENGTH))
            .apply()
    }

    private fun serializeBandLevels(levels: List<Int>): String =
        levels.joinToString(separator = ",")

    private fun deserializeBandLevels(raw: String?): List<Int> {
        if (raw.isNullOrBlank()) return listOf(0, 0, 0, 0, 0)
        val parsed = raw.split(',').mapNotNull { it.trim().toIntOrNull() }
        return if (parsed.isNotEmpty()) parsed else listOf(0, 0, 0, 0, 0)
    }

    private companion object {
        const val PREFS_NAME = "pointerplay_settings"
        const val KEY_GLASS_TRANSPARENCY = "glass_transparency"
        const val KEY_BLUR_INTENSITY = "blur_intensity"
        const val KEY_CRYSTAL_TOUCH_FEEDBACK = "crystal_touch_feedback"
        const val KEY_PRESS_MAGNIFICATION = "press_magnification"
        const val KEY_HIDE_SHORT_AUDIO = "hide_short_audio"
        const val KEY_HIDE_RECORDINGS = "hide_recordings"
        const val KEY_DEFAULT_SORT_ORDER = "default_sort_order"
        const val KEY_GLOBAL_BACKGROUND_PATH = "global_background_path"
        const val KEY_GLOBAL_BACKGROUND_UPDATED_AT = "global_background_updated_at"
        const val KEY_BACKGROUND_DIM_INTENSITY = "background_dim_intensity"
        const val KEY_SONG_ROW_OPACITY = "song_row_opacity"
        const val KEY_SHOW_SONG_BG_ACROSS_APP = "show_song_background_across_app"
        const val KEY_BG_SCOPE_MIGRATED_V1 = "bg_scope_migrated_v1"
        const val KEY_EQ_ENABLED = "eq_enabled"
        const val KEY_EQ_PRESET_NAME = "eq_preset_name"
        const val KEY_EQ_BAND_LEVELS = "eq_band_levels"
        const val KEY_BASS_BOOST_STRENGTH = "bass_boost_strength"
        const val KEY_VIRTUALIZER_STRENGTH = "virtualizer_strength"
    }
}
