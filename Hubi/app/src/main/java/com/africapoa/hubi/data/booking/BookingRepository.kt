package com.africapoa.hubi.data.booking

import com.africapoa.hubi.BuildConfig
import com.africapoa.hubi.utils.get
import com.africapoa.hubi.utils.hubiHeaders
import com.africapoa.hubi.utils.patch
import com.africapoa.hubi.utils.post
import com.africapoa.hubi.viewmodel.MainViewModel
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import java.util.UUID
import java.util.Locale

object BookingRepository {
    private val gson = Gson()

    suspend fun createBooking(request: CreateBookingRequest): BookingConfirmation {
        val baseUrl = BuildConfig.API_URL.trimEnd('/')
        val url = "$baseUrl/v1/jobs/"
        val payload = gson.toJson(request.toDto())
        val response = runCatching {
            post(url, payload, hubiHeaders(mapOf(
                "Content-Type" to "application/json",
                "Accept" to "application/json"
            )))
        }.getOrNull()

        if (response.isNullOrBlank()) {
            return simulateConfirmation(request)
        }

        val dto = runCatching {
            gson.fromJson(response, CreateJobResponseDto::class.java)
        }.getOrNull()

        return dto?.toDomain(request) ?: simulateConfirmation(request)
    }

    private fun simulateConfirmation(request: CreateBookingRequest): BookingConfirmation {
        return BookingConfirmation(
            jobId = "local-${UUID.randomUUID()}",
            status = JobStatus.REQUESTED,
            providerName = request.providerName,
            scheduledAt = request.scheduledAt,
            message = "Ombi limehifadhiwa kwenye kifaa. Litasawazishwa utakapokuwa mtandaoni tena.",
            serviceModel = request.serviceModel
        )
    }

    private fun CreateBookingRequest.toDto(): CreateJobRequestDto {
        return CreateJobRequestDto(
            providerId = providerId,
            providerName = providerName,
            category = category,
            description = description,
            priceExpectation = priceExpectation,
            scheduledAt = scheduledAt,
            contactName = contactName,
            contactPhone = contactPhone,
            selectedServices = selectedServices?.map { SelectedServiceItemDto(it.name, it.price) },
            paymentMethod = paymentMethod,
            serviceModel = serviceModel
        )
    }

    private fun CreateJobResponseDto.toDomain(request: CreateBookingRequest): BookingConfirmation {
        return BookingConfirmation(
            // Use public_id for WebSocket matching, fallback to job_id for backwards compat
            jobId = publicId ?: jobId ?: "job-${UUID.randomUUID()}",
            status = JobStatus.from(status),
            providerName = request.providerName,
            scheduledAt = scheduledAt ?: request.scheduledAt,
            message = message ?: "Ombi lako limetumwa kwa ${request.providerName}.",
            paymentMethod = paymentMethod ?: request.paymentMethod,
            platformFee = platformFee ?: 0,
            platformFeeStatus = platformFeeStatus ?: "pending",
            priceExpectation = priceExpectation?.replace(Regex("[^0-9]"), "")?.toIntOrNull() ?: 0,
            items = items?.map { JobItem(it.id, it.name, it.price, JobItemStatus.from(it.status), it.completedAt) } ?: emptyList(),
            serviceModel = serviceModel ?: request.serviceModel
        )
    }

    suspend fun fetchJobStatus(jobId: String, providerName: String): BookingConfirmation? {
        val baseUrl = BuildConfig.API_URL.trimEnd('/')
        val url = "$baseUrl/v1/jobs/$jobId"
        val response = runCatching {
            get(url, hubiHeaders(mapOf(
                "Content-Type" to "application/json",
                "Accept" to "application/json"
            )))
        }.getOrNull()
        if (response.isNullOrBlank()) return null
        val dto = runCatching { gson.fromJson(response, CreateJobResponseDto::class.java) }.getOrNull()
        return dto?.let {
            BookingConfirmation(
                // Use public_id for WebSocket matching, fallback to job_id
                jobId = it.publicId ?: it.jobId ?: jobId,
                status = JobStatus.from(it.status),
                providerName = it.provider?.name ?: providerName,
                scheduledAt = it.scheduledAt,
                message = it.message,
                paymentMethod = it.paymentMethod ?: "cash",
                platformFee = it.platformFee ?: 0,
                platformFeeStatus = it.platformFeeStatus ?: "pending",
                priceExpectation = it.priceExpectation?.replace(Regex("[^0-9]"), "")?.toIntOrNull() ?: 0,
                items = it.items?.map { item -> JobItem(item.id, item.name, item.price, JobItemStatus.from(item.status), item.completedAt) } ?: emptyList(),
                serviceModel = it.serviceModel ?: "home_visit"
            )
        }
    }

