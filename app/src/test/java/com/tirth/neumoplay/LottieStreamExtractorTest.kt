package com.tirth.neumoplay

import com.tirth.neumoplay.lottie.LottieStreamExtractor
import com.tirth.neumoplay.util.MediaUtils
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.util.Base64

class LottieStreamExtractorTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun extractsEmbeddedAudioAndStripsFromSlimJson() {
        val fakeMp3Bytes = ByteArray(1024) { i -> (i % 251).toByte() }
        val encoded = Base64.getEncoder().encodeToString(fakeMp3Bytes)

        val lottieJson = """
            {
              "v": "5.12.1",
              "fr": 30,
              "ip": 0,
              "op": 150,
              "w": 1920,
              "h": 1080,
              "nm": "MusicVideo",
              "assets": [
                {
                  "id": "audio_0",
                  "nm": "Track",
                  "e": 1,
                  "p": "data:audio\/mpeg;base64,$encoded"
                }
              ],
              "layers": [
                {
                  "ty": 6,
                  "nm": "Main Audio",
                  "refId": "audio_0",
                  "st": 15,
                  "ip": 15,
                  "op": 150,
                  "sr": 1,
                  "au": {
                    "lv": {
                      "a": 1,
                      "k": [
                        { "t": 15, "s": [-6, -6] },
                        { "t": 45, "s": [0, 0] }
                      ]
                    }
                  }
                }
              ]
            }
        """.trimIndent()

        val workDir = tempFolder.newFolder("work_basic")
        val prepared = LottieStreamExtractor.extract(
            inputStream = ByteArrayInputStream(lottieJson.toByteArray(Charsets.UTF_8)),
            workDir = workDir
        )

        assertEquals(1920, prepared.width)
        assertEquals(1080, prepared.height)
        assertEquals(30f, prepared.frameRate, 0.001f)
        assertEquals(5000L, prepared.durationMs)
        assertEquals("MusicVideo", prepared.name)
        assertEquals(1, prepared.audioTracks.size)

        val track = prepared.audioTracks.first()
        assertEquals(500L, track.startTimeMs)
        assertEquals(500L, track.inPointMs)
        assertEquals(5000L, track.outPointMs)
        assertTrue(track.file.exists())
        assertEquals("mp3", track.file.extension)
        assertArrayEquals(fakeMp3Bytes, track.file.readBytes())

        // Verify slim JSON no longer contains the huge base64 audio string
        val slimText = prepared.slimJsonFile.readText(Charsets.UTF_8)
        assertFalse(slimText.contains("base64,"))
        assertTrue(slimText.contains("\"p\": \"\""))

        // Verify Bodymovin volume curve interpolation
        val gainAtStart = LottieStreamExtractor.evaluateTrackGain(track, 500L)
        assertEquals(0.501f, gainAtStart, 0.02f)
        val gainAtPeak = LottieStreamExtractor.evaluateTrackGain(track, 1500L)
        assertEquals(1.0f, gainAtPeak, 0.01f)
    }

    @Test
    fun extractsAudioInsidePrecompLayerWithOffset() {
        val fakeWav = "RIFFtestWAVbytes12345678".toByteArray(Charsets.UTF_8)
        val encoded = Base64.getEncoder().encodeToString(fakeWav)

        val json = """
            {
              "fr": 60,
              "ip": 0,
              "op": 600,
              "w": 1080,
              "h": 1920,
              "nm": "PrecompTest",
              "assets": [
                {
                  "id": "sfx_0",
                  "p": "data:audio/wav;base64,$encoded"
                },
                {
                  "id": "comp_0",
                  "layers": [
                    {
                      "ty": 6,
                      "nm": "PopSFX",
                      "refId": "sfx_0",
                      "st": 60,
                      "ip": 60,
                      "op": 180
                    }
                  ]
                }
              ],
              "layers": [
                {
                  "ty": 0,
                  "refId": "comp_0",
                  "st": 120,
                  "ip": 120,
                  "op": 600
                }
              ]
            }
        """.trimIndent()

        val workDir = tempFolder.newFolder("work_precomp")
        val prepared = LottieStreamExtractor.extract(
            inputStream = ByteArrayInputStream(json.toByteArray(Charsets.UTF_8)),
            workDir = workDir
        )

        assertEquals(1, prepared.audioTracks.size)
        val track = prepared.audioTracks.first()
        assertEquals("PopSFX", track.name)
        assertEquals("wav", track.file.extension)
        assertEquals(3000L, track.startTimeMs) // (120 + 60) / 60 fps = 3.0s
        assertArrayEquals(fakeWav, track.file.readBytes())
    }

    @Test
    fun extractsMultiChunkLargeEmbeddedAudioAccurately() {
        val largeBytes = ByteArray(256 * 1024 + 17) { i -> ((i * 31) % 256).toByte() }
        val encoded = Base64.getEncoder().encodeToString(largeBytes)
        val json = """
            {"fr":30,"ip":0,"op":300,"w":720,"h":1280,"nm":"Large","assets":[{"id":"a1","p":"data:audio/mp4;base64,$encoded"}],"layers":[]}
        """.trimIndent()

        val workDir = tempFolder.newFolder("work_large")
        val prepared = LottieStreamExtractor.extract(
            inputStream = ByteArrayInputStream(json.toByteArray(Charsets.UTF_8)),
            workDir = workDir
        )

        assertEquals(1, prepared.audioTracks.size) // Auto-fallback attaches audio asset without ty:6
        val track = prepared.audioTracks.first()
        assertEquals("m4a", track.file.extension)
        assertArrayEquals(largeBytes, track.file.readBytes())
        assertFalse(prepared.slimJsonFile.readText(Charsets.UTF_8).contains("base64,"))
    }

    @Test
    fun preservesEmbeddedImageAndEscapedPathsVerbatim() {
        val json = """
            {"fr":30,"ip":0,"op":60,"w":100,"h":100,"nm":"ImgTest","assets":[{"id":"img_0","p":"data:image\/png;base64,iVBORw0KGgo=","e":1},{"id":"img_1","p":"my\u0020image.png","e":0}],"layers":[]}
        """.trimIndent()

        val workDir = tempFolder.newFolder("work_img")
        val prepared = LottieStreamExtractor.extract(
            inputStream = ByteArrayInputStream(json.toByteArray(Charsets.UTF_8)),
            workDir = workDir
        )

        assertTrue(prepared.audioTracks.isEmpty())
        val slimText = prepared.slimJsonFile.readText(Charsets.UTF_8)
        assertTrue(slimText.contains("data:image\\/png;base64,iVBORw0KGgo="))
        assertTrue(slimText.contains("my\\u0020image.png"))
        assertFalse(slimText.contains("\\\\u0020"))
    }

    @Test
    fun formatsDurationsAndDbGainsCorrectly() {
        assertEquals(1f, LottieStreamExtractor.dbToLinearGain(0f), 0.001f)
        assertEquals(0f, LottieStreamExtractor.dbToLinearGain(-192f), 0.001f)
        assertEquals(0.1f, LottieStreamExtractor.dbToLinearGain(-20f), 0.005f)
        assertEquals("00:05", MediaUtils.formatTimeMs(5000L))
        assertEquals("01:23", MediaUtils.formatTimeMs(83_000L))
        assertEquals("1:02:03", MediaUtils.formatTimeMs(3_723_000L))
    }
}
