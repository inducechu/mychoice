package com.induce.questionsservice.service

import com.induce.common.outbox.service.OutboxWriter
import com.induce.events.ModerationCompleted
import com.induce.events.ModerationContentType.MODERATION_CONTENT_TYPE_ANSWER
import com.induce.questionsservice.mapper.moderationRequested
import com.induce.questionsservice.mapper.validated
import com.induce.questionsservice.mapper.validatedAnswer
import com.induce.questionsservice.model.enums.AnswerStatus
import com.induce.questionsservice.model.enums.QuestionStatus
import com.induce.questionsservice.repository.AnswerRepository
import com.induce.questionsservice.repository.QuestionCategoryRepository
import com.induce.questionsservice.repository.QuestionRepository
import java.time.Instant
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class QuestionModerationService(
    private val answers: AnswerRepository,
    private val questions: QuestionRepository,
    private val categories: QuestionCategoryRepository,
    private val outbox: OutboxWriter
) {
    @Transactional
    fun apply(event: ModerationCompleted, key: String?) {
        if (event.contentType == MODERATION_CONTENT_TYPE_ANSWER) {
            val result = event.validatedAnswer(key)
            val answer = requireNotNull(answers.findByIdForUpdate(result.answerId)) { "Unknown answer" }
            // An answer submitted while open can finish moderation after closure.
            if (answer.status == AnswerStatus.PENDING && answer.moderationRequestId == result.requestId) {
                answer.complete(result.rejection, result.comment)
            }
            return
        }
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
