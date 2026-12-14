package com.induce.questionsservice.dto.response

import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant

@Schema(description = "Личный лимит вопросов за текущие сутки по московскому времени.")
data class DailyLimits(
    @field:Schema(description = "Максимум вопросов на аккаунт в сутки.", example = "5", minimum = "1")
    val dailyLimit: Int,

    @field:Schema(
        description = "Сколько вопросов создано сегодня, включая отклонённые.",
        example = "2",
        minimum = "0"
    )
    val used: Int,

    @field:Schema(description = "Сколько вопросов ещё можно создать до сброса.", example = "3", minimum = "0")
    val remaining: Int,

    @field:Schema(description = "Ближайшая полночь Europe/Moscow в формате UTC.", example = "2026-12-14T21:00:00Z")
    val resetsAt: Instant
)
