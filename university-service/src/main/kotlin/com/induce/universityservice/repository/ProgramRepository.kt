package com.induce.universityservice.repository

import com.induce.universityservice.model.Program
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query

interface ProgramRepository : JpaRepository<Program, Long> {

    @Query("""
        SELECT p FROM Program p
        JOIN FETCH p.direction d
        LEFT JOIN FETCH d.field
        WHERE p.faculty.id = :facultyId
    """)
    fun findWithDirectionByFacultyId(facultyId: Long): List<Program>

    @Query("SELECT p FROM Program p JOIN FETCH p.direction d LEFT JOIN FETCH d.field JOIN FETCH p.faculty WHERE p.id = :id")
    fun findDetailedById(id: Long): Program?

    @Query("""
        SELECT p.direction.name
        FROM Program p
        JOIN p.faculty f
        WHERE p.id = :programId AND f.id = :facultyId AND f.university.id = :universityId
    """)
    fun findDirectionName(universityId: Long, facultyId: Long, programId: Long): String?

    fun existsByIdAndFacultyId(id: Long, facultyId: Long): Boolean
}
