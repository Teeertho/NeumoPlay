package com.tirth.neumoplay.data

import android.content.Context
import com.tirth.neumoplay.model.AppSettings
import com.tirth.neumoplay.model.LottieEngine
import com.tirth.neumoplay.model.LottieRenderMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsRepository(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun load(): AppSettings {
        val engineName = prefs.getString(KEY_LOTTIE_ENGINE, LottieEngine.BODYMOVIN_SVG.name)
        val engine = runCatching { LottieEngine.valueOf(engineName ?: LottieEngine.BODYMOVIN_SVG.name) }
            .getOrDefault(LottieEngine.BODYMOVIN_SVG)
        val modeName = prefs.getString(KEY_LOTTIE_RENDER_MODE, LottieRenderMode.SOFTWARE.name)
        val renderMode = runCatching { LottieRenderMode.valueOf(modeName ?: "SOFTWARE") }
            .getOrDefault(LottieRenderMode.SOFTWARE)
        return AppSettings(
            skipSeconds = prefs.getInt(KEY_SKIP_SECONDS, 5).coerceIn(1, 10),
            darkTheme = prefs.getBoolean(KEY_DARK_THEME, true),
            autoLoopLottie = prefs.getBoolean(KEY_AUTO_LOOP_LOTTIE, true),
            autoLoopMedia = prefs.getBoolean(KEY_AUTO_LOOP_MEDIA, false),
            rememberVolume = prefs.getBoolean(KEY_REMEMBER_VOLUME, true),
            savedVolume = prefs.getFloat(KEY_SAVED_VOLUME, 1f).coerceIn(0f, 1f),
            lottieEngine = engine,
            lottieRenderMode = renderMode,
            showFrameCounter = prefs.getBoolean(KEY_SHOW_FRAME_COUNTER, true),
            autoRotateFullscreen = prefs.getBoolean(KEY_AUTO_ROTATE_FULLSCREEN, true)
        )
    }

    private fun update(transform: (AppSettings) -> AppSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        prefs.edit()
            .putInt(KEY_SKIP_SECONDS, next.skipSeconds.coerceIn(1, 10))
            .putBoolean(KEY_DARK_THEME, next.darkTheme)
            .putBoolean(KEY_AUTO_LOOP_LOTTIE, next.autoLoopLottie)
            .putBoolean(KEY_AUTO_LOOP_MEDIA, next.autoLoopMedia)
            .putBoolean(KEY_REMEMBER_VOLUME, next.rememberVolume)
            .putFloat(KEY_SAVED_VOLUME, next.savedVolume.coerceIn(0f, 1f))
            .putString(KEY_LOTTIE_ENGINE, next.lottieEngine.name)
            .putString(KEY_LOTTIE_RENDER_MODE, next.lottieRenderMode.name)
            .putBoolean(KEY_SHOW_FRAME_COUNTER, next.showFrameCounter)
            .putBoolean(KEY_AUTO_ROTATE_FULLSCREEN, next.autoRotateFullscreen)
            .apply()
    }

    fun setSkipSeconds(seconds: Int) = update { it.copy(skipSeconds = seconds.coerceIn(1, 10)) }
    fun setDarkTheme(dark: Boolean) = update { it.copy(darkTheme = dark) }
    fun setAutoLoopLottie(loop: Boolean) = update { it.copy(autoLoopLottie = loop) }
    fun setAutoLoopMedia(loop: Boolean) = update { it.copy(autoLoopMedia = loop) }
    fun setRememberVolume(remember: Boolean) = update { it.copy(rememberVolume = remember) }
    fun setSavedVolume(volume: Float) = update { it.copy(savedVolume = volume.coerceIn(0f, 1f)) }
    fun setLottieEngine(engine: LottieEngine) = update { it.copy(lottieEngine = engine) }
    fun setLottieRenderMode(mode: LottieRenderMode) = update { it.copy(lottieRenderMode = mode) }
    fun setShowFrameCounter(show: Boolean) = update { it.copy(showFrameCounter = show) }
    fun setAutoRotateFullscreen(auto: Boolean) = update { it.copy(autoRotateFullscreen = auto) }

    companion object {
        private const val PREFS_NAME = "neumoplay_settings"
        private const val KEY_SKIP_SECONDS = "skip_seconds"
        private const val KEY_DARK_THEME = "dark_theme"
        private const val KEY_AUTO_LOOP_LOTTIE = "auto_loop_lottie"
        private const val KEY_AUTO_LOOP_MEDIA = "auto_loop_media"
        private const val KEY_REMEMBER_VOLUME = "remember_volume"
        private const val KEY_SAVED_VOLUME = "saved_volume"
        private const val KEY_LOTTIE_ENGINE = "lottie_engine"
        private const val KEY_LOTTIE_RENDER_MODE = "lottie_render_mode"
        private const val KEY_SHOW_FRAME_COUNTER = "show_frame_counter"
        private const val KEY_AUTO_ROTATE_FULLSCREEN = "auto_rotate_fullscreen"
    }
}
