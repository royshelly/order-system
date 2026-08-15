package com.acme.ordermanagementsystem.service

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.core.env.Environment
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.web.filter.OncePerRequestFilter
import java.time.Instant

class ApiKeyAuthFilter(
    private val environment: Environment
) : OncePerRequestFilter() {

    private val log = LoggerFactory.getLogger(ApiKeyAuthFilter::class.java)

    companion object {
        private const val API_KEY_HEADER = "X-Api-Key"
        private const val API_KEY_PROPERTY = "ORDER_API_KEY"
    }

    public override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain
    ) {
        val expectedKey = environment.getProperty(API_KEY_PROPERTY)

        if (expectedKey.isNullOrBlank()) {
            log.error("ORDER_API_KEY is not configured; rejecting request to {}", request.requestURI)
            writeUnauthorized(response, "API key authentication is not configured")
            return
        }

        val providedKey = request.getHeader(API_KEY_HEADER)

        if (providedKey.isNullOrBlank()) {
            log.warn("Missing API key header for request to {}", request.requestURI)
            writeUnauthorized(response, "Missing API key")
            return
        }

        if (!constantTimeEquals(providedKey, expectedKey)) {
            log.warn("Invalid API key supplied for request to {}", request.requestURI)
            writeUnauthorized(response, "Invalid API key")
            return
        }

        filterChain.doFilter(request, response)
    }

    private fun writeUnauthorized(response: HttpServletResponse, message: String) {
        response.status = HttpStatus.UNAUTHORIZED.value()
        response.contentType = MediaType.APPLICATION_JSON_VALUE
        val body = """{"status":${HttpStatus.UNAUTHORIZED.value()},"error":"${HttpStatus.UNAUTHORIZED.reasonPhrase}","message":"${escapeJson(message)}","timestamp":"${Instant.now()}"}"""
        response.writer.use { writer ->
            writer.write(body)
            writer.flush()
        }
    }

    private fun escapeJson(value: String): String =
        value.replace("\\", "\\\\").replace("\"", "\\\"")

    private fun constantTimeEquals(a: String, b: String): Boolean {
        val aBytes = a.toByteArray(Charsets.UTF_8)
        val bBytes = b.toByteArray(Charsets.UTF_8)
        if (aBytes.size != bBytes.size) {
            return false
        }
        var result = 0
        for (i in aBytes.indices) {
            result = result or (aBytes[i].toInt() xor bBytes[i].toInt())
        }
        return result == 0
    }
}
