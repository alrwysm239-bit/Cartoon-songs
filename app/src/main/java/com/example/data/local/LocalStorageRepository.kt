package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppSettings
import com.example.data.model.Category
import com.example.data.model.FontScaleLevel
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

    private val favoritesAdapter = moshi.adapter<List<String>>(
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
    private val playCountsAdapter = moshi.adapter<Map<String, Int>>(
        Types.newParameterizedType(Map::class.java, String::class.java, Int::class.javaObjectType)
    )
    private val settingsAdapter = moshi.adapter(AppSettings::class.java)

    private object Keys {
        val FAVORITE_IDS = stringPreferencesKey("favorite_ids")
        val RECENT_IDS = stringPreferencesKey("recent_ids")
        val PLAY_COUNTS = stringPreferencesKey("play_counts")
        val PLAYLISTS = stringPreferencesKey("playlists")
        val SETTINGS = stringPreferencesKey("settings")
        val CACHED_CATEGORIES = stringPreferencesKey("cached_categories")
        val CACHED_SONGS = stringPreferencesKey("cached_songs")
    }

    val favoriteIdsFlow: Flow<List<String>> = context.appDataStore.data.map { prefs ->
        prefs[Keys.FAVORITE_IDS]?.let { json ->
            runCatching { favoritesAdapter.fromJson(json) }.getOrNull()
        } ?: emptyList()
    }

    val recentIdsFlow: Flow<List<String>> = context.appDataStore.data.map { prefs ->
        prefs[Keys.RECENT_IDS]?.let { json ->
            runCatching { favoritesAdapter.fromJson(json) }.getOrNull()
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
        return runCatching { categoriesAdapter.fromJson(json) }.getOrNull()
    }

    suspend fun getCachedSongs(): List<Song>? {
        val prefs = context.appDataStore.data.first()
        val json = prefs[Keys.CACHED_SONGS] ?: return null
        return runCatching { songsAdapter.fromJson(json) }.getOrNull()
    }

    suspend fun saveCachedCatalog(categories: List<Category>, songs: List<Song>) {
        context.appDataStore.edit { prefs ->
            prefs[Keys.CACHED_CATEGORIES] = categoriesAdapter.toJson(categories)
            prefs[Keys.CACHED_SONGS] = songsAdapter.toJson(songs)
        }
    }

    suspend fun toggleFavorite(songId: String) {
        context.appDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_IDS]?.let {
                runCatching { favoritesAdapter.fromJson(it) }.getOrNull()
            } ?: emptyList()
            val updated = if (songId in current) {
                current - songId
            } else {
                listOf(songId) + current
            }
            prefs[Keys.FAVORITE_IDS] = favoritesAdapter.toJson(updated)
        }
    }

    suspend fun recordPlayed(songId: String) {
        context.appDataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_IDS]?.let {
                runCatching { favoritesAdapter.fromJson(it) }.getOrNull()
            } ?: StarterCatalog.initialRecentIds
            val updated = (listOf(songId) + current.filterNot { it == songId }).take(25)
            prefs[Keys.RECENT_IDS] = favoritesAdapter.toJson(updated)

            val counts = prefs[Keys.PLAY_COUNTS]?.let {
                runCatching { playCountsAdapter.fromJson(it) }.getOrNull()
            }?.toMutableMap() ?: mutableMapOf()
            counts[songId] = (counts[songId] ?: 0) + 1
            prefs[Keys.PLAY_COUNTS] = playCountsAdapter.toJson(counts)
        }
    }

    suspend fun clearHistory() {
        context.appDataStore.edit { prefs ->
            prefs[Keys.RECENT_IDS] = favoritesAdapter.toJson(emptyList())
        }
    }

    suspend fun savePlaylists(playlists: List<UserPlaylist>) {
        context.appDataStore.edit { prefs ->
            prefs[Keys.PLAYLISTS] = playlistsAdapter.toJson(playlists)
        }
    }

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        context.appDataStore.edit { prefs ->
            val current = prefs[Keys.SETTINGS]?.let {
                runCatching { settingsAdapter.fromJson(it) }.getOrNull()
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
        updateSettings { current ->
            current.copy(
                watchedSecondsToday = current.watchedSecondsToday + secondsToAdd,
                lastWatchDate = todayDateKey(),
            )
        }
    }

    suspend fun setThemeDark(isDark: Boolean) {
        updateSettings { it.copy(isDarkTheme = isDark) }
    }

    suspend fun setFontScale(level: FontScaleLevel) {
        updateSettings { it.copy(fontScaleLevel = level) }
    }

    suspend fun setDailyLimitMinutes(minutes: Int) {
        updateSettings { it.copy(dailyLimitMinutes = minutes.coerceAtLeast(0)) }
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
