package com.example.data.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object StarterCatalog {
    private fun daysAgoIso(days: Int): String {
        val ms = System.currentTimeMillis() - days * 24L * 60L * 60L * 1000L
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return sdf.format(Date(ms))
    }

    val categories = listOf(
        Category(
            id = "cat-spacetoon",
            name = "سبيستون",
            color = "#3DD6D0",
            sortOrder = 1,
        ),
        Category(
            id = "cat-mbc3",
            name = "MBC 3",
            color = "#FFC93C",
            sortOrder = 2,
        ),
        Category(
            id = "cat-cn",
            name = "كرتون نيتورك",
            color = "#FF5D8F",
            sortOrder = 3,
        ),
        Category(
            id = "cat-spacepower",
            name = "سبيس باور",
            color = "#9B7BFF",
            sortOrder = 4,
        ),
    )

    val songs = listOf(
        Song(
            id = "song-1",
            categoryId = "cat-spacetoon",
            title = "رحلة بين النجوم",
            youtubeId = "M7lc1UVf-VE",
            thumbnailUrl = "https://i.ytimg.com/vi/M7lc1UVf-VE/hqdefault.jpg",
            keywords = "فضاء، نجوم، مغامرة، سبيستون",
            sourcePermission = "قناة النشر الرسمية على يوتيوب - تضمين رسمي بدون موسيقى",
            noMusic = true,
            published = true,
            featured = true,
            sortOrder = 1,
            createdAt = daysAgoIso(2),
            playCount = 42,
            localDurationSeconds = 152,
        ),
        Song(
            id = "song-2",
            categoryId = "cat-spacetoon",
            title = "أصدقاء الفضاء",
            youtubeId = "aqz-KE-bpKQ",
            thumbnailUrl = "https://i.ytimg.com/vi/aqz-KE-bpKQ/hqdefault.jpg",
            keywords = "صداقة، فضاء، كواكب، سبيستون",
            sourcePermission = "قناة النشر الرسمية على يوتيوب - تضمين رسمي بدون موسيقى",
            noMusic = true,
            published = true,
            featured = false,
            sortOrder = 2,
            createdAt = daysAgoIso(4),
            playCount = 31,
            localDurationSeconds = 135,
        ),
        Song(
            id = "song-3",
            categoryId = "cat-mbc3",
            title = "صباح الخير",
            youtubeId = "YE7VzlLtp-4",
            thumbnailUrl = "https://i.ytimg.com/vi/YE7VzlLtp-4/hqdefault.jpg",
            keywords = "صباح، نشاط، أطفال، mbc3",
            sourcePermission = "قناة النشر الرسمية على يوتيوب - تضمين رسمي بدون موسيقى",
            noMusic = true,
            published = true,
            featured = false,
            sortOrder = 3,
            createdAt = daysAgoIso(12),
            playCount = 27,
            localDurationSeconds = 108,
        ),
        Song(
            id = "song-4",
            categoryId = "cat-cn",
            title = "حديقة الألوان",
            youtubeId = "M7lc1UVf-VE",
            thumbnailUrl = "https://i.ytimg.com/vi/M7lc1UVf-VE/hqdefault.jpg",
            keywords = "ألوان، حديقة، تعليمي، كرتون نيتورك",
            sourcePermission = "قناة النشر الرسمية على يوتيوب - تضمين رسمي بدون موسيقى",
            noMusic = true,
            published = false,
            featured = false,
            sortOrder = 4,
            createdAt = daysAgoIso(15),
            playCount = 0,
            localDurationSeconds = 140,
        ),
        Song(
            id = "song-5",
            categoryId = "cat-spacepower",
            title = "قطار الحروف",
            youtubeId = "aqz-KE-bpKQ",
            thumbnailUrl = "https://i.ytimg.com/vi/aqz-KE-bpKQ/hqdefault.jpg",
            keywords = "حروف، قطار، عربي، سبيس باور",
            sourcePermission = "قناة النشر الرسمية على يوتيوب - تضمين رسمي بدون موسيقى",
            noMusic = true,
            published = false,
            featured = false,
            sortOrder = 5,
            createdAt = daysAgoIso(18),
            playCount = 0,
            localDurationSeconds = 165,
        ),
        Song(
            id = "song-6",
            categoryId = "cat-spacepower",
            title = "نشيد الأمل",
            youtubeId = "YE7VzlLtp-4",
            thumbnailUrl = "https://i.ytimg.com/vi/YE7VzlLtp-4/hqdefault.jpg",
            keywords = "أمل، حلم، شجاعة، سبيس باور",
            sourcePermission = "قناة النشر الرسمية على يوتيوب - تضمين رسمي بدون موسيقى",
            noMusic = true,
            published = true,
            featured = false,
            sortOrder = 6,
            createdAt = daysAgoIso(1),
            playCount = 19,
            localDurationSeconds = 178,
        ),
        Song(
            id = "song-7",
            categoryId = "cat-cn",
            title = "أبطال الخير",
            youtubeId = "M7lc1UVf-VE",
            thumbnailUrl = "https://i.ytimg.com/vi/M7lc1UVf-VE/hqdefault.jpg",
            keywords = "أبطال، تعاون، قيم، كرتون نيتورك",
            sourcePermission = "قناة النشر الرسمية على يوتيوب - تضمين رسمي بدون موسيقى",
            noMusic = true,
            published = true,
            featured = false,
            sortOrder = 7,
            createdAt = daysAgoIso(20),
            playCount = 14,
            localDurationSeconds = 126,
        ),
        Song(
            id = "song-8",
            categoryId = "cat-mbc3",
            title = "ابتسم للحياة",
            youtubeId = "aqz-KE-bpKQ",
            thumbnailUrl = "https://i.ytimg.com/vi/aqz-KE-bpKQ/hqdefault.jpg",
            keywords = "ابتسامة، فرح، أخلاق، mbc3",
            sourcePermission = "قناة النشر الرسمية على يوتيوب - تضمين رسمي بدون موسيقى",
            noMusic = true,
            published = true,
            featured = false,
            sortOrder = 8,
            createdAt = daysAgoIso(3),
            playCount = 24,
            localDurationSeconds = 148,
        ),
    )

    val initialRecentIds = listOf("song-2", "song-3")
}
