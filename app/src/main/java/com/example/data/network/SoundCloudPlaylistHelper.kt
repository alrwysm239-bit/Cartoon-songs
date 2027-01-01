package com.example.data.network

import com.example.data.model.SoundCloudTrackPreview
import com.example.ui.components.isValidSoundCloudUrl
import com.example.ui.components.normalizeSoundCloudUrl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

object SoundCloudPlaylistHelper {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    /**
     * Resolves short SoundCloud links (on.soundcloud.com / snd.sc) to their canonical URL
     * without extracting or downloading any audio stream.
     */
    suspend fun resolvePlaylistUrl(rawUrl: String): Result<String> = withContext(Dispatchers.IO) {
        val trimmed = rawUrl.trim()
        if (!isValidSoundCloudUrl(trimmed)) {
            return@withContext Result.failure(
                IllegalArgumentException("يرجى إدخال رابط قائمة تشغيل SoundCloud صحيح (https://soundcloud.com/...)")
            )
        }
        val lower = trimmed.lowercase()
        val needsResolve = lower.contains("on.soundcloud.com") || lower.contains("snd.sc")
        if (!needsResolve) return@withContext Result.success(trimmed)

        runCatching {
            val req = Request.Builder()
                .url(trimmed)
                .header("User-Agent", "Mozilla/5.0")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val resolved = resp.request.url.toString()
                if (isValidSoundCloudUrl(resolved)) resolved else trimmed
            }
        }.recover { trimmed }
    }

    /**
     * Builds the minimal official SoundCloud Widget HTML page used solely to invoke
     * the official `SC.Widget.getSounds()` API and wait until every track's metadata is loaded.
     */
    fun buildWidgetScannerHtml(playlistUrl: String): String {
        val encodedUrl = URLEncoder.encode(playlistUrl.trim(), "UTF-8")
        val iframeSrc = "https://w.soundcloud.com/player/?url=$encodedUrl" +
            "&auto_play=false" +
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
              <meta name="viewport" content="width=device-width, initial-scale=1.0" />
              <meta name="referrer" content="strict-origin-when-cross-origin" />
              <style>
                html, body { margin: 0; padding: 0; width: 100%; height: 100%; background: #14141B; overflow: hidden; }
                iframe { width: 100%; height: 100%; border: 0; }
              </style>
              <script src="https://w.soundcloud.com/player/api.js"></script>
            </head>
            <body>
              <iframe id="sc-scanner" scrolling="no" frameborder="no" src="$iframeSrc"></iframe>
              <script>
                var widget = null;
                var finished = false;
                var attempts = 0;
                var maxAttempts = 24;
                var lastComplete = -1;
                var stableCount = 0;

                function isTrackComplete(t) {
                  if (!t) return false;
                  var hasTitle = typeof t.title === 'string' && t.title.trim().length > 0;
                  var hasUrl = typeof t.permalink_url === 'string' && t.permalink_url.trim().length > 0;
                  return hasTitle && hasUrl;
                }

                function sanitizeSounds(sounds) {
                  var out = [];
                  for (var i = 0; i < sounds.length; i++) {
                    var s = sounds[i];
                    if (!s) continue;
                    var title = (typeof s.title === 'string') ? s.title.trim() : '';
                    var url = (typeof s.permalink_url === 'string') ? s.permalink_url.trim() : '';
                    var art = (typeof s.artwork_url === 'string' && s.artwork_url.trim().length > 0)
                      ? s.artwork_url.trim()
                      : (s.user && typeof s.user.avatar_url === 'string' ? s.user.avatar_url.trim() : '');
                    var dur = Number(s.duration || s.full_duration || 0) || 0;
                    var id = (s.id !== undefined && s.id !== null) ? String(s.id) : String(i);
                    if (title.length > 0 && url.length > 0) {
                      out.push({
                        id: id,
                        title: title,
                        permalink_url: url,
                        artwork_url: art,
                        duration: dur
                      });
                    }
                  }
                  return out;
                }

                function pollSounds() {
                  if (finished || !widget) return;
                  attempts++;
                  try {
                    widget.getSounds(function(sounds) {
                      if (finished) return;
                      if (!Array.isArray(sounds) || sounds.length === 0) {
                        if (attempts >= maxAttempts) {
                          finished = true;
                          if (window.SCScannerBridge) {
                            SCScannerBridge.onError('لم يتم العثور على مقاطع في قائمة SoundCloud أو القائمة خاصة');
                          }
                        } else {
                          setTimeout(pollSounds, 800);
                        }
                        return;
                      }

                      var total = sounds.length;
                      var complete = 0;
                      for (var i = 0; i < total; i++) {
                        if (isTrackComplete(sounds[i])) complete++;
                      }

                      if (window.SCScannerBridge) {
                        SCScannerBridge.onProgress(complete, total);
                      }

                      if (complete === total) {
                        finished = true;
                        var clean = sanitizeSounds(sounds);
                        if (window.SCScannerBridge) {
                          SCScannerBridge.onComplete(JSON.stringify(clean));
                        }
                        return;
                      }

                      if (complete === lastComplete && complete > 0) {
                        stableCount++;
                      } else {
                        lastComplete = complete;
                        stableCount = 0;
                      }

                      // Nudge widget to ensure SoundCloud finishes hydrating metadata stubs
                      if (attempts === 2 && complete < total && typeof widget.skip === 'function') {
                        try {
                          // Stay muted and do not auto-play audio
                          widget.setVolume(0);
                        } catch (e) {}
                      }

                      if (attempts >= maxAttempts || (complete > 0 && stableCount >= 6)) {
                        finished = true;
                        var partial = sanitizeSounds(sounds);
                        if (partial.length > 0 && window.SCScannerBridge) {
                          SCScannerBridge.onComplete(JSON.stringify(partial));
                        } else if (window.SCScannerBridge) {
                          SCScannerBridge.onError('تعذر اكتمال بيانات مقاطع قائمة SoundCloud');
                        }
                        return;
                      }

                      setTimeout(pollSounds, 800);
                    });
                  } catch (err) {
                    if (attempts >= maxAttempts) {
                      finished = true;
                      if (window.SCScannerBridge) {
                        SCScannerBridge.onError('تعذر قراءة بيانات قائمة SoundCloud');
                      }
                    } else {
                      setTimeout(pollSounds, 800);
                    }
                  }
                }

                function boot() {
                  if (typeof SC === 'undefined' || !SC.Widget) {
                    attempts++;
                    if (attempts >= maxAttempts) {
                      if (window.SCScannerBridge) {
                        SCScannerBridge.onError('تعذر تحميل SoundCloud Widget API');
                      }
                      return;
                    }
                    setTimeout(boot, 350);
                    return;
                  }
                  var iframe = document.getElementById('sc-scanner');
                  widget = SC.Widget(iframe);
                  widget.bind(SC.Widget.Events.READY, function() {
                    pollSounds();
                  });
                  widget.bind(SC.Widget.Events.ERROR, function() {
                    if (!finished) {
                      finished = true;
                      if (window.SCScannerBridge) {
                        SCScannerBridge.onError('الرابط غير صالح أو القائمة غير متاحة للتضمين');
                      }
                    }
                  });
                  // Fallback kick in case READY already fired before bind completed
                  setTimeout(function() {
                    if (!finished && attempts === 0) pollSounds();
                  }, 1500);
                }

                boot();
              </script>
            </body>
            </html>
        """.trimIndent()
    }

    fun parseWidgetSoundsJson(
        rawJson: String,
        existingNormalizedTrackUrls: Set<String>,
    ): List<SoundCloudTrackPreview> {
        val arr = runCatching { JSONArray(rawJson) }.getOrNull() ?: return emptyList()
        val seenInPlaylist = mutableSetOf<String>()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val title = obj.optString("title", "").trim()
                val permalinkUrl = obj.optString("permalink_url", "").trim()
                if (title.isBlank() || !isValidSoundCloudUrl(permalinkUrl)) continue

                val normalized = normalizeSoundCloudUrl(permalinkUrl)
                val isDuplicate = normalized in existingNormalizedTrackUrls || !seenInPlaylist.add(normalized)
                val rawArt = obj.optString("artwork_url", "").trim()
                val upgradedArt = upgradeArtworkUrl(rawArt)
                val durationMs = obj.optLong("duration", 0L).coerceAtLeast(0L)
                val trackId = obj.optString("id", "sc-$i").ifBlank { "sc-$i" }

                add(
                    SoundCloudTrackPreview(
                        id = "${trackId}_$i",
                        title = title,
                        artworkUrl = upgradedArt,
                        trackUrl = permalinkUrl,
                        durationMs = durationMs,
                        isDuplicate = isDuplicate,
                        isSelected = !isDuplicate,
                    )
                )
            }
        }
    }

    private fun upgradeArtworkUrl(url: String): String {
        if (url.isBlank() || !url.startsWith("http")) return ""
        return url
            .replace("http://", "https://")
            .replace("-large.", "-t500x500.")
            .replace("-small.", "-t500x500.")
            .replace("-badge.", "-t500x500.")
    }
}
