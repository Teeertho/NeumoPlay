package com.tirth.neumoplay.lottie

import android.content.Context
import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.tirth.neumoplay.model.LottieAudioTrack
import kotlin.math.abs

/**
 * Multi-track Media3 audio engine synchronized to a Lottie composition timeline.
 *
 * Supports:
 * - Multiple overlapping Bodymovin `ty: 6` audio layers with `st`, `ip`, `op`, `sr`, and `au.lv` dB keyframes.
 * - Manually attached external audio files (`content://` or `file://` URI).
 * - Speed changes, mute/master volume, exact seeking, and drift-free sync.
 */
class LottieAudioEngine(private val context: Context) {

    private data class TrackSlot(
        val track: LottieAudioTrack?,
        val externalUri: Uri?,
        val player: ExoPlayer,
        var isActive: Boolean = false,
        var isExternal: Boolean = false
    )

    private val slots = mutableListOf<TrackSlot>()
    private var masterVolume: Float = 1f
    private var isMuted: Boolean = false
    private var playbackSpeed: Float = 1f

    val trackCount: Int get() = slots.size
    val hasAudio: Boolean get() = slots.isNotEmpty()
    val hasExternalAudio: Boolean get() = slots.any { it.isExternal }

    private fun buildExoPlayer(): ExoPlayer {
        val attrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()
        return ExoPlayer.Builder(context)
            .setAudioAttributes(attrs, /* handleAudioFocus = */ false)
            .build()
            .apply {
                repeatMode = Player.REPEAT_MODE_OFF
                playWhenReady = false
                playbackParameters = PlaybackParameters(playbackSpeed)
                volume = if (isMuted) 0f else masterVolume
            }
    }

    fun loadTracks(tracks: List<LottieAudioTrack>) {
        release()
        tracks.forEach { track ->
            if (!track.file.exists() || track.file.length() == 0L) return@forEach
            val player = buildExoPlayer().apply {
                setMediaItem(MediaItem.fromUri(Uri.fromFile(track.file)))
                prepare()
            }
            slots.add(TrackSlot(track = track, externalUri = null, player = player, isExternal = false))
        }
    }

    fun attachExternalAudio(uri: Uri, currentPositionMs: Long, isPlaying: Boolean) {
        // Remove previous external override (keep embedded if none, or replace all with external)
        val oldExternal = slots.filter { it.isExternal }
        oldExternal.forEach { it.player.release() }
        slots.removeAll(oldExternal)

        // Mute embedded tracks if user explicitly attaches external audio? Keep clean: replace slots.
        slots.forEach { it.player.release() }
        slots.clear()

        val player = buildExoPlayer().apply {
            setMediaItem(MediaItem.fromUri(uri))
            prepare()
            seekTo(currentPositionMs.coerceAtLeast(0L))
            playWhenReady = isPlaying
        }
        slots.add(
            TrackSlot(
                track = null,
                externalUri = uri,
                player = player,
                isActive = isPlaying,
                isExternal = true
            )
        )
    }

    fun setMasterVolume(volume: Float) {
        masterVolume = volume.coerceIn(0f, 1f)
        updateVolumesAt(currentPrimaryTimeMs() ?: 0L)
    }

    fun setMuted(muted: Boolean) {
        isMuted = muted
        updateVolumesAt(currentPrimaryTimeMs() ?: 0L)
    }

    fun setSpeed(speed: Float) {
        playbackSpeed = speed.coerceIn(0.25f, 4f)
        slots.forEach { slot ->
            val stretchFactor = slot.track?.stretch?.takeIf { it > 0.01f } ?: 1f
            val effectiveSpeed = (playbackSpeed / stretchFactor).coerceIn(0.25f, 4f)
            slot.player.playbackParameters = PlaybackParameters(effectiveSpeed)
        }
    }

