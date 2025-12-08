package com.africapoa.hubi.data

import android.content.Context
import android.net.Uri
import android.util.Log
import com.africapoa.hubi.BuildConfig
import com.africapoa.hubi.preferences.UserPreferences
import com.africapoa.hubi.ui.screens.ServiceImage
import com.africapoa.hubi.utils.getJson
import com.africapoa.hubi.utils.hubiHeaders
import com.africapoa.hubi.utils.uploadMultipart
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.flow.first

class ServiceOfferingsRepository(private val context: Context) {

    private val baseUrl = BuildConfig.API_URL
    private val gson = Gson()

    /**
     * Create a new service offering
     * @param categoryId Optional category ID
     * @param name Service offering name
     * @param description Optional description
     * @param priceTsh Price in Tanzanian Shillings
     * @param durationMinutes Duration in minutes
     * @param availableFrom Start time in HH:MM format
     * @param availableTo End time in HH:MM format
     * @param displayOrder Display order (0-based)
     * @return Result with created service offering or error
     */
    suspend fun createServiceOffering(
        categoryId: Int?,
        name: String,
        description: String? = null,
        priceTsh: Int? = null,
        durationMinutes: Int? = null,
        availableFrom: String? = null,
        availableTo: String? = null,
        displayOrder: Int = 0
    ): Result<ServiceOfferingCreateResponse> {
        return try {
            val userPreferences = UserPreferences(context)
            val token = userPreferences.profile.first().authToken
                ?: return Result.failure(Exception("Not authenticated"))

            val requestBody = mapOf(
                "category_id" to categoryId,
                "name" to name,
                "description" to description,
                "price_tsh" to priceTsh,
                "duration_minutes" to durationMinutes,
                "available_from" to availableFrom,
                "available_to" to availableTo,
                "display_order" to displayOrder
            )

            val url = "$baseUrl/v1/service-offerings/"
            val responseJson = com.africapoa.hubi.utils.postJson(
                url = url,
                data = gson.toJson(requestBody),
                headers = mapOf("Authorization" to "Bearer $token")
            )

            if (responseJson.isBlank()) {
                return Result.failure(Exception("Create failed - empty response"))
            }

            val response = gson.fromJson(responseJson, ServiceOfferingCreateResponse::class.java)
            Result.success(response)
        } catch (e: Exception) {
            Log.e("ServiceOfferingsRepo", "Error creating service offering", e)
            Result.failure(e)
        }
    }

    /**
     * Get all service offerings for the current provider
     * @return Result with list of service offerings or error
     */
    suspend fun getServiceOfferings(): Result<List<ServiceOfferingCreateResponse>> {
        return try {
            val userPreferences = UserPreferences(context)
            val token = userPreferences.profile.first().authToken
                ?: return Result.failure(Exception("Not authenticated"))

            val url = "$baseUrl/v1/service-offerings/"
            val responseJson = com.africapoa.hubi.utils.getJson(
                url = url,
                headers = mapOf("Authorization" to "Bearer $token")
            )

            if (responseJson.isBlank()) {
                return Result.success(emptyList())
            }

            val offerings = gson.fromJson(responseJson, Array<ServiceOfferingCreateResponse>::class.java).toList()
            Result.success(offerings)
        } catch (e: Exception) {
            Log.e("ServiceOfferingsRepo", "Error fetching service offerings", e)
            Result.failure(e)
        }
    }

