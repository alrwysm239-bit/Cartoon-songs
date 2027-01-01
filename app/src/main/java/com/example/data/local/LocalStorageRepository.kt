package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppAnnouncement
import com.example.data.model.AppColorTheme
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.Category
import com.example.data.model.DailyWatchEntry
import com.example.data.model.FontScaleLevel
import com.example.data.model.KidProfile
import com.example.data.model.QuizBadge
import com.example.data.model.QuizProgress
import com.example.data.model.Song
import com.example.data.model.StarterCatalog
import com.example.data.model.UserPlaylist
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(name = "anasheed_prefs")

class LocalStorageRepository(private val context: Context) {
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()

    private val stringListAdapter = moshi.adapter<List<String>>(
        Types.newParameterizedType(List::class.java, String::class.java)
    )
    private val playlistsAdapter = moshi.adapter<List<UserPlaylist>>(
        Types.newParameterizedType(List::class.java, UserPlaylist::class.java)
    )
    private val categoriesAdapter = moshi.adapter<List<Category>>(
        Types.newParameterizedType(List::class.java, Category::class.java)
    )
    private val songsAdapter = moshi.adapter<List<Song>>(
        Types.newParameterizedType(List::class.java, Song::class.java)
    )
    private val announcementsAdapter = moshi.adapter<List<AppAnnouncement>>(
        Types.newParameterizedType(List::class.java, AppAnnouncement::class.java)
    )
    private val playCountsAdapter = moshi.adapter<Map<String, Int>>(
        Types.newParameterizedType(Map::class.java, String::class.java, Int::class.javaObjectType)
    )
    private val playbackPositionsAdapter = moshi.adapter<Map<String, Float>>(
        Types.newParameterizedType(Map::class.java, String::class.java, Float::class.javaObjectType)
    )
    private val weeklyWatchAdapter = moshi.adapter<List<DailyWatchEntry>>(
        Types.newParameterizedType(List::class.java, DailyWatchEntry::class.java)
    )
    private val settingsAdapter = moshi.adapter(AppSettings::class.java)
    private val kidProfileAdapter = moshi.adapter(KidProfile::class.java)
    private val quizProgressAdapter = moshi.adapter(QuizProgress::class.java)

    private object Keys {
        val FAVORITE_IDS = stringPreferencesKey("favorite_ids")
        val RECENT_IDS = stringPreferencesKey("recent_ids")
        val PLAY_COUNTS = stringPreferencesKey("play_counts")
        val PLAYLISTS = stringPreferencesKey("playlists")
        val SETTINGS = stringPreferencesKey("settings")
        val CACHED_CATEGORIES = stringPreferencesKey("cached_categories")
        val CACHED_SONGS = stringPreferencesKey("cached_songs")
        val CACHED_ANNOUNCEMENTS = stringPreferencesKey("cached_announcements")
        val DISMISSED_ANNOUNCEMENT_ID = stringPreferencesKey("dismissed_announcement_id")
        val KID_PROFILE = stringPreferencesKey("kid_profile")
        val QUIZ_PROGRESS = stringPreferencesKey("quiz_progress")
        val PLAYBACK_POSITIONS = stringPreferencesKey("playback_positions")
        val LAST_SONG_ID = stringPreferencesKey("last_song_id")
        val WEEKLY_WATCH = stringPreferencesKey("weekly_watch_history")
        val LISTEN_LATER_IDS = stringPreferencesKey("listen_later_ids")
    }

    val favoriteIdsFlow: Flow<List<String>> = context.appDataStore.data.map { prefs ->
        prefs[Keys.FAVORITE_IDS]?.let { json ->
            runCatching { stringListAdapter.fromJson(json) }.getOrNull()
        } ?: emptyList()
    }

    val listenLaterIdsFlow: Flow<List<String>> = context.appDataStore.data.map { prefs ->
        prefs[Keys.LISTEN_LATER_IDS]?.let { json ->
            runCatching { stringListAdapter.fromJson(json) }.getOrNull()
        } ?: emptyList()
    }

    val recentIdsFlow: Flow<List<String>> = context.appDataStore.data.map { prefs ->
        prefs[Keys.RECENT_IDS]?.let { json ->
            runCatching { stringListAdapter.fromJson(json) }.getOrNull()
        } ?: StarterCatalog.initialRecentIds
    }

    val playCountsFlow: Flow<Map<String, Int>> = context.appDataStore.data.map { prefs ->
        prefs[Keys.PLAY_COUNTS]?.let { json ->
            runCatching { playCountsAdapter.fromJson(json) }.getOrNull()
        } ?: emptyMap()
    }

