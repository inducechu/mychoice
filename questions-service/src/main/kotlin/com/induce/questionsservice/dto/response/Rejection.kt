package com.induce.questionsservice.dto.response

import com.induce.questionsservice.model.enums.ReasonCode
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "Причина отказа для автора отклонённого текста.")
data class Rejection(
    @field:Schema(description = "Код причины, выбранный модератором.", example = "OFF_TOPIC")
    val reasonCode: ReasonCode,

    @field:Schema(
        description = "Пояснение для автора. Может отсутствовать.",
        example = "Ответ не относится к вопросу.",
        types = ["string", "null"],
        maxLength = 1000
    )
    val comment: String?
)
