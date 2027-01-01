package com.example.data.model

import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class LyricsLanguage(val labelAr: String, val labelEn: String) {
    BOTH("اللغتان", "Both"),
    ARABIC("عربي", "Arabic"),
    ENGLISH("إنجليزي", "English"),
}

@Immutable
data class LyricLine(
    val id: String = UUID.randomUUID().toString(),
    val timestampMs: Long? = null,
    val text: String,
)

object SyncedLyricsHelper {
    private val lrcLineRegex = Regex("""^\[(\d{1,2}):(\d{2})(?:[.,](\d{1,3}))?]\s*(.*)$""")
    private val timestampOnlyRegex = Regex("""^(\d{1,2}):(\d{2})(?:[.,](\d{1,3}))?$""")

    fun normalizeDigitsToAscii(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '٠'..'٩' -> sb.append(('0' + (ch - '٠')))
                in '۰'..'۹' -> sb.append(('0' + (ch - '۰')))
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatTimestampMmSs(ms: Long): String {
        val totalSeconds = (ms.coerceAtLeast(0L) / 1000L).toInt()
        val mins = totalSeconds / 60
        val secs = totalSeconds % 60
        return "%02d:%02d".format(mins, secs)
    }

    fun parseTimestampMmSs(raw: String): Long? {
        val clean = normalizeDigitsToAscii(raw.trim()).removePrefix("[").removeSuffix("]").trim()
        if (clean.isEmpty()) return null
        val match = timestampOnlyRegex.matchEntire(clean) ?: return null
        val mins = match.groupValues[1].toLongOrNull() ?: return null
        val secs = match.groupValues[2].toLongOrNull() ?: return null
        val fracRaw = match.groupValues[3]
        val millis = when (fracRaw.length) {
            0 -> 0L
            1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
            2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
            else -> fracRaw.take(3).toLongOrNull() ?: 0L
        }
        return ((mins * 60L) + secs) * 1000L + millis
    }

    fun parseLyricsLines(rawLyrics: String?, syncedJson: String? = null): List<LyricLine> {
        if (!syncedJson.isNullOrBlank()) {
            val fromJson = parseSyncedJson(syncedJson)
            if (fromJson.isNotEmpty()) return fromJson
        }
        return parseFromText(rawLyrics.orEmpty())
    }

    fun parseFromText(rawText: String): List<LyricLine> {
        if (rawText.isBlank()) return emptyList()
        return rawText
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapIndexed { idx, line ->
                val normalized = normalizeDigitsToAscii(line)
                val match = lrcLineRegex.matchEntire(normalized)
                if (match != null) {
                    val mins = match.groupValues[1].toLongOrNull() ?: 0L
                    val secs = match.groupValues[2].toLongOrNull() ?: 0L
                    val fracRaw = match.groupValues[3]
                    val millis = when (fracRaw.length) {
                        0 -> 0L
                        1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                        2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                        else -> fracRaw.take(3).toLongOrNull() ?: 0L
                    }
                    // Preserve original Arabic/Unicode text after the closing ']'
                    val textAfterBracket = line.substringAfter(']', "").trim()
                    LyricLine(
                        id = "line_$idx",
                        timestampMs = ((mins * 60L) + secs) * 1000L + millis,
                        text = textAfterBracket,
                    )
                } else {
                    LyricLine(
                        id = "line_$idx",
                        timestampMs = null,
                        text = line,
                    )
                }
            }
            .filter { it.text.isNotBlank() }
            .toList()
    }

    fun parseSyncedJson(rawJson: String): List<LyricLine> {
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val text = obj.optString("text", "").trim()
                    if (text.isEmpty()) continue
                    val timeMs = if (obj.has("time_ms") && !obj.isNull("time_ms")) {
                        obj.optLong("time_ms", -1L).takeIf { it >= 0L }
                    } else {
                        null
                    }
                    add(LyricLine(id = "sync_$i", timestampMs = timeMs, text = text))
                }
            }
        }.getOrDefault(emptyList())
    }

    fun serializeToLyricsText(lines: List<LyricLine>): String {
        val cleaned = lines.filter { it.text.isNotBlank() }
        if (cleaned.isEmpty()) return ""
        val hasAnyTimestamp = cleaned.any { it.timestampMs != null }
        return cleaned.joinToString("\n") { line ->
            val t = line.timestampMs
            if (hasAnyTimestamp && t != null) {
                "[${formatTimestampMmSs(t)}] ${line.text.trim()}"
            } else {
                line.text.trim()
            }
        }
    }

    fun serializeToSyncedJson(lines: List<LyricLine>): String? {
        val cleaned = lines.filter { it.text.isNotBlank() }
        if (cleaned.isEmpty() || cleaned.none { it.timestampMs != null }) return null
        val arr = JSONArray()
        cleaned.forEach { line ->
            arr.put(
                JSONObject().apply {
                    put("time_ms", line.timestampMs ?: JSONObject.NULL)
                    put("text", line.text.trim())
                },
            )
        }
        return arr.toString()
    }

    fun hasSyncedTimestamps(lines: List<LyricLine>): Boolean =
        lines.any { it.timestampMs != null }

    fun findActiveLineIndex(lines: List<LyricLine>, positionMs: Long): Int {
        if (lines.isEmpty()) return -1
        var active = -1
        for (i in lines.indices) {
            val t = lines[i].timestampMs ?: continue
            if (positionMs >= t) {
                active = i
            } else {
                break
            }
        }
        return active
    }

    fun stripTimestamps(rawLyrics: String): String =
        parseFromText(rawLyrics).joinToString("\n") { it.text }

    fun distributeTimestampsEvenly(
        lines: List<LyricLine>,
        totalDurationSeconds: Int = 120,
        startOffsetSeconds: Int = 3,
    ): List<LyricLine> {
        val cleaned = lines.filter { it.text.isNotBlank() }
        if (cleaned.isEmpty()) return emptyList()
        val usableMs = ((totalDurationSeconds - startOffsetSeconds).coerceAtLeast(cleaned.size * 3)) * 1000L
        val stepMs = usableMs / cleaned.size
        return cleaned.mapIndexed { idx, line ->
            line.copy(timestampMs = startOffsetSeconds * 1000L + idx * stepMs)
        }
    }

    /**
     * Detects whether a single lyric line should render RTL (Arabic) or LTR (English/Latin).
     */
    fun detectLineIsRtl(text: String): Boolean {
        var arabicCount = 0
        var latinCount = 0
        for (ch in text) {
            when {
                ch in '\u0600'..'\u06FF' ||
                    ch in '\u0750'..'\u077F' ||
                    ch in '\u08A0'..'\u08FF' ||
                    ch in '\uFB50'..'\uFDFF' ||
                    ch in '\uFE70'..'\uFEFF' -> arabicCount++
                ch in 'A'..'Z' || ch in 'a'..'z' -> latinCount++
            }
        }
        return if (arabicCount == 0 && latinCount == 0) true else arabicCount >= latinCount
    }
}
