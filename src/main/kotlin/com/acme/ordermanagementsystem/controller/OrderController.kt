package com.acme.ordermanagementsystem.controller

import com.acme.ordermanagementsystem.dto.OrderRequestDto
import com.acme.ordermanagementsystem.dto.OrderResponseDto
import com.acme.ordermanagementsystem.service.OrderService
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/orders")
class OrderController(
    private val orderService: OrderService
) {

    private val log = LoggerFactory.getLogger(OrderController::class.java)

    // POST /orders -> 201 with persisted OrderResponseDto
    @PostMapping
    fun submitOrder(@RequestBody request: OrderRequestDto): ResponseEntity<OrderResponseDto> {
        log.info("Received order submission for product='{}', quantity={}", request.productName, request.quantity)
        val response = orderService.submitOrder(request)
        log.info("Order persisted with id={} and status={}", response.orderId, response.status)
        return ResponseEntity.status(HttpStatus.CREATED).body(response)
    }
}
