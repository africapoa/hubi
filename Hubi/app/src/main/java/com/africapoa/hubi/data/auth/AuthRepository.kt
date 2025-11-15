package com.africapoa.hubi.data.auth

import android.util.Log
import com.africapoa.hubi.BuildConfig
import com.africapoa.hubi.utils.SetHeaders
import com.africapoa.hubi.utils.post
import com.google.gson.Gson
import java.net.HttpURLConnection

object AuthRepository {
    private val gson = Gson()
    private const val TAG = "AuthRepository"

    /**
     * Request OTP to be sent to the provided phone number
     * @param phoneNumber The phone number in format +255XXXXXXXXX
     * @return RequestOTPResponse indicating success or failure
     */
    suspend fun requestOTP(phoneNumber: String): Result<RequestOTPResponse> {
        return try {
            val baseUrl = BuildConfig.API_URL.trimEnd('/')
            val url = "$baseUrl/v1/auth/request-otp"

            val request = RequestOTPRequest(phoneNumber)
            val requestJson = gson.toJson(request)

            Log.d(TAG, "Requesting OTP for $phoneNumber")
            Log.d(TAG, "URL: $url")
            Log.d(TAG, "Request JSON: $requestJson")

            val responseJson = post(
                url = url,
                data = requestJson,
                setHeaders = object : SetHeaders {
                    override fun set(con: HttpURLConnection?) {
                        con?.setRequestProperty("Content-Type", "application/json")
                        con?.setRequestProperty("Accept", "application/json")
                    }
                }
            )

            Log.d(TAG, "Response JSON: $responseJson")

            val response = gson.fromJson(responseJson, RequestOTPResponse::class.java)

            if (response == null) {
                Log.e(TAG, "Response is null after parsing")
                return Result.failure(Exception("Failed to parse response"))
            }

            if (response.success) {
                Log.d(TAG, "OTP request successful")
                Result.success(response)
            } else {
                Log.e(TAG, "OTP request failed: ${response.message}")
                Result.failure(Exception(response.message ?: "Failed to request OTP"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error requesting OTP", e)
            Result.failure(e)
        }
    }

    /**
     * Verify the OTP code provided by the user
     * @param phoneNumber The phone number in format +255XXXXXXXXX
     * @param otpCode The 6-digit OTP code
     * @return VerifyOTPResponse containing auth token and user data if successful
     */
    suspend fun verifyOTP(phoneNumber: String, otpCode: String): Result<VerifyOTPResponse> {
        return try {
            val baseUrl = BuildConfig.API_URL.trimEnd('/')
            val url = "$baseUrl/v1/auth/verify-otp"

            val request = VerifyOTPRequest(phoneNumber, otpCode)
            val requestJson = gson.toJson(request)

            Log.d(TAG, "Verifying OTP for $phoneNumber")

            val responseJson = post(
                url = url,
                data = requestJson,
                setHeaders = object : SetHeaders {
                    override fun set(con: HttpURLConnection?) {
                        con?.setRequestProperty("Content-Type", "application/json")
                        con?.setRequestProperty("Accept", "application/json")
                    }
                }
            )

            val response = gson.fromJson(responseJson, VerifyOTPResponse::class.java)

            if (response.success && response.token != null) {
                Log.d(TAG, "OTP verification successful")
                Result.success(response)
            } else {
                Log.e(TAG, "OTP verification failed: ${response.message}")
                Result.failure(Exception(response.message ?: "Invalid OTP code"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error verifying OTP", e)
            Result.failure(e)
        }
    }

    /**
     * Register the current user as a provider
     * @param authToken The user's authentication token
     * @param businessName The name of the business
     * @param categories List of service categories
     * @param bio Business description
     * @param serviceArea Service area/location
     * @param yearsExperience Years of experience
     * @param businessAddress Physical business address (optional)
     * @param businessLocationLat Business latitude (optional)
     * @param businessLocationLng Business longitude (optional)
     * @param acceptsHomeVisits Whether provider comes to customer (default: true)
     * @param acceptsAtLocation Whether customer comes to provider (default: false)
     * @return ProviderRegistrationResponse indicating success or failure
     */
    suspend fun registerAsProvider(
        authToken: String,
        businessName: String,
        categories: List<String>,
        bio: String,
        serviceArea: String,
        yearsExperience: Int,
        businessAddress: String? = null,
        businessLocationLat: Double? = null,
        businessLocationLng: Double? = null,
        acceptsHomeVisits: Boolean = true,
        acceptsAtLocation: Boolean = false
    ): Result<ProviderRegistrationResponse> {
        return try {
            val baseUrl = BuildConfig.API_URL.trimEnd('/')
            val url = "$baseUrl/v1/auth/register-as-provider"

            val request = ProviderRegistrationRequest(
                businessName = businessName,
                categories = categories,
                bio = bio,
                serviceArea = serviceArea,
                yearsExperience = yearsExperience,
                businessAddress = businessAddress,
                businessLocationLat = businessLocationLat,
                businessLocationLng = businessLocationLng,
                acceptsHomeVisits = acceptsHomeVisits,
                acceptsAtLocation = acceptsAtLocation
            )
            val requestJson = gson.toJson(request)

            Log.d(TAG, "Registering as provider")
            Log.d(TAG, "URL: $url")

            val responseJson = post(
                url = url,
                data = requestJson,
                setHeaders = object : SetHeaders {
                    override fun set(con: HttpURLConnection?) {
                        con?.setRequestProperty("Content-Type", "application/json")
                        con?.setRequestProperty("Accept", "application/json")
                        con?.setRequestProperty("Authorization", "Bearer $authToken")
                    }
                }
            )

            Log.d(TAG, "Provider registration response: $responseJson")

            val response = gson.fromJson(responseJson, ProviderRegistrationResponse::class.java)

            if (response == null) {
                Log.e(TAG, "Response is null after parsing")
                return Result.failure(Exception("Failed to parse response"))
            }

            if (response.success) {
                Log.d(TAG, "Provider registration successful")
                Result.success(response)
            } else {
                Log.e(TAG, "Provider registration failed: ${response.message}")
                Result.failure(Exception(response.message ?: "Failed to register as provider"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error registering as provider", e)
            Result.failure(e)
        }
    }

    /**
     * Refresh the access token using the refresh token
     * @param refreshToken The refresh token from initial login
     * @return RefreshTokenResponse containing new access and refresh tokens
     */
    suspend fun refreshAccessToken(refreshToken: String): Result<RefreshTokenResponse> {
        return try {
            val baseUrl = BuildConfig.API_URL.trimEnd('/')
            val url = "$baseUrl/v1/auth/refresh"

            val request = RefreshTokenRequest(refreshToken)
            val requestJson = gson.toJson(request)

            Log.d(TAG, "Refreshing access token")

            val responseJson = post(
                url = url,
                data = requestJson,
                setHeaders = object : SetHeaders {
                    override fun set(con: HttpURLConnection?) {
                        con?.setRequestProperty("Content-Type", "application/json")
                        con?.setRequestProperty("Accept", "application/json")
                    }
                }
            )

            val response = gson.fromJson(responseJson, RefreshTokenResponse::class.java)

            if (response.accessToken.isNotEmpty()) {
                Log.d(TAG, "Token refresh successful")
                Result.success(response)
            } else {
                Log.e(TAG, "Token refresh failed: empty response")
                Result.failure(Exception("Failed to refresh token"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error refreshing token", e)
            Result.failure(e)
        }
    }
}
