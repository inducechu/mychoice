package com.induce.questionsservice.dto.response

import java.time.Instant
import java.util.UUID

data class FacultyQuestion(
    val id: UUID,
    val universityId: Long,
    val facultyId: Long,
    val text: String,
    val category: Category,
    val createdAt: Instant,
    val myAnswer: MyAnswer?
) : QuestionCard
