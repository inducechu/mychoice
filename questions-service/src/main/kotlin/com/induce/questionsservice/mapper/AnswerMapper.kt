package com.induce.questionsservice.mapper

import com.induce.questionsservice.dto.response.ApprovedAnswer
import com.induce.questionsservice.dto.response.FacultyQuestion
import com.induce.questionsservice.dto.response.MyAnswer
import com.induce.questionsservice.dto.response.MyAnswerHistory
import com.induce.questionsservice.dto.response.HistoryQuestion
import com.induce.questionsservice.dto.response.Rejection
import com.induce.questionsservice.dto.response.Respondent
import com.induce.questionsservice.model.Answer
import com.induce.questionsservice.model.Question

internal fun Question.toFacultyQuestion(own: Answer? = null) = FacultyQuestion(
    id, universityId, facultyId, body, checkNotNull(category).toDto(), createdAt, own?.toMyAnswer()
)

internal fun Answer.toMyAnswer() = MyAnswer(
    id, questionId, body, status, createdAt, rejectionReason?.let { Rejection(it, rejectionComment) }
)

internal fun Answer.toApprovedAnswer() = ApprovedAnswer(
    id, body, createdAt, Respondent(authorRole, course, directionName)
)

internal fun Answer.toHistory(question: Question) = MyAnswerHistory(
    id, questionId, body, status, createdAt, rejectionReason?.let { Rejection(it, rejectionComment) },
    HistoryQuestion(question.id, question.body, question.status)
)
