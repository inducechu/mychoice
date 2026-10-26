package com.induce.universityservice.service

import com.induce.universityservice.dto.CreateDirectionRequest
import com.induce.universityservice.dto.CreateProgramRequest
import com.induce.universityservice.dto.DirectionResponse
import com.induce.universityservice.dto.FacultyShortResponse
import com.induce.universityservice.dto.ProgramResponse
import com.induce.universityservice.exception.EntityAlreadyExistsException
import com.induce.universityservice.exception.InvalidRequestException
import com.induce.universityservice.mapper.toResponse
import com.induce.universityservice.model.Degree
import com.induce.universityservice.model.Direction
import com.induce.universityservice.model.Program
import com.induce.universityservice.repository.DirectionRepository
import com.induce.universityservice.repository.FacultyRepository
import com.induce.universityservice.repository.ProgramRepository
import com.induce.universityservice.repository.StudyFieldRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true)
class ProgramService(
    private val programRepository: ProgramRepository,
    private val facultyRepository: FacultyRepository,
    private val directionRepository: DirectionRepository,
    private val studyFieldRepository: StudyFieldRepository
) {

    fun getProgram(id: Long): ProgramResponse {
        val program = programRepository.findDetailedById(id)
            ?: throw RuntimeException("Program not found")

        return ProgramResponse(
            id = program.id!!,
            name = program.name,
            description = program.description,
            degree = program.degree,
            direction = program.direction.toResponse(),
            faculty = FacultyShortResponse(
                program.faculty.id!!,
                program.faculty.name,
            )
        )
    }

    @Transactional
    fun createProgram(
        facultyId: Long,
        request: CreateProgramRequest
    ): ProgramResponse {

        val faculty = facultyRepository.findById(facultyId)
            .orElseThrow { RuntimeException("Faculty not found") }

        val direction = directionRepository.findByCode(request.directionCode)
            ?: throw RuntimeException("Direction not found")

        val expected = Degree.fromDirectionCode(direction.code)
        if (expected != null && expected != request.degree) {
            throw InvalidRequestException(
                "Направление ${direction.code} это $expected, а не ${request.degree}"
            )
        }

        val program = Program(
            direction = direction,
            name = request.name,
            description = request.description,
            degree = request.degree,
            faculty = faculty
        )

        val saved = programRepository.save(program)

        return ProgramResponse(
            id = saved.id!!,
            name = saved.name,
            description = saved.description,
            degree = saved.degree,
            direction = saved.direction.toResponse(),
            faculty = FacultyShortResponse(
                saved.faculty.id!!,
                saved.faculty.name,
            )
        )
    }

    @Transactional
    fun createDirection(request: CreateDirectionRequest): DirectionResponse {
        if (directionRepository.findByCode(request.code) != null) {
            throw EntityAlreadyExistsException("Direction with code ${request.code} already exists")
        }

        val direction = Direction(
            code = request.code,
            name = request.name,
            field = studyFieldRepository.findByCode(request.code.take(2) + ".00.00")
        )

        return directionRepository.save(direction).toResponse()
    }
}
