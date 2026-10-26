package com.induce.universityservice.mapper

import com.induce.universityservice.dto.DirectionResponse
import com.induce.universityservice.dto.StudyFieldResponse
import com.induce.universityservice.model.Direction
import com.induce.universityservice.model.StudyField

fun StudyField.toResponse() = StudyFieldResponse(
    code = code,
    name = name
)

fun Direction.toResponse() = DirectionResponse(
    id = id!!,
    code = code,
    name = name,
    field = field?.toResponse()
)