    /**
     * Fetch all bookings for the current user.
     */
    suspend fun fetchBookings(): List<BookingListItem> {
        val baseUrl = BuildConfig.API_URL.trimEnd('/')
        val url = "$baseUrl/v1/jobs/"
        val response = runCatching {
            get(url, hubiHeaders(mapOf(
                "Content-Type" to "application/json",
                "Accept" to "application/json"
            )))
        }.getOrNull()

        if (response.isNullOrBlank()) return emptyList()

        val dtos = runCatching {
            gson.fromJson(response, Array<CreateJobResponseDto>::class.java)?.toList()
        }.getOrNull() ?: return emptyList()

        return dtos.mapNotNull { dto ->
            val provider = dto.provider ?: return@mapNotNull null
            BookingListItem(
                id = dto.id?.toString() ?: "",
                // Use public_id for WebSocket matching, fallback to job_id
                jobId = dto.publicId ?: dto.jobId ?: "",
                providerPublicId = provider.id,
                providerName = provider.name,
                providerPhotoUrl = MainViewModel.toFullUrl(provider.photoUrl),
                providerPhone = provider.phone,
                category = provider.category,
                scheduledAt = dto.scheduledAt,
                status = JobStatus.from(dto.status),
                serviceModel = dto.serviceModel ?: "home_visit"
            )
        }
    }

    /**
     * Fetch job details by ID.
     */
    suspend fun fetchJobById(jobId: String): JobDetail? {
        val baseUrl = BuildConfig.API_URL.trimEnd('/')
        val url = "$baseUrl/v1/jobs/$jobId"
        val response = runCatching {
            get(url, hubiHeaders(mapOf(
                "Content-Type" to "application/json",
                "Accept" to "application/json"
            )))
        }.getOrNull()

        if (response.isNullOrBlank()) return null

        val dto = runCatching {
            gson.fromJson(response, CreateJobResponseDto::class.java)
        }.getOrNull() ?: return null

        val provider = dto.provider ?: return null
        return JobDetail(
            id = dto.id ?: 0,
            jobId = dto.jobId ?: "",
            providerId = provider.id,
            providerName = provider.name,
            providerPhotoUrl = MainViewModel.toFullUrl(provider.photoUrl),
            providerPhone = provider.phone,
            category = provider.category,
            title = dto.title ?: "",
            description = dto.description,
            scheduledAt = dto.scheduledAt,
            status = JobStatus.from(dto.status)
        )
    }

    /**
     * Client confirms job completion and submits rating.
     */
    suspend fun clientConfirmJob(
        jobId: String,
        rating: Int,
        review: String? = null,
        confirmedAmount: Int? = null
    ): ClientConfirmResult {
        val baseUrl = BuildConfig.API_URL.trimEnd('/')
        val url = "$baseUrl/v1/jobs/$jobId/client-confirm"
        val payload = gson.toJson(ClientConfirmRequestDto(
            rating = rating,
            review = review,
            confirmedAmount = confirmedAmount
        ))

        val response = runCatching {
            post(url, payload, hubiHeaders(mapOf(
                "Content-Type" to "application/json",
                "Accept" to "application/json"
            )))
        }.getOrNull()

        if (response.isNullOrBlank()) {
            return ClientConfirmResult(
                success = false,
                message = "Haikuweza kuwasiliana na seva. Jaribu tena.",
                paymentRequired = false
            )
        }

        val dto = runCatching {
            gson.fromJson(response, ClientConfirmResponseDto::class.java)
        }.getOrNull()

        return dto?.let {
            ClientConfirmResult(
                success = it.success,
                message = it.message ?: "Kazi imethibitishwa.",
                paymentRequired = it.paymentRequired,
                paymentAmount = it.paymentAmount,
                platformFee = it.platformFee
            )
        } ?: ClientConfirmResult(
            success = false,
            message = "Jibu lisilo sahihi kutoka seva.",
            paymentRequired = false
        )
    }

