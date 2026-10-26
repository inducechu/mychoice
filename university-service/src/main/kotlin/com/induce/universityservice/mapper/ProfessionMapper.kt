package com.induce.universityservice.mapper

import com.induce.universityservice.dto.ProfessionResponse
import com.induce.universityservice.model.DirectionProfession

fun DirectionProfession.toResponse() = ProfessionResponse(
    id = profession.id!!,
    name = profession.name,
    description = profession.description,
    relevance = relevance,
    updatedAt = updatedAt
)
