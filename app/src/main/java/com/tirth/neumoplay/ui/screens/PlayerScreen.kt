package com.tirth.neumoplay.ui.screens

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.net.Uri
import android.util.Base64
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.airbnb.lottie.FontAssetDelegate
import com.airbnb.lottie.LottieAnimationView
import com.airbnb.lottie.LottieComposition
import com.airbnb.lottie.LottieCompositionFactory
import com.airbnb.lottie.RenderMode
import com.tirth.neumoplay.lottie.DotLottieExtractor
import com.tirth.neumoplay.lottie.LottieAudioEngine
import com.tirth.neumoplay.lottie.LottieStreamExtractor
import com.tirth.neumoplay.model.AppSettings
import com.tirth.neumoplay.model.FitMode
import com.tirth.neumoplay.model.LottieEngine
import com.tirth.neumoplay.model.LottieLoadProgress
import com.tirth.neumoplay.model.LottieRenderMode
import com.tirth.neumoplay.model.MediaType
import com.tirth.neumoplay.model.PreparedLottie
import com.tirth.neumoplay.ui.components.NeumoBadge
import com.tirth.neumoplay.ui.components.NeumoCard
import com.tirth.neumoplay.ui.components.NeumoIconButton
import com.tirth.neumoplay.ui.components.NeumoPillButton
import com.tirth.neumoplay.ui.components.NeumoSlider
import com.tirth.neumoplay.ui.components.WebLottieController
import com.tirth.neumoplay.ui.components.WebLottiePlayerView
import com.tirth.neumoplay.ui.components.neumorphicInset
import com.tirth.neumoplay.ui.theme.NeumoTheme
import com.tirth.neumoplay.util.MediaUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.util.Locale
import kotlin.math.roundToInt

