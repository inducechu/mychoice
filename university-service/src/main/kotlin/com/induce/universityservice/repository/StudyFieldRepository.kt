package com.induce.universityservice.repository

import com.induce.universityservice.model.StudyField
import org.springframework.data.jpa.repository.JpaRepository

interface StudyFieldRepository : JpaRepository<StudyField, Long> {
    fun findByCode(code: String): StudyField?
}