    /**
     * Update an existing service offering
     * @return Result with updated service offering or error
     */
    suspend fun updateServiceOffering(
        offeringId: Int,
        categoryId: Int? = null,
        name: String? = null,
        description: String? = null,
        priceTsh: Int? = null,
        durationMinutes: Int? = null,
        availableFrom: String? = null,
        availableTo: String? = null,
        displayOrder: Int? = null,
        isActive: Boolean? = null
    ): Result<ServiceOfferingCreateResponse> {
        return try {
            val userPreferences = UserPreferences(context)
            val token = userPreferences.profile.first().authToken
                ?: return Result.failure(Exception("Not authenticated"))

            val requestBody = mutableMapOf<String, Any?>()
            categoryId?.let { requestBody["category_id"] = it }
            name?.let { requestBody["name"] = it }
            description?.let { requestBody["description"] = it }
            priceTsh?.let { requestBody["price_tsh"] = it }
            durationMinutes?.let { requestBody["duration_minutes"] = it }
            availableFrom?.let { requestBody["available_from"] = it }
            availableTo?.let { requestBody["available_to"] = it }
            displayOrder?.let { requestBody["display_order"] = it }
            isActive?.let { requestBody["is_active"] = it }

            val url = "$baseUrl/v1/service-offerings/$offeringId"
            val responseJson = com.africapoa.hubi.utils.putJson(
                url = url,
                data = gson.toJson(requestBody),
                headers = mapOf("Authorization" to "Bearer $token")
            )

            if (responseJson.isBlank()) {
                return Result.failure(Exception("Update failed - empty response"))
            }

            val response = gson.fromJson(responseJson, ServiceOfferingCreateResponse::class.java)
            Result.success(response)
        } catch (e: Exception) {
            Log.e("ServiceOfferingsRepo", "Error updating service offering", e)
            Result.failure(e)
        }
    }

    /**
     * Delete a service offering
     * @param offeringId The service offering ID to delete
     * @return Result indicating success or error
     */
    suspend fun deleteServiceOffering(offeringId: Int): Result<Unit> {
        return try {
            val userPreferences = UserPreferences(context)
            val token = userPreferences.profile.first().authToken
                ?: return Result.failure(Exception("Not authenticated"))

            val url = "$baseUrl/v1/service-offerings/$offeringId"
            com.africapoa.hubi.utils.deleteJson(
                url = url,
                headers = mapOf("Authorization" to "Bearer $token")
            )

            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ServiceOfferingsRepo", "Error deleting service offering", e)
            Result.failure(e)
        }
    }

    /**
     * Upload an image for a service offering
     * @param offeringId The service offering ID
     * @param imageUri The image URI from device
     * @param caption Optional image caption
     * @param isPrimary Whether this is the primary/cover image
     * @return Result with uploaded image data or error
     */
    suspend fun uploadServiceImage(
        offeringId: Int,
        imageUri: Uri,
        caption: String? = null,
        isPrimary: Boolean = false
    ): Result<ImageUploadResponse> {
        return try {
            val userPreferences = UserPreferences(context)
            val token = userPreferences.profile.first().authToken
                ?: return Result.failure(Exception("Not authenticated"))

            // Read image bytes from URI
            val inputStream = context.contentResolver.openInputStream(imageUri)
                ?: return Result.failure(Exception("Cannot read image"))

            val imageBytes = inputStream.readBytes()
            inputStream.close()

            // Determine filename from URI
            val filename = imageUri.lastPathSegment ?: "image.jpg"

            // Prepare multipart request
            val files = mapOf(
                "file" to Pair(filename, imageBytes)
            )

            val fields = mutableMapOf<String, String>()
            caption?.let { fields["caption"] = it }
            fields["is_primary"] = isPrimary.toString()

            // Upload
            val url = "$baseUrl/v1/service-offerings/$offeringId/images"
            val responseJson = uploadMultipart(
                url = url,
                files = files,
                fields = fields,
                setHeaders = hubiHeaders(mapOf("Authorization" to "Bearer $token"))
            )

            if (responseJson.isBlank()) {
                return Result.failure(Exception("Upload failed - empty response"))
            }

            val response = gson.fromJson(responseJson, ImageUploadResponse::class.java)
            Result.success(response)
        } catch (e: Exception) {
            Log.e("ServiceOfferingsRepo", "Error uploading image", e)
            Result.failure(e)
        }
    }

    /**
     * Delete a service offering image
     * @param imageId The image ID to delete
     */
    suspend fun deleteServiceImage(imageId: Int): Result<Unit> {
        return try {
            val userPreferences = UserPreferences(context)
            val token = userPreferences.profile.first().authToken
                ?: return Result.failure(Exception("Not authenticated"))

            val url = "$baseUrl/v1/uploads/service-image/$imageId"

            // Use DELETE method from IOUtils
            com.africapoa.hubi.utils.deleteJson(
                url = url,
                headers = mapOf("Authorization" to "Bearer $token")
            )

            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ServiceOfferingsRepo", "Error deleting image", e)
            Result.failure(e)
        }
    }

