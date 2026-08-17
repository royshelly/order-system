package com.ordermanagement.dto

import com.ordermanagement.domain.OrderStatus
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Positive
import jakarta.validation.constraints.Size
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class CreateOrderRequest(
    @field:NotBlank
    @field:Size(max = 255)
    val productName: String,

    @field:NotNull
    @field:Positive
    val productPrice: BigDecimal,

    @field:NotNull
    @field:Positive
    val quantity: Int,

    val orderDate: Instant?,

    @field:NotNull
    val provisioningDate: Instant
)

data class OrderResponse(
    val orderId: UUID,
    val productName: String,
    val productPrice: BigDecimal,
    val quantity: Int,
    val orderDate: Instant,
    val provisioningDate: Instant,
    val status: OrderStatus
)
