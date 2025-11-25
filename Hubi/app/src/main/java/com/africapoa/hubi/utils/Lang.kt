package com.africapoa.hubi.utils

import android.content.Context
import android.util.Log

/**
 * Localization utility for loading and accessing translated strings from JSON files.
 *
 * Usage:
 * ```
 * // Initialize (once in Application or MainActivity)
 * Lang.init(context, "swahili")
 *
 * // Simple string
 * val text = Lang.str("login.welcome")  // "Karibu!"
 *
 * // With placeholders
 * val distance = Lang.str("common.distance", "km" to 5)  // "5 km"
 * val title = Lang.str("map.titleNearby", "area" to "Kimara")  // "Karibu na Kimara"
 * ```
 */
object Lang {
    private const val TAG = "Lang"
    private lateinit var strings: JsonQ
    private lateinit var appContext: Context
    private var isInitialized = false
    private var currentLanguage = "swahili"

    /**
     * Initialize the localization system with a language file from assets.
     *
     * @param context Android context
     * @param language Language file name without extension (default: "swahili")
     */
    fun init(context: Context, language: String = "swahili") {
        appContext = context.applicationContext
        loadLanguage(language)
    }

    /**
     * Switch to a different language at runtime
     *
     * @param language Language file name without extension ("swahili" or "english")
     */
    fun switchLanguage(language: String) {
        if (::appContext.isInitialized) {
            loadLanguage(language)
        } else {
            Log.e(TAG, "Cannot switch language before initialization")
        }
    }

    /**
     * Get the current language code
     */
    fun getCurrentLanguage(): String = currentLanguage

    private fun loadLanguage(language: String) {
        try {
            Log.d(TAG, "Attempting to load: $language.json")
            strings = JsonQ.fromAsset(appContext, "$language.json")
            currentLanguage = language
            isInitialized = true
            Log.d(TAG, "✅ Successfully loaded language: $language")
            // Verify by checking a test key
            val testValue = try { strings.str("login.welcome") } catch (e: Exception) { "ERROR" }
            Log.d(TAG, "Test key 'login.welcome' = '$testValue'")
        } catch (e: Exception) {
            Log.e(TAG, "❌ Failed to load language: $language", e)
            // Try fallback to Swahili
            if (language != "swahili") {
                Log.d(TAG, "Falling back to swahili")
                try {
                    strings = JsonQ.fromAsset(appContext, "swahili.json")
                    currentLanguage = "swahili"
                    isInitialized = true
                } catch (fallbackError: Exception) {
                    Log.e(TAG, "Failed to load fallback language", fallbackError)
                    isInitialized = false
                }
            } else {
                isInitialized = false
            }
        }
    }

    /**
     * Get a localized string by its key path.
     *
     * @param key Dot-notation path to the string (e.g., "login.welcome", "discover.search.placeholder")
     * @param replacements Pairs of placeholder names and their values (e.g., "km" to 5, "name" to "John")
     * @return The localized string with placeholders replaced, or the key itself if not found
     *
     * Example:
     * ```
     * str("common.distance", "km" to 5)  // Returns "5 km" from "{km} km"
     * str("booking.confirmation.message", "providerName" to "Rose Connect")
     * ```
     */
    fun str(key: String, vararg replacements: Pair<String, Any>): String {
        if (!isInitialized) {
            Log.w(TAG, "Lang not initialized. Call Lang.init(context) first.")
            return key
        }

        return try {
            var result = strings.str(key)

            // If empty, return the key as fallback
            if (result.isEmpty()) {
                Log.w(TAG, "String not found for key: $key")
                return key
            }

            // Replace all placeholders
            replacements.forEach { (placeholder, value) ->
                result = result.replace("{$placeholder}", value.toString())
            }

            result
        } catch (e: Exception) {
            Log.e(TAG, "Error getting string for key: $key", e)
            key
        }
    }

    /**
     * Check if a string exists for the given key.
     *
     * @param key Dot-notation path to check
     * @return true if the key exists and has a non-empty value
     */
    fun has(key: String): Boolean {
        if (!isInitialized) return false
        return try {
            strings.str(key).isNotEmpty()
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Get the raw JsonQ instance for advanced queries.
     * Use this only if you need direct access to JsonQ features.
     */
    fun raw(): JsonQ {
        check(isInitialized) { "Lang not initialized" }
        return strings
    }
}
