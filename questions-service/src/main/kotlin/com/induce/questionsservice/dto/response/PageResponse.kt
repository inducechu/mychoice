package com.induce.questionsservice.dto.response

import io.swagger.v3.oas.annotations.media.Schema
import org.springframework.data.domain.Page

@Schema(description = "Страница результатов с учётом прав доступа и фильтров.")
data class PageResponse<T>(
    @field:Schema(description = "Элементы страницы. При отсутствии результатов возвращается пустой массив.")
    val content: List<T>,

    @field:Schema(description = "Номер текущей страницы с нуля.", example = "0", minimum = "0")
    val page: Int,

    @field:Schema(description = "Запрошенный размер страницы.", example = "10", minimum = "1", maximum = "50")
    val size: Int,

    @field:Schema(description = "Всего подходящих записей на всех страницах.", example = "1", minimum = "0")
    val totalElements: Long,

    @field:Schema(description = "Количество страниц. При пустой выдаче равно 0.", example = "1", minimum = "0")
    val totalPages: Int
)

internal fun <T : Any> Page<T>.toResponse() = PageResponse(content, number, size, totalElements, totalPages)
