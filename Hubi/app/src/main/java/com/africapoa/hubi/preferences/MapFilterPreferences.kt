package com.africapoa.hubi.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.mapFilterDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "map_filters"
)

data class MapFilterState(
    val showOpenNow: Boolean = false,
    val selectedCategories: Set<String> = emptySet()
)

class MapFilterPreferences(context: Context) {

    private val dataStore = context.mapFilterDataStore

    val state: Flow<MapFilterState> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            MapFilterState(
                showOpenNow = preferences[SHOW_OPEN_NOW] ?: false,
                selectedCategories = preferences[SELECTED_CATEGORIES] ?: emptySet()
            )
        }

    suspend fun setShowOpenNow(value: Boolean) {
        dataStore.edit { prefs ->
            prefs[SHOW_OPEN_NOW] = value
        }
    }

    suspend fun setSelectedCategories(categories: Set<String>) {
        dataStore.edit { prefs ->
            prefs[SELECTED_CATEGORIES] = categories
        }
    }

    private companion object {
        val SHOW_OPEN_NOW = booleanPreferencesKey("show_open_now")
        val SELECTED_CATEGORIES = stringSetPreferencesKey("selected_categories")
    }
}
