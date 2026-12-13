package com.induce.questionsservice.exception

import org.springframework.http.HttpStatus

enum class ApiFailure(val status: HttpStatus, val message: String) {
    INVALID_REQUEST(HttpStatus.BAD_REQUEST, "Invalid request"),
    INVALID_FACULTY(HttpStatus.BAD_REQUEST, "Invalid university and faculty combination"),
    FORBIDDEN(HttpStatus.FORBIDDEN, "Access denied"),
    QUESTION_NOT_FOUND(HttpStatus.NOT_FOUND, "Question not found"),
    DAILY_QUESTION_LIMIT_EXCEEDED(HttpStatus.TOO_MANY_REQUESTS, "Daily question limit reached"),
    CATALOG_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "University catalog unavailable");

    fun exception(retryAfter: Long? = null) = QuestionFailure(this, retryAfter)
}
