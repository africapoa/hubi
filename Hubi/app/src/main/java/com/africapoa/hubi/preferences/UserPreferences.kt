package com.africapoa.hubi.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.userDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "user_preferences"
)

data class UserProfile(
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val photoUrl: String? = null
)

class UserPreferences(context: Context) {

    private val dataStore = context.userDataStore

    val profile: Flow<UserProfile> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            UserProfile(
                name = preferences[NAME] ?: "",
                email = preferences[EMAIL] ?: "",
                phone = preferences[PHONE] ?: "",
                photoUrl = preferences[PHOTO_URL]
            )
        }

    suspend fun setName(value: String) {
        dataStore.edit { prefs ->
            prefs[NAME] = value
        }
    }

    suspend fun setEmail(value: String) {
        dataStore.edit { prefs ->
            prefs[EMAIL] = value
        }
    }

    suspend fun setPhone(value: String) {
        dataStore.edit { prefs ->
            prefs[PHONE] = value
        }
    }

    suspend fun setPhotoUrl(value: String?) {
        dataStore.edit { prefs ->
            if (value != null) {
                prefs[PHOTO_URL] = value
            } else {
                prefs.remove(PHOTO_URL)
            }
        }
    }

    private companion object {
        val NAME = stringPreferencesKey("name")
        val EMAIL = stringPreferencesKey("email")
        val PHONE = stringPreferencesKey("phone")
        val PHOTO_URL = stringPreferencesKey("photo_url")
    }
}
