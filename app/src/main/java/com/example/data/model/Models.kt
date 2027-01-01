package com.example.data.model

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import com.example.R
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

enum class AppLanguage(val label: String) {
    AR("العربية"),
    EN("English"),
}

enum class FontScaleLevel(val labelAr: String, val labelEn: String, val scale: Float) {
    SMALL("صغير", "Small", 0.9f),
    MEDIUM("متوسط", "Medium", 1.0f),
    LARGE("كبير", "Large", 1.18f),
}

enum class SongSortOption(val labelAr: String, val labelEn: String) {
    DEFAULT("الترتيب الافتراضي", "Default"),
    MOST_PLAYED("الأكثر تشغيلاً", "Most Played"),
    NEWEST("الأحدث", "Newest"),
    ALPHABETICAL("الاسم", "Name"),
}

enum class SongMediaType(val rawValue: String) {
    YOUTUBE("youtube"),
    AUDIO("audio"),
    SOUNDCLOUD("soundcloud");

    companion object {
        fun fromRaw(raw: String?, sourceRaw: String? = null): SongMediaType {
            val s = sourceRaw?.trim()?.lowercase()
            val m = raw?.trim()?.lowercase()
            return when {
                s == "soundcloud" || m == "soundcloud" -> SOUNDCLOUD
                s == "audio" || m == "audio" -> AUDIO
                else -> YOUTUBE
            }
        }
    }
}

@Immutable
data class SoundCloudTrackPreview(
    val id: String,
    val title: String,
    val artworkUrl: String = "",
    val trackUrl: String,
    val durationMs: Long = 0L,
    val isDuplicate: Boolean = false,
    val isSelected: Boolean = true,
)

@Immutable
data class BulkMp3Item(
    val id: String,
    val uriString: String,
    val originalFileName: String,
    val title: String,
    val mimeType: String,
    val sizeBytes: Long = 0L,
    val durationSeconds: Int = 135,
    val coverUriString: String? = null,
    val lyrics: String = "",
)

enum class AppColorTheme(
    val labelAr: String,
    val labelEn: String,
    val primaryHex: String,
    val accentHex: String,
) {
    ROYAL("كحلي ملكي", "Royal Indigo", "#1B1458", "#FFC93C"),
    EMERALD("زمردي هادئ", "Emerald Teal", "#0D3B3E", "#3DD6D0"),
    PLUM("أرجواني دافئ", "Sunset Plum", "#341948", "#FF5D8F"),
    OCEAN("سماء المحيط", "Ocean Sky", "#0E2954", "#9B7BFF"),
}

enum class RepeatMode {
    OFF,
    ALL,
    ONE,
}

enum class KidAvatar(
    val id: String,
    val labelAr: String,
    val labelEn: String,
    @DrawableRes val drawableRes: Int,
) {
    STAR("star", "نجم الأناشيد", "Music Star", R.drawable.img_avatar_star_1798768003215),
    OWL("owl", "البومة الذكية", "Clever Owl", R.drawable.img_avatar_owl_1798768003055),
    ASTRONAUT("astronaut", "رائد الفضاء", "Space Explorer", R.drawable.img_avatar_astronaut_1798768003161),
    CLOUD("cloud", "سحابة الفرح", "Happy Cloud", R.drawable.img_avatar_cloud_1798768003648);

    companion object {
        fun fromId(id: String?): KidAvatar =
            entries.firstOrNull { it.id == id } ?: STAR
    }
}

@Immutable
data class KidProfile(
    val name: String = "بطل الأناشيد",
    val avatarId: String = KidAvatar.STAR.id,
)

enum class QuizBadge(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val descAr: String,
    val descEn: String,
    val requiredPoints: Int,
) {
    FIRST_STAR("first_star", "نجم البداية", "First Star", "أول إجابة صحيحة", "First correct answer", 10),
    SMART_LISTENER("smart_listener", "مستمع ذكي", "Smart Listener", "جمع ٥٠ نقطة", "Reach 50 points", 50),
    STREAK_HERO("streak_hero", "بطل السلسلة", "Streak Hero", "٣ إجابات متتالية", "3 correct in a row", 30),
    NASHEED_MASTER("nasheed_master", "عبقري الأناشيد", "Nasheed Master", "جمع ١٢٠ نقطة", "Reach 120 points", 120),
    CARTOON_FRIEND("cartoon_friend", "صديق الأناشيد", "Nasheed Friend", "جمع ٢٥٠ نقطة", "Reach 250 points", 250),
}

@Immutable
data class QuizProgress(
    val totalPoints: Int = 0,
    val gamesPlayed: Int = 0,
    val correctAnswers: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val earnedBadges: List<String> = emptyList(),
)

@Immutable
data class DailyWatchEntry(
    val date: String,
    val seconds: Int,
)

@Immutable
data class AppAnnouncement(
    val id: String,
    val title: String,
    val message: String,
    val expiresAt: String,
    val active: Boolean = true,
    val createdAt: String? = null,
) {
    fun isCurrentlyActive(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (!active) return false
        val expiresMs = parseIsoTimestampMillis(expiresAt) ?: return false
        return expiresMs > nowMillis
    }
}

@Immutable
data class Category(
    val id: String,
    val name: String,
    val color: String? = null,
    val sortOrder: Int = 0,
) {
    val resolvedColorHex: String
        get() {
            if (!color.isNullOrBlank()) return color
            return when {
                name.contains("سبيستون") -> "#3DD6D0"
                name.contains("MBC", ignoreCase = true) -> "#FFC93C"
                name.contains("كرتون") || name.contains("CN", ignoreCase = true) -> "#FF5D8F"
                name.contains("باور") -> "#9B7BFF"
                name.contains("بسمة") -> "#4CD97B"
                else -> listOf("#3DD6D0", "#FFC93C", "#FF5D8F", "#9B7BFF", "#4CD97B")[(sortOrder - 1).coerceAtLeast(0) % 5]
            }
        }
}

