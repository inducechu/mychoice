package com.induce.moderationservice.dto.response

import com.induce.moderationservice.model.enums.ContentType
import com.induce.moderationservice.model.enums.RequestStatus
import com.induce.moderationservice.model.enums.TaskKind
import java.time.Instant
import java.util.UUID

data class RequestSummary(
    val id: UUID,
    val contentType: ContentType,
    val taskKind: TaskKind,
    val status: RequestStatus,
    val createdAt: Instant
)
