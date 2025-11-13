package com.africapoa.hubi.data.reviews

import com.google.gson.annotations.SerializedName

data class UserReviewDto(
    @SerializedName("review_id") val reviewId: String,
    @SerializedName("provider_name") val providerName: String,
    @SerializedName("category") val category: String,
    @SerializedName("rating") val rating: Int,
    @SerializedName("comment") val comment: String?,
    @SerializedName("review_date") val reviewDate: String,
    @SerializedName("service") val service: String?
)

data class UserReviewsResponse(
    @SerializedName("reviews") val reviews: List<UserReviewDto>
)
