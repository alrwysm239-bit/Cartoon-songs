package com.example.data.model

import androidx.compose.runtime.Immutable

enum class FontScaleLevel(val labelAr: String, val scale: Float) {
    SMALL("صغير", 0.9f),
    MEDIUM("متوسط", 1.0f),
    LARGE("كبير", 1.18f),
}

enum class SongSortOption(val labelAr: String) {
    DEFAULT("الترتيب الافتراضي"),
    MOST_PLAYED("الأكثر تشغيلاً"),
    NEWEST("الأحدث"),
    ALPHABETICAL("أبجدياً"),
}

enum class RepeatMode {
    OFF,
    ALL,
    ONE,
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
                else -> listOf("#3DD6D0", "#FFC93C", "#FF5D8F", "#9B7BFF")[(sortOrder - 1).coerceAtLeast(0) % 4]
            }
        }
}

@Immutable
data class Song(
    val id: String,
    val categoryId: String? = null,
    val title: String,
    val youtubeId: String,
    val thumbnailUrl: String? = null,
    val keywords: String? = null,
    val sourcePermission: String? = null,
    val noMusic: Boolean = false,
    val published: Boolean = false,
    val featured: Boolean = false,
    val sortOrder: Int = 0,
    val createdAt: String? = null,
    val localDurationSeconds: Int = 135,
) {
    val youtubeUrl: String
        get() = "https://www.youtube.com/watch?v=$youtubeId"

    val effectiveThumbnailUrl: String
        get() = thumbnailUrl?.takeIf { it.isNotBlank() }
            ?: "https://i.ytimg.com/vi/$youtubeId/hqdefault.jpg"

    val keywordsList: List<String>
        get() = keywords.orEmpty()
            .split(",", "،")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    val durationFormatted: String
        get() = formatDuration(localDurationSeconds)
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
data class AdminSession(
    val accessToken: String,
    val userId: String,
    val email: String,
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
    val fontScaleLevel: FontScaleLevel = FontScaleLevel.MEDIUM,
    val dailyLimitMinutes: Int = 0, // 0 means unlimited
    val watchedSecondsToday: Int = 0,
    val lastWatchDate: String = "",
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
