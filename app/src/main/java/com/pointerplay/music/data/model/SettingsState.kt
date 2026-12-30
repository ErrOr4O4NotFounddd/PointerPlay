package com.pointerplay.music.data.model

import androidx.compose.runtime.Immutable

/**
 * User-configurable appearance, interaction, and library settings.
 * Persisted via SharedPreferences so changes apply live and survive restarts.
 */
@Immutable
data class SettingsState(
    /**
     * Controls how sheer/see-through glass surfaces look.
     * 0f = more frosted/tinted for maximum contrast, 1f = ultra-transparent crystal glass.
     */
    val glassTransparency: Float = DEFAULT_GLASS_TRANSPARENCY,
    /**
     * Controls frosted backdrop blur intensity.
     * 0f = crystal clear, 1f = soft heavy frost.
     */
    val blurIntensity: Float = DEFAULT_BLUR_INTENSITY,
    /**
     * Enables radial luminous crystal specular flash + subtle haptic ticks on interaction.
     */
    val crystalTouchFeedback: Boolean = true,
    /**
     * Enables Apple-style spring scale-up on pressed and selected controls.
     */
    val pressMagnification: Boolean = true,
    /**
     * Hides short audio clips under 30 seconds (synced live with the main filter menu).
     */
    val hideShortAudio: Boolean = true,
    /**
     * Hides call & voice recording folders (synced live with the main filter menu).
     */
    val hideRecordings: Boolean = true,
    /**
     * Default sort order applied across library views and persisted between sessions.
     */
    val defaultSortOrder: SortOrder = SortOrder.TITLE_ASC
) {
    companion object {
        const val DEFAULT_GLASS_TRANSPARENCY = 0.62f
        const val DEFAULT_BLUR_INTENSITY = 0.68f
    }
}