    val playlistsFlow: Flow<List<UserPlaylist>> = context.appDataStore.data.map { prefs ->
        prefs[Keys.PLAYLISTS]?.let { json ->
            runCatching { playlistsAdapter.fromJson(json) }.getOrNull()
        } ?: emptyList()
    }

    val kidProfileFlow: Flow<KidProfile> = context.appDataStore.data.map { prefs ->
        prefs[Keys.KID_PROFILE]?.let { json ->
            runCatching { kidProfileAdapter.fromJson(json) }.getOrNull()
        } ?: KidProfile()
    }

    val quizProgressFlow: Flow<QuizProgress> = context.appDataStore.data.map { prefs ->
        prefs[Keys.QUIZ_PROGRESS]?.let { json ->
            runCatching { quizProgressAdapter.fromJson(json) }.getOrNull()
        } ?: QuizProgress()
    }

    val playbackPositionsFlow: Flow<Map<String, Float>> = context.appDataStore.data.map { prefs ->
        prefs[Keys.PLAYBACK_POSITIONS]?.let { json ->
            runCatching { playbackPositionsAdapter.fromJson(json) }.getOrNull()
        } ?: emptyMap()
    }

    val lastPlayedSongIdFlow: Flow<String?> = context.appDataStore.data.map { prefs ->
        prefs[Keys.LAST_SONG_ID]?.takeIf { it.isNotBlank() }
    }

    val weeklyWatchHistoryFlow: Flow<List<DailyWatchEntry>> = context.appDataStore.data.map { prefs ->
        prefs[Keys.WEEKLY_WATCH]?.let { json ->
            runCatching { weeklyWatchAdapter.fromJson(json) }.getOrNull()
        } ?: emptyList()
    }

    val dismissedAnnouncementIdFlow: Flow<String?> = context.appDataStore.data.map { prefs ->
        prefs[Keys.DISMISSED_ANNOUNCEMENT_ID]?.takeIf { it.isNotBlank() }
    }

    val settingsFlow: Flow<AppSettings> = context.appDataStore.data.map { prefs ->
        val loaded = prefs[Keys.SETTINGS]?.let { json ->
            runCatching { settingsAdapter.fromJson(json) }.getOrNull()
        } ?: AppSettings()
        val today = todayDateKey()
        if (loaded.lastWatchDate != today) {
            loaded.copy(watchedSecondsToday = 0, lastWatchDate = today)
        } else {
            loaded
        }
    }

    suspend fun getCachedCategories(): List<Category>? {
        val prefs = context.appDataStore.data.first()
        val json = prefs[Keys.CACHED_CATEGORIES] ?: return null
        return runCatching {
            categoriesAdapter.fromJson(json)
                ?.sortedWith(compareBy<Category>({ it.sortOrder }, { it.name }))
        }.getOrNull()
    }

    suspend fun getCachedSongs(): List<Song>? {
        val prefs = context.appDataStore.data.first()
        val json = prefs[Keys.CACHED_SONGS] ?: return null
        return runCatching { songsAdapter.fromJson(json) }.getOrNull()
    }

    suspend fun saveCachedCategories(categories: List<Category>) {
        val sorted = categories.sortedWith(compareBy<Category>({ it.sortOrder }, { it.name }))
        context.appDataStore.edit { prefs ->
            prefs[Keys.CACHED_CATEGORIES] = categoriesAdapter.toJson(sorted)
        }
    }

    suspend fun saveCachedCatalog(categories: List<Category>, songs: List<Song>) {
        val sortedCats = categories.sortedWith(compareBy<Category>({ it.sortOrder }, { it.name }))
        context.appDataStore.edit { prefs ->
            prefs[Keys.CACHED_CATEGORIES] = categoriesAdapter.toJson(sortedCats)
            prefs[Keys.CACHED_SONGS] = songsAdapter.toJson(songs)
        }
    }

    suspend fun getCachedAnnouncements(): List<AppAnnouncement> {
        val prefs = context.appDataStore.data.first()
        val json = prefs[Keys.CACHED_ANNOUNCEMENTS] ?: return emptyList()
        return runCatching { announcementsAdapter.fromJson(json) }.getOrNull() ?: emptyList()
    }

    suspend fun saveCachedAnnouncements(list: List<AppAnnouncement>) {
        context.appDataStore.edit { prefs ->
            prefs[Keys.CACHED_ANNOUNCEMENTS] = announcementsAdapter.toJson(list)
        }
    }

    suspend fun dismissAnnouncement(id: String) {
        context.appDataStore.edit { prefs ->
            prefs[Keys.DISMISSED_ANNOUNCEMENT_ID] = id
        }
    }

