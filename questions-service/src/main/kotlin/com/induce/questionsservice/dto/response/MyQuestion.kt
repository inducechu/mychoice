package com.induce.questionsservice.dto.response

import com.induce.questionsservice.model.enums.QuestionStatus
import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant
import java.util.UUID

@Schema(
    description = "Карточка абитуриента. Показывает статус его вопроса и число видимых ему ответов.",
    additionalProperties = Schema.AdditionalPropertiesValue.FALSE
)
data class MyQuestion(
    @field:Schema(
        description = "UUID вопроса для карточки и операций с ответами.",
        example = "c129af7a-57c4-4583-a072-7c4104091651"
    )
    val id: UUID,

    @field:Schema(description = "ID вуза из каталога.", example = "1", minimum = "1")
    val universityId: Long,

    @field:Schema(description = "ID факультета или института в указанном вузе.", example = "3", minimum = "1")
    val facultyId: Long,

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
    val status: QuestionStatus,

    @field:Schema(
        description = "Назначается при одобрении. До него и при отказе значение равно null.",
        nullable = true
    )
    val category: Category?,

    @field:Schema(description = "Момент создания вопроса.", example = "2026-12-14T09:00:00Z")
    val createdAt: Instant,

    @field:Schema(
        description = "Момент закрытия. Пока вопрос не закрыт, возвращается null.",
        types = ["string", "null"],
        format = "date-time"
    )
    val closedAt: Instant?,

    @field:Schema(
        description = "Причина отказа только при REJECTED. В остальных состояниях null.",
        nullable = true
    )
    val rejection: Rejection?,

    @field:Schema(
        description = "Число одобренных ответов. Может вырасти после закрытия вопроса.",
        example = "1",
        minimum = "0"
    )
    val approvedAnswerCount: Long
) : QuestionCard
