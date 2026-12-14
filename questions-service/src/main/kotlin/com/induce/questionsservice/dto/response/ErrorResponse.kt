package com.induce.questionsservice.dto.response

import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant

@Schema(
    description = "Ошибка questions-service. Для обработки используйте errorCode. Ошибки Gateway могут иметь другой формат."
)
data class ErrorResponse(
    @field:Schema(description = "Время ошибки в UTC.", example = "2026-12-14T11:00:00Z")
    val timestamp: Instant,

    @field:Schema(description = "HTTP-статус.", example = "404")
    val status: Int,

    @field:Schema(description = "Стандартное название HTTP-статуса.", example = "Not Found")
    val error: String,

    @field:Schema(description = "Код для выбора действия в клиенте.", example = "QUESTION_NOT_FOUND")
    val errorCode: String,

    @field:Schema(description = "Текст для диагностики. Может измениться.", example = "Question not found")
    val message: String,

    @field:Schema(
        description = "Путь запроса без параметров строки запроса.",
        example = "/api/questions/v1/c129af7a-57c4-4583-a072-7c4104091651"
    )
    val path: String
)
