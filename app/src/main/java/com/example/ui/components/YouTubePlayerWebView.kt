package com.example.ui.components

import android.annotation.SuppressLint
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

private val safeVideoIdRegex = Regex("^[a-zA-Z0-9_-]{11}$")

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubePlayerWebView(
    videoId: String,
    shouldAutoPlay: Boolean,
    initialSeekSeconds: Float = 0f,
    playPauseCommandId: Long,
    targetPlayingState: Boolean,
    seekCommandId: Long,
    pendingSeekSeconds: Float,
    volumeFraction: Float = 1f,
    onStateChanged: (playing: Boolean, currentSeconds: Float, durationSeconds: Float) -> Unit,
    onEnded: () -> Unit,
    onError: (Int) -> Unit,
    onLifecyclePause: () -> Unit,
    onExternalLinkRequested: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val sanitizedVideoId = remember(videoId) {
        if (safeVideoIdRegex.matches(videoId)) videoId else ""
    }

    if (sanitizedVideoId.isEmpty()) {
        Box(
            modifier = modifier.background(Color(0xFF05050A)),
            contentAlignment = Alignment.Center,
        ) {
            Text("معرّف الفيديو غير صالح", color = Color.White)
        }
        return
    }

    val currentOnStateChanged by rememberUpdatedState(onStateChanged)
    val currentOnEnded by rememberUpdatedState(onEnded)
    val currentOnError by rememberUpdatedState(onError)
    val currentOnLifecyclePause by rememberUpdatedState(onLifecyclePause)
    val currentOnExternalLinkRequested by rememberUpdatedState(onExternalLinkRequested)

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var loadedVideoId by remember { mutableStateOf("") }
    var isPlayerReady by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                // Strictly no background playback
                webViewRef?.evaluateJavascript("if(window.appSetPlaying) window.appSetPlaying(false);", null)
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
                evaluateJavascript("if(window.appSetPlaying) window.appSetPlaying(false);", null)
                stopLoading()
                destroy()
            }
            webViewRef = null
        }
    }

    // Load new video when videoId changes after initial ready
    LaunchedEffect(sanitizedVideoId, isPlayerReady) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (isPlayerReady && loadedVideoId != sanitizedVideoId) {
            loadedVideoId = sanitizedVideoId
            val startSec = initialSeekSeconds.toInt().coerceAtLeast(0)
            val js = "if(window.appLoadVideo) window.appLoadVideo('$sanitizedVideoId', $shouldAutoPlay, $startSec);"
            wv.evaluateJavascript(js, null)
        }
    }

    // Handle explicit Play/Pause button commands
    LaunchedEffect(playPauseCommandId) {
        if (playPauseCommandId > 0L) {
            webViewRef?.evaluateJavascript(
                "if(window.appSetPlaying) window.appSetPlaying($targetPlayingState);",
                null,
            )
        }
    }

    // Handle Seek bar commands
    LaunchedEffect(seekCommandId) {
        if (seekCommandId > 0L) {
            webViewRef?.evaluateJavascript(
                "if(window.appSeekTo) window.appSeekTo($pendingSeekSeconds);",
                null,
            )
        }
    }

    // Handle Volume fade-out commands (e.g., sleep timer fade-out)
    LaunchedEffect(volumeFraction, isPlayerReady) {
        if (isPlayerReady) {
            val volPct = (volumeFraction.coerceIn(0f, 1f) * 100f).toInt()
            webViewRef?.evaluateJavascript(
                "if(window.appSetVolume) window.appSetVolume($volPct);",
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
                setBackgroundColor(android.graphics.Color.parseColor("#05050A"))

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
                        // Allow official YouTube embed/player subframes inside the WebView
                        val allowed = host.endsWith("youtube.com") ||
                            host.endsWith("youtube-nocookie.com") ||
                            host.endsWith("ytimg.com") ||
                            host.endsWith("googlevideo.com") ||
                            host == "anasheed.app"
                        return !allowed
                    }
                }

                val bridge = object {
                    @JavascriptInterface
                    fun onReady() {
                        post { isPlayerReady = true }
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
                    fun onError(code: Int) {
                        post { currentOnError(code) }
                    }
                }
                addJavascriptInterface(bridge, "AndroidBridge")

                loadedVideoId = sanitizedVideoId
                val html = buildYouTubeIframeHtml(
                    initialVideoId = sanitizedVideoId,
                    autoPlay = shouldAutoPlay,
                    startSeconds = initialSeekSeconds.toInt().coerceAtLeast(0),
                )
                // Critical: HTTPS baseUrl matching origin & strict-origin-when-cross-origin referrer avoids YouTube Error 153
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

private fun buildYouTubeIframeHtml(
    initialVideoId: String,
    autoPlay: Boolean,
    startSeconds: Int,
): String {
    val autoPlayInt = if (autoPlay) 1 else 0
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
              background: #05050A;
              overflow: hidden;
            }
            #player {
              width: 100%;
              height: 100%;
            }
          </style>
        </head>
        <body>
          <div id="player"></div>
          <script>
            var tag = document.createElement('script');
            tag.src = "https://www.youtube.com/iframe_api";
            var firstScriptTag = document.getElementsByTagName('script')[0];
            firstScriptTag.parentNode.insertBefore(tag, firstScriptTag);

            var player = null;
            var pollTimer = null;

            function onYouTubeIframeAPIReady() {
              player = new YT.Player('player', {
                width: '100%',
                height: '100%',
                videoId: '$initialVideoId',
                host: 'https://www.youtube.com',
                playerVars: {
                  autoplay: $autoPlayInt,
                  start: $startSeconds,
                  playsinline: 1,
                  rel: 0,
                  controls: 1,
                  fs: 1,
                  enablejsapi: 1,
                  origin: 'https://anasheed.app'
                },
                events: {
                  onReady: function(event) {
                    if (window.AndroidBridge) {
                      AndroidBridge.onReady();
                    }
                    if ($autoPlayInt === 1) {
                      event.target.playVideo();
                    }
                    startPolling();
                  },
                  onStateChange: function(event) {
                    if (event.data === YT.PlayerState.ENDED) {
                      if (window.AndroidBridge) AndroidBridge.onEnded();
                    } else {
                      emitProgress();
                    }
                  },
                  onError: function(event) {
                    if (window.AndroidBridge) AndroidBridge.onError(event.data || 0);
                  }
                }
              });
            }

            function emitProgress() {
              if (!player || typeof player.getPlayerState !== 'function') return;
              var state = player.getPlayerState();
              var playing = (state === YT.PlayerState.PLAYING || state === YT.PlayerState.BUFFERING);
              var cur = Number(player.getCurrentTime ? player.getCurrentTime() : 0) || 0;
              var dur = Number(player.getDuration ? player.getDuration() : 0) || 0;
              if (window.AndroidBridge) {
                AndroidBridge.onProgress(playing, cur, dur);
              }
            }

            function startPolling() {
              if (pollTimer) clearInterval(pollTimer);
              pollTimer = setInterval(emitProgress, 500);
            }

            window.appSetPlaying = function(shouldPlay) {
              if (!player) return;
              if (shouldPlay) {
                player.playVideo();
              } else {
                player.pauseVideo();
              }
              emitProgress();
            };

            window.appSeekTo = function(seconds) {
              if (!player || typeof player.seekTo !== 'function') return;
              player.seekTo(seconds, true);
              emitProgress();
            };

            window.appSetVolume = function(volPercent) {
              if (!player || typeof player.setVolume !== 'function') return;
              player.setVolume(Math.max(0, Math.min(100, Number(volPercent) || 0)));
            };

            window.appLoadVideo = function(vid, autoPlay, startSec) {
              if (!player) return;
              var sec = Number(startSec) || 0;
              if (autoPlay) {
                player.loadVideoById({ videoId: vid, startSeconds: sec });
              } else {
                player.cueVideoById({ videoId: vid, startSeconds: sec });
              }
            };
          </script>
        </body>
        </html>
    """.trimIndent()
}
