package com.tirth.neumoplay.ui.components

import android.annotation.SuppressLint
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.tirth.neumoplay.model.FitMode
import com.tirth.neumoplay.model.PreparedLottie
import java.io.File
import java.io.FileInputStream
import java.util.Locale

class WebLottieController internal constructor(private val webView: WebView) {
    private val mainHandler = Handler(Looper.getMainLooper())

    fun play() = eval("window.neumoPlay && window.neumoPlay();")
    fun pause() = eval("window.neumoPause && window.neumoPause();")
    fun seekToMs(ms: Long, playAfter: Boolean) = eval("window.neumoSeekMs && window.neumoSeekMs($ms, $playAfter);")
    fun syncClock(audioMs: Long) = eval("window.neumoSyncClock && window.neumoSyncClock($audioMs);")
    fun setSpeed(speed: Float) = eval("window.neumoSetSpeed && window.neumoSetSpeed($speed);")
    fun setLoop(loop: Boolean) = eval("window.neumoSetLoop && window.neumoSetLoop($loop);")
    fun setFit(fitMode: FitMode) {
        val mode = when (fitMode) {
            FitMode.FIT -> "fit"
            FitMode.FILL -> "fill"
            FitMode.STRETCH -> "stretch"
        }
        eval("window.neumoSetFit && window.neumoSetFit('$mode');")
    }

    private fun eval(js: String) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            webView.evaluateJavascript(js, null)
        } else {
            mainHandler.post { webView.evaluateJavascript(js, null) }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebLottiePlayerView(
    prepared: PreparedLottie,
    renderer: String, // "svg" or "canvas"
    fitMode: FitMode,
    initialPositionMs: Long,
    initialPlaying: Boolean,
    initialSpeed: Float,
    initialLoop: Boolean,
    onControllerReady: (WebLottieController) -> Unit,
    onAnimationReady: (durationMs: Long, totalFrames: Float, frameRate: Float) -> Unit,
    onProgress: (positionMs: Long, frame: Float) -> Unit,
    onComplete: () -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    var pageLoaded by remember(prepared.slimJsonFile, renderer) { mutableStateOf(false) }
    var loadedKey by remember(prepared.slimJsonFile, renderer) { mutableStateOf("") }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val latestReady by rememberUpdatedState(onAnimationReady)
    val latestProgress by rememberUpdatedState(onProgress)
    val latestComplete by rememberUpdatedState(onComplete)
    val latestError by rememberUpdatedState(onError)

    val bridge = remember(prepared.slimJsonFile) {
        object {
            @JavascriptInterface
            fun onReady(durationMs: Long, totalFrames: Double, frameRate: Double, width: Int, height: Int) {
                mainHandler.post {
                    latestReady(durationMs, totalFrames.toFloat(), frameRate.toFloat())
                }
            }

            @JavascriptInterface
            fun onProgress(posMs: Long, frame: Double) {
                mainHandler.post {
                    latestProgress(posMs, frame.toFloat())
                }
            }

            @JavascriptInterface
            fun onComplete() {
                mainHandler.post {
                    latestComplete()
                }
            }

            @JavascriptInterface
            fun onError(msg: String?) {
                mainHandler.post {
                    latestError(msg ?: "Failed to render Lottie animation")
                }
            }
        }
    }

    LaunchedEffect(pageLoaded, prepared.slimJsonFile, renderer) {
        val wv = webViewRef ?: return@LaunchedEffect
        val key = "${prepared.slimJsonFile.absolutePath}|$renderer"
        if (pageLoaded && loadedKey != key) {
            loadedKey = key
            val fitStr = when (fitMode) {
                FitMode.FIT -> "fit"
                FitMode.FILL -> "fill"
                FitMode.STRETCH -> "stretch"
            }
            val hasImgDir = prepared.imageDir != null && prepared.imageDir.exists()
            wv.evaluateJavascript(
                "window.neumoLoad('$renderer', '$fitStr', $initialPositionMs, $initialPlaying, $initialSpeed, $initialLoop, $hasImgDir);",
                null
            )
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.let { wv ->
                runCatching {
                    wv.evaluateJavascript("window.neumoDestroy && window.neumoDestroy();", null)
                    wv.removeJavascriptInterface("AndroidBridge")
                    wv.stopLoading()
                    wv.destroy()
                }
            }
            webViewRef = null
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                setBackgroundColor(Color.TRANSPARENT)
                setLayerType(View.LAYER_TYPE_HARDWARE, null)
                isHorizontalScrollBarEnabled = false
                isVerticalScrollBarEnabled = false
                overScrollMode = View.OVER_SCROLL_NEVER

                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    allowFileAccess = false
                    allowContentAccess = false
                    cacheMode = WebSettings.LOAD_NO_CACHE
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    mediaPlaybackRequiresUserGesture = false
                    setSupportZoom(false)
                    builtInZoomControls = false
                    displayZoomControls = false
                }

                addJavascriptInterface(bridge, "AndroidBridge")

                webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): WebResourceResponse? {
                        val url = request?.url ?: return null
                        if (url.host != VIRTUAL_HOST) return null

                        val corsHeaders = mapOf(
                            "Access-Control-Allow-Origin" to "*",
                            "Cache-Control" to "no-store"
                        )

                        return when (val path = url.path.orEmpty()) {
                            "/index.html", "/" -> {
                                val stream = context.assets.open("lottie_player.html")
                                WebResourceResponse("text/html", "UTF-8", 200, "OK", corsHeaders, stream)
                            }
                            "/lottie.min.js" -> {
                                val stream = context.assets.open("lottie.min.js")
                                WebResourceResponse("application/javascript", "UTF-8", 200, "OK", corsHeaders, stream)
                            }
                            "/animation.json" -> {
                                val f = prepared.slimJsonFile
                                if (!f.exists()) {
                                    WebResourceResponse("text/plain", "UTF-8", 404, "Not Found", corsHeaders, null)
                                } else {
                                    WebResourceResponse(
                                        "application/json",
                                        "UTF-8",
                                        200,
                                        "OK",
                                        corsHeaders,
                                        FileInputStream(f)
                                    )
                                }
                            }
                            else -> {
                                if (path.startsWith("/images/") && prepared.imageDir != null) {
                                    val rel = path.removePrefix("/images/")
                                    val root = prepared.imageDir.canonicalPath + File.separator
                                    val target = File(prepared.imageDir, rel)
                                    if (target.canonicalPath.startsWith(root) && target.exists() && target.isFile) {
                                        val mime = mimeForImage(target.name)
                                        return WebResourceResponse(
                                            mime,
                                            null,
                                            200,
                                            "OK",
                                            corsHeaders,
                                            FileInputStream(target)
                                        )
                                    }
                                }
                                WebResourceResponse("text/plain", "UTF-8", 404, "Not Found", corsHeaders, null)
                            }
                        }
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        if (url?.startsWith("https://$VIRTUAL_HOST") == true) {
                            pageLoaded = true
                        }
                    }
                }

                webViewRef = this
                onControllerReady(WebLottieController(this))
                loadUrl("https://$VIRTUAL_HOST/index.html")
            }
        },
        update = { view ->
            webViewRef = view
        }
    )
}

private fun mimeForImage(name: String): String {
    return when (name.substringAfterLast('.', "").lowercase(Locale.US)) {
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "webp" -> "image/webp"
        "gif" -> "image/gif"
        "svg" -> "image/svg+xml"
        else -> "application/octet-stream"
    }
}

private const val VIRTUAL_HOST = "neumoplay.local"
