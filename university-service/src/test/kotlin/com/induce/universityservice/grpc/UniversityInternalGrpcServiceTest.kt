package com.induce.universityservice.grpc

import com.induce.universityservice.repository.FacultyRepository
import com.induce.universityservice.repository.ProgramRepository
import com.induce.universityservice.repository.UniversityRepository
import io.grpc.Status
import io.grpc.stub.StreamObserver
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.mockito.ArgumentCaptor
import org.mockito.Mock
import org.mockito.Mockito.inOrder
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.Mockito.verifyNoMoreInteractions
import org.mockito.Mockito.`when`
import org.mockito.junit.jupiter.MockitoExtension
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

@ExtendWith(MockitoExtension::class)
class UniversityInternalGrpcServiceTest {
    @Mock private lateinit var universities: UniversityRepository
    @Mock private lateinit var faculties: FacultyRepository
    @Mock private lateinit var programs: ProgramRepository
    @Mock private lateinit var observer: StreamObserver<GetProgramDirectionResponse>
    @Mock private lateinit var validation: StreamObserver<ValidateAffiliationResponse>
    private lateinit var service: UniversityInternalGrpcService

    @BeforeEach
    fun setUp() {
        service = UniversityInternalGrpcService(universities, faculties, programs)
    }

    @Test
    fun returnsDirectionForExactUniversityFacultyAndProgram() {
        val name = "Прикладная математика и информатика"
        `when`(programs.findDirectionName(1, 8, 37)).thenReturn(name)
        call(1, 8, 37)

        val order = inOrder(observer)
        order.verify(observer).onNext(GetProgramDirectionResponse.newBuilder().setDirectionName(name).build())
        order.verify(observer).onCompleted()
        verify(programs).findDirectionName(1, 8, 37)
        verifyNoMoreInteractions(programs, observer)
        verifyNoInteractions(universities, faculties)
    }

    @ParameterizedTest
    @CsvSource("0,8,37", "-1,8,37", "1,0,37", "1,-1,37", "1,8,0", "1,8,-1")
    fun rejectsNonPositiveIdsBeforeLookup(university: Long, faculty: Long, program: Long) {
        call(university, faculty, program)
        assertError(Status.Code.INVALID_ARGUMENT)
        verifyNoInteractions(universities, faculties, programs)
    }

    @Test
    fun noMatchingProgramReturnsNotFound() {
        `when`(programs.findDirectionName(1, 9, 37)).thenReturn(null)
        call(1, 9, 37)
        assertError(Status.Code.NOT_FOUND)
        verify(programs).findDirectionName(1, 9, 37)
        verifyNoMoreInteractions(programs)
    }

    @Test
    fun technicalFailureDoesNotReturnNotFoundOrExposeDatabaseDetails() {
        `when`(programs.findDirectionName(1, 8, 37)).thenThrow(IllegalStateException("private details"))
        call(1, 8, 37)
        val status = assertError(Status.Code.INTERNAL)
        assertFalse(status.description.orEmpty().contains("private details"))
    }

    @Test
    fun validateAffiliationStillReturnsItsOriginalEnumForMismatchedFaculty() {
        `when`(universities.existsById(1L)).thenReturn(true)
        `when`(faculties.existsById(8L)).thenReturn(true)
        `when`(faculties.existsByIdAndUniversityId(8, 1)).thenReturn(false)
        val request = ValidateAffiliationRequest.newBuilder().setUniversityId(1).setFacultyId(8).build()
        service.validateAffiliation(request, validation)

        val response = ValidateAffiliationResponse.newBuilder()
            .setResult(AffiliationCheckResult.FACULTY_NOT_IN_UNIVERSITY)
            .build()
        verify(validation).onNext(response)
        verify(validation).onCompleted()
        verifyNoMoreInteractions(validation)
        verifyNoInteractions(programs)
    }

    private fun call(university: Long, faculty: Long, program: Long) {
        val request = GetProgramDirectionRequest.newBuilder()
            .setUniversityId(university).setFacultyId(faculty).setProgramId(program).build()
        service.getProgramDirection(request, observer)
    }

    private fun assertError(code: Status.Code): Status {
        val error = ArgumentCaptor.forClass(Throwable::class.java)
        verify(observer).onError(error.capture())
        verifyNoMoreInteractions(observer)
        return Status.fromThrowable(error.value).also { assertEquals(code, it.code) }
    }
}
