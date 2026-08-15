package com.acme.ordermanagementsystem.service

import com.acme.ordermanagementsystem.dto.OrderRequestDto
import java.math.BigDecimal
import java.time.Instant
import java.time.temporal.ChronoUnit
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class OrderValidatorTest {

    private val validator = OrderValidator()
    private val now: Instant = Instant.parse("2024-01-01T00:00:00Z")

    private fun validRequest(
        productName: String? = "Widget",
        productPrice: BigDecimal? = BigDecimal("9.99"),
        quantity: Int? = 2,
        orderDate: Instant? = null,
        provisioningDate: Instant? = now.plus(1, ChronoUnit.DAYS)
    ) = OrderRequestDto(
        productName = productName,
        productPrice = productPrice,
        quantity = quantity,
        orderDate = orderDate,
        provisioningDate = provisioningDate
    )

    @Test
    fun `valid order returns effective order date defaulting to now`() {
        val result = validator.validate(validRequest(orderDate = null), now)
        assertEquals(now, result)
    }

    @Test
    fun `valid order returns provided order date`() {
        val orderDate = now.plus(1, ChronoUnit.HOURS)
        val prov = now.plus(2, ChronoUnit.DAYS)
        val result = validator.validate(
            validRequest(orderDate = orderDate, provisioningDate = prov),
            now
        )
        assertEquals(orderDate, result)
    }

    @Test
    fun `missing productName throws`() {
        val ex = assertThrows(ValidationException::class.java) {
            validator.validate(validRequest(productName = null), now)
        }
        assertEquals("Missing required field: productName", ex.message)
    }

    @Test
    fun `blank productName throws`() {
        val ex = assertThrows(ValidationException::class.java) {
            validator.validate(validRequest(productName = "   "), now)
        }
        assertEquals("Missing required field: productName", ex.message)
    }

    @Test
    fun `missing productPrice throws`() {
        val ex = assertThrows(ValidationException::class.java) {
            validator.validate(validRequest(productPrice = null), now)
        }
        assertEquals("Missing required field: productPrice", ex.message)
    }

    @Test
    fun `negative productPrice throws`() {
        val ex = assertThrows(ValidationException::class.java) {
            validator.validate(validRequest(productPrice = BigDecimal("-1.00")), now)
        }
        assertEquals("Invalid field: productPrice must not be negative", ex.message)
    }

    @Test
    fun `zero productPrice is allowed`() {
        val result = validator.validate(validRequest(productPrice = BigDecimal.ZERO), now)
        assertEquals(now, result)
    }

    @Test
    fun `missing quantity throws`() {
        val ex = assertThrows(ValidationException::class.java) {
            validator.validate(validRequest(quantity = null), now)
        }
        assertEquals("Missing required field: quantity", ex.message)
    }

    @Test
    fun `zero quantity throws`() {
        val ex = assertThrows(ValidationException::class.java) {
            validator.validate(validRequest(quantity = 0), now)
        }
        assertEquals("Invalid field: quantity must be greater than zero", ex.message)
    }

    @Test
    fun `negative quantity throws`() {
        val ex = assertThrows(ValidationException::class.java) {
            validator.validate(validRequest(quantity = -5), now)
        }
        assertEquals("Invalid field: quantity must be greater than zero", ex.message)
    }

    @Test
    fun `missing provisioningDate throws`() {
        val ex = assertThrows(ValidationException::class.java) {
            validator.validate(validRequest(provisioningDate = null), now)
        }
        assertEquals("Missing required field: provisioningDate", ex.message)
    }

    @Test
    fun `provisioningDate equal to now throws not in future`() {
        val ex = assertThrows(ValidationException::class.java) {
            validator.validate(validRequest(provisioningDate = now), now)
        }
        assertEquals("provisioning_date must be strictly after the current time", ex.message)
    }

    @Test
    fun `provisioningDate before now throws not in future`() {
        val ex = assertThrows(ValidationException::class.java) {
            validator.validate(
                validRequest(provisioningDate = now.minus(1, ChronoUnit.DAYS)),
                now
            )
        }
        assertEquals("provisioning_date must be strictly after the current time", ex.message)
    }

    @Test
    fun `provisioningDate equal to order date throws before order date`() {
        val orderDate = now.plus(5, ChronoUnit.DAYS)
        val ex = assertThrows(ValidationException::class.java) {
            validator.validate(
                validRequest(orderDate = orderDate, provisioningDate = orderDate),
                now
            )
        }
        assertEquals("provisioning_date must be strictly after order_date", ex.message)
    }

    @Test
    fun `provisioningDate before order date throws`() {
        val orderDate = now.plus(10, ChronoUnit.DAYS)
        val prov = now.plus(5, ChronoUnit.DAYS)
        val ex = assertThrows(ValidationException::class.java) {
            validator.validate(
                validRequest(orderDate = orderDate, provisioningDate = prov),
                now
            )
        }
        assertEquals("provisioning_date must be strictly after order_date", ex.message)
    }
}
