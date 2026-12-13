package com.induce.userservice.grpc

import com.induce.userservice.dto.AffiliationResponse
import com.induce.userservice.exception.UserNotFoundException
import com.induce.userservice.service.AffiliationService
import io.grpc.Status
import io.grpc.stub.StreamObserver
import org.slf4j.LoggerFactory
import org.springframework.grpc.server.service.GrpcService
import java.util.UUID

@GrpcService
class UserInternalGrpcService(
    private val affiliationService: AffiliationService,
) : UserInternalServiceGrpc.UserInternalServiceImplBase() {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun getUserAffiliations(
        request: GetUserAffiliationsRequest,
        responseObserver: StreamObserver<GetUserAffiliationsResponse>
    ) {
        val userId = parseExternalId(request.userId)
            ?: return responseObserver.onError(
                Status.INVALID_ARGUMENT.withDescription("user_id must be a UUID").asRuntimeException()
            )

        val affiliations = try {
            affiliationService.getMyAffiliations(userId)
        } catch (_: UserNotFoundException) {
            return responseObserver.onError(
                Status.NOT_FOUND.withDescription("User profile not found").asRuntimeException()
            )
        } catch (e: Exception) {
            log.error("Failed to load user affiliations", e)
            return responseObserver.onError(
                Status.INTERNAL.withDescription("Could not load affiliations").asRuntimeException()
            )
        }

        val response = GetUserAffiliationsResponse.newBuilder()
            .addAllAffiliations(affiliations.map { it.toGrpc() })
            .build()
        responseObserver.onNext(response)
        responseObserver.onCompleted()
    }

    // UUID.fromString also accepts abbreviated groups such as "1-2-3-4-5".
    private fun parseExternalId(value: String): UUID? = try {
        UUID.fromString(value).takeIf { it.toString().equals(value, ignoreCase = true) }
    } catch (_: IllegalArgumentException) {
        null
    }

    private fun AffiliationResponse.toGrpc(): UserAffiliation {
        val builder = UserAffiliation.newBuilder().setUniversityId(universityId)
        facultyId?.let { builder.setFacultyId(it) }
        programId?.let { builder.setProgramId(it) }
        // Before the first September of enrollment the existing mapper can return zero.
        course?.takeIf { it > 0 }?.let { builder.setCourse(it) }
        return builder.build()
    }
}
