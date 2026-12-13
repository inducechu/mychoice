package com.induce.moderationservice.dto.response

import java.time.Instant

data class ErrorResponse(
    val timestamp: Instant,
    val status: Int,
    val error: String,
    val errorCode: String,
    val message: String,
    val path: String
)
