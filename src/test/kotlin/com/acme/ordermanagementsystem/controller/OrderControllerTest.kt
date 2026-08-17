package com.acme.ordermanagementsystem.controller

import com.acme.ordermanagementsystem.domain.OrderStatus
import com.acme.ordermanagementsystem.dto.OrderResponseDto
import com.acme.ordermanagementsystem.service.GlobalExceptionHandler
import com.acme.ordermanagementsystem.service.OrderService
import com.acme.ordermanagementsystem.service.ValidationException
import com.fasterxml.jackson.databind.ObjectMapper
import com.ninjasquad.springmockk.MockkBean
import io.mockk.every
import io.mockk.slot
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.post
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@WebMvcTest(OrderController::class)
@Import(GlobalExceptionHandler::class)
class OrderControllerTest {

    @Autowired
    lateinit var mockMvc: MockMvc

    @Autowired
    lateinit var objectMapper: ObjectMapper

    @MockkBean
    lateinit var orderService: OrderService

    private val orderDate = Instant.parse("2024-01-01T00:00:00Z")
    private val provisioningDate = Instant.parse("2030-01-01T00:00:00Z")

    private fun sampleResponse(id: UUID = UUID.randomUUID()) = OrderResponseDto(
        orderId = id,
        productName = "Widget",
        productPrice = BigDecimal("19.99"),
        quantity = 3,
        orderDate = orderDate,
        provisioningDate = provisioningDate,
        status = OrderStatus.IN_ORDER
    )

    @Test
    fun `submitOrder returns 201 with persisted order on valid request`() {
        val id = UUID.randomUUID()
        val response = sampleResponse(id)
        every { orderService.submitOrder(any()) } returns response

        val body = mapOf(
            "productName" to "Widget",
            "productPrice" to "19.99",
            "quantity" to 3,
            "orderDate" to orderDate.toString(),
            "provisioningDate" to provisioningDate.toString()
        )

        mockMvc.post("/orders") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(body)
        }.andExpect {
            status { isCreated() }
            jsonPath("$.orderId") { value(id.toString()) }
            jsonPath("$.productName") { value("Widget") }
            jsonPath("$.quantity") { value(3) }
            jsonPath("$.status") { value("IN_ORDER") }
        }
    }

    @Test
    fun `submitOrder passes request through to service`() {
        val request = slot<com.acme.ordermanagementsystem.dto.OrderRequestDto>()
        every { orderService.submitOrder(capture(request)) } returns sampleResponse()

        val body = mapOf(
            "productName" to "Gadget",
            "productPrice" to "5.00",
            "quantity" to 2,
            "provisioningDate" to provisioningDate.toString()
        )

        mockMvc.post("/orders") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(body)
        }.andExpect {
            status { isCreated() }
        }

        assert(request.captured.productName == "Gadget")
        assert(request.captured.quantity == 2)
    }

    @Test
    fun `submitOrder returns 400 when validation fails for missing required field`() {
        every { orderService.submitOrder(any()) } throws ValidationException("productName is required")

        val body = mapOf(
            "productPrice" to "19.99",
            "quantity" to 3,
            "provisioningDate" to provisioningDate.toString()
        )

        mockMvc.post("/orders") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(body)
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.status") { value(400) }
            jsonPath("$.message") { value("productName is required") }
        }
    }

    @Test
    fun `submitOrder returns 400 when provisioning date not in future`() {
        every { orderService.submitOrder(any()) } throws
            ValidationException("provisioning_date must be strictly after current time")

        val body = mapOf(
            "productName" to "Widget",
            "productPrice" to "19.99",
            "quantity" to 3,
            "provisioningDate" to Instant.parse("2000-01-01T00:00:00Z").toString()
        )

        mockMvc.post("/orders") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(body)
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.status") { value(400) }
        }
    }

    @Test
    fun `submitOrder returns 400 when provisioning date before order date`() {
        every { orderService.submitOrder(any()) } throws
            ValidationException("provisioning_date must be strictly after order_date")

        val body = mapOf(
            "productName" to "Widget",
            "productPrice" to "19.99",
            "quantity" to 3,
            "orderDate" to Instant.parse("2031-01-01T00:00:00Z").toString(),
            "provisioningDate" to provisioningDate.toString()
        )

        mockMvc.post("/orders") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(body)
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.message") { value("provisioning_date must be strictly after order_date") }
        }
    }

    @Test
    fun `submitOrder returns 500 on persistence failure`() {
        every { orderService.submitOrder(any()) } throws RuntimeException("DB down")

        val body = mapOf(
            "productName" to "Widget",
            "productPrice" to "19.99",
            "quantity" to 3,
            "provisioningDate" to provisioningDate.toString()
        )

        mockMvc.post("/orders") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(body)
        }.andExpect {
            status { isInternalServerError() }
            jsonPath("$.status") { value(500) }
        }
    }
}
