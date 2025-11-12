package com.africapoa.hubi.utils

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.util.Log
import androidx.activity.result.ActivityResultLauncher
import com.google.android.gms.auth.api.phone.SmsRetriever
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Status

/**
 * Helper class for SMS Retriever API
 * This allows automatic OTP detection without requiring SMS permissions
 *
 * SMS Format Requirements:
 * - Must start with "<#>"
 * - Must contain "Hubi" or "HUBI" in the message
 * - Must contain a 6-digit OTP code
 * - Must end with app signature hash (11 characters)
 * - Max 140 characters total
 *
 * Example: "<#> Your Hubi OTP is: 123456\n\nFA+9qCX9VSu"
 *
 * To get your app hash, call AppSignatureHelper(context).getAppSignatures()
 */
object SMSHelper {
    private const val TAG = "SMSHelper"

    // Allowed sender keywords to prevent spoofing
    private val ALLOWED_KEYWORDS = listOf("hubi", "HUBI", "Hubi")

    /**
     * Start listening for SMS messages with app hash
     * This should be called when the OTP screen is shown
     */
    fun startSMSRetriever(context: Context) {
        val client = SmsRetriever.getClient(context)

        // Use SMS Retriever API (not User Consent API)
        // This listens for SMS containing the app signature hash
        val task = client.startSmsRetriever()

        task.addOnSuccessListener {
            Log.d(TAG, "SMS Retriever started successfully - listening for SMS with app hash")

            // Log the app signature for debugging
            val signatureHelper = AppSignatureHelper(context)
            val signatures = signatureHelper.getAppSignatures()
            signatures.forEach { hash ->
                Log.d(TAG, "App Signature Hash: $hash")
                Log.d(TAG, "SMS must end with: $hash")
            }
        }.addOnFailureListener { e ->
            Log.e(TAG, "Failed to start SMS Retriever", e)
        }
    }

    /**
     * Register a broadcast receiver to listen for incoming SMS
     * For SMS Retriever API (automatic, no user consent needed)
     */
    fun registerSMSBroadcastReceiver(
        context: Context,
        onSMSReceived: (String) -> Unit
    ): BroadcastReceiver {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (SmsRetriever.SMS_RETRIEVED_ACTION == intent.action) {
                    val extras = intent.extras
                    val status = extras?.get(SmsRetriever.EXTRA_STATUS) as? Status

                    when (status?.statusCode) {
                        CommonStatusCodes.SUCCESS -> {
                            // Get the SMS message (automatically retrieved, no user consent needed!)
                            val message = extras.get(SmsRetriever.EXTRA_SMS_MESSAGE) as? String
                            Log.d(TAG, "SMS automatically received: $message")

                            if (message != null) {
                                // Extract OTP from message
                                val otp = extractOTPFromMessage(message)
                                if (otp != null) {
                                    Log.d(TAG, "OTP extracted: $otp")
                                    onSMSReceived(otp)
                                } else {
                                    Log.w(TAG, "Failed to extract OTP from SMS")
                                }
                            }
                        }
                        CommonStatusCodes.TIMEOUT -> {
                            Log.d(TAG, "SMS Retriever timeout (5 minutes elapsed)")
                        }
                        else -> {
                            Log.w(TAG, "SMS Retriever failed with status: ${status?.statusCode}")
                        }
                    }
                }
            }
        }

        val intentFilter = IntentFilter(SmsRetriever.SMS_RETRIEVED_ACTION)
        context.registerReceiver(receiver, intentFilter, SmsRetriever.SEND_PERMISSION, null, Context.RECEIVER_EXPORTED)

        Log.d(TAG, "SMS Broadcast Receiver registered")
        return receiver
    }

    /**
     * Extract OTP code from SMS message
     * Validates that the message is from Hubi before extracting OTP
     *
     * @param message The SMS message content
     * @return The 6-digit OTP code if found and validated, null otherwise
     */
    private fun extractOTPFromMessage(message: String): String? {
        // Security check: Verify message contains "Hubi" keyword
        val containsHubiKeyword = ALLOWED_KEYWORDS.any { keyword ->
            message.contains(keyword, ignoreCase = false)
        }

        if (!containsHubiKeyword) {
            Log.w(TAG, "SMS does not contain Hubi keyword, ignoring")
            return null
        }

        // Look for 6-digit OTP code
        val otpPattern = Regex("\\b\\d{6}\\b")
        val matchResult = otpPattern.find(message)

        if (matchResult == null) {
            Log.w(TAG, "No 6-digit OTP found in message")
        }

        return matchResult?.value
    }

    /**
     * Handle the result from SMS consent dialog
     */
    fun handleConsentResult(
        resultCode: Int,
        data: Intent?,
        onOTPReceived: (String) -> Unit
    ) {
        when (resultCode) {
            Activity.RESULT_OK -> {
                // User consented, get the SMS message
                val message = data?.getStringExtra(SmsRetriever.EXTRA_SMS_MESSAGE)
                Log.d(TAG, "User consented, message: $message")

                if (message != null) {
                    val otp = extractOTPFromMessage(message)
                    if (otp != null) {
                        onOTPReceived(otp)
                    }
                }
            }
            Activity.RESULT_CANCELED -> {
                Log.d(TAG, "User denied SMS consent")
            }
        }
    }
}
