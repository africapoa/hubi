package com.africapoa.hubi.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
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
    val photoUrl: String? = null,
    val coverPhotoUrl: String? = null,
    val role: String = "customer",  // customer, provider, admin
    val isLoggedIn: Boolean = false,
    val authToken: String? = null,
    val refreshToken: String? = null,
    val userId: String? = null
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
                photoUrl = preferences[PHOTO_URL],
                coverPhotoUrl = preferences[COVER_PHOTO_URL],
                role = preferences[ROLE] ?: "customer",
                isLoggedIn = preferences[IS_LOGGED_IN] ?: false,
                authToken = preferences[AUTH_TOKEN],
                refreshToken = preferences[REFRESH_TOKEN],
                userId = preferences[USER_ID]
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

    suspend fun setCoverPhotoUrl(value: String?) {
        dataStore.edit { prefs ->
            if (value != null) {
                prefs[COVER_PHOTO_URL] = value
            } else {
                prefs.remove(COVER_PHOTO_URL)
            }
        }
    }

    suspend fun setRole(value: String) {
        dataStore.edit { prefs ->
            prefs[ROLE] = value
        }
    }

    suspend fun setAuthToken(token: String) {
        dataStore.edit { prefs ->
            prefs[AUTH_TOKEN] = token
        }
    }

    suspend fun setRefreshToken(token: String) {
        dataStore.edit { prefs ->
            prefs[REFRESH_TOKEN] = token
        }
    }

    suspend fun setUserId(userId: String) {
        dataStore.edit { prefs ->
            prefs[USER_ID] = userId
        }
    }

    suspend fun setLoggedIn(isLoggedIn: Boolean) {
        dataStore.edit { prefs ->
            prefs[IS_LOGGED_IN] = isLoggedIn
        }
    }

    /**
     * Set all auth-related data at once after successful login
     */
    suspend fun setAuthData(token: String, refreshToken: String? = null, userId: String, phoneNumber: String, name: String? = null, email: String? = null, photoUrl: String? = null, coverPhotoUrl: String? = null, role: String? = null) {
        dataStore.edit { prefs ->
            prefs[AUTH_TOKEN] = token
            prefs[USER_ID] = userId
            prefs[PHONE] = phoneNumber
            prefs[IS_LOGGED_IN] = true

            if (refreshToken != null) {
                prefs[REFRESH_TOKEN] = refreshToken
            }
            if (name != null) {
                prefs[NAME] = name
            }
            if (email != null) {
                prefs[EMAIL] = email
            }
            if (photoUrl != null) {
                prefs[PHOTO_URL] = photoUrl
            }
            if (coverPhotoUrl != null) {
                prefs[COVER_PHOTO_URL] = coverPhotoUrl
            }
            if (role != null) {
                prefs[ROLE] = role
            }
        }
    }

    /**
     * Clear all auth data on logout
     */
    suspend fun logout() {
        dataStore.edit { prefs ->
            prefs.remove(AUTH_TOKEN)
            prefs.remove(REFRESH_TOKEN)
            prefs.remove(USER_ID)
            prefs[IS_LOGGED_IN] = false
            // Optionally clear other user data
            // prefs.clear() // This would clear everything including name, email, etc.
        }
    }

    /**
     * Get the current language preference
     */
    val language: Flow<String> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            preferences[LANGUAGE] ?: "swahili" // Default to Swahili
        }

    /**
     * Set the app language
     */
    suspend fun setLanguage(language: String) {
        android.util.Log.d("UserPreferences", "💾 Saving language: $language")
        dataStore.edit { prefs ->
            prefs[LANGUAGE] = language
        }
        android.util.Log.d("UserPreferences", "✅ Language saved: $language")
    }

    private companion object {
        val NAME = stringPreferencesKey("name")
        val EMAIL = stringPreferencesKey("email")
        val PHONE = stringPreferencesKey("phone")
        val PHOTO_URL = stringPreferencesKey("photo_url")
        val COVER_PHOTO_URL = stringPreferencesKey("cover_photo_url")
        val ROLE = stringPreferencesKey("role")
        val AUTH_TOKEN = stringPreferencesKey("auth_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val USER_ID = stringPreferencesKey("user_id")
        val IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
        val LANGUAGE = stringPreferencesKey("language")
    }
}
