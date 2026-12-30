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
    val defaultSortOrder: SortOrder = SortOrder.TITLE_ASC,
    /**
     * Private app-storage path to the user-selected Global App Background image, or null for default Midnight mesh.
     */
    val globalBackgroundPath: String? = null,
    /**
     * Timestamp updated whenever the Global App Background file is replaced, ensuring crisp cache invalidation.
     */
    val globalBackgroundUpdatedAt: Long = 0L,
    /**
     * Deep Midnight Blue dimming scrim intensity applied over custom wallpapers (0.0f..0.85f).
     */
    val backgroundDimIntensity: Float = DEFAULT_BACKGROUND_DIM_INTENSITY,
    /**
     * Controls fill opacity of song/artist cards (0f = 100% transparent border-only, 1f = frosted tint).
     */
    val songRowOpacity: Float = DEFAULT_SONG_ROW_OPACITY,
    /**
     * Legacy preference kept false by default so per-song images stay scoped to Now Playing CD disc & Mini-Player.
     */
    val showSongBackgroundAcrossApp: Boolean = false,
    /**
     * Step 6: Native Equalizer, Bass Boost & 3D Surround persistence.
     */
    val eqEnabled: Boolean = false,
    val eqPresetName: String = EqualizerUiState.PRESET_NORMAL,
    val eqBandLevels: List<Int> = listOf(0, 0, 0, 0, 0),
    val bassBoostStrength: Int = 0,
    val virtualizerStrength: Int = 0
) {
    companion object {
        const val DEFAULT_GLASS_TRANSPARENCY = 0.62f
        const val DEFAULT_BLUR_INTENSITY = 0.68f
        const val DEFAULT_BACKGROUND_DIM_INTENSITY = 0.25f
        const val DEFAULT_SONG_ROW_OPACITY = 0.0f
        const val MIN_BACKGROUND_DIM_INTENSITY = 0.0f
        const val MAX_BACKGROUND_DIM_INTENSITY = 0.85f
    }
}
