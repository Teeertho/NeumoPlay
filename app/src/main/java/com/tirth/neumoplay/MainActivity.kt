package com.tirth.neumoplay

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.tirth.neumoplay.model.MediaType
import com.tirth.neumoplay.model.RecentItem
import com.tirth.neumoplay.ui.screens.HomeScreen
import com.tirth.neumoplay.ui.screens.SettingsScreen
import com.tirth.neumoplay.ui.theme.NeumoPlayTheme
import com.tirth.neumoplay.util.MediaUtils

class MainActivity : ComponentActivity() {

    private val app by lazy { application as NeumoPlayApp }

    private val openFileLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            takeReadPermission(uri)
            launchPlayer(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            val settings by app.settingsRepository.settings.collectAsState()
            val recents by app.recentFilesRepository.items.collectAsState()
            var showSettings by remember { mutableStateOf(false) }

            LaunchedEffect(settings.darkTheme) {
                val style = if (settings.darkTheme) {
                    SystemBarStyle.dark(Color.Transparent.toArgb())
                } else {
                    SystemBarStyle.light(
                        Color.Transparent.toArgb(),
                        Color.Transparent.toArgb()
                    )
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            NeumoPlayTheme(darkTheme = settings.darkTheme) {
                if (showSettings) {
                    SettingsScreen(
                        settings = settings,
                        cacheSizeBytes = remember(showSettings) {
                            MediaUtils.folderSizeBytes(app.lottieCacheRoot())
                        },
                        onBack = { showSettings = false },
                        onSkipSecondsChange = app.settingsRepository::setSkipSeconds,
                        onDarkThemeChange = app.settingsRepository::setDarkTheme,
                        onAutoLoopLottieChange = app.settingsRepository::setAutoLoopLottie,
                        onAutoLoopMediaChange = app.settingsRepository::setAutoLoopMedia,
                        onRememberVolumeChange = app.settingsRepository::setRememberVolume,
                        onLottieEngineChange = app.settingsRepository::setLottieEngine,
                        onLottieRenderModeChange = app.settingsRepository::setLottieRenderMode,
                        onShowFrameCounterChange = app.settingsRepository::setShowFrameCounter,
                        onAutoRotateChange = app.settingsRepository::setAutoRotateFullscreen,
                        onClearCache = { app.clearLottieCache() }
                    )
                } else {
                    HomeScreen(
                        recentItems = recents,
                        onPickAnyFile = {
                            openFileLauncher.launch(
                                arrayOf(
                                    "video/*",
                                    "audio/*",
                                    "application/json",
                                    "text/json",
                                    "application/octet-stream",
                                    "application/zip",
                                    "*/*"
                                )
                            )
                        },
                        onPickLottie = {
                            openFileLauncher.launch(
                                arrayOf(
                                    "application/json",
                                    "text/json",
                                    "application/zip",
                                    "application/octet-stream",
                                    "*/*"
                                )
                            )
                        },
                        onPickVideo = {
                            openFileLauncher.launch(arrayOf("video/*"))
                        },
                        onPickAudio = {
                            openFileLauncher.launch(arrayOf("audio/*"))
                        },
                        onOpenDemoLottie = {
                            val demoUri = Uri.parse("asset:///sample_demo.json")
                            launchPlayer(
                                uri = demoUri,
                                explicitType = MediaType.LOTTIE,
                                explicitName = "NeumoPlay Demo Orbit.json"
                            )
                        },
                        onOpenRecent = { item ->
                            launchPlayer(
                                uri = Uri.parse(item.uriString),
                                explicitType = item.mediaType,
                                explicitName = item.displayName,
                                resumePositionMs = if (item.durationMs > 0L && item.lastPositionMs < item.durationMs - 1500L) {
                                    item.lastPositionMs
                                } else 0L
                            )
                        },
                        onRemoveRecent = { uriStr ->
                            app.recentFilesRepository.remove(uriStr)
                        },
                        onClearRecents = {
                            app.recentFilesRepository.clearAll()
                        },
                        onOpenSettings = { showSettings = true }
                    )
                }
            }
        }
    }

    private fun takeReadPermission(uri: Uri) {
        runCatching {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
    }

    private fun launchPlayer(
        uri: Uri,
        explicitType: MediaType? = null,
        explicitName: String? = null,
        resumePositionMs: Long = 0L
    ) {
        val intent = Intent(this, PlayerActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = uri
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            explicitType?.let { putExtra(PlayerActivity.EXTRA_MEDIA_TYPE, it.name) }
            explicitName?.let { putExtra(PlayerActivity.EXTRA_DISPLAY_NAME, it) }
            if (resumePositionMs > 0L) {
                putExtra(PlayerActivity.EXTRA_INITIAL_POSITION_MS, resumePositionMs)
            }
        }
        startActivity(intent)
    }
}
