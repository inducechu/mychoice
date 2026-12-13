package com.induce.questionsservice.mapper

import com.induce.questionsservice.dto.response.Category
import com.induce.questionsservice.dto.response.MyQuestion
import com.induce.questionsservice.dto.response.Rejection
import com.induce.questionsservice.model.Question
import com.induce.questionsservice.model.QuestionCategory

internal fun QuestionCategory.toDto() = Category(id, code, name)

internal fun Question.toMyQuestion(approvedCount: Long) = MyQuestion(
    id, universityId, facultyId, body, status, category?.toDto(), createdAt, closedAt,
    rejectionReason?.let { Rejection(it, rejectionComment) }, approvedCount
)
