package com.induce.questionsservice.util

import com.induce.questionsservice.exception.ApiFailure
import java.util.UUID

internal fun uuid(value: String): UUID = UUID.fromString(value).also {
    require(it.toString().equals(value, ignoreCase = true))
}

internal fun String.validText(min: Int, max: Int) =
    codePointCount(0, length) in min..max && trim() == this && !contains(0.toChar())

internal fun requestId(value: String): UUID = try {
    uuid(value)
} catch (_: IllegalArgumentException) {
    throw ApiFailure.INVALID_REQUEST.exception()
}
