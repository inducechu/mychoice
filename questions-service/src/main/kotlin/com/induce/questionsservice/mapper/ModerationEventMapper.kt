package com.induce.questionsservice.mapper

import com.google.protobuf.Timestamp
import com.induce.common.outbox.model.OutboxEvent
import com.induce.events.ModerationCompleted
import com.induce.events.ModerationContentType.MODERATION_CONTENT_TYPE_ANSWER
import com.induce.events.ModerationContentType.MODERATION_CONTENT_TYPE_QUESTION
import com.induce.events.ModerationDecision.MODERATION_DECISION_APPROVED
import com.induce.events.ModerationDecision.MODERATION_DECISION_REJECTED
import com.induce.events.ModerationRequested
import com.induce.events.ModerationTaskKind.MODERATION_TASK_KIND_CATEGORY_RESELECT
import com.induce.events.ModerationTaskKind.MODERATION_TASK_KIND_REVIEW
import com.induce.questionsservice.dto.kafka.AnswerDecision
import com.induce.questionsservice.dto.kafka.QuestionDecision
import com.induce.questionsservice.kafka.REQUESTED
import com.induce.questionsservice.kafka.SOURCE
import com.induce.questionsservice.model.Answer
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

internal fun Answer.moderationRequested(questionText: String): OutboxEvent {
    val eventId = UUID.randomUUID()
    val event = ModerationRequested.newBuilder()
        .setEventId(eventId.toString())
        .setRequestId(moderationRequestId.toString())
        .setSourceService(SOURCE)
        .setContentType(MODERATION_CONTENT_TYPE_ANSWER)
        .setContentId(id.toString())
        .setTaskKind(MODERATION_TASK_KIND_REVIEW)
        .setOccurredAt(Timestamp.newBuilder().setSeconds(createdAt.epochSecond).setNanos(createdAt.nano))
        .setText(body)
        .setContext(questionText)
        .build()
    return OutboxEvent(eventId, "$SOURCE:ANSWER", id, "ModerationRequested", REQUESTED, event.toByteArray())
}

private fun ModerationCompleted.checkedId(key: String?, type: String): UUID {
    require(sourceService == SOURCE)
    require(hasOccurredAt() && occurredAt.seconds in -62135596800L..253402300799L && occurredAt.nanos in 0..999999999)
    uuid(eventId)
    val id = uuid(contentId)
    require(key == "$SOURCE:$type:$id")
    return id
}

private fun ModerationCompleted.rejectionReason(): ReasonCode {
    require(!hasCategoryId() && hasReasonCode())
    if (hasComment()) require(comment.validText(1, 1000))
    return ReasonCode.valueOf(reasonCode.name.removePrefix("MODERATION_REASON_CODE_"))
}

internal fun ModerationCompleted.validatedAnswer(key: String?): AnswerDecision {
    require(contentType == MODERATION_CONTENT_TYPE_ANSWER && taskKind == MODERATION_TASK_KIND_REVIEW)
    val id = checkedId(key, "ANSWER")
    val request = uuid(requestId)
    return when (decision) {
        MODERATION_DECISION_APPROVED -> {
            require(!hasCategoryId() && !hasReasonCode() && !hasComment())
            AnswerDecision(id, request)
        }
        MODERATION_DECISION_REJECTED -> AnswerDecision(id, request, rejectionReason(), comment.takeIf { hasComment() })
        else -> throw IllegalArgumentException("Invalid moderation decision")
    }
}

internal fun ModerationCompleted.validated(key: String?): QuestionDecision {
    require(contentType == MODERATION_CONTENT_TYPE_QUESTION)
    val question = checkedId(key, "QUESTION")
    val request = uuid(requestId)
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
            require(kind == TaskKind.REVIEW)
            val reason = rejectionReason()
            QuestionDecision(question, request, kind, rejection = reason, comment = comment.takeIf { hasComment() })
        }
        else -> throw IllegalArgumentException("Invalid moderation decision")
    }
}
