package com.induce.questionsservice.dto.kafka

import com.induce.questionsservice.model.enums.ReasonCode
import java.util.UUID

internal data class AnswerDecision(
    val answerId: UUID,
    val requestId: UUID,
    val rejection: ReasonCode? = null,
    val comment: String? = null
)
