package com.induce.questionsservice.service

import com.induce.questionsservice.client.UserClient
import com.induce.questionsservice.dto.request.FeedFilter
import com.induce.questionsservice.dto.response.FacultyQuestion
import com.induce.questionsservice.dto.response.PageResponse
import com.induce.questionsservice.dto.response.toResponse
import com.induce.questionsservice.exception.ApiFailure
import com.induce.questionsservice.mapper.toFacultyQuestion
import com.induce.questionsservice.model.FacultyKey
import com.induce.questionsservice.model.enums.FeedSort
import com.induce.questionsservice.model.enums.QuestionStatus
import com.induce.questionsservice.repository.AnswerRepository
import com.induce.questionsservice.repository.QuestionRepository
import com.induce.questionsservice.specification.QuestionSpecification
import com.induce.questionsservice.util.pageRequest
import java.util.UUID
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionTemplate

@Service
class FacultyQuestionService(
    private val users: UserClient,
    private val questions: QuestionRepository,
    private val answers: AnswerRepository,
    private val transactions: TransactionTemplate
) {
    fun feed(userId: UUID, filter: FeedFilter): PageResponse<FacultyQuestion> {
        val order = if (filter.sort == FeedSort.NEWEST) Sort.Direction.DESC else Sort.Direction.ASC
        val pageable = pageRequest(filter.page, filter.size, order)
        val allowed = users.affiliations(userId).keys.filterTo(mutableSetOf()) {
            (filter.universityId == null || filter.universityId == it.universityId) &&
                (filter.facultyId == null || filter.facultyId == it.facultyId)
        }
        if (allowed.isEmpty()) return PageResponse(emptyList(), filter.page, filter.size, 0, 0)
        val spec = QuestionSpecification.feed(userId, allowed, filter.categoryId)
        return questions.findAll(spec, pageable).map { it.toFacultyQuestion() }.toResponse()
    }

    fun detail(userId: UUID, id: UUID): FacultyQuestion {
        val allowed = users.affiliations(userId)
        return checkNotNull(transactions.execute {
            val question = questions.findByIdAndStatus(id, QuestionStatus.OPEN)
                ?: throw ApiFailure.QUESTION_NOT_FOUND.exception()
            if (FacultyKey(question.universityId, question.facultyId) !in allowed) {
                throw ApiFailure.QUESTION_NOT_FOUND.exception()
            }
            question.toFacultyQuestion(answers.findByQuestionIdAndAuthorId(id, userId))
        })
    }
}
