package com.induce.questionsservice.dto.response

import com.induce.questionsservice.model.enums.AnswerStatus
import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant
import java.util.UUID

@Schema(description = "Собственный ответ вместе с текстом и текущим состоянием исходного вопроса.")
data class MyAnswerHistory(
    @field:Schema(description = "UUID ответа.", example = "a340af60-54ab-4840-9c70-847cf42d12f0")
    val id: UUID,

    @field:Schema(description = "UUID исходного вопроса.", example = "c129af7a-57c4-4583-a072-7c4104091651")
    val questionId: UUID,

    @field:Schema(
        description = "Текст ответа.",
        example = "Да, в первом семестре у нашей группы была одна лабораторная работа в неделю.",
        minLength = 10,
        maxLength = 3000
    )
    val text: String,

    @field:Schema(
        description = "PENDING — на проверке, APPROVED — доступен автору вопроса, REJECTED — отклонён.",
        example = "PENDING"
    )
    val status: AnswerStatus,

    @field:Schema(description = "Момент отправки ответа.", example = "2026-12-14T10:15:00Z")
    val createdAt: Instant,

    @field:Schema(
        description = "Причина отказа только при REJECTED. В остальных состояниях null.",
        nullable = true
    )
    val rejection: Rejection?,

    @field:Schema(description = "Текст и текущее состояние вопроса, даже если его больше нет в ленте.")
    val question: HistoryQuestion
)
