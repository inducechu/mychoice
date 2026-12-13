package com.induce.questionsservice.util

import com.induce.questionsservice.exception.ApiFailure
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort

internal fun pageRequest(page: Int, size: Int, direction: Sort.Direction): PageRequest {
    if (page < 0 || size !in 1..50 || page.toLong() * size > Int.MAX_VALUE) {
        throw ApiFailure.INVALID_REQUEST.exception()
    }
    return PageRequest.of(page, size, Sort.by(direction, "createdAt", "id"))
}
