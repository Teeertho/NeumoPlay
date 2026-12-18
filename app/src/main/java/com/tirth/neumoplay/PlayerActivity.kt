package com.tirth.neumoplay

import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.tirth.neumoplay.model.MediaType
import com.tirth.neumoplay.model.RecentItem
import com.tirth.neumoplay.ui.screens.PlayerScreen
import com.tirth.neumoplay.ui.screens.SettingsScreen
import com.tirth.neumoplay.ui.theme.NeumoPlayTheme
import com.tirth.neumoplay.util.MediaUtils

class PlayerActivity : ComponentActivity() {

    private val app by lazy { application as NeumoPlayApp }

    private var activeRequest by mutableStateOf<PlayerRequest?>(null)
    private var attachedAudioUri by mutableStateOf<Uri?>(null)

    private data class PlayerRequest(
        val uri: Uri,
        val displayName: String,
        val mediaType: MediaType,
        val initialPositionMs: Long
    )

    private val openAnotherLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            handleIncomingUri(uri, contentResolver.getType(uri), null, null, 0L)
        }
    }

    private val attachAudioLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            attachedAudioUri = uri
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSystemBars()

        parseIntent(intent)

        val autoRotate = app.settingsRepository.settings.value.autoRotateFullscreen
        requestedOrientation = if (autoRotate) {
            ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
        } else {
            ActivityInfo.SCREEN_ORIENTATION_USER
        }

        setContent {
            val settings by app.settingsRepository.settings.collectAsState()
            var showSettings by remember { mutableStateOf(false) }

            NeumoPlayTheme(darkTheme = settings.darkTheme) {
                val request = activeRequest
                if (showSettings) {
                    SettingsScreen(
                        settings = settings,
                        cacheSizeBytes = remember(showSettings) {
                            MediaUtils.folderSizeBytes(app.lottieCacheRoot())
                        },
                        onBack = {
                            showSettings = false
                            hideSystemBars()
                        },
                        onSkipSecondsChange = app.settingsRepository::setSkipSeconds,
                        onDarkThemeChange = app.settingsRepository::setDarkTheme,
                        onAutoLoopLottieChange = app.settingsRepository::setAutoLoopLottie,
                        onAutoLoopMediaChange = app.settingsRepository::setAutoLoopMedia,
                        onRememberVolumeChange = app.settingsRepository::setRememberVolume,
                        onLottieEngineChange = app.settingsRepository::setLottieEngine,
                        onLottieRenderModeChange = app.settingsRepository::setLottieRenderMode,
                        onShowFrameCounterChange = app.settingsRepository::setShowFrameCounter,
                        onAutoRotateChange = { enabled ->
                            app.settingsRepository.setAutoRotateFullscreen(enabled)
                            requestedOrientation = if (enabled) {
                                ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
                            } else {
                                ActivityInfo.SCREEN_ORIENTATION_USER
                            }
                        },
                        onClearCache = { app.clearLottieCache() }
                    )
                } else if (request != null) {
                    PlayerScreen(
                        mediaUri = request.uri,
                        displayName = request.displayName,
                        mediaType = request.mediaType,
                        initialPositionMs = request.initialPositionMs,
                        settings = settings,
                        externalAudioUri = attachedAudioUri,
                        cacheRootDir = app.lottieCacheRoot(),
                        onBack = { finish() },
                        onOpenSettings = { showSettings = true },
                        onPickExternalAudio = {
                            attachAudioLauncher.launch(arrayOf("audio/*"))
                        },
                        onToggleOrientation = { toggleOrientation() },
                        onVolumeChanged = { v ->
                            if (settings.rememberVolume) {
                                app.settingsRepository.setSavedVolume(v)
                            }
                        },
                        onProgressSave = { pos, dur ->
                            if (request.uri.scheme != "asset") {
                                app.recentFilesRepository.updateProgress(
                                    uriString = request.uri.toString(),
                                    positionMs = pos,
                                    durationMs = dur
                                )
                            }
                        },
                        onOpenAnotherFile = {
                            openAnotherLauncher.launch(
                                arrayOf(
                                    "video/*",
                                    "audio/*",
                                    "application/json",
                                    "text/json",
                                    "application/zip",
                                    "application/octet-stream",
                                    "*/*"
                                )
                            )
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        attachedAudioUri = null
        parseIntent(intent)
        hideSystemBars()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    private fun parseIntent(intent: Intent?) {
        if (intent == null) {
            finish()
            return
        }

        val uri: Uri? = when (intent.action) {
            Intent.ACTION_SEND -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
            }
            else -> intent.data
        }

        if (uri == null) {
            finish()
            return
        }

        val explicitName = intent.getStringExtra(EXTRA_DISPLAY_NAME)
        val explicitType = intent.getStringExtra(EXTRA_MEDIA_TYPE)?.let {
            runCatching { MediaType.valueOf(it) }.getOrNull()
        }
        val initialPos = intent.getLongExtra(EXTRA_INITIAL_POSITION_MS, 0L)
        handleIncomingUri(uri, intent.type ?: contentResolver.getType(uri), explicitType, explicitName, initialPos)
    }

    private fun handleIncomingUri(
        uri: Uri,
        mimeType: String?,
        explicitType: MediaType?,
        explicitName: String?,
        initialPos: Long
    ) {
        val displayName = explicitName ?: MediaUtils.resolveDisplayName(this, uri)
        val mediaType = explicitType ?: MediaUtils.detectMediaType(this, uri, displayName, mimeType)
        val size = MediaUtils.resolveFileSize(this, uri)

        activeRequest = PlayerRequest(
            uri = uri,
            displayName = displayName,
            mediaType = mediaType,
            initialPositionMs = initialPos
        )
        attachedAudioUri = null

        if (uri.scheme != "asset") {
            app.recentFilesRepository.upsert(
                RecentItem(
                    uriString = uri.toString(),
                    displayName = displayName,
                    mediaType = mediaType,
                    mimeType = mimeType,
                    fileSizeBytes = size,
                    lastPositionMs = initialPos
                )
            )
        }
    }

    private fun toggleOrientation() {
        val isCurrentlyLandscape = resources.configuration.orientation ==
            android.content.res.Configuration.ORIENTATION_LANDSCAPE
        requestedOrientation = if (isCurrentlyLandscape) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        } else {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
    }

    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    companion object {
        const val EXTRA_MEDIA_TYPE = "extra_media_type"
        const val EXTRA_DISPLAY_NAME = "extra_display_name"
        const val EXTRA_INITIAL_POSITION_MS = "extra_initial_position_ms"
    }
}
