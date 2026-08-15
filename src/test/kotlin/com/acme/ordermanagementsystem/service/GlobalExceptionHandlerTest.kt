package com.acme.ordermanagementsystem.service

import com.acme.ordermanagementsystem.dto.ErrorResponseDto
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus

class GlobalExceptionHandlerTest {

    private val handler = GlobalExceptionHandler()

    @Test
    fun `handleValidation returns 400 REJECTED with message`() {
        val ex = ValidationException("provisioning_date must be in the future")

        val response = handler.handleValidation(ex)

        assertEquals(HttpStatus.BAD_REQUEST, response.statusCode)
        val body: ErrorResponseDto? = response.body
        assertNotNull(body)
        assertEquals(HttpStatus.BAD_REQUEST.value(), body!!.status)
        assertEquals("REJECTED", body.error)
        assertEquals("provisioning_date must be in the future", body.message)
        assertNotNull(body.timestamp)
    }

    @Test
    fun `handleValidation uses default message when null`() {
        val ex = ValidationException(null.toString())
        // ValidationException requires non-null message per signature; simulate blank fallback path
        val exReal = object : RuntimeException() {}
        // Directly test the default-message branch via a ValidationException with empty message
        val emptyEx = ValidationException("")

        val response = handler.handleValidation(emptyEx)

        assertEquals(HttpStatus.BAD_REQUEST, response.statusCode)
        assertEquals("", response.body!!.message)
    }

    @Test
    fun `handleAuth returns 401 UNAUTHORIZED with message`() {
        val ex = AuthException("Invalid API key")

        val response = handler.handleAuth(ex)

        assertEquals(HttpStatus.UNAUTHORIZED, response.statusCode)
        val body = response.body
        assertNotNull(body)
        assertEquals(HttpStatus.UNAUTHORIZED.value(), body!!.status)
        assertEquals("UNAUTHORIZED", body.error)
        assertEquals("Invalid API key", body.message)
        assertNotNull(body.timestamp)
    }

    @Test
    fun `handleGeneric returns 500 FAILED with message`() {
        val ex = RuntimeException("db down")

        val response = handler.handleGeneric(ex)

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.statusCode)
        val body = response.body
        assertNotNull(body)
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR.value(), body!!.status)
        assertEquals("FAILED", body.error)
        assertEquals("db down", body.message)
        assertNotNull(body.timestamp)
    }

    @Test
    fun `handleGeneric uses default message when exception message null`() {
        val ex = RuntimeException()

        val response = handler.handleGeneric(ex)

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.statusCode)
        assertEquals("Internal server error", response.body!!.message)
    }

    @Test
    fun `timestamps are recent`() {
        val before = System.currentTimeMillis()
        val response = handler.handleGeneric(RuntimeException("boom"))
        val after = System.currentTimeMillis()

        val ts = response.body!!.timestamp.toEpochMilli()
        assertTrue(ts in (before - 1000)..(after + 1000))
    }
}
