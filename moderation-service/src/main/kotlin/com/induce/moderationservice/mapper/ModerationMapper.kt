package com.induce.moderationservice.mapper

import com.induce.moderationservice.dto.response.Rejection
import com.induce.moderationservice.dto.response.RequestDetail
import com.induce.moderationservice.dto.response.RequestPage
import com.induce.moderationservice.dto.response.RequestSummary
import com.induce.moderationservice.model.ModerationRequest
import org.springframework.data.domain.Page

internal fun ModerationRequest.toDetail() = RequestDetail(
    id, contentType, taskKind, status, createdAt, body, context, categoryId,
    reasonCode?.let { Rejection(it, comment) }, decidedAt
)

internal fun Page<ModerationRequest>.toRequestPage() = RequestPage(
    content.map { RequestSummary(it.id, it.contentType, it.taskKind, it.status, it.createdAt) },
    number, size, totalElements, totalPages
)
