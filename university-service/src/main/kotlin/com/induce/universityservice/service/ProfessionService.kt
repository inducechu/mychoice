package com.induce.universityservice.service

import com.induce.universityservice.dto.AddDirectionProfessionRequest
import com.induce.universityservice.dto.ProfessionResponse
import com.induce.universityservice.mapper.toResponse
import com.induce.universityservice.model.DirectionProfession
import com.induce.universityservice.model.Profession
import com.induce.universityservice.repository.DirectionProfessionRepository
import com.induce.universityservice.repository.DirectionRepository
import com.induce.universityservice.repository.ProfessionRepository
import com.induce.universityservice.repository.ProgramRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

@Service
@Transactional(readOnly = true)
class ProfessionService(
    private val professionRepository: ProfessionRepository,
    private val directionProfessionRepository: DirectionProfessionRepository,
    private val directionRepository: DirectionRepository,
    private val programRepository: ProgramRepository
) {

    fun getByProgram(programId: Long): List<ProfessionResponse> {
        val program = programRepository.findById(programId)
            .orElseThrow { NoSuchElementException("Program $programId not found") }

        return directionProfessionRepository.findWithProfessionByDirectionId(program.direction.id!!)
            .sortedWith(compareBy({ it.relevance.ordinal }, { it.profession.name }))
            .map { it.toResponse() }
    }

    @Transactional
    fun addToDirection(directionId: Long, request: AddDirectionProfessionRequest): ProfessionResponse {
        val direction = directionRepository.findById(directionId)
            .orElseThrow { NoSuchElementException("Direction $directionId not found") }

        val name = request.name.trim()
        val profession = professionRepository.findByNameIgnoreCase(name)
            ?.apply { request.description?.let { description = it } }
            ?: professionRepository.save(Profession(name = name, description = request.description))

        val link = directionProfessionRepository.findByDirectionIdAndProfessionId(direction.id!!, profession.id!!)
            ?.apply {
                relevance = request.relevance
                updatedAt = Instant.now()
            }
            ?: directionProfessionRepository.save(
                DirectionProfession(direction = direction, profession = profession, relevance = request.relevance)
            )

        return link.toResponse()
    }
}
