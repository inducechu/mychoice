package com.induce.universityservice.grpc

import com.induce.universityservice.repository.FacultyRepository
import com.induce.universityservice.repository.ProgramRepository
import com.induce.universityservice.repository.UniversityRepository
import io.grpc.Status
import io.grpc.stub.StreamObserver
import org.slf4j.LoggerFactory
import org.springframework.grpc.server.service.GrpcService

@GrpcService
class UniversityInternalGrpcService(
    private val universityRepository: UniversityRepository,
    private val facultyRepository: FacultyRepository,
    private val programRepository: ProgramRepository,
) : UniversityInternalServiceGrpc.UniversityInternalServiceImplBase() {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun getProgramDirection(
        request: GetProgramDirectionRequest,
        responseObserver: StreamObserver<GetProgramDirectionResponse>
    ) {
        if (request.universityId <= 0 || request.facultyId <= 0 || request.programId <= 0) {
            return responseObserver.onError(
                Status.INVALID_ARGUMENT
                    .withDescription("university_id, faculty_id and program_id must be positive")
                    .asRuntimeException()
            )
        }

        val name = try {
            programRepository.findDirectionName(request.universityId, request.facultyId, request.programId)
        } catch (e: Exception) {
            log.error("Failed to load program direction", e)
            return responseObserver.onError(
                Status.INTERNAL.withDescription("Could not load program direction").asRuntimeException()
            )
        }
        if (name == null) {
            return responseObserver.onError(
                Status.NOT_FOUND.withDescription("Program not found in this university and faculty").asRuntimeException()
            )
        }

        val response = GetProgramDirectionResponse.newBuilder()
            .setDirectionName(name)
            .build()
        responseObserver.onNext(response)
        responseObserver.onCompleted()
    }

    override fun validateAffiliation(
        request: ValidateAffiliationRequest,
        responseObserver: StreamObserver<ValidateAffiliationResponse>
    ) {
        val response = ValidateAffiliationResponse.newBuilder()
            .setResult(check(request))
            .build()
        responseObserver.onNext(response)
        responseObserver.onCompleted()
    }

    private fun check(request: ValidateAffiliationRequest): AffiliationCheckResult {
        if (!universityRepository.existsById(request.universityId)) {
            return AffiliationCheckResult.UNIVERSITY_NOT_FOUND
        }
        if (request.hasFacultyId()) {
            if (!facultyRepository.existsById(request.facultyId)) {
                return AffiliationCheckResult.FACULTY_NOT_FOUND
            }
            if (!facultyRepository.existsByIdAndUniversityId(request.facultyId, request.universityId)) {
                return AffiliationCheckResult.FACULTY_NOT_IN_UNIVERSITY
            }
        }
        if (request.hasProgramId()) {
            if (!programRepository.existsById(request.programId)) {
                return AffiliationCheckResult.PROGRAM_NOT_FOUND
            }
            if (!programRepository.existsByIdAndFacultyId(request.programId, request.facultyId)) {
                return AffiliationCheckResult.PROGRAM_NOT_IN_FACULTY
            }
        }
        return AffiliationCheckResult.OK
    }
}
