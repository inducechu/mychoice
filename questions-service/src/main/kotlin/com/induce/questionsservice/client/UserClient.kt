package com.induce.questionsservice.client

import com.induce.questionsservice.exception.ApiFailure
import com.induce.questionsservice.model.FacultyKey
import com.induce.userservice.grpc.GetUserAffiliationsRequest
import com.induce.userservice.grpc.UserAffiliation
import com.induce.userservice.grpc.UserInternalServiceGrpc.UserInternalServiceBlockingStub
import io.grpc.StatusRuntimeException
import java.util.UUID
import java.util.concurrent.TimeUnit
import org.springframework.stereotype.Component

@Component
class UserClient(private val users: UserInternalServiceBlockingStub) {
    fun affiliations(userId: UUID): Map<FacultyKey, List<UserAffiliation>> {
        val request = GetUserAffiliationsRequest.newBuilder().setUserId(userId.toString()).build()
        val result = try {
            users.withDeadlineAfter(2, TimeUnit.SECONDS).getUserAffiliations(request)
        } catch (_: StatusRuntimeException) {
            throw ApiFailure.AFFILIATIONS_UNAVAILABLE.exception()
        }
        return result.affiliationsList
            .filter { it.universityId > 0 && it.hasFacultyId() && it.facultyId > 0 }
            .groupBy { FacultyKey(it.universityId, it.facultyId) }
    }
}
