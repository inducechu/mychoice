package com.induce.questionsservice.dto.response

import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant
import java.util.UUID

@Schema(
    description = "Открытый вопрос для студента или преподавателя. Чужие ответы и их количество скрыты.",
    additionalProperties = Schema.AdditionalPropertiesValue.FALSE
)
data class FacultyQuestion(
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

    @field:Schema(description = "Категория, назначенная при одобрении вопроса.")
    val category: Category,

    @field:Schema(description = "Момент создания вопроса.", example = "2026-12-14T09:00:00Z")
    val createdAt: Instant,

    @field:Schema(
        description = "Ваш ответ в карточке. До отправки и в ленте значение равно null.",
        nullable = true
    )
    val myAnswer: MyAnswer?
) : QuestionCard
