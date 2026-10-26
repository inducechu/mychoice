package com.induce.universityservice.dto

import com.induce.universityservice.model.Relevance
import java.time.Instant

data class ProfessionResponse(
    val id: Long,
    val name: String,
    val description: String?,
    val relevance: Relevance,
    val updatedAt: Instant
)
