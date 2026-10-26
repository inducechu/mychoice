package com.induce.universityservice.repository

import com.induce.universityservice.model.Direction
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository

interface DirectionRepository : JpaRepository<Direction, Long> {

    @EntityGraph(attributePaths = ["field"])
    fun findByCode(code: String): Direction?
}
