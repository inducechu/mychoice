package com.induce.moderationservice.util

import java.util.UUID

internal fun uuid(value: String): UUID = UUID.fromString(value).also {
    require(it.toString().equals(value, ignoreCase = true))
}

internal fun String.validText(min: Int, max: Int) =
    codePointCount(0, length) in min..max && trim() == this && !contains(0.toChar())
