package com.syntrix.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "syntrix_settings")

class SettingsStore(private val context: Context) {
    private val recentCountKey = intPreferencesKey("recent_projects_count")

    /** How many projects the dashboard lists under "Recent Projects". */
    val recentCount: Flow<Int> = context.settingsDataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[recentCountKey] ?: DEFAULT_RECENT_COUNT }

    suspend fun setRecentCount(count: Int) {
        context.settingsDataStore.edit { it[recentCountKey] = count }
    }

    companion object {
        const val DEFAULT_RECENT_COUNT = 3
        val RECENT_COUNT_OPTIONS = listOf(3, 5, 10)
    }
}
