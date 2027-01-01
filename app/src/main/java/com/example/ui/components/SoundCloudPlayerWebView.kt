package com.example.ui.components

import android.annotation.SuppressLint
import android.net.Uri
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.net.URLEncoder

fun isValidSoundCloudUrl(raw: String): Boolean {
    val trimmed = raw.trim()
    val uri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return false
    val scheme = uri.scheme?.lowercase().orEmpty()
    val host = uri.host?.lowercase().orEmpty()
    if (scheme != "https" && scheme != "http") return false
    return host == "soundcloud.com" ||
        host.endsWith(".soundcloud.com") ||
        host == "snd.sc"
}

fun normalizeSoundCloudUrl(raw: String): String {
    val trimmed = raw.trim()
    val uri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return trimmed.lowercase()
    val scheme = "https"
    val host = uri.host?.lowercase().orEmpty().removePrefix("m.")
    val path = uri.path.orEmpty().trimEnd('/')
    return if (host.isNotBlank() && path.isNotBlank()) "$scheme://$host$path" else trimmed.lowercase()
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SoundCloudPlayerWebView(
    trackUrl: String,
    shouldAutoPlay: Boolean,
    playPauseCommandId: Long,
    targetPlayingState: Boolean,
    seekCommandId: Long,
    pendingSeekSeconds: Float,
    volumeFraction: Float = 1f,
    onStateChanged: (playing: Boolean, currentSeconds: Float, durationSeconds: Float) -> Unit,
    onEnded: () -> Unit,
    onError: (String) -> Unit,
    onLifecyclePause: () -> Unit,
    onExternalLinkRequested: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val safeTrackUrl = remember(trackUrl) {
        if (isValidSoundCloudUrl(trackUrl)) trackUrl.trim() else ""
    }

    if (safeTrackUrl.isEmpty()) {
        Box(
            modifier = modifier.background(Color(0xFF14141B)),
            contentAlignment = Alignment.Center,
        ) {
            Text("رابط SoundCloud غير صالح", color = Color.White)
        }
        return
    }

    val currentOnStateChanged by rememberUpdatedState(onStateChanged)
    val currentOnEnded by rememberUpdatedState(onEnded)
    val currentOnError by rememberUpdatedState(onError)
    val currentOnLifecyclePause by rememberUpdatedState(onLifecyclePause)
    val currentOnExternalLinkRequested by rememberUpdatedState(onExternalLinkRequested)

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var isWidgetReady by remember { mutableStateOf(false) }
    var loadedTrackUrl by remember { mutableStateOf("") }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                // Strictly stop SoundCloud in background — official visible widget only
                webViewRef?.evaluateJavascript("if(window.scSetPlaying) window.scSetPlaying(false);", null)
                webViewRef?.onPause()
                currentOnLifecyclePause()
            } else if (event == Lifecycle.Event.ON_RESUME) {
                webViewRef?.onResume()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            webViewRef?.apply {
                evaluateJavascript("if(window.scSetPlaying) window.scSetPlaying(false);", null)
                stopLoading()
                destroy()
            }
            webViewRef = null
        }
    }

    LaunchedEffect(safeTrackUrl, isWidgetReady) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (isWidgetReady && loadedTrackUrl != safeTrackUrl) {
            loadedTrackUrl = safeTrackUrl
            val encoded = safeTrackUrl.replace("\\", "\\\\").replace("'", "\\'")
            wv.evaluateJavascript("if(window.scLoadTrack) window.scLoadTrack('$encoded', $shouldAutoPlay);", null)
        }
    }

    LaunchedEffect(playPauseCommandId) {
        if (playPauseCommandId > 0L) {
            webViewRef?.evaluateJavascript(
                "if(window.scSetPlaying) window.scSetPlaying($targetPlayingState);",
                null,
            )
        }
    }

    LaunchedEffect(seekCommandId) {
        if (seekCommandId > 0L) {
            val ms = (pendingSeekSeconds.coerceAtLeast(0f) * 1000f).toLong()
            webViewRef?.evaluateJavascript(
                "if(window.scSeekToMs) window.scSeekToMs($ms);",
                null,
            )
        }
    }

    LaunchedEffect(volumeFraction, isWidgetReady) {
        if (isWidgetReady) {
            val volPct = (volumeFraction.coerceIn(0f, 1f) * 100f).toInt()
            webViewRef?.evaluateJavascript(
                "if(window.scSetVolume) window.scSetVolume($volPct);",
                null,
            )
        }
    }

    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { context ->
            WebView(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                setBackgroundColor(android.graphics.Color.parseColor("#14141B"))

                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    mediaPlaybackRequiresUserGesture = false
                    allowFileAccess = false
                    allowContentAccess = false
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    useWideViewPort = true
                    loadWithOverviewMode = true
                }

                webChromeClient = WebChromeClient()
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?,
                    ): Boolean {
                        val uri = request?.url ?: return true
                        val scheme = uri.scheme?.lowercase().orEmpty()
                        val host = uri.host?.lowercase().orEmpty()
                        if (request.isForMainFrame && (scheme == "https" || scheme == "http") && host != "anasheed.app") {
                            currentOnExternalLinkRequested?.invoke(uri.toString())
                            return true
                        }
                        val allowed = host == "soundcloud.com" ||
                            host.endsWith(".soundcloud.com") ||
                            host.endsWith(".sndcdn.com") ||
                            host == "sndcdn.com" ||
                            host == "anasheed.app"
                        return !allowed
                    }
                }

                val bridge = object {
                    @JavascriptInterface
                    fun onReady() {
                        post { isWidgetReady = true }
                    }

                    @JavascriptInterface
                    fun onProgress(playing: Boolean, currentSec: Float, durationSec: Float) {
                        post { currentOnStateChanged(playing, currentSec, durationSec) }
                    }

                    @JavascriptInterface
                    fun onEnded() {
                        post { currentOnEnded() }
                    }

                    @JavascriptInterface
                    fun onError(msg: String) {
                        post { currentOnError(msg.ifBlank { "تعذر تشغيل مقطع SoundCloud" }) }
                    }
                }
                addJavascriptInterface(bridge, "SoundCloudBridge")

                loadedTrackUrl = safeTrackUrl
                val html = buildSoundCloudWidgetHtml(
                    initialTrackUrl = safeTrackUrl,
                    autoPlay = shouldAutoPlay,
                )
                loadDataWithBaseURL(
                    "https://anasheed.app/",
                    html,
                    "text/html",
                    "UTF-8",
                    null,
                )
                webViewRef = this
            }
        },
    )
}