private val SPEED_OPTIONS = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    mediaUri: Uri,
    displayName: String,
    mediaType: MediaType,
    initialPositionMs: Long,
    settings: AppSettings,
    externalAudioUri: Uri?,
    cacheRootDir: File,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onPickExternalAudio: () -> Unit,
    onToggleOrientation: () -> Unit,
    onVolumeChanged: (Float) -> Unit,
    onProgressSave: (positionMs: Long, durationMs: Long) -> Unit,
    onOpenAnotherFile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = NeumoTheme.colors

    var controlsVisible by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(true) }
    var positionMs by remember(mediaUri) { mutableLongStateOf(initialPositionMs.coerceAtLeast(0L)) }
    var durationMs by remember(mediaUri) { mutableLongStateOf(0L) }
    var bufferedFraction by remember { mutableFloatStateOf(0f) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    var volume by remember { mutableFloatStateOf(if (settings.rememberVolume) settings.savedVolume else 1f) }
    var isMuted by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    var speedMenuOpen by remember { mutableStateOf(false) }
    var isLooping by remember(mediaUri, mediaType) {
        mutableStateOf(if (mediaType == MediaType.LOTTIE) settings.autoLoopLottie else settings.autoLoopMedia)
    }
    var fitMode by remember { mutableStateOf(FitMode.FIT) }
    var errorMessage by remember(mediaUri) { mutableStateOf<String?>(null) }
    var lastInteractionToken by remember { mutableIntStateOf(0) }

    // Double-tap skip feedback state
    var skipFeedbackSide by remember { mutableIntStateOf(0) } // -1 left, +1 right, 0 none
    var skipFeedbackTotalSec by remember { mutableIntStateOf(0) }
    var skipFeedbackToken by remember { mutableIntStateOf(0) }

    // Brightness / Volume vertical swipe HUD state
    var brightness by remember {
        mutableFloatStateOf(
            runCatching {
                val activity = context as? Activity
                val current = activity?.window?.attributes?.screenBrightness ?: -1f
                if (current > 0f) current else 0.65f
            }.getOrDefault(0.65f)
        )
    }
    var hudMode by remember { mutableIntStateOf(0) } // 0 none, 1 brightness, 2 volume
    var hudToken by remember { mutableIntStateOf(0) }

    // Lottie state
    var isLottieLoading by remember(mediaUri) { mutableStateOf(mediaType == MediaType.LOTTIE) }
    var lottieProgressInfo by remember { mutableStateOf<LottieLoadProgress?>(null) }
    var preparedLottie by remember(mediaUri) { mutableStateOf<PreparedLottie?>(null) }
    var lottieComposition by remember(mediaUri) { mutableStateOf<LottieComposition?>(null) }
    var lottieViewRef by remember { mutableStateOf<LottieAnimationView?>(null) }
    var webLottieController by remember(mediaUri) { mutableStateOf<WebLottieController?>(null) }
    var webLottieTotalFrames by remember(mediaUri) { mutableFloatStateOf(0f) }
    var webLottieFrameRate by remember(mediaUri) { mutableFloatStateOf(30f) }
    var webLottieCurrentFrame by remember(mediaUri) { mutableFloatStateOf(0f) }
    val useWebLottie = mediaType == MediaType.LOTTIE && settings.lottieEngine != LottieEngine.NATIVE_ANDROID
    val lottieAudioEngine = remember { LottieAudioEngine(context.applicationContext) }
    var lottieTrackCount by remember(mediaUri) { mutableIntStateOf(0) }
    var hasExternalAudioAttached by remember(mediaUri) { mutableStateOf(false) }

    // Standard Media3 ExoPlayer state (for Video & Audio)
    val mediaPlayer = remember(mediaUri, mediaType) {
        if (mediaType != MediaType.LOTTIE) {
            val attrs = AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(if (mediaType == MediaType.AUDIO) C.AUDIO_CONTENT_TYPE_MUSIC else C.AUDIO_CONTENT_TYPE_MOVIE)
                .build()
            ExoPlayer.Builder(context)
                .setAudioAttributes(attrs, /* handleAudioFocus = */ true)
                .build()
                .apply {
                    setMediaItem(MediaItem.fromUri(mediaUri))
                    repeatMode = if (settings.autoLoopMedia) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
                    volume = if (isMuted) 0f else if (settings.rememberVolume) settings.savedVolume else 1f
                    prepare()
                    if (initialPositionMs > 2000L) seekTo(initialPositionMs)
                    playWhenReady = true
                }
        } else null
    }

    // Cleanup players on dispose
    DisposableEffect(mediaPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    val d = mediaPlayer?.duration ?: 0L
                    if (d > 0L && d != C.TIME_UNSET) durationMs = d
                    errorMessage = null
                } else if (playbackState == Player.STATE_ENDED && !isLooping) {
                    isPlaying = false
                    controlsVisible = true
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                if (mediaType != MediaType.LOTTIE) {
                    isPlaying = playing
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                errorMessage = "Unable to play this file (${error.errorCodeName})."
                isPlaying = false
                controlsVisible = true
            }
        }
        mediaPlayer?.addListener(listener)
        onDispose {
            val pos = mediaPlayer?.currentPosition ?: positionMs
            val dur = mediaPlayer?.duration?.takeIf { it > 0L && it != C.TIME_UNSET } ?: durationMs
            if (mediaType != MediaType.LOTTIE) {
                onProgressSave(pos, dur)
            }
            mediaPlayer?.removeListener(listener)
            mediaPlayer?.release()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (mediaType == MediaType.LOTTIE) {
                onProgressSave(positionMs, durationMs)
            }
            lottieAudioEngine.release()
        }
    }

    // Keep brightness applied to Window
    LaunchedEffect(brightness) {
        val activity = context as? Activity ?: return@LaunchedEffect
        val lp = activity.window.attributes
        lp.screenBrightness = brightness.coerceIn(0.05f, 1f)
        activity.window.attributes = lp
    }

    // Sync volume / mute / speed / loop to active engines
    LaunchedEffect(volume, isMuted) {
        val effective = if (isMuted) 0f else volume
        mediaPlayer?.volume = effective
        lottieAudioEngine.setMasterVolume(volume)
        lottieAudioEngine.setMuted(isMuted)
    }

    LaunchedEffect(playbackSpeed) {
        mediaPlayer?.playbackParameters = PlaybackParameters(playbackSpeed)
        lottieAudioEngine.setSpeed(playbackSpeed)
        webLottieController?.setSpeed(playbackSpeed)
    }

    LaunchedEffect(isLooping) {
        mediaPlayer?.repeatMode = if (isLooping) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        webLottieController?.setLoop(isLooping)
    }

    LaunchedEffect(fitMode) {
        webLottieController?.setFit(fitMode)
    }

    // Load Lottie file on IO dispatcher using streaming extractor
    LaunchedEffect(mediaUri, mediaType) {
        if (mediaType != MediaType.LOTTIE) return@LaunchedEffect
        isLottieLoading = true
        errorMessage = null
        try {
            val prepared = withContext(Dispatchers.IO) {
                val safeKey = mediaUri.toString().hashCode().toUInt().toString(16)
                val workDir = File(cacheRootDir, "job_$safeKey").apply {
                    if (exists()) deleteRecursively()
                    mkdirs()
                }
                val fileSize = MediaUtils.resolveFileSize(context, mediaUri)
                val lowerName = displayName.lowercase(Locale.US)
                val isZip = lowerName.endsWith(".lottie") || isUriZipArchive(context, mediaUri)

                val inputStream = if (mediaUri.scheme == "asset") {
                    context.assets.open(mediaUri.lastPathSegment ?: "sample_demo.json")
                } else {
                    context.contentResolver.openInputStream(mediaUri)
                        ?: error("Could not open input stream for $displayName")
                }

                inputStream.use { stream ->
                    if (isZip) {
                        DotLottieExtractor.extract(
                            inputStream = stream,
                            workDir = workDir,
                            totalInputBytes = fileSize,
                            fallbackName = displayName.substringBeforeLast('.'),
                            onProgress = { progress -> lottieProgressInfo = progress }
                        )
                    } else {
                        LottieStreamExtractor.extract(
                            inputStream = stream,
                            workDir = workDir,
                            totalInputBytes = fileSize,
                            fallbackName = displayName.substringBeforeLast('.'),
                            onProgress = { progress -> lottieProgressInfo = progress }
                        )
                    }
                }
            }

            preparedLottie = prepared
            val initDuration = prepared.durationMs.coerceAtLeast(1L)
            durationMs = initDuration
            webLottieTotalFrames = prepared.totalFrames
            webLottieFrameRate = prepared.frameRate
            if (initialPositionMs in 1 until initDuration) {
                positionMs = initialPositionMs
            } else {
                positionMs = 0L
            }

            if (settings.lottieEngine == LottieEngine.NATIVE_ANDROID) {
                lottieProgressInfo = LottieLoadProgress(
                    stage = "Building vector composition...",
                    bytesProcessed = prepared.totalInputBytes,
                    totalBytes = prepared.totalInputBytes,
                    audioTracksFound = prepared.audioTracks.size
                )

                val compResult = withContext(Dispatchers.IO) {
                    FileInputStream(prepared.slimJsonFile).use { fis ->
                        LottieCompositionFactory.fromJsonInputStreamSync(
                            fis,
                            "neumo_${prepared.slimJsonFile.absolutePath}_${prepared.slimJsonFile.lastModified()}"
                        )
                    }
                }

                val comp = compResult.value
                    ?: throw (compResult.exception ?: IllegalStateException("Invalid Lottie JSON structure"))

                lottieComposition = comp
                durationMs = comp.duration.toLong().coerceAtLeast(prepared.durationMs).coerceAtLeast(1L)
            } else {
                // Bodymovin WebView engine parses animation.json directly in V8 with full AE fidelity
                lottieComposition = null
            }

            // Load embedded Bodymovin audio tracks
            if (prepared.audioTracks.isNotEmpty()) {
                lottieAudioEngine.loadTracks(prepared.audioTracks)
                lottieAudioEngine.setMasterVolume(volume)
                lottieAudioEngine.setMuted(isMuted)
                lottieAudioEngine.setSpeed(playbackSpeed)
                lottieAudioEngine.seekTo(positionMs, isPlaying)
            }
            lottieTrackCount = lottieAudioEngine.trackCount
            isLottieLoading = false
        } catch (t: Throwable) {
            errorMessage = t.message ?: "Failed to load Lottie animation."
            isLottieLoading = false
            controlsVisible = true
        }
    }

    // Re-parse native composition if user switches engine to NATIVE_ANDROID while open
    LaunchedEffect(settings.lottieEngine, preparedLottie) {
        val prepared = preparedLottie ?: return@LaunchedEffect
        if (mediaType != MediaType.LOTTIE) return@LaunchedEffect
        if (settings.lottieEngine == LottieEngine.NATIVE_ANDROID && lottieComposition == null) {
            val compResult = withContext(Dispatchers.IO) {
                FileInputStream(prepared.slimJsonFile).use { fis ->
                    LottieCompositionFactory.fromJsonInputStreamSync(
                        fis,
                        "neumo_${prepared.slimJsonFile.absolutePath}_${prepared.slimJsonFile.lastModified()}"
                    )
                }
            }
            compResult.value?.let { comp ->
                lottieComposition = comp
                durationMs = comp.duration.toLong().coerceAtLeast(prepared.durationMs).coerceAtLeast(1L)
            }
        }
    }

    // Attach manually chosen external audio to Lottie
    LaunchedEffect(externalAudioUri) {
        val ext = externalAudioUri ?: return@LaunchedEffect
        if (mediaType == MediaType.LOTTIE) {
            lottieAudioEngine.attachExternalAudio(ext, positionMs, isPlaying)
            lottieAudioEngine.setMasterVolume(volume)
            lottieAudioEngine.setMuted(isMuted)
            lottieAudioEngine.setSpeed(playbackSpeed)
            lottieTrackCount = lottieAudioEngine.trackCount
            hasExternalAudioAttached = true
        }
    }

    // Poll Media3 position & buffered state
    LaunchedEffect(mediaPlayer, isScrubbing) {
        val p = mediaPlayer ?: return@LaunchedEffect
        while (true) {
            if (!isScrubbing) {
                positionMs = p.currentPosition.coerceAtLeast(0L)
                val d = p.duration
                if (d > 0L && d != C.TIME_UNSET) {
                    durationMs = d
                    bufferedFraction = (p.bufferedPosition.toFloat() / d.toFloat()).coerceIn(0f, 1f)
                }
            }
            delay(80L)
        }
    }

    // High-precision VSYNC master clock for Native Lottie + Audio synchronization
    LaunchedEffect(lottieComposition, useWebLottie, isPlaying, playbackSpeed, isLooping, isScrubbing, durationMs) {
        if (useWebLottie) return@LaunchedEffect
        val comp = lottieComposition ?: return@LaunchedEffect
        if (durationMs <= 0L) return@LaunchedEffect

        // Ensure view shows exact current frame even when paused
        lottieViewRef?.let { view ->
            if (view.composition != comp) view.setComposition(comp)
            view.progress = (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        }

        if (!isPlaying || isScrubbing) {
            lottieAudioEngine.pause()
            return@LaunchedEffect
        }

        lottieAudioEngine.syncAt(positionMs, true)
        var lastNanos = 0L

        while (isPlaying && !isScrubbing && !useWebLottie) {
            withFrameNanos { now ->
                if (lastNanos == 0L) {
                    lastNanos = now
                    return@withFrameNanos
                }
                val dtMs = ((now - lastNanos) / 1_000_000f) * playbackSpeed
                lastNanos = now

                // Lock animation clock to audio clock when audio is active for rock-solid sync
                val audioClock = lottieAudioEngine.currentPrimaryTimeMs()
                var nextPos = if (audioClock != null && kotlin.math.abs(audioClock - positionMs) < 350L) {
                    audioClock.toFloat()
                } else {
                    positionMs + dtMs
                }

                if (nextPos >= durationMs.toFloat()) {
                    if (isLooping) {
                        nextPos = 0f
                        positionMs = 0L
                        lottieAudioEngine.seekTo(0L, true)
                    } else {
                        nextPos = durationMs.toFloat()
                        positionMs = durationMs
                        isPlaying = false
                        controlsVisible = true
                        lottieAudioEngine.pause()
                    }
                } else {
                    positionMs = nextPos.toLong()
                    lottieAudioEngine.syncAt(positionMs, true)
                }

                lottieViewRef?.progress = (nextPos / durationMs.toFloat()).coerceIn(0f, 1f)
            }
        }
    }

    // Periodic audio clock sync for Bodymovin WebView Lottie engine
    LaunchedEffect(useWebLottie, preparedLottie, isPlaying, isScrubbing) {
        if (!useWebLottie || preparedLottie == null) return@LaunchedEffect
        if (!isPlaying || isScrubbing) {
            lottieAudioEngine.pause()
            return@LaunchedEffect
        }
        while (isPlaying && !isScrubbing && useWebLottie) {
            val audioClock = lottieAudioEngine.currentPrimaryTimeMs()
            if (audioClock != null) {
                webLottieController?.syncClock(audioClock)
                lottieAudioEngine.syncAt(audioClock, true)
            } else {
                lottieAudioEngine.syncAt(positionMs, true)
            }
            delay(250L)
        }
    }

    // Periodic auto-save for resume progress
    LaunchedEffect(positionMs / 5000L, durationMs) {
        if (durationMs > 0L && positionMs > 1000L) {
            onProgressSave(positionMs, durationMs)
        }
    }

    // Auto-hide controls after 3.5s during playback
    LaunchedEffect(controlsVisible, isPlaying, isScrubbing, lastInteractionToken, speedMenuOpen) {
        if (controlsVisible && isPlaying && !isScrubbing && !speedMenuOpen && !isLocked && errorMessage == null && !isLottieLoading) {
            delay(3500L)
            controlsVisible = false
        }
    }

    // Clear skip feedback pill after short pause
    LaunchedEffect(skipFeedbackToken) {
        if (skipFeedbackToken > 0) {
            delay(750L)
            skipFeedbackSide = 0
            skipFeedbackTotalSec = 0
        }
    }

    // Clear swipe HUD pill after short pause
    LaunchedEffect(hudToken) {
        if (hudToken > 0) {
            delay(850L)
            hudMode = 0
        }
    }

    fun seekToMs(targetMs: Long) {
        val clamped = targetMs.coerceIn(0L, durationMs.coerceAtLeast(0L))
        positionMs = clamped
        if (mediaType == MediaType.LOTTIE) {
            if (useWebLottie) {
                webLottieController?.seekToMs(clamped, isPlaying)
            } else {
                lottieViewRef?.progress = if (durationMs > 0L) (clamped.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
            }
            lottieAudioEngine.seekTo(clamped, isPlaying)
        } else {
            mediaPlayer?.seekTo(clamped)
        }
        lastInteractionToken++
    }

    fun skipBySeconds(deltaSeconds: Int) {
        val side = if (deltaSeconds < 0) -1 else 1
        if (skipFeedbackSide == side) {
            skipFeedbackTotalSec += kotlin.math.abs(deltaSeconds)
        } else {
            skipFeedbackSide = side
            skipFeedbackTotalSec = kotlin.math.abs(deltaSeconds)
        }
        skipFeedbackToken++
        seekToMs(positionMs + deltaSeconds * 1000L)
    }

    fun togglePlayPause() {
        val next = !isPlaying
        if (next && durationMs > 0L && positionMs >= durationMs - 100L) {
            seekToMs(0L)
        }
        isPlaying = next
        if (mediaType != MediaType.LOTTIE) {
            mediaPlayer?.playWhenReady = next
        } else {
            if (useWebLottie) {
                if (next) webLottieController?.play() else webLottieController?.pause()
            }
            if (next) lottieAudioEngine.seekTo(positionMs, true) else lottieAudioEngine.pause()
        }
        lastInteractionToken++
    }

    fun setVolumeValue(newVol: Float) {
        val v = newVol.coerceIn(0f, 1f)
        volume = v
        if (v > 0f && isMuted) isMuted = false
        onVolumeChanged(v)
    }

    val density = LocalDensity.current
    val playerBackground = if (palette.isDark) Color(0xFF0E1015) else Color(0xFF1A1E26)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(playerBackground)
    ) {
        // ───────────────────────── Media / Lottie Stage ─────────────────────────
        when {
            mediaType == MediaType.LOTTIE && useWebLottie && preparedLottie != null -> {
                val prepared = preparedLottie!!
                val webRenderer = if (settings.lottieEngine == LottieEngine.BODYMOVIN_CANVAS) "canvas" else "svg"
                WebLottiePlayerView(
                    prepared = prepared,
                    renderer = webRenderer,
                    fitMode = fitMode,
                    initialPositionMs = positionMs,
                    initialPlaying = isPlaying,
                    initialSpeed = playbackSpeed,
                    initialLoop = isLooping,
                    onControllerReady = { controller ->
                        webLottieController = controller
                    },
                    onAnimationReady = { durMs, totalFrames, fps ->
                        if (durMs > 0L) durationMs = durMs
                        if (totalFrames > 0f) webLottieTotalFrames = totalFrames
                        if (fps > 0f) webLottieFrameRate = fps
                        if (isPlaying && lottieAudioEngine.hasAudio) {
                            lottieAudioEngine.seekTo(positionMs, true)
                        }
                    },
                    onProgress = { posMs, frame ->
                        if (!isScrubbing) {
                            positionMs = posMs.coerceIn(0L, durationMs.coerceAtLeast(1L))
                            webLottieCurrentFrame = frame
                        }
                    },
                    onComplete = {
                        if (!isLooping) {
                            isPlaying = false
                            controlsVisible = true
                            lottieAudioEngine.pause()
                        }
                    },
                    onError = { msg ->
                        errorMessage = msg
                        isPlaying = false
                        controlsVisible = true
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            mediaType == MediaType.LOTTIE && lottieComposition != null -> {
                val scaleType = when (fitMode) {
                    FitMode.FIT -> ImageView.ScaleType.FIT_CENTER
                    FitMode.FILL -> ImageView.ScaleType.CENTER_CROP
                    FitMode.STRETCH -> ImageView.ScaleType.FIT_XY
                }
                val renderMode = when (settings.lottieRenderMode) {
                    LottieRenderMode.AUTO -> RenderMode.AUTOMATIC
                    LottieRenderMode.HARDWARE -> RenderMode.HARDWARE
                    LottieRenderMode.SOFTWARE -> RenderMode.SOFTWARE
                }
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        LottieAnimationView(ctx).apply {
                            layoutParams = FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            // Critical for rendering Subtract/Intersect/Add vector shapes & overflowing layers
                            enableMergePathsForKitKatAndAbove(true)
                            setClipToCompositionBounds(false)
                            setSafeMode(false)
                            setRenderMode(renderMode)
                            this.scaleType = scaleType
                            setFontAssetDelegate(object : FontAssetDelegate() {
                                override fun fetchFont(fontFamily: String?): Typeface {
                                    return resolveSystemTypeface(fontFamily, null)
                                }

                                override fun fetchFont(
                                    fontFamily: String?,
                                    fontStyle: String?,
                                    fontName: String?
                                ): Typeface {
                                    return resolveSystemTypeface(fontFamily ?: fontName, fontStyle)
                                }
                            })
                            setImageAssetDelegate { asset ->
                                decodeLottieImageAsset(asset.fileName, asset.dirName, preparedLottie?.imageDir)
                            }
                            lottieComposition?.let { comp ->
                                setComposition(comp)
                                progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
                            }
                            lottieViewRef = this
                        }
                    },
                    update = { view ->
                        view.scaleType = scaleType
                        view.setRenderMode(renderMode)
                        val comp = lottieComposition
                        if (comp != null && view.composition != comp) {
                            view.setComposition(comp)
                        }
                        if (!isPlaying || isScrubbing) {
                            view.progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
                        }
                        lottieViewRef = view
                    }
                )
            }

            mediaType == MediaType.VIDEO && mediaPlayer != null -> {
                val resizeMode = when (fitMode) {
                    FitMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                    FitMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    FitMode.STRETCH -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                }
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = false
                            this.player = mediaPlayer
                            this.resizeMode = resizeMode
                            layoutParams = FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        }
                    },
                    update = { view ->
                        view.player = mediaPlayer
                        view.resizeMode = resizeMode
                    }
                )
            }

            mediaType == MediaType.AUDIO -> {
                AudioVisualizerStage(
                    title = displayName,
                    isPlaying = isPlaying
                )
            }
        }

        // ───────────────────────── Gesture Layer ─────────────────────────
        if (!isLottieLoading && errorMessage == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(isLocked, settings.skipSeconds) {
                        detectTapGestures(
                            onTap = {
                                controlsVisible = !controlsVisible
                                lastInteractionToken++
                            },
                            onDoubleTap = { offset ->
                                if (isLocked) {
                                    controlsVisible = true
                                    return@detectTapGestures
                                }
                                val isLeft = offset.x < size.width / 2f
                                skipBySeconds(if (isLeft) -settings.skipSeconds else settings.skipSeconds)
                            }
                        )
                    }
                    .pointerInput(isLocked) {
                        if (isLocked) return@pointerInput
                        var dragSide = 0 // -1 left brightness, +1 right volume
                        detectVerticalDragGestures(
                            onDragStart = { start ->
                                dragSide = if (start.x < size.width / 2f) -1 else 1
                            },
                            onDragEnd = { dragSide = 0 },
                            onDragCancel = { dragSide = 0 },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                val delta = (-dragAmount / with(density) { 260.dp.toPx() })
                                if (dragSide < 0) {
                                    brightness = (brightness + delta).coerceIn(0.05f, 1f)
                                    hudMode = 1
                                    hudToken++
                                } else if (dragSide > 0) {
                                    setVolumeValue(volume + delta)
                                    hudMode = 2
                                    hudToken++
                                }
                            }
                        )
                    }
            )
        }

        // ───────────────────────── Double-Tap Skip Ripple Badge ─────────────────────────
        AnimatedVisibility(
            visible = skipFeedbackSide != 0,
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(240)),
            modifier = Modifier
                .align(if (skipFeedbackSide < 0) Alignment.CenterStart else Alignment.CenterEnd)
                .padding(horizontal = 36.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .clip(CircleShape)
                    .background(palette.playerOverlay)
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = if (skipFeedbackSide < 0) Icons.Rounded.FastRewind else Icons.Rounded.FastForward,
                        contentDescription = null,
                        tint = if (skipFeedbackSide < 0) palette.accentSecondary else palette.accent,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (skipFeedbackSide < 0) "-${skipFeedbackTotalSec}s" else "+${skipFeedbackTotalSec}s",
                        color = palette.onBackground,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // ───────────────────────── Brightness / Volume Swipe HUD ─────────────────────────
        AnimatedVisibility(
            visible = hudMode != 0,
            enter = fadeIn(tween(100)),
            exit = fadeOut(tween(220)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            val fraction = if (hudMode == 1) brightness else if (isMuted) 0f else volume
            val hudIcon = if (hudMode == 1) {
                Icons.Rounded.BrightnessMedium
            } else {
                when {
                    isMuted || volume <= 0.01f -> Icons.AutoMirrored.Rounded.VolumeOff
                    volume < 0.5f -> Icons.AutoMirrored.Rounded.VolumeDown
                    else -> Icons.AutoMirrored.Rounded.VolumeUp
                }
            }
            val hudAccent = if (hudMode == 1) Color(0xFFFFCA62) else palette.accent

            NeumoCard(
                cornerRadius = 26.dp,
                surfaceColor = palette.playerOverlay,
                elevation = 10.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = hudIcon,
                        contentDescription = null,
                        tint = hudAccent,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .width(120.dp)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(palette.surfaceInset)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(4.dp))
                                .background(hudAccent)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "${(fraction * 100f).roundToInt()}%",
                        color = palette.onBackground,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.width(38.dp)
                    )
                }
            }
        }

        // ───────────────────────── Loading Overlay (Big Lottie Files) ─────────────────────────
        if (isLottieLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.background.copy(alpha = 0.94f)),
                contentAlignment = Alignment.Center
            ) {
                NeumoCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp),
                    cornerRadius = 28.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(
                            color = palette.accent,
                            trackColor = palette.surfaceInset,
                            strokeWidth = 4.dp,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(Modifier.height(18.dp))
                        Text(
                            text = lottieProgressInfo?.stage ?: "Loading Lottie...",
                            color = palette.onBackground,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = displayName,
                            color = palette.onSurfaceMuted,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val info = lottieProgressInfo
                        if (info != null && info.totalBytes > 0L) {
                            Spacer(Modifier.height(14.dp))
                            LinearProgressIndicator(
                                progress = { (info.bytesProcessed.toFloat() / info.totalBytes.toFloat()).coerceIn(0f, 1f) },
                                color = palette.accentSecondary,
                                trackColor = palette.surfaceInset,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "${MediaUtils.formatBytes(info.bytesProcessed)} / ${MediaUtils.formatBytes(info.totalBytes)}" +
                                    if (info.audioTracksFound > 0) " · ${info.audioTracksFound} audio" else "",
                                color = palette.onSurfaceMuted,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }

        // ───────────────────────── Error Overlay ─────────────────────────
        if (errorMessage != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.background.copy(alpha = 0.95f)),
                contentAlignment = Alignment.Center
            ) {
                NeumoCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp),
                    cornerRadius = 28.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = palette.danger,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Playback Error",
                            color = palette.onBackground,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = errorMessage ?: "Unknown error",
                            color = palette.onSurfaceMuted,
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.height(20.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            NeumoPillButton(text = "Back", onClick = onBack)
                            NeumoPillButton(
                                text = "Open Another",
                                primary = true,
                                onClick = onOpenAnotherFile
                            )
                        }
                    }
                }
            }
        }

        // ───────────────────────── Controls Overlay ─────────────────────────
        if (!isLottieLoading && errorMessage == null) {
            // Subtle top & bottom scrim for legibility
            AnimatedVisibility(
                visible = controlsVisible && !isLocked,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(240)),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .align(Alignment.TopCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0xAA000000), Color.Transparent)
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color(0xBB000000))
                                )
                            )
                    )
                }
            }

            // Lock pill when locked (cutout-safe!)
            AnimatedVisibility(
                visible = controlsVisible && isLocked,
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(200)),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .windowInsetsPadding(WindowInsets.displayCutout.union(WindowInsets.statusBars))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                NeumoPillButton(
                    text = "Unlock",
                    icon = Icons.Rounded.LockOpen,
                    primary = true,
                    showShadow = false,
                    onClick = {
                        isLocked = false
                        lastInteractionToken++
                    }
                )
            }

            // Compact, Cutout-Safe Top Bar (never overlaps selfie camera)
            AnimatedVisibility(
                visible = controlsVisible && !isLocked,
                enter = fadeIn(tween(180)) + slideInVertically { -it / 2 },
                exit = fadeOut(tween(200)) + slideOutVertically { -it / 2 },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.displayCutout.union(WindowInsets.statusBars))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NeumoIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                        size = 38.dp,
                        iconSize = 20.dp,
                        showShadow = false,
                        surfaceColor = Color(0x99161A22),
                        tint = Color.White
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName,
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            NeumoBadge(
                                text = MediaUtils.extensionBadge(displayName, mediaType),
                                accentColor = if (mediaType == MediaType.LOTTIE) palette.accentSecondary else palette.accent
                            )
                            if (mediaType == MediaType.LOTTIE && lottieTrackCount > 0) {
                                NeumoBadge(
                                    text = if (hasExternalAudioAttached) "EXT AUDIO" else "$lottieTrackCount AUDIO",
                                    accentColor = palette.success
                                )
                            } else if (mediaType == MediaType.LOTTIE) {
                                NeumoBadge(
                                    text = "SILENT",
                                    accentColor = palette.onSurfaceMuted
                                )
                            }
                            if (mediaType == MediaType.LOTTIE) {
                                NeumoBadge(
                                    text = when (settings.lottieEngine) {
                                        LottieEngine.BODYMOVIN_SVG -> "SVG"
                                        LottieEngine.BODYMOVIN_CANVAS -> "CANVAS"
                                        LottieEngine.NATIVE_ANDROID -> "NATIVE"
                                    },
                                    accentColor = Color(0xFFA78BFA)
                                )
                            }
                        }
                    }

                    // Attach external audio button for Lottie JSONs with separate audio
                    if (mediaType == MediaType.LOTTIE) {
                        Spacer(Modifier.width(6.dp))
                        NeumoIconButton(
                            icon = Icons.Rounded.AudioFile,
                            contentDescription = "Attach external audio",
                            onClick = {
                                lastInteractionToken++
                                onPickExternalAudio()
                            },
                            size = 38.dp,
                            iconSize = 19.dp,
                            active = hasExternalAudioAttached,
                            showShadow = false,
                            surfaceColor = Color(0x99161A22),
                            tint = if (hasExternalAudioAttached) palette.accent else Color.White
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    NeumoIconButton(
                        icon = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        onClick = {
                            lastInteractionToken++
                            onOpenSettings()
                        },
                        size = 38.dp,
                        iconSize = 19.dp,
                        showShadow = false,
                        surfaceColor = Color(0x99161A22),
                        tint = Color.White
                    )
                }
            }

            // Center Playback Transport — pixel-perfectly aligned & shadow-free!
            AnimatedVisibility(
                visible = controlsVisible && !isLocked,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(200)),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(26.dp)
                ) {
                    // Rewind button with label positioned BELOW the centered button
                    Box(
                        modifier = Modifier.width(64.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Spacer(Modifier.height(18.dp))
                            NeumoIconButton(
                                icon = Icons.Rounded.FastRewind,
                                contentDescription = "Rewind ${settings.skipSeconds}s",
                                onClick = { skipBySeconds(-settings.skipSeconds) },
                                size = 56.dp,
                                iconSize = 28.dp,
                                showShadow = false,
                                surfaceColor = Color(0x99161A22),
                                tint = Color.White
                            )
                            Box(
                                modifier = Modifier.height(18.dp),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                Text(
                                    text = "-${settings.skipSeconds}s",
                                    color = Color.White.copy(alpha = 0.88f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Primary Play / Pause button — exact same vertical center as Rewind & Forward
                    Box(
                        modifier = Modifier.width(76.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Spacer(Modifier.height(18.dp))
                            NeumoIconButton(
                                icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                onClick = { togglePlayPause() },
                                size = 72.dp,
                                iconSize = 38.dp,
                                primary = true,
                                showShadow = false
                            )
                            Spacer(Modifier.height(18.dp))
                        }
                    }

                    // Forward button with label positioned BELOW the centered button
                    Box(
                        modifier = Modifier.width(64.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Spacer(Modifier.height(18.dp))
                            NeumoIconButton(
                                icon = Icons.Rounded.FastForward,
                                contentDescription = "Forward ${settings.skipSeconds}s",
                                onClick = { skipBySeconds(settings.skipSeconds) },
                                size = 56.dp,
                                iconSize = 28.dp,
                                showShadow = false,
                                surfaceColor = Color(0x99161A22),
                                tint = Color.White
                            )
                            Box(
                                modifier = Modifier.height(18.dp),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                Text(
                                    text = "+${settings.skipSeconds}s",
                                    color = Color.White.copy(alpha = 0.88f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // Compact Shadow-Free Bottom Dock
            AnimatedVisibility(
                visible = controlsVisible && !isLocked,
                enter = fadeIn(tween(180)) + slideInVertically { it / 2 },
                exit = fadeOut(tween(200)) + slideOutVertically { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                NeumoCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.displayCutout))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    cornerRadius = 24.dp,
                    showShadow = false,
                    surfaceColor = palette.playerOverlay
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        // Time + Optional Lottie Frame Counter
                        val shownPosMs = if (isScrubbing) (scrubFraction * durationMs).toLong() else positionMs
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = MediaUtils.formatTimeMs(shownPosMs),
                                color = palette.onBackground,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )

                            if (mediaType == MediaType.LOTTIE && settings.showFrameCounter) {
                                val comp = lottieComposition
                                if (useWebLottie && webLottieTotalFrames > 0f) {
                                    val curF = if (isScrubbing) {
                                        (scrubFraction * webLottieTotalFrames).roundToInt()
                                    } else {
                                        webLottieCurrentFrame.roundToInt()
                                    }
                                    Text(
                                        text = "Frame $curF / ${webLottieTotalFrames.roundToInt()} · ${webLottieFrameRate.roundToInt()} FPS",
                                        color = palette.accentSecondary,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                } else if (comp != null && durationMs > 0L) {
                                    val prog = (shownPosMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                                    val curFrame = (comp.startFrame + prog * (comp.endFrame - comp.startFrame)).roundToInt()
                                    val endFrame = comp.endFrame.roundToInt()
                                    Text(
                                        text = "Frame $curFrame / $endFrame · ${comp.frameRate.roundToInt()} FPS",
                                        color = palette.accentSecondary,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            } else if (isScrubbing) {
                                Text(
                                    text = "Seeking...",
                                    color = palette.accent,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Text(
                                text = MediaUtils.formatTimeMs(durationMs),
                                color = palette.onSurfaceMuted,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        // Seekbar
                        val sliderFraction = when {
                            isScrubbing -> scrubFraction
                            durationMs > 0L -> (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                            else -> 0f
                        }
                        NeumoSlider(
                            value = sliderFraction,
                            bufferedValue = if (mediaType == MediaType.LOTTIE) 1f else bufferedFraction,
                            trackHeight = 6.dp,
                            thumbRadius = 8.dp,
                            modifier = Modifier.height(28.dp),
                            onValueChangeStart = {
                                isScrubbing = true
                                scrubFraction = sliderFraction
                                lastInteractionToken++
                            },
                            onValueChange = { f ->
                                scrubFraction = f
                                lastInteractionToken++
                            },
                            onValueChangeFinished = {
                                val target = (scrubFraction * durationMs).toLong()
                                isScrubbing = false
                                seekToMs(target)
                            }
                        )

                        Spacer(Modifier.height(4.dp))

                        // Bottom Controls Row: Volume Slider + Speed + Loop + Fit + Rotate + Lock
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Inline Volume Control
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .neumorphicInset(palette, cornerRadius = 16.dp)
                                    .padding(horizontal = 8.dp, vertical = 1.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = when {
                                        isMuted || volume <= 0.01f -> Icons.AutoMirrored.Rounded.VolumeOff
                                        volume < 0.5f -> Icons.AutoMirrored.Rounded.VolumeDown
                                        else -> Icons.AutoMirrored.Rounded.VolumeUp
                                    },
                                    contentDescription = "Mute toggle",
                                    tint = if (isMuted) palette.danger else palette.accent,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            isMuted = !isMuted
                                            lastInteractionToken++
                                        }
                                )
                                Spacer(Modifier.width(4.dp))
                                NeumoSlider(
                                    value = if (isMuted) 0f else volume,
                                    onValueChange = { v ->
                                        setVolumeValue(v)
                                        lastInteractionToken++
                                    },
                                    trackHeight = 5.dp,
                                    thumbRadius = 6.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(26.dp)
                                )
                            }

                            Spacer(Modifier.width(8.dp))

                            // Speed Selector
                            Box {
                                val speedLabel = if (playbackSpeed == playbackSpeed.toInt().toFloat()) {
                                    "${playbackSpeed.toInt()}x"
                                } else {
                                    "${playbackSpeed}x"
                                }
                                NeumoPillButton(
                                    text = speedLabel,
                                    onClick = {
                                        speedMenuOpen = true
                                        lastInteractionToken++
                                    },
                                    active = playbackSpeed != 1f,
                                    showShadow = false,
                                    cornerRadius = 14.dp
                                )
                                DropdownMenu(
                                    expanded = speedMenuOpen,
                                    onDismissRequest = { speedMenuOpen = false },
                                    modifier = Modifier.background(palette.surfaceElevated)
                                ) {
                                    SPEED_OPTIONS.forEach { sp ->
                                        val label = if (sp == sp.toInt().toFloat()) "${sp.toInt()}.0x" else "${sp}x"
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = label,
                                                    color = if (sp == playbackSpeed) palette.accent else palette.onBackground,
                                                    fontWeight = if (sp == playbackSpeed) FontWeight.Bold else FontWeight.Normal
                                                )
                                            },
                                            onClick = {
                                                playbackSpeed = sp
                                                speedMenuOpen = false
                                                lastInteractionToken++
                                            }
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.width(6.dp))

                            // Loop Toggle
                            NeumoIconButton(
                                icon = Icons.Rounded.Loop,
                                contentDescription = "Toggle loop",
                                onClick = {
                                    isLooping = !isLooping
                                    lastInteractionToken++
                                },
                                active = isLooping,
                                showShadow = false,
                                size = 34.dp,
                                iconSize = 18.dp,
                                surfaceColor = Color(0x66161A22)
                            )

                            if (mediaType != MediaType.AUDIO) {
                                Spacer(Modifier.width(6.dp))
                                NeumoIconButton(
                                    icon = Icons.Rounded.AspectRatio,
                                    contentDescription = "Cycle fit mode",
                                    onClick = {
                                        val modes = FitMode.entries
                                        fitMode = modes[(modes.indexOf(fitMode) + 1) % modes.size]
                                        lastInteractionToken++
                                    },
                                    active = fitMode != FitMode.FIT,
                                    showShadow = false,
                                    size = 34.dp,
                                    iconSize = 18.dp,
                                    surfaceColor = Color(0x66161A22)
                                )
                            }

                            Spacer(Modifier.width(6.dp))
                            NeumoIconButton(
                                icon = Icons.Rounded.ScreenRotation,
                                contentDescription = "Rotate screen",
                                onClick = {
                                    onToggleOrientation()
                                    lastInteractionToken++
                                },
                                showShadow = false,
                                size = 34.dp,
                                iconSize = 18.dp,
                                surfaceColor = Color(0x66161A22)
                            )

                            Spacer(Modifier.width(6.dp))
                            NeumoIconButton(
                                icon = Icons.Rounded.Lock,
                                contentDescription = "Lock controls",
                                onClick = {
                                    isLocked = true
                                    controlsVisible = true
                                },
                                showShadow = false,
                                size = 34.dp,
                                iconSize = 18.dp,
                                surfaceColor = Color(0x66161A22)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioVisualizerStage(
    title: String,
    isPlaying: Boolean
) {
    val palette = NeumoTheme.colors
    val infinite = rememberInfiniteTransition(label = "vinyl")
    val angle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "disc_angle"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400),
            repeatMode = RepeatMode.Reverse
        ),
        label = "disc_pulse"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF282F40), Color(0xFF14171F))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier.size(220.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val baseR = size.minDimension * 0.42f * (if (isPlaying) pulse else 0.94f)
                    drawCircle(
                        color = palette.accent.copy(alpha = 0.14f),
                        radius = baseR * 1.15f,
                        center = center
                    )
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(palette.accent, palette.accentSecondary, Color(0xFFA78BFA), palette.accent)
                        ),
                        radius = baseR,
                        center = center,
                        style = Stroke(width = 6f, cap = StrokeCap.Round)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(144.dp)
                        .rotate(if (isPlaying) angle else 0f)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF222834), Color(0xFF181C24))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = palette.accentSecondary,
                        modifier = Modifier.size(56.dp)
                    )
                }
            }
            Spacer(Modifier.height(22.dp))
            Text(
                text = title,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 36.dp)
            )
        }
    }
}

private fun isUriZipArchive(context: Context, uri: Uri): Boolean {
    if (uri.scheme == "asset") return false
    return runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val header = ByteArray(4)
            val read = stream.read(header)
            read >= 2 && header[0] == 0x50.toByte() && header[1] == 0x4B.toByte()
        } ?: false
    }.getOrDefault(false)
}

private fun resolveSystemTypeface(fontFamily: String?, fontStyle: String?): Typeface {
    val styleLower = (fontStyle ?: "").lowercase(Locale.US)
    val familyLower = (fontFamily ?: "").lowercase(Locale.US)
    val isBold = styleLower.contains("bold") || styleLower.contains("black") || styleLower.contains("heavy") ||
        familyLower.contains("bold")
    val isItalic = styleLower.contains("italic") || styleLower.contains("oblique")
    val styleInt = when {
        isBold && isItalic -> Typeface.BOLD_ITALIC
        isBold -> Typeface.BOLD
        isItalic -> Typeface.ITALIC
        else -> Typeface.NORMAL
    }
    val base = when {
        familyLower.contains("serif") && !familyLower.contains("sans") -> Typeface.SERIF
        familyLower.contains("mono") || familyLower.contains("courier") -> Typeface.MONOSPACE
        else -> Typeface.SANS_SERIF
    }
    return Typeface.create(base, styleInt)
}

private fun decodeLottieImageAsset(
    fileName: String?,
    dirName: String?,
    imageDir: File?
): Bitmap? {
    if (fileName.isNullOrBlank()) return null

    // Embedded base64 data URI (handles whitespace & escaped slashes safely)
    if (fileName.startsWith("data:") && fileName.contains("base64,")) {
        return runCatching {
            val payload = fileName.substringAfter("base64,")
                .replace("\\s".toRegex(), "")
            val bytes = Base64.decode(payload, Base64.DEFAULT)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
            var sample = 1
            while (maxDim / sample > 4096) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        }.getOrNull()
    }

    // Sidecar unpacked image directory (e.g. from .lottie archives)
    if (imageDir != null && imageDir.exists()) {
        val candidates = listOfNotNull(
            dirName?.takeIf { it.isNotBlank() }?.let { File(File(imageDir, it), fileName) },
            File(imageDir, fileName),
            File(imageDir, fileName.substringAfterLast('/'))
        )
        val match = candidates.firstOrNull { it.exists() && it.isFile }
        if (match != null) {
            return runCatching { BitmapFactory.decodeFile(match.absolutePath) }.getOrNull()
        }
    }

    return null
}
