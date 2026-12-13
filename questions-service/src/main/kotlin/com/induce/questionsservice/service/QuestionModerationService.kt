package com.induce.questionsservice.service

import com.induce.common.outbox.service.OutboxWriter
import com.induce.events.ModerationCompleted
import com.induce.questionsservice.mapper.moderationRequested
import com.induce.questionsservice.mapper.validated
import com.induce.questionsservice.model.enums.QuestionStatus
import com.induce.questionsservice.repository.QuestionCategoryRepository
import com.induce.questionsservice.repository.QuestionRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

@Service
class QuestionModerationService(
    private val questions: QuestionRepository,
    private val categories: QuestionCategoryRepository,
    private val outbox: OutboxWriter
) {
    @Transactional
    fun apply(event: ModerationCompleted, key: String?) {
        val result = event.validated(key)
        val question = requireNotNull(questions.findByIdForUpdate(result.questionId)) { "Unknown question" }
        // Already applied, or superseded by a new category selection.
        if (question.status != QuestionStatus.PENDING || question.moderationRequestId != result.requestId) return
        require(question.moderationKind == result.kind)
        if (result.rejection != null) {
            question.reject(result.rejection, result.comment)
            return
        }
        val category = categories.findByIdAndActiveTrue(requireNotNull(result.categoryId))
        if (category != null) {
            question.open(category)
        } else {
            question.reselectCategory()
            outbox.write(question.moderationRequested(Instant.now(), result.requestId))
        }
    }
}