private fun buildSoundCloudWidgetHtml(
    initialTrackUrl: String,
    autoPlay: Boolean,
): String {
    val encodedUrl = URLEncoder.encode(initialTrackUrl, "UTF-8")
    val autoPlayStr = if (autoPlay) "true" else "false"
    val iframeSrc = "https://w.soundcloud.com/player/?url=$encodedUrl" +
        "&auto_play=$autoPlayStr" +
        "&hide_related=true" +
        "&show_comments=false" +
        "&show_user=true" +
        "&show_reposts=false" +
        "&show_teaser=false" +
        "&visual=true"
    return """
        <!DOCTYPE html>
        <html lang="ar" dir="rtl">
        <head>
          <meta charset="utf-8" />
          <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
          <meta name="referrer" content="strict-origin-when-cross-origin" />
          <style>
            html, body {
              margin: 0;
              padding: 0;
              width: 100%;
              height: 100%;
              background: #14141B;
              overflow: hidden;
            }
            iframe {
              width: 100%;
              height: 100%;
              border: 0;
            }
          </style>
          <script src="https://w.soundcloud.com/player/api.js"></script>
        </head>
        <body>
          <iframe
            id="sc-widget"
            allow="autoplay"
            scrolling="no"
            frameborder="no"
            src="$iframeSrc">
          </iframe>
          <script>
            var iframe = document.getElementById('sc-widget');
            var widget = null;
            var isPlaying = false;
            var durationSec = 0;
            var positionSec = 0;

            function notifyProgress() {
              if (window.SoundCloudBridge) {
                SoundCloudBridge.onProgress(isPlaying, positionSec, durationSec);
              }
            }

            function initWidget() {
              if (typeof SC === 'undefined' || !SC.Widget) {
                setTimeout(initWidget, 250);
                return;
              }
              widget = SC.Widget(iframe);
              widget.bind(SC.Widget.Events.READY, function() {
                widget.getDuration(function(d) {
                  durationSec = (Number(d) || 0) / 1000.0;
                  notifyProgress();
                });
                if (window.SoundCloudBridge) SoundCloudBridge.onReady();
                if ($autoPlayStr) {
                  widget.play();
                }
              });
              widget.bind(SC.Widget.Events.PLAY, function() {
                isPlaying = true;
                widget.getDuration(function(d) {
                  if (d > 0) durationSec = Number(d) / 1000.0;
                  notifyProgress();
                });
                notifyProgress();
              });
              widget.bind(SC.Widget.Events.PAUSE, function() {
                isPlaying = false;
                notifyProgress();
              });
              widget.bind(SC.Widget.Events.PLAY_PROGRESS, function(data) {
                if (data && typeof data.currentPosition === 'number') {
                  positionSec = data.currentPosition / 1000.0;
                }
                isPlaying = true;
                notifyProgress();
              });
              widget.bind(SC.Widget.Events.FINISH, function() {
                isPlaying = false;
                notifyProgress();
                if (window.SoundCloudBridge) SoundCloudBridge.onEnded();
              });
              widget.bind(SC.Widget.Events.ERROR, function() {
                isPlaying = false;
                if (window.SoundCloudBridge) {
                  SoundCloudBridge.onError('تعذر تحميل مقطع SoundCloud');
                }
              });
            }

            initWidget();

            window.scSetPlaying = function(play) {
              if (!widget) return;
              if (play) {
                widget.play();
              } else {
                widget.pause();
                isPlaying = false;
                notifyProgress();
              }
            };

            window.scSeekToMs = function(ms) {
              if (!widget) return;
              var target = Math.max(0, Number(ms) || 0);
              widget.seekTo(target);
              positionSec = target / 1000.0;
              notifyProgress();
            };

            window.scSetVolume = function(vol) {
              if (!widget) return;
              widget.setVolume(Math.max(0, Math.min(100, Number(vol) || 0)));
            };

            window.scLoadTrack = function(url, autoPlay) {
              if (!widget) return;
              isPlaying = !!autoPlay;
              positionSec = 0;
              durationSec = 0;
              widget.load(url, {
                auto_play: !!autoPlay,
                hide_related: true,
                show_comments: false,
                show_user: true,
                show_reposts: false,
                show_teaser: false,
                visual: true
              });
            };
          </script>
        </body>
        </html>
    """.trimIndent()
}