    fun seekTo(positionMs: Long, isPlaying: Boolean) {
        val target = positionMs.coerceAtLeast(0L)
        slots.forEach { slot ->
            val track = slot.track
            if (track == null) {
                slot.player.seekTo(target)
                slot.player.playWhenReady = isPlaying
                slot.isActive = isPlaying
            } else {
                val withinWindow = target >= track.inPointMs && target < track.outPointMs
                if (withinWindow) {
                    val stretch = track.stretch.takeIf { it > 0.01f } ?: 1f
                    val audioPos = ((target - track.startTimeMs) / stretch).toLong().coerceAtLeast(0L)
                    slot.player.seekTo(audioPos)
                    slot.player.volume = computeSlotVolume(slot, target)
                    slot.player.playWhenReady = isPlaying
                    slot.isActive = isPlaying
                } else {
                    slot.player.playWhenReady = false
                    slot.isActive = false
                }
            }
        }
    }

    fun pause() {
        slots.forEach { slot ->
            slot.player.playWhenReady = false
            slot.isActive = false
        }
    }

    fun syncAt(positionMs: Long, isPlaying: Boolean) {
        val target = positionMs.coerceAtLeast(0L)
        slots.forEach { slot ->
            val track = slot.track
            val expectedPosMs: Long
            val inWindow: Boolean

            if (track == null) {
                expectedPosMs = target
                inWindow = true
            } else {
                inWindow = target >= track.inPointMs && target < track.outPointMs
                val stretch = track.stretch.takeIf { it > 0.01f } ?: 1f
                expectedPosMs = ((target - track.startTimeMs) / stretch).toLong().coerceAtLeast(0L)
            }

            if (inWindow && isPlaying) {
                val dur = slot.player.duration
                val pastEnd = dur > 0L && dur != C.TIME_UNSET && expectedPosMs >= dur
                if (!pastEnd) {
                    slot.player.volume = computeSlotVolume(slot, target)
                    if (!slot.isActive || !slot.player.playWhenReady) {
                        slot.player.seekTo(expectedPosMs)
                        slot.player.playWhenReady = true
                        slot.isActive = true
                    } else if (slot.player.playbackState == Player.STATE_READY) {
                        val drift = abs(slot.player.currentPosition - expectedPosMs)
                        if (drift > DRIFT_TOLERANCE_MS) {
                            slot.player.seekTo(expectedPosMs)
                        }
                    }
                } else if (slot.isActive) {
                    slot.player.playWhenReady = false
                    slot.isActive = false
                }
            } else if (slot.isActive || slot.player.playWhenReady) {
                slot.player.playWhenReady = false
                slot.isActive = false
            }
        }
    }

    /**
     * Returns the authoritative audio clock time (ms) mapped onto the Lottie timeline when
     * an active primary track is playing and ready. Used to keep Lottie animation frame-locked
     * to audio even when complex vector frames take longer than 16ms to draw.
     */
    fun currentPrimaryTimeMs(): Long? {
        val primary = slots.firstOrNull {
            it.isActive &&
                it.player.playbackState == Player.STATE_READY &&
                it.player.isPlaying
        } ?: return null

        val track = primary.track
        return if (track == null) {
            primary.player.currentPosition.coerceAtLeast(0L)
        } else {
            val stretch = track.stretch.takeIf { it > 0.01f } ?: 1f
            (track.startTimeMs + (primary.player.currentPosition * stretch).toLong()).coerceAtLeast(0L)
        }
    }

    private fun updateVolumesAt(positionMs: Long) {
        slots.forEach { slot ->
            slot.player.volume = computeSlotVolume(slot, positionMs)
        }
    }

    private fun computeSlotVolume(slot: TrackSlot, positionMs: Long): Float {
        if (isMuted) return 0f
        val gain = slot.track?.let { LottieStreamExtractor.evaluateTrackGain(it, positionMs) } ?: 1f
        return (masterVolume * gain).coerceIn(0f, 1f)
    }

    fun release() {
        slots.forEach { slot ->
            runCatching { slot.player.release() }
        }
        slots.clear()
    }

    companion object {
        private const val DRIFT_TOLERANCE_MS = 110L
    }
}
