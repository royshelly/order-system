package com.acme.ordermanagementsystem.integration

import com.acme.ordermanagementsystem.domain.OrderStatus
import com.acme.ordermanagementsystem.dto.OrderRequestDto
import com.acme.ordermanagementsystem.repository.OrderRepository
import com.fasterxml.jackson.databind.ObjectMapper
import com.ninjasquad.springmockk.MockkBean
import io.mockk.every
import io.mockk.mockk
import java.math.BigDecimal
import java.time.Instant
import java.time.temporal.ChronoUnit
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.post
import software.amazon.awssdk.services.sns.SnsClient
import software.amazon.awssdk.services.sqs.SqsClient

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OrderManagementSystemIntegrationTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    @Autowired
    private lateinit var orderRepository: OrderRepository

    @MockkBean(relaxed = true)
    private lateinit var sqsClient: SqsClient

    @MockkBean(relaxed = true)
    private lateinit var snsClient: SnsClient

    private val apiKey = "test-api-key"

    @BeforeEach
    fun setUp() {
        orderRepository.deleteAll()
    }

    @Test
    fun `happy path - valid order returns 201 and persists with IN_ORDER status`() {
        val now = Instant.now()
        val request = OrderRequestDto(
            productName = "Widget",
            productPrice = BigDecimal("19.99"),
            quantity = 3,
            orderDate = now,
            provisioningDate = now.plus(2, ChronoUnit.DAYS)
        )

        val result = mockMvc.post("/orders") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(request)
            header("X-Api-Key", apiKey)
        }.andReturn()

        val status = result.response.status
        assert(status == 201) { "Expected 201 but got $status: ${result.response.contentAsString}" }

        val body = objectMapper.readTree(result.response.contentAsString)
        val orderId = body.get("orderId").asText()
        assert(orderId.isNotBlank()) { "orderId must be present" }
        assert(body.get("status").asText() == OrderStatus.IN_ORDER.name)
        assert(body.get("productName").asText() == "Widget")
        assert(body.get("quantity").asInt() == 3)

        val persisted = orderRepository.findAll()
        assert(persisted.size == 1) { "Expected exactly one persisted order" }
        val entity = persisted.first()
        assert(entity.status == OrderStatus.IN_ORDER)
        assert(entity.productName == "Widget")
        assert(entity.quantity == 3)
    }

    @Test
    fun `business rule branch - provisioning date not in future returns 400 and does not persist`() {
        val now = Instant.now()
        val request = OrderRequestDto(
            productName = "Widget",
            productPrice = BigDecimal("19.99"),
            quantity = 3,
            orderDate = now,
            provisioningDate = now.minus(1, ChronoUnit.DAYS)
        )

        val result = mockMvc.post("/orders") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(request)
            header("X-Api-Key", apiKey)
        }.andReturn()

        val status = result.response.status
        assert(status == 400) { "Expected 400 but got $status: ${result.response.contentAsString}" }
        assert(orderRepository.findAll().isEmpty()) { "No order should be persisted on validation failure" }
    }

    @Test
    fun `business rule branch - missing required field returns 400 and does not persist`() {
        val now = Instant.now()
        val request = OrderRequestDto(
            productName = null,
            productPrice = BigDecimal("19.99"),
            quantity = 3,
            orderDate = now,
            provisioningDate = now.plus(2, ChronoUnit.DAYS)
        )

        val result = mockMvc.post("/orders") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(request)
            header("X-Api-Key", apiKey)
        }.andReturn()

        val status = result.response.status
        assert(status == 400) { "Expected 400 but got $status: ${result.response.contentAsString}" }
        assert(orderRepository.findAll().isEmpty()) { "No order should be persisted on validation failure" }
    }

    @Test
    fun `auth branch - missing api key returns 401 and does not persist`() {
        val now = Instant.now()
        val request = OrderRequestDto(
            productName = "Widget",
            productPrice = BigDecimal("19.99"),
            quantity = 3,
            orderDate = now,
            provisioningDate = now.plus(2, ChronoUnit.DAYS)
        )

        val result = mockMvc.post("/orders") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(request)
        }.andReturn()

        val status = result.response.status
        assert(status == 401) { "Expected 401 but got $status: ${result.response.contentAsString}" }
        assert(orderRepository.findAll().isEmpty()) { "No order should be persisted when unauthorized" }
    }
}
