package com.induce.questionsservice.exception

import com.induce.questionsservice.dto.response.ErrorResponse
import jakarta.servlet.http.HttpServletRequest
import org.springframework.http.CacheControl
import org.springframework.http.HttpHeaders
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import java.time.Instant

@RestControllerAdvice
class GlobalExceptionHandler {
    @ExceptionHandler(QuestionFailure::class)
    fun question(ex: QuestionFailure, request: HttpServletRequest) = response(ex.error, request, ex.retryAfter)

    @ExceptionHandler(
        MethodArgumentNotValidException::class, HttpMessageNotReadableException::class,
        MethodArgumentTypeMismatchException::class
    )
    fun invalid(request: HttpServletRequest) = response(ApiFailure.INVALID_REQUEST, request)

    private fun response(error: ApiFailure, request: HttpServletRequest, retryAfter: Long? = null): ResponseEntity<ErrorResponse> {
        val headers = ResponseEntity.status(error.status).cacheControl(CacheControl.noStore())
        retryAfter?.let { headers.header(HttpHeaders.RETRY_AFTER, it.toString()) }
        return headers.body(ErrorResponse(
            Instant.now(), error.status.value(), error.status.reasonPhrase,
            error.name, error.message, request.requestURI
        ))
    }
}
