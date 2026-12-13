package com.induce.moderationservice.repository

import com.induce.moderationservice.dto.kafka.IncomingRequest
import com.induce.moderationservice.model.ModerationRequest
import jakarta.persistence.LockModeType
import java.util.UUID
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface ModerationRepository :
    JpaRepository<ModerationRequest, UUID>,
    JpaSpecificationExecutor<ModerationRequest> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from ModerationRequest r where r.id = :id")
    fun findByIdForUpdate(@Param("id") id: UUID): ModerationRequest?

    fun existsByIdAndEventIdAndEventHash(id: UUID, eventId: UUID, eventHash: ByteArray): Boolean

    @Query("""
        select count(r) > 0 from ModerationRequest r
        where r.id = :previous and r.contentId = :contentId and r.body = :text
          and r.contentType = QUESTION and r.status = APPROVED and r.sourceService = 'questions-service'
    """)
    fun matchesApproval(
        @Param("previous") previous: UUID,
        @Param("contentId") contentId: UUID,
        @Param("text") text: String
    ): Boolean

    // Multiple unique indexes can conflict. The service verifies the original event on a zero count.
    @Modifying
    @Query(nativeQuery = true, value = """
        INSERT INTO moderation_requests (
            id, event_id, event_hash, source_service, content_type, content_id,
            task_kind, previous_request_id, body, context
        ) VALUES (
            :#{#item.id}, :#{#item.eventId}, :hash, 'questions-service',
            :#{#item.contentType.name()}, :#{#item.contentId}, :#{#item.taskKind.name()},
            :#{#item.previousRequestId}, :#{#item.text}, :#{#item.context}
        ) ON CONFLICT DO NOTHING
    """)
    fun insertIfAbsent(@Param("item") item: IncomingRequest, @Param("hash") hash: ByteArray): Int
}
