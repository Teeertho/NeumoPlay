package com.tirth.neumoplay.lottie

import com.tirth.neumoplay.model.LottieLoadProgress
import com.tirth.neumoplay.model.PreparedLottie
import org.json.JSONObject
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.util.Locale
import java.util.zip.ZipInputStream

/**
 * Unpacks `.lottie` (dotLottie) ZIP archives safely and feeds the main animation JSON
 * through [LottieStreamExtractor] so embedded AND zip-bundled audio/images both play cleanly.
 */
object DotLottieExtractor {

    fun extract(
        inputStream: InputStream,
        workDir: File,
        totalInputBytes: Long = 0L,
        fallbackName: String = "DotLottie Animation",
        onProgress: ((LottieLoadProgress) -> Unit)? = null
    ): PreparedLottie {
        val unpackDir = File(workDir, "dotlottie").apply { mkdirs() }
        val canonicalRoot = unpackDir.canonicalPath + File.separator

        var manifestFile: File? = null
        val jsonCandidates = mutableListOf<File>()

        ZipInputStream(inputStream).use { zis ->
            val buf = ByteArray(32 * 1024)
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val outFile = File(unpackDir, entry.name)
                    // Zip-slip protection
                    if (outFile.canonicalPath.startsWith(canonicalRoot)) {
                        outFile.parentFile?.mkdirs()
                        BufferedOutputStream(FileOutputStream(outFile)).use { out ->
                            var read = zis.read(buf)
                            while (read > 0) {
                                out.write(buf, 0, read)
                                read = zis.read(buf)
                            }
                        }
                        val lower = entry.name.lowercase(Locale.US)
                        if (lower == "manifest.json") {
                            manifestFile = outFile
                        } else if (lower.endsWith(".json") && (lower.startsWith("animations/") || lower.startsWith("a/"))) {
                            jsonCandidates.add(outFile)
                        } else if (lower.endsWith(".json")) {
                            jsonCandidates.add(outFile)
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val mainAnimFile = resolveMainAnimation(manifestFile, unpackDir, jsonCandidates)
            ?: throw IllegalArgumentException("No animation JSON found inside .lottie archive")

        val imagesDir = listOf(File(unpackDir, "images"), File(unpackDir, "i")).firstOrNull { it.exists() }
        return FileInputStream(mainAnimFile).use { fis ->
            LottieStreamExtractor.extract(
                inputStream = fis,
                workDir = workDir,
                totalInputBytes = if (totalInputBytes > 0L) totalInputBytes else mainAnimFile.length(),
                externalAudioSearchDir = unpackDir,
                externalImageDir = imagesDir,
                fallbackName = fallbackName,
                onProgress = onProgress
            )
        }
    }

    private fun resolveMainAnimation(
        manifestFile: File?,
        unpackDir: File,
        candidates: List<File>
    ): File? {
        if (manifestFile != null && manifestFile.exists()) {
            runCatching {
                val root = JSONObject(manifestFile.readText(Charsets.UTF_8))
                val anims = root.optJSONArray("animations")
                if (anims != null && anims.length() > 0) {
                    val firstId = anims.optJSONObject(0)?.optString("id").orEmpty()
                    if (firstId.isNotBlank()) {
                        val possible = listOf(
                            File(unpackDir, "animations/$firstId.json"),
                            File(unpackDir, "a/$firstId.json"),
                            File(unpackDir, "$firstId.json")
                        )
                        possible.firstOrNull { it.exists() }?.let { return it }
                    }
                }
            }
        }
        return candidates.firstOrNull { it.name.endsWith(".json", ignoreCase = true) }
    }
}
