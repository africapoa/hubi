package com.africapoa.hubi.data.location

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import android.util.Log
import com.africapoa.hubi.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Offline location database manager.
 * Downloads and manages a local SQLite database of Tanzania locations.
 */
object LocationDatabase {
    private const val TAG = "LocationDatabase"
    private const val DB_NAME = "locations.db"
    private const val METADATA_PREFS = "location_db_metadata"

    private var database: SQLiteDatabase? = null

    /**
     * Initialize the database. Downloads if not present or outdated.
     */
    suspend fun initialize(context: Context): Boolean = withContext(Dispatchers.IO) {
        try {
            val dbFile = getDatabaseFile(context)

            // Check if database exists and is valid
            if (dbFile.exists() && isDatabaseValid(dbFile)) {
                // Check for updates if connected
                checkForUpdates(context)
                return@withContext true
            }

            // Download the database
            Log.i(TAG, "Database not found or invalid. Downloading...")
            return@withContext downloadDatabase(context)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize database", e)
            false
        }
    }

    /**
     * Search locations by name with optional filters.
     * Implements hierarchical search:
     * - If query matches a region -> return all districts in that region
     * - If query matches a district -> return all streets in that district
     */
    suspend fun searchLocations(
        query: String,
        context: Context,
        type: String? = null,
        district: String? = null,
        lat: Double? = null,
        lng: Double? = null,
        radius: Double = 50.0,
        limit: Int = 20
    ): List<LocationResult> = withContext(Dispatchers.IO) {
        try {
            val db = getDatabase(context) ?: run {
                Log.e(TAG, "Database not initialized")
                return@withContext emptyList()
            }

            if (query.isEmpty()) {
                return@withContext emptyList()
            }

            // HIERARCHICAL SEARCH LOGIC - only apply when type is "district"
            // This allows filtering to work properly
            if (type == "district") {
                // First, check if query matches a region name
                val regionCursor = db.query(
                    "locations_search",
                    arrayOf("name"),
                    "type = 'region' AND name LIKE ?",
                    arrayOf("$query%"),
                    null,
                    null,
                    null,
                    "1"
                )

                if (regionCursor.moveToFirst()) {
                    val regionName = regionCursor.getString(0)
                    regionCursor.close()

                    // Query matched a region - return all districts in this region
                    return@withContext searchDistrictsByRegion(db, regionName, lat, lng, limit)
                }
                regionCursor.close()
            } else if (type == "street" || type == null) {
                // Check if query matches a district name for street searches
                val districtCursor = db.query(
                    "locations_search",
                    arrayOf("name"),
                    "type = 'district' AND name LIKE ?",
                    arrayOf("$query%"),
                    null,
                    null,
                    null,
                    "1"
                )

                if (districtCursor.moveToFirst()) {
                    val districtName = districtCursor.getString(0)
                    districtCursor.close()

                    // Query matched a district - return all streets in this district
                    return@withContext searchStreetsByDistrict(db, districtName, lat, lng, radius, limit)
                }
                districtCursor.close()
            }

            // NORMAL SEARCH - no hierarchical match found
            // Build query with filters
            val conditions = mutableListOf<String>()
            val args = mutableListOf<String>()

            // Search across name AND display_name (case-insensitive, fuzzy)
            conditions.add("(name LIKE ? OR name LIKE ? OR display_name LIKE ? OR display_name LIKE ?)")
            args.add("$query%")
            args.add("%$query%")
            args.add("$query%")
            args.add("%$query%")

            // Type filter
            if (type != null) {
                conditions.add("type = ?")
                args.add(type)
            }

            // District filter
            if (district != null) {
                conditions.add("district_name = ?")
                args.add(district)
            }

            val whereClause = conditions.joinToString(" AND ")

            // Query database
            val cursor = db.query(
                "locations_search",
                arrayOf("name", "type", "admin_level", "display_name", "latitude", "longitude", "district_status", "region_name", "district_name", "ward_name"),
                whereClause,
                args.toTypedArray(),
                null,
                null,
                null,
                limit.toString()
            )

            val results = mutableListOf<LocationResult>()

            while (cursor.moveToNext()) {
                val name = cursor.getString(0)
                val locationType = cursor.getString(1)
                val adminLevel = cursor.getString(2)
                val displayName = cursor.getString(3)
                val latitude = cursor.getDouble(4)
                val longitude = cursor.getDouble(5)
                val districtStatus = if (cursor.isNull(6)) null else cursor.getString(6)
                val regionName = if (cursor.isNull(7)) null else cursor.getString(7)
                val districtName = if (cursor.isNull(8)) null else cursor.getString(8)
                val wardName = if (cursor.isNull(9)) null else cursor.getString(9)

                // Build hierarchical display name: "name : ward : district : region"
                val hierarchicalDisplayName = buildHierarchicalDisplayName(
                    name = name,
                    type = locationType,
                    wardName = wardName,
                    districtName = districtName,
                    districtStatus = districtStatus,
                    regionName = regionName
                )

                // Calculate distance if coordinates provided
                val distance = if (lat != null && lng != null) {
                    calculateDistance(lat, lng, latitude, longitude)
                } else {
                    0.0
                }

                // Filter by radius if coordinates provided
                if (lat != null && lng != null && distance > radius) {
                    continue
                }

                // Calculate rank for sorting
                val rank = when {
                    name.equals(query, ignoreCase = true) -> 1
                    name.startsWith(query, ignoreCase = true) -> 2
                    else -> 3
                }

                results.add(
                    LocationResult(
                        name = name,
                        type = locationType,
                        adminLevel = adminLevel,
                        displayName = hierarchicalDisplayName,
                        latitude = latitude,
                        longitude = longitude,
                        distanceKm = distance,
                        rank = rank,
                        districtStatus = districtStatus
                    )
                )
            }

            cursor.close()

            // Sort by rank first, then by distance if coordinates provided
            if (lat != null && lng != null) {
                results.sortWith(compareBy({ it.rank }, { it.distanceKm }))
            } else {
                results.sortBy { it.rank }
            }

            return@withContext results.take(limit)
        } catch (e: Exception) {
            Log.e(TAG, "Error searching locations", e)
            emptyList()
        }
    }

