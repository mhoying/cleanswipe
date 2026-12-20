package com.cleanswipe.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.cleanswipe.app.domain.model.ThemeMode
import com.cleanswipe.app.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "cleanswipe_prefs")

interface UserPreferencesStore {
    val preferences: Flow<UserPreferences>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setDynamicColorEnabled(enabled: Boolean)
    suspend fun recordTrashed(photosCount: Int, bytesFreed: Long)
}

class DataStoreUserPreferencesRepository(
    private val context: Context
) : UserPreferencesStore {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val TOTAL_BYTES_FREED = longPreferencesKey("total_bytes_freed")
        val TOTAL_PHOTOS_TRASHED = intPreferencesKey("total_photos_trashed")
    }

    override val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val modeName = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        val themeMode = runCatching { ThemeMode.valueOf(modeName) }.getOrDefault(ThemeMode.SYSTEM)
        UserPreferences(
            themeMode = themeMode,
            dynamicColorEnabled = prefs[Keys.DYNAMIC_COLOR] ?: true,
            totalBytesFreed = prefs[Keys.TOTAL_BYTES_FREED] ?: 0L,
            totalPhotosTrashed = prefs[Keys.TOTAL_PHOTOS_TRASHED] ?: 0
        )
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    override suspend fun setDynamicColorEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DYNAMIC_COLOR] = enabled
        }
    }

    override suspend fun recordTrashed(photosCount: Int, bytesFreed: Long) {
        if (photosCount <= 0 && bytesFreed <= 0L) return
        context.dataStore.edit { prefs ->
            val currentPhotos = prefs[Keys.TOTAL_PHOTOS_TRASHED] ?: 0
            val currentBytes = prefs[Keys.TOTAL_BYTES_FREED] ?: 0L
            prefs[Keys.TOTAL_PHOTOS_TRASHED] = currentPhotos + photosCount.coerceAtLeast(0)
            prefs[Keys.TOTAL_BYTES_FREED] = currentBytes + bytesFreed.coerceAtLeast(0L)
        }
    }
}
