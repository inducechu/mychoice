package com.induce.questionsservice.dto.request

import com.induce.questionsservice.model.enums.FeedSort
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.Positive
import jakarta.validation.constraints.PositiveOrZero

@Schema(description = "Фильтры открытых вопросов. Указанные условия применяются одновременно.")
data class FeedFilter(
    @field:Positive
    @field:Schema(description = "ID вуза из ваших привязок. Без фильтра учитываются все доступные вузы.")
    val universityId: Long? = null,

    @field:Positive
    @field:Schema(description = "ID факультета. Для точного выбора укажите также universityId.")
    val facultyId: Long? = null,

    @field:Positive
    @field:Schema(description = "ID категории из GET /categories. Без фильтра доступны все категории.")
    val categoryId: Long? = null,

    @field:Schema(
        description = "NEWEST — сначала новые, OLDEST — сначала старые.",
        defaultValue = "NEWEST"
    )
    val sort: FeedSort = FeedSort.NEWEST,

    @field:PositiveOrZero
    @field:Schema(description = "Номер страницы с нуля.", defaultValue = "0")
    val page: Int = 0,

    @field:Min(1) @field:Max(50)
    @field:Schema(
        description = "Количество вопросов на странице, от 1 до 50.",
        defaultValue = "10"
    )
    val size: Int = 10
)
