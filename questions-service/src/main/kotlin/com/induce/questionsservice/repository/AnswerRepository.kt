package com.induce.questionsservice.repository

import com.induce.questionsservice.model.Answer
import com.induce.questionsservice.model.enums.AnswerStatus
import jakarta.persistence.LockModeType
import java.util.UUID
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface AnswerRepository : JpaRepository<Answer, UUID> {
    fun findByQuestionIdAndAuthorId(questionId: UUID, authorId: UUID): Answer?
    fun existsByQuestionIdAndAuthorId(questionId: UUID, authorId: UUID): Boolean
    fun countByQuestionIdAndStatus(questionId: UUID, status: AnswerStatus): Long
    fun findByQuestionIdAndStatus(questionId: UUID, status: AnswerStatus, pageable: Pageable): Page<Answer>

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Answer a where a.id = :id")
    fun findByIdForUpdate(@Param("id") id: UUID): Answer?

    @Query("""
        select a.questionId as questionId, count(a) as total from Answer a
        where a.questionId in :ids and a.status = APPROVED group by a.questionId
    """)
    fun approvedCounts(@Param("ids") ids: Collection<UUID>): List<ApprovedAnswerCount>

    @Query("select x from Answer x where x.authorId = :author and (:status is null or x.status = :status)")
    fun history(
        @Param("author") author: UUID,
        @Param("status") status: AnswerStatus?,
        pageable: Pageable
    ): Page<Answer>
}