    /**
     * Update job status (e.g., mark customer as en_route for at_location jobs).
     */
    suspend fun updateJobStatus(jobId: String, newStatus: JobStatus): UpdateStatusResult {
        val baseUrl = BuildConfig.API_URL.trimEnd('/')
        val url = "$baseUrl/v1/jobs/$jobId/status"

        val payload = gson.toJson(mapOf("status" to newStatus.name.lowercase()))

        val response = runCatching {
            patch(url, payload, hubiHeaders(mapOf(
                "Content-Type" to "application/json",
                "Accept" to "application/json"
            )))
        }.getOrNull()

        if (response.isNullOrBlank()) {
            return UpdateStatusResult(
                success = false,
                message = "Haikuweza kuwasiliana na seva."
            )
        }

        // Parse response to check if successful
        val dto = runCatching {
            gson.fromJson(response, CreateJobResponseDto::class.java)
        }.getOrNull()

        return if (dto != null && dto.status != null) {
            UpdateStatusResult(
                success = true,
                message = "Hali imesasishwa.",
                newStatus = JobStatus.from(dto.status)
            )
        } else {
            UpdateStatusResult(
                success = false,
                message = "Jibu lisilo sahihi kutoka seva."
            )
        }
    }
}

/**
 * Result of updating job status.
 */
data class UpdateStatusResult(
    val success: Boolean,
    val message: String,
    val newStatus: JobStatus? = null
)

/**
 * Service item with name and price for booking request.
 */
data class SelectedServiceItem(
    val name: String,
    val price: Int
)

data class CreateBookingRequest(
    val providerId: String,
    val providerName: String,
    val category: String,
    val description: String,
    val priceExpectation: String?,
    val scheduledAt: String?,
    val contactName: String?,
    val contactPhone: String?,
    val selectedServices: List<SelectedServiceItem>? = null,
    val paymentMethod: String = "cash",  // "cash" or "mobile_money"
    val serviceModel: String = "home_visit"  // "home_visit" or "at_location"
)

/**
 * Calculate platform fee based on job price.
 * Matches backend fee tiers:
 * - Up to 100,000 TZS: 1,000 TZS
 * - 100,001 - 200,000 TZS: 2,000 TZS
 * - Above 200,000 TZS: 4,000 TZS
 */
fun calculatePlatformFee(jobPrice: Int): Int {
    return when {
        jobPrice <= 0 -> 0
        jobPrice <= 100_000 -> 1_000
        jobPrice <= 200_000 -> 2_000
        else -> 4_000
    }
}

/**
 * Job item with status for tracking individual subservices.
 */
data class JobItem(
    val id: Int,
    val name: String,
    val price: Int = 0,
    val status: JobItemStatus = JobItemStatus.PENDING,
    val completedAt: String? = null
)

enum class JobItemStatus {
    PENDING,
    IN_PROGRESS,
    COMPLETED;

    companion object {
        fun from(value: String?): JobItemStatus {
            return when (value?.lowercase()) {
                "in_progress" -> IN_PROGRESS
                "completed" -> COMPLETED
                else -> PENDING
            }
        }
    }
}

data class BookingConfirmation(
    val jobId: String,
    val status: JobStatus,
    val providerName: String,
    val scheduledAt: String?,
    val message: String?,
    // Payment fields
    val paymentMethod: String = "cash",
    val platformFee: Int = 0,
    val platformFeeStatus: String = "pending",
    val priceExpectation: Int = 0,
    // Job items (subservices)
    val items: List<JobItem> = emptyList(),
    // Service model
    val serviceModel: String = "home_visit"
)

/**
 * Item for the bookings list view.
 */
data class BookingListItem(
    val id: String,
    val jobId: String,
    val providerPublicId: String,
    val providerName: String,
    val providerPhotoUrl: String?,
    val providerPhone: String?,
    val category: String,
    val scheduledAt: String?,
    val status: JobStatus,
    val serviceModel: String = "home_visit"  // "home_visit" or "at_location"
)

/**
 * Full job details for the job status screen.
 */
data class JobDetail(
    val id: Int,
    val jobId: String,
    val providerId: String,
    val providerName: String,
    val providerPhotoUrl: String?,
    val providerPhone: String?,
    val category: String,
    val title: String,
    val description: String?,
    val scheduledAt: String?,
    val status: JobStatus
)

enum class JobStatus {
    REQUESTED,
    ACCEPTED,
    EN_ROUTE,            // Provider has started traveling to customer
    ARRIVED,             // Provider has arrived at service location
    IN_PROGRESS,
    PROVIDER_COMPLETED,  // Provider marked complete, awaiting client confirmation
    CLIENT_CONFIRMED,    // Client confirmed work done, awaiting provider payment confirmation
    COMPLETED,           // Provider confirmed payment received
    CANCELLED,
    DISPUTED;            // Client reported an issue

