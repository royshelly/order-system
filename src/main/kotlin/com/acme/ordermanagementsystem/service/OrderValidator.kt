package com.acme.ordermanagementsystem.service

import com.acme.ordermanagementsystem.dto.OrderRequestDto
import java.time.Instant
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

@Service
class OrderValidator {

    private val log = LoggerFactory.getLogger(OrderValidator::class.java)

    /**
     * Validates a submitted order against the business rules. Throws
     * [ValidationException] (mapped to HTTP 400 / final_status REJECTED) if any
     * rule fails. Returns the effective order_date (request value or 'now' default).
     *
     * Rules enforced (in order):
     *  - missing_required_field: productName, productPrice, quantity, provisioningDate required
     *  - provisioning_date_not_in_future: provisioningDate strictly after 'now'
     *  - provisioning_date_before_order_date: provisioningDate strictly after effective orderDate
     */
    fun validate(request: OrderRequestDto, now: Instant): Instant {
        // --- missing_required_field ---
        val productName = request.productName?.trim()
        if (productName.isNullOrEmpty()) {
            log.warn("Order validation failed: missing required field 'productName'")
            throw ValidationException("Missing required field: productName")
        }

        val productPrice = request.productPrice
        if (productPrice == null) {
            log.warn("Order validation failed: missing required field 'productPrice'")
            throw ValidationException("Missing required field: productPrice")
        }
        if (productPrice.signum() < 0) {
            log.warn("Order validation failed: 'productPrice' must not be negative")
            throw ValidationException("Invalid field: productPrice must not be negative")
        }

        val quantity = request.quantity
        if (quantity == null) {
            log.warn("Order validation failed: missing required field 'quantity'")
            throw ValidationException("Missing required field: quantity")
        }
        if (quantity <= 0) {
            log.warn("Order validation failed: 'quantity' must be positive")
            throw ValidationException("Invalid field: quantity must be greater than zero")
        }

        val provisioningDate = request.provisioningDate
        if (provisioningDate == null) {
            log.warn("Order validation failed: missing required field 'provisioningDate'")
            throw ValidationException("Missing required field: provisioningDate")
        }

        // Effective order_date: request value or 'now' default.
        val effectiveOrderDate = request.orderDate ?: now

        // --- provisioning_date_not_in_future ---
        if (!provisioningDate.isAfter(now)) {
            log.warn(
                "Order validation failed: provisioningDate {} is not strictly after now {}",
                provisioningDate,
                now
            )
            throw ValidationException("provisioning_date must be strictly after the current time")
        }

        // --- provisioning_date_before_order_date ---
        if (!provisioningDate.isAfter(effectiveOrderDate)) {
            log.warn(
                "Order validation failed: provisioningDate {} is not strictly after orderDate {}",
                provisioningDate,
                effectiveOrderDate
            )
            throw ValidationException("provisioning_date must be strictly after order_date")
        }

        log.debug("Order validation passed; effectiveOrderDate={}", effectiveOrderDate)
        return effectiveOrderDate
    }
}

class ValidationException(message: String) : RuntimeException(message)
