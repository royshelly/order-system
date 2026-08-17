package com.ordermanagement.controller

import com.ninjasquad.springmockk.MockkBean
import com.ordermanagement.domain.OrderStatus
import com.ordermanagement.dto.OrderResponse
import com.ordermanagement.exception.OrderValidationException
import com.ordermanagement.service.OrderService
import io.mockk.every
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.http.MediaType
import org.springframework.test.context.TestPropertySource
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.post
import java.math.BigDecimal
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID

@WebMvcTest(OrderController::class)
@TestPropertySource(properties = ["order.api.key=test-api-key"])
class OrderControllerTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockkBean
    private lateinit var orderService: OrderService

    private val futureProvisioning = Instant.now().plus(10, ChronoUnit.DAYS)

    private val sampleResponse = OrderResponse(
        orderId = UUID.randomUUID(),
        productName = "Widget",
        productPrice = BigDecimal("9.99"),
        quantity = 2,
        orderDate = Instant.now(),
        provisioningDate = Instant.now().plus(10, ChronoUnit.DAYS),
        status = OrderStatus.IN_ORDER
    )

    @Test
    fun `POST orders - happy path returns 201 with order_id and status`() {
        every { orderService.createOrder(any()) } returns sampleResponse

        mockMvc.post("/orders") {
            header("X-Api-Key", "test-api-key")
            contentType = MediaType.APPLICATION_JSON
            content = """
                {
                  "product_name": "Widget",
                  "product_price": 9.99,
                  "quantity": 2,
                  "provisioning_date": "$futureProvisioning"
                }
            """.trimIndent()
        }.andExpect {
            status { isCreated() }
            jsonPath("$.order_id") { exists() }
            jsonPath("$.status") { value("IN_ORDER") }
        }
    }

    @Test
    fun `POST orders - missing product_name returns 400`() {
        mockMvc.post("/orders") {
            header("X-Api-Key", "test-api-key")
            contentType = MediaType.APPLICATION_JSON
            content = """{"product_price": 9.99, "quantity": 2, "provisioning_date": "$futureProvisioning"}"""
        }.andExpect {
            status { isBadRequest() }
        }
    }

    @Test
    fun `POST orders - missing X-Api-Key header returns 401`() {
        mockMvc.post("/orders") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"product_name":"Widget","product_price":9.99,"quantity":2,"provisioning_date":"$futureProvisioning"}"""
        }.andExpect {
            status { isUnauthorized() }
        }
    }

    @Test
    fun `POST orders - business rule violation returns 400`() {
        every { orderService.createOrder(any()) } throws OrderValidationException("provisioning_date must be in the future")

        mockMvc.post("/orders") {
            header("X-Api-Key", "test-api-key")
            contentType = MediaType.APPLICATION_JSON
            content = """
                {
                  "product_name": "Widget",
                  "product_price": 9.99,
                  "quantity": 2,
                  "provisioning_date": "$futureProvisioning"
                }
            """.trimIndent()
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.error") { value("Bad Request") }
        }
    }
}
