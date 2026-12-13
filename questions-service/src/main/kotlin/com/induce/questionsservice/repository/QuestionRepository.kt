package com.induce.questionsservice.repository

import com.induce.questionsservice.model.Question
import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface QuestionRepository : JpaRepository<Question, UUID> {
    fun findByIdAndAuthorId(id: UUID, authorId: UUID): Question?

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select q from Question q where q.id = :id")
    fun findByIdForUpdate(@Param("id") id: UUID): Question?

    @Query(nativeQuery = true, value = """
        SELECT count(*) FROM answers WHERE question_id = :id AND status = 'APPROVED'
    """)
    fun approvedAnswerCount(@Param("id") id: UUID): Long
}
