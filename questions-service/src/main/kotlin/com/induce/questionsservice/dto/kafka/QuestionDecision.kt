package com.induce.questionsservice.dto.kafka

import com.induce.questionsservice.model.enums.ReasonCode
import com.induce.questionsservice.model.enums.TaskKind
import java.util.UUID

internal data class QuestionDecision(
    val questionId: UUID,
    val requestId: UUID,
    val kind: TaskKind,
    val categoryId: Long? = null,
    val rejection: ReasonCode? = null,
    val comment: String? = null
)