    /**
     * Search all districts in a given region.
     */
    private fun searchDistrictsByRegion(
        db: SQLiteDatabase,
        regionName: String,
        lat: Double?,
        lng: Double?,
        limit: Int
    ): List<LocationResult> {
        val cursor = db.query(
            "locations_search",
            arrayOf("name", "type", "admin_level", "display_name", "latitude", "longitude", "district_status"),
            "type = 'district' AND region_name = ?",
            arrayOf(regionName),
            null,
            null,
            "name",
            limit.toString()
        )

        val results = mutableListOf<LocationResult>()

        while (cursor.moveToNext()) {
            val name = cursor.getString(0)
            val locationType = cursor.getString(1)
            val adminLevel = cursor.getString(2)
            val displayName = cursor.getString(3)
            val latitude = cursor.getDouble(4)
            val longitude = cursor.getDouble(5)
            val districtStatus = if (cursor.isNull(6)) null else cursor.getString(6)

            val distance = if (lat != null && lng != null) {
                calculateDistance(lat, lng, latitude, longitude)
            } else {
                0.0
            }

            results.add(
                LocationResult(
                    name = name,
                    type = locationType,
                    adminLevel = adminLevel,
                    displayName = displayName,
                    latitude = latitude,
                    longitude = longitude,
                    distanceKm = distance,
                    rank = 1,
                    districtStatus = districtStatus
                )
            )
        }

        cursor.close()

        // Sort by distance if coordinates provided
        if (lat != null && lng != null) {
            results.sortBy { it.distanceKm }
        }

        return results
    }

    /**
     * Search all streets in a given district.
     */
    private fun searchStreetsByDistrict(
        db: SQLiteDatabase,
        districtName: String,
        lat: Double?,
        lng: Double?,
        radius: Double,
        limit: Int
    ): List<LocationResult> {
        val cursor = db.query(
            "locations_search",
            arrayOf("name", "type", "admin_level", "display_name", "latitude", "longitude"),
            "type = 'street' AND district_name = ?",
            arrayOf(districtName),
            null,
            null,
            "name",
            limit.toString()
        )

        val results = mutableListOf<LocationResult>()

        while (cursor.moveToNext()) {
            val name = cursor.getString(0)
            val locationType = cursor.getString(1)
            val adminLevel = cursor.getString(2)
            val displayName = cursor.getString(3)
            val latitude = cursor.getDouble(4)
            val longitude = cursor.getDouble(5)

            val distance = if (lat != null && lng != null) {
                calculateDistance(lat, lng, latitude, longitude)
            } else {
                0.0
            }

            // Filter by radius if coordinates provided
            if (lat != null && lng != null && distance > radius) {
                continue
            }

            results.add(
                LocationResult(
                    name = name,
                    type = locationType,
                    adminLevel = adminLevel,
                    displayName = displayName,
                    latitude = latitude,
                    longitude = longitude,
                    distanceKm = distance,
                    rank = 1,
                    districtStatus = null
                )
            )
        }

        cursor.close()

        // Sort by distance if coordinates provided
        if (lat != null && lng != null) {
            results.sortBy { it.distanceKm }
        }

        return results
    }

