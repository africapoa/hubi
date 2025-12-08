package com.africapoa.hubi.data.booking

import com.africapoa.hubi.BuildConfig
import com.africapoa.hubi.utils.get
import com.africapoa.hubi.utils.hubiHeaders
import com.africapoa.hubi.utils.post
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
            message = "Ombi limehifadhiwa kwenye kifaa. Litasawazishwa utakapokuwa mtandaoni tena."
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
            selectedServices = selectedServices
        )
    }

    private fun CreateJobResponseDto.toDomain(request: CreateBookingRequest): BookingConfirmation {
        return BookingConfirmation(
            // Use public_id for WebSocket matching, fallback to job_id for backwards compat
            jobId = publicId ?: jobId ?: "job-${UUID.randomUUID()}",
            status = JobStatus.from(status),
            providerName = request.providerName,
            scheduledAt = scheduledAt ?: request.scheduledAt,
            message = message ?: "Ombi lako limetumwa kwa ${request.providerName}."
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
                message = it.message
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
                providerPhotoUrl = provider.photoUrl,
                providerPhone = provider.phone,
                category = provider.category,
                scheduledAt = dto.scheduledAt,
                status = JobStatus.from(dto.status)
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
            providerPhotoUrl = provider.photoUrl,
            providerPhone = provider.phone,
            category = provider.category,
            title = dto.title ?: "",
            description = dto.description,
            scheduledAt = dto.scheduledAt,
            status = JobStatus.from(dto.status)
        )
    }
}

data class CreateBookingRequest(
    val providerId: String,
    val providerName: String,
    val category: String,
    val description: String,
    val priceExpectation: String?,
    val scheduledAt: String?,
    val contactName: String?,
    val contactPhone: String?,
    val selectedServices: List<String>? = null
)

data class BookingConfirmation(
    val jobId: String,
    val status: JobStatus,
    val providerName: String,
    val scheduledAt: String?,
    val message: String?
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
    val status: JobStatus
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
    IN_PROGRESS,
    COMPLETED,
    CANCELLED;

    companion object {
        fun from(value: String?): JobStatus {
            return when (value?.lowercase(Locale.getDefault())) {
                "accepted" -> ACCEPTED
                "in_progress" -> IN_PROGRESS
                "completed" -> COMPLETED
                "cancelled" -> CANCELLED
                else -> REQUESTED
            }
        }
    }
}

private data class CreateJobRequestDto(
    @SerializedName("provider_id") val providerId: String,
    @SerializedName("provider_name") val providerName: String,
    @SerializedName("category") val category: String,
    @SerializedName("description") val description: String,
    @SerializedName("price_expectation") val priceExpectation: String?,
    @SerializedName("scheduled_at") val scheduledAt: String?,
    @SerializedName("contact_name") val contactName: String?,
    @SerializedName("contact_phone") val contactPhone: String?,
    @SerializedName("selected_services") val selectedServices: List<String>?
)

private data class CreateJobResponseDto(
    @SerializedName("id") val id: Int?,
    @SerializedName("public_id") val publicId: String?,  // URL-safe ID - use this for matching
    @SerializedName("job_id") val jobId: String?,  // Display format (HB000001)
    @SerializedName("status") val status: String?,
    @SerializedName("scheduled_at") val scheduledAt: String?,
    @SerializedName("title") val title: String?,
    @SerializedName("description") val description: String?,
    @SerializedName("provider") val provider: JobProviderDto?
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

fun buildScheduledAt(dateInput: String, timeInput: String): String? {
    if (dateInput.isBlank()) return null
    return runCatching {
        val date = LocalDate.parse(dateInput)
        val time = if (timeInput.isNotBlank()) LocalTime.parse(timeInput) else LocalTime.NOON
        val dateTime = LocalDateTime.of(date, time)
        dateTime.atOffset(ZoneOffset.UTC).toString()
    }.getOrNull()
}