    /**
     * Get all images for a service offering
     * @param offeringId The service offering ID
     * @return Result with list of service images or error
     */
    suspend fun getServiceImages(offeringId: Int): Result<List<ServiceImage>> {
        return try {
            val url = "$baseUrl/v1/uploads/service-images/$offeringId"
            val responseJson = getJson(url = url, headers = emptyMap())

            if (responseJson.isBlank()) {
                return Result.success(emptyList())
            }

            val response = gson.fromJson(responseJson, ServiceImagesListDto::class.java)
            val images = response.images.map { dto ->
                ServiceImage(
                    id = dto.id,
                    url = dto.imageUrl,
                    caption = dto.caption,
                    displayOrder = dto.displayOrder,
                    isPrimary = dto.isPrimary
                )
            }
            Result.success(images)
        } catch (e: Exception) {
            Log.e("ServiceOfferingsRepo", "Error fetching service images", e)
            Result.failure(e)
        }
    }

    /**
     * Update service image metadata (caption, order, primary status)
     */
    suspend fun updateServiceImage(
        offeringId: Int,
        imageId: Int,
        caption: String? = null,
        displayOrder: Int? = null,
        isPrimary: Boolean? = null
    ): Result<ServiceImage> {
        return try {
            val userPreferences = UserPreferences(context)
            val token = userPreferences.profile.first().authToken
                ?: return Result.failure(Exception("Not authenticated"))

            // Build multipart fields (using form data even for metadata updates)
            val fields = mutableMapOf<String, String>()
            caption?.let { fields["caption"] = it }
            displayOrder?.let { fields["display_order"] = it.toString() }
            isPrimary?.let { fields["is_primary"] = it.toString() }

            val url = "$baseUrl/v1/service-offerings/$offeringId/images/$imageId"

            // Use multipart for PUT as well (FastAPI expects form data)
            val responseJson = uploadMultipart(
                url = url,
                files = emptyMap(),  // No file, just fields
                fields = fields,
                setHeaders = hubiHeaders(mapOf(
                    "Authorization" to "Bearer $token",
                    "X-HTTP-Method-Override" to "PUT"  // Some servers need this
                ))
            )

            val response = gson.fromJson(responseJson, ServiceImageDto::class.java)
            Result.success(response.toDomain())
        } catch (e: Exception) {
            Log.e("ServiceOfferingsRepo", "Error updating image", e)
            Result.failure(e)
        }
    }
}

// Response DTOs
data class ServiceOfferingCreateResponse(
    val id: Int,
    @SerializedName("provider_profile_id") val providerProfileId: Int,
    @SerializedName("category_id") val categoryId: Int?,
    val name: String,
    val description: String?,
    @SerializedName("price_tsh") val priceTsh: Int?,
    @SerializedName("duration_minutes") val durationMinutes: Int?,
    @SerializedName("available_from") val availableFrom: String?,
    @SerializedName("available_to") val availableTo: String?,
    @SerializedName("display_order") val displayOrder: Int,
    @SerializedName("is_active") val isActive: Boolean,
    val images: List<ServiceImageDto> = emptyList()
)

data class ImageUploadResponse(
    val id: Int,
    @SerializedName("image_url") val imageUrl: String,
    val message: String
)

// DTO for service images list endpoint response
data class ServiceImagesListDto(
    val images: List<ServiceImageItemDto>,
    val count: Int
)

data class ServiceImageItemDto(
    val id: Int,
    @SerializedName("image_url") val imageUrl: String,
    val caption: String?,
    @SerializedName("display_order") val displayOrder: Int,
    @SerializedName("is_primary") val isPrimary: Boolean
)

// Reuse ServiceImageDto from DiscoveryDtos
private fun ServiceImageDto.toDomain(): ServiceImage {
    return ServiceImage(
        id = id,
        url = url,
        caption = caption,
        displayOrder = displayOrder,
        fileSizeBytes = fileSizeBytes,
        widthPx = widthPx,
        heightPx = heightPx,
        isPrimary = isPrimary
    )
}
