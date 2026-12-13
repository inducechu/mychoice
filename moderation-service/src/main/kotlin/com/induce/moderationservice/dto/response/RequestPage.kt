package com.induce.moderationservice.dto.response

data class RequestPage(
    val content: List<RequestSummary>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
    val totalPages: Int
)
