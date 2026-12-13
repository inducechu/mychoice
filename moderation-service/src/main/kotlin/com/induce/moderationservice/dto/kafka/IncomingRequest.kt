package com.induce.moderationservice.dto.kafka

import com.induce.moderationservice.model.enums.ContentType
import com.induce.moderationservice.model.enums.TaskKind
import java.util.UUID

data class IncomingRequest(
    val id: UUID,
    val contentId: UUID,
    val contentType: ContentType,
    val taskKind: TaskKind,
    val eventId: UUID,
    val previousRequestId: UUID?,
    val text: String,
    val context: String?
)
