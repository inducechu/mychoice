package com.induce.questionsservice.client

import com.induce.questionsservice.exception.ApiFailure
import com.induce.questionsservice.model.FacultyKey
import com.induce.universityservice.grpc.AffiliationCheckResult
import com.induce.universityservice.grpc.GetProgramDirectionRequest
import com.induce.universityservice.grpc.UniversityInternalServiceGrpc.UniversityInternalServiceBlockingStub
import com.induce.universityservice.grpc.ValidateAffiliationRequest
import io.grpc.StatusRuntimeException
import java.util.concurrent.TimeUnit
import org.springframework.stereotype.Component

@Component
class UniversityClient(private val university: UniversityInternalServiceBlockingStub) {
    fun checkFaculty(universityId: Long, facultyId: Long) {
        val request = ValidateAffiliationRequest.newBuilder()
            .setUniversityId(universityId).setFacultyId(facultyId).build()
        val result = try {
            university.withDeadlineAfter(2, TimeUnit.SECONDS).validateAffiliation(request).result
        } catch (_: StatusRuntimeException) {
            throw ApiFailure.CATALOG_UNAVAILABLE.exception()
        }
        when (result) {
            AffiliationCheckResult.OK -> return
            AffiliationCheckResult.UNIVERSITY_NOT_FOUND,
            AffiliationCheckResult.FACULTY_NOT_FOUND,
            AffiliationCheckResult.FACULTY_NOT_IN_UNIVERSITY -> throw ApiFailure.INVALID_FACULTY.exception()
            else -> throw ApiFailure.CATALOG_UNAVAILABLE.exception()
        }
    }

    fun direction(faculty: FacultyKey, programId: Long): String? {
        val request = GetProgramDirectionRequest.newBuilder()
            .setUniversityId(faculty.universityId)
            .setFacultyId(faculty.facultyId)
            .setProgramId(programId)
            .build()
        return try {
            university.withDeadlineAfter(2, TimeUnit.SECONDS).getProgramDirection(request)
                .directionName.trim().takeIf { it.isNotEmpty() && it.codePointCount(0, it.length) <= 255 }
        } catch (_: StatusRuntimeException) {
            // Access was already established through user-service. A missing label is optional.
            null
        }
    }
}
