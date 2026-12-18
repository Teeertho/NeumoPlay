package com.tirth.neumoplay.lottie

import com.tirth.neumoplay.model.LottieAudioTrack
import com.tirth.neumoplay.model.LottieLoadProgress
import com.tirth.neumoplay.model.PreparedLottie
import com.tirth.neumoplay.model.VolumeKeyframe
import java.io.BufferedOutputStream
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.Base64
import java.util.Locale
import kotlin.math.pow

/**
 * Memory-safe, single-pass streaming extractor for large Bodymovin / After Effects Lottie JSON files.
 *
 * - Writes a slim animation JSON file with huge `data:audio/...;base64,...` payloads stripped out
 *   so Lottie-Android parses quickly without OOMs even on 100MB+ video-length Lottie files.
 * - Streams embedded audio payloads directly to disk chunk-by-chunk as real media files.
 * - Collects all `ty: 6` audio layers (including inside nested precomps) with start times,
 *   in/out points, stretch factors, and After Effects `au.lv` dB volume keyframes.
 */
object LottieStreamExtractor {

    private data class RawAsset(
        var id: String = "",
        var name: String = "",
        var audioFile: File? = null,
        var rawPath: String = "",
        var folder: String = "",
        var embedded: Int = 0,
        var isPrecomp: Boolean = false,
        val layers: MutableList<RawLayer> = mutableListOf()
    )

    private data class RawVolumeKeyframe(
        var frame: Float = 0f,
        var dbLeft: Float = 0f,
        var dbRight: Float = 0f,
        var hasValue: Boolean = false
    )

    private data class RawLayer(
        var type: Int = -1,
        var name: String = "",
        var refId: String = "",
        var inPoint: Float = 0f,
        var outPoint: Float = 0f,
        var startTime: Float = 0f,
        var stretch: Float = 1f,
        var hidden: Boolean = false,
        var constantDb: Float? = null,
        val volumeKeyframes: MutableList<RawVolumeKeyframe> = mutableListOf()
    )

    private class RootMeta {
        var width: Int = 0
        var height: Int = 0
        var frameRate: Float = 30f
        var inPoint: Float = 0f
        var outPoint: Float = 0f
        var name: String = ""
        val assets: MutableList<RawAsset> = mutableListOf()
        val layers: MutableList<RawLayer> = mutableListOf()
        var extractedAudioBytes: Long = 0L
    }

