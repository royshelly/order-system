package com.ordermanagement.service

import com.ordermanagement.domain.Order
import com.ordermanagement.domain.OrderStatus
import com.ordermanagement.dto.CreateOrderRequest
import com.ordermanagement.dto.OrderResponse
import com.ordermanagement.exception.OrderValidationException
import com.ordermanagement.repository.OrderRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class OrderService(private val orderRepository: OrderRepository) {

    private val log = LoggerFactory.getLogger(OrderService::class.java)

    @Transactional
    fun createOrder(request: CreateOrderRequest): OrderResponse {
        val now = Instant.now()
        val orderDate = request.orderDate ?: now

        if (!request.provisioningDate.isAfter(now)) {
            throw OrderValidationException("provisioning_date must be in the future")
        }

        if (!request.provisioningDate.isAfter(orderDate)) {
            throw OrderValidationException("provisioning_date must be after order_date")
        }

        val order = Order(
            orderId = UUID.randomUUID(),
            productName = request.productName,
            productPrice = request.productPrice,
            quantity = request.quantity,
            orderDate = orderDate,
            provisioningDate = request.provisioningDate,
            status = OrderStatus.IN_ORDER
        )

        val saved = orderRepository.save(order)
        log.debug("Order created with id={}", saved.orderId)

        return OrderResponse(
            orderId = saved.orderId,
            productName = saved.productName,
            productPrice = saved.productPrice,
            quantity = saved.quantity,
            orderDate = saved.orderDate,
            provisioningDate = saved.provisioningDate,
            status = saved.status
        )
    }
}
