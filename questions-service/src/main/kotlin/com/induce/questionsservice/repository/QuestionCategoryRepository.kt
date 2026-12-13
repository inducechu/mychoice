package com.induce.questionsservice.repository

import com.induce.questionsservice.model.QuestionCategory
import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock

interface QuestionCategoryRepository : JpaRepository<QuestionCategory, Long> {
    fun findByActiveTrueOrderBySortOrderAscIdAsc(): List<QuestionCategory>

    @Lock(LockModeType.PESSIMISTIC_READ)
    fun findByIdAndActiveTrue(id: Long): QuestionCategory?
}