    fun extract(
        inputStream: InputStream,
        workDir: File,
        totalInputBytes: Long = 0L,
        externalAudioSearchDir: File? = null,
        externalImageDir: File? = null,
        fallbackName: String = "Lottie Animation",
        onProgress: ((LottieLoadProgress) -> Unit)? = null
    ): PreparedLottie {
        workDir.mkdirs()
        val audioDir = File(workDir, "audio").apply { mkdirs() }
        val slimJsonFile = File(workDir, "slim_animation.json")

        val meta = RootMeta()
        val counting = CountingInputStream(inputStream) { bytes ->
            onProgress?.invoke(
                LottieLoadProgress(
                    stage = if (meta.assets.any { it.audioFile != null }) {
                        "Extracting embedded audio..."
                    } else {
                        "Preparing Lottie animation..."
                    },
                    bytesProcessed = bytes,
                    totalBytes = totalInputBytes,
                    audioTracksFound = meta.assets.count { it.audioFile != null }
                )
            )
        }

        val reader = BufferedReader(InputStreamReader(counting, Charsets.UTF_8), 64 * 1024)
        val writer = BufferedWriter(
            OutputStreamWriter(BufferedOutputStream(FileOutputStream(slimJsonFile), 64 * 1024), Charsets.UTF_8),
            64 * 1024
        )

        val parser = StreamingCopier(reader, writer, audioDir, meta)
        writer.use {
            parser.copyRoot()
            writer.flush()
        }

        val frameRate = if (meta.frameRate > 0f) meta.frameRate else 30f
        val rootInFrame = meta.inPoint
        val rootOutFrame = if (meta.outPoint > meta.inPoint) meta.outPoint else meta.inPoint + frameRate

        // Build lookup maps for assets
        val audioFilesById = LinkedHashMap<String, File>()
        val assetById = LinkedHashMap<String, RawAsset>()
        for (asset in meta.assets) {
            if (asset.id.isNotBlank()) {
                assetById[asset.id] = asset
            }
            val file = asset.audioFile ?: resolveSidecarAudio(asset, externalAudioSearchDir)
            if (file != null && file.exists() && file.length() > 0L && asset.id.isNotBlank()) {
                audioFilesById[asset.id] = file
            }
        }

        // Recursively gather all ty == 6 audio layers (including inside precomps)
        val tracks = mutableListOf<LottieAudioTrack>()
        val usedAssetIds = mutableSetOf<String>()

        fun collectFromLayers(
            layers: List<RawLayer>,
            timeOffsetFrames: Float,
            parentStretch: Float,
            visitedPrecomps: Set<String>
        ) {
            for (layer in layers) {
                if (layer.hidden) continue
                when (layer.type) {
                    6 -> { // Audio layer
                        val audioFile = audioFilesById[layer.refId] ?: continue
                        usedAssetIds.add(layer.refId)
                        val effectiveStretch = (parentStretch * (if (layer.stretch == 0f) 1f else layer.stretch))
                        val stFrames = timeOffsetFrames + layer.startTime * parentStretch
                        val ipFrames = timeOffsetFrames + layer.inPoint * parentStretch
                        val opFrames = timeOffsetFrames + layer.outPoint * parentStretch
                        val stMs = framesToMs(stFrames - rootInFrame, frameRate)
                        val ipMs = framesToMs(ipFrames - rootInFrame, frameRate).coerceAtLeast(0L)
                        val opMs = if (opFrames > ipFrames) {
                            framesToMs(opFrames - rootInFrame, frameRate)
                        } else {
                            framesToMs(rootOutFrame - rootInFrame, frameRate)
                        }

                        val keyframes = layer.volumeKeyframes
                            .filter { it.hasValue }
                            .sortedBy { it.frame }
                            .map { kf ->
                                val avgDb = (kf.dbLeft + kf.dbRight) * 0.5f
                                VolumeKeyframe(
                                    timeMs = framesToMs((timeOffsetFrames + kf.frame * parentStretch) - rootInFrame, frameRate),
                                    gain = dbToLinearGain(avgDb)
                                )
                            }

                        val constGain = layer.constantDb?.let { dbToLinearGain(it) } ?: 1f

                        tracks.add(
                            LottieAudioTrack(
                                id = "${layer.refId}_${tracks.size}",
                                name = layer.name.ifBlank { assetById[layer.refId]?.name ?: audioFile.name },
                                refId = layer.refId,
                                file = audioFile,
                                startTimeMs = stMs,
                                inPointMs = ipMs,
                                outPointMs = opMs,
                                stretch = effectiveStretch,
                                volumeKeyframes = keyframes,
                                constantGain = constGain
                            )
                        )
                    }
                    0 -> { // Precomp layer
                        val ref = layer.refId
                        if (ref.isNotBlank() && ref !in visitedPrecomps) {
                            val precomp = assetById[ref]
                            if (precomp != null && precomp.layers.isNotEmpty()) {
                                val nextStretch = parentStretch * (if (layer.stretch == 0f) 1f else layer.stretch)
                                val nextOffset = timeOffsetFrames + layer.startTime * parentStretch
                                collectFromLayers(
                                    precomp.layers,
                                    nextOffset,
                                    nextStretch,
                                    visitedPrecomps + ref
                                )
                            }
                        }
                    }
                }
            }
        }

        collectFromLayers(meta.layers, 0f, 1f, emptySet())

        // Fallback: if embedded audio assets exist without explicit ty:6 layer references, play them from 0ms
        val totalDurationMs = framesToMs(rootOutFrame - rootInFrame, frameRate).coerceAtLeast(1L)
        for ((assetId, file) in audioFilesById) {
            if (assetId !in usedAssetIds) {
                tracks.add(
                    LottieAudioTrack(
                        id = "${assetId}_auto_${tracks.size}",
                        name = assetById[assetId]?.name?.ifBlank { file.name } ?: file.name,
                        refId = assetId,
                        file = file,
                        startTimeMs = 0L,
                        inPointMs = 0L,
                        outPointMs = totalDurationMs,
                        stretch = 1f,
                        constantGain = 1f
                    )
                )
            }
        }

        onProgress?.invoke(
            LottieLoadProgress(
                stage = "Finalizing animation...",
                bytesProcessed = counting.bytesRead,
                totalBytes = totalInputBytes.coerceAtLeast(counting.bytesRead),
                audioTracksFound = tracks.size
            )
        )

        return PreparedLottie(
            slimJsonFile = slimJsonFile,
            imageDir = externalImageDir?.takeIf { it.exists() },
            audioTracks = tracks,
            width = meta.width,
            height = meta.height,
            frameRate = frameRate,
            inPointFrame = rootInFrame,
            outPointFrame = rootOutFrame,
            name = meta.name.ifBlank { fallbackName },
            totalInputBytes = counting.bytesRead,
            extractedAudioBytes = meta.extractedAudioBytes
        )
    }

