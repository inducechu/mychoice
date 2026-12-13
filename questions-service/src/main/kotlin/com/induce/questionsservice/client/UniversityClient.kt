package com.induce.questionsservice.client

import com.induce.questionsservice.exception.ApiFailure
import com.induce.universityservice.grpc.AffiliationCheckResult
import com.induce.universityservice.grpc.UniversityInternalServiceGrpc.UniversityInternalServiceBlockingStub
import com.induce.universityservice.grpc.ValidateAffiliationRequest
import io.grpc.StatusRuntimeException
import org.springframework.stereotype.Component
import java.util.concurrent.TimeUnit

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
}
