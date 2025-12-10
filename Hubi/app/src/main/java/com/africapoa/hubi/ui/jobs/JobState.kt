package com.africapoa.hubi.ui.jobs

import com.africapoa.hubi.data.booking.BookingConfirmation
import com.africapoa.hubi.data.booking.JobStatus
import com.africapoa.hubi.data.dto.ProviderJobDto
import com.africapoa.hubi.ui.screens.ServiceProvider

/**
 * Who is viewing the job - determines which actions and text to show.
 */
sealed class JobRole {
    /** Customer viewing their booking */
    object Customer : JobRole()
    /** Provider viewing a job request */
    object Provider : JobRole()
}

/**
 * Party info - represents the other party in the transaction.
 * For Customer role: this is the provider info
 * For Provider role: this is the customer info
 */
data class PartyInfo(
    val name: String,
    val phone: String?,
    val photoUrl: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null
)

/**
 * Pricing breakdown for the job.
 */
data class PricingInfo(
    val serviceTotal: Int,
    val platformFee: Int,
    val paymentMethod: String,  // "cash" or "mobile_money"
    val platformFeeStatus: String  // "pending", "paid"
) {
    val grandTotal: Int get() = serviceTotal + platformFee
    val isPaid: Boolean get() = platformFeeStatus == "paid"
}

/**
 * Job item for subservice tracking.
 */
data class JobItemState(
    val id: Int,
    val name: String,
    val price: Int,
    val status: String  // "pending", "in_progress", "completed"
) {
    val isPending: Boolean get() = status == "pending"
    val isInProgress: Boolean get() = status == "in_progress"
    val isCompleted: Boolean get() = status == "completed"
}

/**
 * Unified job state that works for both customer and provider views.
 */
data class UnifiedJobState(
    val id: String,
    val numericId: Int,
    val role: JobRole,
    val status: JobStatus,
    val serviceModel: String,  // "home_visit" or "at_location"
    val otherParty: PartyInfo,
    val pricing: PricingInfo,
    val items: List<JobItemState> = emptyList(),
    val category: String? = null,
    val description: String? = null,
    val scheduledAt: String? = null,
    val createdAt: String? = null,
    val hasReviewed: Boolean = false
) {
    /** Check if this is an at_location service model */
    val isAtLocation: Boolean get() = serviceModel == "at_location"

    /** Check if this is a home_visit service model */
    val isHomeVisit: Boolean get() = serviceModel == "home_visit"

    /** Get completed items count */
    val completedItemsCount: Int get() = items.count { it.isCompleted }

    /** Get total items count */
    val totalItemsCount: Int get() = items.size

    /** Check if all items are completed */
    val allItemsCompleted: Boolean get() = items.isNotEmpty() && items.all { it.isCompleted }
}

/**
 * Extension to convert ProviderJobDto to UnifiedJobState.
 */
fun ProviderJobDto.toUnifiedJobState(): UnifiedJobState {
    return UnifiedJobState(
        id = publicId ?: jobId.toString(),
        numericId = jobId,
        role = JobRole.Provider,
        status = JobStatus.from(status),
        serviceModel = serviceModel,
        otherParty = PartyInfo(
            name = customerName,
            phone = customerPhone,
            photoUrl = customerPhoto,
            latitude = locationLat,
            longitude = locationLng
        ),
        pricing = PricingInfo(
            serviceTotal = price.toInt(),
            platformFee = platformFee ?: com.africapoa.hubi.data.booking.calculatePlatformFee(price.toInt()),
            paymentMethod = "cash", // Provider jobs don't have payment method in DTO
            platformFeeStatus = platformFeeStatus ?: "pending"
        ),
        items = items.map { item ->
            JobItemState(
                id = item.id,
                name = item.name,
                price = item.price,
                status = item.status
            )
        },
        category = category,
        description = description,
        scheduledAt = if (scheduledDate != null && scheduledTime != null) {
            "$scheduledDate $scheduledTime"
        } else scheduledDate,
        createdAt = createdAt,
        hasReviewed = hasReviewed
    )
}

/**
 * Extension to convert BookingConfirmation + ServiceProvider to UnifiedJobState.
 * Used by JobStatusScreen (customer view).
 */
fun BookingConfirmation.toUnifiedJobState(provider: ServiceProvider): UnifiedJobState {
    return UnifiedJobState(
        id = jobId,
        numericId = 0, // BookingConfirmation doesn't have numeric ID
        role = JobRole.Customer,
        status = status,
        serviceModel = serviceModel,
        otherParty = PartyInfo(
            name = provider.name,
            phone = provider.phoneNumber,
            photoUrl = provider.imageUrl,
            latitude = provider.latitude,
            longitude = provider.longitude
        ),
        pricing = PricingInfo(
            serviceTotal = priceExpectation,
            platformFee = if (platformFee > 0) platformFee else com.africapoa.hubi.data.booking.calculatePlatformFee(priceExpectation),
            paymentMethod = paymentMethod,
            platformFeeStatus = platformFeeStatus
        ),
        items = items.map { item ->
            JobItemState(
                id = item.id,
                name = item.name,
                price = item.price,
                status = item.status.name.lowercase()
            )
        },
        category = provider.category,
        scheduledAt = scheduledAt
    )
}