    private fun resolveSidecarAudio(asset: RawAsset, searchDir: File?): File? {
        if (searchDir == null || !searchDir.exists()) return null
        if (asset.rawPath.isBlank() || asset.rawPath.startsWith("data:")) return null
        val ext = asset.rawPath.substringAfterLast('.', "").lowercase(Locale.US)
        if (ext !in AUDIO_EXTENSIONS) return null
        val candidates = listOf(
            File(File(searchDir, asset.folder), asset.rawPath),
            File(searchDir, asset.rawPath),
            File(File(searchDir, "audio"), asset.rawPath.substringAfterLast('/'))
        )
        return candidates.firstOrNull { it.exists() && it.isFile }
    }

    /**
     * Converts After Effects audio level in decibels (dB) to linear gain (0.0..1.0).
     * 0 dB = 1.0 (full unity volume), -6 dB ≈ 0.501, -20 dB = 0.1, <= -60 dB = 0.0.
     * Note: If a custom exporter outputs percentage values in range 1..100 when dB is not intended,
     * callers can clamp positive values safely to 1.0f.
     */
    fun dbToLinearGain(db: Float): Float {
        if (db.isNaN()) return 1f
        if (db <= -60f) return 0f
        if (db >= 0f) return 1f
        return 10.0.pow(db / 20.0).toFloat().coerceIn(0f, 1f)
    }

    /**
     * Interpolates a track's Bodymovin volume gain at a given composition timestamp (ms).
     */
    fun evaluateTrackGain(track: LottieAudioTrack, positionMs: Long): Float {
        val kfs = track.volumeKeyframes
        if (kfs.isEmpty()) return track.constantGain
        if (positionMs <= kfs.first().timeMs) return kfs.first().gain
        if (positionMs >= kfs.last().timeMs) return kfs.last().gain
        for (i in 0 until kfs.lastIndex) {
            val a = kfs[i]
            val b = kfs[i + 1]
            if (positionMs in a.timeMs..b.timeMs) {
                val span = (b.timeMs - a.timeMs).coerceAtLeast(1L)
                val t = (positionMs - a.timeMs).toFloat() / span.toFloat()
                return (a.gain + (b.gain - a.gain) * t).coerceIn(0f, 1f)
            }
        }
        return track.constantGain
    }

    fun framesToMs(frames: Float, fps: Float): Long {
        if (fps <= 0f) return 0L
        return ((frames / fps) * 1000f).toLong()
    }

    fun extensionForAudioMime(mime: String): String {
        val clean = mime.lowercase(Locale.US).replace("\\/", "/")
        return when {
            clean.contains("mpeg") || clean.contains("mp3") -> "mp3"
            clean.contains("wav") || clean.contains("wave") -> "wav"
            clean.contains("mp4") || clean.contains("m4a") || clean.contains("x-m4a") -> "m4a"
            clean.contains("aac") -> "aac"
            clean.contains("ogg") || clean.contains("opus") -> "ogg"
            clean.contains("flac") -> "flac"
            clean.contains("webm") -> "webm"
            else -> "mp3"
        }
    }

    private val AUDIO_EXTENSIONS = setOf("mp3", "wav", "m4a", "aac", "ogg", "opus", "flac", "webm")

    private class CountingInputStream(
        private val delegate: InputStream,
        private val onProgress: (Long) -> Unit
    ) : InputStream() {
        var bytesRead: Long = 0L
            private set
        private var nextReportAt: Long = REPORT_STEP

        override fun read(): Int {
            val b = delegate.read()
            if (b >= 0) {
                bytesRead++
                maybeReport()
            }
            return b
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            val n = delegate.read(b, off, len)
            if (n > 0) {
                bytesRead += n
                maybeReport()
            }
            return n
        }

        private fun maybeReport() {
            if (bytesRead >= nextReportAt) {
                nextReportAt = bytesRead + REPORT_STEP
                onProgress(bytesRead)
            }
        }

        override fun close() = delegate.close()

        companion object {
            private const val REPORT_STEP = 512L * 1024L
        }
    }

