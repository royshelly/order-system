package com.acme.ordermanagementsystem.dto

import com.acme.ordermanagementsystem.domain.OrderStatus
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Positive
import jakarta.validation.constraints.PositiveOrZero
import jakarta.validation.constraints.Size
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

// Client-supplied fields ONLY. order_id (generated: service) and status are NOT accepted.
data class OrderRequestDto(
    @field:NotNull
    @field:Size(max = 255)
    val productName: String?,

    @field:NotNull
    @field:PositiveOrZero
    val productPrice: BigDecimal?,

    @field:NotNull
    @field:Positive
    val quantity: Int?,

    val orderDate: Instant? = null,          // optional; defaults to now

    @field:NotNull
    val provisioningDate: Instant?
)

data class OrderResponseDto(
    val orderId: UUID,
    val productName: String,
    val productPrice: BigDecimal,
    val quantity: Int,
    val orderDate: Instant,
    val provisioningDate: Instant,
    val status: OrderStatus
)

// Generic API error payload returned by GlobalExceptionHandler.
data class ErrorResponseDto(
    val status: Int,
    val error: String,
    val message: String,
    val timestamp: Instant
)
