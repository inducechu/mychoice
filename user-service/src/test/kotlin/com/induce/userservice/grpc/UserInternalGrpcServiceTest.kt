package com.induce.userservice.grpc

import com.induce.userservice.dto.AffiliationResponse
import com.induce.userservice.exception.UserNotFoundException
import com.induce.userservice.service.AffiliationService
import io.grpc.Status
import io.grpc.stub.StreamObserver
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.ArgumentCaptor
import org.mockito.Mock
import org.mockito.Mockito.inOrder
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.Mockito.verifyNoMoreInteractions
import org.mockito.Mockito.`when`
import org.mockito.junit.jupiter.MockitoExtension
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

@ExtendWith(MockitoExtension::class)
class UserInternalGrpcServiceTest {
    @Mock private lateinit var affiliations: AffiliationService
    @Mock private lateinit var observer: StreamObserver<GetUserAffiliationsResponse>
    private lateinit var service: UserInternalGrpcService
    private val id = UUID.fromString("12345678-9abc-4def-8123-456789abcdef")

    @BeforeEach
    fun setUp() {
        service = UserInternalGrpcService(affiliations)
    }

    @Test
    fun keepsEveryAffiliationSeparateAndOmitsUnknownFields() {
        `when`(affiliations.getMyAffiliations(id)).thenReturn(listOf(
            AffiliationResponse(1, 10, 20, 30, 2024, 2),
            AffiliationResponse(2, 10, 20, 31, null, null),
            AffiliationResponse(3, 11, 22, null, null, null),
            AffiliationResponse(4, 12, null, null, null, null)
        ))

        call(id.toString().uppercase())

        val expected = GetUserAffiliationsResponse.newBuilder()
            .addAffiliations(UserAffiliation.newBuilder().setUniversityId(10).setFacultyId(20).setProgramId(30).setCourse(2))
            .addAffiliations(UserAffiliation.newBuilder().setUniversityId(10).setFacultyId(20).setProgramId(31))
            .addAffiliations(UserAffiliation.newBuilder().setUniversityId(11).setFacultyId(22))
            .addAffiliations(UserAffiliation.newBuilder().setUniversityId(12))
            .build()
        assertSuccess(expected)
        verify(affiliations).getMyAffiliations(id)
    }

    @Test
    fun nonPositiveCourseStaysAbsent() {
        `when`(affiliations.getMyAffiliations(id)).thenReturn(listOf(
            AffiliationResponse(1, 10, 20, null, 2026, 0),
            AffiliationResponse(2, 10, 21, null, 2027, -1)
        ))
        call()
        val response = ArgumentCaptor.forClass(GetUserAffiliationsResponse::class.java)
        verify(observer).onNext(response.capture())
        verify(observer).onCompleted()
        verifyNoMoreInteractions(observer)
        assertEquals(2, response.value.affiliationsCount)
        response.value.affiliationsList.forEach { assertFalse(it.hasCourse()) }
    }

    @Test
    fun existingProfileWithoutAffiliationsSucceeds() {
        `when`(affiliations.getMyAffiliations(id)).thenReturn(emptyList())
        call()
        assertSuccess(GetUserAffiliationsResponse.getDefaultInstance())
    }

    @Test
    fun missingProfileReturnsNotFoundWithoutExposingId() {
        `when`(affiliations.getMyAffiliations(id)).thenThrow(UserNotFoundException("User $id not found"))
        call()
        val status = assertError(Status.Code.NOT_FOUND)
        assertFalse(status.description.orEmpty().contains(id.toString()))
    }

    @Test
    fun shortenedUuidIsRejectedBeforeLookup() {
        call("1-2-3-4-5")
        assertError(Status.Code.INVALID_ARGUMENT)
        verifyNoInteractions(affiliations)
    }

    @Test
    fun omittedUuidIsRejectedBeforeLookup() {
        call("")
        assertError(Status.Code.INVALID_ARGUMENT)
        verifyNoInteractions(affiliations)
    }

    @Test
    fun lookupFailureDoesNotMasqueradeAsEmptyProfile() {
        `when`(affiliations.getMyAffiliations(id)).thenThrow(IllegalStateException("private details"))
        call()
        val status = assertError(Status.Code.INTERNAL)
        assertFalse(status.description.orEmpty().contains("private details"))
    }

    private fun call(userId: String = id.toString()) {
        service.getUserAffiliations(GetUserAffiliationsRequest.newBuilder().setUserId(userId).build(), observer)
    }

    private fun assertSuccess(expected: GetUserAffiliationsResponse) {
        val order = inOrder(observer)
        order.verify(observer).onNext(expected)
        order.verify(observer).onCompleted()
        verifyNoMoreInteractions(observer)
    }

    private fun assertError(code: Status.Code): Status {
        val error = ArgumentCaptor.forClass(Throwable::class.java)
        verify(observer).onError(error.capture())
        verifyNoMoreInteractions(observer)
        return Status.fromThrowable(error.value).also { assertEquals(code, it.code) }
    }
}
