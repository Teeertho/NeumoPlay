package com.tirth.neumoplay.util

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.tirth.neumoplay.model.MediaType
import java.io.File
import java.util.Locale

object MediaUtils {

    private val videoExtensions = setOf(
        "mp4", "mkv", "webm", "mov", "avi", "m4v", "3gp", "3gpp", "flv", "ts", "mts", "wmv", "ogv"
    )

    private val audioExtensions = setOf(
        "mp3", "m4a", "aac", "wav", "flac", "ogg", "opus", "wma", "amr", "aiff"
    )

    private val lottieExtensions = setOf("json", "lottie")

    fun resolveDisplayName(context: Context, uri: Uri): String {
        if (uri.scheme == "asset") {
            return uri.lastPathSegment ?: "Demo Animation.json"
        }
        if (uri.scheme == ContentResolver.SCHEME_CONTENT) {
            runCatching {
                context.contentResolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) {
                            val name = cursor.getString(idx)
                            if (!name.isNullOrBlank()) return name
                        }
                    }
                }
            }
        }
        val path = uri.lastPathSegment ?: uri.toString()
        return path.substringAfterLast('/').substringAfterLast(':').ifBlank { "Media File" }
    }

    fun resolveFileSize(context: Context, uri: Uri): Long {
        if (uri.scheme == "asset") return 0L
        if (uri.scheme == ContentResolver.SCHEME_CONTENT) {
            runCatching {
                context.contentResolver.query(
                    uri,
                    arrayOf(OpenableColumns.SIZE),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (idx >= 0 && !cursor.isNull(idx)) {
                            return cursor.getLong(idx).coerceAtLeast(0L)
                        }
                    }
                }
            }
        }
        if (uri.scheme == ContentResolver.SCHEME_FILE) {
            val f = uri.path?.let { File(it) }
            if (f != null && f.exists()) return f.length()
        }
        return 0L
    }

    fun detectMediaType(context: Context, uri: Uri, displayName: String, mimeType: String?): MediaType {
        val ext = displayName.substringAfterLast('.', "").lowercase(Locale.US)
        val mime = mimeType?.lowercase(Locale.US) ?: ""

        if (ext in lottieExtensions || mime.contains("json") || mime.contains("lottie")) {
            return MediaType.LOTTIE
        }
        if (ext in videoExtensions || mime.startsWith("video/")) {
            return MediaType.VIDEO
        }
        if (ext in audioExtensions || mime.startsWith("audio/")) {
            return MediaType.AUDIO
        }

        // Sniff header for ambiguous URIs (e.g., application/octet-stream from messengers)
        runCatching {
            val stream = if (uri.scheme == "asset") {
                context.assets.open(uri.lastPathSegment ?: "")
            } else {
                context.contentResolver.openInputStream(uri)
            }
            stream?.use { input ->
                val buf = ByteArray(256)
                val read = input.read(buf)
                if (read > 4) {
                    // Check PK zip magic (possible .lottie file)
                    if (buf[0] == 0x50.toByte() && buf[1] == 0x4B.toByte()) {
                        return MediaType.LOTTIE
                    }
                    val head = String(buf, 0, read, Charsets.UTF_8).trimStart()
                    if (head.startsWith("{") && (head.contains("\"fr\"") || head.contains("\"layers\"") || head.contains("\"v\""))) {
                        return MediaType.LOTTIE
                    }
                }
            }
        }

        return MediaType.VIDEO
    }

    fun formatTimeMs(ms: Long): String {
        val totalSeconds = (ms.coerceAtLeast(0L) / 1000L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return ""
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
            bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
            bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
            else -> "$bytes B"
        }
    }

    fun extensionBadge(displayName: String, mediaType: MediaType): String {
        val ext = displayName.substringAfterLast('.', "").uppercase(Locale.US)
        return if (ext.isNotBlank() && ext.length <= 6) ext else mediaType.label
    }

    fun folderSizeBytes(dir: File): Long {
        if (!dir.exists()) return 0L
        var total = 0L
        dir.walkTopDown().forEach { f ->
            if (f.isFile) total += f.length()
        }
        return total
    }
}