    /**
     * Streaming JSON copier that writes every token directly to `writer` while extracting
     * metadata, audio layers, and embedded `data:audio/...;base64,...` blobs straight to disk.
     */
    private class StreamingCopier(
        private val reader: BufferedReader,
        private val writer: BufferedWriter,
        private val audioDir: File,
        private val meta: RootMeta
    ) {
        private var pushback: Int = -2
        private var audioFileCounter = 0

        private fun readChar(): Int {
            return if (pushback != -2) {
                val c = pushback
                pushback = -2
                c
            } else {
                reader.read()
            }
        }

        private fun unreadChar(c: Int) {
            pushback = c
        }

        private fun skipWsCopy(): Int {
            while (true) {
                val c = readChar()
                if (c == -1) return -1
                if (c == ' '.code || c == '\t'.code || c == '\n'.code || c == '\r'.code) {
                    writer.write(c)
                } else {
                    return c
                }
            }
        }

        fun copyRoot() {
            // Strip optional UTF-8 BOM
            val first = readChar()
            if (first != 0xFEFF && first != -1) {
                unreadChar(first)
            }
            val c = skipWsCopy()
            if (c == '{'.code) {
                copyRootObject()
            } else if (c != -1) {
                unreadChar(c)
                copyValueVerbatim()
            }
        }

        private fun copyRootObject() {
            writer.write('{'.code)
            var first = true
            while (true) {
                val c = skipWsCopy()
                if (c == -1) break
                if (c == '}'.code) {
                    writer.write('}'.code)
                    break
                }
                if (c == ','.code) {
                    writer.write(','.code)
                    continue
                }
                if (c != '"'.code) {
                    writer.write(c)
                    continue
                }
                val key = readAndWriteString(maxCapture = 64)
                val colon = skipWsCopy()
                if (colon == ':'.code) writer.write(':'.code) else if (colon != -1) unreadChar(colon)

                when (key) {
                    "w" -> meta.width = readAndWriteNumber()?.toInt() ?: meta.width
                    "h" -> meta.height = readAndWriteNumber()?.toInt() ?: meta.height
                    "fr" -> meta.frameRate = readAndWriteNumber() ?: meta.frameRate
                    "ip" -> meta.inPoint = readAndWriteNumber() ?: meta.inPoint
                    "op" -> meta.outPoint = readAndWriteNumber() ?: meta.outPoint
                    "nm" -> meta.name = readAndWriteStringValue(maxCapture = 256)
                    "assets" -> copyAssetsArray()
                    "layers" -> copyLayersArray(meta.layers)
                    else -> copyValueVerbatim()
                }
                first = false
            }
            @Suppress("UNUSED_EXPRESSION") first
        }

        private fun copyAssetsArray() {
            val c = skipWsCopy()
            if (c != '['.code) {
                if (c != -1) unreadChar(c)
                copyValueVerbatim()
                return
            }
            writer.write('['.code)
            while (true) {
                val next = skipWsCopy()
                if (next == -1) break
                if (next == ']'.code) {
                    writer.write(']'.code)
                    break
                }
                if (next == ','.code) {
                    writer.write(','.code)
                    continue
                }
                if (next == '{'.code) {
                    val asset = RawAsset()
                    copyAssetObject(asset)
                    meta.assets.add(asset)
                } else {
                    unreadChar(next)
                    copyValueVerbatim()
                }
            }
        }

        private fun copyAssetObject(asset: RawAsset) {
            writer.write('{'.code)
            while (true) {
                val c = skipWsCopy()
                if (c == -1) break
                if (c == '}'.code) {
                    writer.write('}'.code)
                    break
                }
                if (c == ','.code) {
                    writer.write(','.code)
                    continue
                }
                if (c != '"'.code) {
                    writer.write(c)
                    continue
                }
                val key = readAndWriteString(maxCapture = 64)
                val colon = skipWsCopy()
                if (colon == ':'.code) writer.write(':'.code) else if (colon != -1) unreadChar(colon)

                when (key) {
                    "id" -> asset.id = readAndWriteStringValue(maxCapture = 256)
                    "nm" -> asset.name = readAndWriteStringValue(maxCapture = 256)
                    "u" -> asset.folder = readAndWriteStringValue(maxCapture = 512)
                    "e" -> asset.embedded = readAndWriteNumber()?.toInt() ?: 0
                    "p" -> handleAssetPathField(asset)
                    "layers" -> {
                        asset.isPrecomp = true
                        copyLayersArray(asset.layers)
                    }
                    else -> copyValueVerbatim()
                }
            }
        }

        /**
         * Inspects `"p"` inside an asset object.
         * If it starts with `data:audio/...;base64,`, streams decoded audio bytes directly to disk
         * and writes `""` into the slim JSON file! Otherwise copies verbatim (e.g. embedded images).
         */
        private fun handleAssetPathField(asset: RawAsset) {
            val c = skipWsCopy()
            if (c != '"'.code) {
                if (c != -1) unreadChar(c)
                copyValueVerbatim()
                return
            }

            // Peek up to 80 decoded characters to detect `data:audio/...;base64,`,
            // while retaining exact raw JSON characters in `rawPrefixBuf` so non-audio
            // fields (images, URLs, escaped unicode) pass through 100% verbatim!
            val decodedPrefix = StringBuilder(80)
            val rawPrefix = StringBuilder(96)
            var isStringEnded = false
            var escaped = false
            while (decodedPrefix.length < 80) {
                val ch = readChar()
                if (ch == -1) {
                    isStringEnded = true
                    break
                }
                if (escaped) {
                    escaped = false
                    rawPrefix.append('\\')
                    rawPrefix.append(ch.toChar())
                    when (ch) {
                        '/'.code -> decodedPrefix.append('/')
                        '"'.code -> decodedPrefix.append('"')
                        '\\'.code -> decodedPrefix.append('\\')
                        else -> {
                            decodedPrefix.append('\\')
                            decodedPrefix.append(ch.toChar())
                        }
                    }
                    continue
                }
                if (ch == '\\'.code) {
                    escaped = true
                    continue
                }
                if (ch == '"'.code) {
                    isStringEnded = true
                    break
                }
                rawPrefix.append(ch.toChar())
                decodedPrefix.append(ch.toChar())
                if (decodedPrefix.length >= 11 && !decodedPrefix.startsWith("data:audio")) {
                    // Definitely not an audio data URI — stream verbatim!
                    break
                }
                if (decodedPrefix.contains("base64,")) {
                    break
                }
            }

            if (escaped) {
                rawPrefix.append('\\')
                decodedPrefix.append('\\')
            }

            val prefix = decodedPrefix.toString()
            val lower = prefix.lowercase(Locale.US)
            val base64Idx = lower.indexOf("base64,")

            if (!isStringEnded && lower.startsWith("data:audio") && base64Idx > 0) {
                val mime = prefix.substring(5, base64Idx).substringBefore(';')
                val ext = extensionForAudioMime(mime)
                val outFile = File(audioDir, "audio_${audioFileCounter++}.$ext")
                val remainderPrefix = prefix.substring(base64Idx + "base64,".length)

                val written = streamDecodeBase64StringToFile(remainderPrefix, outFile)
                if (written > 0L) {
                    asset.audioFile = outFile
                    meta.extractedAudioBytes += written
                } else {
                    outFile.delete()
                }
                // Replace giant embedded audio data URI with empty string in slim JSON
                writer.write("\"\"")
            } else {
                // Not embedded audio: write EXACT raw JSON characters back verbatim and finish string
                writer.write('"'.code)
                writer.write(rawPrefix.toString())
                if (prefix.length < 512) asset.rawPath = prefix
                if (isStringEnded) {
                    writer.write('"'.code)
                } else {
                    // If we broke while an escape backslash was pending, handle that next char properly
                    finishCopyingStringBody(initialEscaped = escaped)
                }
            }
        }

        private fun streamDecodeBase64StringToFile(initialChars: String, target: File): Long {
            val decoder = Base64.getDecoder()
            val chunk = CharArray(4096)
            var chunkLen = 0
            var totalWritten = 0L

            BufferedOutputStream(FileOutputStream(target), 64 * 1024).use { out ->
                fun flushBase64(forceFinal: Boolean) {
                    if (chunkLen == 0) return
                    val usable = if (forceFinal) chunkLen else (chunkLen / 4) * 4
                    if (usable > 0) {
                        val b64Str = String(chunk, 0, usable)
                        val decoded = runCatching { decoder.decode(b64Str) }.getOrNull()
                        if (decoded != null && decoded.isNotEmpty()) {
                            out.write(decoded)
                            totalWritten += decoded.size
                        }
                        val leftover = chunkLen - usable
                        if (leftover > 0) {
                            System.arraycopy(chunk, usable, chunk, 0, leftover)
                        }
                        chunkLen = leftover
                    }
                }

                fun pushChar(ch: Char) {
                    if (ch == ' ' || ch == '\n' || ch == '\r' || ch == '\t') return
                    chunk[chunkLen++] = ch
                    if (chunkLen >= chunk.size) {
                        flushBase64(forceFinal = false)
                    }
                }

                for (ch in initialChars) {
                    pushChar(ch)
                }

                var escaped = false
                while (true) {
                    val c = readChar()
                    if (c == -1) break
                    if (escaped) {
                        escaped = false
                        // Ignore escaped newlines/slashes inside base64 strings; push valid base64 chars
                        if (c == 'n'.code || c == 'r'.code || c == 't'.code) continue
                        pushChar(c.toChar())
                        continue
                    }
                    if (c == '\\'.code) {
                        escaped = true
                        continue
                    }
                    if (c == '"'.code) break
                    pushChar(c.toChar())
                }
                flushBase64(forceFinal = true)
                out.flush()
            }
            return totalWritten
        }

        private fun copyLayersArray(target: MutableList<RawLayer>) {
            val c = skipWsCopy()
            if (c != '['.code) {
                if (c != -1) unreadChar(c)
                copyValueVerbatim()
                return
            }
            writer.write('['.code)
            while (true) {
                val next = skipWsCopy()
                if (next == -1) break
                if (next == ']'.code) {
                    writer.write(']'.code)
                    break
                }
                if (next == ','.code) {
                    writer.write(','.code)
                    continue
                }
                if (next == '{'.code) {
                    val layer = RawLayer()
                    copyLayerObject(layer)
                    // Retain only audio layers (ty == 6) and precomp layers (ty == 0) in memory
                    if (layer.type == 6 || layer.type == 0) {
                        target.add(layer)
                    }
                } else {
                    unreadChar(next)
                    copyValueVerbatim()
                }
            }
        }

        private fun copyLayerObject(layer: RawLayer) {
            writer.write('{'.code)
            while (true) {
                val c = skipWsCopy()
                if (c == -1) break
                if (c == '}'.code) {
                    writer.write('}'.code)
                    break
                }
                if (c == ','.code) {
                    writer.write(','.code)
                    continue
                }
                if (c != '"'.code) {
                    writer.write(c)
                    continue
                }
                val key = readAndWriteString(maxCapture = 64)
                val colon = skipWsCopy()
                if (colon == ':'.code) writer.write(':'.code) else if (colon != -1) unreadChar(colon)

                when (key) {
                    "ty" -> layer.type = readAndWriteNumber()?.toInt() ?: -1
                    "nm" -> layer.name = readAndWriteStringValue(maxCapture = 256)
                    "refId" -> layer.refId = readAndWriteStringValue(maxCapture = 256)
                    "ip" -> layer.inPoint = readAndWriteNumber() ?: 0f
                    "op" -> layer.outPoint = readAndWriteNumber() ?: 0f
                    "st" -> layer.startTime = readAndWriteNumber() ?: 0f
                    "sr" -> layer.stretch = readAndWriteNumber() ?: 1f
                    "hd" -> layer.hidden = readAndWriteBoolean()
                    "au" -> copyAudioPropsObject(layer)
                    else -> copyValueVerbatim()
                }
            }
        }

        private fun copyAudioPropsObject(layer: RawLayer) {
            val c = skipWsCopy()
            if (c != '{'.code) {
                if (c != -1) unreadChar(c)
                copyValueVerbatim()
                return
            }
            writer.write('{'.code)
            while (true) {
                val next = skipWsCopy()
                if (next == -1) break
                if (next == '}'.code) {
                    writer.write('}'.code)
                    break
                }
                if (next == ','.code) {
                    writer.write(','.code)
                    continue
                }
                if (next != '"'.code) {
                    writer.write(next)
                    continue
                }
                val key = readAndWriteString(maxCapture = 32)
                val colon = skipWsCopy()
                if (colon == ':'.code) writer.write(':'.code) else if (colon != -1) unreadChar(colon)

                if (key == "lv") {
                    copyAudioLevelProperty(layer)
                } else {
                    copyValueVerbatim()
                }
            }
        }

        private fun copyAudioLevelProperty(layer: RawLayer) {
            val c = skipWsCopy()
            if (c != '{'.code) {
                if (c != -1) unreadChar(c)
                copyValueVerbatim()
                return
            }
            writer.write('{'.code)
            while (true) {
                val next = skipWsCopy()
                if (next == -1) break
                if (next == '}'.code) {
                    writer.write('}'.code)
                    break
                }
                if (next == ','.code) {
                    writer.write(','.code)
                    continue
                }
                if (next != '"'.code) {
                    writer.write(next)
                    continue
                }
                val key = readAndWriteString(maxCapture = 32)
                val colon = skipWsCopy()
                if (colon == ':'.code) writer.write(':'.code) else if (colon != -1) unreadChar(colon)

                if (key == "k") {
                    copyAudioLevelValue(layer)
                } else {
                    copyValueVerbatim()
                }
            }
        }

        private fun copyAudioLevelValue(layer: RawLayer) {
            val c = skipWsCopy()
            if (c == '['.code) {
                writer.write('['.code)
                val firstElem = skipWsCopy()
                when (firstElem) {
                    ']'.code -> writer.write(']'.code)
                    '{'.code -> {
                        // Animated keyframes: [{ "t": 0, "s": [0, 0] }, ...]
                        val kf0 = RawVolumeKeyframe()
                        copyVolumeKeyframeObject(kf0)
                        if (kf0.hasValue) layer.volumeKeyframes.add(kf0)
                        while (true) {
                            val next = skipWsCopy()
                            if (next == -1) break
                            if (next == ']'.code) {
                                writer.write(']'.code)
                                break
                            }
                            if (next == ','.code) {
                                writer.write(','.code)
                                continue
                            }
                            if (next == '{'.code) {
                                val kf = RawVolumeKeyframe()
                                copyVolumeKeyframeObject(kf)
                                if (kf.hasValue) layer.volumeKeyframes.add(kf)
                            } else {
                                unreadChar(next)
                                copyValueVerbatim()
                            }
                        }
                    }
                    else -> {
                        // Static array: [dbL, dbR]
                        unreadChar(firstElem)
                        val nums = mutableListOf<Float>()
                        while (true) {
                            val n = skipWsCopy()
                            if (n == -1) break
                            if (n == ']'.code) {
                                writer.write(']'.code)
                                break
                            }
                            if (n == ','.code) {
                                writer.write(','.code)
                                continue
                            }
                            unreadChar(n)
                            val v = readAndWriteNumber()
                            if (v != null) nums.add(v)
                        }
                        if (nums.isNotEmpty()) {
                            layer.constantDb = nums.average().toFloat()
                        }
                    }
                }
            } else if (c != -1) {
                unreadChar(c)
                val v = readAndWriteNumber()
                if (v != null) layer.constantDb = v
            }
        }

        private fun copyVolumeKeyframeObject(kf: RawVolumeKeyframe) {
            writer.write('{'.code)
            while (true) {
                val next = skipWsCopy()
                if (next == -1) break
                if (next == '}'.code) {
                    writer.write('}'.code)
                    break
                }
                if (next == ','.code) {
                    writer.write(','.code)
                    continue
                }
                if (next != '"'.code) {
                    writer.write(next)
                    continue
                }
                val key = readAndWriteString(maxCapture = 16)
                val colon = skipWsCopy()
                if (colon == ':'.code) writer.write(':'.code) else if (colon != -1) unreadChar(colon)

                when (key) {
                    "t" -> kf.frame = readAndWriteNumber() ?: 0f
                    "s" -> {
                        val s = skipWsCopy()
                        if (s == '['.code) {
                            writer.write('['.code)
                            val nums = mutableListOf<Float>()
                            while (true) {
                                val el = skipWsCopy()
                                if (el == -1) break
                                if (el == ']'.code) {
                                    writer.write(']'.code)
                                    break
                                }
                                if (el == ','.code) {
                                    writer.write(','.code)
                                    continue
                                }
                                unreadChar(el)
                                val num = readAndWriteNumber()
                                if (num != null) nums.add(num)
                            }
                            if (nums.isNotEmpty()) {
                                kf.dbLeft = nums[0]
                                kf.dbRight = nums.getOrElse(1) { nums[0] }
                                kf.hasValue = true
                            }
                        } else if (s != -1) {
                            unreadChar(s)
                            val num = readAndWriteNumber()
                            if (num != null) {
                                kf.dbLeft = num
                                kf.dbRight = num
                                kf.hasValue = true
                            }
                        }
                    }
                    else -> copyValueVerbatim()
                }
            }
        }

        private fun copyValueVerbatim() {
            val c = skipWsCopy()
            when (c) {
                -1 -> return
                '"'.code -> {
                    writer.write('"'.code)
                    finishCopyingStringBody()
                }
                '{'.code -> {
                    writer.write('{'.code)
                    var depth = 1
                    var inStr = false
                    var escaped = false
                    while (depth > 0) {
                        val ch = readChar()
                        if (ch == -1) break
                        writer.write(ch)
                        if (inStr) {
                            if (escaped) {
                                escaped = false
                            } else if (ch == '\\'.code) {
                                escaped = true
                            } else if (ch == '"'.code) {
                                inStr = false
                            }
                        } else {
                            when (ch) {
                                '"'.code -> inStr = true
                                '{'.code -> depth++
                                '}'.code -> depth--
                            }
                        }
                    }
                }
                '['.code -> {
                    writer.write('['.code)
                    var depth = 1
                    var inStr = false
                    var escaped = false
                    while (depth > 0) {
                        val ch = readChar()
                        if (ch == -1) break
                        writer.write(ch)
                        if (inStr) {
                            if (escaped) {
                                escaped = false
                            } else if (ch == '\\'.code) {
                                escaped = true
                            } else if (ch == '"'.code) {
                                inStr = false
                            }
                        } else {
                            when (ch) {
                                '"'.code -> inStr = true
                                '['.code -> depth++
                                ']'.code -> depth--
                            }
                        }
                    }
                }
                else -> {
                    writer.write(c)
                    while (true) {
                        val ch = readChar()
                        if (ch == -1) break
                        if (ch == ','.code || ch == '}'.code || ch == ']'.code ||
                            ch == ' '.code || ch == '\n'.code || ch == '\r'.code || ch == '\t'.code
                        ) {
                            unreadChar(ch)
                            break
                        }
                        writer.write(ch)
                    }
                }
            }
        }

        private fun readAndWriteString(maxCapture: Int): String {
            // Opening quote already consumed
            writer.write('"'.code)
            val sb = StringBuilder()
            var escaped = false
            while (true) {
                val c = readChar()
                if (c == -1) break
                writer.write(c)
                if (escaped) {
                    escaped = false
                    if (sb.length < maxCapture) sb.append(c.toChar())
                    continue
                }
                if (c == '\\'.code) {
                    escaped = true
                    continue
                }
                if (c == '"'.code) break
                if (sb.length < maxCapture) sb.append(c.toChar())
            }
            return sb.toString()
        }

        private fun readAndWriteStringValue(maxCapture: Int): String {
            val c = skipWsCopy()
            if (c != '"'.code) {
                if (c != -1) unreadChar(c)
                copyValueVerbatim()
                return ""
            }
            return readAndWriteString(maxCapture)
        }

        private fun finishCopyingStringBody(initialEscaped: Boolean = false) {
            var escaped = initialEscaped
            while (true) {
                val c = readChar()
                if (c == -1) break
                writer.write(c)
                if (escaped) {
                    escaped = false
                } else if (c == '\\'.code) {
                    escaped = true
                } else if (c == '"'.code) {
                    break
                }
            }
        }

        private fun readAndWriteNumber(): Float? {
            val c = skipWsCopy()
            if (c == -1) return null
            if (c == '"'.code) {
                val s = readAndWriteString(maxCapture = 32)
                return s.toFloatOrNull()
            }
            val sb = StringBuilder(24)
            sb.append(c.toChar())
            writer.write(c)
            while (true) {
                val ch = readChar()
                if (ch == -1) break
                if (ch == ','.code || ch == '}'.code || ch == ']'.code ||
                    ch == ' '.code || ch == '\n'.code || ch == '\r'.code || ch == '\t'.code
                ) {
                    unreadChar(ch)
                    break
                }
                writer.write(ch)
                if (sb.length < 32) sb.append(ch.toChar())
            }
            return sb.toString().toFloatOrNull()
        }

        private fun readAndWriteBoolean(): Boolean {
            val c = skipWsCopy()
            if (c == -1) return false
            val sb = StringBuilder(8)
            sb.append(c.toChar())
            writer.write(c)
            while (true) {
                val ch = readChar()
                if (ch == -1) break
                if (ch == ','.code || ch == '}'.code || ch == ']'.code ||
                    ch == ' '.code || ch == '\n'.code || ch == '\r'.code || ch == '\t'.code
                ) {
                    unreadChar(ch)
                    break
                }
                writer.write(ch)
                if (sb.length < 8) sb.append(ch.toChar())
            }
            return sb.toString() == "true"
        }
    }
}
