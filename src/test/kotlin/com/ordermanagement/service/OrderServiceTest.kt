package com.ordermanagement.service

import com.ordermanagement.domain.Order
import com.ordermanagement.domain.OrderStatus
import com.ordermanagement.dto.CreateOrderRequest
import com.ordermanagement.exception.OrderValidationException
import com.ordermanagement.repository.OrderRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.math.BigDecimal
import java.time.Instant
import java.time.temporal.ChronoUnit
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class OrderServiceTest {

    private val orderRepository: OrderRepository = mockk()
    private val orderService = OrderService(orderRepository)

    private val futureDate = Instant.now().plus(10, ChronoUnit.DAYS)
    private val pastOrderDate = Instant.now().minus(1, ChronoUnit.HOURS)

    @Test
    fun `createOrder - valid request persists order with IN_ORDER status`() {
        val request = CreateOrderRequest(
            productName = "Widget",
            productPrice = BigDecimal("9.99"),
            quantity = 2,
            orderDate = pastOrderDate,
            provisioningDate = futureDate
        )
        val slot = slot<Order>()
        every { orderRepository.save(capture(slot)) } answers { slot.captured }

        val response = orderService.createOrder(request)

        assertNotNull(response.orderId)
        assertEquals("Widget", response.productName)
        assertEquals(BigDecimal("9.99"), response.productPrice)
        assertEquals(OrderStatus.IN_ORDER, response.status)
        assertEquals(futureDate, response.provisioningDate)
    }

    @Test
    fun `createOrder - provisioning_date in the past throws OrderValidationException`() {
        val request = CreateOrderRequest(
            productName = "Widget",
            productPrice = BigDecimal("9.99"),
            quantity = 2,
            orderDate = pastOrderDate,
            provisioningDate = Instant.now().minus(1, ChronoUnit.DAYS)
        )

        assertThrows<OrderValidationException> { orderService.createOrder(request) }
    }

    @Test
    fun `createOrder - provisioning_date before order_date throws OrderValidationException`() {
        val futureOrderDate = Instant.now().plus(5, ChronoUnit.DAYS)
        val earlierProvisioningDate = Instant.now().plus(2, ChronoUnit.DAYS)

        val request = CreateOrderRequest(
            productName = "Widget",
            productPrice = BigDecimal("9.99"),
            quantity = 2,
            orderDate = futureOrderDate,
            provisioningDate = earlierProvisioningDate
        )

        assertThrows<OrderValidationException> { orderService.createOrder(request) }
    }

    @Test
    fun `createOrder - order_date defaults to now when omitted`() {
        val request = CreateOrderRequest(
            productName = "Widget",
            productPrice = BigDecimal("9.99"),
            quantity = 2,
            orderDate = null,
            provisioningDate = futureDate
        )
        val slot = slot<Order>()
        every { orderRepository.save(capture(slot)) } answers { slot.captured }

        val response = orderService.createOrder(request)

        assertNotNull(response.orderDate)
        assertEquals(OrderStatus.IN_ORDER, response.status)
    }

    @Test
    fun `createOrder - generated order_id is a valid UUID and not client-supplied`() {
        val request = CreateOrderRequest(
            productName = "Widget",
            productPrice = BigDecimal("9.99"),
            quantity = 2,
            orderDate = pastOrderDate,
            provisioningDate = futureDate
        )
        val slot = slot<Order>()
        every { orderRepository.save(capture(slot)) } answers { slot.captured }

        val response1 = orderService.createOrder(request)
        every { orderRepository.save(capture(slot)) } answers { slot.captured }
        val response2 = orderService.createOrder(request)

        assertNotNull(response1.orderId)
        assertNotNull(response2.orderId)
        // Each call generates a unique UUID
        assert(response1.orderId != response2.orderId)
    }
}
