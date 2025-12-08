package com.africapoa.hubi.media

import android.content.Context
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import com.africapoa.hubi.BuildConfig
import com.africapoa.hubi.data.upload.UploadRepository
import com.africapoa.hubi.preferences.UserPreferences
import com.canhub.cropper.CropImageContract
import com.canhub.cropper.CropImageContractOptions
import com.canhub.cropper.CropImageOptions
import com.canhub.cropper.CropImageView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Centralized media handling for image picking, cropping, and uploading.
 * Supports profile photos, cover photos, and service portfolio images.
 */
class MediaManager(
    private val activity: ComponentActivity,
    private val userPreferences: UserPreferences
) {
    companion object {
        private const val TAG = "MediaManager"
    }

    // ==================== Image Types ====================

    enum class ImageType {
        PROFILE,      // 1:1 oval crop, user avatar
        COVER,        // 3:2 wide crop, profile background
        SERVICE       // 4:3 crop, service portfolio images
    }

    // ==================== Callbacks ====================

    interface MediaCallback {
        fun onUploadStarted(type: ImageType)
        fun onUploadSuccess(type: ImageType, imageUrl: String)
        fun onUploadFailure(type: ImageType, error: String)
        fun onCropCancelled(type: ImageType)
    }

    private var callback: MediaCallback? = null
    private var currentImageType: ImageType? = null
    private var currentServiceOfferingId: Int? = null

    // ==================== Crop Launchers ====================

    private val cropLauncher: ActivityResultLauncher<CropImageContractOptions> =
        activity.registerForActivityResult(CropImageContract()) { result ->
            val type = currentImageType ?: return@registerForActivityResult

            if (result.isSuccessful) {
                result.uriContent?.let { croppedUri ->
                    Log.d(TAG, "${type.name} photo cropped: $croppedUri")
                    handleCroppedImage(type, croppedUri)
                }
            } else {
                val error = result.error
                Log.e(TAG, "${type.name} crop failed: ${error?.message}")
                showToast("Imeshindikana kupunguza picha")
                callback?.onCropCancelled(type)
            }
        }

    // Simple image picker for service photos (no cropping)
    private val serviceImagePicker: ActivityResultLauncher<String> =
        activity.registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                Log.d(TAG, "Service photo selected: $uri")
                handleServiceImage(uri)
            } else {
                Log.d(TAG, "Service photo selection cancelled")
                callback?.onCropCancelled(ImageType.SERVICE)
            }
        }

    // ==================== Public Methods ====================

    fun setCallback(callback: MediaCallback) {
        this.callback = callback
    }

    /**
     * Launch image picker with cropping for profile photo
     */
    fun pickProfilePhoto() {
        currentImageType = ImageType.PROFILE
        cropLauncher.launch(getCropOptions(ImageType.PROFILE))
    }

    /**
     * Launch image picker with cropping for cover photo
     */
    fun pickCoverPhoto() {
        currentImageType = ImageType.COVER
        cropLauncher.launch(getCropOptions(ImageType.COVER))
    }

    /**
     * Launch simple image picker for service portfolio photo (no cropping)
     * Images are scaled and compressed during upload
     * @param serviceOfferingId The ID of the service offering to attach this image to
     */
    fun pickServicePhoto(serviceOfferingId: Int) {
        currentImageType = ImageType.SERVICE
        currentServiceOfferingId = serviceOfferingId
        serviceImagePicker.launch("image/*")
    }

    // ==================== Crop Configurations ====================

    private fun getCropOptions(type: ImageType): CropImageContractOptions {
        val options = when (type) {
            ImageType.PROFILE -> CropImageOptions(
                guidelines = CropImageView.Guidelines.ON_TOUCH,
                aspectRatioX = 1,
                aspectRatioY = 1,
                fixAspectRatio = true,
                cropShape = CropImageView.CropShape.OVAL,
                outputCompressQuality = 90,
                activityTitle = "Chagua Eneo la Picha",
                borderLineColor = android.graphics.Color.WHITE,
                borderLineThickness = 4f,
                borderCornerColor = android.graphics.Color.WHITE,
                borderCornerLength = 30f,
                borderCornerThickness = 4f,
                guidelinesColor = android.graphics.Color.WHITE,
                guidelinesThickness = 2f,
                backgroundColor = android.graphics.Color.parseColor("#AA000000")
            )
            ImageType.COVER -> CropImageOptions(
                guidelines = CropImageView.Guidelines.ON_TOUCH,
                aspectRatioX = 3,
                aspectRatioY = 2,
                fixAspectRatio = true,
                cropShape = CropImageView.CropShape.RECTANGLE,
                outputCompressQuality = 90,
                activityTitle = "Chagua Eneo la Jalada",
                borderLineColor = android.graphics.Color.WHITE,
                borderLineThickness = 4f,
                borderCornerColor = android.graphics.Color.WHITE,
                borderCornerLength = 30f,
                borderCornerThickness = 4f,
                guidelinesColor = android.graphics.Color.WHITE,
                guidelinesThickness = 2f,
                backgroundColor = android.graphics.Color.parseColor("#AA000000")
            )
            ImageType.SERVICE -> CropImageOptions(
                guidelines = CropImageView.Guidelines.ON_TOUCH,
                aspectRatioX = 4,
                aspectRatioY = 3,
                fixAspectRatio = true,
                cropShape = CropImageView.CropShape.RECTANGLE,
                outputCompressQuality = 85,
                activityTitle = "Chagua Eneo la Picha ya Huduma",
                borderLineColor = android.graphics.Color.WHITE,
                borderLineThickness = 4f,
                borderCornerColor = android.graphics.Color.WHITE,
                borderCornerLength = 30f,
                borderCornerThickness = 4f,
                guidelinesColor = android.graphics.Color.WHITE,
                guidelinesThickness = 2f,
                backgroundColor = android.graphics.Color.parseColor("#AA000000")
            )
        }
        return CropImageContractOptions(uri = null, cropImageOptions = options)
    }

    // ==================== Upload Handling ====================

    /**
     * Handle service image upload (no cropping, just scale and compress)
     */
    private fun handleServiceImage(uri: Uri) {
        callback?.onUploadStarted(ImageType.SERVICE)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val profile = userPreferences.profile.first()
                val authToken = profile.authToken

                if (authToken.isNullOrBlank()) {
                    withContext(Dispatchers.Main) {
                        showToast("Tafadhali ingia kwanza")
                        callback?.onUploadFailure(ImageType.SERVICE, "Not authenticated")
                    }
                    return@launch
                }

                val serviceId = currentServiceOfferingId
                if (serviceId == null) {
                    withContext(Dispatchers.Main) {
                        showToast("Huduma haijapatikana")
                        callback?.onUploadFailure(ImageType.SERVICE, "No service offering ID")
                    }
                    return@launch
                }

                val uploadResult = UploadRepository.uploadServiceImage(
                    context = activity.applicationContext,
                    imageUri = uri,
                    authToken = authToken,
                    serviceOfferingId = serviceId
                )

                uploadResult.fold(
                    onSuccess = { response ->
                        val fullUrl = BuildConfig.API_URL.trimEnd('/') + response.imageUrl
                        Log.d(TAG, "Service photo uploaded: $fullUrl (id=${response.id})")

                        withContext(Dispatchers.Main) {
                            callback?.onUploadSuccess(ImageType.SERVICE, fullUrl)
                        }
                    },
                    onFailure = { error ->
                        Log.e(TAG, "Service upload failed: ${error.message}")

                        withContext(Dispatchers.Main) {
                            showToast(error.message ?: "Imeshindikana kupakia picha")
                            callback?.onUploadFailure(ImageType.SERVICE, error.message ?: "Upload failed")
                        }
                    }
                )
            } catch (e: Exception) {
                Log.e(TAG, "Error uploading service photo", e)

                withContext(Dispatchers.Main) {
                    showToast("Imeshindikana kupakia picha")
                    callback?.onUploadFailure(ImageType.SERVICE, e.message ?: "Unknown error")
                }
            }
        }
    }

    private fun handleCroppedImage(type: ImageType, croppedUri: Uri) {
        callback?.onUploadStarted(type)

        val uploadingMessage = when (type) {
            ImageType.PROFILE -> "Inapakia picha..."
            ImageType.COVER -> "Inapakia picha ya jalada..."
            ImageType.SERVICE -> "Inapakia picha ya huduma..."
        }
        showToast(uploadingMessage)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val profile = userPreferences.profile.first()
                val authToken = profile.authToken

                if (authToken.isNullOrBlank()) {
                    withContext(Dispatchers.Main) {
                        showToast("Tafadhali ingia kwanza")
                        callback?.onUploadFailure(type, "Not authenticated")
                    }
                    // Save locally as fallback for profile/cover
                    saveLocally(type, croppedUri)
                    return@launch
                }

                // Handle different upload types with different response handling
                when (type) {
                    ImageType.PROFILE, ImageType.COVER -> {
                        val uploadResult = if (type == ImageType.PROFILE) {
                            UploadRepository.uploadProfilePhoto(
                                context = activity.applicationContext,
                                imageUri = croppedUri,
                                authToken = authToken
                            )
                        } else {
                            UploadRepository.uploadCoverPhoto(
                                context = activity.applicationContext,
                                imageUri = croppedUri,
                                authToken = authToken
                            )
                        }

                        uploadResult.fold(
                            onSuccess = { response ->
                                val fullUrl = BuildConfig.API_URL.trimEnd('/') + response.photoUrl

                                // Save to preferences
                                if (type == ImageType.PROFILE) {
                                    userPreferences.setPhotoUrl(fullUrl)
                                } else {
                                    userPreferences.setCoverPhotoUrl(fullUrl)
                                }

                                Log.d(TAG, "${type.name} photo uploaded: $fullUrl")

                                withContext(Dispatchers.Main) {
                                    val successMessage = if (type == ImageType.PROFILE) {
                                        "Picha imehifadhiwa!"
                                    } else {
                                        "Picha ya jalada imehifadhiwa!"
                                    }
                                    showToast(successMessage)
                                    callback?.onUploadSuccess(type, fullUrl)
                                }
                            },
                            onFailure = { error ->
                                Log.e(TAG, "${type.name} upload failed: ${error.message}")
                                saveLocally(type, croppedUri)

                                withContext(Dispatchers.Main) {
                                    showToast("Picha imehifadhiwa kwenye simu")
                                    callback?.onUploadFailure(type, error.message ?: "Upload failed")
                                }
                            }
                        )
                    }
                    ImageType.SERVICE -> {
                        val serviceId = currentServiceOfferingId
                        if (serviceId == null) {
                            withContext(Dispatchers.Main) {
                                showToast("Huduma haijapatikana")
                                callback?.onUploadFailure(type, "No service offering ID")
                            }
                            return@launch
                        }

                        val uploadResult = UploadRepository.uploadServiceImage(
                            context = activity.applicationContext,
                            imageUri = croppedUri,
                            authToken = authToken,
                            serviceOfferingId = serviceId
                        )

                        uploadResult.fold(
                            onSuccess = { response ->
                                val fullUrl = BuildConfig.API_URL.trimEnd('/') + response.imageUrl
                                Log.d(TAG, "Service photo uploaded: $fullUrl (id=${response.id})")

                                withContext(Dispatchers.Main) {
                                    showToast("Picha ya huduma imehifadhiwa!")
                                    callback?.onUploadSuccess(type, fullUrl)
                                }
                            },
                            onFailure = { error ->
                                Log.e(TAG, "Service upload failed: ${error.message}")

                                withContext(Dispatchers.Main) {
                                    showToast(error.message ?: "Imeshindikana kupakia picha")
                                    callback?.onUploadFailure(type, error.message ?: "Upload failed")
                                }
                            }
                        )
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error uploading ${type.name} photo", e)
                saveLocally(type, croppedUri)

                withContext(Dispatchers.Main) {
                    callback?.onUploadFailure(type, e.message ?: "Unknown error")
                }
            }
        }
    }

    private suspend fun saveLocally(type: ImageType, uri: Uri) {
        when (type) {
            ImageType.PROFILE -> userPreferences.setPhotoUrl(uri.toString())
            ImageType.COVER -> userPreferences.setCoverPhotoUrl(uri.toString())
            ImageType.SERVICE -> {
                // Service images need backend storage, can't save locally meaningfully
            }
        }
    }

    private fun showToast(message: String) {
        Toast.makeText(activity, message, Toast.LENGTH_SHORT).show()
    }
}
