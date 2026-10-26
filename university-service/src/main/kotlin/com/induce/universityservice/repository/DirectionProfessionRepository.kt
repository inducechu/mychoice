package com.induce.universityservice.repository

import com.induce.universityservice.model.DirectionProfession
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query

interface DirectionProfessionRepository : JpaRepository<DirectionProfession, Long> {

    @Query("SELECT dp FROM DirectionProfession dp JOIN FETCH dp.profession WHERE dp.direction.id = :directionId")
    fun findWithProfessionByDirectionId(directionId: Long): List<DirectionProfession>

    fun findByDirectionIdAndProfessionId(directionId: Long, professionId: Long): DirectionProfession?
}