    /**
     * Get list of all districts for selection dropdown.
     */
    suspend fun getDistricts(context: Context): List<LocationResult> = withContext(Dispatchers.IO) {
        try {
            val db = getDatabase(context) ?: return@withContext emptyList()

            val cursor = db.query(
                true, // distinct
                "locations_search",
                arrayOf("name", "type", "admin_level", "display_name", "latitude", "longitude", "region_name", "district_status"),
                "type = ? AND region_name IS NOT NULL",
                arrayOf("district"),
                null,
                null,
                "region_name, name",
                null
            )

            val results = mutableListOf<LocationResult>()

            while (cursor.moveToNext()) {
                val name = cursor.getString(0)
                val type = cursor.getString(1)
                val adminLevel = cursor.getString(2)
                val displayName = cursor.getString(3)
                val latitude = cursor.getDouble(4)
                val longitude = cursor.getDouble(5)
                val regionName = cursor.getString(6)
                val districtStatus = if (cursor.isNull(7)) null else cursor.getString(7)

                results.add(
                    LocationResult(
                        name = name,
                        type = type,
                        adminLevel = adminLevel,
                        displayName = "$name : $regionName",
                        latitude = latitude,
                        longitude = longitude,
                        distanceKm = 0.0,
                        rank = 1,
                        districtStatus = districtStatus
                    )
                )
            }

            cursor.close()
            results
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching districts", e)
            emptyList()
        }
    }

    /**
     * Check if database is initialized and ready to use.
     */
    fun isInitialized(context: Context): Boolean {
        val dbFile = getDatabaseFile(context)
        return dbFile.exists() && isDatabaseValid(dbFile)
    }

    // Private helper methods

    private fun getDatabase(context: Context): SQLiteDatabase? {
        if (database == null || !database!!.isOpen) {
            val dbFile = getDatabaseFile(context)
            if (!dbFile.exists()) {
                return null
            }

            try {
                database = SQLiteDatabase.openDatabase(
                    dbFile.absolutePath,
                    null,
                    SQLiteDatabase.OPEN_READONLY
                )
            } catch (e: SQLiteException) {
                Log.e(TAG, "Failed to open database", e)
                return null
            }
        }
        return database
    }

    private fun getDatabaseFile(context: Context): File {
        return File(context.filesDir, DB_NAME)
    }

    private fun isDatabaseValid(dbFile: File): Boolean {
        return try {
            val db = SQLiteDatabase.openDatabase(
                dbFile.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY
            )

            // Check if required table exists
            val cursor = db.rawQuery(
                "SELECT name FROM sqlite_master WHERE type='table' AND name='locations_search'",
                null
            )
            val valid = cursor.count > 0
            cursor.close()
            db.close()
            valid
        } catch (e: Exception) {
            Log.e(TAG, "Database validation failed", e)
            false
        }
    }

