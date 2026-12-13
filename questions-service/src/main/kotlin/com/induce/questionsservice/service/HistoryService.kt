package com.induce.questionsservice.service

import com.induce.questionsservice.dto.response.MyAnswerHistory
import com.induce.questionsservice.dto.response.MyQuestion
import com.induce.questionsservice.dto.response.PageResponse
import com.induce.questionsservice.dto.response.toResponse
import com.induce.questionsservice.mapper.toHistory
import com.induce.questionsservice.mapper.toMyQuestion
import com.induce.questionsservice.model.enums.AnswerStatus
import com.induce.questionsservice.model.enums.QuestionStatus
import com.induce.questionsservice.repository.AnswerRepository
import com.induce.questionsservice.repository.QuestionRepository
import com.induce.questionsservice.util.pageRequest
import java.util.UUID
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Isolation
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
class HistoryService(
    private val questions: QuestionRepository,
    private val answers: AnswerRepository
) {
    fun myQuestions(author: UUID, status: QuestionStatus?, page: Int, size: Int): PageResponse<MyQuestion> {
        val rows = questions.history(author, status, pageRequest(page, size, Sort.Direction.DESC))
        val ids = rows.content.map { it.id }
        val counts = if (ids.isEmpty()) emptyMap() else answers.approvedCounts(ids).associate { it.questionId to it.total }
        return rows.map { it.toMyQuestion(counts[it.id] ?: 0L) }.toResponse()
    }

    fun myAnswers(author: UUID, status: AnswerStatus?, page: Int, size: Int): PageResponse<MyAnswerHistory> {
        val rows = answers.history(author, status, pageRequest(page, size, Sort.Direction.DESC))
        val originals = questions.findAllById(rows.content.map { it.questionId }).associateBy { it.id }
        return rows.map { it.toHistory(originals.getValue(it.questionId)) }.toResponse()
    }
}
