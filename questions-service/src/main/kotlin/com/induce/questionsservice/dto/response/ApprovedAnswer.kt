package com.induce.questionsservice.dto.response

import java.time.Instant
import java.util.UUID

data class ApprovedAnswer(val id: UUID, val text: String, val createdAt: Instant, val respondent: Respondent)
