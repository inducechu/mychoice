package com.induce.moderationservice.model

import com.induce.moderationservice.model.enums.ContentType
import com.induce.moderationservice.model.enums.ReasonCode
import com.induce.moderationservice.model.enums.RequestStatus
import com.induce.moderationservice.model.enums.TaskKind
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID
import org.hibernate.annotations.Generated
import org.hibernate.generator.EventType

@Entity
@Table(name = "moderation_requests")
class ModerationRequest(
    @Id
    val id: UUID,

    @Column(nullable = false, updatable = false)
    val contentId: UUID,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 16)
    val contentType: ContentType,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 32)
    val taskKind: TaskKind,

    @Column(nullable = false, updatable = false, columnDefinition = "text")
    val body: String,

    @Column(nullable = false, updatable = false)
    val createdAt: Instant,

    @Column(nullable = false, updatable = false, length = 48)
    val sourceService: String,

    @Column(updatable = false, columnDefinition = "text")
    val context: String? = null,

    @Column(updatable = false)
    val previousRequestId: UUID? = null,

    // V1 rows predate the Kafka identity columns.
    @Column(updatable = false)
    val eventId: UUID? = null,

    @Column(updatable = false)
    val eventHash: ByteArray? = null,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    var status: RequestStatus = RequestStatus.PENDING,

    var categoryId: Long? = null,

    @Enumerated(EnumType.STRING)
    @Column(length = 32)
    var reasonCode: ReasonCode? = null,

    @Column(length = 1000)
    var comment: String? = null,

    var moderatorId: UUID? = null,

    @Generated(event = [EventType.UPDATE], sql = "clock_timestamp()")
    var decidedAt: Instant? = null
)
