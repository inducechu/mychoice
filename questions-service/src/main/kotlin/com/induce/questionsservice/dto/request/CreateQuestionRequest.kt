package com.induce.questionsservice.dto.request

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Positive
import org.hibernate.validator.constraints.CodePointLength

@Schema(
    description = "Обращение к одному факультету. Категорию выбирает модератор, автора определяет JWT.",
    additionalProperties = Schema.AdditionalPropertiesValue.FALSE
)
class CreateQuestionRequest(
    @field:Positive
    @field:Schema(description = "ID вуза из каталога.", example = "1", minimum = "1")
    val universityId: Long,

    @field:Positive
    @field:Schema(description = "ID факультета или института в указанном вузе.", example = "3", minimum = "1")
    val facultyId: Long,

    text: String
) {
    @field:CodePointLength(min = 10, max = 1000)
    @field:Pattern(regexp = "[^\\x00\\p{Cs}]*")
    @field:Schema(
        description = "Текст вопроса. После обрезки пробелов по краям требуется 10–1000 символов Unicode. Не указывайте контакты.",
        example = "Есть ли лабораторные работы по программированию на первом курсе?",
        minLength = 10,
        maxLength = 1000
    )
    val text: String = text.trim()
}
