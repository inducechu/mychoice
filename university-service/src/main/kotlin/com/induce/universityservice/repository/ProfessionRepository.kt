package com.induce.universityservice.repository

import com.induce.universityservice.model.Profession
import org.springframework.data.jpa.repository.JpaRepository

interface ProfessionRepository : JpaRepository<Profession, Long> {
    fun findByNameIgnoreCase(name: String): Profession?
}
