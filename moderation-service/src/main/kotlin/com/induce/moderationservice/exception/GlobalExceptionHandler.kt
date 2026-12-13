package com.induce.moderationservice.exception

import com.induce.moderationservice.dto.response.ErrorResponse
import jakarta.servlet.http.HttpServletRequest
import java.time.Instant
import org.springframework.http.CacheControl
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException

@RestControllerAdvice
class GlobalExceptionHandler {
    @ExceptionHandler(ModerationFailure::class)
    fun moderation(ex: ModerationFailure, request: HttpServletRequest) = response(ex.error, request)

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun invalidDecision(request: HttpServletRequest) = response(ApiFailure.INVALID_DECISION, request)

    @ExceptionHandler(HttpMessageNotReadableException::class, MethodArgumentTypeMismatchException::class)
    fun invalidRequest(request: HttpServletRequest) = response(ApiFailure.INVALID_REQUEST, request)

    private fun response(error: ApiFailure, request: HttpServletRequest): ResponseEntity<ErrorResponse> {
        val body = ErrorResponse(
            Instant.now(), error.status.value(), error.status.reasonPhrase,
            error.name, error.message, request.requestURI
        )
        return ResponseEntity.status(error.status).cacheControl(CacheControl.noStore()).body(body)
    }
}
