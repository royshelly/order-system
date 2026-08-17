package com.acme.ordermanagementsystem.domain

import java.util.UUID
import java.math.BigDecimal
import java.time.Instant
import jakarta.persistence.*

enum class OrderStatus {
    IN_ORDER,
    IN_PROGRESS,
    COMPLETED,
    REJECTED,
    FAILED
}

@Entity
@Table(
    name = "orders",
    indexes = [Index(name = "ix_orders_status", columnList = "status")]
)
class Order(

    @Id
    @Column(name = "order_id", nullable = false, updatable = false)
    var orderId: UUID,

    @Column(name = "product_name", nullable = false, length = 255)
    var productName: String,

    @Column(name = "product_price", nullable = false, precision = 12, scale = 2)
    var productPrice: BigDecimal,

    @Column(name = "quantity", nullable = false)
    var quantity: Int,

    @Column(name = "order_date", nullable = false)
    var orderDate: Instant,

    @Column(name = "provisioning_date", nullable = false)
    var provisioningDate: Instant,

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    var status: OrderStatus = OrderStatus.IN_ORDER
)
