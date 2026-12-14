package com.induce.questionsservice.dto.response

import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant
import java.util.UUID

@Schema(description = "Одобренный ответ для автора вопроса. Персональные данные отвечающего скрыты.")
data class ApprovedAnswer(
    @field:Schema(description = "UUID ответа.", example = "a340af60-54ab-4840-9c70-847cf42d12f0")
    val id: UUID,

    @field:Schema(
        description = "Текст ответа.",
        example = "Да, в первом семестре у нашей группы была одна лабораторная работа в неделю.",
        minLength = 10,
        maxLength = 3000
    )
    val text: String,

    @field:Schema(description = "Момент отправки ответа.", example = "2026-12-14T10:15:00Z")
    val createdAt: Instant,

    @field:Schema(description = "Анонимная подпись студента или преподавателя.")
    val respondent: Respondent
)
