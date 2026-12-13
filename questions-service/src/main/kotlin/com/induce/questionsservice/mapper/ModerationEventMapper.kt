package com.induce.questionsservice.mapper

import com.google.protobuf.Timestamp
import com.induce.common.outbox.model.OutboxEvent
import com.induce.events.ModerationCompleted
import com.induce.events.ModerationContentType.MODERATION_CONTENT_TYPE_QUESTION
import com.induce.events.ModerationDecision.MODERATION_DECISION_APPROVED
import com.induce.events.ModerationDecision.MODERATION_DECISION_REJECTED
import com.induce.events.ModerationRequested
import com.induce.events.ModerationTaskKind.MODERATION_TASK_KIND_CATEGORY_RESELECT
import com.induce.events.ModerationTaskKind.MODERATION_TASK_KIND_REVIEW
import com.induce.questionsservice.dto.kafka.QuestionDecision
import com.induce.questionsservice.kafka.REQUESTED
import com.induce.questionsservice.kafka.SOURCE
import com.induce.questionsservice.model.Question
import com.induce.questionsservice.model.enums.ReasonCode
import com.induce.questionsservice.model.enums.TaskKind
import com.induce.questionsservice.util.uuid
import com.induce.questionsservice.util.validText
import java.time.Instant
import java.util.UUID

internal fun Question.moderationRequested(time: Instant, previous: UUID? = null): OutboxEvent {
    check((previous != null) == (moderationKind == TaskKind.CATEGORY_RESELECT))
    val eventId = UUID.randomUUID()
    val kind = when (moderationKind) {
        TaskKind.REVIEW -> MODERATION_TASK_KIND_REVIEW
        TaskKind.CATEGORY_RESELECT -> MODERATION_TASK_KIND_CATEGORY_RESELECT
    }
    val event = ModerationRequested.newBuilder()
        .setEventId(eventId.toString())
        .setRequestId(moderationRequestId.toString())
        .setSourceService(SOURCE)
        .setContentType(MODERATION_CONTENT_TYPE_QUESTION)
        .setContentId(id.toString())
        .setTaskKind(kind)
        .setOccurredAt(Timestamp.newBuilder().setSeconds(time.epochSecond).setNanos(time.nano))
        .setText(body)
    previous?.let { event.setPreviousRequestId(it.toString()) }
    return OutboxEvent(eventId, "$SOURCE:QUESTION", id, "ModerationRequested", REQUESTED, event.build().toByteArray())
}

internal fun ModerationCompleted.validated(key: String?): QuestionDecision {
    require(sourceService == SOURCE && contentType == MODERATION_CONTENT_TYPE_QUESTION)
    require(hasOccurredAt() && occurredAt.seconds in -62135596800L..253402300799L && occurredAt.nanos in 0..999999999)
    uuid(eventId)
    val question = uuid(contentId)
    val request = uuid(requestId)
    require(key == "$SOURCE:QUESTION:$question")
    val kind = when (taskKind) {
        MODERATION_TASK_KIND_REVIEW -> TaskKind.REVIEW
        MODERATION_TASK_KIND_CATEGORY_RESELECT -> TaskKind.CATEGORY_RESELECT
        else -> throw IllegalArgumentException("Invalid moderation task")
    }
    return when (decision) {
        MODERATION_DECISION_APPROVED -> {
            require(hasCategoryId() && categoryId > 0 && !hasReasonCode() && !hasComment())
            QuestionDecision(question, request, kind, categoryId = categoryId)
        }
        MODERATION_DECISION_REJECTED -> {
            require(kind == TaskKind.REVIEW && !hasCategoryId() && hasReasonCode())
            val reason = ReasonCode.valueOf(reasonCode.name.removePrefix("MODERATION_REASON_CODE_"))
            if (hasComment()) require(comment.validText(1, 1000))
            QuestionDecision(question, request, kind, rejection = reason, comment = comment.takeIf { hasComment() })
        }
        else -> throw IllegalArgumentException("Invalid moderation decision")
    }
}
