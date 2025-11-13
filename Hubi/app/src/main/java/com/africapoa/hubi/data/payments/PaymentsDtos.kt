package com.africapoa.hubi.data.payments

import com.google.gson.annotations.SerializedName

data class PaymentHistoryDto(
    @SerializedName("transaction_id") val transactionId: String,
    @SerializedName("provider_name") val providerName: String,
    @SerializedName("service") val service: String,
    @SerializedName("amount") val amount: Double,
    @SerializedName("payment_date") val paymentDate: String,
    @SerializedName("payment_method") val paymentMethod: String,
    @SerializedName("status") val status: String
)

data class PaymentHistoryResponse(
    @SerializedName("payments") val payments: List<PaymentHistoryDto>
)
