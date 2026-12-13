package com.induce.questionsservice.repository

import com.induce.questionsservice.model.Question
import com.induce.questionsservice.model.enums.QuestionStatus
import jakarta.persistence.LockModeType
import java.util.UUID
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface QuestionRepository : JpaRepository<Question, UUID>, JpaSpecificationExecutor<Question> {
    fun existsByIdAndAuthorId(id: UUID, authorId: UUID): Boolean
    fun findByIdAndStatus(id: UUID, status: QuestionStatus): Question?
    fun findByIdAndAuthorId(id: UUID, authorId: UUID): Question?

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select q from Question q where q.id = :id")
    fun findByIdForUpdate(@Param("id") id: UUID): Question?
}
