package com.induce.questionsservice.dto.response

import com.induce.questionsservice.model.enums.QuestionStatus
import java.time.Instant
import java.util.UUID

data class MyQuestion(
    val id: UUID,
    val universityId: Long,
    val facultyId: Long,
    val text: String,
    val status: QuestionStatus,
    val category: Category?,
    val createdAt: Instant,
    val closedAt: Instant?,
    val rejection: Rejection?,
    val approvedAnswerCount: Long
) : QuestionCard
