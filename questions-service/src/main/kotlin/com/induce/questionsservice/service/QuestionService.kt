package com.induce.questionsservice.service

import com.induce.common.outbox.service.OutboxWriter
import com.induce.questionsservice.client.UniversityClient
import com.induce.questionsservice.dto.request.CreateQuestionRequest
import com.induce.questionsservice.dto.response.Category
import com.induce.questionsservice.dto.response.DailyLimits
import com.induce.questionsservice.dto.response.MyQuestion
import com.induce.questionsservice.exception.ApiFailure
import com.induce.questionsservice.mapper.moderationRequested
import com.induce.questionsservice.mapper.toDto
import com.induce.questionsservice.mapper.toMyQuestion
import com.induce.questionsservice.model.Question
import com.induce.questionsservice.model.enums.AnswerStatus
import com.induce.questionsservice.model.enums.QuestionStatus
import com.induce.questionsservice.repository.AnswerRepository
import com.induce.questionsservice.repository.DailyUsageRepository
import com.induce.questionsservice.repository.QuestionCategoryRepository
import com.induce.questionsservice.repository.QuestionRepository
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.UUID
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.support.TransactionTemplate

@Service
class QuestionService(
    private val questions: QuestionRepository,
    private val answers: AnswerRepository,
    private val categories: QuestionCategoryRepository,
    private val usage: DailyUsageRepository,
    private val university: UniversityClient,
    private val outbox: OutboxWriter,
    private val transactions: TransactionTemplate
) {
    private val zone = ZoneId.of("Europe/Moscow")
    private val dailyLimit = 5

    @Transactional(readOnly = true)
    fun categories(): List<Category> = categories.findByActiveTrueOrderBySortOrderAscIdAsc().map { it.toDto() }

    fun limits(author: UUID): DailyLimits {
        val day = Instant.now().atZone(zone).toLocalDate()
        val used = usage.used(author, day)
        return DailyLimits(dailyLimit, used, dailyLimit - used, day.plusDays(1).atStartOfDay(zone).toInstant())
    }

    fun create(author: UUID, input: CreateQuestionRequest): MyQuestion {
        university.checkFaculty(input.universityId, input.facultyId)
        return checkNotNull(transactions.execute {
            val now = Instant.now().truncatedTo(ChronoUnit.MICROS)
            val day = now.atZone(zone).toLocalDate()
            if (!usage.consume(author, day, dailyLimit)) {
                val reset = day.plusDays(1).atStartOfDay(zone).toInstant()
                val retry = Duration.between(Instant.now(), reset).toSeconds().coerceAtLeast(0) + 1
                throw ApiFailure.DAILY_QUESTION_LIMIT_EXCEEDED.exception(retry)
            }
            val question = questions.save(Question(author, input.universityId, input.facultyId, input.text, now))
            outbox.write(question.moderationRequested(now))
            question.toMyQuestion(0)
        })
    }

    @Transactional(readOnly = true)
    fun detail(author: UUID, id: UUID): MyQuestion {
        val question = questions.findByIdAndAuthorId(id, author) ?: throw ApiFailure.QUESTION_NOT_FOUND.exception()
        return question.toMyQuestion(answers.countByQuestionIdAndStatus(id, AnswerStatus.APPROVED))
    }

    @Transactional
    fun close(author: UUID, id: UUID): MyQuestion {
        val question = questions.lockOwned(id, author) ?: throw ApiFailure.QUESTION_NOT_FOUND.exception()
        when (question.status) {
            QuestionStatus.OPEN -> question.close(Instant.now().truncatedTo(ChronoUnit.MICROS))
            QuestionStatus.CLOSED -> Unit
            else -> throw ApiFailure.QUESTION_NOT_OPEN.exception()
        }
        return question.toMyQuestion(answers.countByQuestionIdAndStatus(id, AnswerStatus.APPROVED))
    }
}
