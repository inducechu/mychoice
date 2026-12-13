package com.induce.questionsservice.service

import com.induce.common.model.Role
import com.induce.common.outbox.service.OutboxWriter
import com.induce.questionsservice.client.UniversityClient
import com.induce.questionsservice.client.UserClient
import com.induce.questionsservice.dto.request.CreateAnswerRequest
import com.induce.questionsservice.dto.response.ApprovedAnswer
import com.induce.questionsservice.dto.response.MyAnswer
import com.induce.questionsservice.dto.response.PageResponse
import com.induce.questionsservice.dto.response.Respondent
import com.induce.questionsservice.dto.response.toResponse
import com.induce.questionsservice.exception.ApiFailure
import com.induce.questionsservice.mapper.moderationRequested
import com.induce.questionsservice.mapper.toApprovedAnswer
import com.induce.questionsservice.mapper.toMyAnswer
import com.induce.questionsservice.model.Answer
import com.induce.questionsservice.model.FacultyKey
import com.induce.questionsservice.model.enums.AnswerStatus
import com.induce.questionsservice.model.enums.QuestionStatus
import com.induce.questionsservice.repository.AnswerRepository
import com.induce.questionsservice.repository.QuestionRepository
import com.induce.questionsservice.util.pageRequest
import com.induce.userservice.grpc.UserAffiliation
import io.micrometer.core.instrument.MeterRegistry
import java.util.UUID
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.support.TransactionTemplate

@Service
class AnswerService(
    private val users: UserClient,
    private val university: UniversityClient,
    private val questions: QuestionRepository,
    private val answers: AnswerRepository,
    private val outbox: OutboxWriter,
    private val transactions: TransactionTemplate,
    registry: MeterRegistry
) {
    private val incomplete = registry.counter("questions.answers.incomplete.signature")

    fun create(userId: UUID, role: Role, id: UUID, input: CreateAnswerRequest): MyAnswer {
        if (role != Role.STUDENT && role != Role.TEACHER) throw ApiFailure.FORBIDDEN.exception()
        val target = questions.findByIdAndStatus(id, QuestionStatus.OPEN)
            ?: throw ApiFailure.QUESTION_NOT_FOUND.exception()
        val faculty = FacultyKey(target.universityId, target.facultyId)
        val matching = users.affiliations(userId)[faculty] ?: throw ApiFailure.QUESTION_NOT_FOUND.exception()
        val respondent = signature(role, faculty, matching)

        // Keep both RPCs outside the lock. Closing a question takes the same row lock.
        val result = checkNotNull(transactions.execute {
            val current = questions.findByIdForUpdate(id) ?: throw ApiFailure.QUESTION_NOT_FOUND.exception()
            if (FacultyKey(current.universityId, current.facultyId) != faculty) {
                throw ApiFailure.QUESTION_NOT_FOUND.exception()
            }
            if (current.status != QuestionStatus.OPEN) throw ApiFailure.QUESTION_NOT_OPEN.exception()
            if (answers.existsByQuestionIdAndAuthorId(id, userId)) throw ApiFailure.ALREADY_ANSWERED.exception()
            val answer = answers.save(Answer(id, userId, role, respondent.course, respondent.directionName, input.text))
            outbox.write(answer.moderationRequested(current.body))
            answer.toMyAnswer()
        })
        if (role == Role.STUDENT && (respondent.directionName == null || respondent.course == null)) {
            incomplete.increment()
        }
        return result
    }

    private fun signature(role: Role, faculty: FacultyKey, matching: List<UserAffiliation>): Respondent {
        if (role == Role.TEACHER) return Respondent(role, null, null)
        val programs = matching.filter { it.hasProgramId() && it.programId > 0 }.map { it.programId }.distinct()
        val courses = matching.filter { it.hasCourse() && it.course > 0 }.map { it.course }.distinct()
        val direction = programs.singleOrNull()?.let { university.direction(faculty, it) }
        return Respondent(role, courses.singleOrNull(), direction)
    }

    @Transactional(readOnly = true)
    fun approved(author: UUID, id: UUID, page: Int, size: Int): PageResponse<ApprovedAnswer> {
        val pageable = pageRequest(page, size, Sort.Direction.ASC)
        if (!questions.existsByIdAndAuthorId(id, author)) throw ApiFailure.QUESTION_NOT_FOUND.exception()
        return answers.findByQuestionIdAndStatus(id, AnswerStatus.APPROVED, pageable)
            .map { it.toApprovedAnswer() }.toResponse()
    }
}
