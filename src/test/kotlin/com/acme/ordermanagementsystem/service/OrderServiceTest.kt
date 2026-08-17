package com.acme.ordermanagementsystem.service

import com.acme.ordermanagementsystem.domain.Order
import com.acme.ordermanagementsystem.domain.OrderStatus
import com.acme.ordermanagementsystem.dto.OrderRequestDto
import com.acme.ordermanagementsystem.repository.OrderRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class OrderServiceTest {

    private val orderValidator = mockk<OrderValidator>(relaxed = true)
    private val orderRepository = mockk<OrderRepository>(relaxed = true)
    private val service = OrderService(orderValidator, orderRepository)

    private fun validRequest(
        productName: String? = "Widget",
        productPrice: BigDecimal? = BigDecimal("19.99"),
        quantity: Int? = 3,
        orderDate: Instant? = null,
        provisioningDate: Instant? = Instant.now().plusSeconds(3600)
    ) = OrderRequestDto(
        productName = productName,
        productPrice = productPrice,
        quantity = quantity,
        orderDate = orderDate,
        provisioningDate = provisioningDate
    )

    @Test
    fun `submitOrder persists valid order with status IN_ORDER and returns response`() {
        val request = validRequest()
        val effectiveOrderDate = Instant.parse("2024-01-01T00:00:00Z")

        every { orderValidator.validate(request, any()) } returns effectiveOrderDate

        val savedSlot = slot<Order>()
        every { orderRepository.save(capture(savedSlot)) } answers { savedSlot.captured }

        val response = service.submitOrder(request)

        assertNotNull(response.orderId)
        assertEquals("Widget", response.productName)
        assertEquals(BigDecimal("19.99"), response.productPrice)
        assertEquals(3, response.quantity)
        assertEquals(effectiveOrderDate, response.orderDate)
        assertEquals(request.provisioningDate, response.provisioningDate)
        assertEquals(OrderStatus.IN_ORDER, response.status)

        val persisted = savedSlot.captured
        assertEquals(OrderStatus.IN_ORDER, persisted.status)
        assertEquals(effectiveOrderDate, persisted.orderDate)
        assertNotNull(persisted.orderId)

        verify(exactly = 1) { orderValidator.validate(request, any()) }
        verify(exactly = 1) { orderRepository.save(any()) }
    }

    @Test
    fun `submitOrder mints a unique UUID per request`() {
        val request = validRequest()
        every { orderValidator.validate(request, any()) } returns Instant.now()

        val slots = mutableListOf<Order>()
        every { orderRepository.save(capture(slots)) } answers { slots.last() }

        val first = service.submitOrder(request)
        val second = service.submitOrder(request)

        assertNotNull(first.orderId)
        assertNotNull(second.orderId)
        assert(first.orderId != second.orderId)
    }

    @Test
    fun `submitOrder rejects when validation fails and never persists`() {
        val request = validRequest(provisioningDate = Instant.now().minusSeconds(60))

        every { orderValidator.validate(request, any()) } throws
            ValidationException("provisioningDate must be in the future")

        val ex = assertThrows(ValidationException::class.java) {
            service.submitOrder(request)
        }
        assertEquals("provisioningDate must be in the future", ex.message)

        verify(exactly = 1) { orderValidator.validate(request, any()) }
        verify(exactly = 0) { orderRepository.save(any()) }
    }

    @Test
    fun `submitOrder throws ValidationException when productName missing after validation`() {
        val request = validRequest(productName = null)
        every { orderValidator.validate(request, any()) } returns Instant.now()

        val ex = assertThrows(ValidationException::class.java) {
            service.submitOrder(request)
        }
        assertEquals("productName is required", ex.message)
        verify(exactly = 0) { orderRepository.save(any()) }
    }

    @Test
    fun `submitOrder throws ValidationException when productPrice missing after validation`() {
        val request = validRequest(productPrice = null)
        every { orderValidator.validate(request, any()) } returns Instant.now()

        val ex = assertThrows(ValidationException::class.java) {
            service.submitOrder(request)
        }
        assertEquals("productPrice is required", ex.message)
        verify(exactly = 0) { orderRepository.save(any()) }
    }

    @Test
    fun `submitOrder throws ValidationException when quantity missing after validation`() {
        val request = validRequest(quantity = null)
        every { orderValidator.validate(request, any()) } returns Instant.now()

        val ex = assertThrows(ValidationException::class.java) {
            service.submitOrder(request)
        }
        assertEquals("quantity is required", ex.message)
        verify(exactly = 0) { orderRepository.save(any()) }
    }

    @Test
    fun `submitOrder throws ValidationException when provisioningDate missing after validation`() {
        val request = validRequest(provisioningDate = null)
        every { orderValidator.validate(request, any()) } returns Instant.now()

        val ex = assertThrows(ValidationException::class.java) {
            service.submitOrder(request)
        }
        assertEquals("provisioningDate is required", ex.message)
        verify(exactly = 0) { orderRepository.save(any()) }
    }

    @Test
    fun `submitOrder propagates persistence failure`() {
        val request = validRequest()
        every { orderValidator.validate(request, any()) } returns Instant.now()
        every { orderRepository.save(any()) } throws RuntimeException("DB down")

        val ex = assertThrows(RuntimeException::class.java) {
            service.submitOrder(request)
        }
        assertEquals("DB down", ex.message)

        verify(exactly = 1) { orderValidator.validate(request, any()) }
        verify(exactly = 1) { orderRepository.save(any()) }
    }

    @Test
    fun `submitOrder uses effective order date returned by validator`() {
        val request = validRequest(orderDate = null)
        val effective = Instant.parse("2030-06-15T12:00:00Z")
        every { orderValidator.validate(request, any()) } returns effective

        val savedSlot = slot<Order>()
        every { orderRepository.save(capture(savedSlot)) } answers { savedSlot.captured }

        val response = service.submitOrder(request)

        assertEquals(effective, response.orderDate)
        assertEquals(effective, savedSlot.captured.orderDate)
    }
}
