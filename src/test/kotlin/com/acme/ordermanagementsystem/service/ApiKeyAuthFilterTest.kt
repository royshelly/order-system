package com.acme.ordermanagementsystem.service

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.core.env.Environment
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import java.io.PrintWriter
import java.io.StringWriter

class ApiKeyAuthFilterTest {

    private lateinit var environment: Environment
    private lateinit var request: HttpServletRequest
    private lateinit var response: HttpServletResponse
    private lateinit var filterChain: FilterChain
    private lateinit var filter: ApiKeyAuthFilter
    private lateinit var stringWriter: StringWriter

    private val validKey = "secret-key-123"

    @BeforeEach
    fun setUp() {
        environment = mockk(relaxed = true)
        request = mockk(relaxed = true)
        response = mockk(relaxed = true)
        filterChain = mockk(relaxed = true)

        stringWriter = StringWriter()
        val printWriter = PrintWriter(stringWriter)
        every { response.writer } returns printWriter
        every { request.requestURI } returns "/orders"

        filter = ApiKeyAuthFilter(environment)
    }

    @Test
    fun `passes filter chain when api key is valid`() {
        every { environment.getProperty("ORDER_API_KEY") } returns validKey
        every { request.getHeader("X-Api-Key") } returns validKey

        filter.doFilterInternal(request, response, filterChain)

        verify(exactly = 1) { filterChain.doFilter(request, response) }
        verify(exactly = 0) { response.status = any() }
    }

    @Test
    fun `rejects with 401 when api key not configured`() {
        every { environment.getProperty("ORDER_API_KEY") } returns null
        every { request.getHeader("X-Api-Key") } returns validKey

        filter.doFilterInternal(request, response, filterChain)

        verify(exactly = 0) { filterChain.doFilter(any(), any()) }
        verify { response.status = HttpStatus.UNAUTHORIZED.value() }
        verify { response.contentType = MediaType.APPLICATION_JSON_VALUE }
        assertTrue(stringWriter.toString().contains("not configured"))
    }

    @Test
    fun `rejects with 401 when api key configured as blank`() {
        every { environment.getProperty("ORDER_API_KEY") } returns "   "
        every { request.getHeader("X-Api-Key") } returns validKey

        filter.doFilterInternal(request, response, filterChain)

        verify(exactly = 0) { filterChain.doFilter(any(), any()) }
        verify { response.status = HttpStatus.UNAUTHORIZED.value() }
        assertTrue(stringWriter.toString().contains("not configured"))
    }

    @Test
    fun `rejects with 401 when api key header missing`() {
        every { environment.getProperty("ORDER_API_KEY") } returns validKey
        every { request.getHeader("X-Api-Key") } returns null

        filter.doFilterInternal(request, response, filterChain)

        verify(exactly = 0) { filterChain.doFilter(any(), any()) }
        verify { response.status = HttpStatus.UNAUTHORIZED.value() }
        assertTrue(stringWriter.toString().contains("Missing API key"))
    }

    @Test
    fun `rejects with 401 when api key header blank`() {
        every { environment.getProperty("ORDER_API_KEY") } returns validKey
        every { request.getHeader("X-Api-Key") } returns ""

        filter.doFilterInternal(request, response, filterChain)

        verify(exactly = 0) { filterChain.doFilter(any(), any()) }
        verify { response.status = HttpStatus.UNAUTHORIZED.value() }
        assertTrue(stringWriter.toString().contains("Missing API key"))
    }

    @Test
    fun `rejects with 401 when api key invalid`() {
        every { environment.getProperty("ORDER_API_KEY") } returns validKey
        every { request.getHeader("X-Api-Key") } returns "wrong-key"

        filter.doFilterInternal(request, response, filterChain)

        verify(exactly = 0) { filterChain.doFilter(any(), any()) }
        verify { response.status = HttpStatus.UNAUTHORIZED.value() }
        assertTrue(stringWriter.toString().contains("Invalid API key"))
    }

    @Test
    fun `rejects with 401 when api key differs in length`() {
        every { environment.getProperty("ORDER_API_KEY") } returns validKey
        every { request.getHeader("X-Api-Key") } returns "short"

        filter.doFilterInternal(request, response, filterChain)

        verify(exactly = 0) { filterChain.doFilter(any(), any()) }
        verify { response.status = HttpStatus.UNAUTHORIZED.value() }
        assertTrue(stringWriter.toString().contains("Invalid API key"))
    }

    @Test
    fun `error body contains json error phrase`() {
        every { environment.getProperty("ORDER_API_KEY") } returns validKey
        every { request.getHeader("X-Api-Key") } returns "bad"

        filter.doFilterInternal(request, response, filterChain)

        val body = stringWriter.toString()
        assertTrue(body.contains("\"status\":401"))
        assertTrue(body.contains(HttpStatus.UNAUTHORIZED.reasonPhrase))
    }
}
