package com.induce.universityservice.dto

data class DirectionResponse(
    val id: Long,
    val code: String,
    val name: String,
    val field: StudyFieldResponse?
)
