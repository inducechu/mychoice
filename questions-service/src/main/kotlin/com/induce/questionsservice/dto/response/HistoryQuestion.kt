package com.induce.questionsservice.dto.response

import com.induce.questionsservice.model.enums.QuestionStatus
import io.swagger.v3.oas.annotations.media.Schema
import java.util.UUID

@Schema(description = "Исходный вопрос в истории ответившего. Доступен и после закрытия.")
data class HistoryQuestion(
    @field:Schema(
        description = "UUID вопроса для карточки и операций с ответами.",
        example = "c129af7a-57c4-4583-a072-7c4104091651"
    )
    val id: UUID,

    @field:Schema(
        description = "Текст вопроса.",
        example = "Есть ли лабораторные работы по программированию на первом курсе?",
        minLength = 10,
        maxLength = 1000
    )
    val text: String,

    @field:Schema(
        description = "PENDING — на проверке, OPEN — принимает ответы, REJECTED — отклонён, CLOSED — закрыт автором.",
        example = "OPEN"
    )
    val status: QuestionStatus
)
