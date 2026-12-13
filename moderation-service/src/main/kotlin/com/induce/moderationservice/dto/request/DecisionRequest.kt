package com.induce.moderationservice.dto.request

import com.induce.moderationservice.model.enums.Decision
import com.induce.moderationservice.model.enums.ReasonCode
import jakarta.validation.constraints.Positive
import org.hibernate.validator.constraints.CodePointLength

data class DecisionRequest(
    val decision: Decision,

    @field:Positive
    val categoryId: Long? = null,

    val reasonCode: ReasonCode? = null,

    @field:CodePointLength(min = 1, max = 1000)
    val comment: String? = null
)
