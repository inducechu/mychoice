package com.induce.questionsservice.dto.response

import com.induce.common.model.Role
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "Подпись на момент отправки. Последующие изменения профиля её не меняют.")
data class Respondent(
    @field:Schema(
        description = "Роль на момент ответа.",
        example = "STUDENT",
        implementation = String::class,
        allowableValues = ["STUDENT", "TEACHER"]
    )
    val role: Role,

    @field:Schema(
        description = "Курс студента. У преподавателя или при неоднозначности — null.",
        example = "2",
        types = ["integer", "null"],
        minimum = "1"
    )
    val course: Int?,

    @field:Schema(
        description = "Направление студента. У преподавателя или при отсутствии точных данных — null.",
        example = "Программная инженерия",
        types = ["string", "null"]
    )
    val directionName: String?
)