@Immutable
data class Song(
    val id: String,
    val categoryId: String? = null,
    val title: String,
    val youtubeId: String = "",
    val thumbnailUrl: String? = null,
    val keywords: String? = null,
    val sourcePermission: String? = null,
    val noMusic: Boolean = false,
    val published: Boolean = false,
    val featured: Boolean = false,
    val sortOrder: Int = 0,
    val createdAt: String? = null,
    val playCount: Int = 0,
    val localDurationSeconds: Int = 135,
    val mediaType: SongMediaType = SongMediaType.YOUTUBE,
    val audioUrl: String? = null,
    val audioStoragePath: String? = null,
    val lyrics: String? = null,
    val syncedLyrics: String? = null,
    val source: String = mediaType.rawValue,
    val trackUrl: String? = null,
) {
    val isSoundCloud: Boolean
        get() = mediaType == SongMediaType.SOUNDCLOUD || source.equals("soundcloud", ignoreCase = true)

    val isAudioFile: Boolean
        get() = !isSoundCloud && mediaType == SongMediaType.AUDIO

    val isYouTube: Boolean
        get() = !isSoundCloud && !isAudioFile

    val parsedLyricLines: List<LyricLine>
        get() = SyncedLyricsHelper.parseLyricsLines(lyrics, syncedLyrics)

    val youtubeUrl: String
        get() = when {
            isSoundCloud -> trackUrl.orEmpty()
            youtubeId.isNotBlank() -> "https://www.youtube.com/watch?v=$youtubeId"
            else -> audioUrl.orEmpty()
        }

    val shareUrl: String
        get() = when {
            isSoundCloud -> trackUrl.orEmpty()
            isAudioFile -> audioUrl.orEmpty()
            else -> if (youtubeId.isNotBlank()) "https://www.youtube.com/watch?v=$youtubeId" else ""
        }

    val effectiveThumbnailUrl: String
        get() = thumbnailUrl?.takeIf { it.isNotBlank() }
            ?: if (isYouTube && youtubeId.isNotBlank()) "https://i.ytimg.com/vi/$youtubeId/hqdefault.jpg" else ""

    val keywordsList: List<String>
        get() = keywords.orEmpty()
            .split(",", "،")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    val durationFormatted: String
        get() = formatDuration(localDurationSeconds)

    fun isNewWithinDays(days: Int = 7, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val createdMillis = parseIsoTimestampMillis(createdAt) ?: return false
        val windowMillis = days * 24L * 60L * 60L * 1000L
        return createdMillis in (nowMillis - windowMillis)..(nowMillis + 3600_000L)
    }
}

@Immutable
data class ReportItem(
    val id: String,
    val songId: String? = null,
    val songTitle: String = "",
    val reason: String,
    val createdAt: String? = null,
)

@Immutable
data class SuggestionItem(
    val id: String,
    val title: String,
    val notes: String = "",
    val createdAt: String? = null,
)

@Immutable
data class AdminSession(
    val accessToken: String,
    val userId: String,
    val email: String,
    val refreshToken: String = "",
    val expiresAtMillis: Long = 0L,
) {
    fun isExpiringSoon(
        nowMillis: Long = System.currentTimeMillis(),
        bufferMillis: Long = 60_000L,
    ): Boolean = expiresAtMillis > 0L && nowMillis + bufferMillis >= expiresAtMillis
}

@Immutable
data class BulkOperationState(
    val active: Boolean = false,
    val finished: Boolean = false,
    val totalItems: Int = 0,
    val processedItems: Int = 0,
    val succeededItems: Int = 0,
    val failedItems: Int = 0,
    val currentBatch: Int = 0,
    val totalBatches: Int = 0,
    val errorMessage: String? = null,
)

@Immutable
data class UserPlaylist(
    val id: String,
    val name: String,
    val songIds: List<String>,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Immutable
data class AppSettings(
    val isDarkTheme: Boolean = true,
    val colorTheme: AppColorTheme = AppColorTheme.ROYAL,
    val language: AppLanguage = AppLanguage.AR,
    val fontScaleLevel: FontScaleLevel = FontScaleLevel.MEDIUM,
    val dailyLimitMinutes: Int = 0, // 0 means unlimited
    val watchedSecondsToday: Int = 0,
    val lastWatchDate: String = "",
    val bedtimeEnabled: Boolean = false,
    val bedtimeHour: Int = 21,
    val bedtimeMinute: Int = 0,
    val autoPlayNext: Boolean = true,
    val hiddenCategoryIds: List<String> = emptyList(),
    val hiddenSongIds: List<String> = emptyList(),
    val customParentPin: String? = null,
)

fun formatDuration(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "%d:%02d".format(mins, secs)
}

fun toArabicDigits(input: String): String {
    val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    val sb = StringBuilder(input.length)
    for (ch in input) {
        if (ch in '0'..'9') {
            sb.append(arabicDigits[ch - '0'])
        } else {
            sb.append(ch)
        }
    }
    return sb.toString()
}

fun parseIsoTimestampMillis(raw: String?): Long? {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isEmpty()) return null
    val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd HH:mm:ss",
        "yyyy-MM-dd",
    )
    for (pattern in patterns) {
        val parsed = runCatching {
            SimpleDateFormat(pattern, Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }.parse(trimmed)?.time
        }.getOrNull()
        if (parsed != null) return parsed
    }
    return null
}
