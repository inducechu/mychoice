package com.induce.questionsservice.dto.response

import com.induce.questionsservice.model.enums.AnswerStatus
import java.time.Instant
import java.util.UUID

data class MyAnswerHistory(
    val id: UUID,
    val questionId: UUID,
    val text: String,
    val status: AnswerStatus,
    val createdAt: Instant,
    val rejection: Rejection?,
    val question: HistoryQuestion
)
