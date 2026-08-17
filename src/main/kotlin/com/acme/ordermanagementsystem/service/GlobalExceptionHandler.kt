package com.acme.ordermanagementsystem.service

import com.acme.ordermanagementsystem.dto.ErrorResponseDto
import java.time.Instant
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

class AuthException(message: String) : RuntimeException(message)

@RestControllerAdvice
class GlobalExceptionHandler {

    private val log = LoggerFactory.getLogger(GlobalExceptionHandler::class.java)

    // 400 — validation failures (missing field / provisioning_date rules)
    @ExceptionHandler(ValidationException::class)
    fun handleValidation(ex: ValidationException): ResponseEntity<ErrorResponseDto> {
        log.warn("Validation failure: {}", ex.message)
        val body = ErrorResponseDto(
            status = HttpStatus.BAD_REQUEST.value(),
            error = "REJECTED",
            message = ex.message ?: "Validation failed",
            timestamp = Instant.now()
        )
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body)
    }

    // 401 — authentication failures (missing/invalid API key)
    @ExceptionHandler(AuthException::class)
    fun handleAuth(ex: AuthException): ResponseEntity<ErrorResponseDto> {
        log.warn("Authentication failure: {}", ex.message)
        val body = ErrorResponseDto(
            status = HttpStatus.UNAUTHORIZED.value(),
            error = "UNAUTHORIZED",
            message = ex.message ?: "Invalid or missing API key",
            timestamp = Instant.now()
        )
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(body)
    }

    // 500 — persistence/infrastructure failures (final_status FAILED)
    @ExceptionHandler(Exception::class)
    fun handleGeneric(ex: Exception): ResponseEntity<ErrorResponseDto> {
        log.error("Unexpected processing failure", ex)
        val body = ErrorResponseDto(
            status = HttpStatus.INTERNAL_SERVER_ERROR.value(),
            error = "FAILED",
            message = ex.message ?: "Internal server error",
            timestamp = Instant.now()
        )
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body)
    }
}
