package com.induce.moderationservice.exception

import org.springframework.http.HttpStatus

enum class ApiFailure(val status: HttpStatus, val message: String) {
    INVALID_REQUEST(HttpStatus.BAD_REQUEST, "Invalid request"),
    INVALID_DECISION(HttpStatus.BAD_REQUEST, "Invalid decision fields"),
    FORBIDDEN(HttpStatus.FORBIDDEN, "Moderator access required"),
    REQUEST_NOT_FOUND(HttpStatus.NOT_FOUND, "Moderation request not found"),
    ALREADY_DECIDED(HttpStatus.CONFLICT, "Request already decided");

    fun exception() = ModerationFailure(this)
}