    private suspend fun downloadDatabase(context: Context): Boolean = withContext(Dispatchers.IO) {
        try {
            Log.i(TAG, "Starting database download...")

            val client = OkHttpClient.Builder()
                .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
                .build()

            val url = "${BuildConfig.API_URL}/v1/locations/database/download"
            val request = Request.Builder().url(url).build()

            val response = client.newCall(request).execute()

            if (!response.isSuccessful) {
                Log.e(TAG, "Download failed with status: ${response.code}")
                return@withContext false
            }

            val dbFile = getDatabaseFile(context)
            val tempFile = File(context.filesDir, "$DB_NAME.tmp")

            // Download to temporary file
            response.body?.byteStream()?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output)
                }
            }

            // Verify downloaded file
            if (!isDatabaseValid(tempFile)) {
                Log.e(TAG, "Downloaded database is invalid")
                tempFile.delete()
                return@withContext false
            }

            // Move to final location
            if (dbFile.exists()) {
                dbFile.delete()
            }
            tempFile.renameTo(dbFile)

            // Save metadata
            saveMetadata(context)

            Log.i(TAG, "Database downloaded successfully (${dbFile.length() / 1024} KB)")
            return@withContext true
        } catch (e: Exception) {
            Log.e(TAG, "Database download failed", e)
            false
        }
    }

    private suspend fun checkForUpdates(context: Context) = withContext(Dispatchers.IO) {
        try {
            // Only check for updates once per day
            val prefs = context.getSharedPreferences(METADATA_PREFS, Context.MODE_PRIVATE)
            val lastCheck = prefs.getLong("last_update_check", 0)
            val now = System.currentTimeMillis()

            if (now - lastCheck < 24 * 60 * 60 * 1000) {
                return@withContext
            }

            // Fetch remote metadata
            val client = OkHttpClient()
            val url = "${BuildConfig.API_URL}/v1/locations/database/metadata"
            val request = Request.Builder().url(url).build()
            val response = client.newCall(request).execute()

            if (!response.isSuccessful) {
                return@withContext
            }

            val json = JSONObject(response.body?.string() ?: "{}")
            val remoteVersion = json.optString("version", "1.0")
            val remoteTotalRecords = json.optInt("total_records", 0)

            val localVersion = prefs.getString("version", "1.0") ?: "1.0"
            val localTotalRecords = prefs.getInt("total_records", 0)

            // Update if version changed or record count differs significantly
            if (remoteVersion != localVersion ||
                kotlin.math.abs(remoteTotalRecords - localTotalRecords) > 100) {
                Log.i(TAG, "Database update available, downloading...")
                downloadDatabase(context)
            }

            // Update last check time
            prefs.edit().putLong("last_update_check", now).apply()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to check for updates", e)
        }
    }

    private fun saveMetadata(context: Context) {
        try {
            val client = OkHttpClient()
            val url = "${BuildConfig.API_URL}/v1/locations/database/metadata"
            val request = Request.Builder().url(url).build()
            val response = client.newCall(request).execute()

            if (response.isSuccessful) {
                val json = JSONObject(response.body?.string() ?: "{}")
                val prefs = context.getSharedPreferences(METADATA_PREFS, Context.MODE_PRIVATE)
                prefs.edit()
                    .putString("version", json.optString("version", "1.0"))
                    .putString("exported_at", json.optString("exported_at", ""))
                    .putInt("total_records", json.optInt("total_records", 0))
                    .putLong("size_bytes", json.optLong("size_bytes", 0))
                    .apply()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save metadata", e)
        }
    }

    /**
     * Calculate distance between two points using Haversine formula.
     * Returns distance in kilometers.
     */
    private fun calculateDistance(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Double {
        val earthRadius = 6371.0 // Earth's radius in kilometers

        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)

        val a = sin(dLat / 2).pow(2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2).pow(2)

        val c = 2 * asin(sqrt(a))

        return earthRadius * c
    }

    /**
     * Build hierarchical display name in format: "name : ward : district : region"
     * Only includes non-null components.
     */
    private fun buildHierarchicalDisplayName(
        name: String,
        type: String,
        wardName: String?,
        districtName: String?,
        districtStatus: String?,
        regionName: String?
    ): String {
        // Build name with type suffix (e.g., "Kimara Mwisho Bus Stop")
        val nameWithType = when (type) {
            "bus_stop" -> "$name Bus Stop"
            "fuel" -> "$name Petrol Station"
            else -> name
        }

        // Build hierarchy parts with commas
        val hierarchyParts = mutableListOf<String>()

        // Add ward if available
        if (!wardName.isNullOrBlank()) {
            hierarchyParts.add(wardName)
        }

        // Add district (without status to keep it clean)
        if (!districtName.isNullOrBlank()) {
            hierarchyParts.add(districtName)
        }

        // Add region if available
        if (!regionName.isNullOrBlank()) {
            hierarchyParts.add(regionName)
        }

        // Combine name and hierarchy with comma separator
        return if (hierarchyParts.isNotEmpty()) {
            "$nameWithType, ${hierarchyParts.joinToString(", ")}"
        } else {
            nameWithType
        }
    }

    /**
     * Close the database connection.
     */
    fun close() {
        database?.close()
        database = null
    }
}

/**
 * Location search result.
 */
data class LocationResult(
    val name: String,
    val type: String,
    val adminLevel: String?,
    val displayName: String?,
    val latitude: Double,
    val longitude: Double,
    val distanceKm: Double,
    val rank: Int,
    val districtStatus: String? = null
)