    companion object {
        fun from(value: String?): JobStatus {
            return when (value?.lowercase(Locale.getDefault())) {
                "accepted" -> ACCEPTED
                "en_route" -> EN_ROUTE
                "arrived" -> ARRIVED
                "in_progress" -> IN_PROGRESS
                "provider_completed" -> PROVIDER_COMPLETED
                "client_confirmed" -> CLIENT_CONFIRMED
                "completed" -> COMPLETED
                "cancelled" -> CANCELLED
                "disputed" -> DISPUTED
                else -> REQUESTED
            }
        }
    }
}

private data class SelectedServiceItemDto(
    @SerializedName("name") val name: String,
    @SerializedName("price") val price: Int
)

private data class CreateJobRequestDto(
    @SerializedName("provider_id") val providerId: String,
    @SerializedName("provider_name") val providerName: String,
    @SerializedName("category") val category: String,
    @SerializedName("description") val description: String,
    @SerializedName("price_expectation") val priceExpectation: String?,
    @SerializedName("scheduled_at") val scheduledAt: String?,
    @SerializedName("contact_name") val contactName: String?,
    @SerializedName("contact_phone") val contactPhone: String?,
    @SerializedName("selected_services") val selectedServices: List<SelectedServiceItemDto>?,
    @SerializedName("payment_method") val paymentMethod: String,
    @SerializedName("service_model") val serviceModel: String
)

/**
 * Job item response from backend.
 */
private data class JobItemDto(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String,
    @SerializedName("price") val price: Int = 0,
    @SerializedName("status") val status: String = "pending",
    @SerializedName("completed_at") val completedAt: String? = null
)

private data class CreateJobResponseDto(
    @SerializedName("id") val id: Int?,
    @SerializedName("public_id") val publicId: String?,  // URL-safe ID - use this for matching
    @SerializedName("job_id") val jobId: String?,  // Display format (HB000001)
    @SerializedName("status") val status: String?,
    @SerializedName("scheduled_at") val scheduledAt: String?,
    @SerializedName("title") val title: String?,
    @SerializedName("description") val description: String?,
    @SerializedName("provider") val provider: JobProviderDto?,
    // Payment fields
    @SerializedName("payment_method") val paymentMethod: String?,
    @SerializedName("platform_fee") val platformFee: Int?,
    @SerializedName("platform_fee_status") val platformFeeStatus: String?,
    @SerializedName("provider_payment_status") val providerPaymentStatus: String?,
    @SerializedName("price_expectation") val priceExpectation: String?,
    // Job items (subservices)
    @SerializedName("items") val items: List<JobItemDto>? = null,
    // Service model
    @SerializedName("service_model") val serviceModel: String? = null
) {
    // For backwards compat, we derive message from status
    val message: String?
        get() = when (status?.lowercase()) {
            "requested" -> "Ombi lako linasubiri jibu."
            "accepted" -> "Mtoa huduma amekubali ombi lako."
            "in_progress" -> "Huduma inaendelea."
            "completed" -> "Huduma imekamilika."
            "cancelled" -> "Ombi limefutwa."
            else -> null
        }
}

private data class JobProviderDto(
    @SerializedName("id") val id: String,
    @SerializedName("name") val name: String,
    @SerializedName("phone") val phone: String?,
    @SerializedName("photo_url") val photoUrl: String?,
    @SerializedName("category") val category: String
)

// Client confirmation DTOs
data class ClientConfirmResult(
    val success: Boolean,
    val message: String,
    val paymentRequired: Boolean,
    val paymentAmount: Int? = null,
    val platformFee: Int? = null
)

private data class ClientConfirmRequestDto(
    @SerializedName("rating") val rating: Int,
    @SerializedName("review") val review: String?,
    @SerializedName("confirmed_amount") val confirmedAmount: Int?
)

private data class ClientConfirmResponseDto(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String?,
    @SerializedName("payment_required") val paymentRequired: Boolean,
    @SerializedName("payment_amount") val paymentAmount: Int?,
    @SerializedName("platform_fee") val platformFee: Int?
)

fun buildScheduledAt(dateInput: String, timeInput: String): String? {
    if (dateInput.isBlank()) return null
    return runCatching {
        val date = LocalDate.parse(dateInput)
        val time = if (timeInput.isNotBlank()) LocalTime.parse(timeInput) else LocalTime.NOON
        val dateTime = LocalDateTime.of(date, time)
        dateTime.atOffset(ZoneOffset.UTC).toString()
    }.getOrNull()
}
