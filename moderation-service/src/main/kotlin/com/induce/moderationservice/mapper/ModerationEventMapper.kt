package com.induce.moderationservice.mapper

import com.google.protobuf.Timestamp
import com.induce.common.outbox.model.OutboxEvent
import com.induce.events.ModerationCompleted
import com.induce.events.ModerationContentType
import com.induce.events.ModerationDecision
import com.induce.events.ModerationReasonCode
import com.induce.events.ModerationRequested
import com.induce.events.ModerationTaskKind
import com.induce.moderationservice.dto.kafka.IncomingRequest
import com.induce.moderationservice.dto.request.DecisionRequest
import com.induce.moderationservice.kafka.COMPLETED
import com.induce.moderationservice.kafka.SOURCE
import com.induce.moderationservice.model.ModerationRequest
import com.induce.moderationservice.model.enums.ContentType
import com.induce.moderationservice.model.enums.TaskKind
import com.induce.moderationservice.util.uuid
import com.induce.moderationservice.util.validText
import java.time.Instant
import java.util.UUID

internal fun ModerationRequested.validated(key: String?): IncomingRequest {
    require(sourceService == SOURCE && hasOccurredAt())
    require(occurredAt.seconds in -62135596800L..253402300799L && occurredAt.nanos in 0..999999999)
    val event = uuid(eventId)
    val type = ContentType.valueOf(contentType.name.removePrefix("MODERATION_CONTENT_TYPE_"))
    val kind = TaskKind.valueOf(taskKind.name.removePrefix("MODERATION_TASK_KIND_"))
    val id = uuid(requestId)
    val content = uuid(contentId)
    require(key == "$SOURCE:$type:$content")
    require(text.validText(10, if (type == ContentType.QUESTION) 1000 else 3000))
    require(hasContext() == (type == ContentType.ANSWER))
    if (hasContext()) require(context.validText(10, 1000))
    require(hasPreviousRequestId() == (kind == TaskKind.CATEGORY_RESELECT))
    val previous = if (hasPreviousRequestId()) uuid(previousRequestId) else null
    if (previous != null) require(type == ContentType.QUESTION && previous != id)
    return IncomingRequest(id, content, type, kind, event, previous, text, context.takeIf { hasContext() })
}

internal fun ModerationRequest.completed(input: DecisionRequest, time: Instant): OutboxEvent {
    val eventId = UUID.randomUUID()
    val result = ModerationCompleted.newBuilder()
        .setEventId(eventId.toString()).setRequestId(id.toString())
        .setSourceService(SOURCE).setContentId(contentId.toString())
        .setContentType(ModerationContentType.valueOf("MODERATION_CONTENT_TYPE_$contentType"))
        .setTaskKind(ModerationTaskKind.valueOf("MODERATION_TASK_KIND_$taskKind"))
        .setOccurredAt(Timestamp.newBuilder().setSeconds(time.epochSecond).setNanos(time.nano))
        .setDecision(ModerationDecision.valueOf("MODERATION_DECISION_${input.decision}"))
    input.categoryId?.let { result.setCategoryId(it) }
    input.reasonCode?.let { result.setReasonCode(ModerationReasonCode.valueOf("MODERATION_REASON_CODE_$it")) }
    input.comment?.let { result.setComment(it) }
    return OutboxEvent(eventId, "$SOURCE:$contentType", contentId, "ModerationCompleted", COMPLETED, result.build().toByteArray())
}
