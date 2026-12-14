package com.induce.questionsservice.dto.request

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.Pattern
import org.hibernate.validator.constraints.CodePointLength

@Schema(
    description = "Один ответ на открытый вопрос. Подпись формируется из роли и привязок пользователя.",
    additionalProperties = Schema.AdditionalPropertiesValue.FALSE
)
class CreateAnswerRequest(
    text: String
) {
    @field:CodePointLength(min = 10, max = 3000)
    @field:Pattern(regexp = "[^\\x00\\p{Cs}]*")
    @field:Schema(
        description = "Текст ответа. После обрезки пробелов по краям требуется 10–3000 символов Unicode. Не указывайте контакты.",
        example = "Да, в первом семестре у нашей группы была одна лабораторная работа в неделю.",
        minLength = 10,
        maxLength = 3000
    )
    val text: String = text.trim()
}