    suspend fun toggleFavorite(songId: String) {
        context.appDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_IDS]?.let {
                runCatching { stringListAdapter.fromJson(it) }.getOrNull()
            } ?: emptyList()
            val updated = if (songId in current) {
                current - songId
            } else {
                listOf(songId) + current
            }
            prefs[Keys.FAVORITE_IDS] = stringListAdapter.toJson(updated)
        }
    }

    suspend fun toggleListenLater(songId: String) {
        context.appDataStore.edit { prefs ->
            val current = prefs[Keys.LISTEN_LATER_IDS]?.let {
                runCatching { stringListAdapter.fromJson(it) }.getOrNull()
            } ?: emptyList()
            val updated = if (songId in current) {
                current - songId
            } else {
                listOf(songId) + current
            }
            prefs[Keys.LISTEN_LATER_IDS] = stringListAdapter.toJson(updated)
        }
    }

    suspend fun recordPlayed(songId: String) {
        context.appDataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_IDS]?.let {
                runCatching { stringListAdapter.fromJson(it) }.getOrNull()
            } ?: StarterCatalog.initialRecentIds
            val updated = (listOf(songId) + current.filterNot { it == songId }).take(25)
            prefs[Keys.RECENT_IDS] = stringListAdapter.toJson(updated)

            val counts = prefs[Keys.PLAY_COUNTS]?.let {
                runCatching { playCountsAdapter.fromJson(it) }.getOrNull()
            }?.toMutableMap() ?: mutableMapOf()
            counts[songId] = (counts[songId] ?: 0) + 1
            prefs[Keys.PLAY_COUNTS] = playCountsAdapter.toJson(counts)
            prefs[Keys.LAST_SONG_ID] = songId
        }
    }

    suspend fun savePlaybackPosition(songId: String, positionSeconds: Float) {
        context.appDataStore.edit { prefs ->
            val map = prefs[Keys.PLAYBACK_POSITIONS]?.let {
                runCatching { playbackPositionsAdapter.fromJson(it) }.getOrNull()
            }?.toMutableMap() ?: mutableMapOf()
            if (positionSeconds < 2f) {
                map.remove(songId)
            } else {
                map[songId] = positionSeconds
            }
            // Keep at most 40 saved positions
            if (map.size > 40) {
                val firstKey = map.keys.firstOrNull()
                if (firstKey != null) map.remove(firstKey)
            }
            prefs[Keys.PLAYBACK_POSITIONS] = playbackPositionsAdapter.toJson(map)
            prefs[Keys.LAST_SONG_ID] = songId
        }
    }

    suspend fun clearPlaybackPosition(songId: String) {
        context.appDataStore.edit { prefs ->
            val map = prefs[Keys.PLAYBACK_POSITIONS]?.let {
                runCatching { playbackPositionsAdapter.fromJson(it) }.getOrNull()
            }?.toMutableMap() ?: return@edit
            map.remove(songId)
            prefs[Keys.PLAYBACK_POSITIONS] = playbackPositionsAdapter.toJson(map)
        }
    }

    suspend fun clearHistory() {
        context.appDataStore.edit { prefs ->
            prefs[Keys.RECENT_IDS] = stringListAdapter.toJson(emptyList())
            prefs[Keys.PLAYBACK_POSITIONS] = playbackPositionsAdapter.toJson(emptyMap())
            prefs.remove(Keys.LAST_SONG_ID)
        }
    }

    suspend fun savePlaylists(playlists: List<UserPlaylist>) {
        context.appDataStore.edit { prefs ->
            prefs[Keys.PLAYLISTS] = playlistsAdapter.toJson(playlists)
        }
    }

    suspend fun saveKidProfile(profile: KidProfile) {
        context.appDataStore.edit { prefs ->
            prefs[Keys.KID_PROFILE] = kidProfileAdapter.toJson(
                profile.copy(name = profile.name.trim().ifBlank { "بطل الأناشيد" }.take(28)),
            )
        }
    }

    suspend fun recordQuizAnswer(isCorrect: Boolean) {
        context.appDataStore.edit { prefs ->
            val current = prefs[Keys.QUIZ_PROGRESS]?.let {
                runCatching { quizProgressAdapter.fromJson(it) }.getOrNull()
            } ?: QuizProgress()

            val nextStreak = if (isCorrect) current.currentStreak + 1 else 0
            val nextBestStreak = maxOf(current.bestStreak, nextStreak)
            val bonus = if (isCorrect && nextStreak >= 3) 5 else 0
            val nextPoints = current.totalPoints + if (isCorrect) (10 + bonus) else 0
            val nextCorrect = current.correctAnswers + if (isCorrect) 1 else 0

            val badges = current.earnedBadges.toMutableSet()
            if (nextCorrect >= 1) badges.add(QuizBadge.FIRST_STAR.id)
            if (nextPoints >= 50) badges.add(QuizBadge.SMART_LISTENER.id)
            if (nextBestStreak >= 3) badges.add(QuizBadge.STREAK_HERO.id)
            if (nextPoints >= 120) badges.add(QuizBadge.NASHEED_MASTER.id)
            if (nextPoints >= 250) badges.add(QuizBadge.CARTOON_FRIEND.id)

            val updated = current.copy(
                totalPoints = nextPoints,
                gamesPlayed = current.gamesPlayed + 1,
                correctAnswers = nextCorrect,
                currentStreak = nextStreak,
                bestStreak = nextBestStreak,
                earnedBadges = badges.toList(),
            )
            prefs[Keys.QUIZ_PROGRESS] = quizProgressAdapter.toJson(updated)
        }
    }

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        context.appDataStore.edit { prefs ->
            val current = prefs[Keys.SETTINGS]?.let { json ->
                runCatching { settingsAdapter.fromJson(json) }.getOrNull()
            } ?: AppSettings()
            val today = todayDateKey()
            val normalized = if (current.lastWatchDate != today) {
                current.copy(watchedSecondsToday = 0, lastWatchDate = today)
            } else {
                current
            }
            val updated = transform(normalized)
            prefs[Keys.SETTINGS] = settingsAdapter.toJson(updated)
        }
    }

    suspend fun addWatchedSeconds(secondsToAdd: Int) {
        if (secondsToAdd <= 0) return
        val today = todayDateKey()
        context.appDataStore.edit { prefs ->
            val current = prefs[Keys.SETTINGS]?.let { json ->
                runCatching { settingsAdapter.fromJson(json) }.getOrNull()
            } ?: AppSettings()
            val baseToday = if (current.lastWatchDate == today) current.watchedSecondsToday else 0
            val updatedSettings = current.copy(
                watchedSecondsToday = baseToday + secondsToAdd,
                lastWatchDate = today,
            )
            prefs[Keys.SETTINGS] = settingsAdapter.toJson(updatedSettings)

            val history = prefs[Keys.WEEKLY_WATCH]?.let {
                runCatching { weeklyWatchAdapter.fromJson(it) }.getOrNull()
            }?.toMutableList() ?: mutableListOf()

            val idx = history.indexOfFirst { it.date == today }
            if (idx >= 0) {
                history[idx] = history[idx].copy(seconds = history[idx].seconds + secondsToAdd)
            } else {
                history.add(DailyWatchEntry(date = today, seconds = secondsToAdd))
            }
            val trimmed = history.sortedBy { it.date }.takeLast(14)
            prefs[Keys.WEEKLY_WATCH] = weeklyWatchAdapter.toJson(trimmed)
        }
    }

    suspend fun setThemeDark(isDark: Boolean) {
        updateSettings { it.copy(isDarkTheme = isDark) }
    }

    suspend fun setColorTheme(colorTheme: AppColorTheme) {
        updateSettings { it.copy(colorTheme = colorTheme) }
    }

    suspend fun setLanguage(language: AppLanguage) {
        updateSettings { it.copy(language = language) }
    }

    suspend fun setFontScale(level: FontScaleLevel) {
        updateSettings { it.copy(fontScaleLevel = level) }
    }

    suspend fun setDailyLimitMinutes(minutes: Int) {
        updateSettings { it.copy(dailyLimitMinutes = minutes.coerceAtLeast(0)) }
    }

    suspend fun setBedtime(enabled: Boolean, hour: Int, minute: Int) {
        updateSettings {
            it.copy(
                bedtimeEnabled = enabled,
                bedtimeHour = hour.coerceIn(0, 23),
                bedtimeMinute = minute.coerceIn(0, 59),
            )
        }
    }

    suspend fun setAutoPlayNext(enabled: Boolean) {
        updateSettings { it.copy(autoPlayNext = enabled) }
    }

    suspend fun toggleHiddenCategory(categoryId: String) {
        updateSettings { s ->
            val updated = if (categoryId in s.hiddenCategoryIds) {
                s.hiddenCategoryIds - categoryId
            } else {
                s.hiddenCategoryIds + categoryId
            }
            s.copy(hiddenCategoryIds = updated)
        }
    }

    suspend fun toggleHiddenSong(songId: String) {
        updateSettings { s ->
            val updated = if (songId in s.hiddenSongIds) {
                s.hiddenSongIds - songId
            } else {
                s.hiddenSongIds + songId
            }
            s.copy(hiddenSongIds = updated)
        }
    }

    suspend fun resetTodayWatchTime() {
        updateSettings { it.copy(watchedSecondsToday = 0, lastWatchDate = todayDateKey()) }
    }

    suspend fun setCustomParentPin(pin: String?) {
        updateSettings { it.copy(customParentPin = pin?.takeIf { p -> p.isNotBlank() }) }
    }

    private fun todayDateKey(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }
}
