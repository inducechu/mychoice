package com.induce.moderationservice.dto.response

import com.induce.moderationservice.model.enums.ReasonCode

data class Rejection(
    val reasonCode: ReasonCode,
    val comment: String?
)
