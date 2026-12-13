package com.induce.questionsservice.model

import com.induce.questionsservice.model.enums.QuestionStatus
import com.induce.questionsservice.model.enums.ReasonCode
import com.induce.questionsservice.model.enums.TaskKind
import jakarta.persistence.*
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "questions")
class Question(
    @Column(nullable = false, updatable = false)
    val authorId: UUID,
    @Column(nullable = false, updatable = false)
    val universityId: Long,
    @Column(nullable = false, updatable = false)
    val facultyId: Long,
    @Column(nullable = false, updatable = false, columnDefinition = "text")
    val body: String,
    @Column(nullable = false, updatable = false)
    val createdAt: Instant
) {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    lateinit var id: UUID
        protected set

    @Enumerated(EnumType.STRING)
    var status = QuestionStatus.PENDING
        protected set

    @Enumerated(EnumType.STRING)
    var moderationKind = TaskKind.REVIEW
        protected set

    var moderationRequestId: UUID = UUID.randomUUID()
        protected set

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    var category: QuestionCategory? = null
        protected set

    @Enumerated(EnumType.STRING)
    var rejectionReason: ReasonCode? = null
        protected set

    var rejectionComment: String? = null
        protected set

    var closedAt: Instant? = null
        protected set

    fun close(at: Instant) {
        check(status == QuestionStatus.OPEN)
        closedAt = maxOf(createdAt, at)
        status = QuestionStatus.CLOSED
    }

    fun open(selected: QuestionCategory) {
        check(status == QuestionStatus.PENDING && selected.active)
        category = selected
        status = QuestionStatus.OPEN
    }

    fun reject(reason: ReasonCode, comment: String?) {
        check(status == QuestionStatus.PENDING && moderationKind == TaskKind.REVIEW)
        rejectionReason = reason
        rejectionComment = comment
        status = QuestionStatus.REJECTED
    }

    fun reselectCategory() {
        check(status == QuestionStatus.PENDING)
        moderationKind = TaskKind.CATEGORY_RESELECT
        moderationRequestId = UUID.randomUUID()
    }
}
