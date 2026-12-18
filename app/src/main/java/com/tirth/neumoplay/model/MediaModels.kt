package com.tirth.neumoplay.model

import java.io.File

enum class MediaType(val label: String) {
    VIDEO("VIDEO"),
    AUDIO("AUDIO"),
    LOTTIE("LOTTIE")
}

enum class LottieEngine(val label: String, val subtitle: String) {
    BODYMOVIN_SVG("Bodymovin SVG", "Full AE fidelity (best)"),
    BODYMOVIN_CANVAS("Canvas", "Fast vector raster"),
    NATIVE_ANDROID("Native", "Lightweight Android")
}

enum class LottieRenderMode(val label: String) {
    AUTO("Auto"),
    HARDWARE("Hardware"),
    SOFTWARE("Software")
}

enum class FitMode(val label: String) {
    FIT("Fit"),
    FILL("Fill"),
    STRETCH("Stretch")
}

data class AppSettings(
    val skipSeconds: Int = 5,
    val darkTheme: Boolean = true,
    val autoLoopLottie: Boolean = true,
    val autoLoopMedia: Boolean = false,
    val rememberVolume: Boolean = true,
    val savedVolume: Float = 1f,
    val lottieEngine: LottieEngine = LottieEngine.BODYMOVIN_SVG,
    val lottieRenderMode: LottieRenderMode = LottieRenderMode.SOFTWARE,
    val showFrameCounter: Boolean = true,
    val autoRotateFullscreen: Boolean = true
)

data class RecentItem(
    val uriString: String,
    val displayName: String,
    val mediaType: MediaType,
    val mimeType: String? = null,
    val fileSizeBytes: Long = 0L,
    val durationMs: Long = 0L,
    val lastPositionMs: Long = 0L,
    val lastPlayedEpochMs: Long = System.currentTimeMillis()
)

data class VolumeKeyframe(
    val timeMs: Long,
    val gain: Float
)

data class LottieAudioTrack(
    val id: String,
    val name: String,
    val refId: String,
    val file: File,
    /** When this layer starts on the main composition timeline (ms). */
    val startTimeMs: Long,
    /** Layer in-point on the main composition timeline (ms). */
    val inPointMs: Long,
    /** Layer out-point on the main composition timeline (ms). */
    val outPointMs: Long,
    /** Time stretch factor (default 1.0). */
    val stretch: Float = 1f,
    /** Normalized linear gain (0.0 .. 1.0) keyframes in layer-absolute timeline ms. */
    val volumeKeyframes: List<VolumeKeyframe> = emptyList(),
    /** Fallback constant linear gain if no keyframes are present. */
    val constantGain: Float = 1f
)

data class PreparedLottie(
    val slimJsonFile: File,
    val imageDir: File?,
    val audioTracks: List<LottieAudioTrack>,
    val width: Int,
    val height: Int,
    val frameRate: Float,
    val inPointFrame: Float,
    val outPointFrame: Float,
    val name: String,
    val totalInputBytes: Long,
    val extractedAudioBytes: Long
) {
    val totalFrames: Float get() = (outPointFrame - inPointFrame).coerceAtLeast(1f)
    val durationMs: Long
        get() = if (frameRate > 0f) ((totalFrames / frameRate) * 1000f).toLong().coerceAtLeast(1L) else 0L
    val hasAudio: Boolean get() = audioTracks.isNotEmpty()
}

data class LottieLoadProgress(
    val stage: String,
    val bytesProcessed: Long,
    val totalBytes: Long,
    val audioTracksFound: Int
)
