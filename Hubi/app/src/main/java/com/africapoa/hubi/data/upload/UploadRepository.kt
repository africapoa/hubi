package com.africapoa.hubi.data.upload

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.africapoa.hubi.BuildConfig
import com.africapoa.hubi.utils.hubiHeaders
import com.africapoa.hubi.utils.uploadMultipart
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import kotlin.math.max

data class PhotoUploadResponse(
    @SerializedName("photo_url") val photoUrl: String,
    val message: String
)

data class ServiceImageResponse(
    val id: Int,
    @SerializedName("image_url") val imageUrl: String,
    val caption: String?,
    @SerializedName("display_order") val displayOrder: Int,
    @SerializedName("is_primary") val isPrimary: Boolean
)

object UploadRepository {
    private val gson = Gson()
    private const val TAG = "UploadRepository"

    // Max dimension for service images (longest side)
    private const val MAX_IMAGE_DIMENSION = 1920
    // JPEG compression quality (0-100)
    private const val JPEG_QUALITY = 85
    // SharedPreferences key for uploaded image hashes
    private const val PREFS_NAME = "uploaded_images"
    private const val KEY_PREFIX = "hashes_"

    /**
     * Upload profile photo to backend
     */
    suspend fun uploadProfilePhoto(
        context: Context,
        imageUri: Uri,
        authToken: String
    ): Result<PhotoUploadResponse> {
        return uploadPhoto(context, imageUri, authToken, "/v1/uploads/photo")
    }

    /**
     * Upload cover photo to backend
     */
    suspend fun uploadCoverPhoto(
        context: Context,
        imageUri: Uri,
        authToken: String
    ): Result<PhotoUploadResponse> {
        return uploadPhoto(context, imageUri, authToken, "/v1/uploads/cover-photo")
    }

