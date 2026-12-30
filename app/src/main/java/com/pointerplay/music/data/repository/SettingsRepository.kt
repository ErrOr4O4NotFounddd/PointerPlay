package com.pointerplay.music.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.pointerplay.music.data.model.SettingsState
import com.pointerplay.music.data.model.SortOrder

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
            defaultSortOrder = sortOrder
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
            .apply()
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
    }
}
