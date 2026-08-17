package com.ordermanagement.integration

import com.ordermanagement.domain.OrderStatus
import com.ordermanagement.repository.OrderRepository
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.post
import java.time.Instant
import java.time.temporal.ChronoUnit
import kotlin.test.assertEquals

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OrderManagementIntegrationTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var orderRepository: OrderRepository

    private val futureProvisioning = Instant.now().plus(10, ChronoUnit.DAYS)

    @AfterEach
    fun cleanup() {
        orderRepository.deleteAll()
    }

    @Test
    fun `POST orders - happy path creates and persists order with IN_ORDER status`() {
        mockMvc.post("/orders") {
            header("X-Api-Key", "test-api-key")
            contentType = MediaType.APPLICATION_JSON
            content = """
                {
                  "product_name": "Integration Widget",
                  "product_price": 19.99,
                  "quantity": 5,
                  "provisioning_date": "$futureProvisioning"
                }
            """.trimIndent()
        }.andExpect {
            status { isCreated() }
            jsonPath("$.order_id") { exists() }
            jsonPath("$.product_name") { value("Integration Widget") }
            jsonPath("$.status") { value("IN_ORDER") }
        }

        assertEquals(1, orderRepository.count())
        assertEquals(OrderStatus.IN_ORDER, orderRepository.findAll().first().status)
    }

    @Test
    fun `POST orders - provisioning_date in the past returns 400 and does not persist`() {
        val pastDate = Instant.now().minus(1, ChronoUnit.DAYS)

        mockMvc.post("/orders") {
            header("X-Api-Key", "test-api-key")
            contentType = MediaType.APPLICATION_JSON
            content = """
                {
                  "product_name": "Widget",
                  "product_price": 9.99,
                  "quantity": 1,
                  "provisioning_date": "$pastDate"
                }
            """.trimIndent()
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.error") { value("Bad Request") }
        }

        assertEquals(0, orderRepository.count())
    }

    @Test
    fun `POST orders - provisioning_date before order_date returns 400 and does not persist`() {
        val orderDate = Instant.now().plus(5, ChronoUnit.DAYS)
        val provisioningBefore = Instant.now().plus(2, ChronoUnit.DAYS)

        mockMvc.post("/orders") {
            header("X-Api-Key", "test-api-key")
            contentType = MediaType.APPLICATION_JSON
            content = """
                {
                  "product_name": "Widget",
                  "product_price": 9.99,
                  "quantity": 1,
                  "order_date": "$orderDate",
                  "provisioning_date": "$provisioningBefore"
                }
            """.trimIndent()
        }.andExpect {
            status { isBadRequest() }
        }

        assertEquals(0, orderRepository.count())
    }

    @Test
    fun `POST orders - missing X-Api-Key returns 401`() {
        mockMvc.post("/orders") {
            contentType = MediaType.APPLICATION_JSON
            content = """
                {
                  "product_name": "Widget",
                  "product_price": 9.99,
                  "quantity": 1,
                  "provisioning_date": "$futureProvisioning"
                }
            """.trimIndent()
        }.andExpect {
            status { isUnauthorized() }
        }
    }
}
