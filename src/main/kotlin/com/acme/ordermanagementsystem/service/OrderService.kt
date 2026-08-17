package com.acme.ordermanagementsystem.service

import com.acme.ordermanagementsystem.domain.Order
import com.acme.ordermanagementsystem.domain.OrderStatus
import com.acme.ordermanagementsystem.dto.OrderRequestDto
import com.acme.ordermanagementsystem.dto.OrderResponseDto
import com.acme.ordermanagementsystem.repository.OrderRepository
import java.time.Instant
import java.util.UUID
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class OrderService(
    private val orderValidator: OrderValidator,
    private val orderRepository: OrderRepository
) {

    private val log = LoggerFactory.getLogger(OrderService::class.java)

    // Validates, mints UUID in the service layer, defaults order_date if absent,
    // persists with status IN_ORDER, returns the persisted order.
    @Transactional
    fun submitOrder(request: OrderRequestDto): OrderResponseDto {
        val now = Instant.now()

        // Validation happens BEFORE any persistence side effect.
        // Throws ValidationException (400) on any business-rule failure.
        val effectiveOrderDate = orderValidator.validate(request, now)

        // Service layer mints the UUID — never client-supplied, never DB-defaulted.
        val orderId = UUID.randomUUID()

        val order = Order(
            orderId = orderId,
            productName = request.productName
                ?: throw ValidationException("productName is required"),
            productPrice = request.productPrice
                ?: throw ValidationException("productPrice is required"),
            quantity = request.quantity
                ?: throw ValidationException("quantity is required"),
            orderDate = effectiveOrderDate,
            provisioningDate = request.provisioningDate
                ?: throw ValidationException("provisioningDate is required"),
            status = OrderStatus.IN_ORDER
        )

        log.info("Persisting order orderId={} with status={}", orderId, OrderStatus.IN_ORDER)

        val persisted = orderRepository.save(order)

        log.debug("Order persisted successfully orderId={}", persisted.orderId)

        return persisted.toResponseDto()
    }

    private fun Order.toResponseDto(): OrderResponseDto =
        OrderResponseDto(
            orderId = this.orderId,
            productName = this.productName,
            productPrice = this.productPrice,
            quantity = this.quantity,
            orderDate = this.orderDate,
            provisioningDate = this.provisioningDate,
            status = this.status
        )
}