    private suspend fun uploadPhoto(
        context: Context,
        imageUri: Uri,
        authToken: String,
        endpoint: String
    ): Result<PhotoUploadResponse> {
        return try {
            val baseUrl = BuildConfig.API_URL.trimEnd('/')
            val url = "$baseUrl$endpoint"

            Log.d(TAG, "Uploading photo to: $url")

            // Read image bytes from URI
            val imageBytes = context.contentResolver.openInputStream(imageUri)?.use {
                it.readBytes()
            } ?: return Result.failure(Exception("Imeshindikana kusoma picha"))

            Log.d(TAG, "Image size: ${imageBytes.size} bytes")

            // Determine content type and filename
            val mimeType = context.contentResolver.getType(imageUri) ?: "image/jpeg"
            val extension = when (mimeType) {
                "image/png" -> ".png"
                "image/webp" -> ".webp"
                else -> ".jpg"
            }
            val filename = "photo$extension"

            // Use uploadMultipart from IOUtils
            val responseBody = uploadMultipart(
                url = url,
                files = mapOf("file" to Pair(filename, imageBytes)),
                fields = emptyMap(),
                setHeaders = hubiHeaders(mapOf("Authorization" to "Bearer $authToken"))
            )

            Log.d(TAG, "Response body: $responseBody")

            if (responseBody.isBlank()) {
                return Result.failure(Exception("Imeshindikana kupakia picha - jibu tupu"))
            }

            val response = gson.fromJson(responseBody, PhotoUploadResponse::class.java)
            if (response != null) {
                Log.d(TAG, "Upload successful: ${response.photoUrl}")
                Result.success(response)
            } else {
                Result.failure(Exception("Imeshindikana kupata jibu"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error uploading photo", e)
            Result.failure(Exception("Imeshindikana kupakia picha: ${e.message}"))
        }
    }

    /**
     * Upload service portfolio image to backend
     * Images are automatically scaled down and compressed to JPEG
     * Checks for duplicates using MD5 hash
     */
    suspend fun uploadServiceImage(
        context: Context,
        imageUri: Uri,
        authToken: String,
        serviceOfferingId: Int,
        caption: String? = null
    ): Result<ServiceImageResponse> {
        return try {
            val baseUrl = BuildConfig.API_URL.trimEnd('/')
            val url = "$baseUrl/v1/uploads/service-image/$serviceOfferingId"

            Log.d(TAG, "Uploading service image to: $url")

            // Process image: scale and compress to JPEG
            val processedBytes = processImage(context, imageUri)
                ?: return Result.failure(Exception("Imeshindikana kusoma picha"))

            Log.d(TAG, "Processed image size: ${processedBytes.size} bytes")

            // Check for duplicate using MD5 hash
            val hash = calculateMD5(processedBytes)
            if (isImageAlreadyUploaded(context, serviceOfferingId, hash)) {
                Log.w(TAG, "Duplicate image detected (hash: $hash)")
                return Result.failure(Exception("Picha hii tayari imepakiwa"))
            }

            // Always use .jpg since we convert to JPEG
            val filename = "service.jpg"

            // Prepare fields (caption if provided)
            val fields = if (!caption.isNullOrBlank()) {
                mapOf("caption" to caption)
            } else {
                emptyMap()
            }

            // Use uploadMultipart from IOUtils
            val responseBody = uploadMultipart(
                url = url,
                files = mapOf("file" to Pair(filename, processedBytes)),
                fields = fields,
                setHeaders = hubiHeaders(mapOf("Authorization" to "Bearer $authToken"))
            )

            Log.d(TAG, "Response body: $responseBody")

            if (responseBody.isBlank()) {
                return Result.failure(Exception("Imeshindikana kupakia picha - jibu tupu"))
            }

            val response = gson.fromJson(responseBody, ServiceImageResponse::class.java)
            if (response != null) {
                Log.d(TAG, "Service image upload successful: ${response.imageUrl}")
                // Save hash to prevent re-uploading same image
                saveImageHash(context, serviceOfferingId, hash)
                Result.success(response)
            } else {
                Result.failure(Exception("Imeshindikana kupata jibu"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error uploading service image", e)
            Result.failure(Exception("Imeshindikana kupakia picha: ${e.message}"))
        }
    }

    /**
     * Process image: scale down if needed and compress to JPEG
     */
    private fun processImage(context: Context, uri: Uri): ByteArray? {
        return try {
            // Read original bitmap with sample size for memory efficiency
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            }

            val originalWidth = options.outWidth
            val originalHeight = options.outHeight

            if (originalWidth <= 0 || originalHeight <= 0) {
                Log.e(TAG, "Invalid image dimensions: ${originalWidth}x${originalHeight}")
                return null
            }

            Log.d(TAG, "Original image: ${originalWidth}x${originalHeight}")

            // Calculate sample size for efficient loading
            val sampleSize = calculateSampleSize(originalWidth, originalHeight, MAX_IMAGE_DIMENSION)

            // Decode with sample size
            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
            }
            val bitmap = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOptions)
            } ?: return null

            // Scale down if still too large
            val scaledBitmap = scaleIfNeeded(bitmap, MAX_IMAGE_DIMENSION)
            if (scaledBitmap != bitmap) {
                bitmap.recycle()
            }

            Log.d(TAG, "Final image: ${scaledBitmap.width}x${scaledBitmap.height}")

            // Compress to JPEG
            val outputStream = ByteArrayOutputStream()
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, outputStream)
            scaledBitmap.recycle()

            outputStream.toByteArray()
        } catch (e: Exception) {
            Log.e(TAG, "Error processing image", e)
            null
        }
    }

    /**
     * Calculate sample size for BitmapFactory to efficiently load large images
     */
    private fun calculateSampleSize(width: Int, height: Int, maxDimension: Int): Int {
        var sampleSize = 1
        val maxOriginal = max(width, height)
        while (maxOriginal / sampleSize > maxDimension * 2) {
            sampleSize *= 2
        }
        return sampleSize
    }

    /**
     * Scale bitmap down if larger than max dimension
     */
    private fun scaleIfNeeded(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val maxOriginal = max(width, height)

        if (maxOriginal <= maxDimension) {
            return bitmap
        }

        val scale = maxDimension.toFloat() / maxOriginal
        val newWidth = (width * scale).toInt()
        val newHeight = (height * scale).toInt()

        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
    }

    /**
     * Calculate MD5 hash of byte array
     */
    private fun calculateMD5(bytes: ByteArray): String {
        val md = MessageDigest.getInstance("MD5")
        val digest = md.digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    /**
     * Check if image with this hash was already uploaded for this service offering
     */
    private fun isImageAlreadyUploaded(context: Context, serviceOfferingId: Int, hash: String): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = "$KEY_PREFIX$serviceOfferingId"
        val existingHashes = prefs.getStringSet(key, emptySet()) ?: emptySet()
        return hash in existingHashes
    }

    /**
     * Save image hash after successful upload
     */
    private fun saveImageHash(context: Context, serviceOfferingId: Int, hash: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = "$KEY_PREFIX$serviceOfferingId"
        val existingHashes = prefs.getStringSet(key, emptySet())?.toMutableSet() ?: mutableSetOf()
        existingHashes.add(hash)
        prefs.edit().putStringSet(key, existingHashes).apply()
        Log.d(TAG, "Saved hash $hash for service $serviceOfferingId")
    }

    /**
     * Clear uploaded hashes for a service offering (call when image is deleted)
     */
    fun clearImageHash(context: Context, serviceOfferingId: Int, hash: String? = null) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = "$KEY_PREFIX$serviceOfferingId"
        if (hash == null) {
            // Clear all hashes for this offering
            prefs.edit().remove(key).apply()
        } else {
            // Remove specific hash
            val existingHashes = prefs.getStringSet(key, emptySet())?.toMutableSet() ?: mutableSetOf()
            existingHashes.remove(hash)
            prefs.edit().putStringSet(key, existingHashes).apply()
        }
    }
}
