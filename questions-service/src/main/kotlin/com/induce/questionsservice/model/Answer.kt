package com.induce.questionsservice.model

import com.induce.common.model.Role
import com.induce.questionsservice.model.enums.AnswerStatus
import com.induce.questionsservice.model.enums.ReasonCode
import jakarta.persistence.*
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID

@Entity
@Table(name = "answers")
class Answer(
    @Column(nullable = false, updatable = false)
    val questionId: UUID,
    @Column(nullable = false, updatable = false)
    val authorId: UUID,
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    val authorRole: Role,
    @Column(updatable = false)
    val course: Int?,
    @Column(updatable = false)
    val directionName: String?,
    @Column(nullable = false, updatable = false, columnDefinition = "text")
    val body: String
) {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    lateinit var id: UUID
        protected set

    @Column(nullable = false, updatable = false)
    val createdAt: Instant = Instant.now().truncatedTo(ChronoUnit.MICROS)

    @Column(nullable = false, updatable = false)
    val moderationRequestId: UUID = UUID.randomUUID()

    @Enumerated(EnumType.STRING)
    var status = AnswerStatus.PENDING
        protected set

    @Enumerated(EnumType.STRING)
    var rejectionReason: ReasonCode? = null
        protected set

    var rejectionComment: String? = null
        protected set

    fun complete(reason: ReasonCode?, comment: String?) {
        check(status == AnswerStatus.PENDING)
        check(reason != null || comment == null)
        rejectionReason = reason
        rejectionComment = comment
        status = if (reason == null) AnswerStatus.APPROVED else AnswerStatus.REJECTED
    }
}
