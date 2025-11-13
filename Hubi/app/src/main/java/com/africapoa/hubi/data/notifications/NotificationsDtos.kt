package com.africapoa.hubi.data.notifications

import com.google.gson.annotations.SerializedName

data class NotificationSettingsDto(
    @SerializedName("push_enabled") val pushEnabled: Boolean,
    @SerializedName("email_enabled") val emailEnabled: Boolean,
    @SerializedName("sms_enabled") val smsEnabled: Boolean,
    @SerializedName("booking_updates") val bookingUpdates: Boolean,
    @SerializedName("promotions") val promotions: Boolean,
    @SerializedName("messages") val messages: Boolean,
    @SerializedName("nearby_providers") val nearbyProviders: Boolean
)

data class UpdateNotificationSettingsRequest(
    @SerializedName("push_enabled") val pushEnabled: Boolean? = null,
    @SerializedName("email_enabled") val emailEnabled: Boolean? = null,
    @SerializedName("sms_enabled") val smsEnabled: Boolean? = null,
    @SerializedName("booking_updates") val bookingUpdates: Boolean? = null,
    @SerializedName("promotions") val promotions: Boolean? = null,
    @SerializedName("messages") val messages: Boolean? = null,
    @SerializedName("nearby_providers") val nearbyProviders: Boolean? = null
)
